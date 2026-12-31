package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.uranus.animation.Animation;
import com.iafenvoy.uranus.animation.IAnimatedEntity;
import com.iafenvoy.uranus.animation.AnimationHandler;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.forge.component.EntityDataProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class DragonCombatAccessories {
   private static final float FANG_LIFE_STEAL = 0.2F;
   private static final ThreadLocal<DragonCombatAccessories.MeleeAttempt> MELEE = new ThreadLocal();

   private DragonCombatAccessories() {
   }

   public static boolean wild(EntityDragonBase dragon) {
      return DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.WILD_RHYTHM);
   }

   public static float meleeMultiplier(EntityDragonBase dragon) {
      if (!DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.MELEE_DAMAGE)) {
         return 1.0F;
      } else {
         return DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.CLAW_SWEEP) ? 1.15F : 1.1F;
      }
   }

   public static float tailMultiplier(EntityDragonBase dragon) {
      return dragon instanceof EntityIceDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ICE_TAIL) ? 1.4F : 1.0F;
   }

   public static double clawRadius(EntityDragonBase dragon, double base) {
      return DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.CLAW_SWEEP) ? base * 1.2D : base;
   }

   public static void nativeMeleeRecovery(IAnimatedEntity entity, Animation animation, int tick) {
      if (!(entity instanceof EntityDragonBase dragon) || com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide
         || DragonForms.isHumanoid(dragon) || !wild(dragon)) return;
      if (animation == EntityDragonBase.ANIMATION_BITE || animation == EntityDragonBase.ANIMATION_TAILWHACK) {
         int endOfHits = animation == EntityDragonBase.ANIMATION_BITE ? 25 : 30;
         int shortened = endOfHits + (int)Math.ceil((animation.getDuration() - endOfHits) * 0.8D);
         if (tick >= shortened) {
            AnimationHandler.INSTANCE.sendAnimationMessage(dragon, EntityDragonBase.NO_ANIMATION);
            dragon.setAnimationTick(0);
         }
      }
   }

   public static void onActualHealthLoss(LivingEntity victim, DamageSource source, float previous) {
      DragonCombatAccessories.MeleeAttempt attempt = (DragonCombatAccessories.MeleeAttempt)MELEE.get();
      if (attempt != null && attempt.lifeStealRate != 0.0F && attempt.victim == victim && attempt.source == source) {
         float loss = Math.max(0.0F, previous - Math.max(0.0F, victim.getHealth()));
         EntityDragonBase dragon = attempt.dragon;
         if (loss > 0.0F && dragon.isAlive() && !dragon.isModelDead() && !dragon.isRemoved()) {
            dragon.heal(loss * attempt.lifeStealRate);
         }

      }
   }

   private static float lifeStealRate(boolean fang, boolean primaryHit, boolean armed) {
      if (!fang) {
         return 0.0F;
      } else if (primaryHit) {
         return 0.2F;
      } else {
         return armed ? 0.0F : 0.1F;
      }
   }

   public static boolean melee(EntityDragonBase dragon, Entity victim, DamageSource source, float base, boolean tail) {
      return melee(dragon, victim, source, base, tail, false, true);
   }

   static boolean melee(EntityDragonBase dragon, Entity victim, DamageSource source, float base, boolean tail, boolean fireAxe, boolean primaryHit) {
      if (victim instanceof LivingEntity living) {
         if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
            if (CombatLists.protectedFrom(dragon, living)) {
               return false;
            }

            boolean own = dragon.isTame();
            boolean fang = own && dragon instanceof EntityFireDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.FIRE_FANG);
            float amount = own ? base * meleeMultiplier(dragon) * (tail ? tailMultiplier(dragon) : 1.0F) : base;
            DragonCombatAccessories.MeleeAttempt previous = (DragonCombatAccessories.MeleeAttempt)MELEE.get();
            boolean armedSecondary = fang && !primaryHit && !DragonHands.availableMainHand(dragon).isEmpty();
            MELEE.set(new DragonCombatAccessories.MeleeAttempt(dragon, living, source, lifeStealRate(fang, primaryHit, armedSecondary), own && fireAxe));

            boolean success;
            try {
               if (tail) {
                  success = TailShieldBreak.hurt(dragon, living, source, () -> victim.hurt(source, amount));
               } else if (own && fireAxe) {
                  success = TailShieldBreak.fireAxeHit(dragon, living, source, () -> victim.hurt(source, amount));
               } else {
                  success = victim.hurt(source, amount);
               }
            } finally {
               if (previous == null) {
                  MELEE.remove();
               } else {
                  MELEE.set(previous);
               }

            }

            if (success && own) {
               if (fang) {
                  poison(living, dragon);
               }

               if (tail && dragon instanceof EntityIceDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ICE_TAIL)) {
                  freezeTail(living);
                  living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), dragon);
                  living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 2), dragon);
               }
            }

            return success;
         }
      }

      return victim.hurt(source, base);
   }

   public static boolean humanoidTail(EntityDragonBase dragon, LivingEntity victim, DamageSource source, float base) {
      return humanoidTail(dragon, victim, source, base, true, false);
   }

   static boolean humanoidTail(EntityDragonBase dragon, LivingEntity victim, DamageSource source, float base, boolean primaryHit, boolean armedSweep) {
      return humanoidTail(dragon, victim, source, base, primaryHit, armedSweep, armedSweep ? 1.75F : 1.5F);
   }

   static boolean humanoidTail(EntityDragonBase dragon, LivingEntity victim, DamageSource source, float base, boolean primaryHit, boolean armedSweep, float knockbackMultiplier) {
      boolean own = dragon.isTame() && !CompanionRelations.isAlly(dragon, victim);
      boolean fang = own && dragon instanceof EntityFireDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.FIRE_FANG);
      DragonCombatAccessories.MeleeAttempt previous = (DragonCombatAccessories.MeleeAttempt)MELEE.get();
      float rate = lifeStealRate(fang, primaryHit, armedSweep);
      MELEE.set(new DragonCombatAccessories.MeleeAttempt(dragon, victim, source, rate, false));

      boolean success;
      try {
         success = TailShieldBreak.hurt(dragon, victim, source, () -> TailSweepKnockback.hurt(victim, source, own ? base * meleeMultiplier(dragon) * tailMultiplier(dragon) : base, knockbackMultiplier));
      } finally {
         if (previous == null) {
            MELEE.remove();
         } else {
            MELEE.set(previous);
         }

      }

      if (success && own) {
         if (fang) {
            poison(victim, dragon);
         }

         if (dragon instanceof EntityIceDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ICE_TAIL)) {
            freezeTail(victim);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), dragon);
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 2), dragon);
         }
      }

      return success;
   }

   public static boolean isFireAxeHit(LivingEntity victim, DamageSource source) {
      DragonCombatAccessories.MeleeAttempt attempt = (DragonCombatAccessories.MeleeAttempt)MELEE.get();
      return attempt != null && attempt.fireAxe && attempt.victim == victim && attempt.source == source;
   }

   private static void freezeTail(LivingEntity victim) {
      if (victim.isAlive() && !(victim instanceof EntityIceDragon)) {
         com.example.dragonmaid.util.IafData.of(victim).ifPresent((data) -> {
            if (data.frozenData != null) {
               data.frozenData.setFrozen(victim, Math.max(60, data.frozenData.frozenTicks));
            }

         });
      }
   }

   public static boolean fireFang(EntityDragonBase dragon) {
      return dragon instanceof EntityFireDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.FIRE_FANG);
   }

   public static void poison(LivingEntity target, EntityDragonBase dragon) {
      if (target.isAlive() && !CompanionRelations.isAlly(dragon, target)) {
         target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), dragon);
      }

   }

   private static record MeleeAttempt(EntityDragonBase dragon, LivingEntity victim, DamageSource source, float lifeStealRate, boolean fireAxe) {
   }
}
