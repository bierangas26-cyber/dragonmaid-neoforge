package com.example.dragonmaid.egg;

import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.EntityDragonEgg;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class FireEggHatching {
   private FireEggHatching() {
   }

   public static FireEggHatching.ExpectedSex expected(EntityDragonEgg egg) {
      if (egg.getEggType().dragonType() != DragonType.FIRE) {
         return FireEggHatching.ExpectedSex.RANDOM;
      } else {
         BlockPos pos = egg.blockPosition();
         Level level = egg.level();
         BlockPos flame = incubationPos(egg, level.getBlockState(pos), pos);
         return expected(level.dimension(), level.getBlockState(flame).is(Blocks.SOUL_FIRE));
      }
   }

   public static BlockPos incubationPos(EntityDragonEgg egg, BlockState feet, BlockPos pos) {
      return feet.is(Blocks.SOUL_SAND) && egg.getBoundingBox().maxY > (double)pos.getY() + 1.0D ? pos.above() : pos;
   }

   public static boolean isHeated(EntityDragonEgg egg, BlockState state, BlockGetter level, BlockPos pos) {
      BlockPos flame = incubationPos(egg, state, pos);
      BlockState heat = flame.equals(pos) ? state : level.getBlockState(flame);
      return heat.isBurning(level, flame) || heat.is(Blocks.SOUL_FIRE);
   }

   public static FireEggHatching.ExpectedSex expected(ResourceKey<Level> dimension, boolean soulFire) {
      if (!soulFire) {
         return FireEggHatching.ExpectedSex.RANDOM;
      } else if (!dimension.equals(Level.OVERWORLD) && !dimension.equals(Level.END)) {
         return dimension.equals(Level.NETHER) ? FireEggHatching.ExpectedSex.FEMALE : FireEggHatching.ExpectedSex.RANDOM;
      } else {
         return FireEggHatching.ExpectedSex.MALE;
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
