package com.example.dragonmaid.combat;

import com.example.dragonmaid.entity.ModEntities;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonLightningCharge;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MiniatureLightningCharge extends EntityDragonLightningCharge {
   private static final EntityDataAccessor<Boolean> LARGE = SynchedEntityData.defineId(MiniatureLightningCharge.class, EntityDataSerializers.BOOLEAN);
   private int stage;
   private int life;
   private float damage;
   private double remaining;

   public MiniatureLightningCharge(EntityType<? extends MiniatureLightningCharge> type, Level level) {
      super(type, level);
   }

   static void launch(EntityDragonBase dragon, Vec3 origin, Vec3 direction) {
      MiniatureLightningCharge shot = new MiniatureLightningCharge((EntityType)ModEntities.MINI_LIGHTNING.get(), com.example.dragonmaid.util.DragonLevels.of(dragon));
      shot.setOwner(dragon);
      shot.setPos(origin);
      shot.stage = dragon.getDragonStage();
      shot.entityData.set(LARGE, shot.stage >= 5);
      shot.damage = MiniatureCombat.damage(dragon);
      shot.remaining = MiniatureBalance.range.get();
      shot.setDeltaMovement(direction.scale(MiniatureBalance.boltSpeed.get()));
      if (com.example.dragonmaid.util.DragonLevels.of(dragon).addFreshEntity(shot)) {
         LivingSealCombat.rememberShot(dragon, shot);
         MiniatureBreathSounds.launch(dragon, origin);
      }

   }

   public boolean enhanced() {
      return this.entityData.get(LARGE);
   }

   public double blastRadius() {
      return this.enhanced() ? Math.max(MiniatureBalance.elderRadius.get(), MiniatureBalance.boltRadius.get()) : MiniatureBalance.boltRadius.get();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(LARGE, false);
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (LARGE.equals(key)) {
         this.refreshDimensions();
      }

   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(this.enhanced() ? 0.48F : 0.28F, this.enhanced() ? 0.48F : 0.28F);
   }

   public void tick() {
      label29: {
         if (!this.level().isClientSide) {
            if ((double)(++this.life) > Math.ceil(MiniatureBalance.range.get() / MiniatureBalance.boltSpeed.get()) + 2.0D || this.remaining <= 1.0E-4D) {
               break label29;
            }

            Entity step = this.getOwner();
            if (!(step instanceof EntityDragonBase)) {
               break label29;
            }

            EntityDragonBase owner = (EntityDragonBase)step;
            if (!owner.isAlive() || owner.isModelDead()) {
               break label29;
            }

            double stepR626 = this.getDeltaMovement().length();
            if (stepR626 > this.remaining) {
               this.setDeltaMovement(this.getDeltaMovement().scale(this.remaining / stepR626));
            }

            this.remaining -= Math.min(stepR626, this.remaining);
         }

         super.tick();
         return;
      }

      this.discard();
   }

   protected float getInertia() {
      return 1.0F;
   }

   protected ParticleOptions getTrailParticle() {
      return ParticleTypes.ELECTRIC_SPARK;
   }

   protected boolean canHitMob(Entity candidate) {
      Entity var4 = this.getOwner();
      if (var4 instanceof EntityDragonBase dragon) {
         if (candidate instanceof LivingEntity living) {
            if (HumanoidTargetGoal.isEnemy(dragon, living)) {
               return true;
            }
         }
      }

      return false;
   }

   protected void onHit(HitResult hit) {
      if (!this.isRemoved()) {
         Level center = this.level();
         if (center instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)center;
            if (hit.getType() != Type.MISS) {
               Vec3 centerR265 = this.contactPoint(hit).subtract(this.getDeltaMovement().normalize().scale(0.04D));
               double radius = this.blastRadius();
               Entity var7 = this.getOwner();
               if (var7 instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)var7;
                  if (dragon.isAlive() && !dragon.isModelDead()) {
                     for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, (new AABB(centerR265, centerR265)).inflate(radius), (target) -> HumanoidTargetGoal.isEnemy(dragon, target))) {
                        AABB box = enemy.getBoundingBox();
                        Vec3 sample = box.contains(centerR265) ? centerR265 : (Vec3)box.clip(centerR265, box.getCenter()).orElse(box.getCenter());
                        if (centerR265.distanceToSqr(sample) <= radius * radius && MiniatureCombat.clear(dragon, centerR265, box.getCenter()) && LivingSealCombat.hit(dragon, LivingSealCombat.shot(this), () -> enemy.hurt(IafDamageTypes.causeDragonLightningDamage(dragon), this.damage))) {
                           enemy.knockback(this.enhanced() ? 0.65D : 0.4D, dragon.getX() - enemy.getX(), dragon.getZ() - enemy.getZ());
                        }
                     }
                  }
               }

               level.sendParticles(ParticleTypes.ELECTRIC_SPARK, centerR265.x, centerR265.y, centerR265.z, this.enhanced() ? 28 : 13, radius / 4.0D, radius / 4.0D, radius / 4.0D, 0.12D);
               level.sendParticles(ParticleTypes.FLASH, centerR265.x, centerR265.y, centerR265.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
               if (!this.isSilent()) {
                  var7 = this.getOwner();
                  if (var7 instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)var7;
                     MiniatureBreathSounds.impact(dragon, centerR265, this.enhanced() ? 0.8F : 0.55F);
                  }
               }

               this.discard();
               return;
            }
         }
      }

   }

   private Vec3 contactPoint(HitResult hit) {
      if (hit instanceof EntityHitResult entityHit) {
         Vec3 from = this.position();
         AABB bounds = entityHit.getEntity().getBoundingBox().inflate((double)0.3F);
         return bounds.contains(from) ? from : (Vec3)bounds.clip(from, from.add(this.getDeltaMovement())).orElse(hit.getLocation());
      } else {
         return hit.getLocation();
      }
   }

   public void addAdditionalSaveData(CompoundTag nbt) {
      super.addAdditionalSaveData(nbt);
      nbt.putInt("ShotStage", this.stage);
      nbt.putFloat("ShotDamage", this.damage);
      nbt.putInt("ShotLife", this.life);
      nbt.putDouble("ShotRemaining", this.remaining);
   }

   public void readAdditionalSaveData(CompoundTag nbt) {
      super.readAdditionalSaveData(nbt);
      this.stage = nbt.getInt("ShotStage");
      this.entityData.set(LARGE, this.stage >= 5);
      this.damage = nbt.getFloat("ShotDamage");
      this.life = nbt.getInt("ShotLife");
      this.remaining = nbt.getDouble("ShotRemaining");
   }
}
