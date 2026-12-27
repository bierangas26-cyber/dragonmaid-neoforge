package com.example.dragonmaid.combat;

import com.example.dragonmaid.animation.BreathState;
import com.example.dragonmaid.network.BreathAnimationMessage;
import com.example.dragonmaid.network.BreathForecastMessage;
import com.example.dragonmaid.network.DragonNetwork;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class BreathAnimationSync {
   private static final Map<EntityDragonBase, BreathAnimationSync.Entry> STATES = new WeakHashMap();
   private static long nextRound;

   private BreathAnimationSync() {
   }

   public static void beginTick(EntityDragonBase dragon) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry != null) {
         entry.forecastValid = false;
      }

   }

   public static void forecast(EntityDragonBase dragon, int ticksUntilFire) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry != null && entry.round.state().running() && ticksUntilFire > 0 && ticksUntilFire <= 6) {
         if (entry.round.state().lightning() || entry.round.state().firstAt() >= 0L) {
            long at = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + (long)ticksUntilFire;
            int sequence = entry.round.state().sequence() + 1;
            entry.forecastValid = true;
            if (entry.forecastAt != at || entry.forecastSequence != sequence) {
               entry.forecastAt = at;
               entry.forecastSequence = sequence;
               ++entry.forecastRevision;
            }
         }
      }
   }

   public static void begin(EntityDragonBase dragon, int ticks, boolean lightning) {
      begin(dragon, ticks, lightning, false);
   }

   public static void begin(EntityDragonBase dragon, int ticks, boolean lightning, boolean melee) {
      if (!TailSweepSync.isBusy(dragon)) {
         BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
         if (entry == null || !entry.round.state().running()) {
            STATES.put(dragon, new BreathAnimationSync.Entry(new BreathState.Round(++nextRound, com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime(), ticks, lightning, melee)));
         }

      }
   }

   public static void phase(EntityDragonBase dragon, int phase) {
      updatePhase(dragon, phase);
   }

   static boolean activate(EntityDragonBase dragon) {
      return updatePhase(dragon, 2);
   }

   private static boolean updatePhase(EntityDragonBase dragon, int phase) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry == null) {
         return false;
      } else {
         BreathState before = entry.round.state();
         entry.round.phase(phase, com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
         return entry.round.state() != before;
      }
   }

   public static void preparationRemaining(EntityDragonBase dragon, int remaining) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry != null) {
         entry.round.preparationRemaining(remaining, com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
      }

   }

   public static void shot(EntityDragonBase dragon, int type) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry != null) {
         entry.round.shot(type, com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
      }

   }

   public static void flush(EntityDragonBase dragon) {
      BreathAnimationSync.Entry entry = (BreathAnimationSync.Entry)STATES.get(dragon);
      if (entry != null) {
         BreathState state = entry.round.state();
         if ((!entry.forecastValid || !state.running() || state.sequence() >= entry.forecastSequence) && entry.forecastAt >= 0L) {
            entry.forecastAt = -1L;
            ++entry.forecastRevision;
         }

         if (!state.lightning() && state.sequence() > entry.soundedSequence) {
            entry.soundedSequence = state.sequence();
            if (state.shotAt() == com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime()) {
               dragon.playSound(SoundEvents.BLAZE_SHOOT, 1.5F, 0.95F + dragon.getRandom().nextFloat() * 0.1F);
            }
         }

         if (entry.sentRevision != state.revision()) {
            entry.sentRevision = state.revision();
            DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), packet(dragon, entry));
         }

         if (entry.sentForecastRevision != entry.forecastRevision) {
            entry.sentForecastRevision = entry.forecastRevision;
            DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), forecastPacket(dragon, entry));
         }

      }
   }

   private static BreathForecastMessage forecastPacket(EntityDragonBase dragon, BreathAnimationSync.Entry entry) {
      return new BreathForecastMessage(com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location(), dragon.getId(), dragon.getUUID(), entry.round.state().round(), entry.forecastRevision, entry.forecastSequence, entry.forecastAt);
   }

   private static BreathAnimationMessage packet(EntityDragonBase dragon, BreathAnimationSync.Entry entry) {
      return new BreathAnimationMessage(com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location(), dragon.getId(), dragon.getUUID(), entry.round.state());
   }

   @SubscribeEvent
   public static void tracking(PlayerEvent.StartTracking event) {
      Player entry = event.getEntity();
      if (entry instanceof ServerPlayer player) {
         Entity var4 = event.getTarget();
         if (var4 instanceof EntityDragonBase dragon) {
            BreathAnimationSync.Entry entryR852 = (BreathAnimationSync.Entry)STATES.get(dragon);
            if (entryR852 != null) {
               DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet(dragon, entryR852));
               if (entryR852.forecastAt > com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime()) {
                  DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), forecastPacket(dragon, entryR852));
               }
            }
         }
      }

   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      STATES.clear();
   }

   private static final class Entry {
      BreathState.Round round;
      int sentRevision;
      int forecastRevision;
      int sentForecastRevision;
      int forecastSequence;
      int soundedSequence;
      long forecastAt = -1L;
      boolean forecastValid;

      Entry(BreathState.Round round) {
         this.round = round;
      }
   }
}
