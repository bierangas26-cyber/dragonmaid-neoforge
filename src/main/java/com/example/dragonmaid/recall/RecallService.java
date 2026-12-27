package com.example.dragonmaid.recall;

import com.example.dragonmaid.combat.HumanoidCombat;
import com.example.dragonmaid.combat.RestReturnGoal;
import com.example.dragonmaid.combat.TailSweepSync;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.example.dragonmaid.petrification.PetrificationLedger;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.world.DragonPosWorldData;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

public final class RecallService {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final ResourceLocation ALTAR = new ResourceLocation("dragonmaid", "dragon_recall_altar");
   private static final TicketType<UUID> LOAD_TICKET = TicketType.<UUID>create("dragonmaid_recall", Comparator.naturalOrder());
   private static final Map<UUID, RecallService.Pending> WAITING = new HashMap();
   private static BiConsumer<ServerPlayer, RecallService.RequestResult> completion = (player, result) -> {
   };

   private static boolean hasWorldSource(RecallLedger.Transfer transfer) {
      return (transfer.before().state() == RecallLedger.State.WORLD || transfer.before().state() == RecallLedger.State.STONE) && (transfer.after().state() == RecallLedger.State.WORLD || transfer.after().state() == RecallLedger.State.STONE);
   }

   public static boolean safeToFinalizeRecovery(MinecraftServer server, RecallLedger.Transfer transfer) {
      if (!hasWorldSource(transfer)) {
         return true;
      } else {
         RecallLedger.Entry before = transfer.before();
         ResourceKey<Level> sourceKey = dimension(before.dimension());
         ServerLevel source = sourceKey == null ? null : server.getLevel(sourceKey);
         if (source != null && source.areEntitiesLoaded((new ChunkPos(before.pos())).toLong())) {
            UUID holder = before.state() == RecallLedger.State.STONE ? before.holder() : before.dragon();
            if (holder == null) {
               return false;
            } else {
               for(ServerLevel level : server.getAllLevels()) {
                  Entity entity = level.getEntity(holder);
                  if (entity != null && !entity.isRemoved() && !RecallTracking.matches(entity, transfer.after())) {
                     return false;
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      }
   }

   private static RecallService.RecoverySafety resolveWorldRecovery(MinecraftServer server, RecallLedger ledger, RecallLedger.Transfer transfer) {
      if (!hasWorldSource(transfer)) {
         return RecallService.RecoverySafety.READY;
      } else {
         ResourceKey<Level> afterKey = dimension(transfer.after().dimension());
         ServerLevel afterLevel = afterKey == null ? null : server.getLevel(afterKey);
         if (afterLevel != null && afterLevel.areEntitiesLoaded((new ChunkPos(transfer.after().pos())).toLong())) {
            Entity source = findLoaded(server, transfer.before());
            if (source != null) {
               if (findLoaded(server, transfer.after()) != null) {
                  return RecallService.RecoverySafety.WAIT;
               } else {
                  ledger.rollbackTransfer(transfer);
                  return RecallService.RecoverySafety.ROLLED_BACK;
               }
            } else {
               return safeToFinalizeRecovery(server, transfer) ? RecallService.RecoverySafety.READY : RecallService.RecoverySafety.WAIT;
            }
         } else {
            return RecallService.RecoverySafety.WAIT;
         }
      }
   }

   private static RecallService.RecoverySafety resolveVoidRecovery(MinecraftServer server, RecallLedger ledger, RecallLedger.Transfer transfer) {
      Entity source = findLoaded(server, transfer.before());
      if (source != null) {
         ledger.rollbackTransfer(transfer);
         return RecallService.RecoverySafety.ROLLED_BACK;
      } else {
         ResourceKey<Level> key = dimension(transfer.before().dimension());
         ServerLevel level = key == null ? null : server.getLevel(key);
         if (level != null && level.areEntitiesLoaded((new ChunkPos(transfer.before().pos())).toLong())) {
            for(ServerLevel dimension : server.getAllLevels()) {
               Entity entity = dimension.getEntity(transfer.before().dragon());
               if (entity != null && !entity.isRemoved()) {
                  return RecallService.RecoverySafety.WAIT;
               }
            }

            return RecallService.RecoverySafety.READY;
         } else {
            return RecallService.RecoverySafety.WAIT;
         }
      }
   }

   private RecallService() {
   }

   public static void setCompletionListener(BiConsumer<ServerPlayer, RecallService.RequestResult> listener) {
      completion = (BiConsumer)Objects.requireNonNull(listener);
   }

   public static void cancel(ServerPlayer player) {
      for(RecallService.Pending pending : new ArrayList<RecallService.Pending>(WAITING.values())) {
         if (pending.server() == player.server && pending.player().equals(player.getUUID())) {
            finishPending(pending);
         }
      }

   }

   public static List<RecallLedger.Entry> query(ServerPlayer player, int page, int pageSize) {
      int size = Math.max(1, Math.min(64, pageSize));
      List<RecallLedger.Entry> owned = RecallLedger.get(player.serverLevel()).owned(player.getUUID());
      long offset = (long)Math.max(0, page) * (long)size;
      return offset >= (long)owned.size() ? List.of() : List.copyOf(owned.subList((int)offset, Math.min(owned.size(), (int)offset + size)));
   }

   public static int quote(ServerPlayer player, BlockPos altar, UUID dragon) {
      return quoteDetails(player, altar, dragon).cost();
   }

   public static RecallQuote quoteDetails(ServerPlayer player, BlockPos altar, UUID dragon) {
      RecallLedger.Entry entry = RecallLedger.get(player.serverLevel()).entry(dragon);
      if (!owned(player, entry)) {
         return RecallQuote.unknown(-1);
      } else {
         Entity live = findLoaded(player.server, entry);
         ResourceKey<Level> dimension = live == null ? dimension(entry.dimension()) : live.level().dimension();
         if (dimension == null) {
            return RecallQuote.unknown(RecallCosts.isFree(player) ? 0 : -1);
         } else {
            BlockPos source = live == null ? entry.pos() : live.blockPosition();
            int cost = RecallCosts.isFree(player) ? 0 : RecallCosts.quote(player.serverLevel(), altar, dimension, source);
            return RecallQuote.at(cost, altar, player.serverLevel().dimension(), dimension, source, live == null);
         }
      }
   }

   public static RecallService.RequestResult request(ServerPlayer player, BlockPos altar, UUID dragon, int quotedCost) {
      RecallService.RequestResult invalid = checkAltar(player, player.serverLevel(), altar);
      if (invalid != null) {
         return invalid;
      } else {
         RecallLedger ledger = RecallLedger.get(player.serverLevel());
         RecallLedger.Entry entry = ledger.entry(dragon);
         if (!owned(player, entry)) {
            return fail("not_owned");
         } else if (!WAITING.containsKey(dragon) && !WAITING.values().stream().anyMatch((p) -> p.player().equals(player.getUUID()))) {
            int price = quote(player, altar, dragon);
            if (price < 0) {
               return fail("unavailable");
            } else if (price != quotedCost) {
               return fail("price_changed", price);
            } else if (RecallCosts.availablePoints(player) < (long)price) {
               return fail("insufficient_xp", price);
            } else {
               RecallLedger.Transfer recovery = ledger.pending(dragon);
               boolean reserved = recovery == null ? ledger.reserve(dragon) : ledger.reserveRecovery(dragon);
               if (!reserved) {
                  return fail("busy");
               } else {
                  boolean deferred = false;

                  try {
                     if (recovery != null && entry.state() == RecallLedger.State.VOID && recovery.before().state() == RecallLedger.State.WORLD) {
                        RecallService.RecoverySafety safety = resolveVoidRecovery(player.server, ledger, recovery);
                        if (safety == RecallService.RecoverySafety.WAIT) {
                           ResourceKey<Level> key = dimension(recovery.before().dimension());
                           ServerLevel source = key == null ? null : player.server.getLevel(key);
                           if (source != null) {
                              ChunkPos chunk = new ChunkPos(recovery.before().pos());
                              source.getChunkSource().addRegionTicket(LOAD_TICKET, chunk, 2, dragon);
                              WAITING.put(dragon, new RecallService.Pending(player.server, player.getUUID(), player.level().dimension(), altar.immutable(), dragon, price, source, chunk, player.server.getTickCount() + RecallConfig.LOAD_TIMEOUT_TICKS.get(), recovery, (ServerLevel)null, (ChunkPos)null));
                              deferred = true;
                              return result(RecallService.Status.PENDING, "loading");
                           }

                           return fail("missing");
                        }

                        if (safety == RecallService.RecoverySafety.READY) {
                           ledger.commitTransfer(recovery);
                        }

                        recovery = null;
                        entry = ledger.entry(dragon);
                     }

                     if (recovery != null && hasWorldSource(recovery)) {
                        RecallService.RecoverySafety safety = resolveWorldRecovery(player.server, ledger, recovery);
                        if (safety != RecallService.RecoverySafety.ROLLED_BACK) {
                           if (safety != RecallService.RecoverySafety.WAIT) {
                              Entity target = findLoaded(player.server, entry);
                              if (target != null) {
                                 ledger.commitTransfer(recovery);
                                 entry = ledger.entry(dragon);
                                 return execute(player, altar, entry, target, price, (RecallLedger.Transfer)null);
                              }

                              return execute(player, altar, entry, (Entity)null, price, recovery);
                           }

                           ResourceKey<Level> key = dimension(recovery.before().dimension());
                           ServerLevel source = key == null ? null : player.server.getLevel(key);
                           if (source != null) {
                              ChunkPos chunk = new ChunkPos(recovery.before().pos());
                              source.getChunkSource().addRegionTicket(LOAD_TICKET, chunk, 2, dragon);
                              ResourceKey<Level> targetKey = dimension(recovery.after().dimension());
                              ServerLevel target = targetKey == null ? null : player.server.getLevel(targetKey);
                              if (target == null) {
                                 source.getChunkSource().removeRegionTicket(LOAD_TICKET, chunk, 2, dragon);
                                 return fail("missing");
                              }

                              ChunkPos targetChunk = new ChunkPos(recovery.after().pos());
                              if (target == source && targetChunk.equals(chunk)) {
                                 target = null;
                                 targetChunk = null;
                              } else {
                                 target.getChunkSource().addRegionTicket(LOAD_TICKET, targetChunk, 2, dragon);
                              }

                              WAITING.put(dragon, new RecallService.Pending(player.server, player.getUUID(), player.level().dimension(), altar.immutable(), dragon, price, source, chunk, player.server.getTickCount() + RecallConfig.LOAD_TIMEOUT_TICKS.get(), recovery, target, targetChunk));
                              deferred = true;
                              return result(RecallService.Status.PENDING, "loading");
                           }

                           return fail("missing");
                        }

                        recovery = null;
                        entry = ledger.entry(dragon);
                     }

                     if (recovery != null && entry.state() == RecallLedger.State.HORN && recovery.before().state() == RecallLedger.State.WORLD) {
                        RecallHorn.CaptureRecovery state = RecallHorn.recoverCapture(player.serverLevel(), ledger, recovery);
                        if (state == RecallHorn.CaptureRecovery.ROLLED_BACK) {
                           recovery = null;
                           entry = ledger.entry(dragon);
                        } else if (state == RecallHorn.CaptureRecovery.WAIT) {
                           ServerLevel source = RecallHorn.captureSource(player.serverLevel(), recovery);
                           if (source == null) {
                              return fail("missing");
                           }

                           ChunkPos chunk = new ChunkPos(recovery.before().pos());
                           source.getChunkSource().addRegionTicket(LOAD_TICKET, chunk, 2, dragon);
                           WAITING.put(dragon, new RecallService.Pending(player.server, player.getUUID(), player.level().dimension(), altar.immutable(), dragon, price, source, chunk, player.server.getTickCount() + RecallConfig.LOAD_TIMEOUT_TICKS.get(), recovery, (ServerLevel)null, (ChunkPos)null));
                           deferred = true;
                           return result(RecallService.Status.PENDING, "loading");
                        }
                     }

                     if (recovery != null && (entry.state() == RecallLedger.State.HORN || entry.state() == RecallLedger.State.VOID)) {
                        ledger.commitTransfer(recovery);
                        recovery = null;
                        entry = ledger.entry(dragon);
                     }

                     Entity live = findLoaded(player.server, entry);
                     if (live != null && recovery != null) {
                        ledger.commitTransfer(recovery);
                        recovery = null;
                        entry = ledger.entry(dragon);
                     }

                     if (live == null && entry.state() != RecallLedger.State.HORN && entry.state() != RecallLedger.State.VOID) {
                        ResourceKey<Level> sourceKey = dimension(entry.dimension());
                        ServerLevel source = sourceKey == null ? null : player.server.getLevel(sourceKey);
                        if (source == null) {
                           return fail("missing");
                        } else {
                           ChunkPos chunk = new ChunkPos(entry.pos());
                           source.getChunkSource().addRegionTicket(LOAD_TICKET, chunk, 2, dragon);
                           WAITING.put(dragon, new RecallService.Pending(player.server, player.getUUID(), player.level().dimension(), altar.immutable(), dragon, price, source, chunk, player.server.getTickCount() + RecallConfig.LOAD_TIMEOUT_TICKS.get(), recovery, (ServerLevel)null, (ChunkPos)null));
                           deferred = true;
                           return result(RecallService.Status.PENDING, "loading");
                        }
                     } else {
                        return execute(player, altar, entry, live, price, recovery);
                     }
                  } catch (RuntimeException var22) {
                     LOGGER.error("Could not begin recall of {}", dragon, var22);
                     return fail("failed");
                  } finally {
                     if (!deferred) {
                        ledger.release(dragon);
                     }

                  }
               }
            }
         } else {
            return fail("busy");
         }
      }
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END && !WAITING.isEmpty()) {
         for(RecallService.Pending pending : new ArrayList<RecallService.Pending>(WAITING.values())) {
            if (pending.server() == event.getServer()) {
               ServerPlayer player = pending.server().getPlayerList().getPlayer(pending.player());
               ServerLevel destination = pending.server().getLevel(pending.destination());
               RecallLedger ledger = RecallLedger.get(pending.source());
               RecallService.RequestResult result = null;

               try {
                  if (player != null && destination != null && player.serverLevel() == destination) {
                     result = checkAltar(player, destination, pending.altar());
                  } else {
                     result = fail("too_far");
                  }

                  RecallLedger.Entry entry = ledger.entry(pending.dragon());
                  if (result == null && !owned(player, entry)) {
                     result = fail("unavailable");
                  }

                  if (result == null) {
                     boolean expired = pending.server().getTickCount() >= pending.deadline();
                     RecallLedger.Transfer recovery = ledger.pending(pending.dragon());
                     if (recovery != null && entry.state() == RecallLedger.State.VOID && recovery.before().state() == RecallLedger.State.WORLD) {
                        RecallService.RecoverySafety safety = resolveVoidRecovery(pending.server(), ledger, recovery);
                        if (safety == RecallService.RecoverySafety.WAIT) {
                           if (expired) {
                              result = fail("missing");
                           }
                        } else {
                           if (safety == RecallService.RecoverySafety.READY) {
                              ledger.commitTransfer(recovery);
                           }

                           entry = ledger.entry(pending.dragon());
                           Entity live = findLoaded(pending.server(), entry);
                           result = execute(player, pending.altar(), entry, live, pending.cost(), (RecallLedger.Transfer)null);
                        }
                     } else if (recovery != null && hasWorldSource(recovery)) {
                        RecallService.RecoverySafety safety = resolveWorldRecovery(pending.server(), ledger, recovery);
                        if (safety == RecallService.RecoverySafety.WAIT) {
                           if (expired) {
                              result = fail("missing");
                           }
                        } else {
                           entry = ledger.entry(pending.dragon());
                           Entity live = findLoaded(pending.server(), entry);
                           if (safety == RecallService.RecoverySafety.READY && live != null) {
                              ledger.commitTransfer(recovery);
                              entry = ledger.entry(pending.dragon());
                           }

                           result = execute(player, pending.altar(), entry, live, pending.cost(), safety == RecallService.RecoverySafety.READY && live == null ? recovery : null);
                        }
                     } else if (recovery != null && entry.state() == RecallLedger.State.HORN && recovery.before().state() == RecallLedger.State.WORLD) {
                        RecallHorn.CaptureRecovery state = RecallHorn.recoverCapture(pending.source(), ledger, recovery);
                        if (state == RecallHorn.CaptureRecovery.WAIT) {
                           if (expired) {
                              result = fail("missing");
                           }
                        } else {
                           if (state == RecallHorn.CaptureRecovery.READY) {
                              ledger.commitTransfer(recovery);
                           }

                           entry = ledger.entry(pending.dragon());
                           Entity live = findLoaded(pending.server(), entry);
                           result = execute(player, pending.altar(), entry, live, pending.cost(), (RecallLedger.Transfer)null);
                        }
                     } else {
                        Entity live = findLoaded(pending.server(), entry);
                        if (live != null) {
                           if (recovery != null) {
                              ledger.commitTransfer(recovery);
                              entry = ledger.entry(pending.dragon());
                           }

                           result = execute(player, pending.altar(), entry, live, pending.cost(), (RecallLedger.Transfer)null);
                        } else if (expired) {
                           boolean ready = pending.source().isPositionEntityTicking(entry.pos()) && pending.source().areEntitiesLoaded(pending.chunk().toLong());
                           boolean escrow = entry.state() == RecallLedger.State.STONE || pending.recovery() != null;
                           result = ready && escrow ? execute(player, pending.altar(), entry, (Entity)null, pending.cost(), pending.recovery()) : fail("missing");
                        }
                     }
                  }
               } catch (RuntimeException var14) {
                  LOGGER.error("Recall request for {} failed", pending.dragon(), var14);
                  result = fail("failed");
               }

               if (result != null) {
                  finishPending(pending);
                  if (player != null) {
                     player.displayClientMessage(result.message(), false);

                     try {
                        completion.accept(player, result);
                     } catch (RuntimeException var13) {
                        LOGGER.warn("Could not refresh recall screen", var13);
                     }
                  }
               }
            }
         }

      }
   }

   @SubscribeEvent
   public static void stop(ServerStoppingEvent event) {
      for(RecallService.Pending pending : new ArrayList<RecallService.Pending>(WAITING.values())) {
         if (pending.server() == event.getServer()) {
            finishPending(pending);
         }
      }

   }

   private static void finishPending(RecallService.Pending pending) {
      WAITING.remove(pending.dragon());
      pending.source().getChunkSource().removeRegionTicket(LOAD_TICKET, pending.chunk(), 2, pending.dragon());
      if (pending.target() != null) {
         pending.target().getChunkSource().removeRegionTicket(LOAD_TICKET, pending.targetChunk(), 2, pending.dragon());
      }

      RecallLedger.get(pending.source()).release(pending.dragon());
   }

   private static RecallService.RequestResult execute(ServerPlayer player, BlockPos altar, RecallLedger.Entry entry, Entity source, int quotedCost, RecallLedger.Transfer recovery) {
      RecallService.RequestResult outcome = executeTransfer(player, altar, entry, source, quotedCost, recovery);
      if (outcome.status() == RecallService.Status.SUCCESS) {
         try {
            player.serverLevel().playSound((Player)null, altar, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.NEUTRAL, 3.0F, 0.75F);
         } catch (RuntimeException var8) {
            LOGGER.warn("Recall completed but its sound could not be played", var8);
         }
      }

      return outcome;
   }

   private static RecallService.RequestResult executeTransfer(ServerPlayer player, BlockPos altar, RecallLedger.Entry entry, Entity source, int quotedCost, RecallLedger.Transfer recovery) {
      ServerLevel destination = player.serverLevel();
      RecallLedger ledger = RecallLedger.get(destination);
      if (!owned(player, entry)) {
         return fail("not_owned");
      } else {
         int price = quote(player, altar, entry.dragon());
         if (price != quotedCost) {
            return fail("price_changed", price);
         } else if (RecallCosts.availablePoints(player) < (long)price) {
            return fail("insufficient_xp", price);
         } else if (source != null && !validSource(player, entry, source)) {
            return fail("unavailable");
         } else if (source == null && entry.state() == RecallLedger.State.WORLD && recovery == null) {
            return fail("missing");
         } else {
            Entity candidate = source == null ? restoreCandidate(destination, entry) : source;
            if (candidate == null) {
               return fail("corrupt");
            } else if (!validSource(player, entry, candidate)) {
               cleanCandidate(candidate, source);
               return fail("corrupt");
            } else {
               candidate.refreshDimensions();
               final Vec3 landing = safeLanding(destination, altar, candidate);
               if (landing == null) {
                  cleanCandidate(candidate, source);
                  return fail("no_space");
               } else {
                  Vec3 originalPosition = candidate.position();
                  float originalYaw = candidate.getYRot();
                  float originalPitch = candidate.getXRot();
                  int var10000;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var10000 = dragon.getHunger();
                  } else {
                     var10000 = 50;
                  }

                  int originalHunger = var10000;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var10000 = dragon.getCommand();
                  } else {
                     var10000 = 0;
                  }

                  int originalCommand;
                  label785: {
                     originalCommand = var10000;
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isOrderedToSit()) {
                           var10000 = 1;
                           break label785;
                        }
                     }

                     var10000 = 0;
                  }

                  boolean originalOrderedSit;
                  label780: {
                     originalOrderedSit = (var10000 != 0);
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isSleeping()) {
                           var10000 = 1;
                           break label780;
                        }
                     }

                     var10000 = 0;
                  }

                  boolean originalSleeping;
                  label775: {
                     originalSleeping = (var10000 != 0);
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (DragonForms.state(dragon).dragonmaid$isCombatInterruptedRest()) {
                           var10000 = 1;
                           break label775;
                        }
                     }

                     var10000 = 0;
                  }

                  boolean originalInterruptedRest = (var10000 != 0);
                  RestReturnGoal.Spot var92;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var92 = DragonForms.state(dragon).dragonmaid$getInterruptedRestSpot();
                  } else {
                     var92 = null;
                  }

                  RestReturnGoal.Spot originalRestSpot;
                  boolean var93 = false;

                  label769: {
                     originalRestSpot = var92;
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isBreathingFire()) {
                           var93 = true;
                           break label769;
                        }
                     }

                     var93 = false;
                  }

                  boolean originalBreathing = var93;
                  int var94;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var94 = DragonForms.state(dragon).dragonmaid$getNativeBreathTicks();
                  } else {
                     var94 = 0;
                  }

                  int originalBreathTicks;
                  label763: {
                     originalBreathTicks = var94;
                     if (candidate instanceof EntityLightningDragon) {
                        EntityLightningDragon dragon = (EntityLightningDragon)candidate;
                        if (dragon.hasLightningTarget()) {
                           var94 = 1;
                           break label763;
                        }
                     }

                     var94 = 0;
                  }

                  boolean originalLightningTarget;
                  label758: {
                     originalLightningTarget = (var94 != 0);
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isTackling()) {
                           var94 = 1;
                           break label758;
                        }
                     }

                     var94 = 0;
                  }

                  boolean originalTackling;
                  label753: {
                     originalTackling = (var94 != 0);
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isFlying()) {
                           var94 = 1;
                           break label753;
                        }
                     }

                     var94 = 0;
                  }

                  boolean originalFlying;
                  label748: {
                     originalFlying = (var94 != 0);
                     if (candidate instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)candidate;
                        if (dragon.isHovering()) {
                           var94 = 1;
                           break label748;
                        }
                     }

                     var94 = 0;
                  }

                  boolean originalHovering = (var94 != 0);
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var94 = DragonForms.state(dragon).dragonmaid$getAction();
                  } else {
                     var94 = 0;
                  }

                  int originalAction = var94;
                  BlockPos var100;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var100 = dragon.burningTarget;
                  } else {
                     var100 = null;
                  }

                  BlockPos originalBurningTarget = var100;
                  LivingEntity var101;
                  if (candidate instanceof EntityDragonBase) {
                     EntityDragonBase dragon = (EntityDragonBase)candidate;
                     var101 = dragon.getTarget();
                  } else {
                     var101 = null;
                  }

                  LivingEntity originalTarget = var101;
                  CompoundTag var102;
                  if (candidate instanceof EntityStoneStatue) {
                     EntityStoneStatue statue = (EntityStoneStatue)candidate;
                     var102 = statue.getTrappedTag().copy();
                  } else {
                     var102 = null;
                  }

                  CompoundTag originalTrapped = var102;
                  RecallLedger.Transfer transfer = recovery;
                  Entity arrived = null;
                  final Entity[] stagedDimensionTarget = new Entity[1];
                  boolean committed = false;

                  try {
                     if (transfer == null && source instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)source;
                        entry = ledger.observe(dragon);
                     } else if (transfer == null && source instanceof EntityStoneStatue) {
                        EntityStoneStatue statue = (EntityStoneStatue)source;
                        PetrificationLedger.Entry stone = PetrificationLedger.get(destination).entry(entry.dragon());
                        if (stone == null || !stone.active()) {
                           return fail("unavailable");
                        }

                        entry = ledger.observeStone(entry.dragon(), entry.owner(), stone.type(), stone.snapshot(), statue);
                     }

                     CompoundTag snapshot = candidate.saveWithoutId(new CompoundTag());
                     snapshot.putString("id", ForgeRegistries.ENTITY_TYPES.getKey(candidate.getType()).toString());
                     snapshot.remove("Passengers");
                     if (candidate instanceof EntityDragonBase) {
                        snapshot.putInt("Command", 1);
                        snapshot.putBoolean("Sitting", true);
                        snapshot.putBoolean("Sleeping", false);
                        snapshot.putBoolean("FireBreathing", false);
                        snapshot.putBoolean("Tackle", false);
                        snapshot.putBoolean("Flying", false);
                        snapshot.putBoolean("Hovering", false);
                        CompoundTag state = snapshot.getCompound("DragonMaid");
                        state.putBoolean("CombatInterruptedRest", false);
                        state.remove("InterruptedRestSpot");
                        snapshot.put("DragonMaid", state);
                     }

                     RecallLedger.State targetState = candidate instanceof EntityStoneStatue ? RecallLedger.State.STONE : RecallLedger.State.WORLD;
                     if (transfer == null) {
                        transfer = ledger.prepareTransfer(entry.dragon(), targetState, destination.dimension().location().toString(), BlockPos.containing(landing), candidate.getUUID(), snapshot);
                     } else if (candidate instanceof EntityDragonBase) {
                        transfer = ledger.retargetRecovery(transfer, destination.dimension().location().toString(), BlockPos.containing(landing), candidate.getUUID(), snapshot);
                     } else {
                        transfer = ledger.retargetRecovery(transfer, destination.dimension().location().toString(), BlockPos.containing(landing), candidate.getUUID());
                     }

                     candidate.ejectPassengers();
                     candidate.stopRiding();
                     final float yaw = player.getYRot() + 180.0F;
                     if (source == null) {
                        candidate.moveTo(landing.x, landing.y, landing.z, yaw, 0.0F);
                        stamp(candidate, transfer.after());
                        settle(candidate);
                        stagedDimensionTarget[0] = candidate;
                        if (!destination.addFreshEntity(candidate) || candidate.isRemoved()) {
                           throw new IllegalStateException("Target spawn rejected");
                        }

                        arrived = candidate;
                     } else if (source.level() == destination) {
                        source.teleportTo(landing.x, landing.y, landing.z);
                        source.setYRot(yaw);
                        source.setXRot(0.0F);
                        stamp(source, transfer.after());
                        arrived = source;
                        settle(source);
                     } else {
                        final RecallLedger.Entry authorized = transfer.after();
                        arrived = source.changeDimension(destination, new ITeleporter() {
                           public PortalInfo getPortalInfo(Entity entity, ServerLevel dest, Function<ServerLevel, PortalInfo> ignored) {
                              return new PortalInfo(landing, Vec3.ZERO, yaw, 0.0F);
                           }

                           public Entity placeEntity(Entity entity, ServerLevel origin, ServerLevel dest, float ignored, Function<Boolean, Entity> vanilla) {
                              Entity copy = entity.getType().create(dest);
                              if (copy == null) {
                                 throw new IllegalStateException("Unable to construct transfer target");
                              } else {
                                 copy.restoreFrom(entity);
                                 RecallService.stamp(copy, authorized);
                                 copy.moveTo(landing.x, landing.y, landing.z, yaw, 0.0F);
                                 RecallService.settle(copy);
                                 stagedDimensionTarget[0] = copy;
                                 if (dest.addFreshEntity(copy) && !copy.isRemoved()) {
                                    return copy;
                                 } else {
                                    RecallService.cleanCandidate(copy, (Entity)null);
                                    throw new IllegalStateException("Dimension target rejected");
                                 }
                              }
                           }
                        });
                        if (arrived == null || arrived.isRemoved()) {
                           throw new IllegalStateException("Dimension travel denied");
                        }

                        if (source instanceof EntityDragonBase) {
                           EntityDragonBase dragon = (EntityDragonBase)source;
                           dragon.removeParts();
                        }
                     }

                     if (arrived instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)arrived;
                        dragon.setHunger(50);
                     } else if (arrived instanceof EntityStoneStatue) {
                        EntityStoneStatue statue = (EntityStoneStatue)arrived;
                        CompoundTag trapped = statue.getTrappedTag().copy();
                        trapped.putInt("Hunger", 50);
                        statue.setTrappedTag(trapped);
                     }

                     ledger.commitTransfer(transfer);
                     committed = true;
                     if (arrived instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)arrived;

                        try {
                           TailSweepSync.cancel(dragon);
                        } catch (RuntimeException var49) {
                           LOGGER.warn("Recall completed but tail animation cancellation failed", var49);
                        }
                     }

                     if (price != 0) {
                        player.giveExperiencePoints(-price);
                     }

                     if (arrived instanceof EntityDragonBase) {
                        EntityDragonBase dragon = (EntityDragonBase)arrived;
                        RecallTracking.observe(dragon);
                        if (source != null) {
                           Level var40 = source.level();
                           if (var40 instanceof ServerLevel) {
                              ServerLevel origin = (ServerLevel)var40;
                              if (origin != destination) {
                                 DragonPosWorldData.get(origin).removeDragon(dragon.getUUID());
                              }
                           }
                        }

                        DragonPosWorldData.get(destination).addDragon(dragon.getUUID(), dragon.blockPosition());
                     } else if (arrived instanceof EntityStoneStatue) {
                        EntityStoneStatue statue = (EntityStoneStatue)arrived;
                        RecallDragonPetrification.prepareRecalledStatue(statue);
                     }

                     return result(RecallService.Status.SUCCESS, "success");
                  } catch (RuntimeException var50) {
                     LOGGER.error("Recall transfer for {} could not finish", entry.dragon(), var50);
                     if (committed) {
                        return result(RecallService.Status.SUCCESS, "success");
                     } else {
                        if (arrived == null && stagedDimensionTarget[0] != null && !stagedDimensionTarget[0].isRemoved()) {
                           arrived = stagedDimensionTarget[0];
                        }

                        if (source != null && source.isRemoved() && arrived != null && !arrived.isRemoved()) {
                           RecallTracking.retryCommit(arrived, entry.dragon());
                           return fail("failed");
                        } else {
                           if (arrived != null && arrived != source) {
                              try {
                                 arrived.discard();
                              } catch (RuntimeException var48) {
                                 LOGGER.error("Could not remove failed recall target; retaining pending transfer", var48);
                              }

                              if (!arrived.isRemoved()) {
                                 return fail("failed");
                              }

                              cleanCandidate(arrived, source);
                           }

                           if (source != null && !source.isRemoved()) {
                              source.moveTo(originalPosition.x, originalPosition.y, originalPosition.z, originalYaw, originalPitch);
                              if (source instanceof EntityDragonBase) {
                                 EntityDragonBase dragon = (EntityDragonBase)source;
                                 dragon.setHunger(originalHunger);
                                 dragon.setCommand(originalCommand);
                                 dragon.setOrderedToSit(originalOrderedSit);
                                 dragon.setInSittingPose(originalSleeping);
                                 DragonForms.state(dragon).dragonmaid$setCombatInterruptedRest(originalInterruptedRest, originalRestSpot);
                                 dragon.setFlying(originalFlying);
                                 dragon.setHovering(originalHovering);
                                 dragon.setTackling(originalTackling);
                                 dragon.setBreathingFire(originalBreathing);
                                 DragonForms.state(dragon).dragonmaid$setNativeBreathTicks(originalBreathTicks);
                                 if (dragon instanceof EntityLightningDragon) {
                                    EntityLightningDragon lightning = (EntityLightningDragon)dragon;
                                    lightning.setHasLightningTarget(originalLightningTarget);
                                 }

                                 dragon.burningTarget = originalBurningTarget;
                                 DragonForms.state(dragon).dragonmaid$setAction(originalAction);
                                 dragon.setTarget(originalTarget);
                              } else if (source instanceof EntityStoneStatue) {
                                 EntityStoneStatue statue = (EntityStoneStatue)source;
                                 if (originalTrapped != null) {
                                    statue.setTrappedTag(originalTrapped);
                                 }
                              }

                              stamp(source, entry);
                           }

                           if (recovery == null && transfer != null && ledger.pending(entry.dragon()) != null) {
                              try {
                                 ledger.rollbackTransfer(transfer);
                              } catch (RuntimeException var47) {
                                 LOGGER.error("Recall rollback retained transaction for recovery", var47);
                              }
                           }

                           return fail("failed");
                        }
                     }
                  } finally {
                     if (source == null && !committed && arrived != candidate) {
                        cleanCandidate(candidate, (Entity)null);
                     }

                  }
               }
            }
         }
      }
   }

   private static Entity restoreCandidate(ServerLevel level, RecallLedger.Entry entry) {
      if (entry.snapshot().isEmpty()) {
         return null;
      } else if (entry.state() == RecallLedger.State.STONE) {
         return RecallDragonPetrification.createRecallStatue(level, entry);
      } else {
         EntityType<?> type = (EntityType)EntityType.byString(entry.type()).orElse(null);
         Entity entity = type == null ? null : type.create(level);
         if (entity instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)entity;
            CompoundTag snapshot = entry.snapshot().copy();
            snapshot.remove("Passengers");
            dragon.load(snapshot);
            RecallTracking.stamp(dragon, entry);
            dragon.refreshDimensions();
            return dragon;
         } else {
            return null;
         }
      }
   }

   private static boolean validSource(ServerPlayer player, RecallLedger.Entry entry, Entity entity) {
      if (!entity.isRemoved() && RecallTracking.matches(entity, entry)) {
         if (entity instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)entity;
            return entry.dragon().equals(dragon.getUUID()) && player.getUUID().equals(dragon.getOwnerUUID()) && RecallTracking.supported(dragon) && !DragonForms.state(dragon).dragonmaid$isExecuted() && (dragon.isAlive() || HumanoidLife.isInjured(dragon));
         } else {
            if (entity instanceof EntityStoneStatue) {
               EntityStoneStatue statue = (EntityStoneStatue)entity;
               if (RecallDragonPetrification.validRecallStatue(statue, entry)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static void settle(Entity entity) {
      entity.setDeltaMovement(Vec3.ZERO);
      entity.fallDistance = 0.0F;
      entity.setNoGravity(false);
      entity.clearFire();
      if (entity instanceof EntityDragonBase dragon) {
         dragon.getNavigation().stop();
         if (HumanoidFlight.phase(dragon) != HumanoidFlight.Phase.GROUND) {
            HumanoidFlight.of(dragon).reset();
         }

         dragon.setTarget((LivingEntity)null);
         dragon.setFlying(false);
         dragon.setHovering(false);
         dragon.setTackling(false);
         HumanoidCombat.stopBreath(dragon);
         dragon.burningTarget = null;
         DragonForms.state(dragon).dragonmaid$setAction(0);
         dragon.setInSittingPose(false);
         dragon.setCommand(1);
         dragon.yBodyRot = dragon.yBodyRotO = dragon.yHeadRot = dragon.yHeadRotO = dragon.getYRot();
      }

   }

   private static void stamp(Entity entity, RecallLedger.Entry entry) {
      if (entity instanceof EntityStoneStatue statue) {
         RecallDragonPetrification.stampRecallStatue(statue, entry);
      } else {
         RecallTracking.stamp(entity, entry);
      }

   }

   private static void cleanCandidate(Entity candidate, Entity source) {
      if (candidate != null && candidate != source && candidate instanceof EntityDragonBase dragon) {
         dragon.removeParts();
      }

   }

   private static Entity findLoaded(MinecraftServer server, RecallLedger.Entry entry) {
      UUID holder = entry.state() == RecallLedger.State.STONE ? entry.holder() : entry.dragon();
      if (holder == null) {
         return null;
      } else {
         for(ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(holder);
            if (entity != null && !entity.isRemoved() && RecallTracking.matches(entity, entry)) {
               return entity;
            }
         }

         return null;
      }
   }

   private static ResourceKey<Level> dimension(String key) {
      ResourceLocation id = ResourceLocation.tryParse(key);
      return id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
   }

   private static boolean owned(ServerPlayer player, RecallLedger.Entry entry) {
      return player != null && entry != null && entry.state() != RecallLedger.State.DEAD && player.getUUID().equals(entry.owner());
   }

   private static RecallService.RequestResult checkAltar(ServerPlayer player, ServerLevel level, BlockPos altar) {
      if (!player.isSpectator() && player.isAlive() && player.serverLevel() == level && !(player.distanceToSqr(Vec3.atCenterOf(altar)) > 64.0D)) {
         return level.hasChunkAt(altar) && ALTAR.equals(ForgeRegistries.BLOCKS.getKey(level.getBlockState(altar).getBlock())) && RecallActivation.isActive(level, altar, player) ? null : fail("inactive");
      } else {
         return fail("too_far");
      }
   }

   private static Vec3 safeLanding(ServerLevel level, BlockPos altar, Entity entity) {
      double var10000;
      if (entity instanceof EntityStoneStatue statue) {
         var10000 = (double)statue.getTrappedWidth();
      } else {
         var10000 = (double)entity.getBbWidth();
      }

      double width = var10000;
      if (entity instanceof EntityStoneStatue statue) {
         var10000 = (double)statue.getTrappedHeight();
      } else {
         var10000 = (double)entity.getBbHeight();
      }

      double height = var10000;
      if (Double.isFinite(width) && Double.isFinite(height) && !(width <= 0.0D) && !(height <= 0.0D) && !(width > 64.0D) && !(height > 64.0D)) {
         double half = width / 2.0D;
         int start = Math.max(2, (int)Math.ceil(half) + 1);
         int radius = RecallConfig.SEARCH_RADIUS.get();
         int[][] directions = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
         int[] heights = new int[]{1, 0, 2, -1, 3, -2, 4, -3, 5, -4};

         for(int distance = start; distance <= radius; distance += 2) {
            for(int[] direction : directions) {
               double x = (double)altar.getX() + 0.5D + (double)(direction[0] * distance);
               double z = (double)altar.getZ() + 0.5D + (double)(direction[1] * distance);

               for(int dy : heights) {
                  double y = (double)(altar.getY() + dy);
                  if (level.areEntitiesLoaded((new ChunkPos(BlockPos.containing(x, y, z))).toLong())) {
                     AABB box = new AABB(x - half, y, z - half, x + half, y + height, z + half);
                     if (!(box.minY <= (double)level.getMinBuildHeight()) && !(box.maxY >= (double)level.getMaxBuildHeight()) && level.getWorldBorder().isWithinBounds(box) && level.hasChunksAt(BlockPos.containing(box.minX, box.minY - 1.0D, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)) && supportedFloor(level, x, y, z, half) && level.noCollision(entity, box.deflate(0.01D)) && !level.containsAnyLiquid(box)) {
                        return new Vec3(x, y, z);
                     }
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean supportedFloor(ServerLevel level, double x, double y, double z, double half) {
      double inset = Math.max(0.0D, half - 0.1D);
      double[][] points = new double[][]{{0.0D, 0.0D}, {inset, inset}, {inset, -inset}, {-inset, inset}, {-inset, -inset}};

      for(double[] point : points) {
         BlockPos foot = BlockPos.containing(x + point[0], y - 0.05D, z + point[1]);
         BlockState floor = level.getBlockState(foot);
         if (!floor.isFaceSturdy(level, foot, Direction.UP) || dangerous(floor) || !floor.getFluidState().isEmpty() || dangerous(level.getBlockState(foot.above()))) {
            return false;
         }
      }

      return true;
   }

   private static boolean dangerous(BlockState state) {
      ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
      return state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || id != null && id.getPath().contains("dragon_ice_spikes");
   }

   private static RecallService.RequestResult fail(String suffix, Object... args) {
      return result(RecallService.Status.FAILED, suffix, args);
   }

   private static RecallService.RequestResult result(RecallService.Status status, String suffix, Object... args) {
      return new RecallService.RequestResult(status, Component.translatable("message.dragonmaid.recall." + suffix, args));
   }

   private static record Pending(MinecraftServer server, UUID player, ResourceKey<Level> destination, BlockPos altar, UUID dragon, int cost, ServerLevel source, ChunkPos chunk, int deadline, RecallLedger.Transfer recovery, ServerLevel target, ChunkPos targetChunk) {
   }

   private static enum RecoverySafety {
      READY,
      ROLLED_BACK,
      WAIT;

      private RecoverySafety() {
      }
   }

   public static record RequestResult(RecallService.Status status, Component message) {
   }

   public static enum Status {
      SUCCESS,
      PENDING,
      FAILED;

      private Status() {
      }
   }
}
