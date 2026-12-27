package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.egg.FireEggHatching;
import com.iafenvoy.iceandfire.render.model.ModelDragonEgg;
import com.iafenvoy.iceandfire.entity.EntityDragonEgg;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ModelDragonEgg.class})
abstract class FireEggModelMixin {
   FireEggModelMixin() {
   }

   // [PORT-FIX] CE 1.3.1 的 ModelDragonEgg.setAngles 用 BlockState.is(BlockTags.FIRE) 判断火龙蛋是否加热
   // （不再调用 BlockState#isBurning(BlockGetter, BlockPos)）；在该调用点重定向到 FireEggHatching.isHeated，
   // 恢复灵魂火 / 灵魂沙上孵化的抖动表现。
   @Redirect(
      method = {"setAngles"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"
)
   )
   private boolean dragonmaid$shakeInIncubationFire(BlockState state, TagKey<Block> tag, LivingEntity entity) {
      if (entity instanceof EntityDragonEgg egg) {
         return FireEggHatching.isHeated(egg, state, (Level)egg.level(), egg.blockPosition());
      }
      return state.is(tag);
   }
}
