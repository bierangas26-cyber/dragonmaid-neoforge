package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.MountedDragonInventoryInput;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.util.ICustomMoveController;
import com.iafenvoy.iceandfire.event.ClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ClientEvents.class},
   remap = false
)
public abstract class HumanoidMountClientMixin {
   private static boolean dragonmaid$isHumanoidMount() {
      Player player = Minecraft.getInstance().player;
      return player != null && player.getVehicle() instanceof EntityDragonBase dragon && DragonForms.isHumanoid(dragon);
   }

   // Before CE 1.3.4, camera movement was applied directly in onCameraSetup.
   @Inject(method = "onCameraSetup", at = @At("HEAD"), cancellable = true, require = 0)
   private static void dragonmaid$keepGroundMountCamera(Camera camera, CallbackInfo ci) {
      if (dragonmaid$isHumanoidMount()) ci.cancel();
   }

   @Inject(method = "dragonCameraDistance", at = @At("HEAD"), cancellable = true, require = 0)
   private static void dragonmaid$keepGroundDistance(double distance, CallbackInfoReturnable<Double> cir) {
      if (dragonmaid$isHumanoidMount()) cir.setReturnValue(distance);
   }

   @Inject(method = "isAdjustingCamera", at = @At("HEAD"), cancellable = true, require = 0)
   private static void dragonmaid$keepGroundScroll(Minecraft client, CallbackInfoReturnable<Boolean> cir) {
      if (dragonmaid$isHumanoidMount()) cir.setReturnValue(false);
   }

   // [PORT-FIX task-33] onLivingUpdate 同样是 public static void onLivingUpdate(LivingEntity)，
   // @Redirect 的 handler 也必须 static（参数只取被重定向调用 Player.getVehicle() 的接收者）。
   @Redirect(
      method = {"onLivingUpdate"},
      at = @At(
   value = "INVOKE",
   ordinal = 0,
   remap = true,
   target = "Lnet/minecraft/world/entity/player/Player;getVehicle()Lnet/minecraft/world/entity/Entity;"
)
   )
   private static Entity dragonmaid$skipDragonFlightControls(Player player) {
      Entity mount = player.getVehicle();
      if (mount instanceof EntityDragonBase dragon) {
         if (DragonForms.isHumanoid(dragon)) {
            return null;
         }
      }

      return mount;
   }

   @Redirect(
      method = {"onLivingUpdate"},
      at = @At(
   value = "INVOKE",
   ordinal = 1,
   remap = false,
   target = "Lcom/iafenvoy/iceandfire/entity/util/ICustomMoveController;dismount(Z)V"
)
   )
   private static void dragonmaid$reserveRidingSneakForInventory(ICustomMoveController controller, boolean dismount) {
      controller.dismount(MountedDragonInventoryInput.nativeDismount(controller, dismount));
   }
}
