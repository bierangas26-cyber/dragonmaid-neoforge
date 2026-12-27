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
      Entity attacker = source.getEntity();
      if (!(attacker instanceof EntityDragonBase)) {
         attacker = source.getDirectEntity();
      }

      if (attacker instanceof Projectile projectile) {
         attacker = projectile.getOwner();
      }

      if (attacker instanceof EntityDragonBase dragon) {
         if (CompanionGrowth.owned(dragon)) {
            CompanionBalanceConfig.Values config = CompanionBalanceConfig.values();
            if (source.is(IafDamageTypes.DRAGON_FIRE_TYPE)) {
               return config.fireDamage();
            }

            if (source.is(IafDamageTypes.DRAGON_ICE_TYPE)) {
               return config.iceDamage();
            }

            if (source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
               return config.lightningDamage();
            }

            if (!source.is(DamageTypes.MOB_ATTACK) && (!source.is(DamageTypes.TRIDENT) || !(source.getDirectEntity() instanceof DragonTridentFlight))) {
               return 1.0D;
            }

            return config.meleeMultiplier();
         }
      }

      return 1.0D;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void hurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide && !(event.getAmount() <= 0.0F) && Float.isFinite(event.getAmount())) {
         double factor = multiplier(event.getSource());
         if (factor != 1.0D) {
            event.setAmount((float)Math.min((double)Float.MAX_VALUE, (double)event.getAmount() * factor));
         }

      }
   }
}
