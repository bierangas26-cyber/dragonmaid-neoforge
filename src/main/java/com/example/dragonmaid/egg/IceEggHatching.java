package com.example.dragonmaid.egg;

import com.iafenvoy.iceandfire.registry.IafBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class IceEggHatching {
   private IceEggHatching() {
   }

   public static IceEggHatching.ExpectedSex expected(BlockGetter level, BlockPos eggPos) {
      BlockState support = level.getBlockState(eggPos.below());
      if (support.is((Block)IafBlocks.DRAGON_ICE.get())) {
         return IceEggHatching.ExpectedSex.MALE;
      } else {
         return support.is(Blocks.BLUE_ICE) ? IceEggHatching.ExpectedSex.FEMALE : IceEggHatching.ExpectedSex.RANDOM;
      }
   }

   public static enum ExpectedSex {
      MALE,
      FEMALE,
      RANDOM;

      private ExpectedSex() {
      }
   }
}
