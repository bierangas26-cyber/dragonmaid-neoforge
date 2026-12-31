package com.example.dragonmaid.combat;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.uranus.animation.AnimationHandler;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public final class BondRescueGoal extends Goal {
   private static final String NEXT_RESCUE = "DragonMaidNextBondRescue";
   private static final String RESCUE_WEAKNESS = "DragonMaidRescueWeakness";
   private static final int COOLDOWN_TICKS = 12000;
   private static final double REACH = 6.0;
   private static final Map<EntityDragonBase, BondRescueGoal.Alert> ALERTS = new WeakHashMap<>();
   private final EntityDragonBase dragon;
   private BondRescueGoal.Alert alert;
   private long started;
   private float yaw;
   private boolean human;
   private boolean struck;

   public BondRescueGoal(EntityDragonBase dragon) {
      this.dragon = dragon;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
   }

   private static boolean canShare(EntityDragonBase dragon, ServerPlayer owner, long now) {
      return dragon.isTame()
            && dragon.isOwnedBy(owner)
            && dragon.isAlive()
            && !dragon.isModelDead()
            && !(dragon.getHealth() <= 0.0F)
            && !dragon.isNoAi()
            && !EntityGorgon.isStoneMob(dragon)
            && now >= dragon.getPersistentData().getLong("DragonMaidNextBondRescue")
            && !(CompanionAffinity.value(dragon) < 200.0)
         ? owner.getVehicle() == dragon || dragon.getVehicle() == owner || dragon.hasLineOfSight(owner)
         : false;
   }

   private static boolean canSweep(EntityDragonBase dragon) {
      return CompanionDefense.canRespond(dragon)
         && !HumanoidLife.isInjured(dragon)
         && !dragon.isVehicle()
         && !dragon.isFlying()
         && !dragon.isHovering()
         && !HumanoidFlight.airborne(dragon)
         && !dragon.isInWaterOrBubble()
         && !dragon.isInLava();
   }

   public static float protect(ServerPlayer owner, DamageSource source, float absorptionBefore, float damage) {
      if (owner.isAlive() && !owner.isSpectator()) {
         float maximum = owner.getMaxHealth();
         float health = owner.getHealth();
         float remaining = owner.getAbsorptionAmount();
         if (!RescueRules.crossesThreshold(health, maximum, absorptionBefore, remaining, damage)) {
            return damage;
         } else {
            long now = owner.level().getGameTime();
            double range = (Double)DragonMaidConfig.GUARD_COMBAT_RADIUS.get();
            EntityDragonBase dragon = owner.serverLevel()
               .getEntitiesOfClass(
                  EntityDragonBase.class, owner.getBoundingBox().inflate(range), d -> d.distanceToSqr(owner) <= range * range && canShare(d, owner, now)
               )
               .stream()
               .min(Comparator.<EntityDragonBase>comparingDouble(d -> d.distanceToSqr(owner)).thenComparing(Entity::getUUID))
               .orElse(null);
            if (dragon == null) {
               return damage;
            } else {
               dragon.getPersistentData().putLong("DragonMaidNextBondRescue", now + 12000L);
               double attack = dragon.getAttributeValue(Attributes.ATTACK_DAMAGE);
               RescueRules.Share share = RescueRules.share(dragon.getHealth(), health, maximum, remaining, damage);
               dragon.setHealth(share.dragonHealth);
               owner.setAbsorptionAmount(share.ownerAbsorption);
               syncWeakness(dragon);
               pulse(owner.serverLevel(), owner);
               pulse(owner.serverLevel(), dragon);
               owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 0.8F);
               dragon.playSound(dragon.getRoarSound(), 2.5F, dragon.getVoicePitch());
               if (canSweep(dragon)) {
                  LivingEntity var10000;
                  label32: {
                     if (source.getEntity() instanceof LivingEntity enemy && HumanoidTargetGoal.isEnemy(dragon, enemy)) {
                        var10000 = enemy;
                        break label32;
                     }

                     var10000 = null;
                  }

                  LivingEntity attacker = var10000;
                  LivingEntity focus = (LivingEntity)(attacker == null ? owner : attacker);
                  float yaw = (float)Math.toDegrees(Math.atan2(dragon.getX() - focus.getX(), focus.getZ() - dragon.getZ()));
                  UUID sourceId = source.getEntity() instanceof LivingEntity living ? living.getUUID() : null;
                  ALERTS.put(dragon, new BondRescueGoal.Alert(owner.getUUID(), sourceId, now, yaw, attack));
                  DragonForms.state(dragon).dragonmaid$wakeForCompanionDamage(attacker);
               }

               return share.remainingDamage;
            }
         }
      } else {
         return damage;
      }
   }

   public static void syncWeakness(EntityDragonBase dragon) {
      CompoundTag data = dragon.getPersistentData();
      long deadline = data.getLong("DragonMaidNextBondRescue");
      if (deadline != 0L) {
         long remaining = deadline - com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         if (remaining <= 0L) {
            data.remove("DragonMaidNextBondRescue");
         }

         MobEffectInstance active = dragon.getEffect(MobEffects.WEAKNESS);
         boolean marker = data.getBoolean("DragonMaidRescueWeakness");
         if (remaining <= 0L) {
            data.remove("DragonMaidRescueWeakness");
         }

         if (active != null) {
            if (!marker || !active.isAmbient() || active.getAmplifier() != 0 || active.isInfiniteDuration() || active.getDuration() > 12000) {
               return;
            }

            if (remaining > 0L && Math.abs((long)active.getDuration() - remaining) <= 1L) {
               return;
            }

            dragon.removeEffect(MobEffects.WEAKNESS);
         }

         if (remaining > 0L && dragon.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int)Math.min(remaining, 12000L), 0, true, true, true))) {
            data.putBoolean("DragonMaidRescueWeakness", true);
         }
      }
   }

   private static void pulse(ServerLevel level, LivingEntity entity) {
      double width = Math.min(1.8, Math.max(0.32, (double)entity.getBbWidth() * 0.4));
      double height = Math.min(1.5, (double)entity.getBbHeight() * 0.28);
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, entity.getX(), entity.getY(0.55), entity.getZ(), 40, width, height, width, 0.16);
   }

   public static boolean sweeping(EntityDragonBase dragon) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         return false;
      } else {
         BondRescueGoal.Alert a = ALERTS.get(dragon);
         if (a == null) {
            return false;
         } else {
            long elapsed = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - a.tick;
            if (elapsed >= 0L && elapsed <= 52L) {
               return true;
            } else {
               ALERTS.remove(dragon);
               return false;
            }
         }
      }
   }

   public boolean canUse() {
      if (!sweeping(this.dragon)) {
         return false;
      } else {
         this.alert = ALERTS.get(this.dragon);
         if (com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() - this.alert.tick <= 10L && canSweep(this.dragon)) {
            return this.valid();
         } else {
            ALERTS.remove(this.dragon);
            return false;
         }
      }
   }

   private boolean valid() {
      return this.alert.owner.equals(this.dragon.getOwnerUUID())
         && canSweep(this.dragon)
         && !this.dragon.isSleeping()
         && !this.dragon.isOrderedToSit()
         && this.dragon.getCommand() != 1;
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.started = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
      this.human = DragonForms.isHumanoid(this.dragon);
      this.struck = false;
      this.dragon.getNavigation().stop();
      HumanoidCombat.stopBreath(this.dragon);
      this.yaw = this.aim(this.alert.yaw).yaw();
      if (this.human) {
         TailSweepSync.begin(this.dragon, this.yaw, 37);
      } else {
         AnimationHandler.INSTANCE.sendAnimationMessage(this.dragon, EntityDragonBase.ANIMATION_TAILWHACK);
      }
   }

   private RescueArc aim(float fallback) {
      double radius = this.human ? 6.0 : Math.max(6.0, NativeTailReach.baseStrikeRadius(this.dragon));
      return RescueArc.aim(this.dragon, radius, this.alert.attacker, fallback);
   }

   public boolean canContinueToUse() {
      long elapsed = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() - this.started;
      return elapsed >= 0L && elapsed < 42L && this.alert == ALERTS.get(this.dragon) && this.valid() && DragonForms.isHumanoid(this.dragon) == this.human;
   }

   public void tick() {
      this.dragon.getNavigation().stop();
      this.dragon.setSpeed(0.0F);
      long elapsed = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() - this.started;
      int hitTick = this.human ? 23 : 21;
      boolean contact = !this.struck && elapsed >= (long)hitTick;
      if (elapsed == (long)(hitTick - 5)) {
         this.dragon.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.8F, 0.85F);
      }

      RescueArc arc = !contact && (this.struck || elapsed <= 0L || elapsed % 6L != 0L) ? null : this.aim(this.yaw);
      if (arc != null) {
         this.yaw = arc.yaw();
      }

      this.dragon.setYRot(this.yaw);
      this.dragon.yBodyRot = this.dragon.yHeadRot = this.yaw;
      if (contact) {
         this.struck = true;
         this.dragon.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.65F);
         ServerLevel level = (ServerLevel)com.example.dragonmaid.util.DragonLevels.of(this.dragon);
         double radius = this.human ? 6.0 : Math.max(6.0, NativeTailReach.baseStrikeRadius(this.dragon));

         for (int offset = -120; offset <= 120; offset += 15) {
            double angle = Math.toRadians((double)(this.yaw + (float)offset));
            double x = this.dragon.getX() - Math.sin(angle) * radius;
            double z = this.dragon.getZ() + Math.cos(angle) * radius;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, this.dragon.getY() + 0.75, z, 1, 0.0, 0.0, 0.0, 0.0);
         }

         float damage = (float)(this.alert.attackBeforeWeakness * (Double)DragonMaidConfig.RESCUE_SWEEP_DAMAGE.get());
         float knockback = ((Double)DragonMaidConfig.RESCUE_SWEEP_KNOCKBACK.get()).floatValue();
         LivingSealCombat.Attack attack = LivingSealCombat.beginAttack(this.dragon);

         for (LivingEntity target : arc.targets()) {
            boolean primary = this.alert.attacker == null ? target == this.dragon.getTarget() : target.getUUID().equals(this.alert.attacker);
            if (LivingSealCombat.hit(
               this.dragon,
               attack,
               () -> DragonCombatAccessories.humanoidTail(this.dragon, target, level.damageSources().mobAttack(this.dragon), damage, primary, false, knockback)
            )) {
               level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(), 9, 0.2, 0.2, 0.2, 0.1);
            }
         }
      }
   }

   public void stop() {
      ALERTS.remove(this.dragon, this.alert);
      if (this.human) {
         TailSweepSync.cancel(this.dragon);
      } else if (this.dragon.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK) {
         AnimationHandler.INSTANCE.sendAnimationMessage(this.dragon, EntityDragonBase.NO_ANIMATION);
      }

      this.alert = null;
   }

   private static record Alert(UUID owner, UUID attacker, long tick, float yaw, double attackBeforeWeakness) {
   }
}
