package com.example.dragonmaid.item;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.item.ItemSummoningCrystal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class TrinityDragonGemItem extends ItemSummoningCrystal {
   private static final String CONTINUOUS = "ContinuousBinding";

   public TrinityDragonGemItem() {
   }

   public static boolean continuous(ItemStack stack) {
      return stack.hasTag() && stack.getTag().getBoolean("ContinuousBinding");
   }

   public static void toggleMode(ItemStack stack) {
      stack.getOrCreateTag().putBoolean("ContinuousBinding", !continuous(stack));
   }

   public static void clearDeadBinding(ItemStack stack, ServerLevel level) {
      if (stack.hasTag()) {
         CompoundTag binding = stack.getTag().getCompound("Dragon");
         if (binding.hasUUID("DragonUUID") && GemBindingDeaths.get(level).contains(binding.getUUID("DragonUUID"))) {
            stack.removeTagKey("Dragon");
         }

      }
   }

   public InteractionResult useOn(UseOnContext context) {
      Level stack = context.getLevel();
      if (stack instanceof ServerLevel level) {
         if (context.getPlayer() != null) {
            ItemStack stackR450 = context.getItemInHand();
            clearDeadBinding(stackR450, level);
            CompoundTag saved = stackR450.getTag() == null ? null : stackR450.getTag().copy();
            boolean keep = continuous(stackR450);
            InteractionResult result = super.useOn(context);
            if (saved != null && !hasDragon(stackR450)) {
               if (keep) {
                  CompoundTag binding = saved.getCompound("Dragon");
                  if (binding.hasUUID("DragonUUID")) {
                     Entity var9 = level.getEntity(binding.getUUID("DragonUUID"));
                     if (var9 instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)var9;
                        if (!DragonForms.state(dragon).dragonmaid$isExecuted() && dragon.isAlive()) {
                           stackR450.setTag(saved);
                           dragon.setCrystalBound(true);
                           return result;
                        }
                     }
                  }

                  stackR450.getOrCreateTag().putBoolean("ContinuousBinding", true);
               } else {
                  stackR450.getOrCreateTag().putBoolean("ContinuousBinding", false);
               }
            }

            return result;
         }
      }

      return super.useOn(context);
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.dragonmaid.trinity_dragon_gem.mode." + (continuous(stack) ? "continuous" : "once")).withStyle(ChatFormatting.GOLD));
      tooltip.add(Component.translatable("tooltip.dragonmaid.trinity_dragon_gem.switch").withStyle(ChatFormatting.DARK_GRAY));
      boolean bound = hasDragon(stack);
      tooltip.add(Component.translatable("tooltip.dragonmaid.trinity_dragon_gem." + (bound ? "bound" : "unbound")).withStyle(ChatFormatting.GRAY));
      if (bound && stack.getTag() != null) {
         String name = stack.getTag().getCompound("Dragon").getString("CustomName");
         if (!name.isBlank()) {
            tooltip.add(Component.literal(name).withStyle(ChatFormatting.GRAY));
         }
      }

   }
}
