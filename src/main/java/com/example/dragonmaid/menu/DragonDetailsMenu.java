package com.example.dragonmaid.menu;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.Container;

public interface DragonDetailsMenu {
   int ACCESSORY_START = 41;
   int ACCESSORY_END = 46;

   static int accessoryX(int slot) {
      return slot < 3 ? 153 : 8;
   }

   static int accessoryY(int slot) {
      return slot < 3 ? 54 + slot * 18 : 72 + (slot - 3) * 18;
   }

   EntityDragonBase dragonmaid$viewDragon();

   Container dragonmaid$accessories();

   int dragonmaid$knowledgeLevel();

   int dragonmaid$unlockedSlots();
}
