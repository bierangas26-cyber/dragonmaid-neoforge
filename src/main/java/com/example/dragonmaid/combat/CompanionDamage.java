package com.example.dragonmaid.combat;

import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.example.dragonmaid.data.CompanionGrowth;
import com.example.dragonmaid.entity.DragonTridentFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class CompanionDamage {
   private CompanionDamage() {
   }

   public static double multiplier(DamageSource source) {
      EntityDragonBase dragon = creditedDragon(source);
      return dragon != null && CompanionGrowth.owned(dragon) ? configuredMultiplier(source) : 1.0D;
   }

   static EntityDragonBase creditedDragon(DamageSource source) {
      Entity attacker = source.getEntity();
      if (!(attacker instanceof EntityDragonBase) && !(attacker instanceof Projectile)) {
         attacker = source.getDirectEntity();
      }

      if (attacker instanceof Projectile projectile) {
         attacker = projectile.getOwner();
      }

      if (attacker instanceof EntityDragonBase) {
         return (EntityDragonBase)attacker;
      } else {
         Entity direct = source.getDirectEntity();
         if (direct instanceof EntityDragonBase) {
            return (EntityDragonBase)direct;
         } else {
            if (direct instanceof Projectile) {
               Projectile projectile = (Projectile)direct;
               Entity var5 = projectile.getOwner();
               if (var5 instanceof EntityDragonBase) {
                  return (EntityDragonBase)var5;
               }
            }

            return null;
         }
      }
   }

   private static double configuredMultiplier(DamageSource source) {
      CompanionBalanceConfig.Values config = CompanionBalanceConfig.values();
      if (source.is(IafDamageTypes.DRAGON_FIRE_TYPE)) {
         return config.fireDamage();
      } else if (source.is(IafDamageTypes.DRAGON_ICE_TYPE)) {
         return config.iceDamage();
      } else if (source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
         return config.lightningDamage();
      } else {
         return !source.is(DamageTypes.MOB_ATTACK) && (!source.is(DamageTypes.TRIDENT) || !(source.getDirectEntity() instanceof DragonTridentFlight)) ? 1.0D : config.meleeMultiplier();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide && !(event.getAmount() <= 0.0F) && Float.isFinite(event.getAmount())) {
         DamageSource source = event.getSource();
         EntityDragonBase dragon = creditedDragon(source);
         if (dragon != null && CompanionGrowth.owned(dragon)) {
            double factor = configuredMultiplier(source) * BoneSealCombat.outgoing(dragon, event.getEntity(), source);
            if (factor != 1.0D) {
               event.setAmount((float)Math.min((double)Float.MAX_VALUE, (double)event.getAmount() * factor));
            }

         }
      }
   }
}
