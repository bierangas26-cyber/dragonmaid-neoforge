package com.example.dragonmaid.item;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.iafenvoy.iceandfire.data.DragonArmorPart;

public class ServiceDragonArmorItem extends ItemDragonArmor {
   public static final int UNDYED_COLOR = 16777215;
   private final ServiceDragonArmorItem.Style style;

   public static int dyeColor(ItemStack stack) {
      Item var2 = stack.getItem();
      int var10000;
      if (var2 instanceof ServiceDragonArmorItem.Dyeable armor) {
         var10000 = armor.getColor(stack) & 16777215;
      } else {
         var10000 = 16777215;
      }

      return var10000;
   }

   public ServiceDragonArmorItem(ServiceDragonArmorItem.Style style, int dragonSlot) {
      super(DragonArmorMaterial.SILVER, DragonArmorPart.values()[requireSlot(dragonSlot)]);
      this.style = style;
   }

   private static int requireSlot(int slot) {
      if (slot >= 0 && slot <= 3) {
         return slot;
      } else {
         throw new IllegalArgumentException("Dragon armor slot must be between 0 and 3: " + slot);
      }
   }

   public String getDescriptionId() {
      return this.getOrCreateDescriptionId();
   }

   public static ServiceDragonArmorItem.Style styleOf(ItemStack stack) {
      Item var2 = stack.getItem();
      ServiceDragonArmorItem.Style var10000;
      if (var2 instanceof ServiceDragonArmorItem armor) {
         var10000 = armor.style;
      } else {
         var10000 = null;
      }

      return var10000;
   }

   public static ServiceDragonArmorItem.Style styleOf(ItemStack stack, EntityDragonBase dragon) {
      ServiceDragonArmorItem.Style style = styleOf(stack);
      if (style == null) {
         return null;
      } else {
         ServiceDragonArmorItem.Style var10000;
         switch (style) {
            case VIKING:
               var10000 = dragon instanceof EntityFireDragon ? style : null;
               break;
            case FROSTSILVER:
               var10000 = dragon instanceof EntityIceDragon ? style : null;
               break;
            default:
               var10000 = style;
         }

         return var10000;
      }
   }

   public static boolean isSpecialtyArmor(ItemStack stack) {
      Item var2 = stack.getItem();
      if (var2 instanceof ServiceDragonArmorItem armor) {
         if (armor.style != ServiceDragonArmorItem.Style.SERVICE) {
            return true;
         }
      }

      return false;
   }

   public static final class Dyeable extends ServiceDragonArmorItem implements DyeableLeatherItem {
      public Dyeable(int dragonSlot) {
         super(ServiceDragonArmorItem.Style.SERVICE, dragonSlot);
      }

      public int getColor(ItemStack stack) {
         return this.hasCustomColor(stack) ? DyeableLeatherItem.super.getColor(stack) : 16777215;
      }
   }

   public static enum Style {
      SERVICE,
      KIMONO,
      XIA,
      VIKING,
      FROSTSILVER;

      private Style() {
      }
   }
}
