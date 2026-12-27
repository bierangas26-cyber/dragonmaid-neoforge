package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.compat.CompanionRelations;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.function.BooleanSupplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class TailShieldBreak {
   private static final ThreadLocal<TailShieldBreak.Attempt> ATTEMPT = new ThreadLocal();
   private static final int FIRE_AXE_DISABLE_TICKS = 40;

   private TailShieldBreak() {
   }

   public static boolean hurt(EntityDragonBase dragon, LivingEntity target, DamageSource source, BooleanSupplier hit) {
      return hurt(dragon, target, source, hit, false);
   }

   public static boolean fireAxeHit(EntityDragonBase dragon, LivingEntity target, DamageSource source, BooleanSupplier hit) {
      return hurt(dragon, target, source, hit, true);
   }

   private static boolean hurt(EntityDragonBase dragon, LivingEntity target, DamageSource source, BooleanSupplier hit, boolean fireAxe) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && canBreakShield(dragon, target)) {
         TailShieldBreak.Attempt previous = (TailShieldBreak.Attempt)ATTEMPT.get();
         TailShieldBreak.Attempt attempt = new TailShieldBreak.Attempt(target, source, fireAxe);
         ATTEMPT.set(attempt);

         boolean result;
         try {
            result = hit.getAsBoolean();
         } finally {
            if (previous == null) {
               ATTEMPT.remove();
            } else {
               ATTEMPT.set(previous);
            }

         }

         if (attempt.block != null && !attempt.block.isCanceled() && attempt.block.getBlockedDamage() > 0.0F && target.isBlocking() && target.getUseItem() == attempt.shield) {
            if (fireAxe) {
               disableOrdinaryShield(target);
            } else if (target instanceof Player) {
               Player player = (Player)target;
               player.disableShield(true);
            } else if (target instanceof EntityDragonBase) {
               EntityDragonBase defendingDragon = (EntityDragonBase)target;
               DragonShield.disable(defendingDragon);
            }
         }

         return result;
      } else {
         return hit.getAsBoolean();
      }
   }

   private static void disableOrdinaryShield(LivingEntity target) {
      if (target instanceof Player player) {
         player.getCooldowns().addCooldown(Items.SHIELD, 40);
         player.stopUsingItem();
         player.level().broadcastEntityEvent(player, (byte)30);
      } else if (target instanceof EntityDragonBase dragon) {
         DragonShield.disable(dragon, 40);
      }

   }

   public static boolean handlesAxeDisable(EntityDragonBase defender, LivingEntity attacker) {
      TailShieldBreak.Attempt attempt = (TailShieldBreak.Attempt)ATTEMPT.get();
      return attempt != null && attempt.fireAxe && attempt.defender == defender && attempt.source.getDirectEntity() == attacker && attempt.block != null && !attempt.block.isCanceled() && attempt.block.getBlockedDamage() > 0.0F && defender.getUseItem() == attempt.shield;
   }

   private static boolean canBreakShield(EntityDragonBase attacker, LivingEntity target) {
      if (target instanceof Player player) {
         if (player.isCreative() || player.isSpectator()) {
            return false;
         }

         LivingEntity var5 = attacker.getOwner();
         if (var5 instanceof Player owner) {
            if (attacker.getServer() == null || !attacker.getServer().isPvpAllowed() || !owner.canHarmPlayer(player)) {
               return false;
            }
         }
      } else {
         if (!(target instanceof EntityDragonBase)) {
            return false;
         }

         EntityDragonBase dragon = (EntityDragonBase)target;
         if (!DragonShield.isRaised(dragon)) {
            return false;
         }
      }

      return !CompanionRelations.isAlly(attacker, target);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onShieldBlock(ShieldBlockEvent event) {
      TailShieldBreak.Attempt attempt = (TailShieldBreak.Attempt)ATTEMPT.get();
      if (attempt != null && event.getEntity() == attempt.defender && event.getDamageSource() == attempt.source) {
         ItemStack shield = attempt.defender.getUseItem();
         if (attempt.fireAxe) {
            if (shield.is(Items.SHIELD)) {
               attempt.block = event;
               attempt.shield = shield;
               if (!event.isCanceled() && event.getBlockedDamage() > 0.0F) {
                  event.setShieldTakesDamage(false);
               }

            }
         } else {
            if (attempt.defender instanceof Player) {
               if (!shield.canPerformAction(ToolActions.SHIELD_BLOCK)) {
                  return;
               }
            } else if (!DragonHands.accepts(1, shield)) {
               return;
            }

            attempt.block = event;
            attempt.shield = shield;
         }
      }
   }

   private static final class Attempt {
      final LivingEntity defender;
      final DamageSource source;
      final boolean fireAxe;
      ShieldBlockEvent block;
      ItemStack shield;

      Attempt(LivingEntity defender, DamageSource source, boolean fireAxe) {
         this.defender = defender;
         this.source = source;
         this.fireAxe = fireAxe;
      }
   }
}
