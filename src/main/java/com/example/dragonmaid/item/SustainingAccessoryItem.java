package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.AccessoryRules;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class SustainingAccessoryItem extends DragonAccessoryItem {
   private final boolean armor;
   private final boolean regeneration;
   private final boolean ownerProtection;

   public SustainingAccessoryItem(boolean armor, boolean regeneration) {
      this(armor, regeneration, false);
   }

   public SustainingAccessoryItem(boolean armor, boolean regeneration, boolean ownerProtection) {
      this.armor = armor;
      this.regeneration = regeneration;
      this.ownerProtection = ownerProtection;
   }

   public double armorBonus(ItemStack stack, EntityDragonBase dragon) {
      return this.armor ? (double)wardingArmorBonus(dragon) : 0.0D;
   }

   public double armorToughnessBonus(ItemStack stack, EntityDragonBase dragon) {
      return this.armor ? (double)wardingToughnessBonus(dragon) : 0.0D;
   }

   static int wardingArmorBonus(EntityDragonBase dragon) {
      return AccessoryRules.wardingArmor(dragon.getDragonStage());
   }

   static int wardingToughnessBonus(EntityDragonBase dragon) {
      return AccessoryRules.wardingToughness(dragon.getDragonStage());
   }

   public boolean regeneratesHealth(ItemStack stack, EntityDragonBase dragon) {
      return this.regeneration;
   }

   public boolean preventsOwnerDamage(ItemStack stack, EntityDragonBase dragon) {
      return this.ownerProtection;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      if (this.armor) {
         tooltip.add(line("armor"));
      }

      if (this.regeneration) {
         tooltip.add(line("regeneration"));
      }

      if (this.ownerProtection) {
         tooltip.add(Component.translatable("tooltip.dragonmaid.guardian_tag.protection").withStyle(ChatFormatting.GRAY));
      }

   }

   private static Component line(String key) {
      return Component.translatable("tooltip.dragonmaid.accessory." + key).withStyle(ChatFormatting.GRAY);
   }
}
