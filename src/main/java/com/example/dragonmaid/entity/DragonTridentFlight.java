package com.example.dragonmaid.entity;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.combat.HumanoidCombat;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.example.dragonmaid.combat.LongswordProjectiles;
import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.combat.TailSweepSync;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class DragonTridentFlight extends ThrownTrident {
   private static final int FLIGHT_TIMEOUT_TICKS = 80;
   private static final int RETURN_DELAY_TICKS = 10;
   private static final int WAITING = -1;
   public static final float LAUNCH_SPEED = 2.5F;
   private static final double DRAG = (double)0.99F;
   private static final double GRAVITY = (double)0.05F;
   private static final double[] AIM_HEIGHTS = new double[]{0.5D, 0.9D, 0.2D};
   private static final EntityDataAccessor<Boolean> GLINT = SynchedEntityData.defineId(DragonTridentFlight.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> RETURN_STRENGTH = SynchedEntityData.defineId(DragonTridentFlight.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<ItemStack> DISPLAY_STACK = SynchedEntityData.defineId(DragonTridentFlight.class, EntityDataSerializers.ITEM_STACK);
   private ItemStack original = ItemStack.EMPTY;
   private long returnAt;
   private long returnStartsAt;
   private int loyalty;
   private LivingEntity reflector;

   public DragonTridentFlight(EntityType<? extends ThrownTrident> type, Level level) {
      super(type, level);
      this.pickup = Pickup.DISALLOWED;
   }

   public static Vec3 launchOrigin(EntityDragonBase dragon) {
      return launchOrigin(dragon, dragon.yBodyRot, dragon.getXRot());
   }

   private static Vec3 launchOrigin(EntityDragonBase dragon, float yaw, float pitchDegrees) {
      Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
      Vec3 right = new Vec3(-forward.z, 0.0D, forward.x);
      double scale = (double)DragonForms.modelScale(dragon) / 16.0D;
      boolean airborne = HumanoidFlight.airborne(dragon);
      double lift = airborne ? 2.3D : 2.8D;
      double reach = airborne ? 12.5D : 8.4D;
      float pitch = Mth.clamp(pitchDegrees * ((float)Math.PI / 180F), -0.9F, 0.9F);
      double sin = (double)Mth.sin(pitch);
      double cos = (double)Mth.cos(pitch);
      return dragon.position().add(right.scale((airborne ? 6.8D : 7.0D) * scale)).add(0.0D, (22.0D + lift * cos - reach * sin) * scale, 0.0D).add(forward.scale((reach * cos + lift * sin) * scale));
   }

   @Nullable
   public static DragonTridentFlight.Shot prepareTargetShot(EntityDragonBase dragon, LivingEntity target) {
      return targetShot(dragon, target, true);
   }

   @Nullable
   public static DragonTridentFlight.Shot targetShot(EntityDragonBase dragon, LivingEntity target) {
      return targetShot(dragon, target, false);
   }

   @Nullable
   private static DragonTridentFlight.Shot targetShot(EntityDragonBase dragon, LivingEntity target, boolean afterTurning) {
      Vec3 eye = dragon.getEyePosition();
      Vec3 currentOrigin = launchOrigin(dragon);
      AABB box = target.getBoundingBox();
      Vec3 center = box.getCenter();

      for(double height : AIM_HEIGHTS) {
         Vec3 aim = new Vec3(center.x, box.minY + box.getYsize() * height, center.z);
         if (clearSegment(dragon, eye, aim)) {
            Vec3 origin = currentOrigin;
            if (afterTurning) {
               Vec3 offset = aim.subtract(eye);
               double horizontal = offset.horizontalDistanceSqr();
               float yaw = horizontal > 1.0E-4D ? (float)(Mth.atan2(offset.z, offset.x) * (double)(180F / (float)Math.PI)) - 90.0F : dragon.yBodyRot;
               float pitch = (float)(-Math.atan2(offset.y, Math.sqrt(horizontal)) * (double)(180F / (float)Math.PI));
               origin = launchOrigin(dragon, yaw, pitch);
            }

            if (clearSegment(dragon, eye, origin)) {
               DragonTridentFlight.Ballistic arc = ballistic(aim.subtract(origin));
               if (clearArc(dragon, origin, arc)) {
                  return new DragonTridentFlight.Shot(aim, origin, arc.velocity());
               }
            }
         }
      }

      return null;
   }

   private static boolean clearSegment(EntityDragonBase dragon, Vec3 start, Vec3 end) {
      return com.example.dragonmaid.util.DragonLevels.of(dragon).clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, dragon)).getType() == Type.MISS;
   }

   private static boolean clearArc(EntityDragonBase dragon, Vec3 point, DragonTridentFlight.Ballistic arc) {
      Vec3 velocity = arc.velocity();

      for(int tick = 0; (double)tick < arc.flightTicks(); ++tick) {
         Vec3 next = point.add(velocity.scale(Math.min(1.0D, arc.flightTicks() - (double)tick)));
         if (!clearSegment(dragon, point, next)) {
            return false;
         }

         point = next;
         velocity = velocity.scale((double)0.99F).add(0.0D, (double)-0.05F, 0.0D);
      }

      return true;
   }

   @Nullable
   public static DragonTridentFlight launchAt(EntityDragonBase dragon, Vec3 target) {
      Vec3 origin = launchOrigin(dragon);
      Vec3 velocity = ballistic(target.subtract(origin)).velocity();
      return launch(dragon, origin, velocity, (float)velocity.length());
   }

   @Nullable
   public static DragonTridentFlight launchAt(EntityDragonBase dragon, DragonTridentFlight.Shot shot) {
      return launch(dragon, shot.origin(), shot.velocity(), (float)shot.velocity().length());
   }

   private static DragonTridentFlight.Ballistic ballistic(Vec3 offset) {
      double horizontalSqr = offset.horizontalDistanceSqr();
      double travel = 0.0D;
      double drop = 0.0D;
      double step = 1.0D;
      double fall = 0.0D;
      double bestSpeedSqr = Double.POSITIVE_INFINITY;
      double bestTravel = 1.0D;
      double bestDrop = 0.0D;
      int bestTick = 1;

      for(int tick = 1; tick <= 80; ++tick) {
         double nextTravel = travel + step;
         double nextDrop = drop + fall;
         double y = offset.y + nextDrop;
         double speedSqr = (horizontalSqr + y * y) / (nextTravel * nextTravel);
         if (speedSqr <= 6.25D) {
            double lower = 0.0D;
            double upper = 1.0D;

            for(int i = 0; i < 12; ++i) {
               double fraction = (lower + upper) * 0.5D;
               double distance = travel + step * fraction;
               double height = offset.y + drop + fall * fraction;
               if (horizontalSqr + height * height > 6.25D * distance * distance) {
                  lower = fraction;
               } else {
                  upper = fraction;
               }
            }

            return new DragonTridentFlight.Ballistic(offset.add(0.0D, drop + fall * upper, 0.0D).normalize().scale(2.5D), (double)(tick - 1) + upper);
         }

         if (speedSqr < bestSpeedSqr) {
            bestSpeedSqr = speedSqr;
            bestTravel = nextTravel;
            bestDrop = nextDrop;
            bestTick = tick;
         }

         travel = nextTravel;
         drop = nextDrop;
         step *= (double)0.99F;
         fall = fall * (double)0.99F + (double)0.05F;
      }

      return new DragonTridentFlight.Ballistic(offset.add(0.0D, bestDrop, 0.0D).scale(1.0D / bestTravel), (double)bestTick);
   }

   @Nullable
   public static DragonTridentFlight launch(EntityDragonBase dragon, Vec3 direction, float speed) {
      return launch(dragon, launchOrigin(dragon), direction, speed);
   }

   @Nullable
   private static DragonTridentFlight launch(EntityDragonBase dragon, Vec3 origin, Vec3 direction, float speed) {
      Level hands = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (hands instanceof ServerLevel level) {
         if (canHoldFlight(dragon) && !TailSweepSync.isBusy(dragon) && Double.isFinite(direction.lengthSqr()) && !(direction.lengthSqr() < 1.0E-6D) && Float.isFinite(speed) && !(speed <= 0.0F)) {
            DragonHands handsR905 = DragonHands.inventory(dragon);
            ItemStack weapon = DragonHands.mainHand(dragon);
            if (!handsR905.tridentAway() && SpecialWeapons.throwableIceTrident(dragon, weapon)) {
               if (!clearSegment(dragon, dragon.getEyePosition(), origin)) {
                  return null;
               }

               DragonTridentFlight flight = new DragonTridentFlight((EntityType)ModEntities.DRAGON_TRIDENT.get(), level);
               flight.original = weapon;
               flight.returnAt = level.getGameTime() + 80L;
               flight.loyalty = EnchantmentHelper.getLoyalty(weapon);
               flight.entityData.set(GLINT, weapon.hasFoil());
               flight.entityData.set(DISPLAY_STACK, weapon.copyWithCount(1));
               flight.setOwner(dragon);
               flight.setPos(origin);
               flight.shoot(direction.x, direction.y, direction.z, speed, 0.0F);
               if (level.addFreshEntity(flight) && handsR905.trackFlight(flight)) {
                  LivingSealCombat.rememberShot(dragon, flight);
                  dragon.playSound(SoundEvents.TRIDENT_THROW, 1.0F, 1.0F);
                  return flight;
               }

               flight.discard();
               return null;
            }

            return null;
         }
      }

      return null;
   }

   public long returnAt() {
      return this.returnAt;
   }

   public int loyalty() {
      return this.loyalty;
   }

   public void markReflectedBy(LivingEntity defender) {
      this.reflector = defender;
   }

   public boolean validFor(EntityDragonBase dragon) {
      return com.example.dragonmaid.util.DragonLevels.of(dragon) == this.level() && this.getOwner() == dragon && this.level().getGameTime() < this.returnAt && canHoldFlight(dragon) && DragonHands.mainHand(dragon) == this.original && SpecialWeapons.throwableIceTrident(dragon, this.original);
   }

   private static boolean canHoldFlight(EntityDragonBase dragon) {
      if (dragon.isAddedToWorld() && dragon.isAlive() && !dragon.isRemoved() && !dragon.isModelDead() && !HumanoidLife.isInjured(dragon) && !EntityGorgon.isStoneMob(dragon) && !dragon.isNoAi() && !dragon.isSleeping() && !dragon.isPassenger()) {
         if (dragon.isVehicle()) {
            LivingEntity var2 = dragon.getControllingPassenger();
            if (var2 instanceof Player) {
               Player pilot = (Player)var2;
               if (HumanoidFlight.validRider(dragon, pilot)) {
                  return true;
               }
            }
         } else if (dragon.getCommand() != 1 && !dragon.isOrderedToSit()) {
            return true;
         }
      }

      return false;
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(GLINT, false);
      this.entityData.define(RETURN_STRENGTH, 0);
      this.entityData.define(DISPLAY_STACK, ItemStack.EMPTY);
   }

   public boolean isFoil() {
      return this.entityData.get(GLINT);
   }

   public ItemStack displayStack() {
      return (ItemStack)this.entityData.get(DISPLAY_STACK);
   }

   public void tick() {
      label35: {
         Entity owner = this.getOwner();
         int strength = this.entityData.get(RETURN_STRENGTH);
         if (!this.level().isClientSide) {
            if (!(owner instanceof EntityDragonBase)) {
               break label35;
            }

            EntityDragonBase dragon = (EntityDragonBase)owner;
            if (!this.validFor(dragon) || !DragonHands.inventory(dragon).ownsFlight(this)) {
               break label35;
            }

            if (strength == -1 && this.level().getGameTime() >= this.returnStartsAt) {
               strength = this.loyalty + 1;
               this.entityData.set(RETURN_STRENGTH, strength);
               this.setNoPhysics(true);
               this.hasImpulse = true;
               this.playSound(SoundEvents.TRIDENT_RETURN, 1.0F, 1.0F);
            }
         }

         if (strength == -1) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
         }

         if (strength > 0 && owner instanceof EntityDragonBase dragon) {
            this.flyBack(dragon, strength);
            return;
         }

         super.tick();
         return;
      }

      this.discard();
   }

   private void flyBack(EntityDragonBase dragon, int strength) {
      Vec3 forward = Vec3.directionFromRotation(0.0F, dragon.yBodyRot);
      double scale = (double)DragonForms.modelScale(dragon) / 16.0D;
      Vec3 hand = dragon.position().add(-forward.z * 5.5D * scale, 12.5D * scale, forward.x * 5.5D * scale);
      Vec3 start = this.position();
      Vec3 toHand = hand.subtract(start);
      this.setPos(start.add(0.0D, toHand.y * 0.015D * (double)strength, 0.0D));
      this.setDeltaMovement(this.getDeltaMovement().scale(0.95D).add(toHand.normalize().scale(0.05D * (double)strength)));
      super.tick();
      if (!this.level().isClientSide) {
         Vec3 step = this.position().subtract(start);
         double along = Mth.clamp(toHand.dot(step) / Math.max(step.lengthSqr(), 1.0E-8D), 0.0D, 1.0D);
         if (toHand.subtract(step.scale(along)).lengthSqr() <= 0.12249999999999998D) {
            DragonHands.inventory(dragon).finishFlight(this);
         }
      }

   }

   private void waitAfterImpact() {
      this.returnStartsAt = this.level().getGameTime() + 10L;
      this.returnAt = this.returnStartsAt + 80L;
      this.entityData.set(RETURN_STRENGTH, -1);
      this.setDeltaMovement(Vec3.ZERO);
      this.setNoGravity(true);
      this.hasImpulse = true;
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide) {
         this.setPos(hit.getLocation().subtract(this.getDeltaMovement().normalize().scale(0.05D)));
         this.waitAfterImpact();
      }

   }

   protected boolean canHitEntity(Entity entity) {
      if (!this.level().isClientSide && this.entityData.get(RETURN_STRENGTH) == 0) {
         Entity var5 = this.getOwner();
         if (var5 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var5;
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (super.canHitEntity(entity)) {
                  if (this.reflector != null) {
                     if (living == dragon) {
                        LivingEntity var6 = this.reflector;
                        if (var6 instanceof EntityDragonBase) {
                           EntityDragonBase reflectingDragon = (EntityDragonBase)var6;
                           if (HumanoidTargetGoal.isEnemy(reflectingDragon, living)) {
                              return true;
                           }
                        } else if (LongswordProjectiles.canReturnTo(this.reflector, living)) {
                           return true;
                        }
                     }
                  } else if (HumanoidTargetGoal.isEnemy(dragon, living) && GuardEscort.reachableTarget(dragon, living)) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (this.canHitEntity(hit.getEntity())) {
         Entity var4 = this.getOwner();
         if (var4 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var4;
            var4 = hit.getEntity();
            if (var4 instanceof LivingEntity) {
               LivingEntity victim = (LivingEntity)var4;
               this.setPos(hit.getLocation());
               this.waitAfterImpact();
               if (this.reflector != null) {
                  victim.hurt(this.damageSources().trident(this, this.reflector), 8.0F + EnchantmentHelper.getDamageBonus(this.original, victim.getMobType()));
               } else if (HumanoidCombat.thrownTrident(dragon, victim, this.original, this.damageSources().trident(this, dragon))) {
                  EnchantmentHelper.doPostHurtEffects(victim, dragon);
                  EnchantmentHelper.doPostDamageEffects(dragon, victim);
                  this.original.hurtAndBreak(1, dragon, (d) -> d.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                  DragonHands.inventory(dragon).setChanged();
               }

               this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
               return;
            }
         }
      }

   }

   public void playerTouch(Player player) {
   }

   protected ItemStack getPickupItem() {
      return ItemStack.EMPTY;
   }

   private static record Ballistic(Vec3 velocity, double flightTicks) {
   }

   public static record Shot(Vec3 aim, Vec3 origin, Vec3 velocity) {
   }
}
