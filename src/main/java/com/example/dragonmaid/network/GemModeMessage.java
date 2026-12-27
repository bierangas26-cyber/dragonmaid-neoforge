package com.example.dragonmaid.network;

import com.example.dragonmaid.item.TrinityDragonGemItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public record GemModeMessage(int menuId, int slot, ItemStack expected) {
   public static void encode(GemModeMessage m, FriendlyByteBuf b) {
      b.writeVarInt(m.menuId);
      b.writeVarInt(m.slot);
      b.writeItem(m.expected);
   }

   public static GemModeMessage decode(FriendlyByteBuf b) {
      return new GemModeMessage(b.readVarInt(), b.readVarInt(), b.readItem());
   }

   public boolean apply(ServerPlayer player) {
      if (player != null && !player.isSpectator()) {
         AbstractContainerMenu menu = player.containerMenu;
         if (menu.containerId == this.menuId && menu.stillValid(player)) {
            if (this.slot == -1) {
               ItemStack carried = menu.getCarried();
               if (carried.getItem() instanceof TrinityDragonGemItem && ItemStack.isSameItemSameTags(carried, this.expected) && carried.getCount() == this.expected.getCount()) {
                  TrinityDragonGemItem.clearDeadBinding(carried, player.serverLevel());
                  TrinityDragonGemItem.toggleMode(carried);
                  menu.setCarried(carried);
                  menu.broadcastChanges();
                  return true;
               } else {
                  return false;
               }
            } else if (this.slot >= 0 && this.slot < menu.slots.size()) {
               Slot target = menu.getSlot(this.slot);
               ItemStack stack = target.getItem();
               if (target.isActive() && target.mayPickup(player) && stack.getItem() instanceof TrinityDragonGemItem && ItemStack.isSameItemSameTags(stack, this.expected) && stack.getCount() == this.expected.getCount()) {
                  TrinityDragonGemItem.clearDeadBinding(stack, player.serverLevel());
                  TrinityDragonGemItem.toggleMode(stack);
                  target.setChanged();
                  menu.broadcastChanges();
                  return true;
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void handle(GemModeMessage m, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> m.apply(context.getSender()));
      context.setPacketHandled(true);
   }
}
