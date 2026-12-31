package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.LivingSealImprint;
import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.uranus.animation.Animation;
import com.iafenvoy.uranus.animation.IAnimatedEntity;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class LivingSealCombat {
   private static final int HEAL_TICKS = 20;
   private static final int RETALIATION_DURATION = 100;
   private static final int RETALIATION_INTERVAL = 90;
   private static final int OFFENSIVE = LivingSealImprint.SEA_SERPENT.bit() | LivingSealImprint.HIPPOGRYPH.bit() | LivingSealImprint.STYMPHALIAN.bit();
   private static final LivingSealCombat.Attack UNENHANCED = new LivingSealCombat.Attack(0, 0.0F, 0.0F, 0.0F);
   private static final Map<LivingEntity, LivingSealCombat.State> STATES = new WeakHashMap<>();
   private static final Map<Projectile, LivingSealCombat.Shot> SHOTS = new WeakHashMap<>();
   private static final ThreadLocal<LivingSealCombat.ScopedAttack> CURRENT = new ThreadLocal<>();

   private LivingSealCombat() {
   }

   public static LivingSealCombat.Attack beginAttack(LivingEntity wearer) {
      return beginAttack(wearer, imprints(wearer));
   }

   private static LivingSealCombat.Attack beginAttack(LivingEntity wearer, int imprints) {
      int offensive = imprints & OFFENSIVE;
      if (offensive == 0) {
         return UNENHANCED;
      } else {
         LivingSealCombat.State state = state(wearer);
         LivingSealCombat.Attack attack = new LivingSealCombat.Attack(
            offensive, (float)state.wave / 160.0F, (float)state.dive / 600.0F, (float)state.rhythm / 100.0F
         );
         if (LivingSealImprint.SEA_SERPENT.in(offensive)) {
            state.wave = 0;
         }

         if (LivingSealImprint.HIPPOGRYPH.in(offensive)) {
            state.dive = 0;
            state.diveSpent = state.descending;
         }

         return attack;
      }
   }

   public static LivingSealCombat.Attack sustainedBreath(EntityDragonBase dragon) {
      int imprints = DragonAccessories.livingSeal(dragon);
      if ((imprints & OFFENSIVE) == 0) {
         return null;
      } else {
         LivingSealCombat.State state = state(dragon);
         if (state.breath == null || state.breath.imprints != (imprints & OFFENSIVE)) {
            state.breath = beginAttack(dragon, imprints);
         }

         return state.breath;
      }
   }

   public static void endBreath(EntityDragonBase dragon) {
      LivingSealCombat.State state = STATES.get(dragon);
      if (state != null) {
         state.breath = null;
      }
   }

   public static void rememberShot(EntityDragonBase dragon, Projectile projectile) {
      if (dragon.isTame()) {
         SHOTS.put(projectile, new LivingSealCombat.Shot(dragon.getUUID(), beginAttack(dragon)));
      }
   }

   public static LivingSealCombat.Attack shot(Projectile projectile) {
      LivingSealCombat.Shot shot = SHOTS.get(projectile);
      return shot != null && projectile.getOwner() != null && shot.owner().equals(projectile.getOwner().getUUID()) ? shot.attack() : null;
   }

   public static boolean hit(LivingEntity wearer, LivingSealCombat.Attack attack, BooleanSupplier damage) {
      if (attack == null) {
         return damage.getAsBoolean();
      } else {
         LivingSealCombat.ScopedAttack previous = CURRENT.get();
         CURRENT.set(new LivingSealCombat.ScopedAttack(wearer, attack));

         boolean var4;
         try {
            var4 = damage.getAsBoolean();
         } finally {
            if (previous == null) {
               CURRENT.remove();
            } else {
               CURRENT.set(previous);
            }
         }

         return var4;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void nativeCharge(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide
         && !event.loadedFromDisk()
         && event.getEntity() instanceof EntityDragonCharge charge
         && !(charge instanceof MiniatureLightningCharge)
         && !SafeDragonCharges.isSafe(charge)
         && charge.getOwner() instanceof EntityDragonBase dragon) {
         rememberShot(dragon, charge);
      }

      if (!event.getLevel().isClientSide
         && !event.loadedFromDisk()
         && event.getEntity() instanceof Projectile projectile
         && projectile.getOwner() instanceof Player player) {
         int imprints = imprints(player);
         if ((imprints & OFFENSIVE) != 0) {
            SHOTS.put(projectile, new LivingSealCombat.Shot(player.getUUID(), beginAttack(player, imprints)));
         }
      }
   }

   public static void nativeMeleeRelease(IAnimatedEntity entity, Animation animation, int tick) {
      if (entity instanceof EntityDragonBase dragon && !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && !DragonForms.isHumanoid(dragon)) {
         int hitTick = meleeReleaseTick(animation);
         if (hitTick > 0 && tick == hitTick) {
            nativeMelee(dragon);
         }

         return;
      }
   }

   private static int meleeReleaseTick(Animation animation) {
      if (animation == EntityDragonBase.ANIMATION_BITE) {
         return 16;
      } else if (animation == EntityDragonBase.ANIMATION_TAILWHACK) {
         return 21;
      } else if (animation == EntityDragonBase.ANIMATION_WINGBLAST) {
         return 15;
      } else {
         return animation == EntityDragonBase.ANIMATION_SHAKEPREY ? 56 : -1;
      }
   }

   public static LivingSealCombat.Attack nativeMelee(EntityDragonBase dragon) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         return null;
      } else {
         int imprints = DragonAccessories.livingSeal(dragon);
         if ((imprints & OFFENSIVE) == 0) {
            return null;
         } else {
            Animation animation = dragon.getAnimation();
            if (meleeReleaseTick(animation) < 0) {
               return null;
            } else {
               LivingSealCombat.State state = state(dragon);
               long started = clock(dragon) - (long)dragon.getAnimationTick();
               if (state.nativeStrike == null
                  || state.nativeStrike.imprints != (imprints & OFFENSIVE)
                  || state.nativeAnimation != animation
                  || Math.abs(started - state.nativeStart) > 1L) {
                  state.nativeStrike = beginAttack(dragon, imprints);
                  state.nativeAnimation = animation;
                  state.nativeStart = started;
               }

               return state.nativeStrike;
            }
         }
      }
   }

   private static LivingSealCombat.State state(LivingEntity wearer) {
      return STATES.computeIfAbsent(wearer, ignored -> new LivingSealCombat.State());
   }

   private static long clock(LivingEntity wearer) {
      return wearer.getServer().overworld().getGameTime();
   }

   private static int imprints(LivingEntity wearer) {
      if (wearer instanceof EntityDragonBase dragon) {
         return DragonAccessories.livingSeal(dragon);
      } else {
         return wearer instanceof Player player ? LivingSealImprint.unlockedMask(OldWorldEnderCompat.equippedSeal(player)) : 0;
      }
   }

   public static boolean hasFlightSwiftness(Player player) {
      return LivingSealImprint.AMPHITHERE.in(imprints(player));
   }

   public static void beginPlayerMelee(Player player) {
      int imprints = imprints(player);
      if ((imprints & OFFENSIVE) != 0) {
         LivingSealCombat.State state = state(player);
         state.strike = beginAttack(player, imprints);
         state.lastStrike = clock(player);
      }
   }

   private static LivingEntity creditedWearer(DamageSource source) {
      EntityDragonBase dragon = CompanionDamage.creditedDragon(source);
      return (LivingEntity)(dragon != null ? dragon : OldWorldEnderCombat.creditedPlayer(source));
   }

   private static LivingSealCombat.Attack forDamage(LivingEntity wearer, DamageSource source, int equipped) {
      int offensive = equipped & OFFENSIVE;
      if (wearer instanceof EntityDragonBase && source.is(DamageTypes.THORNS)) {
         return null;
      } else {
         LivingSealCombat.ScopedAttack scope = CURRENT.get();
         if (scope != null && scope.owner() == wearer) {
            return scope.attack();
         } else if (source.getDirectEntity() instanceof Projectile projectile) {
            LivingSealCombat.Attack attack = shot(projectile);
            if (attack == null && offensive != 0 && wearer instanceof EntityDragonBase dragon) {
               rememberShot(dragon, projectile);
               return shot(projectile);
            } else {
               return attack;
            }
         } else if (offensive == 0) {
            return null;
         } else {
            if (wearer instanceof EntityDragonBase dragon) {
               if (dragon.isBreathingFire()
                  && (
                     source.is(IafDamageTypes.DRAGON_FIRE_TYPE)
                        || source.is(IafDamageTypes.DRAGON_ICE_TYPE)
                        || source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)
                  )) {
                  return sustainedBreath(dragon);
               }

               if (!DragonForms.isHumanoid(dragon)
                  && (source.is(DamageTypes.MOB_ATTACK) || source.getDirectEntity() == dragon && source.is(DamageTypes.INDIRECT_MAGIC))) {
                  LivingSealCombat.Attack strike = nativeMelee(dragon);
                  if (strike != null) {
                     return strike;
                  }
               }
            }

            LivingSealCombat.State state = state(wearer);
            long now = clock(wearer);
            if (state.lastStrike != now || state.strike == null || state.strike.imprints != offensive) {
               state.strike = beginAttack(wearer, equipped);
               state.lastStrike = now;
            }

            return state.strike;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.NORMAL
   )
   public static void modifyDamage(LivingHurtEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && event.getAmount() > 0.0F) {
         DamageSource source = event.getSource();
         float amount = event.getAmount();
         LivingEntity wearer = creditedWearer(source);
         if (wearer != null && wearer != target) {
            int equipped = imprints(wearer);
            LivingSealCombat.Attack attack = forDamage(wearer, source, equipped);
            if (attack != null) {
               int applicable = wearer instanceof EntityDragonBase && source.getDirectEntity() instanceof Projectile ? attack.imprints : equipped;
               amount = (float)Math.min(Float.MAX_VALUE, (double)amount * (1.0 + (double)attack.bonus(applicable)));
            }
         }

         if (LongswordProjectiles.isProjectile(source) && LivingSealImprint.TROLL.in(imprints(target))) {
            amount *= 0.7F;
         }

         if (amount != event.getAmount()) {
            event.setAmount(amount);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void afterMitigation(LivingDamageEvent event) {
      LivingEntity target = event.getEntity();
      if (!target.level().isClientSide && event.getAmount() > 0.0F && Float.isFinite(event.getAmount()) && target.getHealth() > 0.0F) {
         LivingEntity owner = creditedWearer(event.getSource());
         if (owner != null && owner != target) {
            int equipped = imprints(owner);
            if (LivingSealImprint.STYMPHALIAN.in(equipped)) {
               LivingSealCombat.Attack attack = forDamage(owner, event.getSource(), equipped);
               if (attack != null && LivingSealImprint.STYMPHALIAN.in(attack.imprints) && !attack.hit) {
                  attack.hit = true;
                  LivingSealCombat.State state = state(owner);
                  state.rhythm = Math.min(40, state.rhythm + 8);
                  state.lastRhythmHit = clock(owner);
               }
            }
         }

         int equipped = imprints(target);
         if (LivingSealImprint.HYDRA.in(equipped)) {
            state(target).queueRegen((double)Math.min(target.getHealth(), event.getAmount()) * 0.15 / 20.0);
         }

         if (LivingSealImprint.CYCLOPS.in(equipped) || LivingSealImprint.COCKATRICE.in(equipped)) {
            if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !attacker.isAlive() || attacker == target || target.isAlliedTo(attacker)) {
               return;
            }

            if (target instanceof EntityDragonBase dragon && attacker == dragon.getOwner()) {
               return;
            }

            LivingSealCombat.State cooldowns = state(attacker);
            long now = clock(attacker);
            if (LivingSealImprint.CYCLOPS.in(equipped)
               && now >= cooldowns.cyclopsReady
               && attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2), target)) {
               cooldowns.cyclopsReady = now + 90L;
            }

            if (LivingSealImprint.COCKATRICE.in(equipped)
               && now >= cooldowns.cockatriceReady
               && attacker.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2), target)) {
               cooldowns.cockatriceReady = now + 90L;
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(LivingTickEvent event) {
      LivingEntity wearer = event.getEntity();
      if (!wearer.level().isClientSide && (wearer instanceof Player || wearer instanceof EntityDragonBase dragon && dragon.isTame())) {
         int equipped = imprints(wearer);
         LivingSealCombat.State state = STATES.get(wearer);
         if (state == null && (LivingSealImprint.SEA_SERPENT.in(equipped) || LivingSealImprint.HIPPOGRYPH.in(equipped))) {
            state = state(wearer);
         }

         if (state != null) {
            label115:
            if (wearer.isAlive()) {
               if (wearer instanceof EntityDragonBase dragonx && (dragonx.isModelDead() || HumanoidLife.isInjured(dragonx))) {
                  break label115;
               }

               if (wearer instanceof EntityDragonBase dragonx
                  && (!dragonx.isBreathingFire() || state.breath != null && state.breath.imprints != (equipped & OFFENSIVE))) {
                  state.breath = null;
               }

               if (state.refund != null) {
                  state.regenerate(wearer);
               }

               long now = clock(wearer);
               if (LivingSealImprint.SEA_SERPENT.in(equipped) && wearer.isInWaterOrRain()) {
                  state.wave = Math.min(160, state.wave + 1);
                  state.lastWet = now;
               } else if (!LivingSealImprint.SEA_SERPENT.in(equipped)) {
                  state.wave = 0;
               } else if (now - state.lastWet > 200L) {
                  state.wave = Math.max(0, state.wave - 1);
               }

               if (LivingSealImprint.HIPPOGRYPH.in(equipped)) {
                  boolean var10000;
                  label89: {
                     if (wearer instanceof Player player && (player.isFallFlying() || player.getAbilities().flying)) {
                        var10000 = true;
                        break label89;
                     }

                     var10000 = false;
                  }

                  boolean flyingPlayer = var10000;
                  boolean down = !flyingPlayer
                     && !wearer.onGround()
                     && !wearer.isPassenger()
                     && !wearer.isInWaterOrBubble()
                     && wearer.getDeltaMovement().y < -0.01;
                  if (!down) {
                     state.diveSpent = false;
                     if (wearer.onGround()) {
                        state.dive = Math.max(0, state.dive - 10);
                     }
                  } else if (!state.diveSpent) {
                     state.dive = state.descending ? Math.min(600, state.dive + 3) : Math.max(300, state.dive);
                  }

                  state.descending = down;
               } else {
                  state.dive = 0;
                  state.descending = false;
                  state.diveSpent = false;
               }

               if (!LivingSealImprint.STYMPHALIAN.in(equipped)) {
                  state.rhythm = 0;
               } else if (now - state.lastRhythmHit > 30L) {
                  state.rhythm = Math.max(0, state.rhythm - 1);
               }

               return;
            }

            STATES.remove(wearer);
         }
      }
   }

   public static final class Attack {
      private final int imprints;
      private final float wave;
      private final float dive;
      private final float rhythm;
      private boolean hit;

      private Attack(int imprints, float wave, float dive, float rhythm) {
         this.imprints = imprints;
         this.wave = wave;
         this.dive = dive;
         this.rhythm = rhythm;
      }

      private float bonus(int equipped) {
         int active = this.imprints & equipped;
         return (LivingSealImprint.SEA_SERPENT.in(active) ? this.wave : 0.0F)
            + (LivingSealImprint.HIPPOGRYPH.in(active) ? this.dive : 0.0F)
            + (LivingSealImprint.STYMPHALIAN.in(active) ? this.rhythm : 0.0F);
      }
   }

   private static record ScopedAttack(LivingEntity owner, LivingSealCombat.Attack attack) {
   }

   private static record Shot(UUID owner, LivingSealCombat.Attack attack) {
   }

   private static final class State {
      private long cyclopsReady;
      private long cockatriceReady;
      private long lastWet;
      private long lastRhythmHit;
      private long lastStrike = Long.MIN_VALUE;
      private LivingSealCombat.Attack strike;
      private LivingSealCombat.Attack breath;
      private LivingSealCombat.Attack nativeStrike;
      private Animation nativeAnimation;
      private long nativeStart;
      private int rhythm;
      private int wave;
      private int dive;
      private boolean descending;
      private boolean diveSpent;
      private double[] refund;
      private double healingRate;
      private int refundIndex;
      private int refundTicks;

      private State() {
      }

      private void queueRegen(double rate) {
         if (this.refund == null) {
            this.refund = new double[20];
         }

         this.healingRate += rate;
         this.refund[this.refundIndex] = this.refund[this.refundIndex] + rate;
         this.refundTicks = 20;
      }

      private void regenerate(LivingEntity wearer) {
         wearer.heal((float)this.healingRate);
         this.refundIndex = (this.refundIndex + 1) % 20;
         this.healingRate = Math.max(0.0, this.healingRate - this.refund[this.refundIndex]);
         this.refund[this.refundIndex] = 0.0;
         if (--this.refundTicks == 0) {
            this.refund = null;
            this.refundIndex = 0;
            this.healingRate = 0.0;
         }
      }
   }
}
