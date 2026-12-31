package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.item.CompanionBladeItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.forge.component.EntityDataProvider;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HumanoidCombat {
   public static final double PRIMARY_SAFETY_REACH = 5.0D;
   private static final double WEAPON_REACH_BONUS = 1.0D;
   private static final Map<EntityDragonBase, Integer> FORGE_SOUND_TICKS = new WeakHashMap();

   private HumanoidCombat() {
   }

   public static void stopBreath(EntityDragonBase dragon) {
      dragon.setBreathingFire(false);
      if (dragon instanceof EntityLightningDragon lightning) {
         lightning.setHasLightningTarget(false);
      }

   }

   public static double clawReach(EntityDragonBase dragon) {
      return naturalClawReach(dragon) + (DragonHands.availableMainHand(dragon).isEmpty() ? 0.0D : 1.0D) + SpecialWeapons.longswordExtraReach(dragon);
   }

   public static double naturalClawReach(EntityDragonBase dragon) {
      double var10000;
      switch (dragon.getDragonStage()) {
         case 4:
            var10000 = 2.3D;
            break;
         case 5:
            var10000 = 2.5D;
            break;
         default:
            var10000 = 2.2D;
      }

      return var10000;
   }

   public static void claw(EntityDragonBase dragon, double reach) {
      claw(dragon, reach, dragon.getTarget(), DragonCombatAccessories.clawRadius(dragon, reach));
   }

   public static void claw(EntityDragonBase dragon, double reach, LivingEntity primary, double primaryReach) {
      if (!TailSweepSync.isBusy(dragon)) {
         Level weapon = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (weapon instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)weapon;
            reach = DragonCombatAccessories.clawRadius(dragon, reach);
            ItemStack var19 = DragonHands.availableMainHand(dragon);
            double unarmed = dragon.getAttributeValue(Attributes.ATTACK_DAMAGE);
            double armed = armedDamage(unarmed, var19);
            LivingEntity struck = null;
            LivingSealCombat.Attack attack = LivingSealCombat.beginAttack(dragon);
            Vec3 forward = primary != null && primary.level() == level ? primary.position().subtract(dragon.position()).normalize() : dragon.getLookAngle();
            if (primary != null && HumanoidTargetGoal.isEnemy(dragon, primary) && GuardEscort.reachableTarget(dragon, primary) && dragon.distanceToSqr(primary) <= primaryReach * primaryReach && dragon.hasLineOfSight(primary) && LivingSealCombat.hit(dragon, attack, () -> clawHit(dragon, primary, var19, unarmed, armed, true, 1.0D))) {
               struck = primary;
            }

            for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, dragon.getBoundingBox().inflate(reach), (e) -> e != primary && HumanoidTargetGoal.isEnemy(dragon, e))) {
               Vec3 delta = enemy.position().subtract(dragon.position());
               if (!(delta.lengthSqr() > reach * reach) && !(delta.normalize().dot(forward) < 0.0D) && GuardEscort.reachableTarget(dragon, enemy) && dragon.hasLineOfSight(enemy) && LivingSealCombat.hit(dragon, attack, () -> clawHit(dragon, enemy, var19, unarmed, armed, false, 1.0D)) && struck == null) {
                  struck = enemy;
               }
            }

            if (struck != null) {
               applyWeaponHit(dragon, var19, struck);
            }

            if (SpecialWeapons.isDragonLongsword(var19)) {
               BladeCombat.longswordSweepVisual(dragon, forward, reach);
            } else {
               level.sendParticles(ParticleTypes.SWEEP_ATTACK, dragon.getX() + forward.x, dragon.getY() + (double)dragon.getBbHeight() * 0.55D, dragon.getZ() + forward.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            return;
         }
      }

   }

   static void applyWeaponHit(EntityDragonBase dragon, ItemStack weapon, LivingEntity victim) {
      DragonHands hands = DragonHands.inventory(dragon);
      if (!weapon.isEmpty() && hands.getItem(0) == weapon) {
         int before = weapon.getDamageValue();
         boolean handled = weapon.getItem().hurtEnemy(weapon, victim, dragon);
         if (!handled && weapon.isDamageableItem() && weapon.getDamageValue() == before) {
            weapon.hurtAndBreak(1, dragon, (owner) -> owner.broadcastBreakEvent(EquipmentSlot.MAINHAND));
         }

         hands.setChanged();
      }
   }

   private static boolean clawHit(EntityDragonBase dragon, LivingEntity enemy, ItemStack weapon, double unarmed, double armed, boolean primaryHit, double multiplier) {
      double total = enchantedDamage(enemy, weapon, unarmed, armed);
      boolean fireAxe = SpecialWeapons.fireAxe(dragon, weapon);
      if (fireAxe) {
         total *= SpecialWeapons.fireAxeDamageMultiplier(enemy.getMaxHealth());
      }

      if (SpecialWeapons.isDragonKatana(weapon)) {
         total *= (double)KatanaCharge.lightArmorMultiplier((float)enemy.getArmorValue());
      }

      float damage = (float)Math.min((double)Float.MAX_VALUE, total * multiplier + (double)CompanionBladeItem.undeadBonus(weapon, enemy));
      if (!DragonCombatAccessories.melee(dragon, enemy, dragon.damageSources().mobAttack(dragon), damage, false, fireAxe, primaryHit)) {
         return false;
      } else {
         if (SpecialWeapons.riptideIceTrident(dragon, weapon)) {
            com.example.dragonmaid.util.IafData.of(enemy).ifPresent((data) -> {
               if (data.frozenData != null) {
                  data.frozenData.setFrozen(enemy, 60);
               }

            });
         }

         Vec3 delta = enemy.position().subtract(dragon.position());
         enemy.knockback(0.5D + (double)dragon.getDragonStage() * 0.1D, -delta.x, -delta.z);
         return true;
      }
   }

   public static boolean thrownTrident(EntityDragonBase dragon, LivingEntity enemy, ItemStack weapon, DamageSource source) {
      double base = dragon.getAttributeValue(Attributes.ATTACK_DAMAGE);
      float damage = (float)Math.min((double)Float.MAX_VALUE, enchantedDamage(enemy, weapon, base, armedDamage(base, weapon)));
      return DragonCombatAccessories.melee(dragon, enemy, source, damage, false);
   }

   private static double enchantedDamage(LivingEntity enemy, ItemStack weapon, double unarmed, double armed) {
      float enchantment = weapon.isEmpty() ? 0.0F : EnchantmentHelper.getDamageBonus(weapon, enemy.getMobType());
      return Math.max(unarmed, armed + (double)(Float.isFinite(enchantment) ? enchantment : 0.0F));
   }

   static boolean wingThrust(EntityDragonBase dragon, LivingEntity enemy, ItemStack weapon) {
      double base = dragon.getAttributeValue(Attributes.ATTACK_DAMAGE);
      if (!LivingSealCombat.hit(dragon, LivingSealCombat.beginAttack(dragon), () -> clawHit(dragon, enemy, weapon, base, armedDamage(base, weapon), true, 2.0D))) {
         return false;
      } else {
         applyWeaponHit(dragon, weapon, enemy);
         double lift = 0.48D * Math.max(0.0D, 1.0D - enemy.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
         Vec3 velocity = enemy.getDeltaMovement();
         if (lift > velocity.y) {
            enemy.setDeltaMovement(velocity.x, lift, velocity.z);
            enemy.hurtMarked = true;
         }

         return true;
      }
   }

   static double armedDamage(double base, ItemStack weapon) {
      if (weapon.isEmpty()) {
         return base;
      } else {
         double added = 0.0D;
         double multipliedBase = 0.0D;
         double multipliedTotal = 1.0D;

         for(AttributeModifier modifier : weapon.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            double amount = modifier.getAmount();
            if (Double.isFinite(amount)) {
               switch (modifier.getOperation()) {
                  case ADDITION:
                     added += amount;
                     break;
                  case MULTIPLY_BASE:
                     multipliedBase += amount;
                     break;
                  case MULTIPLY_TOTAL:
                     multipliedTotal *= 1.0D + amount;
               }
            }
         }

         double damage = (base + added) * (1.0D + multipliedBase) * multipliedTotal;
         return Double.isFinite(damage) ? Math.max(base, damage) : base;
      }
   }

   public static void breath(EntityDragonBase dragon, LivingEntity target, boolean damageTick) {
      if (dragon instanceof EntityLightningDragon || BreathProfile.forDragon(dragon).canHit(dragon, target)) {
         breath(dragon, target.getBoundingBox().getCenter(), damageTick);
      }
   }

   static void breath(EntityDragonBase dragon, Vec3 aim, boolean damageTick) {
      breath(dragon, aim, damageTick, (LivingSealCombat.Attack)null);
   }

   static void breath(EntityDragonBase dragon, Vec3 aim, boolean damageTick, LivingSealCombat.Attack burst) {
      if (!TailSweepSync.isBusy(dragon)) {
         Level profile = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (profile instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)profile;
            BreathProfile var16 = BreathProfile.forDragon(dragon);
            if (!(dragon instanceof EntityLightningDragon)) {
               if (damageTick) {
                  MovingBreaths.emit(dragon, aim, var16, burst);
               }

               return;
            }

            Vec3 start = dragon.getEyePosition();
            Vec3 direction = aim.subtract(start).normalize();
            Vec3 desiredEnd = start.add(direction.scale(Math.min(var16.range(), start.distanceTo(aim) + 0.5D)));
            Vec3 end = level.clip(new ClipContext(start, desiredEnd, Block.COLLIDER, Fluid.NONE, dragon)).getLocation();
            if (dragon instanceof EntityLightningDragon) {
               EntityLightningDragon lightning = (EntityLightningDragon)dragon;
               if (!dragon.isBreathingFire() || dragon.tickCount % 5 == 0) {
                  dragon.playSound(IafSounds.LIGHTNINGDRAGON_BREATH.get(), 2.0F, 1.0F);
               }

               dragon.setBreathingFire(true);
               lightning.setLightningTargetVec((float)end.x, (float)end.y, (float)end.z);
               lightning.setHasLightningTarget(true);
            }

            if (!damageTick) {
               return;
            }

            LivingSealCombat.Attack attack = LivingSealCombat.sustainedBreath(dragon);
            double radius = 0.35D;

            for(LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, (new AABB(start, end)).inflate(radius), (e) -> HumanoidTargetGoal.isEnemy(dragon, e))) {
               AABB hitbox = enemy.getBoundingBox().inflate(radius);
               if ((hitbox.contains(start) || !hitbox.clip(start, end).isEmpty()) && dragon.hasLineOfSight(enemy)) {
                  LivingSealCombat.hit(dragon, attack, () -> damage(dragon, enemy, var16.stage()));
               }
            }

            return;
         }
      }

   }

   public static boolean damage(EntityDragonBase dragon, LivingEntity enemy, int stage) {
      return damage(dragon, enemy, stage, breathDamageAmount(dragon, stage));
   }

   public static float breathDamageAmount(EntityDragonBase dragon, int stage) {
      return (float)stage * (dragon instanceof EntityLightningDragon ? 1.5F : 3.0F) * DragonAccessories.breathDamageMultiplier(dragon);
   }

   public static boolean damage(EntityDragonBase dragon, LivingEntity enemy, int stage, float amount) {
      return damage(dragon, enemy, stage, amount, DragonCombatAccessories.fireFang(dragon));
   }

   public static boolean damage(EntityDragonBase dragon, LivingEntity enemy, int stage, float amount, boolean poison) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel && HumanoidTargetGoal.isEnemy(dragon, enemy)) {
         DamageSource source = dragon instanceof EntityIceDragon ? IafDamageTypes.causeDragonIceDamage(dragon) : (dragon instanceof EntityLightningDragon ? IafDamageTypes.causeDragonLightningDamage(dragon) : IafDamageTypes.causeDragonFireDamage(dragon));
         if (!enemy.hurt(source, amount * WildDragonCombat.humanoidBreathMultiplier(dragon, enemy))) {
            return false;
         } else {
            if (dragon instanceof EntityFireDragon) {
               enemy.setSecondsOnFire(stage);
               if (poison) {
                  DragonCombatAccessories.poison(enemy, dragon);
               }
            }

            if (dragon instanceof EntityIceDragon) {
               com.example.dragonmaid.util.IafData.of(enemy).ifPresent((data) -> data.frozenData.setFrozen(enemy, stage * 40));
               enemy.setTicksFrozen(Math.max(enemy.getTicksFrozen(), enemy.getTicksRequiredToFreeze() + stage * 20));
               enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stage * 40, 1));
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static void forgeStream(EntityDragonBase dragon, Vec3 end) {
      Level interval = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (interval instanceof ServerLevel level) {
         int intervalR841 = dragon instanceof EntityLightningDragon ? 7 : 5;
         if (dragon.tickCount % intervalR841 == 0 && !Integer.valueOf(dragon.tickCount).equals(FORGE_SOUND_TICKS.get(dragon))) {
            FORGE_SOUND_TICKS.put(dragon, dragon.tickCount);
            dragon.playSound(dragon instanceof EntityLightningDragon ? IafSounds.LIGHTNINGDRAGON_BREATH.get() : (dragon instanceof EntityIceDragon ? IafSounds.ICEDRAGON_BREATH.get() : IafSounds.FIREDRAGON_BREATH.get()), 4.0F, 1.0F);
         }

         if (dragon instanceof EntityLightningDragon lightning) {
            dragon.setBreathingFire(true);
            lightning.setLightningTargetVec((float)end.x, (float)end.y, (float)end.z);
            lightning.setHasLightningTarget(true);
         } else {
            if (dragon.tickCount % 3 != 0) {
               return;
            }

            Vec3 start = HumanoidWater.breathOrigin(dragon);
            ParticleOptions particle = dragon instanceof EntityIceDragon ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME;
            int steps = Math.max(1, (int)Math.ceil(start.distanceTo(end) * 4.0D));

            for(int i = 0; i <= steps; ++i) {
               Vec3 pos = start.lerp(end, (double)i / (double)steps);
               level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.035D, 0.035D, 0.035D, 0.001D);
            }
         }

      }
   }
}
