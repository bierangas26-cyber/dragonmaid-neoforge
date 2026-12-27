package com.example.dragonmaid.petrification;

import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.registry.IafEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class OwnedStoneProtection {
   private OwnedStoneProtection() {
   }

   public static boolean protects(EntityStoneStatue statue) {
      EntityType<?> type = statue.getTrappedEntityType();
      if (type != IafEntities.FIRE_DRAGON.get() && type != IafEntities.ICE_DRAGON.get() && type != IafEntities.LIGHTNING_DRAGON.get()) {
         return false;
      } else {
         CompoundTag trapped = statue.getTrappedTag();
         return hasOwner(trapped, "Owner") || hasOwner(trapped, "OwnerUUID");
      }
   }

   private static boolean hasOwner(CompoundTag data, String key) {
      return data.hasUUID(key) || data.contains(key, 8) && !data.getString(key).isBlank();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void preventMining(AttackEntityEvent event) {
      Entity var2 = event.getTarget();
      if (var2 instanceof EntityStoneStatue statue) {
         if (protects(statue)) {
            event.setCanceled(true);
         }
      }

   }
}
