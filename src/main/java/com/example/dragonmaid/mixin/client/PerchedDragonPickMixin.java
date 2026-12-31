package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.movement.MiniaturePerch;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonPartEntity;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({GameRenderer.class})
abstract class PerchedDragonPickMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   PerchedDragonPickMixin() {
   }

   @ModifyArg(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"
      ),
      index = 4
   )
   private Predicate<Entity> dragonmaid$ignoreCarriedDragons(Predicate<Entity> eligible) {
      Player player = this.minecraft.player;
      return player != null && this.minecraft.getCameraEntity() == player && player.isVehicle()
         ? entity -> eligible.test(entity) && !dragonmaid$isCarriedDragonOrPart(player, entity)
         : eligible;
   }

   @Unique
   private static boolean dragonmaid$isCarriedDragonOrPart(Player player, Entity entity) {
      if (entity instanceof DragonBaseEntity dragon) {
         return MiniaturePerch.isCarriedBy(player, dragon);
      } else {
         return entity instanceof DragonPartEntity part && MiniaturePerch.isCarriedBy(player, part.getParent());
      }
   }
}
