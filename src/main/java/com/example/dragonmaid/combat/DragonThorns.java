package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.CompanionRelations;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class DragonThorns {
   private DragonThorns() {
   }

   public static void onHealthLoss(EntityDragonBase dragon, DamageSource source, float oldHealth) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && !source.is(DamageTypes.THORNS)) {
         Entity lost = source.getEntity();
         if (lost instanceof LivingEntity) {
            LivingEntity attacker = (LivingEntity)lost;
            if (attacker != dragon && !attacker.isRemoved() && attacker.isAlive() && attacker.level() == dragon.level() && !CompanionRelations.isAlly(dragon, attacker)) {
               if (attacker instanceof Player) {
                  Player player = (Player)attacker;
                  if (player.isCreative() || player.isSpectator() || dragon.getServer() == null || !dragon.getServer().isPvpAllowed()) {
                     return;
                  }

                  LivingEntity var6 = dragon.getOwner();
                  if (var6 instanceof Player) {
                     Player owner = (Player)var6;
                     if (!owner.canHarmPlayer(player)) {
                        return;
                     }
                  }
               }

               float lostR347 = oldHealth - dragon.getHealth();
               if (Float.isFinite(lostR347) && lostR347 > 0.0F) {
                  attacker.hurt(dragon.damageSources().thorns(dragon), Math.min(8.0F, lostR347 * 0.25F));
               }

               return;
            }
         }
      }

   }
}
