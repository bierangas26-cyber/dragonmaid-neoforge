package com.example.dragonmaid.client;

import com.example.dragonmaid.particle.ModParticles;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class BreathVisuals {
   private static final BreathFxBudget BUDGET = new BreathFxBudget();
   private static final BreathImpactQueue<BreathVisuals.Impact> IMPACTS = new BreathImpactQueue();
   private static final List<BreathVisuals.Remnant> REMNANTS = new ArrayList();
   private static final List<BreathVisuals.NativeLava> NATIVE_LAVA = new ArrayList();
   private static final List<BreathVisuals.NativeLava> FIRE_STREAM = new ArrayList();
   private static long lavaCleanupTick = Long.MIN_VALUE;
   static final ParticleOptions ICE_CHIP = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
   private static ClientLevel world;

   private BreathVisuals() {
   }

   static int quality() {
      return ((ParticleStatus)Minecraft.getInstance().options.particles().get()).getId();
   }

   static void begin(ClientLevel level) {
      if (world != level) {
         REMNANTS.clear();
         IMPACTS.clear();
         NATIVE_LAVA.clear();
         FIRE_STREAM.clear();
         lavaCleanupTick = Long.MIN_VALUE;
         BUDGET.reset();
         world = level;
      }

      if (level != null) {
         BUDGET.begin(level.getGameTime(), quality());
         if (lavaCleanupTick != level.getGameTime()) {
            NATIVE_LAVA.removeIf((entry) -> !entry.particle.isAlive() || level.getGameTime() > entry.expires);
            FIRE_STREAM.removeIf((entry) -> !entry.particle.isAlive() || level.getGameTime() > entry.expires);
            lavaCleanupTick = level.getGameTime();
         }
      }

   }

   static boolean ray(ClientLevel level) {
      begin(level);
      return BUDGET.ray();
   }

   static boolean streamAvailable(ClientLevel level) {
      begin(level);
      return BUDGET.available(false);
   }

   static boolean near(Vec3 point, double radius) {
      return distanceSquared(point) <= radius * radius;
   }

   private static double distanceSquared(Vec3 point) {
      Entity camera = Minecraft.getInstance().getCameraEntity();
      return camera == null ? Double.POSITIVE_INFINITY : camera.position().distanceToSqr(point);
   }

   static void emit(ClientLevel level, ParticleOptions type, Vec3 point, Vec3 velocity, boolean impact, float scale) {
      begin(level);
      boolean core = type == ModParticles.FIRE_CORE.get() || type == ModParticles.FIRE_SPARK.get();
      boolean nativeLava = type == ModParticles.FIRE_EMBER.get() || type == ParticleTypes.LAVA;
      if (!core || FIRE_STREAM.size() < BreathFxTuning.fireCoreLimit(quality())) {
         if (nativeLava) {
            int limit = quality() == 0 ? 48 : (quality() == 1 ? 24 : 8);
            if (NATIVE_LAVA.size() >= (impact ? limit : limit * 2 / 3)) {
               return;
            }
         }

         double distance = distanceSquared(point);
         if (!(distance > 4096.0D) && (impact || !(distance > 1024.0D) || level.random.nextInt(3) == 0) && BUDGET.particle(impact)) {
            Particle particle = Minecraft.getInstance().particleEngine.createParticle(type, point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
            if (core) {
               if (particle != null) {
                  if (particle instanceof FadingBreathParticle) {
                     FadingBreathParticle layered = (FadingBreathParticle)particle;
                     layered.visualScale(scale);
                  } else if (particle instanceof TextureSheetParticle) {
                     TextureSheetParticle sheet = (TextureSheetParticle)particle;
                     particle.scale(BreathFxTuning.fireCoreCappedScale(sheet.getQuadSize(0.0F), scale));
                  } else {
                     particle.scale(scale);
                  }

                  FIRE_STREAM.add(new BreathVisuals.NativeLava(particle, level.getGameTime() + (long)particle.getLifetime() + 2L));
               }

            } else if (nativeLava) {
               if (particle != null) {
                  NATIVE_LAVA.add(new BreathVisuals.NativeLava(particle, level.getGameTime() + (long)particle.getLifetime() + 2L));
               }

            } else if (type != ParticleTypes.SMOKE) {
               if (particle instanceof FadingBreathParticle) {
                  FadingBreathParticle layered = (FadingBreathParticle)particle;
                  layered.visualScale(scale);
               } else if (particle != null && scale != 1.0F) {
                  particle.scale(scale);
               }

            }
         }
      }
   }

   static void trail(ClientLevel level, double x, double y, double z) {
      emit(level, (ParticleOptions)ModParticles.FIRE_BREATH.get(), new Vec3(x, y, z), new Vec3(0.0D, 0.008D, 0.0D), false, 0.13F);
   }

   static Vec3 scatter(ClientLevel level, double size) {
      return new Vec3((level.random.nextDouble() * 2.0D - 1.0D) * size, (level.random.nextDouble() * 2.0D - 1.0D) * size, (level.random.nextDouble() * 2.0D - 1.0D) * size);
   }

   static void impact(ClientLevel level, Vec3 point, Vec3 normal, boolean ice, boolean target, float strength) {
      begin(level);
      if (near(point, 64.0D)) {
         IMPACTS.add(new BreathVisuals.Impact(point, normal, ice, target, strength), target, level.getGameTime());
      }

   }

   private static void burst(ClientLevel level, BreathVisuals.Impact hit) {
      Vec3 normal = hit.normal;
      Entity camera = Minecraft.getInstance().getCameraEntity();
      if (normal.lengthSqr() < 0.1D && camera != null) {
         normal = camera.getEyePosition().subtract(hit.point).normalize();
      }

      Vec3 visible = hit.point.add(normal.scale(hit.target ? 0.55D : 0.12D));
      int count = BreathFxTuning.burstCount(hit.ice, quality(), BUDGET.remaining(true));
      float size = hit.strength * (hit.target ? 1.35F : 1.0F) * (hit.ice ? 0.8F : 1.0F);
      emit(level, hit.ice ? (ParticleOptions)ModParticles.ICE_IMPACT.get() : (ParticleOptions)ModParticles.FIRE_IMPACT.get(), visible, Vec3.ZERO, true, size);

      for(int i = 1; i < count; ++i) {
         double y = 1.0D - 2.0D * ((double)i - 0.5D) / (double)(count - 1);
         double angle = (double)i * 2.399963229728653D;
         double ring = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
         Vec3 radial = new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
         if (!hit.target && radial.dot(normal) < 0.0D) {
            radial = radial.subtract(normal.scale(2.0D * radial.dot(normal)));
         }

         Vec3 point = hit.point.add(radial.scale(hit.target ? 0.35D : 0.08D)).add(normal.scale(0.09D));
         if (i % (hit.ice ? 6 : 4) == 0) {
            emit(level, (ParticleOptions)(hit.ice ? (ParticleOptions)ModParticles.ICE_MIST.get() : ParticleTypes.SMOKE), point, radial.scale(0.07D).add(0.0D, hit.ice ? 0.005D : 0.055D, 0.0D), true, size * 0.75F);
         } else if (hit.ice && i % 3 == 0) {
            emit(level, ICE_CHIP, point, radial.scale(0.34D * (double)size).add(normal.scale(0.08D)), true, 0.75F);
         } else {
            emit(level, hit.ice ? (ParticleOptions)ModParticles.ICE_SHARD.get() : (ParticleOptions)ModParticles.FIRE_EMBER.get(), point, radial.scale((0.24D + level.random.nextDouble() * 0.22D) * (double)size).add(0.0D, hit.ice ? 0.035D : 0.14D, 0.0D), true, size);
         }
      }

      Vec3 ground = null;
      if (ray(level)) {
         BlockHitResult trace = level.clip(new ClipContext(hit.point.add(0.0D, 0.2D, 0.0D), hit.point.add(0.0D, -3.0D, 0.0D), Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
         if (trace.getType() == Type.BLOCK && trace.getDirection() == Direction.UP) {
            ground = trace.getLocation().add(0.0D, 0.05D, 0.0D);
         }
      }

      if (REMNANTS.size() < 48) {
         REMNANTS.add(new BreathVisuals.Remnant(visible, ground, hit.ice, level.getGameTime()));
      }

   }

   static void tick(ClientLevel level) {
      begin(level);

      for(int i = 0; i < 4 && BUDGET.remaining(true) >= 7; ++i) {
         BreathVisuals.Impact hit = (BreathVisuals.Impact)IMPACTS.poll(level.getGameTime());
         if (hit == null) {
            break;
         }

         burst(level, hit);
      }

      Iterator<BreathVisuals.Remnant> iterator = REMNANTS.iterator();

      while(iterator.hasNext()) {
         BreathVisuals.Remnant r = (BreathVisuals.Remnant)iterator.next();
         long age = level.getGameTime() - r.started;
         if (age <= (long)(r.ice ? 12 : 16) && age >= 0L) {
            if (BreathFxTuning.residueTick(r.ice, age)) {
               emit(level, (ParticleOptions)(r.ice ? (ParticleOptions)ModParticles.ICE_MIST.get() : ParticleTypes.SMOKE), r.point.add(scatter(level, 0.18D)), scatter(level, 0.025D).add(0.0D, r.ice ? -0.005D : 0.045D, 0.0D), false, 0.6F);
               if (!r.ice && age < 12L) {
                  emit(level, (ParticleOptions)ModParticles.FIRE_EMBER.get(), r.point.add(scatter(level, 0.24D)), scatter(level, 0.06D).add(0.0D, 0.07D, 0.0D), false, 0.65F);
               }

               if (r.ground != null) {
                  Vec3 ground = r.ground.add((level.random.nextDouble() - 0.5D) * 1.1D, 0.0D, (level.random.nextDouble() - 0.5D) * 1.1D);
                  emit(level, r.ice ? (ParticleOptions)ModParticles.ICE_MIST.get() : (ParticleOptions)ModParticles.FIRE_BREATH.get(), ground, new Vec3(0.0D, 0.008D, 0.0D), false, r.ice ? 0.6F : 0.42F);
                  if (r.ice && age == 4L) {
                     emit(level, ICE_CHIP, ground, new Vec3(0.0D, 0.07D, 0.0D), false, 0.8F);
                  }
               }
            }
         } else {
            iterator.remove();
         }
      }

   }

   private static record Impact(Vec3 point, Vec3 normal, boolean ice, boolean target, float strength) {
   }

   private static record NativeLava(Particle particle, long expires) {
   }

   private static record Remnant(Vec3 point, Vec3 ground, boolean ice, long started) {
   }
}
