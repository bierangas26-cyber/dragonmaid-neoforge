package com.example.dragonmaid.menu;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DragonEquipmentSlots {
   private DragonEquipmentSlots() {
   }

   public static Slot gear(Container inventory, final int gearIndex, int x, int y, final BooleanSupplier valid) {
      return new Slot(inventory, gearIndex, x, y) {
         public boolean mayPlace(ItemStack stack) {
            if (valid.getAsBoolean() && !stack.isEmpty()) {
               if (gearIndex == 0) {
                  if (stack.getItem() instanceof BannerItem) {
                     return true;
                  }
               } else {
                  Item var3 = stack.getItem();
                  if (var3 instanceof ItemDragonArmor) {
                     ItemDragonArmor armor = (ItemDragonArmor)var3;
                     if (armor.dragonSlot.ordinal() == gearIndex - 1) {
                        return true;
                     }
                  }
               }
            }

            return false;
         }

         public boolean mayPickup(Player player) {
            return valid.getAsBoolean();
         }
      };
   }

   public static Slot accessory(final Container inventory, final int accessoryIndex, int x, int y, final EntityDragonBase dragon, final IntSupplier unlocked, final BooleanSupplier valid) {
      return new Slot(inventory, accessoryIndex, x, y) {
         public boolean isActive() {
            return accessoryIndex < unlocked.getAsInt();
         }

         public boolean mayPlace(ItemStack stack) {
            return this.isActive() && valid.getAsBoolean() && DragonAccessories.accepts(stack, dragon, inventory, unlocked.getAsInt(), accessoryIndex);
         }

         public boolean mayPickup(Player player) {
            return this.isActive() && valid.getAsBoolean();
         }

         public int getMaxStackSize() {
            return 1;
         }

         public int getMaxStackSize(ItemStack stack) {
            return 1;
         }
      };
   }
}
