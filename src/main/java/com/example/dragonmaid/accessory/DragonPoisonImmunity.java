package com.example.dragonmaid.accessory;

import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event.Result;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonPoisonImmunity {
   private DragonPoisonImmunity() {
   }

   @SubscribeEvent
   public static void onApplicable(MobEffectEvent.Applicable event) {
      if (event.getEffectInstance().getEffect() == MobEffects.POISON) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof EntityFireDragon) {
            EntityFireDragon dragon = (EntityFireDragon)var2;
            if (DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.FIRE_FANG)) {
               event.setResult(Result.DENY);
            }
         }
      }

   }
}
