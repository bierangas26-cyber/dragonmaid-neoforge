package com.example.dragonmaid.mixin;

import com.example.dragonmaid.movement.HumanoidFlight;
import com.example.dragonmaid.movement.PerchFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
abstract class PerchFloatingCheckMixin {
   @Shadow
   public ServerPlayer player;
   @Shadow
   private double lastGoodY;
   @Shadow
   private boolean clientIsFloating;
   @Shadow
   private boolean clientVehicleIsFloating;

   PerchFloatingCheckMixin() {
   }

   @Inject(
      method = {"handleMovePlayer"},
      at = {@At(
   value = "FIELD",
   target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;clientIsFloating:Z",
   opcode = 181,
   shift = Shift.AFTER
)},
      require = 1,
      allow = 1
   )
   private void dragonmaid$allowCarriedMovement(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
      if (this.clientIsFloating && this.player.isVehicle() && PerchFlight.allowsFloating(this.player, packet.getY(this.lastGoodY) - this.lastGoodY)) {
         this.clientIsFloating = false;
      }

   }

   @Inject(
      method = {"handleMoveVehicle"},
      at = {@At(
   value = "FIELD",
   target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;clientVehicleIsFloating:Z",
   opcode = 181,
   shift = Shift.AFTER
)},
      require = 1,
      allow = 1
   )
   private void dragonmaid$allowHumanoidFlight(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
      if (this.clientVehicleIsFloating) {
         Entity var4 = this.player.getVehicle();
         if (var4 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var4;
            if (HumanoidFlight.airborne(dragon) && HumanoidFlight.validPilot(dragon, this.player)) {
               this.clientVehicleIsFloating = false;
            }
         }
      }

   }
}
