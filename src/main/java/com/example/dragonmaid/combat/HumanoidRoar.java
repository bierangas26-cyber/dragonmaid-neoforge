package com.example.dragonmaid.combat;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public final class HumanoidRoar {
   private static final String NEXT_ROAR = "DragonMaidNextRoar";

   private HumanoidRoar() {
   }

   public static boolean isRoaring(EntityDragonBase dragon) {
      return (dragon.getAnimation() == EntityDragonBase.ANIMATION_ROAR || dragon.getAnimation() == EntityDragonBase.ANIMATION_EPIC_ROAR) && dragon.getAnimationTick() < 20;
   }

   public static void onNativeRoar(EntityDragonBase dragon) {
      if (dragon instanceof EntityLightningDragon lightning) {
         Level now = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (now instanceof ServerLevel level) {
            if (!DragonForms.isHumanoid(dragon) && dragon.isTame() && dragon.getDragonStage() >= 4 && dragon.isAlive() && !dragon.isModelDead() && !dragon.isSleeping() && !dragon.isOrderedToSit() && !dragon.isPassenger() && !dragon.isNoAi() && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 3) {
               long nowR500 = level.getGameTime();
               LivingEntity target = dragon.getTarget();
               double radius = dragon.getDragonStage() >= 5 ? 16.0D : 12.0D;
               if (dragon.getPersistentData().getLong("DragonMaidNextRoar") <= nowR500 && target != null && HumanoidTargetGoal.isEnemy(dragon, target) && !(dragon.distanceToSqr(target) > radius * radius) && dragon.hasLineOfSight(target)) {
                  dragon.getPersistentData().putLong("DragonMaidNextRoar", nowR500 + (long)((Integer)DragonMaidConfig.ROAR_COOLDOWN.get()).intValue());
                  strikeWithRoar(level, lightning);
                  return;
               }

               return;
            }
         }
      }

   }

   public static void tryRoar(EntityDragonBase dragon) {
      Level now = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (now instanceof ServerLevel level) {
         if (DragonForms.isHumanoid(dragon) && !TailSweepSync.isBusy(dragon) && dragon.isTame() && dragon.isAlive() && !dragon.isModelDead() && dragon.getDragonStage() >= 4 && !dragon.isOrderedToSit() && !dragon.isSleeping() && !dragon.isPassenger() && !dragon.isNoAi() && !EntityGorgon.isStoneMob(dragon)) {
            long nowR705 = level.getGameTime();
            if (dragon.getPersistentData().getLong("DragonMaidNextRoar") > nowR705) {
               return;
            }

            LivingEntity target = dragon.getTarget();
            double radius = dragon.getDragonStage() >= 5 ? 16.0D : 12.0D;
            if (target != null && HumanoidTargetGoal.isEnemy(dragon, target) && !(dragon.distanceToSqr(target) > radius * radius) && dragon.hasLineOfSight(target)) {
               dragon.getPersistentData().putLong("DragonMaidNextRoar", nowR705 + (long)((Integer)DragonMaidConfig.ROAR_COOLDOWN.get()).intValue());
               dragon.setAnimation(dragon.getDragonStage() >= 5 ? EntityDragonBase.ANIMATION_EPIC_ROAR : EntityDragonBase.ANIMATION_ROAR);
               dragon.setAnimationTick(0);
               dragon.playSound(dragon.getRoarSound(), 1.5F, dragon.getDragonStage() >= 5 ? 0.85F : 1.0F);
               int duration = dragon.getDragonStage() >= 5 ? 300 : 200;
               boolean enhanced = DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ROAR_MAJESTY);
               if (enhanced) {
                  duration = Math.round((float)duration * 1.25F);
               }

               for(LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, dragon.getBoundingBox().inflate(radius), (e) -> e != dragon && e.isAlive() && dragon.distanceToSqr(e) <= radius * radius && dragon.hasLineOfSight(e))) {
                  if (isAlly(dragon, living)) {
                     living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, enhanced ? 1 : 0));
                  } else if (HumanoidTargetGoal.isEnemy(dragon, living)) {
                     if (living instanceof EntityDragonBase) {
                        EntityDragonBase other = (EntityDragonBase)living;
                        if (other.getDragonStage() >= dragon.getDragonStage()) {
                           continue;
                        }
                     }

                     if (!living.getItemBySlot(EquipmentSlot.HEAD).is((Item)IafItems.EARPLUGS.get())) {
                        living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, enhanced ? 1 : 0));
                     }
                  }
               }

               Vec3 mouth = dragon.getEyePosition();
               level.sendParticles(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z, 16, 0.35D, 0.2D, 0.35D, 0.12D);
               if (dragon instanceof EntityLightningDragon) {
                  EntityLightningDragon lightning = (EntityLightningDragon)dragon;
                  if (DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 3) {
                     strikeWithRoar(level, lightning);
                  }
               }

               return;
            }

            return;
         }
      }

   }

   private static void strikeWithRoar(ServerLevel level, EntityLightningDragon dragon) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
      if (bolt != null) {
         Vec3 center = dragon.position();
         bolt.moveTo(center);
         bolt.setVisualOnly(true);
         if (level.addFreshEntity(bolt)) {
            if (!ForgeEventFactory.onEntityStruckByLightning(dragon, bolt)) {
               dragon.hurt(dragon.damageSources().lightningBolt(), bolt.getDamage());
            }

            AABB strike = new AABB(center.x - 3.0D, center.y - 3.0D, center.z - 3.0D, center.x + 3.0D, center.y + 9.0D, center.z + 3.0D);

            for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, strike, (living) -> !living.fireImmune() && HumanoidTargetGoal.isEnemy(dragon, living))) {
               if (!ForgeEventFactory.onEntityStruckByLightning(enemy, bolt)) {
                  enemy.setSecondsOnFire(8);
               }
            }

         }
      }
   }

   private static boolean isAlly(EntityDragonBase dragon, LivingEntity living) {
      return CompanionRelations.isAlly(dragon, living);
   }
}
