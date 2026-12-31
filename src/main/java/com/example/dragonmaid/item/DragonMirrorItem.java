package com.example.dragonmaid.item;

import com.example.dragonmaid.network.WardrobeMessages;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class DragonMirrorItem extends Item {
   public DragonMirrorItem() {
      super(new Properties().durability(3));
   }

   public boolean isEnchantable(ItemStack stack) {
      return false;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (target instanceof DragonBaseEntity dragon) {
         if (player instanceof ServerPlayer owner && !WardrobeMessages.open(owner, dragon, hand)) {
            owner.sendOverlayMessage(Component.translatable("wardrobe.dragonmaid.unavailable"));
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(Component.translatable("wardrobe.dragonmaid.use"));
      tooltip.accept(Component.translatable("wardrobe.dragonmaid.uses", new Object[]{this.getMaxDamage(stack) - stack.getDamageValue()}));
   }
}
