package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.data.CompanionGrowth;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.uranus.animation.AnimationHandler;
import com.iafenvoy.uranus.animation.IAnimatedEntity;
import com.iafenvoy.uranus.animation.Animation;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.UUID;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

public final class BoneSealCombat {
   private BoneSealCombat() {
   }

   public static double outgoing(EntityDragonBase attacker, LivingEntity target, DamageSource source) {
      BoneSealBonuses bonuses = DragonAccessories.boneSeal(attacker);
      if (bonuses == BoneSealBonuses.EMPTY) {
         return 1.0;
      } else {
         double damage = 1.0;
         if (source.is(IafDamageTypes.DRAGON_FIRE_TYPE)) {
            damage += bonuses.fraction(BoneSealBonuses.Stat.FIRE_BREATH);
         } else if (source.is(IafDamageTypes.DRAGON_ICE_TYPE)) {
            damage += bonuses.fraction(BoneSealBonuses.Stat.ICE_BREATH);
         } else if (source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
            damage += bonuses.fraction(BoneSealBonuses.Stat.LIGHTNING_BREATH);
         } else if (source.is(DamageTypes.MOB_ATTACK)) {
            damage += bonuses.fraction(BoneSealBonuses.Stat.MELEE);
         }

         if (target instanceof EntityDragonBase other && opposing(attacker, other)) {
            if (other instanceof EntityFireDragon) {
               damage *= 1.0 + bonuses.fraction(BoneSealBonuses.Stat.AGAINST_FIRE);
            } else if (other instanceof EntityIceDragon) {
               damage *= 1.0 + bonuses.fraction(BoneSealBonuses.Stat.AGAINST_ICE);
            }
         }

         return damage;
      }
   }

   public static double incoming(EntityDragonBase defender, DamageSource source) {
      if (CompanionGrowth.owned(defender) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         BoneSealBonuses bonuses = DragonAccessories.boneSeal(defender);
         if (bonuses == BoneSealBonuses.EMPTY) {
            return 1.0;
         } else {
            double damage = 1.0 - bonuses.fraction(BoneSealBonuses.Stat.DAMAGE_REDUCTION);
            EntityDragonBase attacker = CompanionDamage.creditedDragon(source);
            if (attacker != null && opposing(defender, attacker)) {
               if (attacker instanceof EntityFireDragon) {
                  damage *= 1.0 - bonuses.fraction(BoneSealBonuses.Stat.FIRE_RESISTANCE);
               } else if (attacker instanceof EntityIceDragon) {
                  damage *= 1.0 - bonuses.fraction(BoneSealBonuses.Stat.ICE_RESISTANCE);
               } else if (attacker instanceof EntityLightningDragon) {
                  damage *= 1.0 - bonuses.fraction(BoneSealBonuses.Stat.LIGHTNING_RESISTANCE);
               }
            }

            return damage;
         }
      } else {
         return 1.0;
      }
   }

   private static boolean opposing(EntityDragonBase dragon, EntityDragonBase other) {
      UUID owner = dragon.getOwnerUUID();
      return dragon != other
         && com.example.dragonmaid.util.DragonLevels.of(dragon) == other.level()
         && (owner == null || !owner.equals(other.getOwnerUUID()))
         && !dragon.isAlliedTo(other.getTeam());
   }

   public static int recoverySpeed(EntityDragonBase dragon) {
      return CompanionGrowth.owned(dragon) ? DragonAccessories.boneSeal(dragon).percent(BoneSealBonuses.Stat.BREATH_RECOVERY) : 0;
   }

   public static int recoveryTicks(EntityDragonBase dragon, int baseTicks) {
      int rate = 100 + recoverySpeed(dragon);
      return (int)(((long)baseTicks * 100L + (long)rate - 1L) / (long)rate);
   }

   public static void nativeChargeRecovery(IAnimatedEntity entity, Animation animation, int tick) {
      int releaseTick = 20;
      if (animation == EntityDragonBase.ANIMATION_FIRECHARGE
         && tick > releaseTick
         && entity instanceof EntityDragonBase dragon
         && !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide
         && !DragonForms.isHumanoid(dragon)
         && !MiniatureForm.isMatureMini(dragon)) {
         int original = animation.getDuration() - releaseTick;
         int shortened = recoveryTicks(dragon, DragonAccessories.breathRecoveryTicks(dragon, original));
         if (shortened < original && tick >= releaseTick + shortened) {
            AnimationHandler.INSTANCE.sendAnimationMessage(dragon, EntityDragonBase.NO_ANIMATION);
            dragon.setAnimationTick(0);
         }
      }
   }
}
