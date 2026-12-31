package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
abstract class MountedDragonInventoryMixin {
   @Shadow
   public ServerPlayer player;

   MountedDragonInventoryMixin() {
   }

   @Inject(
      method = {"handlePlayerCommand"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V",
         shift = Shift.AFTER
      )},
      cancellable = true
   )
   private void dragonmaid$openRiddenDragonInventory(ServerboundPlayerCommandPacket packet, CallbackInfo ci) {
      if (packet.getAction() == Action.OPEN_INVENTORY && this.player.containerMenu == this.player.inventoryMenu) {
         EntityDragonBase dragon = DragonForms.managedMount(this.player);
         if (dragon != null) {
            this.player.setShiftKeyDown(false);
            dragon.openInventory(this.player);
            ci.cancel();
         }
      }
   }
}
