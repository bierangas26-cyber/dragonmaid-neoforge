package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.network.TailSweepMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public final class ClientTailSweepAnimations {
   private static final Map<UUID, ClientTailSweepAnimations.Entry> ENTRIES = new HashMap();
   private static ClientLevel world;
   private static long lastTime = Long.MIN_VALUE;

   private ClientTailSweepAnimations() {
   }

   static void clear() {
      ENTRIES.clear();
      world = null;
      lastTime = Long.MIN_VALUE;
   }

   private static ClientLevel level() {
      ClientLevel level = Minecraft.getInstance().level;
      if (world != level || level != null && clockReset(level.getGameTime(), lastTime)) {
         ENTRIES.clear();
         world = level;
      }

      lastTime = level == null ? Long.MIN_VALUE : level.getGameTime();
      return level;
   }

   static boolean clockReset(long now, long previous) {
      return previous != Long.MIN_VALUE && now < previous && previous - now > 5L;
   }

   public static void accept(TailSweepMessage message) {
      ClientLevel level = level();
      if (level != null && level.dimension().location().equals(message.dimension())) {
         Entity entity = level.getEntity(message.entityId());
         if (entity == null || entity instanceof EntityDragonBase && entity.getUUID().equals(message.uuid())) {
            ClientTailSweepAnimations.Entry entry = (ClientTailSweepAnimations.Entry)ENTRIES.computeIfAbsent(message.uuid(), (ignored) -> new ClientTailSweepAnimations.Entry());
            long previous = entry.timeline.state() == null ? Long.MIN_VALUE : entry.timeline.state().round();
            if (entry.timeline.accept(message.state())) {
               if (previous != message.state().round()) {
                  entry.seenEligible = false;
                  entry.invalidated = false;
               }

               entry.entityId = message.entityId();
               entry.seenAt = level.getGameTime();
            } else if (entry.timeline.state() == null) {
               ENTRIES.remove(message.uuid());
            }

         }
      }
   }

   static void tick() {
      ClientLevel level = level();
      if (level != null) {
         Iterator<Map.Entry<UUID, ClientTailSweepAnimations.Entry>> iterator = ENTRIES.entrySet().iterator();

         while(iterator.hasNext()) {
            Map.Entry<UUID, ClientTailSweepAnimations.Entry> pair = (Map.Entry)iterator.next();
            ClientTailSweepAnimations.Entry entry = (ClientTailSweepAnimations.Entry)pair.getValue();
            Entity entity = level.getEntity(entry.entityId);
            if (level.getGameTime() - entry.timeline.state().startedAt() <= 100L && (entity == null || entity instanceof EntityDragonBase && entity.getUUID().equals(pair.getKey()))) {
               if (entity instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)entity;
                  updateSuppression(entry, dragon);
               } else if (level.getGameTime() - entry.seenAt > 100L) {
                  iterator.remove();
               }
            } else {
               iterator.remove();
            }
         }

      }
   }

   private static boolean suppressed(EntityDragonBase dragon) {
      return !DragonForms.isHumanoid(dragon) || dragon.isModelDead() || HumanoidLife.isInjured(dragon) || dragon.isSleeping() || dragon.isPassenger() || DragonForms.isSeated(dragon) || dragon.isInWaterOrBubble() || dragon.isInLava();
   }

   private static void updateSuppression(ClientTailSweepAnimations.Entry entry, EntityDragonBase dragon) {
      if (suppressed(dragon)) {
         if (entry.seenEligible) {
            entry.invalidated = true;
         }
      } else {
         entry.seenEligible = true;
      }

   }

   static TailSweepTimeline.Frame frame(EntityDragonBase dragon, float partial) {
      ClientLevel level = level();
      ClientTailSweepAnimations.Entry entry = (ClientTailSweepAnimations.Entry)ENTRIES.get(dragon.getUUID());
      if (level != null && com.example.dragonmaid.util.DragonLevels.of(dragon) == level && entry != null && entry.entityId == dragon.getId()) {
         updateSuppression(entry, dragon);
         return !entry.invalidated && !suppressed(dragon) ? entry.timeline.frame((double)level.getGameTime() + (double)partial) : null;
      } else {
         return null;
      }
   }

   static boolean ownsPose(EntityDragonBase dragon) {
      return frame(dragon, 0.0F) != null;
   }

   static float bodyYaw(EntityDragonBase dragon, float partial, float ordinaryYaw) {
      TailSweepTimeline.Frame frame = frame(dragon, partial);
      return frame != null && !frame.armed() && !frame.motion().rescue() ? Mth.rotLerp(1.0F - frame.weight(), frame.yaw(), ordinaryYaw) : ordinaryYaw;
   }

   private static final class Entry {
      final TailSweepTimeline timeline = new TailSweepTimeline();
      int entityId;
      long seenAt;
      boolean seenEligible;
      boolean invalidated;

      private Entry() {
      }
   }
}
