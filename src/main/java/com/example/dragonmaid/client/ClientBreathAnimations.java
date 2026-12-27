package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.network.BreathAnimationMessage;
import com.example.dragonmaid.network.BreathForecastMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class ClientBreathAnimations {
   private static final Map<UUID, ClientBreathAnimations.Entry> ENTRIES = new HashMap();
   private static ClientLevel world;

   private ClientBreathAnimations() {
   }

   private static ClientLevel level() {
      ClientLevel level = Minecraft.getInstance().level;
      if (world != level) {
         ENTRIES.clear();
         world = level;
      }

      return level;
   }

   public static void accept(BreathAnimationMessage message) {
      ClientLevel level = level();
      if (level != null && level.dimension().location().equals(message.dimension())) {
         Entity entity = level.getEntity(message.entityId());
         if (entity == null || entity.getUUID().equals(message.uuid()) && entity instanceof EntityDragonBase) {
            ClientBreathAnimations.Entry entry = (ClientBreathAnimations.Entry)ENTRIES.computeIfAbsent(message.uuid(), (ignored) -> new ClientBreathAnimations.Entry());
            long previousRound = entry.timeline.state() == null ? -1L : entry.timeline.state().round();
            if (entry.timeline.accept(message.state())) {
               if (previousRound != message.state().round()) {
                  entry.seenEligible = false;
               }

               entry.entityId = message.entityId();
               entry.seenAt = level.getGameTime();
            }

         }
      }
   }

   public static void forecast(BreathForecastMessage message) {
      ClientLevel level = level();
      if (level != null && level.dimension().location().equals(message.dimension())) {
         ClientBreathAnimations.Entry entry = (ClientBreathAnimations.Entry)ENTRIES.get(message.uuid());
         if (entry != null && entry.entityId == message.entityId()) {
            entry.timeline.forecast(message.round(), message.revision(), message.sequence(), message.fireAt(), (double)level.getGameTime());
         }

      }
   }

   static BreathTimeline.EyeFrame eye(EntityDragonBase dragon, float partial) {
      ClientLevel level = level();
      ClientBreathAnimations.Entry entry = (ClientBreathAnimations.Entry)ENTRIES.get(dragon.getUUID());
      return level != null && entry != null && entry.entityId == dragon.getId() && !suppressed(dragon) && DragonForms.state(dragon).dragonmaid$getAction() != 5 ? entry.timeline.eye((double)((float)level.getGameTime() + partial)) : BreathTimeline.EyeFrame.OPEN;
   }

   static void tick() {
      ClientLevel level = level();
      if (level != null) {
         Iterator<Map.Entry<UUID, ClientBreathAnimations.Entry>> iterator = ENTRIES.entrySet().iterator();

         while(iterator.hasNext()) {
            Map.Entry<UUID, ClientBreathAnimations.Entry> pair = (Map.Entry)iterator.next();
            ClientBreathAnimations.Entry entry = (ClientBreathAnimations.Entry)pair.getValue();
            Entity entity = level.getEntity(entry.entityId);
            if (entity == null) {
               if (level.getGameTime() - entry.seenAt > 100L) {
                  iterator.remove();
               }
            } else {
               if (entity instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)entity;
                  if (dragon.getUUID().equals(pair.getKey())) {
                     entry.seenAt = level.getGameTime();
                     updateSuppression(entry, dragon, (double)level.getGameTime());
                     continue;
                  }
               }

               iterator.remove();
            }
         }

      }
   }

   private static boolean suppressed(EntityDragonBase dragon) {
      return !DragonForms.isHumanoid(dragon) || dragon.isModelDead() || dragon.isSleeping() || dragon.isPassenger() || dragon.getCommand() == 1;
   }

   private static void updateSuppression(ClientBreathAnimations.Entry entry, EntityDragonBase dragon, double now) {
      if (suppressed(dragon)) {
         if (entry.seenEligible) {
            entry.timeline.cancel(now);
         }
      } else {
         entry.seenEligible = true;
         if (ClientTailSweepAnimations.ownsPose(dragon)) {
            entry.timeline.cancel(now);
         }
      }

   }

   static BreathTimeline.Frame frame(EntityDragonBase dragon, float partial) {
      ClientLevel level = level();
      ClientBreathAnimations.Entry entry = (ClientBreathAnimations.Entry)ENTRIES.get(dragon.getUUID());
      if (level != null && entry != null && entry.entityId == dragon.getId()) {
         double now = (double)((float)level.getGameTime() + partial);
         updateSuppression(entry, dragon, now);
         return entry.timeline.frame(now);
      } else {
         return null;
      }
   }

   private static final class Entry {
      final BreathTimeline timeline = new BreathTimeline();
      int entityId;
      long seenAt;
      boolean seenEligible;

      private Entry() {
      }
   }
}
