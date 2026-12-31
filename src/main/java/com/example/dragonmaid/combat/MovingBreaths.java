package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.network.BreathImpactMessage;
import com.example.dragonmaid.network.BreathWaveMessage;
import com.example.dragonmaid.network.DragonNetwork;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class MovingBreaths {
   private static final Map<ServerLevel, List<MovingBreaths.Wave>> ACTIVE = new WeakHashMap();
   private static final int MAX_PER_DRAGON = 4;
   private static long nextWaveId;

   private MovingBreaths() {
   }

   public static void emit(EntityDragonBase dragon, LivingEntity target, BreathProfile profile) {
      if (profile.canHit(dragon, target)) {
         emit(dragon, target.getBoundingBox().getCenter(), profile);
      }

   }

   static void emit(EntityDragonBase dragon, Vec3 aim, BreathProfile profile) {
      emit(dragon, aim, profile, (LivingSealCombat.Attack)null);
   }

   static void emit(EntityDragonBase dragon, Vec3 aim, BreathProfile profile, LivingSealCombat.Attack burst) {
      Level waves = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (waves instanceof ServerLevel level) {
         List<MovingBreaths.Wave> wavesR525 = (List)ACTIVE.computeIfAbsent(level, (ignored) -> new ArrayList());
         if (wavesR525.stream().filter((w) -> w.owner.equals(dragon.getUUID())).count() < 4L) {
            Vec3 origin = HumanoidWater.breathOrigin(dragon);
            Vec3 direction = aim.subtract(origin).normalize();
            if (!(direction.lengthSqr() < 0.5D)) {
               BreathFan fan = new BreathFan(origin, direction, profile.range(), profile.halfAngle(), profile.speed());
               LivingSealCombat.Attack attack = burst == null ? LivingSealCombat.beginAttack(dragon) : burst;
               wavesR525.add(new MovingBreaths.Wave(++nextWaveId, dragon.getUUID(), profile.stage(), fan, HumanoidCombat.breathDamageAmount(dragon, profile.stage()), DragonCombatAccessories.fireFang(dragon), attack));
               BreathAnimationSync.shot(dragon, 1);
               DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new BreathWaveMessage(level.dimension().location(), fan, dragon instanceof EntityIceDragon, level.getGameTime(), dragon.getId(), dragon.getUUID()));
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.LevelTickEvent event) {
      if (event.phase == Phase.END) {
         Level var2 = event.level;
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            advance(level);
         }
      }

   }

   public static void advance(ServerLevel level) {
      List<MovingBreaths.Wave> waves = (List)ACTIVE.get(level);
      if (waves != null) {
         waves.removeIf((wave) -> !wave.tick(level));
         if (waves.isEmpty()) {
            ACTIVE.remove(level);
         }

      }
   }

   @SubscribeEvent
   public static void unload(LevelEvent.Unload event) {
      ACTIVE.remove(event.getLevel());
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      ACTIVE.clear();
   }

   public static int activeCount(ServerLevel level, UUID owner) {
      java.util.List<MovingBreaths.Wave> waves = (java.util.List<MovingBreaths.Wave>)(java.util.List)ACTIVE.getOrDefault(level, List.of());
      return (int)waves.stream().filter((w) -> w.owner.equals(owner)).count();
   }

   private static final class Wave {
      private final long id;
      private final UUID owner;
      private final int stage;
      private final BreathFan fan;
      private final float damage;
      private final boolean poison;
      private final LivingSealCombat.Attack attack;
      private final Set<UUID> hit = new HashSet();
      private double distance;
      private int reportedImpacts;

      Wave(long id, UUID owner, int stage, BreathFan fan, float damage, boolean poison, LivingSealCombat.Attack attack) {
         this.id = id;
         this.owner = owner;
         this.stage = stage;
         this.fan = fan;
         this.damage = damage;
         this.poison = poison;
         this.attack = attack;
      }

      boolean tick(ServerLevel level) {
         Entity front = level.getEntity(this.owner);
         if (front instanceof EntityDragonBase dragon) {
            if (dragon.isAlive() && !dragon.isModelDead()) {
               double frontR691 = Math.min(this.fan.range(), this.distance + this.fan.speed());
               List<Vec3> impacts = null;

               for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, this.fan.bounds(this.distance, frontR691), (e) -> HumanoidTargetGoal.isEnemy(dragon, e) && !this.hit.contains(e.getUUID()))) {
                  if (this.fan.intersects(enemy.getBoundingBox(), this.distance, frontR691) && level.clip(new ClipContext(this.fan.origin(), enemy.getBoundingBox().getCenter(), Block.COLLIDER, Fluid.NONE, dragon)).getType() == Type.MISS) {
                     this.hit.add(enemy.getUUID());
                     if (LivingSealCombat.hit(dragon, this.attack, () -> HumanoidCombat.damage(dragon, enemy, this.stage, this.damage, this.poison)) && this.reportedImpacts < 24 && (impacts == null || impacts.size() < 6)) {
                        if (impacts == null) {
                           impacts = new ArrayList();
                        }

                        impacts.add(enemy.getBoundingBox().getCenter());
                        ++this.reportedImpacts;
                     }
                  }
               }

               if (impacts != null) {
                  DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new BreathImpactMessage(level.dimension().location(), this.id, level.getGameTime(), dragon instanceof EntityIceDragon, impacts));
               }

               this.distance = frontR691;
               return this.distance < this.fan.range();
            }
         }

         return false;
      }
   }
}
