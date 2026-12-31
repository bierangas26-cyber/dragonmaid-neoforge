package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.NativeBreathAccessories;
import com.example.dragonmaid.compat.ForgeCooperation;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForgeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {IafDragonDestructionManager.class},
   remap = false
)
public abstract class DragonForgeBreathMixin {
   public DragonForgeBreathMixin() {
   }

   @Inject(
      method = {"applyDragonEffect"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void dragonmaid$skipEffect(LivingEntity target, EntityDragonBase dragon, int duration, CallbackInfo ci) {
      if (CombatLists.protectedFrom(dragon, target)) {
         ci.cancel();
      }

   }

   @Redirect(
      method = {"lambda$destroyAreaBreath$0"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/block/BlockEntityDragonForgeInput;onHitWithFlame()V",
   remap = false
)
   )
   private static void dragonmaid$youngForgeHit(BlockEntityDragonForgeInput input, Level level, boolean canBreakBlocks, EntityDragonBase dragon, BlockPos pos) {
      ForgeCooperation.fuelNative(input, dragon);
   }

   @Redirect(
      method = {"lambda$destroyAreaBreath$1"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/block/BlockEntityDragonForgeInput;onHitWithFlame()V",
   remap = false
)
   )
   private static void dragonmaid$adultForgeHit(BlockEntityDragonForgeInput input, Level level, boolean canBreakBlocks, BlockPos center, float radiusSquared, EntityDragonBase dragon, BlockPos pos) {
      ForgeCooperation.fuelNative(input, dragon);
   }

   @Redirect(
      method = {"lambda$destroyAreaBreath$2"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
   remap = true
)
   )
   private static boolean dragonmaid$nativeBreathPoison(LivingEntity victim, DamageSource source, float amount, EntityDragonBase dragon, DamageSource capturedSource, float capturedDamage, int duration, LivingEntity capturedTarget) {
      if (CombatLists.protectedFrom(dragon, victim)) {
         return false;
      } else {
         boolean hit = victim.hurt(source, amount * DragonAccessories.breathDamageMultiplier(dragon));
         if (hit && DragonCombatAccessories.fireFang(dragon)) {
            DragonCombatAccessories.poison(victim, dragon);
         }

         return hit;
      }
   }

   @Redirect(
      method = {"lambda$destroyAreaCharge$5"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
   remap = true
)
   )
   private static boolean dragonmaid$nativeChargeBlast(LivingEntity victim, DamageSource source, float amount, EntityDragonBase dragon, DamageSource capturedSource, float capturedDamage, int duration, LivingEntity capturedTarget) {
      return !CombatLists.protectedFrom(dragon, victim) && victim.hurt(source, amount * NativeBreathAccessories.blastMultiplier(dragon));
   }
}
