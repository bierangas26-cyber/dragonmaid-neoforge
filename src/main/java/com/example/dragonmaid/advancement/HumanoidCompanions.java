package com.example.dragonmaid.advancement;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class HumanoidCompanions {
   private static final Map<MinecraftServer, Set<UUID>> PENDING = new WeakHashMap();

   private HumanoidCompanions() {
   }

   public static void check(ServerPlayer player) {
      Advancement advancement = player.server.getAdvancements().getAdvancement(DragonAdvancements.TRINITY_OF_DRAGONS);
      if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
         int species = 0;

         for(ServerLevel level : player.server.getAllLevels()) {
            for(Entity entity : level.getAllEntities()) {
               if (entity instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)entity;
                  if (player.getUUID().equals(dragon.getOwnerUUID()) && eligible(dragon)) {
                     if (dragon instanceof EntityFireDragon) {
                        species |= 1;
                     } else if (dragon instanceof EntityIceDragon) {
                        species |= 2;
                     } else if (dragon instanceof EntityLightningDragon) {
                        species |= 4;
                     }

                     if (species == 7) {
                        DragonAdvancements.award(player, DragonAdvancements.TRINITY_OF_DRAGONS);
                        return;
                     }
                  }
               }
            }
         }

      }
   }

   private static boolean eligible(EntityDragonBase dragon) {
      return !dragon.isRemoved() && dragon.isTame() && dragon.getOwnerUUID() != null && DragonForms.isHumanoid(dragon) && !DragonForms.state(dragon).dragonmaid$isExecuted() && (HumanoidLife.isInjured(dragon) || dragon.isAlive() && !dragon.isModelDead());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void joined(EntityJoinLevelEvent event) {
      Level var3 = event.getLevel();
      if (var3 instanceof ServerLevel level) {
         Entity var6 = event.getEntity();
         if (var6 instanceof EntityDragonBase dragon) {
            if (eligible(dragon)) {
               synchronized(PENDING) {
                  ((Set)PENDING.computeIfAbsent(level.getServer(), (ignored) -> new HashSet())).add(dragon.getOwnerUUID());
                  return;
               }
            }
         }
      }

   }

   @SubscribeEvent
   public static void finishJoins(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Set<UUID> owners;
         synchronized(PENDING) {
            owners = (Set)PENDING.remove(event.getServer());
         }

         if (owners != null) {
            for(UUID owner : owners) {
               ServerPlayer player = event.getServer().getPlayerList().getPlayer(owner);
               if (player != null) {
                  check(player);
               }
            }

         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      synchronized(PENDING) {
         PENDING.remove(event.getServer());
      }
   }
}
