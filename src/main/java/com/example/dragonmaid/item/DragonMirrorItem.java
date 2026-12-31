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
      super(new Properties().durability(3).setNoRepair());
   }

   public boolean isEnchantable(ItemStack stack) {
      return false;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (target instanceof DragonBaseEntity dragon) {
         if (player instanceof ServerPlayer owner && !WardrobeMessages.open(owner, dragon, hand)) {
            owner.displayClientMessage(Component.translatable("wardrobe.dragonmaid.unavailable"), true);
         }

         return InteractionResult.sidedSuccess(player.level().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("wardrobe.dragonmaid.use"));
      tooltip.add(Component.translatable("wardrobe.dragonmaid.uses", new Object[]{this.getMaxDamage(stack) - stack.getDamageValue()}));
   }
}
