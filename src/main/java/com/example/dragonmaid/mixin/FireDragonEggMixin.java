package com.example.dragonmaid.mixin;

import com.example.dragonmaid.egg.FireEggHatching;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.EntityDragonEgg;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({EntityDragonEgg.class})
abstract class FireDragonEggMixin {
   @Unique
   private FireEggHatching.ExpectedSex dragonmaid$hatchingSex;

   FireDragonEggMixin() {
   }

   // [PORT-FIX task-30] CE 1.3.1 的 updateEggCondition 不再调用 BlockState.isBurning(BlockGetter,BlockPos)（1.20.1 已无该成员），
   // 字节码显示改调 Uranus 的静态 BlockUtil.isBurning(BlockState)；按新 owner/描述符重新定位。
   @Redirect(
      method = {"updateEggCondition"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/uranus/object/BlockUtil;isBurning(Lnet/minecraft/world/level/block/state/BlockState;)Z",
   remap = false
)
   )
   private boolean dragonmaid$useIncubationBlock(BlockState state) {
      EntityDragonEgg egg = (EntityDragonEgg)(Object)this;
      return FireEggHatching.isHeated(egg, state, (Level)egg.level(), egg.blockPosition());
   }

   @ModifyArg(
      method = {"updateEggCondition"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z",
   ordinal = 1,
   remap = true
),
      index = 0
   )
   private BlockPos dragonmaid$clearIncubationBlock(BlockPos pos) {
      EntityDragonEgg egg = (EntityDragonEgg)(Object)this;
      if (egg.getEggType().dragonType() != DragonType.FIRE) {
         return pos;
      } else {
         Level level = (Level)egg.level();
         BlockPos flame = FireEggHatching.incubationPos(egg, level.getBlockState(pos), pos);
         this.dragonmaid$hatchingSex = FireEggHatching.expected(level.dimension(), level.getBlockState(flame).is(Blocks.SOUL_FIRE));
         return flame;
      }
   }

   @ModifyArg(
      method = {"updateEggCondition"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;setGender(Z)V",
   remap = false
),
      index = 0
   )
   private boolean dragonmaid$hatchingGender(boolean vanillaRandom) {
      FireEggHatching.ExpectedSex expected = this.dragonmaid$hatchingSex;
      this.dragonmaid$hatchingSex = null;
      if (expected == FireEggHatching.ExpectedSex.MALE) {
         return true;
      } else {
         return expected == FireEggHatching.ExpectedSex.FEMALE ? false : vanillaRandom;
      }
   }
}
