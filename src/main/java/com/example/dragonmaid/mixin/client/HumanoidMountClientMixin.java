package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.event.ClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Camera;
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
   // [PORT-DEGRADE task-27] shouldCancelRender / onEntityMount 注入点已随 CE 1.3.1 ClientEvents 重构删除。
   public HumanoidMountClientMixin() {
   }

   // [PORT-FIX task-33] CE 1.3.1 的 ClientEvents.onCameraSetup 是 public static void onCameraSetup(Camera)（javap 实测），
   // 静态目标 => handler 必须 static，且参数取目标方法参数（Camera）+ CallbackInfo。
   @Inject(
      method = {"onCameraSetup"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void dragonmaid$keepGroundMountCamera(Camera camera, CallbackInfo ci) {
      Player player = Minecraft.getInstance().player;
      if (player != null) {
         Entity var5 = player.getVehicle();
         if (var5 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var5;
            if (DragonForms.isHumanoid(dragon)) {
               ci.cancel();
            }
         }
      }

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
}
