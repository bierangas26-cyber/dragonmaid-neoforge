package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.LivingSealImprint;
import com.example.dragonmaid.compat.OldWorldEnderCompat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class LivingMemorySealItem extends AncestralBoneSealItem {
   private static final String TOOLTIP = "tooltip.dragonmaid.living_bone_seal.";

   public LivingMemorySealItem() {
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(Component.translatable("tooltip.dragonmaid.living_bone_seal.anvil").withStyle(ChatFormatting.GRAY));
      if (appendImprints(stack, tooltip)) {
         appendBonuses(stack, tooltip);
         if (OldWorldEnderCompat.available()) {
            tooltip.accept(Component.translatable("tooltip.dragonmaid.living_bone_seal.ritual").withStyle(ChatFormatting.DARK_PURPLE));
         }
      }
   }

   static boolean appendImprints(ItemStack stack, java.util.function.Consumer<Component> tooltip) {
      int imprints = LivingSealImprint.unlockedMask(stack);
      if (imprints != 0) {
         tooltip.accept(
            Component.translatable("tooltip.dragonmaid.living_bone_seal.unlocked", new Object[]{Integer.bitCount(imprints)}).withStyle(ChatFormatting.GOLD)
         );
      }

      if (!showDetails()) {
         tooltip.accept(Component.translatable("tooltip.dragonmaid.living_bone_seal.details").withStyle(ChatFormatting.DARK_GRAY));
         return false;
      } else {
         for (LivingSealImprint imprint : LivingSealImprint.values()) {
            if (imprint.in(imprints)) {
               tooltip.accept(
                  Component.translatable(imprint.translationKey())
                     .withStyle(ChatFormatting.GOLD)
                     .append(": ")
                     .append(Component.translatable(imprint.translationKey() + ".description"))
               );
            }
         }

         return true;
      }
   }
}
