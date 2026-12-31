package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.uranus.animation.IAnimatedEntity;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityHydra;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Air;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Ground;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class KnowledgeSupport {
   private static final Map<EntityDragonBase, Long> LAST_BREATH = new WeakHashMap();
   private static ForgeConfigSpec.DoubleValue rescueRange;
   private static ForgeConfigSpec.DoubleValue protectionRange;
   private static ForgeConfigSpec.IntValue breathCooldown;
   private static ForgeConfigSpec.IntValue hydraFireSeconds;
   private static ForgeConfigSpec.IntValue protectionTicks;

   private KnowledgeSupport() {
   }

   public static void configure(ForgeConfigSpec.Builder builder) {
      builder.push("knowledgeSupport");
      rescueRange = builder.comment("Maximum distance to extinguish a burning owner, with a clear breath path.").translation("config.dragonmaid.knowledgeSupport.rescueRange").defineInRange("rescueRange", 12.0D, 1.0D, 48.0D);
      protectionRange = builder.comment("Maximum distance for level-three elemental protection.").translation("config.dragonmaid.knowledgeSupport.protectionRange").defineInRange("protectionRange", 16.0D, 1.0D, 48.0D);
      breathCooldown = builder.comment("Minimum ticks between ice breaths used to extinguish the owner.").translation("config.dragonmaid.knowledgeSupport.breathCooldownTicks").defineInRange("breathCooldownTicks", 40, 5, 400);
      hydraFireSeconds = builder.comment("Burn duration when knowledge II+ fire dragon breath damages a hydra. Normal combat range and cooldown; no extra hunger cost.").translation("config.dragonmaid.knowledgeSupport.hydraFireSeconds").defineInRange("hydraFireSeconds", 20, 1, 600);
      protectionTicks = builder.comment("Duration of a level-three protection effect after it is granted.").translation("config.dragonmaid.knowledgeSupport.protectionTicks").defineInRange("protectionTicks", 60, 21, 600);
      builder.pop();
   }

   @SubscribeEvent
   public static void tick(LivingEvent.LivingTickEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof EntityDragonBase dragon) {
         if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && Math.floorMod(dragon.tickCount + dragon.getId(), 5) == 0) {
            assist(dragon);
         }
      }

   }

   public static void assist(EntityDragonBase dragon) {
      boolean ice = dragon instanceof EntityIceDragon;
      if (ice || dragon instanceof EntityFireDragon) {
         Level rank = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (rank instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)rank;
            if (dragon.isTame() && dragon.getOwnerUUID() != null && dragon.isAlive() && !dragon.isModelDead() && !dragon.isRemoved() && !dragon.isNoAi() && !dragon.isSleeping()) {
               int rankR176 = DragonForms.state(dragon).dragonmaid$getKnowledgeLevel();
               if (rankR176 < 2) {
                  return;
               }

               if (ice || rankR176 >= 3) {
                  LivingEntity distance = dragon.getOwner();
                  if (distance instanceof Player) {
                     Player owner = (Player)distance;
                     if (owner.isAlive() && !owner.isSpectator() && !owner.isRemoved() && owner.level() == level) {
                        double distanceR645 = dragon.distanceToSqr(owner);
                        boolean ridingFireDragon = hasRiddenFireProtection(dragon, owner);
                        if (ridingFireDragon) {
                           protect(owner, MobEffects.FIRE_RESISTANCE);
                        } else if (rankR176 >= 3 && within(distanceR645, protectionRange)) {
                           if (ice && owner.isEyeInFluid(FluidTags.WATER)) {
                              protect(owner, MobEffects.WATER_BREATHING);
                           } else if (!ice && (level.dimension().equals(Level.NETHER) || owner.isOnFire())) {
                              protect(owner, MobEffects.FIRE_RESISTANCE);
                           }
                        }

                        if (ice && owner.isOnFire() && within(distanceR645, rescueRange) && readyToBreathe(dragon, level) && sendExtinguishingBreath(level, dragon, owner)) {
                           owner.clearFire();
                        }
                     }
                  }
               }

               if (!DragonForms.isHumanoid(dragon) && needsHydraFire(dragon, dragon.getTarget()) && !dragon.isPassenger() && dragon.burningTarget == null && dragon.getAnimation() == IAnimatedEntity.NO_ANIMATION) {
                  dragon.groundAttack = Ground.FIRE;
                  if (dragon.onGround()) {
                     dragon.usingGroundAttack = true;
                  } else if (dragon.isFlying() || dragon.isHovering()) {
                     dragon.airAttack = Air.SCORCH_STREAM;
                  }
               }

               return;
            }
         }
      }

   }

   public static boolean hasRiddenFireProtection(EntityDragonBase dragon, Player rider) {
      if (dragon instanceof KnowledgeSupport.FireRiderAccess fire) {
         if (fire.dragonmaid$hasFireRiderProtection() && HumanoidFlight.validRider(dragon, rider)) {
            return true;
         }
      }

      return false;
   }

   public static boolean needsHydraFire(EntityDragonBase dragon, LivingEntity target) {
      if (dragon instanceof EntityFireDragon && dragon.isTame() && dragon.getOwnerUUID() != null && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 2 && dragon.getCommand() != 1 && !dragon.isOrderedToSit() && target instanceof EntityHydra hydra) {
         if (hydra.isAlive() && !hydra.isRemoved() && hydra.level() == com.example.dragonmaid.util.DragonLevels.of(dragon) && !hydra.isOnFire() && !hydra.fireImmune() && !hydra.isInWaterOrBubble() && HumanoidTargetGoal.isEnemy(dragon, hydra)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fireDamage(LivingDamageEvent event) {
      if (!(event.getAmount() <= 0.0F) && !event.getEntity().level().isClientSide) {
         LivingEntity attacker = event.getEntity();
         if (attacker instanceof EntityHydra) {
            EntityHydra hydra = (EntityHydra)attacker;
            if (event.getSource().is(IafDamageTypes.DRAGON_FIRE_TYPE)) {
               Entity attackerR900 = event.getSource().getEntity();
               if (attackerR900 == null) {
                  attackerR900 = event.getSource().getDirectEntity();
               }

               if (attackerR900 instanceof Projectile) {
                  Projectile projectile = (Projectile)attackerR900;
                  attackerR900 = projectile.getOwner();
               }

               if (attackerR900 instanceof EntityFireDragon) {
                  EntityFireDragon dragon = (EntityFireDragon)attackerR900;
                  if (dragon.isTame() && dragon.getOwnerUUID() != null && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 2 && !hydra.fireImmune() && !hydra.isInWaterOrBubble()) {
                     hydra.setSecondsOnFire(hydraFireSeconds.get());
                  }
               }

               return;
            }
         }
      }

   }

   private static boolean within(double squaredDistance, ForgeConfigSpec.DoubleValue setting) {
      double range = setting.get();
      return squaredDistance <= range * range;
   }

   private static boolean readyToBreathe(EntityDragonBase dragon, ServerLevel level) {
      if (dragon.burningTarget == null && !dragon.isVehicle() && (!dragon.isPassenger() || dragon.getVehicle() == dragon.getOwner())) {
         Long last = (Long)LAST_BREATH.get(dragon);
         return last == null || level.getGameTime() < last || level.getGameTime() - last >= (long)((Integer)breathCooldown.get()).intValue();
      } else {
         return false;
      }
   }

   private static void protect(Player owner, MobEffect effect) {
      MobEffectInstance existing = owner.getEffect(effect);
      if (existing == null || existing.getAmplifier() <= 0 && !existing.isInfiniteDuration() && existing.getDuration() <= 20) {
         owner.addEffect(new MobEffectInstance(effect, protectionTicks.get(), 0, true, false, true));
      }
   }

   private static boolean sendExtinguishingBreath(ServerLevel level, EntityDragonBase dragon, LivingEntity recipient) {
      if (!dragon.hasLineOfSight(recipient)) {
         return false;
      } else {
         Vec3 start = DragonForms.isHumanoid(dragon) ? HumanoidWater.breathOrigin(dragon) : dragon.getHeadPosition();
         Vec3 end = recipient.getBoundingBox().getCenter();
         if (level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, dragon)).getType() != Type.MISS) {
            return false;
         } else {
            LAST_BREATH.put(dragon, level.getGameTime());
            dragon.getLookControl().setLookAt(recipient, 40.0F, 35.0F);
            int steps = Math.max(2, Math.min(12, (int)Math.ceil(start.distanceTo(end))));

            for(int i = 1; i <= steps; ++i) {
               Vec3 p = start.lerp(end, (double)i / (double)steps);
               level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 2, 0.075D, 0.075D, 0.075D, 0.01D);
            }

            if (!dragon.isSilent()) {
               level.playSound((Player)null, start.x, start.y, start.z, IafSounds.ICEDRAGON_BREATH.get(), dragon.getSoundSource(), 0.8F, 1.2F);
            }

            return true;
         }
      }
   }

   public interface FireRiderAccess {
      void dragonmaid$defineFireRiderProtection();

      boolean dragonmaid$hasFireRiderProtection();

      void dragonmaid$setFireRiderProtection(boolean var1);
   }
}
