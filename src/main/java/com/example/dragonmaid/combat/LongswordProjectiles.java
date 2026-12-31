package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.entity.DragonTridentFlight;
import com.example.dragonmaid.item.BladeEnchantments;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import com.iafenvoy.iceandfire.entity.EntityHydraBreath;
import com.iafenvoy.iceandfire.entity.EntityMultipartPart;
import com.iafenvoy.iceandfire.entity.EntitySeaSerpentBubbles;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class LongswordProjectiles {
   private static final String REFLECTED = "DragonMaidWingGuardReflected";
   private static final String DEFLECTOR = "DragonMaidLongswordDeflector";
   private static final String CHARGE_DAMAGE = "DragonMaidDeflectedChargeDamage";
   private static final float WING_GUARD_CHANCE = 0.5F;
   private static final Map<Projectile, LongswordProjectiles.DeflectionAttempt> ATTEMPTS = new WeakHashMap();

   private LongswordProjectiles() {
   }

   static boolean isProjectile(DamageSource source) {
      return !source.is(DamageTypeTags.IS_EXPLOSION) && (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile);
   }

   static void observeRangedDamage(EntityDragonBase dragon, DamageSource source) {
      Entity var3 = source.getEntity();
      if (var3 instanceof LivingEntity attacker) {
         if (isProjectile(source) || source.is(DamageTypes.SONIC_BOOM) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(IafDamageTypes.DRAGON_FIRE_TYPE) || source.is(IafDamageTypes.DRAGON_ICE_TYPE) || source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
            recordShot(dragon, attacker);
         }
      }

   }

   private static void recordShot(EntityDragonBase dragon, LivingEntity attacker) {
      if (SpecialWeapons.wingGuard(dragon) && SpecialWeapons.trained(dragon) && canReturnTo(dragon, attacker)) {
         DragonShield.of(dragon).recordRangedHit(com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void impact(ProjectileImpactEvent event) {
      Projectile shot = event.getProjectile();
      Level struck = shot.level();
      if (struck instanceof ServerLevel level) {
         if (!shot.isRemoved() && !shot.noPhysics && !(shot instanceof FishingHook)) {
            HitResult var13 = event.getRayTraceResult();
            if (var13 instanceof EntityHitResult) {
               EntityHitResult hit = (EntityHitResult)var13;
               Entity struckR672 = hit.getEntity();
               if (struckR672 instanceof EntityMultipartPart) {
                  EntityMultipartPart part = (EntityMultipartPart)struckR672;
                  struckR672 = part.getParent();
               }

               if (struckR672 instanceof LivingEntity) {
                  LivingEntity defender = (LivingEntity)struckR672;
                  LivingEntity reflector = reflectedBy(level, shot);
                  if (reflector != null && !canReturnTo(reflector, defender)) {
                     event.setCanceled(true);
                     return;
                  }

                  if (reflector != null && hitWithReturnedIafProjectile(shot, hit.getEntity(), defender, reflector)) {
                     event.setCanceled(true);
                     return;
                  }

                  if (!BladeCombat.longswordGuardActive(defender)) {
                     return;
                  }

                  boolean var10000;
                  label66: {
                     if (defender instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)defender;
                        if (SpecialWeapons.wingGuard(dragon)) {
                           var10000 = true;
                           break label66;
                        }
                     }

                     var10000 = false;
                  }

                  boolean wingGuard = var10000;
                  Vec3 motion = shot.getDeltaMovement();
                  Vec3 incoming = new Vec3(-motion.x, 0.0D, -motion.z);
                  if (incoming.lengthSqr() < 1.0E-6D) {
                     incoming = new Vec3(shot.getX() - defender.getX(), 0.0D, shot.getZ() - defender.getZ());
                  }

                  if (!BladeCombat.facesIncoming(defender, incoming.normalize())) {
                     return;
                  }

                  if (wingGuard && defender instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)defender;
                     Entity var12 = shot.getOwner();
                     if (var12 instanceof LivingEntity) {
                        LivingEntity attacker = (LivingEntity)var12;
                        recordShot(dragon, attacker);
                     }
                  }

                  if (tryDeflect(level, shot, defender, wingGuard)) {
                     event.setCanceled(true);
                     return;
                  }

                  if (!wingGuard) {
                     return;
                  }

                  event.setCanceled(true);
                  if (shot instanceof AbstractArrow) {
                     Vec3 away = incoming.normalize();
                     shot.setDeltaMovement(away.x * 0.15D + away.z * 0.25D, -0.2D, away.z * 0.15D - away.x * 0.25D);
                     shot.hasImpulse = true;
                     shot.hurtMarked = true;
                  } else {
                     shot.discard();
                  }

                  blocked(defender);
                  return;
               }

               return;
            }
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void directAttack(LivingAttackEvent event) {
      DamageSource source = event.getSource();
      LivingEntity defender = event.getEntity();
      if (!(event.getAmount() <= 0.0F)) {
         Level shot = defender.level();
         if (shot instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)shot;
            Entity wingGuard = source.getDirectEntity();
            Projectile var10000;
            if (wingGuard instanceof Projectile) {
               Projectile projectile = (Projectile)wingGuard;
               var10000 = projectile;
            } else {
               var10000 = null;
            }

            Projectile shotR701 = var10000;
            LivingEntity reflector = shotR701 == null ? null : reflectedBy(level, shotR701);
            if (reflector != null && !canReturnTo(reflector, defender)) {
               event.setCanceled(true);
               return;
            }

            if (isProjectile(source) && !source.is(DamageTypeTags.BYPASSES_SHIELD) && BladeCombat.longswordGuardActive(defender) && BladeCombat.facesIncoming(defender, BladeCombat.incomingDirection(defender, source))) {
               boolean var13 = false;
               label61: {
                  if (defender instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)defender;
                     if (SpecialWeapons.wingGuard(dragon)) {
                        var13 = true;
                        break label61;
                     }
                  }

                  var13 = false;
               }

               boolean wingGuardR685 = var13;
               boolean reflected = shotR701 != null && tryDeflect(level, shotR701, defender, wingGuardR685);
               if (reflected || wingGuardR685) {
                  if (defender instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)defender;
                     observeRangedDamage(dragon, source);
                  }

                  if (!reflected) {
                     blocked(defender);
                  }

                  event.setCanceled(true);
               }

               return;
            }

            return;
         }
      }

   }

   private static boolean tryDeflect(ServerLevel level, Projectile shot, LivingEntity defender, boolean wingGuard) {
      if (!shot.isRemoved() && !shot.noPhysics && !(shot instanceof FishingHook) && !shot.getPersistentData().getBoolean("DragonMaidWingGuardReflected")) {
         Entity chance = shot.getOwner();
         if (chance instanceof LivingEntity) {
            LivingEntity attacker = (LivingEntity)chance;
            if (canReturnTo(defender, attacker)) {
               float chanceR599 = BladeEnchantments.deflectionChance(defender.getUseItem()) + (wingGuard ? 0.5F : 0.0F);
               if (chanceR599 <= 0.0F) {
                  return false;
               }

               LongswordProjectiles.DeflectionAttempt last = (LongswordProjectiles.DeflectionAttempt)ATTEMPTS.get(shot);
               if (last != null && last.tick() == level.getGameTime() && last.defender().equals(defender.getUUID())) {
                  return false;
               }

               ATTEMPTS.put(shot, new LongswordProjectiles.DeflectionAttempt(defender.getUUID(), level.getGameTime()));
               if (!(defender.getRandom().nextFloat() >= chanceR599) && reflect(level, shot, defender, attacker)) {
                  markReflected(shot, defender);
                  if (!defender.isSilent()) {
                     level.playSound((Player)null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, defender.getSoundSource(), 1.0F, 1.35F);
                  }

                  playGuardImpact(defender);
                  return true;
               }

               return false;
            }
         }
      }

      return false;
   }

   public static boolean canReturnTo(LivingEntity defender, LivingEntity attacker) {
      if (attacker != defender && attacker.isAlive() && !attacker.isSpectator() && attacker.level() == defender.level() && !defender.isAlliedTo(attacker)) {
         Player var10000;
         if (defender instanceof Player) {
            Player player = (Player)defender;
            var10000 = player;
         } else {
            var10000 = null;
         }

         Player owner = var10000;
         if (defender instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)defender;
            if (CombatLists.protectedFrom(dragon, attacker)) {
               return false;
            }

            LivingEntity var5 = dragon.getOwner();
            if (var5 instanceof Player) {
               Player player = (Player)var5;
               owner = player;
            }
         } else if (owner != null && CompanionRelations.protectedOwners(attacker).contains(owner.getUUID())) {
            return false;
         }

         if (attacker instanceof Player) {
            Player player = (Player)attacker;
            if (player.isCreative() || defender.getServer() == null || !defender.getServer().isPvpAllowed() || owner != null && !owner.canHarmPlayer(player)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static LivingEntity reflectedBy(ServerLevel level, Projectile shot) {
      CompoundTag data = shot.getPersistentData();
      if (!data.getBoolean("DragonMaidWingGuardReflected")) {
         return null;
      } else {
         Entity entity = data.hasUUID("DragonMaidLongswordDeflector") ? level.getEntity(data.getUUID("DragonMaidLongswordDeflector")) : (shot instanceof ThrownTrident ? null : shot.getOwner());
         LivingEntity var10000;
         if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)entity;
            var10000 = living;
         } else {
            var10000 = null;
         }

         return var10000;
      }
   }

   private static void markReflected(Projectile shot, LivingEntity defender) {
      shot.getPersistentData().putBoolean("DragonMaidWingGuardReflected", true);
      shot.getPersistentData().putUUID("DragonMaidLongswordDeflector", defender.getUUID());
   }

   private static boolean reflect(ServerLevel level, Projectile shot, LivingEntity defender, LivingEntity attacker) {
      if (shot instanceof ShulkerBullet) {
         ShulkerBullet returned = new ShulkerBullet(level, defender, attacker, Axis.Y);
         returned.setPos(shot.position());
         markReflected(returned, defender);
         if (!level.addFreshEntity(returned)) {
            return false;
         } else {
            shot.discard();
            return true;
         }
      } else {
         Vec3 aim = attacker.getBoundingBox().getCenter().subtract(shot.position());
         if (aim.lengthSqr() < 1.0E-6D) {
            return false;
         } else {
            float speed = (float)Math.max(1.4D, shot.getDeltaMovement().length());
            if (shot instanceof AbstractArrow && !shot.isNoGravity()) {
               double travel = Math.min(20.0D, aim.horizontalDistance() / (double)speed);
               aim = aim.add(0.0D, 0.025D * travel * travel, 0.0D);
            }

            Vec3 direction = aim.normalize();
            if (shot instanceof EntityDragonCharge) {
               EntityDragonCharge charge = (EntityDragonCharge)shot;
               if (attacker instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)attacker;
                  shot.getPersistentData().putFloat("DragonMaidDeflectedChargeDamage", charge.getDamage() * (float)dragon.getDragonStage());
               }
            }

            if (shot instanceof DragonTridentFlight) {
               DragonTridentFlight trident = (DragonTridentFlight)shot;
               trident.markReflectedBy(defender);
            }

            if (!(shot instanceof ThrownTrident) && !(shot instanceof ThrownEnderpearl)) {
               if (shot instanceof AbstractArrow) {
                  AbstractArrow arrow = (AbstractArrow)shot;
                  AbstractArrow.Pickup pickup = arrow.pickup;
                  arrow.setOwner(defender);
                  arrow.pickup = pickup;
               } else {
                  shot.setOwner(defender);
               }
            }

            if (shot instanceof AbstractHurtingProjectile) {
               AbstractHurtingProjectile powered = (AbstractHurtingProjectile)shot;
               Vec3 acceleration = direction.scale(0.1D);
               powered.xPower = acceleration.x;
               powered.yPower = acceleration.y;
               powered.zPower = acceleration.z;
            }

            shot.shoot(aim.x, aim.y, aim.z, speed, 0.0F);
            shot.hasImpulse = true;
            shot.hurtMarked = true;
            return true;
         }
      }
   }

   private static boolean hitWithReturnedIafProjectile(Projectile shot, Entity struck, LivingEntity victim, LivingEntity reflector) {
      if (shot instanceof EntityDragonCharge charge) {
         CompoundTag data = shot.getPersistentData();
         if (!data.contains("DragonMaidDeflectedChargeDamage")) {
            return false;
         }

         DamageSource damage = new DamageSource(charge.causeDamage(reflector).typeHolder(), shot, reflector);
         struck.hurt(damage, data.getFloat("DragonMaidDeflectedChargeDamage"));
      } else if (shot instanceof EntityHydraBreath) {
         if (struck.hurt(shot.damageSources().mobProjectile(shot, reflector), 2.0F)) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, 60));
         }
      } else {
         if (!(shot instanceof EntitySeaSerpentBubbles)) {
            return false;
         }

         struck.hurt(shot.damageSources().mobProjectile(shot, reflector), 6.0F);
      }

      shot.discard();
      return true;
   }

   private static void blocked(LivingEntity defender) {
      defender.playSound(SoundEvents.SHIELD_BLOCK, 0.8F, 1.15F);
      playGuardImpact(defender);
   }

   private static void playGuardImpact(LivingEntity defender) {
      if (defender instanceof EntityDragonBase dragon) {
         if (DragonForms.state(dragon).dragonmaid$getAction() != 9) {
            BladeMotion.begin(dragon, 8);
         }
      }

   }

   private static record DeflectionAttempt(UUID defender, long tick) {
   }
}
