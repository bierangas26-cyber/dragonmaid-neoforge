package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class CompanionDefense {
   private static final int MEMORY_TICKS = 100;
   private static final int MAX_ATTACKERS = 16;
   private static final Map<Player, CompanionDefense.Alerts> ALERTS = new WeakHashMap();
   private static final Map<EntityDragonBase, Long> NOTIFIED = new WeakHashMap();
   private static long revision;

   private CompanionDefense() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void companionDamaged(LivingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      Level var4 = victim.level();
      if (var4 instanceof ServerLevel level) {
         if (!(victim instanceof Player) && !(event.getAmount() <= 0.0F)) {
            Entity var11 = event.getSource().getEntity();
            if (var11 instanceof LivingEntity) {
               LivingEntity attacker = (LivingEntity)var11;
               if (attacker != victim) {
                  for(UUID ownerId : CompanionRelations.protectedOwners(victim)) {
                     Player owner = level.getPlayerByUUID(ownerId);
                     if (owner != null && owner.isAlive() && !owner.isSpectator() && attacker != owner && !owner.isAlliedTo(attacker) && !CompanionRelations.protectedOwners(attacker).contains(ownerId)) {
                        CompanionDefense.Alerts alerts = (CompanionDefense.Alerts)ALERTS.computeIfAbsent(owner, (ignored) -> new CompanionDefense.Alerts());
                        long now = level.getGameTime();
                        alerts.attackers.values().removeIf((threatx) -> !recent(threatx, level));
                        CompanionDefense.Threat threat = new CompanionDefense.Threat(attacker.getUUID(), victim.getUUID(), level.dimension(), now, ++revision);
                        alerts.attackers.remove(attacker.getUUID());
                        alerts.attackers.put(attacker.getUUID(), threat);

                        while(alerts.attackers.size() > 16) {
                           alerts.attackers.remove(alerts.attackers.keySet().iterator().next());
                        }

                        alerts.latest = threat;
                     }
                  }

                  return;
               }
            }
         }
      }

   }

   private static boolean recent(CompanionDefense.Threat threat, Level level) {
      long age = level.getGameTime() - threat.time;
      return threat.dimension.equals(level.dimension()) && age >= 0L && age <= 100L;
   }

   private static CompanionDefense.Alerts alerts(EntityDragonBase dragon) {
      if (!(com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel)) {
         return null;
      } else {
         LivingEntity var2 = dragon.getOwner();
         if (var2 instanceof Player) {
            Player owner = (Player)var2;
            if (owner.isAlive() && !owner.isSpectator() && owner.level() == com.example.dragonmaid.util.DragonLevels.of(dragon)) {
               return (CompanionDefense.Alerts)ALERTS.get(owner);
            }
         }

         return null;
      }
   }

   private static boolean valid(EntityDragonBase dragon, CompanionDefense.Threat threat) {
      if (threat != null && !threat.victim.equals(dragon.getUUID()) && recent(threat, com.example.dragonmaid.util.DragonLevels.of(dragon))) {
         Level victim = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (victim instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)victim;
            Entity victimR105 = level.getEntity(threat.victim);
            if (victimR105 != null) {
               if (victimR105 instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)victimR105;
                  if (CompanionRelations.protectedOwners(living).contains(dragon.getOwnerUUID())) {
                     return true;
                  }
               }

               return false;
            }

            return true;
         }
      }

      return false;
   }

   public static long revision(EntityDragonBase dragon, LivingEntity attacker) {
      CompanionDefense.Alerts alerts = alerts(dragon);
      CompanionDefense.Threat threat = alerts == null ? null : (CompanionDefense.Threat)alerts.attackers.get(attacker.getUUID());
      return valid(dragon, threat) ? threat.revision : -1L;
   }

   public static boolean isThreat(EntityDragonBase dragon, LivingEntity attacker) {
      if (dragon.getOwnerUUID() == null) {
         return false;
      } else {
         if (attacker instanceof Mob) {
            Mob mob = (Mob)attacker;
            LivingEntity victim = mob.getTarget();
            if (victim != null && victim.isAlive() && victim.level() == com.example.dragonmaid.util.DragonLevels.of(dragon) && CompanionRelations.protectedOwners(victim).contains(dragon.getOwnerUUID())) {
               return true;
            }
         }

         return revision(dragon, attacker) >= 0L;
      }
   }

   public static LivingEntity recentAttacker(EntityDragonBase dragon) {
      CompanionDefense.Alerts alerts = alerts(dragon);
      if (alerts != null && valid(dragon, alerts.latest)) {
         Entity attacker = ((ServerLevel)com.example.dragonmaid.util.DragonLevels.of(dragon)).getEntity(alerts.latest.attacker);
         LivingEntity var10000;
         if (attacker instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)attacker;
            var10000 = living;
         } else {
            var10000 = null;
         }

         return var10000;
      } else {
         return null;
      }
   }

   public static boolean canAssist(EntityDragonBase dragon, LivingEntity attacker) {
      return attacker != null && !attacker.isRemoved() && HumanoidTargetGoal.isEnemy(dragon, attacker) && GuardEscort.reachableTarget(dragon, attacker) && (GuardEscort.owner(dragon) != null || dragon.distanceToSqr(attacker) <= 576.0D);
   }

   public static boolean canRespond(EntityDragonBase dragon) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel && dragon.isTame() && dragon.isAlive() && !dragon.isRemoved() && !dragon.isModelDead() && !dragon.isNoAi() && !dragon.isPassenger() && dragon.getControllingPassenger() == null && !EntityGorgon.isStoneMob(dragon)) {
         LivingEntity var2 = dragon.getOwner();
         if (var2 instanceof Player) {
            Player owner = (Player)var2;
            if (owner.isAlive() && !owner.isSpectator() && owner.level() == com.example.dragonmaid.util.DragonLevels.of(dragon)) {
               return true;
            }
         }
      }

      return false;
   }

   public static void tick(EntityDragonBase dragon) {
      if (canRespond(dragon)) {
         CompanionDefense.Alerts alerts = alerts(dragon);
         if (alerts != null && alerts.latest != null && NOTIFIED.getOrDefault(dragon, -1L) != alerts.latest.revision) {
            if (!valid(dragon, alerts.latest)) {
               NOTIFIED.put(dragon, alerts.latest.revision);
            } else {
               LivingEntity attacker = recentAttacker(dragon);
               if (canAssist(dragon, attacker)) {
                  NOTIFIED.put(dragon, alerts.latest.revision);
                  DragonForms.state(dragon).dragonmaid$wakeForCompanionDamage(attacker);
               }

            }
         }
      }
   }

   private static final class Alerts {
      final Map<UUID, CompanionDefense.Threat> attackers = new LinkedHashMap();
      CompanionDefense.Threat latest;

      private Alerts() {
      }
   }

   private static record Threat(UUID attacker, UUID victim, ResourceKey<Level> dimension, long time, long revision) {
   }
}
