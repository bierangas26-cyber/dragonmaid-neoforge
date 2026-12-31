package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.animation.TailSweepState;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.CompanionBladeItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HumanoidArmedSweep {
   public static final int COOLDOWN = 400;
   public static final int TAKEOFF = 6;
   private static final int WATERFOWL_COOLDOWN = 600;
   private final EntityDragonBase dragon;
   private final Set<UUID> attempted = new HashSet();
   private TailSweepState timeline;
   private LivingEntity target;
   private long readyAt;
   private long waterfowlReadyAt;
   private long combatSince = -1L;
   private long lastEnemyAt = -1L;
   private long nextCheck;
   private long nextWaterfowlCheck;
   private boolean openingUsed;
   private boolean jumped;
   private boolean landed;
   private boolean swung;
   private boolean weaponUsed;
   private boolean fireAxeUsed;
   private LivingSealCombat.Attack sealAttack;
   private ItemStack waterfowlWeapon = ItemStack.EMPTY;
   private ItemStack waterfowlDamageWeapon = ItemStack.EMPTY;
   private WaterfowlLeap waterfowlLeap;
   private Vec3 takeoffOrigin;
   private double moved;
   private int previous = -1;
   private float yaw;
   private float damage;
   private TailSweepGeometry.Frame previousImpact;

   public HumanoidArmedSweep(EntityDragonBase dragon) {
      this.dragon = dragon;
   }

   public boolean active() {
      return this.timeline != null;
   }

   boolean waterfowlAttack() {
      return this.active() && this.timeline.waterfowl();
   }

   public int cooldown() {
      return (int)Math.max(0L, Math.min(400L, this.readyAt - com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime()));
   }

   public void loadCooldown(int ticks) {
      this.cancel();
      this.readyAt = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() + (long)Mth.clamp(ticks, 0, 400);
   }

   int waterfowlCooldown() {
      return (int)Mth.clamp((float)(this.waterfowlReadyAt - com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime()), 0.0F, 600.0F);
   }

   void loadWaterfowlCooldown(int ticks) {
      this.waterfowlReadyAt = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() + (long)Mth.clamp(ticks, 0, 600);
   }

   public void observe(LivingEntity enemy) {
      long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
      if (HumanoidTailSweep.canAct(this.dragon) && enemy != null && HumanoidTargetGoal.isEnemy(this.dragon, enemy) && GuardEscort.reachableTarget(this.dragon, enemy)) {
         if (this.lastEnemyAt < 0L || now < this.lastEnemyAt || now - this.lastEnemyAt >= 100L) {
            this.combatSince = now;
            this.openingUsed = false;
         }

         this.lastEnemyAt = now;
      }

   }

   public boolean tryStart(LivingEntity enemy) {
      long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
      ItemStack weapon = DragonHands.availableMainHand(this.dragon);
      if (!this.active() && now >= this.readyAt && now >= this.nextCheck) {
         Level opening = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
         if (opening instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)opening;
            if (HumanoidTailSweep.canAct(this.dragon) && this.canUseArmedSweep(weapon) && this.dragon.onGround() && !HumanoidRoar.isRoaring(this.dragon) && enemy != null && HumanoidTargetGoal.isEnemy(this.dragon, enemy) && GuardEscort.reachableTarget(this.dragon, enemy) && this.dragon.hasLineOfSight(enemy) && !((double)this.dragon.distanceTo(enemy) > ArmedTailGeometry.reach(this.dragon) + 1.5D)) {
               this.nextCheck = now + 10L;
               boolean openingR768 = !this.openingUsed && this.combatSince >= 0L && now - this.combatSince <= 60L;
               if (!openingR768) {
                  int enemies = 0;

                  for(LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.dragon.getBoundingBox().inflate(6.0D), (ex) -> HumanoidTargetGoal.isEnemy(this.dragon, ex))) {
                     if (this.dragon.distanceToSqr(e) <= 36.0D && GuardEscort.reachableTarget(this.dragon, e) && this.dragon.hasLineOfSight(e)) {
                        ++enemies;
                        if (enemies == 3) {
                           break;
                        }
                     }
                  }

                  if (enemies < 3) {
                     return false;
                  }
               }

               Vec3 toward = horizontal(enemy.position().subtract(this.dragon.position()));
               Vec3 move = toward.normalize().scale(Math.min(2.4D, Math.max(0.0D, toward.length() - 1.8D)));
               if (ArmedTailGeometry.available(this.dragon) && this.safeCorridor(move)) {
                  this.readyAt = now + 400L;
                  this.openingUsed = true;
                  this.begin(enemy, 5);
                  return true;
               }

               return false;
            }
         }
      }

      return false;
   }

   private boolean canUseArmedSweep(ItemStack weapon) {
      return !weapon.isEmpty() && (!(this.dragon instanceof EntityLightningDragon) || !SpecialWeapons.isDragonKatana(weapon)) && (this.dragon.getDragonStage() >= 4 || SpecialWeapons.wingGuard(this.dragon));
   }

   boolean canApproachWaterfowl(LivingEntity enemy) {
      long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
      if (enemy != null && enemy == this.dragon.getTarget() && !this.active() && now >= this.waterfowlReadyAt && now >= this.nextWaterfowlCheck && this.dragon.getDragonStage() >= 4 && this.dragon.onGround() && HumanoidTailSweep.canAct(this.dragon) && !this.dragon.isLeashed() && !this.dragon.isVehicle() && !HumanoidRoar.isRoaring(this.dragon) && SpecialWeapons.wingGuard(this.dragon) && SpecialWeapons.isDragonKatana(DragonHands.availableMainHand(this.dragon))) {
         Vec3 toward = enemy.position().subtract(this.dragon.position());
         double distance = toward.horizontalDistance();
         return distance <= 12.0D && Math.abs(toward.y) <= 1.0D && HumanoidTargetGoal.isEnemy(this.dragon, enemy) && GuardEscort.reachableTarget(this.dragon, enemy) && this.dragon.hasLineOfSight(enemy) && !GuardEscort.hasChain(this.dragon) && ArmedTailGeometry.available(this.dragon, true);
      } else {
         return false;
      }
   }

   boolean tryWaterfowl(LivingEntity enemy) {
      if (!this.canApproachWaterfowl(enemy)) {
         return false;
      } else {
         Vec3 toward = horizontal(enemy.position().subtract(this.dragon.position()));
         if (toward.lengthSqr() > 5.76D) {
            Vec3 heading = toward.normalize();
            if (this.dragon.getNavigation().isDone() || this.dragon.getDeltaMovement().dot(heading) <= 0.01D) {
               return false;
            }

            BlockPos node = this.dragon.getNavigation().getPath().getNextNodePos();
            if (Vec3.atBottomCenterOf(node).subtract(this.dragon.position()).dot(heading) <= 0.0D) {
               return false;
            }
         }

         long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
         this.nextWaterfowlCheck = now + 10L;
         WaterfowlLeap leap = WaterfowlLeap.toward(this.dragon, enemy);
         if (leap != null && leap.clear(this.dragon)) {
            this.waterfowlLeap = leap;
            this.waterfowlWeapon = DragonHands.availableMainHand(this.dragon);
            this.waterfowlDamageWeapon = this.waterfowlWeapon.copy();
            this.waterfowlReadyAt = now + 600L;
            this.begin(enemy, TailSweepState.waterfowlLeapMotion(leap.flightTicks()));
            return true;
         } else {
            return false;
         }
      }
   }

   private void begin(LivingEntity enemy, int motion) {
      this.yaw = face(this.dragon, enemy);
      this.timeline = TailSweepSync.begin(this.dragon, this.yaw, motion);
      this.target = enemy;
      this.takeoffOrigin = this.dragon.position();
      this.jumped = this.landed = this.swung = this.weaponUsed = this.fireAxeUsed = false;
      this.moved = 0.0D;
      this.previous = -1;
      this.previousImpact = null;
      this.damage = (float)this.dragon.getAttributeValue(Attributes.ATTACK_DAMAGE) * (this.timeline.waterfowl() ? 2.5F : 2.0F);
      this.attempted.clear();
      HumanoidCombat.stopBreath(this.dragon);
      this.dragon.setDeltaMovement(0.0D, this.dragon.getDeltaMovement().y, 0.0D);
      hold(this.dragon, this.yaw);
   }

   public boolean tick() {
      if (!this.active()) {
         return false;
      } else {
         long age = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() - this.timeline.startedAt();
         ItemStack weapon = DragonHands.availableMainHand(this.dragon);
         if (HumanoidTailSweep.canAct(this.dragon) && TailSweepSync.isBusy(this.dragon) && age >= (long)this.previous && (!this.timeline.waterfowl() || this.dragon.getDragonStage() >= 4 && SpecialWeapons.wingGuard(this.dragon) && !this.dragon.isLeashed() && !this.dragon.isVehicle() && (this.weaponUsed || weapon == this.waterfowlWeapon) && (this.jumped || this.dragon.getTarget() == this.target && this.validTarget())) && (this.timeline.waterfowl() || this.weaponUsed || this.canUseArmedSweep(weapon))) {
            int elapsed = (int)age;
            boolean waterfowl = this.timeline.waterfowl();
            int takeoff = waterfowl ? this.timeline.waterfowlTakeoffTick() : 6;
            if (elapsed == this.previous) {
               return true;
            } else {
               label178: {
                  if (elapsed >= takeoff && !this.jumped && elapsed <= takeoff + 1) {
                     if (!this.dragon.onGround()) {
                        break label178;
                     }

                     if (waterfowl) {
                        if (!this.waterfowlLeap.clear(this.dragon)) {
                           break label178;
                        }
                     } else if (!this.safeCorridor(Vec3.ZERO, 1.6D, 1)) {
                        break label178;
                     }

                     this.jumped = true;
                     this.takeoffOrigin = this.dragon.position();
                     this.dragon.setOnGround(false);
                     this.dragon.setDeltaMovement(waterfowl ? this.waterfowlLeap.velocity() : new Vec3(0.0D, 0.36D, 0.0D));
                     this.dragon.hasImpulse = true;
                  }

                  if (this.jumped) {
                     if (elapsed > takeoff + 1 && this.dragon.onGround()) {
                        this.landed = true;
                     }

                     if (waterfowl) {
                        if (this.dragon.getTarget() == this.target && this.target.isAlive()) {
                           this.yaw = face(this.dragon, this.target);
                        }

                        this.dragon.resetFallDistance();
                     } else if (!this.landed && elapsed < this.timeline.hitEnd()) {
                        if (this.validTarget()) {
                           this.yaw = face(this.dragon, this.target);
                        }

                        this.steer(elapsed);
                     } else {
                        this.dragon.setDeltaMovement(0.0D, this.dragon.getDeltaMovement().y, 0.0D);
                     }
                  }

                  hold(this.dragon, this.yaw);
                  if (!this.swung && (!waterfowl || this.landed) && elapsed >= this.timeline.swingTick() && elapsed <= this.timeline.hitEnd()) {
                     this.sealAttack = LivingSealCombat.beginAttack(this.dragon);
                     this.dragon.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.7F);
                     this.swung = true;
                  }

                  if (this.jumped && (!waterfowl || this.landed) && elapsed >= this.timeline.hitStart() && elapsed <= this.timeline.hitEnd()) {
                     Level frames = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
                     if (frames instanceof ServerLevel) {
                        ServerLevel level = (ServerLevel)frames;
                        List<TailSweepGeometry.Frame> framesR744 = ArmedTailGeometry.frames(this.dragon, this.yaw, this.timeline.waterfowl());
                        int from = this.timeline.hitFrameAt(elapsed - 1);
                        int to = this.timeline.hitFrameAt(elapsed);
                        List<TailSweepGeometry.Frame> interval = new ArrayList();
                        interval.add(this.previousImpact == null ? (TailSweepGeometry.Frame)framesR744.get(from) : this.previousImpact);
                        if (this.timeline.waterfowl() && this.previousImpact != null && from == to) {
                           interval.add((TailSweepGeometry.Frame)framesR744.get(to));
                        }

                        for(int i = from + 1; i <= to; ++i) {
                           interval.add((TailSweepGeometry.Frame)framesR744.get(i));
                        }

                        this.previousImpact = (TailSweepGeometry.Frame)framesR744.get(to);
                        HumanoidTailSweep.wind(level, interval, 0, interval.size() - 1);
                        FrostyTailParticles.humanoid(level, this.dragon, interval, 0, interval.size() - 1);
                        this.hit(level, interval, 0, interval.size() - 1);
                     }
                  }

                  this.previous = elapsed;
                  return true;
               }

               this.cancel();
               return false;
            }
         } else {
            this.cancel();
            return false;
         }
      }
   }

   private boolean validTarget() {
      return this.target != null && this.target.level() == com.example.dragonmaid.util.DragonLevels.of(this.dragon) && this.dragon.hasLineOfSight(this.target) && HumanoidTargetGoal.isEnemy(this.dragon, this.target) && GuardEscort.reachableTarget(this.dragon, this.target);
   }

   private void steer(int elapsed) {
      Vec3 velocity = this.dragon.getDeltaMovement();
      double lift = elapsed > 6 && elapsed < 23 && this.dragon.getY() - this.takeoffOrigin.y < 1.55D ? 0.035D : 0.0D;
      Vec3 toward = this.validTarget() ? horizontal(this.target.position().subtract(this.dragon.position())) : Vec3.ZERO;
      double step = Math.min(0.16D, Math.min(Math.max(0.0D, 2.4D - this.moved), Math.max(0.0D, toward.length() - 1.8D)));
      Vec3 delta = toward.normalize().scale(step);
      boolean safe = step > 0.0D && horizontal(this.dragon.position().add(delta).subtract(this.takeoffOrigin)).lengthSqr() <= 5.76D && supported(this.dragon, this.dragon.position().add(delta), this.takeoffOrigin.y) && DragonForms.containedInLoadedWorld(this.dragon, this.dragon.getBoundingBox().expandTowards(delta)) && com.example.dragonmaid.util.DragonLevels.of(this.dragon).noCollision(this.dragon, this.dragon.getBoundingBox().expandTowards(delta));
      if (safe) {
         this.moved += step;
      } else {
         delta = Vec3.ZERO;
      }

      this.dragon.setDeltaMovement(delta.x, velocity.y + lift, delta.z);
      this.dragon.hasImpulse = true;
   }

   private boolean safeCorridor(Vec3 move) {
      return this.safeCorridor(move, 1.6D, 4);
   }

   private boolean safeCorridor(Vec3 move, double height, int steps) {
      for(int i = 0; i <= steps; ++i) {
         Vec3 delta = move.scale((double)i / (double)steps);
         Vec3 point = this.dragon.position().add(delta);
         AABB box = this.dragon.getBoundingBox().move(delta).expandTowards(0.0D, height, 0.0D).deflate(0.01D);
         if (!clear(this.dragon, box) || !supported(this.dragon, point, this.dragon.getY())) {
            return false;
         }
      }

      return true;
   }

   static boolean clear(EntityDragonBase dragon, AABB box) {
      return DragonForms.containedInLoadedWorld(dragon, box) && com.example.dragonmaid.util.DragonLevels.of(dragon).noCollision(dragon, box);
   }

   static boolean supported(EntityDragonBase dragon, Vec3 point, double groundY) {
      BlockPos below = BlockPos.containing(point.x, groundY - 0.1D, point.z);
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(below)) {
         return false;
      } else {
         BlockState state = com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockState(below);
         return state.getFluidState().isEmpty() && state.isFaceSturdy(com.example.dragonmaid.util.DragonLevels.of(dragon), below, Direction.UP) && !state.is(BlockTags.FIRE) && !state.is(Blocks.MAGMA_BLOCK);
      }
   }

   static float face(EntityDragonBase dragon, LivingEntity e) {
      Vec3 delta = e.position().subtract(dragon.position());
      return delta.horizontalDistanceSqr() < 1.0E-6D ? dragon.getYRot() : (float)Math.toDegrees(Mth.atan2(delta.z, delta.x)) - 90.0F;
   }

   private static Vec3 horizontal(Vec3 v) {
      return new Vec3(v.x, 0.0D, v.z);
   }

   static void hold(EntityDragonBase dragon, float yaw) {
      dragon.getNavigation().stop();
      dragon.setSpeed(0.0F);
      dragon.xxa = dragon.zza = 0.0F;
      dragon.setJumping(false);
      dragon.setYRot(yaw);
      dragon.yBodyRot = yaw;
      dragon.yHeadRot = yaw;
      dragon.getLookControl().setLookAt(dragon.getX() - (double)Mth.sin(yaw * ((float)Math.PI / 180F)), dragon.getEyeY(), dragon.getZ() + (double)Mth.cos(yaw * ((float)Math.PI / 180F)), 30.0F, 30.0F);
      DragonForms.state(dragon).dragonmaid$setAction(6);
   }

   private void hit(ServerLevel level, List<TailSweepGeometry.Frame> frames, int from, int to) {
      ItemStack weapon = DragonHands.availableMainHand(this.dragon);
      boolean waterfowl = this.timeline.waterfowl();
      ItemStack damageWeapon = waterfowl ? this.waterfowlDamageWeapon : weapon;
      boolean fireAxe = this.weaponUsed ? this.fireAxeUsed : SpecialWeapons.fireAxe(this.dragon, damageWeapon);
      LivingEntity weaponTarget = null;

      for(LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, HumanoidTailSweep.bounds(frames.subList(from, to + 1)), (ex) -> HumanoidTargetGoal.isEnemy(this.dragon, ex))) {
         if (!this.attempted.contains(e.getUUID()) && GuardEscort.reachableTarget(this.dragon, e) && this.dragon.hasLineOfSight(e)) {
            Vec3 point = HumanoidTailSweep.contact(level, this.dragon, e, frames, from, to);
            if (point != null) {
               this.attempted.add(e.getUUID());
               float hitDamage = this.damage;
               if (waterfowl) {
                  float enchantment = EnchantmentHelper.getDamageBonus(damageWeapon, e.getMobType());
                  if (Float.isFinite(enchantment)) {
                     hitDamage += enchantment;
                  }

                  hitDamage *= KatanaCharge.lightArmorMultiplier((float)e.getArmorValue());
               }

               hitDamage += CompanionBladeItem.undeadBonus(damageWeapon, e);
               if (fireAxe) {
                  hitDamage = (float)((double)hitDamage * SpecialWeapons.fireAxeDamageMultiplier(e.getMaxHealth()));
               }

               float finalDamage = hitDamage;
               if (LivingSealCombat.hit(this.dragon, this.sealAttack, () -> DragonCombatAccessories.humanoidTail(this.dragon, e, level.damageSources().mobAttack(this.dragon), finalDamage, e == this.target, true, waterfowl ? 2.0F : 1.75F))) {
                  if (!this.weaponUsed && (weaponTarget == null || e == this.target)) {
                     weaponTarget = e;
                  }

                  level.sendParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 10, 0.15D, 0.15D, 0.15D, 0.15D);
                  level.playSound((Player)null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 1.1F, 0.75F);
               }
            }
         }
      }

      if (weaponTarget != null) {
         this.weaponUsed = true;
         this.fireAxeUsed = fireAxe;
         HumanoidCombat.applyWeaponHit(this.dragon, weapon, weaponTarget);
      }

   }

   public void cancel() {
      if (this.active()) {
         TailSweepSync.cancel(this.dragon);
         this.timeline = null;
         this.target = null;
         this.previousImpact = null;
         this.attempted.clear();
         this.sealAttack = null;
         this.waterfowlWeapon = ItemStack.EMPTY;
         this.waterfowlDamageWeapon = ItemStack.EMPTY;
         this.waterfowlLeap = null;
         if (DragonForms.state(this.dragon).dragonmaid$getAction() == 6) {
            DragonForms.state(this.dragon).dragonmaid$setAction(0);
         }

      }
   }
}
