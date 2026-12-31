package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class NativeBreathAccessories {
   private static final String CHARGE_MULTIPLIER = "DragonMaidNativeChargeBreathMultiplier";
   private static final ThreadLocal<NativeBreathAccessories.Blast> ACTIVE_BLAST = new ThreadLocal<>();

   private NativeBreathAccessories() {
   }

   @SubscribeEvent
   public static void snapshotCharge(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide()
         && !event.loadedFromDisk()
         && event.getEntity() instanceof DragonChargeEntity charge
         && !(charge instanceof MiniatureLightningCharge)
         && !SafeDragonCharges.isSafe(charge)
         && charge.getOwner() instanceof DragonBaseEntity dragon
         && dragon.isTame()) {
         charge.getPersistentData().putFloat("DragonMaidNativeChargeBreathMultiplier", DragonAccessories.breathDamageMultiplier(dragon));
      }
   }

   public static float chargeMultiplier(DragonChargeEntity charge) {
      CompoundTag data = charge.getPersistentData();
      if (WorldData.contains(data, "DragonMaidNativeChargeBreathMultiplier", 5)) {
         return data.getFloatOr("DragonMaidNativeChargeBreathMultiplier", 0F);
      } else {
         return charge.getOwner() instanceof DragonBaseEntity dragon ? DragonAccessories.breathDamageMultiplier(dragon) : 1.0F;
      }
   }

   public static void withBlast(DragonChargeEntity charge, DragonBaseEntity dragon, Runnable impact) {
      NativeBreathAccessories.Blast previous = ACTIVE_BLAST.get();
      ACTIVE_BLAST.set(new NativeBreathAccessories.Blast(dragon, chargeMultiplier(charge)));

      try {
         impact.run();
      } finally {
         if (previous == null) {
            ACTIVE_BLAST.remove();
         } else {
            ACTIVE_BLAST.set(previous);
         }
      }
   }

   public static float blastMultiplier(DragonBaseEntity dragon) {
      NativeBreathAccessories.Blast blast = ACTIVE_BLAST.get();
      return blast != null && blast.dragon() == dragon ? blast.multiplier() : DragonAccessories.breathDamageMultiplier(dragon);
   }

   private static record Blast(DragonBaseEntity dragon, float multiplier) {
   }
}
