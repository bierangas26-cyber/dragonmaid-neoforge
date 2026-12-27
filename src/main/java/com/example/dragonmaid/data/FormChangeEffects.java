package com.example.dragonmaid.data;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

final class FormChangeEffects {
   private FormChangeEffects() {
   }

   static void emit(EntityDragonBase dragon) {
      Level fire = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (fire instanceof ServerLevel level) {
         boolean var11 = dragon instanceof EntityFireDragon;
         boolean ice = dragon instanceof EntityIceDragon;
         double height = (double)Mth.clamp(dragon.getBbHeight(), 1.2F, 4.0F);
         double radius = (double)Mth.clamp(dragon.getBbWidth() * 0.45F, 0.45F, 1.8F);
         SimpleParticleType main = var11 ? ParticleTypes.FLAME : (ice ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK);
         SimpleParticleType accent = var11 ? ParticleTypes.LAVA : ParticleTypes.END_ROD;
         SimpleParticleType haze = var11 ? ParticleTypes.SMOKE : (ice ? ParticleTypes.CLOUD : ParticleTypes.ELECTRIC_SPARK);
         level.sendParticles(main, dragon.getX(), dragon.getY() + height * 0.5D, dragon.getZ(), 32, radius, height * 0.3D, radius, 0.045D);
         level.sendParticles(accent, dragon.getX(), dragon.getY() + height * 0.45D, dragon.getZ(), 10, radius * 0.75D, height * 0.25D, radius * 0.75D, 0.025D);
         level.sendParticles(haze, dragon.getX(), dragon.getY() + height * 0.4D, dragon.getZ(), 6, radius * 0.8D, height * 0.2D, radius * 0.8D, 0.015D);
      }
   }
}
