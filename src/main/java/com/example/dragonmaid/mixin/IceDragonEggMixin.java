package com.example.dragonmaid.mixin;

import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.egg.IceEggHatching;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.block.BlockEntityEggInIce;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({BlockEntityEggInIce.class})
abstract class IceDragonEggMixin {
   IceDragonEggMixin() {
   }

   @Redirect(
      method = {"tickEgg"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityIceDragon;setGender(Z)V",
   remap = false
)
   )
   private static void dragonmaid$hatchGender(EntityIceDragon dragon, boolean vanillaRandom, Level level, BlockPos pos, BlockState state, BlockEntityEggInIce egg) {
      boolean var10000;
      switch (IceEggHatching.expected(level, pos)) {
         case MALE:
            var10000 = true;
            break;
         case FEMALE:
            var10000 = false;
            break;
         case RANDOM:
            var10000 = vanillaRandom;
            break;
         default:
            throw new IncompatibleClassChangeError();
      }

      boolean male = var10000;
      dragon.setGender(male);
      Appearance.hatch(dragon);
   }
}
