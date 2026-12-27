package com.example.dragonmaid.combat;

import com.example.dragonmaid.animation.TailSweepState;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.TailSweepMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class TailSweepSync {
   private static final Map<EntityDragonBase, TailSweepState> STATES = new WeakHashMap();
   private static long nextRound;

   private TailSweepSync() {
   }

   public static boolean isRunning(EntityDragonBase dragon) {
      TailSweepState state = (TailSweepState)STATES.get(dragon);
      return state != null && state.running(com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
   }

   public static boolean isBusy(EntityDragonBase dragon) {
      TailSweepState state = (TailSweepState)STATES.get(dragon);
      return state != null && state.cancelledAt() < 0L && com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() >= state.startedAt() && (double)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() < (double)state.startedAt() + state.duration() + 4.0D;
   }

   public static TailSweepState begin(EntityDragonBase dragon, float yaw) {
      return begin(dragon, yaw, false);
   }

   public static TailSweepState begin(EntityDragonBase dragon, float yaw, boolean armed) {
      return begin(dragon, yaw, armed ? 5 : (DragonCombatAccessories.wild(dragon) ? 3 : 1));
   }

   static TailSweepState begin(EntityDragonBase dragon, float yaw, int motion) {
      TailSweepState state = new TailSweepState(++nextRound, motion, com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime(), yaw, -1L);
      STATES.put(dragon, state);
      send(dragon, state);
      return state;
   }

   public static void cancel(EntityDragonBase dragon) {
      TailSweepState previous = (TailSweepState)STATES.get(dragon);
      if (previous != null && previous.cancelledAt() < 0L && !((double)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() >= (double)previous.startedAt() + previous.duration() + 4.0D)) {
         TailSweepState state = new TailSweepState(previous.round(), previous.revision() + 1, previous.startedAt(), previous.yaw(), com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
         STATES.put(dragon, state);
         send(dragon, state);
      }
   }

   private static void send(EntityDragonBase dragon, TailSweepState state) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), packet(dragon, state));
      }

   }

   private static TailSweepMessage packet(EntityDragonBase dragon, TailSweepState state) {
      return new TailSweepMessage(com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location(), dragon.getId(), dragon.getUUID(), state);
   }

   @SubscribeEvent
   public static void tracking(PlayerEvent.StartTracking event) {
      Player state = event.getEntity();
      if (state instanceof ServerPlayer player) {
         Entity var4 = event.getTarget();
         if (var4 instanceof EntityDragonBase dragon) {
            TailSweepState stateR175 = (TailSweepState)STATES.get(dragon);
            if (stateR175 != null && stateR175.cancelledAt() < 0L && (double)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() < (double)stateR175.startedAt() + stateR175.duration() + 4.0D) {
               DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet(dragon, stateR175));
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void leaving(EntityLeaveLevelEvent event) {
      if (!event.getLevel().isClientSide) {
         Entity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            STATES.remove(dragon);
         }
      }

   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      STATES.clear();
   }
}
