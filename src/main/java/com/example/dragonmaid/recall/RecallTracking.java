package com.example.dragonmaid.recall;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.InjuryAnnouncement;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class RecallTracking {
   public static final String GENERATION = "DragonMaidRecallGeneration";
   public static final String TOKEN = "DragonMaidRecallToken";
   public static final String DRAGON = "DragonMaidRecallDragon";
   private static final Map<MinecraftServer, Map<UUID, EntityDragonBase>> DIRTY = new WeakHashMap();
   private static final Map<MinecraftServer, Map<UUID, Entity>> JOIN_RECOVERY = new WeakHashMap();

   private RecallTracking() {
   }

   public static boolean supported(Entity entity) {
      return entity instanceof EntityDragonBase && (entity.getType() == IafEntities.FIRE_DRAGON.get() || entity.getType() == IafEntities.ICE_DRAGON.get() || entity.getType() == IafEntities.LIGHTNING_DRAGON.get());
   }

   public static void stamp(Entity entity, RecallLedger.Entry entry) {
      stampData(entity.getPersistentData(), entry);
   }

   public static void stamp(CompoundTag snapshot, RecallLedger.Entry entry) {
      CompoundTag data = snapshot.getCompound("ForgeData");
      stampData(data, entry);
      snapshot.put("ForgeData", data);
   }

   private static void stampData(CompoundTag data, RecallLedger.Entry entry) {
      data.putLong("DragonMaidRecallGeneration", entry.generation());
      data.putUUID("DragonMaidRecallToken", entry.token());
      data.putUUID("DragonMaidRecallDragon", entry.dragon());
   }

   public static boolean matches(Entity entity, RecallLedger.Entry entry) {
      return matchesData(entity.getPersistentData(), entry);
   }

   public static boolean matches(CompoundTag snapshot, RecallLedger.Entry entry) {
      return matchesData(snapshot.getCompound("ForgeData"), entry);
   }

   private static boolean matchesData(CompoundTag data, RecallLedger.Entry entry) {
      return data.hasUUID("DragonMaidRecallToken") && data.getUUID("DragonMaidRecallToken").equals(entry.token()) && data.getLong("DragonMaidRecallGeneration") == entry.generation() && data.hasUUID("DragonMaidRecallDragon") && data.getUUID("DragonMaidRecallDragon").equals(entry.dragon());
   }

   public static boolean authorized(Entity entity, UUID dragon) {
      Level entry = entity.level();
      if (!(entry instanceof ServerLevel level)) {
         return true;
      } else {
         RecallLedger.Entry entryR265 = RecallLedger.get(level).entry(dragon);
         return entryR265 == null || entryR265.state() != RecallLedger.State.DEAD && matches(entity, entryR265);
      }
   }

   public static RecallLedger.Entry observe(EntityDragonBase dragon) {
      if (!dragon.isRemoved()) {
         Level var2 = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (var2 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var2;
            if (level.getEntity(dragon.getUUID()) == dragon) {
               return RecallLedger.get(level).observe(dragon);
            }
         }
      }

      return null;
   }

   public static void changed(EntityDragonBase dragon) {
      Level var2 = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (var2 instanceof ServerLevel level) {
         if (supported(dragon)) {
            ((Map)DIRTY.computeIfAbsent(level.getServer(), (ignored) -> new HashMap())).put(dragon.getUUID(), dragon);
         }
      }

   }

   public static void retryCommit(Entity entity, UUID dragon) {
      Level transfer = entity.level();
      if (transfer instanceof ServerLevel level) {
         RecallLedger.Transfer transferR876 = RecallLedger.get(level).pending(dragon);
         if (transferR876 != null && matches(entity, transferR876.after())) {
            ((Map)JOIN_RECOVERY.computeIfAbsent(level.getServer(), (ignored) -> new HashMap())).put(dragon, entity);
         }
      }

   }

   public static void executed(EntityDragonBase dragon) {
      Level ledger = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (ledger instanceof ServerLevel level) {
         if (supported(dragon)) {
            RecallLedger ledgerR892 = RecallLedger.get(level);
            ledgerR892.observe(dragon);
            ledgerR892.markDead(dragon.getUUID());
            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void join(EntityJoinLevelEvent event) {
      Level ledger = event.getLevel();
      if (ledger instanceof ServerLevel level) {
         Entity var6 = event.getEntity();
         if (var6 instanceof EntityDragonBase dragon) {
            if (supported(dragon) && dragon.getOwnerUUID() != null) {
               RecallLedger ledgerR475 = RecallLedger.get(level);
               RecallLedger.Entry entry = ledgerR475.entry(dragon.getUUID());
               if (RecallDragonPetrification.isRestoring(dragon)) {
                  return;
               }

               if (entry != null && entry.state() == RecallLedger.State.WORLD && entry.generation() == 0L && !dragon.getPersistentData().hasUUID("DragonMaidRecallToken")) {
                  stamp(dragon, entry);
               }

               if (entry == null || entry.state() == RecallLedger.State.WORLD && matches(dragon, entry)) {
                  ledgerR475.observe(dragon);
                  RecallLedger.Transfer pending = ledgerR475.pending(dragon.getUUID());
                  if (pending != null && !ledgerR475.isReserved(dragon.getUUID()) && matches(dragon, pending.after())) {
                     ((Map)JOIN_RECOVERY.computeIfAbsent(level.getServer(), (ignored) -> new HashMap())).put(dragon.getUUID(), dragon);
                  }

                  return;
               }

               event.setCanceled(true);
               return;
            }
         }
      }

   }

   @SubscribeEvent
   public static void section(EntityEvent.EnteringSection event) {
      if (event.didChunkChange()) {
         Entity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            changed(dragon);
         }
      }

   }

   @SubscribeEvent
   public static void leave(EntityLeaveLevelEvent event) {
      Entity var2 = event.getEntity();
      if (var2 instanceof EntityDragonBase dragon) {
         if (event.getLevel() instanceof ServerLevel) {
            observe(dragon);
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void death(LivingDeathEvent event) {
      if (!event.isCanceled()) {
         LivingEntity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            if (supported(dragon) && dragon.getOwnerUUID() != null && !HumanoidLife.isInjured(dragon)) {
               executed(dragon);
            }
         }
      }

   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Map<UUID, Entity> recovered = (Map)JOIN_RECOVERY.get(event.getServer());
         if (recovered != null && event.getServer().getTickCount() % 20 == 0) {
            recovered.entrySet().removeIf((task) -> {
               Entity entity = (Entity)task.getValue();
               UUID id = (UUID)task.getKey();
               Level patt7350$temp = entity.level();
               if (patt7350$temp instanceof ServerLevel level) {
                  if (!entity.isRemoved()) {
                     RecallLedger ledger = RecallLedger.get(level);
                     RecallLedger.Transfer transfer = ledger.pending(id);
                     if (transfer == null) {
                        return true;
                     }

                     if (ledger.isReserved(id)) {
                        return false;
                     }

                     if (!matches(entity, transfer.after())) {
                        return true;
                     }

                     if (!RecallService.safeToFinalizeRecovery(event.getServer(), transfer)) {
                        return false;
                     }

                     try {
                        ledger.commitTransfer(transfer);
                        if (entity instanceof EntityDragonBase) {
                           EntityDragonBase dragon = (EntityDragonBase)entity;
                           ledger.observe(dragon);
                        } else if (entity instanceof EntityStoneStatue) {
                           EntityStoneStatue statue = (EntityStoneStatue)entity;
                           RecallDragonPetrification.prepareRecalledStatue(statue);
                        }

                        return true;
                     } catch (RuntimeException var9) {
                        return false;
                     }
                  }
               }

               return true;
            });
         }

         Map<UUID, EntityDragonBase> changes = (Map)DIRTY.remove(event.getServer());
         if (changes != null) {
            for(EntityDragonBase dragon : changes.values()) {
               Level var6 = com.example.dragonmaid.util.DragonLevels.of(dragon);
               if (var6 instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)var6;
                  if (level.getEntity(dragon.getUUID()) == dragon) {
                     RecallLedger.get(level).observe(dragon);
                  }
               }
            }

         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      DIRTY.remove(event.getServer());
      JOIN_RECOVERY.remove(event.getServer());
   }

   public static boolean rescueVoid(EntityDragonBase dragon) {
      Level ledger = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (ledger instanceof ServerLevel level) {
         if (supported(dragon) && dragon.getOwnerUUID() != null && !DragonForms.state(dragon).dragonmaid$isExecuted() && (dragon.isAlive() || HumanoidLife.isInjured(dragon))) {
            RecallLedger ledgerR969 = RecallLedger.get(level);
            if (!ledgerR969.reserve(dragon.getUUID())) {
               return true;
            }

            RecallLedger.Transfer transfer = null;

            boolean var15;
            try {
               if (!HumanoidLife.isInjured(dragon)) {
                  dragon.setHealth(0.0F);
                  dragon.setModelDead(true);
                  if (HumanoidLife.isInjured(dragon)) {
                     InjuryAnnouncement.notifyOwner(dragon);
                  }
               }

               dragon.ejectPassengers();
               dragon.stopRiding();
               dragon.setTarget((LivingEntity)null);
               dragon.getNavigation().stop();
               ledgerR969.observe(dragon);
               CompoundTag snapshot = new CompoundTag();
               if (dragon.save(snapshot)) {
                  transfer = ledgerR969.prepareTransfer(dragon.getUUID(), RecallLedger.State.VOID, level.dimension().location().toString(), dragon.blockPosition(), dragon.getUUID(), snapshot);
                  dragon.discard();
                  if (!dragon.isRemoved()) {
                     throw new IllegalStateException("Void source was not removed");
                  }

                  ledgerR969.commitTransfer(transfer);
                  return true;
               }

               var15 = true;
            } catch (RuntimeException var11) {
               if (transfer != null && ledgerR969.pending(dragon.getUUID()) != null) {
                  try {
                     if (dragon.isRemoved()) {
                        ledgerR969.commitTransfer(transfer);
                     } else {
                        ledgerR969.rollbackTransfer(transfer);
                     }
                  } catch (RuntimeException var10) {
                     var11.addSuppressed(var10);
                  }
               }

               LogUtils.getLogger().error("Void rescue could not finish; dragon or pending snapshot retained", var11);
               return true;
            } finally {
               ledgerR969.release(dragon.getUUID());
            }

            return var15;
         }
      }

      return false;
   }
}
