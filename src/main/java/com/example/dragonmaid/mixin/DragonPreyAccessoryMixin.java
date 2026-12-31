package com.example.dragonmaid.mixin;

import net.minecraft.server.level.ServerLevel;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({DragonBaseEntity.class})
public abstract class DragonPreyAccessoryMixin {
   @Redirect(
      method = {"updatePreyInMouth"},
      remap = false,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
         remap = true
      )
   )
   private boolean dragonmaid$preyMelee(Entity victim, ServerLevel level, DamageSource source, float amount) {
      return DragonCombatAccessories.melee((DragonBaseEntity)(Object)this, victim, source, amount, false);
   }
}
