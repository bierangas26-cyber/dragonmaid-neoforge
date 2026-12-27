package com.example.dragonmaid.combat;

import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class DragonArmor {
   private static final int MAX_TOTAL_ARMOR = 40;
   private static final float MAX_EFFECTIVE_ARMOR = 22.5F;
   private static final double SPECIALTY_BONUS = 0.5D;

   private DragonArmor() {
   }

   public static int totalArmor(EntityDragonBase dragon) {
      return (int)Math.min(40.0D, rawArmor(dragon));
   }

   public static float armorForDamage(EntityDragonBase dragon) {
      return specialtyBonus(dragon) > 0.0D ? (float)Math.min(40.0D, rawArmor(dragon)) : (float)totalArmor(dragon);
   }

   public static double specialtyBonus(EntityDragonBase dragon) {
      if (dragon.dragonInventory == null) {
         return 0.0D;
      } else {
         int pieces = 0;

         for(int slot = 1; slot <= 4; ++slot) {
            if (ServiceDragonArmorItem.isSpecialtyArmor(dragon.dragonInventory.getItem(slot))) {
               ++pieces;
            }
         }

         return (double)pieces * 0.5D;
      }
   }

   public static double rawArmor(EntityDragonBase dragon) {
      AttributeInstance armor = dragon.getAttribute(Attributes.ARMOR);
      if (armor == null) {
         return 0.0D;
      } else {
         double base = armor.getBaseValue();

         for(AttributeModifier modifier : armor.getModifiers(Operation.ADDITION)) {
            base += modifier.getAmount();
         }

         double value = base;

         for(AttributeModifier modifier : armor.getModifiers(Operation.MULTIPLY_BASE)) {
            value += base * modifier.getAmount();
         }

         for(AttributeModifier modifier : armor.getModifiers(Operation.MULTIPLY_TOTAL)) {
            value *= 1.0D + modifier.getAmount();
         }

         return !Double.isFinite(value) ? armor.getValue() : Math.max(0.0D, value);
      }
   }

   public static float afterArmor(float damage, float armor, float toughness) {
      float divisor = 2.0F + toughness / 4.0F;
      float effective = Math.min(22.5F, Math.max(armor * 0.2F, armor - damage / divisor));
      return damage * (1.0F - effective / 25.0F);
   }
}
