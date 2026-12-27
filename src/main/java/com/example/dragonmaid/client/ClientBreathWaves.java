package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.BreathFan;
import com.example.dragonmaid.network.BreathImpactMessage;
import com.example.dragonmaid.network.BreathWaveMessage;
import com.example.dragonmaid.particle.ModParticles;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class ClientBreathWaves {
   private static final List<ClientBreathWaves.Front> ACTIVE = new ArrayList();
   private static final Map<ClientBreathWaves.ImpactKey, Long> SEEN = new HashMap();
   private static ClientLevel currentLevel;

   private ClientBreathWaves() {
   }

   public static void accept(BreathWaveMessage message) {
      ClientLevel level = Minecraft.getInstance().level;
      syncLevel(level);
      if (level != null && level.dimension().location().equals(message.dimension())) {
         if (BreathVisuals.near(message.fan().origin(), 64.0D + message.fan().range())) {
            double distance = (double)Math.max(0L, level.getGameTime() - message.gameTime()) * message.fan().speed();
            if (!(distance >= message.fan().range())) {
               if (message.ice() && message.sourceUuid() != null && Math.abs(level.getGameTime() - message.gameTime()) <= 2L) {
                  Entity mouth = level.getEntity(message.sourceId());
                  if (mouth instanceof EntityIceDragon) {
                     EntityIceDragon dragon = (EntityIceDragon)mouth;
                     if (dragon.getUUID().equals(message.sourceUuid())) {
                        Vec3 mouthR463 = ClientMouthEffects.waterMouth(dragon);
                        if (mouthR463 != null) {
                           bridge(level, mouthR463, message.fan().origin());
                        }
                     }
                  }
               }

               if (ACTIVE.size() >= 48) {
                  ACTIVE.remove(0);
               }

               ACTIVE.add(new ClientBreathWaves.Front(message.fan(), message.ice(), distance, level.random.nextLong()));
            }
         }
      }
   }

   static void bridge(ClientLevel level, Vec3 mouth, Vec3 origin) {
      Vec3 delta = origin.subtract(mouth);
      double distance = delta.length();
      if (!(distance < 0.03D) && !(distance > 2.5D) && BreathVisuals.near(mouth, 64.0D) && BreathVisuals.ray(level)) {
         if (level.clip(new ClipContext(mouth, origin, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player)).getType() == Type.MISS) {
            int cap = BreathVisuals.quality() == 0 ? 16 : (BreathVisuals.quality() == 1 ? 8 : 4);
            int count = Math.min(cap, Math.max(2, (int)Math.ceil(distance * 8.0D) + 1));

            for(int i = 0; i < count && BreathVisuals.streamAvailable(level); ++i) {
               Vec3 p = mouth.lerp(origin, (double)i / (double)(count - 1));
               BreathVisuals.emit(level, (ParticleOptions)ModParticles.ICE_BREATH.get(), p, Vec3.ZERO, false, 0.8F);
            }

         }
      }
   }

   public static void impact(BreathImpactMessage message) {
      ClientLevel level = Minecraft.getInstance().level;
      syncLevel(level);
      if (level != null && level.dimension().location().equals(message.dimension()) && Math.abs(level.getGameTime() - message.gameTime()) <= 10L) {
         ClientBreathWaves.ImpactKey key = new ClientBreathWaves.ImpactKey(message.waveId(), message.gameTime());
         if (SEEN.putIfAbsent(key, level.getGameTime()) == null) {
            if (SEEN.size() > 256) {
               SEEN.remove(SEEN.keySet().iterator().next());
            }

            for(Vec3 point : message.points()) {
               BreathVisuals.impact(level, point, Vec3.ZERO, message.ice(), true, 1.0F);
            }

         }
      }
   }

   private static void syncLevel(ClientLevel level) {
      if (currentLevel != level) {
         ACTIVE.clear();
         SEEN.clear();
         currentLevel = level;
      }

      BreathVisuals.begin(level);
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         syncLevel(minecraft.level);
         if (currentLevel != null && !minecraft.isPaused()) {
            SEEN.values().removeIf((t) -> currentLevel.getGameTime() - t > 40L);
            BreathVisuals.tick(currentLevel);
            if (!ACTIVE.isEmpty()) {
               Collections.rotate(ACTIVE, 1);
            }

            boolean crowded = ACTIVE.size() >= 6;
            ACTIVE.removeIf((front) -> !front.tick(currentLevel, crowded));
         }
      }
   }

   private static final class Front {
      private final BreathFan fan;
      private final Vec3 right;
      private final Vec3 up;
      private final boolean ice;
      private final long seed;
      private final double[] stops = new double[45];
      private final Vec3[] hitPoints = new Vec3[45];
      private final Vec3[] normals = new Vec3[45];
      private final boolean[] ready = new boolean[45];
      private final boolean[] blocked = new boolean[45];
      private final boolean[] impacted = new boolean[45];
      private final List<Vec3> surfaceBursts = new ArrayList();
      private double distance;
      private int age;

      Front(BreathFan fan, boolean ice, double distance, long seed) {
         this.fan = fan;
         this.ice = ice;
         this.distance = distance;
         this.seed = seed;
         this.right = fan.right();
         this.up = fan.up();
      }

      private Vec3 point(double along, double side, double height) {
         return this.fan.center(along).add(this.right.scale(side * this.fan.width(along))).add(this.up.scale(height * this.fan.height(along)));
      }

      private boolean collision(ClientLevel level, int cell, BreathScatter.Sample sample) {
         if (this.ready[cell]) {
            return true;
         } else if (!BreathVisuals.ray(level)) {
            return false;
         } else {
            Vec3 start = this.point(0.0D, sample.side(), sample.height());
            Vec3 end = this.point(this.fan.range(), sample.side(), sample.height());
            BlockHitResult hit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
            this.blocked[cell] = hit.getType() == Type.BLOCK;
            this.stops[cell] = this.blocked[cell] ? Math.max(0.0D, hit.getLocation().subtract(this.fan.origin()).dot(this.fan.forward()) - 0.1D) : this.fan.range();
            this.hitPoints[cell] = hit.getLocation();
            this.normals[cell] = this.blocked[cell] ? Vec3.atLowerCornerOf(hit.getDirection().getNormal()) : this.fan.forward().scale(-1.0D);
            this.ready[cell] = true;
            return true;
         }
      }

      boolean tick(ClientLevel level, boolean crowded) {
         double end = Math.min(this.fan.range(), this.distance + this.fan.speed());
         Vec3 center = this.fan.center((this.distance + end) * 0.5D);
         double width = this.fan.width(end);
         if (!BreathVisuals.near(center, 64.0D + width)) {
            ++this.age;
            this.distance = end;
            return this.distance < this.fan.range();
         } else {
            Vec3 openEnd = null;
            int count = BreathScatter.count(BreathVisuals.quality());
            boolean trimAccents = !BreathVisuals.near(center, (double)(crowded ? 14 : 24) + width);

            for(int i = 0; i < count; ++i) {
               BreathFxTuning.Role role = this.ice ? BreathFxTuning.role(i, this.age) : BreathFxTuning.fireRole(i, this.age, count);
               if (role != BreathFxTuning.Role.SKIP && (!trimAccents || role == BreathFxTuning.Role.CORE || this.age <= 0 || (i + this.age) % (crowded ? 3 : 2) == 0)) {
                  BreathScatter.Sample sample = this.ice ? BreathScatter.sample(this.seed, this.age, i) : BreathScatter.fireSample(this.seed, this.age, i);
                  int cell = BreathScatter.cell(sample.side(), sample.height());
                  if (this.collision(level, cell, sample)) {
                     double stop = this.stops[cell];
                     if (this.blocked[cell] && !this.impacted[cell] && end >= stop) {
                        this.impacted[cell] = true;
                        Vec3 hit = this.hitPoints[cell];
                        if (this.surfaceBursts.size() < 8 && this.surfaceBursts.stream().noneMatch((p) -> p.distanceToSqr(hit) < 0.6400000000000001D)) {
                           this.surfaceBursts.add(hit);
                           BreathVisuals.impact(level, hit, this.normals[cell], this.ice, false, 0.85F);
                        }
                     }

                     if (!this.blocked[cell] && end >= this.fan.range()) {
                        openEnd = this.point(this.fan.range(), sample.side(), sample.height());
                     }

                     if (!(this.distance >= stop) && BreathVisuals.streamAvailable(level)) {
                        double along = this.distance + (Math.min(end, stop) - this.distance) * sample.depth();
                        Vec3 position = this.point(along, sample.side(), sample.height());
                        if (BreathVisuals.near(position, 64.0D)) {
                           Vec3 direction = this.point(this.fan.range(), sample.side(), sample.height()).subtract(this.point(0.0D, sample.side(), sample.height())).normalize();
                           double clearance = Math.max(0.0D, stop - along);
                           boolean texturedIce = this.ice && i % 6 == 2 && i / 6 % 3 == 0;
                           ParticleOptions type;
                           double speed;
                           float scale;
                           if (role == BreathFxTuning.Role.CORE) {
                              type = this.ice ? (texturedIce ? BreathVisuals.ICE_CHIP : (ParticleOptions)ModParticles.ICE_BREATH.get()) : (BreathFxTuning.fireCoreSpark(i, this.age, count) ? (ParticleOptions)ModParticles.FIRE_SPARK.get() : (ParticleOptions)ModParticles.FIRE_CORE.get());
                              speed = this.ice ? Math.min(0.65D, clearance / 13.0D) : Math.min(0.9D, clearance / 15.0D);
                              scale = this.ice ? (texturedIce ? 0.8F : 1.1F) : BreathFxTuning.fireCoreScale();
                           } else if (role == BreathFxTuning.Role.EMBER) {
                              type = (ParticleOptions)ModParticles.FIRE_EMBER.get();
                              speed = 0.0D;
                              scale = 1.0F;
                           } else if (role == BreathFxTuning.Role.FRAGMENT) {
                              type = this.ice ? (i % 12 == 5 ? BreathVisuals.ICE_CHIP : (ParticleOptions)ModParticles.ICE_SHARD.get()) : (ParticleOptions)ModParticles.FIRE_BREATH.get();
                              speed = Math.min(this.ice ? 0.2D : 0.12D, clearance / 18.0D);
                              scale = this.ice ? 0.65F : 0.6F;
                           } else {
                              type = (ParticleOptions)(this.ice ? (ParticleOptions)ModParticles.ICE_MIST.get() : ParticleTypes.SMOKE);
                              speed = Math.min(0.065D, clearance / 18.0D);
                              scale = 0.65F;
                           }

                           Vec3 velocity = direction.scale(speed);
                           if (role == BreathFxTuning.Role.FRAGMENT) {
                              velocity = velocity.add(this.right.scale(sample.side() * 0.045D)).add(this.up.scale(sample.height() * 0.035D)).add(BreathVisuals.scatter(level, 0.025D)).add(0.0D, this.ice ? 0.07D : 0.018D, 0.0D);
                           } else if (role == BreathFxTuning.Role.HAZE) {
                              velocity = velocity.add(0.0D, this.ice ? -0.002D : 0.018D, 0.0D);
                           }

                           if (this.ice && role == BreathFxTuning.Role.CORE) {
                              scale *= (float)Math.min(1.8D, Math.sqrt(Math.max(1.0D, this.fan.width(along) / 1.5D)));
                           }

                           BreathVisuals.emit(level, type, position, velocity, false, scale);
                        }
                     }
                  }
               }
            }

            if (openEnd != null) {
               BreathVisuals.impact(level, openEnd, this.fan.forward().scale(-1.0D), this.ice, false, 0.65F);
            }

            ++this.age;
            this.distance = end;
            return this.distance < this.fan.range();
         }
      }
   }

   private static record ImpactKey(long wave, long tick) {
   }
}
