package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import net.minecraft.world.item.Item;

public class DragonAccessoryItem extends Item implements DragonAccessoryBehavior {
   public DragonAccessoryItem() {
      super((new Item.Properties()).stacksTo(1));
   }
}
