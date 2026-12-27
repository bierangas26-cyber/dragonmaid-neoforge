package com.example.dragonmaid.item;

import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class DragonBloodBladeItem extends CompanionBladeItem {
   private final Supplier<Item> originalSword;

   DragonBloodBladeItem(Tier tier, boolean longsword, Supplier<Item> originalSword) {
      super(tier, longsword, longsword ? 0.6F : 0.0F, false);
      this.originalSword = originalSword;
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
      return ((Item)this.originalSword.get()).hurtEnemy(stack, victim, attacker);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flags) {
      ((Item)this.originalSword.get()).appendHoverText(stack, level, tooltip, flags);
   }

   public boolean isFoil(ItemStack stack) {
      return ((Item)this.originalSword.get()).isFoil(stack);
   }
}
