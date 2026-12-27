package com.example.dragonmaid.command;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class CompanionTeleport {
   private static final String KEY = "DragonMaidDisableAutoTeleport";

   private CompanionTeleport() {
   }

   public static boolean enabled(Player player) {
      return !player.getPersistentData().getCompound("PlayerPersisted").getBoolean("DragonMaidDisableAutoTeleport");
   }

   public static boolean allowed(EntityDragonBase dragon) {
      LivingEntity var2 = dragon.getOwner();
      if (var2 instanceof Player player) {
         if (!enabled(player)) {
            return false;
         }
      }

      return true;
   }

   public static void set(Player player, boolean enabled) {
      CompoundTag data = player.getPersistentData().getCompound("PlayerPersisted");
      if (enabled) {
         data.remove("DragonMaidDisableAutoTeleport");
      } else {
         data.putBoolean("DragonMaidDisableAutoTeleport", true);
      }

      player.getPersistentData().put("PlayerPersisted", data);
   }
}
