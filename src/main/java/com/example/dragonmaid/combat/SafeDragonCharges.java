package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import com.iafenvoy.iceandfire.entity.EntityDragonFireCharge;
import com.iafenvoy.iceandfire.entity.EntityDragonIceCharge;
import com.iafenvoy.iceandfire.entity.EntityDragonLightningCharge;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Vector3f;

public final class SafeDragonCharges {
   private static final String SAFE = "DragonMaidSafeCharge";
   private static final String AGE = "DragonMaidChargeAge";
   public static final int MAX_AGE_TICKS = 160;

   private SafeDragonCharges() {
   }

   public static boolean isSafe(EntityDragonCharge charge) {
      return charge.getPersistentData().getBoolean("DragonMaidSafeCharge");
   }

   public static EntityDragonCharge launch(EntityDragonBase dragon, LivingEntity target) {
      return HumanoidTargetGoal.isEnemy(dragon, target) && dragon.hasLineOfSight(target) ? launch(dragon, target.getBoundingBox().getCenter()) : null;
   }

   static EntityDragonCharge launch(EntityDragonBase dragon, Vec3 aim) {
      Level origin = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (origin instanceof ServerLevel level) {
         if (DragonForms.isHumanoid(dragon) && dragon.getDragonStage() >= 5) {
            Vec3 originR904 = dragon.getEyePosition();
            Vec3 direction = aim.subtract(originR904).normalize();
            if (direction.lengthSqr() < 0.5D) {
               return null;
            }

            EntityDragonCharge charge = (EntityDragonCharge)(dragon instanceof EntityIceDragon ? new EntityDragonIceCharge((EntityType)IafEntities.ICE_DRAGON_CHARGE.get(), level, dragon, direction.x, direction.y, direction.z) : (dragon instanceof EntityLightningDragon ? new EntityDragonLightningCharge((EntityType)IafEntities.LIGHTNING_DRAGON_CHARGE.get(), level, dragon, direction.x, direction.y, direction.z) : new EntityDragonFireCharge((EntityType)IafEntities.FIRE_DRAGON_CHARGE.get(), level, dragon, direction.x, direction.y, direction.z)));
            charge.setPos(originR904);
            charge.setDeltaMovement(direction.scale(0.65D));
            charge.getPersistentData().putBoolean("DragonMaidSafeCharge", true);
            charge.getPersistentData().putInt("DragonMaidChargeStage", dragon.getDragonStage());
            charge.getPersistentData().putFloat("DragonMaidChargeBreathMultiplier", DragonAccessories.breathDamageMultiplier(dragon));
            if (!level.addFreshEntity(charge)) {
               return null;
            }

            LivingSealCombat.rememberShot(dragon, charge);
            BreathAnimationSync.shot(dragon, 2);
            return charge;
         }
      }

      return null;
   }

   public static void age(EntityDragonCharge charge) {
      if (!charge.level().isClientSide && isSafe(charge)) {
         int age = charge.getPersistentData().getInt("DragonMaidChargeAge") + 1;
         charge.getPersistentData().putInt("DragonMaidChargeAge", age);
         if (age >= 160) {
            charge.discard();
         }

      }
   }

   public static void impact(EntityDragonCharge charge, HitResult hit) {
      Level center = charge.level();
      if (center instanceof ServerLevel level) {
         if (hit.getType() != Type.MISS) {
            Vec3 centerR180 = hit.getLocation().subtract(charge.getDeltaMovement().normalize().scale(0.05D));
            Entity stage = charge.getOwner();
            if (stage instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)stage;
               if (dragon.isAlive() && !dragon.isModelDead()) {
                  int stageR478 = charge.getPersistentData().getInt("DragonMaidChargeStage");
                  CompoundTag data = charge.getPersistentData();
                  float bonus = data.contains("DragonMaidChargeBreathMultiplier") ? data.getFloat("DragonMaidChargeBreathMultiplier") : DragonAccessories.breathDamageMultiplier(dragon);

                  for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, (new AABB(centerR180, centerR180)).inflate(3.0D), (entity) -> HumanoidTargetGoal.isEnemy(dragon, entity))) {
                     if (!(enemy.getBoundingBox().getCenter().distanceToSqr(centerR180) > 9.0D) && level.clip(new ClipContext(centerR180, enemy.getBoundingBox().getCenter(), Block.COLLIDER, Fluid.NONE, charge)).getType() == Type.MISS) {
                        LivingSealCombat.hit(dragon, LivingSealCombat.shot(charge), () -> HumanoidCombat.damage(dragon, enemy, stageR478, charge.getDamage() * (float)stageR478 * bonus));
                     }
                  }
               }
            }

            impactParticles(level, charge, centerR180);
            level.playSound((Player)null, centerR180.x, centerR180.y, centerR180.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 0.95F);
            charge.discard();
            return;
         }
      }

   }

   private static void impactParticles(ServerLevel level, EntityDragonCharge charge, Vec3 center) {
      boolean ice = charge instanceof EntityDragonIceCharge;
      boolean lightning = charge instanceof EntityDragonLightningCharge;
      ParticleOptions primary = ice ? ParticleTypes.SNOWFLAKE : (lightning ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME);
      ParticleOptions accent = (ParticleOptions)(ice ? new DustParticleOptions(new Vector3f(0.45F, 0.8F, 1.0F), 1.8F) : (lightning ? new DustParticleOptions(new Vector3f(0.7F, 0.4F, 1.0F), 1.8F) : ParticleTypes.LARGE_SMOKE));
      level.sendParticles(primary, center.x, center.y, center.z, 48, 1.1D, 1.1D, 1.1D, 0.2D);
      level.sendParticles(accent, center.x, center.y, center.z, 24, 1.4D, 1.4D, 1.4D, 0.06D);

      for(int i = 0; i < 48; ++i) {
         double y = 1.0D - 2.0D * ((double)i + 0.5D) / 48.0D;
         double radius = Math.sqrt(1.0D - y * y);
         double angle = (double)i * 2.399963229728653D;
         double x = Math.cos(angle) * radius;
         double z = Math.sin(angle) * radius;
         level.sendParticles(primary, center.x + x * 1.5D, center.y + y * 1.5D, center.z + z * 1.5D, 0, x * 0.4D, y * 0.4D, z * 0.4D, 1.0D);
      }

      for(int i = 0; i < 40; ++i) {
         double angle = (double)i * Math.PI * 2.0D / 40.0D;
         level.sendParticles(primary, center.x + Math.cos(angle) * 2.6D, center.y, center.z + Math.sin(angle) * 2.6D, 0, Math.cos(angle) * 0.18D, 0.03D, Math.sin(angle) * 0.18D, 1.0D);
      }

      if (lightning) {
         level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 16, 0.7D, 0.7D, 0.7D, 0.25D);
      }

   }
}
