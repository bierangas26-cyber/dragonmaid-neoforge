package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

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
      if (!event.getLevel().isClientSide
         && !event.loadedFromDisk()
         && event.getEntity() instanceof EntityDragonCharge charge
         && !(charge instanceof MiniatureLightningCharge)
         && !SafeDragonCharges.isSafe(charge)
         && charge.getOwner() instanceof EntityDragonBase dragon
         && dragon.isTame()) {
         charge.getPersistentData().putFloat("DragonMaidNativeChargeBreathMultiplier", DragonAccessories.breathDamageMultiplier(dragon));
      }
   }

   public static float chargeMultiplier(EntityDragonCharge charge) {
      CompoundTag data = charge.getPersistentData();
      if (data.contains("DragonMaidNativeChargeBreathMultiplier", 5)) {
         return data.getFloat("DragonMaidNativeChargeBreathMultiplier");
      } else {
         return charge.getOwner() instanceof EntityDragonBase dragon ? DragonAccessories.breathDamageMultiplier(dragon) : 1.0F;
      }
   }

   public static void withBlast(EntityDragonCharge charge, EntityDragonBase dragon, Runnable impact) {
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

   public static float blastMultiplier(EntityDragonBase dragon) {
      NativeBreathAccessories.Blast blast = ACTIVE_BLAST.get();
      return blast != null && blast.dragon() == dragon ? blast.multiplier() : DragonAccessories.breathDamageMultiplier(dragon);
   }

   private static record Blast(EntityDragonBase dragon, float multiplier) {
   }
}
