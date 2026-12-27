package com.example.dragonmaid.item;

import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.entity.ReinforcedHornItemEntity;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.item.ItemDragonHorn;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ReinforcedDragonHornItem extends ItemDragonHorn {
   public ReinforcedDragonHornItem() {
   }

   public void onCraftedBy(ItemStack stack, Level level, Player player) {
   }

   public boolean isFireResistant() {
      return true;
   }

   public boolean hasCustomEntity(ItemStack stack) {
      return true;
   }

   public Entity createEntity(Level level, Entity original, ItemStack stack) {
      ReinforcedHornItemEntity var10000;
      if (original instanceof ItemEntity item) {
         var10000 = ReinforcedHornItemEntity.fromDrop(level, item, stack);
      } else {
         var10000 = null;
      }

      return var10000;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (!player.isSpectator() && hand == InteractionHand.MAIN_HAND && target instanceof EntityDragonBase dragon) {
         if (dragon.isOwnedBy(player)) {
            if (HumanoidLife.isInjured(dragon)) {
               if (!player.level().isClientSide) {
                  player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_horn"), true);
               }

               return InteractionResult.FAIL;
            }

            if (dragon.isAlive() && !dragon.isModelDead() && player.getItemInHand(hand).getOrCreateTag().getCompound("EntityTag").isEmpty()) {
               if (player.level().isClientSide) {
                  return InteractionResult.SUCCESS;
               }

               return super.interactLivingEntity(stack, player, target, hand);
            }

            return InteractionResult.FAIL;
         }
      }

      return InteractionResult.FAIL;
   }

   public InteractionResult useOn(UseOnContext context) {
      if ((context.getPlayer() == null || !context.getPlayer().isSpectator()) && context.getClickedFace() == Direction.UP) {
         return context.getLevel().isClientSide ? InteractionResult.SUCCESS : super.useOn(context);
      } else {
         return InteractionResult.FAIL;
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      tooltip.add(Component.translatable("tooltip.dragonmaid.reinforced_dragon_horn").withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("tooltip.dragonmaid.reinforced_dragon_horn.retrieval").withStyle(ChatFormatting.GRAY));
   }
}
