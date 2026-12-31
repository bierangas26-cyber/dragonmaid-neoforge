package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.data.CompanionGrowth;
import com.example.dragonmaid.network.BreathImpactMessage;
import com.example.dragonmaid.network.BreathWaveMessage;
import com.example.dragonmaid.network.DragonNetwork;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Ground;
import com.iafenvoy.iceandfire.forge.component.EntityDataProvider;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class MiniatureCombat {
   private static final Map<EntityDragonBase, MiniatureCombat.Aim> AIMS = new WeakHashMap();

   private MiniatureCombat() {
   }

   @SubscribeEvent
   public static void livingTick(LivingEvent.LivingTickEvent event) {
      LivingEntity var3 = event.getEntity();
      if (var3 instanceof EntityDragonBase dragon) {
         Level var4 = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (var4 instanceof ServerLevel level) {
            tick(dragon, level);
         }
      }

   }

   public static void tick(EntityDragonBase dragon, ServerLevel level) {
      MiniaturePounce.tick(dragon);
      if (MiniaturePounce.isPouncing(dragon)) {
         MiniatureCombat.Aim aim = (MiniatureCombat.Aim)AIMS.get(dragon);
         if (aim != null) {
            aim.cancel();
         }

      } else if (MiniatureForm.isMatureMini(dragon) && !dragon.isNoAi() && !dragon.isSleeping() && dragon.burningTarget == null) {
         LivingEntity target;
         double range;
         boolean perched;
         label127: {
            range = MiniatureBalance.range.get();
            perched = dragon.isPassenger();
            if (perched) {
               Entity aim = dragon.getVehicle();
               if (aim instanceof Player) {
                  Player carrier = (Player)aim;
                  if (dragon.isOwnedBy(carrier)) {
                     target = MiniatureShoulder.target(dragon, range);
                     break label127;
                  }
               }
            }

            if (perched || dragon.getCommand() == 1) {
               AIMS.remove(dragon);
               return;
            }

            LivingEntity var15 = dragon.getControllingPassenger();
            if (var15 instanceof Player) {
               Player rider = (Player)var15;
               target = dragon.isStriking() ? firstEnemy(dragon, rider.getEyePosition(), rider.getEyePosition().add(rider.getLookAngle().scale(range))) : null;
            } else {
               target = dragon.getTarget();
            }
         }

         long now = level.getGameTime();
         if (target != null && HumanoidTargetGoal.isEnemy(dragon, target) && !(dragon.distanceToSqr(target) > range * range)) {
            MiniatureCombat.Aim aim = (MiniatureCombat.Aim)AIMS.computeIfAbsent(dragon, (ignored) -> new MiniatureCombat.Aim());
            double pounceRange = MiniatureBalance.pounceRange.get();
            if (!perched && dragon.getControllingPassenger() == null && dragon.distanceToSqr(target) <= pounceRange * pounceRange) {
               aim.cancel();
               if (dragon.onGround() && !dragon.isFlying() && !dragon.isHovering()) {
                  if (dragon.groundAttack == Ground.FIRE) {
                     dragon.groundAttack = Ground.WING_BLAST;
                  }

                  if (now >= aim.pounceAt && MiniaturePounce.tryStart(dragon, target)) {
                     aim.pounceAt = now + (long)((Integer)MiniatureBalance.pounceCooldown.get()).intValue();
                  }
               }

            } else if (now >= aim.readyAt) {
               Vec3 origin = dragon.getHeadPosition();
               Vec3 point = target.getBoundingBox().getCenter();
               if (clear(dragon, dragon.getEyePosition(), origin) && clear(dragon, origin, point)) {
                  dragon.getLookControl().setLookAt(target, 60.0F, 45.0F);
                  if (!target.getUUID().equals(aim.target)) {
                     aim.target = target.getUUID();
                     aim.followUp = false;
                     aim.shotAt = now + (long)((Integer)MiniatureBalance.windup.get()).intValue();
                     if (dragon.getAnimation() == EntityDragonBase.NO_ANIMATION) {
                        dragon.setAnimation(EntityDragonBase.ANIMATION_FIRECHARGE);
                     }
                  }

                  if (now < aim.shotAt) {
                     if ((aim.shotAt - now) % 6L == 0L) {
                        level.sendParticles(element(dragon), origin.x, origin.y, origin.z, 3, 0.08D, 0.08D, 0.08D, 0.012D);
                     }

                  } else {
                     fire(dragon, level, origin, point);
                     if (dragon.getDragonStage() >= 4 && !aim.followUp) {
                        aim.followUp = true;
                        aim.shotAt = now + (long)((Integer)MiniatureBalance.betweenShots.get()).intValue();
                     } else {
                        aim.cancel();
                        aim.readyAt = now + (long)BoneSealCombat.recoveryTicks(dragon, DragonAccessories.breathRecoveryTicks(dragon, MiniatureBalance.recovery.get()));
                     }

                  }
               } else {
                  aim.cancel();
               }
            }
         } else {
            MiniatureCombat.Aim old = (MiniatureCombat.Aim)AIMS.get(dragon);
            if (old != null) {
               old.cancel();
               if (now >= old.readyAt && now >= old.pounceAt) {
                  AIMS.remove(dragon);
               }
            }

         }
      } else {
         AIMS.remove(dragon);
      }
   }

   static void fire(EntityDragonBase dragon, ServerLevel level, Vec3 origin, Vec3 point) {
      Vec3 direction = point.subtract(origin).normalize();
      if (!(direction.lengthSqr() < 0.5D)) {
         int stage = dragon.getDragonStage();
         if (dragon instanceof EntityLightningDragon) {
            MiniatureLightningCharge.launch(dragon, origin, direction);
         } else {
            MiniatureBreathSounds.launch(dragon, origin);
            LivingSealCombat.Attack attack = LivingSealCombat.beginAttack(dragon);
            Vec3 desiredEnd = origin.add(direction.scale(MiniatureBalance.range.get()));
            BlockHitResult blockHit = level.clip(new ClipContext(origin, desiredEnd, Block.COLLIDER, Fluid.NONE, dragon));
            Vec3 end = blockHit.getLocation();
            LivingEntity hit = firstEnemy(dragon, origin, end);
            if (hit != null) {
               end = (Vec3)hit.getBoundingBox().clip(origin, end).orElse(origin);
               elementalHit(dragon, hit, stage, attack);
            }

            if (hit != null || blockHit.getType() == Type.BLOCK) {
               MiniatureBreathSounds.impact(dragon, end, 0.55F);
            }

            boolean ice = dragon instanceof EntityIceDragon;
            BreathFan beam = new BreathFan(origin, direction, Math.max(0.1D, origin.distanceTo(end)), 0.0D, BreathProfile.forDragon(dragon).speed());
            DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new BreathWaveMessage(level.dimension().location(), beam, ice, level.getGameTime()));
            if (hit != null) {
               long shotId = (long)dragon.getId() << 32 ^ level.getGameTime();
               DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new BreathImpactMessage(level.dimension().location(), shotId, level.getGameTime(), ice, List.of(end)));
            }

         }
      }
   }

   private static void elementalHit(EntityDragonBase dragon, LivingEntity hit, int stage, LivingSealCombat.Attack attack) {
      boolean ice = dragon instanceof EntityIceDragon;
      DamageSource source = ice ? IafDamageTypes.causeDragonIceDamage(dragon) : IafDamageTypes.causeDragonFireDamage(dragon);
      if (LivingSealCombat.hit(dragon, attack, () -> hit.hurt(source, damage(dragon)))) {
         if (ice) {
            com.example.dragonmaid.util.IafData.of(hit).ifPresent((data) -> {
               if (data.frozenData != null) {
                  data.frozenData.setFrozen(hit, stage * 50);
               }

            });
            hit.setTicksFrozen(Math.max(hit.getTicksFrozen(), hit.getTicksRequiredToFreeze() + stage * 20));
         } else {
            hit.setSecondsOnFire(5 + 5 * stage);
            if (DragonCombatAccessories.fireFang(dragon)) {
               DragonCombatAccessories.poison(hit, dragon);
            }
         }

      }
   }

   public static float damage(EntityDragonBase dragon) {
      double growth = CompanionGrowth.growthFraction(dragon);
      float bonus = DragonAccessories.breathDamageMultiplier(dragon);
      if (dragon instanceof EntityLightningDragon) {
         return (float)(IafCommonConfig.INSTANCE.dragon.attackDamageLightning.getValue() * 5.0D * Math.min(0.95D, MiniatureBalance.lightningBase.get() + MiniatureBalance.lightningGrowth.get() * growth) * (double)bonus);
      } else {
         double nativeDamage = dragon instanceof EntityIceDragon ? IafCommonConfig.INSTANCE.dragon.attackDamageIce.getValue() : IafCommonConfig.INSTANCE.dragon.attackDamageFire.getValue();
         return (float)(nativeDamage * (double)dragon.getDragonStage() * (MiniatureBalance.breathMultiplier.get() + MiniatureBalance.breathGrowth.get() * growth) * (double)bonus);
      }
   }

   private static ParticleOptions element(EntityDragonBase dragon) {
      return dragon instanceof EntityLightningDragon ? ParticleTypes.ELECTRIC_SPARK : (dragon instanceof EntityIceDragon ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME);
   }

   static boolean clear(EntityDragonBase dragon, Vec3 from, Vec3 to) {
      return com.example.dragonmaid.util.DragonLevels.of(dragon).clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, dragon)).getType() == Type.MISS;
   }

   private static LivingEntity firstEnemy(EntityDragonBase dragon, Vec3 from, Vec3 to) {
      LivingEntity first = null;
      double nearest = Double.POSITIVE_INFINITY;

      for(LivingEntity living : com.example.dragonmaid.util.DragonLevels.of(dragon).getEntitiesOfClass(LivingEntity.class, (new AABB(from, to)).inflate(0.2D), (other) -> HumanoidTargetGoal.isEnemy(dragon, other))) {
         AABB bounds = living.getBoundingBox();
         Vec3 point = bounds.contains(from) ? from : (Vec3)bounds.clip(from, to).orElse(null);
         if (point != null && from.distanceToSqr(point) < nearest) {
            nearest = from.distanceToSqr(point);
            first = living;
         }
      }

      return first;
   }

   private static final class Aim {
      UUID target;
      long shotAt;
      long readyAt;
      long pounceAt;
      boolean followUp;

      private Aim() {
      }

      void cancel() {
         this.target = null;
         this.followUp = false;
      }
   }
}
