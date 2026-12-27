package com.example.dragonmaid.recall;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.logging.LogUtils;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

public final class RecallHornRecovery {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final TicketType<UUID> TICKET = TicketType.<UUID>create("dragonmaid_horn_recovery", Comparator.naturalOrder());
   private static final Map<RecallHornRecovery.Key, RecallHornRecovery.Request> REQUESTS = new HashMap();

   private RecallHornRecovery() {
   }

   static boolean request(ServerPlayer player, ItemStack horn) {
      CompoundTag receipt = horn.getTag().getCompound("DragonMaidRecall");
      if (!receipt.hasUUID("Dragon")) {
         return false;
      } else {
         UUID dragon = receipt.getUUID("Dragon");
         RecallLedger ledger = RecallLedger.get(player.serverLevel());
         RecallLedger.Transfer transfer = ledger.pending(dragon);
         if (transfer == null) {
            return false;
         } else {
            RecallLedger.Entry chunkEntry;
            if (transfer.before().state() == RecallLedger.State.WORLD && transfer.after().state() == RecallLedger.State.HORN && RecallHorn.matchesReceipt(receipt, transfer.after())) {
               chunkEntry = transfer.before();
            } else {
               if (transfer.before().state() != RecallLedger.State.HORN || transfer.after().state() != RecallLedger.State.WORLD || !RecallHorn.matchesReceipt(receipt, transfer.before())) {
                  return false;
               }

               chunkEntry = transfer.after();
            }

            MinecraftServer server = player.server;
            RecallHornRecovery.Key key = new RecallHornRecovery.Key(server, dragon);
            if (!REQUESTS.containsKey(key) && !ledger.isReserved(dragon)) {
               ResourceLocation dimension = ResourceLocation.tryParse(chunkEntry.dimension());
               ServerLevel level = dimension == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
               if (level != null && ledger.reserveRecovery(dragon)) {
                  ChunkPos chunk = new ChunkPos(chunkEntry.pos());

                  try {
                     level.getChunkSource().addRegionTicket(TICKET, chunk, 2, dragon);
                     REQUESTS.put(key, new RecallHornRecovery.Request(player, level, chunk, ledger, transfer, server.getTickCount() + RecallConfig.LOAD_TIMEOUT_TICKS.get()));
                     return true;
                  } catch (RuntimeException var17) {
                     try {
                        level.getChunkSource().removeRegionTicket(TICKET, chunk, 2, dragon);
                     } finally {
                        ledger.release(dragon);
                     }

                     throw var17;
                  }
               } else {
                  return false;
               }
            } else {
               return true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END && !REQUESTS.isEmpty() && event.getServer().getTickCount() % 5 == 0) {
         Iterator<Map.Entry<RecallHornRecovery.Key, RecallHornRecovery.Request>> iterator = REQUESTS.entrySet().iterator();

         while(true) {
            RecallHornRecovery.Key key;
            RecallHornRecovery.Request request;
            RecallHornRecovery.Result result;
            while(true) {
               if (!iterator.hasNext()) {
                  return;
               }

               Map.Entry<RecallHornRecovery.Key, RecallHornRecovery.Request> entry = (Map.Entry)iterator.next();
               key = (RecallHornRecovery.Key)entry.getKey();
               if (key.server() == event.getServer()) {
                  request = (RecallHornRecovery.Request)entry.getValue();
                  result = RecallHornRecovery.Result.FAILED;
                  if (request.player().isRemoved()) {
                     break;
                  }

                  try {
                     result = resolve(key, request);
                     if (result != RecallHornRecovery.Result.WAIT || key.server().getTickCount() >= request.deadline()) {
                        break;
                     }
                  } catch (RuntimeException var7) {
                     LOGGER.warn("Could not recover horn transfer for {}", key.dragon(), var7);
                     break;
                  }
               }
            }

            iterator.remove();
            finish(key, request);
            if (!request.player().isRemoved()) {
               ServerPlayer var10000 = request.player();
               String var10001;
               switch (result) {
                  case IN_HORN:
                     var10001 = "message.dragonmaid.recall.horn_recovery_ready";
                     break;
                  case IN_WORLD:
                     var10001 = "message.dragonmaid.recall.horn_recovery_world";
                     break;
                  default:
                     var10001 = "message.dragonmaid.recall.horn_recovery_failed";
               }

               var10000.displayClientMessage(Component.translatable(var10001), true);
            }
         }
      }
   }

   private static RecallHornRecovery.Result resolve(RecallHornRecovery.Key key, RecallHornRecovery.Request request) {
      RecallLedger ledger = request.ledger();
      RecallLedger.Transfer transfer = request.transfer();
      if (ledger.pending(key.dragon()) != transfer) {
         return RecallHornRecovery.Result.FAILED;
      } else if (!request.level().areEntitiesLoaded(request.chunk().toLong())) {
         return RecallHornRecovery.Result.WAIT;
      } else if (transfer.after().state() == RecallLedger.State.HORN) {
         RecallHornRecovery.Result var10000;
         switch (RecallHorn.recoverCapture(request.level(), ledger, transfer)) {
            case WAIT:
               var10000 = RecallHornRecovery.Result.WAIT;
               break;
            case ROLLED_BACK:
               var10000 = RecallHornRecovery.Result.IN_WORLD;
               break;
            case READY:
               ledger.commitTransfer(transfer);
               var10000 = RecallHornRecovery.Result.IN_HORN;
               break;
            default:
               throw new IncompatibleClassChangeError();
         }

         return var10000;
      } else {
         Entity target = null;

         for(ServerLevel level : key.server().getAllLevels()) {
            Entity candidate = level.getEntity(key.dragon());
            if (candidate != null && !candidate.isRemoved()) {
               if (target != null || level != request.level() || !(candidate instanceof EntityDragonBase) || !RecallTracking.matches(candidate, transfer.after())) {
                  return RecallHornRecovery.Result.WAIT;
               }

               target = candidate;
            }
         }

         if (target != null) {
            ledger.commitTransfer(transfer);
            return RecallHornRecovery.Result.IN_WORLD;
         } else {
            ledger.rollbackTransfer(transfer);
            return RecallHornRecovery.Result.IN_HORN;
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
      REQUESTS.entrySet().removeIf((entry) -> {
         if (((RecallHornRecovery.Request)entry.getValue()).player() != event.getEntity()) {
            return false;
         } else {
            finish((RecallHornRecovery.Key)entry.getKey(), (RecallHornRecovery.Request)entry.getValue());
            return true;
         }
      });
   }

   @SubscribeEvent
   public static void stop(ServerStoppingEvent event) {
      REQUESTS.entrySet().removeIf((entry) -> {
         if (((RecallHornRecovery.Key)entry.getKey()).server() != event.getServer()) {
            return false;
         } else {
            finish((RecallHornRecovery.Key)entry.getKey(), (RecallHornRecovery.Request)entry.getValue());
            return true;
         }
      });
   }

   private static void finish(RecallHornRecovery.Key key, RecallHornRecovery.Request request) {
      try {
         request.level().getChunkSource().removeRegionTicket(TICKET, request.chunk(), 2, key.dragon());
      } finally {
         request.ledger().release(key.dragon());
      }

   }

   private static record Key(MinecraftServer server, UUID dragon) {
   }

   private static record Request(ServerPlayer player, ServerLevel level, ChunkPos chunk, RecallLedger ledger, RecallLedger.Transfer transfer, int deadline) {
   }

   private static enum Result {
      WAIT,
      IN_HORN,
      IN_WORLD,
      FAILED;

      private Result() {
      }
   }
}
