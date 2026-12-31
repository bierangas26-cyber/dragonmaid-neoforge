package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.UUID;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class OldWorldEnderCombat {
   private static final UUID ATTACK_SPEED = UUID.fromString("34741e7e-10d1-4cc5-b05b-c5f4479e70b6");

   private OldWorldEnderCombat() {
   }

   public static double rangedDamagePercent(BoneSealBonuses bonuses) {
      int breath = bonuses.percent(BoneSealBonuses.Stat.FIRE_BREATH)
         + bonuses.percent(BoneSealBonuses.Stat.ICE_BREATH)
         + bonuses.percent(BoneSealBonuses.Stat.LIGHTNING_BREATH);
      return (double)breath / 5.0;
   }

   public static double dragonMatchupPercent(BoneSealBonuses bonuses, BoneSealBonuses.Stat stat) {
      return (double)bonuses.percent(stat) / 2.0;
   }

   private static double incomingMultiplier(Player defender, DamageSource source) {
      if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return 1.0;
      } else {
         BoneSealBonuses bonuses = BoneSealBonuses.read(OldWorldEnderCompat.equippedSeal(defender));
         if (bonuses == BoneSealBonuses.EMPTY) {
            return 1.0;
         } else {
            double multiplier = 1.0 - bonuses.fraction(BoneSealBonuses.Stat.DAMAGE_REDUCTION);
            EntityDragonBase dragon = CompanionDamage.creditedDragon(source);
            if (dragon != null && opposing(defender, dragon)) {
               if (dragon instanceof EntityFireDragon) {
                  multiplier *= 1.0 - dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.FIRE_RESISTANCE) / 100.0;
               } else if (dragon instanceof EntityIceDragon) {
                  multiplier *= 1.0 - dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.ICE_RESISTANCE) / 100.0;
               } else if (dragon instanceof EntityLightningDragon) {
                  multiplier *= 1.0 - dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.LIGHTNING_RESISTANCE) / 100.0;
               }
            }

            return multiplier;
         }
      }
   }

   static Player creditedPlayer(DamageSource source) {
      if (source.getEntity() instanceof Player player
         && !source.is(DamageTypes.THORNS)
         && !source.is(DamageTypeTags.IS_EXPLOSION)
         && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         return player;
      }

      return null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void modifyDamage(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && event.getAmount() > 0.0F) {
         DamageSource source = event.getSource();
         if (target instanceof Player defender) {
            double resistance = incomingMultiplier(defender, source);
            if (resistance != 1.0) {
               event.setAmount((float)((double)event.getAmount() * resistance));
            }
         }

         Player attacker = creditedPlayer(source);
         if (attacker != null && attacker != target) {
            BoneSealBonuses bonuses = BoneSealBonuses.read(OldWorldEnderCompat.equippedSeal(attacker));
            if (bonuses != BoneSealBonuses.EMPTY) {
               double percent = 0.0;
               if (source.is(DamageTypes.PLAYER_ATTACK)) {
                  percent = (double)bonuses.percent(BoneSealBonuses.Stat.MELEE);
               } else if (LongswordProjectiles.isProjectile(source) || source.is(DamageTypes.INDIRECT_MAGIC)) {
                  percent = rangedDamagePercent(bonuses);
               }

               if (target instanceof EntityDragonBase dragon && opposing(attacker, dragon)) {
                  if (dragon instanceof EntityFireDragon) {
                     percent += dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.AGAINST_FIRE);
                  } else if (dragon instanceof EntityIceDragon) {
                     percent += dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.AGAINST_ICE);
                  }
               }

               if (percent > 0.0) {
                  event.setAmount((float)Math.min(Float.MAX_VALUE, (double)event.getAmount() * (1.0 + percent / 100.0)));
               }
            }
         }
      }
   }

   private static boolean opposing(Player player, EntityDragonBase dragon) {
      return !player.getUUID().equals(dragon.getOwnerUUID()) && !player.isAlliedTo(dragon) && (!dragon.isTame() || dragon.getTarget() == player);
   }

   @SubscribeEvent
   public static void updateAttackSpeed(PlayerTickEvent event) {
      Player player = event.player;
      if (event.phase == Phase.END && !player.level().isClientSide && OldWorldEnderCompat.available()) {
         double bonus = (double)BoneSealBonuses.percent(OldWorldEnderCompat.equippedSeal(player), BoneSealBonuses.Stat.BREATH_RECOVERY) / 100.0;
         AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
         if (speed != null) {
            AttributeModifier previous = speed.getModifier(ATTACK_SPEED);
            if (previous == null || previous.getAmount() != bonus) {
               if (previous != null) {
                  speed.removeModifier(ATTACK_SPEED);
               }

               if (bonus > 0.0) {
                  speed.addTransientModifier(new AttributeModifier(ATTACK_SPEED, "Old World Ender seal", bonus, Operation.MULTIPLY_TOTAL));
               }
            }
         }
      }
   }
}
