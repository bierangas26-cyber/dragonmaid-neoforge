package com.example.dragonmaid.recall;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.petrification.BasicDragonPetrification;
import com.example.dragonmaid.petrification.DragonDepetrifiedEvent;
import com.example.dragonmaid.petrification.PetrificationLedger;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.world.DragonPosWorldData;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

public final class RecallDragonPetrification {
   public static final String MARKER = "DragonMaidPetrification";
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Map<EntityStoneStatue, RecallDragonPetrification.Pending> PENDING = new WeakHashMap();
   private static final ThreadLocal<EntityDragonBase> RESTORING = new ThreadLocal();
   private static final Map<EntityStoneStatue, ServerLevel> JOINED = new WeakHashMap();

   private RecallDragonPetrification() {
   }

   public static boolean isRestoring(EntityDragonBase dragon) {
      return RESTORING.get() == dragon;
   }

   public static boolean protects(Entity entity) {
      if (entity instanceof EntityDragonBase dragon) {
         if (isEligibleDragon(dragon)) {
            return true;
         }
      }

      return false;
   }

   public static boolean isEligibleDragon(EntityDragonBase dragon) {
      boolean owned = dragon.isTame() && dragon.getOwnerUUID() != null;
      boolean wildHumanoid = !dragon.isTame() && dragon.getOwnerUUID() == null && DragonForms.isHumanoid(dragon);
      return (owned || wildHumanoid) && !DragonForms.state(dragon).dragonmaid$isExecuted() && (!dragon.isModelDead() || HumanoidLife.isInjured(dragon));
   }

   public static EntityStoneStatue buildStatue(LivingEntity target) {
      EntityStoneStatue statue = EntityStoneStatue.buildStatueEntity(target);
      if (protects(target) && target.level() instanceof ServerLevel) {
         EntityDragonBase dragon = (EntityDragonBase)target;
         UUID token = UUID.randomUUID();
         CompoundTag snapshot = null;

         try {
            snapshot = dragon.saveWithoutId(new CompoundTag());
            snapshot.remove("Passengers");
            CompoundTag trapped = snapshot.copy();
            CompoundTag marker = new CompoundTag();
            marker.putUUID("Dragon", dragon.getUUID());
            marker.putUUID("Token", token);
            marker.putInt("Version", 1);
            trapped.put("DragonMaidPetrification", marker);
            statue.setTrappedTag(trapped);
         } catch (RuntimeException var7) {
            LOGGER.error("Could not preserve dragon {} for petrification; keeping the dragon", dragon.getUUID(), var7);
         }

         PENDING.put(statue, new RecallDragonPetrification.Pending(dragon, token, snapshot));
         return statue;
      } else {
         return statue;
      }
   }

   public static boolean addStatue(Level world, Entity entity) {
      RecallDragonPetrification.Pending var10000;
      if (entity instanceof EntityStoneStatue statue) {
         var10000 = (RecallDragonPetrification.Pending)PENDING.remove(statue);
      } else {
         var10000 = null;
      }

      RecallDragonPetrification.Pending pending = var10000;
      if (pending == null) {
         return world.addFreshEntity(entity);
      } else {
         if (world instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)world;
            if (pending.snapshot() != null && !pending.dragon().isRemoved()) {
               EntityDragonBase dragon = pending.dragon();
               PetrificationLedger ledger = PetrificationLedger.get(level);
               if (!ledger.active(dragon.getUUID()) && ledger.reserve(dragon.getUUID())) {
                  PetrificationLedger.Entry previous = ledger.entry(dragon.getUUID());
                  RecallLedger recall = RecallLedger.get(level);
                  boolean owned = dragon.getOwnerUUID() != null;
                  boolean recallReserved = false;
                  RecallLedger.Transfer transfer = null;
                  boolean committed = false;

                  try {
                     if (owned) {
                        RecallLedger.Entry identity = recall.observe(dragon);
                        if (identity == null || identity.state() != RecallLedger.State.WORLD || !RecallTracking.matches(dragon, identity)) {
                           return false;
                        }

                        recallReserved = recall.reserve(dragon.getUUID());
                        if (!recallReserved) {
                           return false;
                        }

                        CompoundTag outer = entity.saveWithoutId(new CompoundTag());
                        outer.putString("id", ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).toString());
                        transfer = recall.prepareTransfer(dragon.getUUID(), RecallLedger.State.STONE, level.dimension().location().toString(), entity.blockPosition(), entity.getUUID(), outer);
                        stampRecallStatue((EntityStoneStatue)entity, transfer.after());
                     }

                     ledger.capture(new PetrificationLedger.Entry(dragon.getUUID(), pending.token(), ForgeRegistries.ENTITY_TYPES.getKey(dragon.getType()).toString(), pending.snapshot().copy(), true));
                     if (owned) {
                        ledger.flush();
                     }

                     if (level.addFreshEntity(entity) && !entity.isRemoved()) {
                        if (transfer != null) {
                           RecallPersistence.checkpoint(level, transfer.after());
                        } else {
                           RecallPersistence.saveEntityChunk(level, entity.chunkPosition());
                           ledger.flush();
                        }

                        dragon.ejectPassengers();
                        dragon.stopRiding();
                        dragon.remove(RemovalReason.DISCARDED);
                        if (!dragon.isRemoved()) {
                           throw new IllegalStateException("Petrified dragon was not removed");
                        }

                        if (transfer != null) {
                           recall.commitTransfer(transfer);
                        }

                        committed = true;
                        DragonPosWorldData.get(level).removeDragon(dragon.getUUID());
                        return true;
                     }

                     throw new IllegalStateException("Statue rejected");
                  } catch (RuntimeException var25) {
                     if (!committed && !dragon.isRemoved()) {
                        if (!entity.isRemoved()) {
                           try {
                              entity.discard();
                           } catch (RuntimeException var23) {
                              var25.addSuppressed(var23);
                           }
                        }

                        if (!entity.isRemoved()) {
                           LOGGER.error("Could not remove failed petrification target; preserving pending transfer", var25);
                           return false;
                        }

                        ledger.rollbackCapture(dragon.getUUID(), previous);

                        try {
                           ledger.flush();
                        } catch (RuntimeException var22) {
                           var25.addSuppressed(var22);
                        }

                        if (transfer != null && recall.pending(dragon.getUUID()) != null) {
                           try {
                              recall.rollbackTransfer(transfer);
                           } catch (RuntimeException var21) {
                              var25.addSuppressed(var21);
                           }
                        }

                        LOGGER.error("Could not transfer dragon {}; preserving the original", dragon.getUUID(), var25);
                        return false;
                     }

                     if (transfer != null && recall.pending(dragon.getUUID()) != null) {
                        try {
                           recall.commitTransfer(transfer);
                        } catch (RuntimeException var24) {
                           var25.addSuppressed(var24);
                        }
                     }

                     LOGGER.warn("Dragon {} was transferred, but petrification cleanup failed", dragon.getUUID(), var25);
                     return true;
                  } finally {
                     ledger.release(dragon.getUUID());
                     if (recallReserved) {
                        recall.release(dragon.getUUID());
                     }

                  }
               }

               return false;
            }
         }

         return false;
      }
   }

   public static void preventDuplicateDragon(EntityJoinLevelEvent event) {
      Level dragon = event.getLevel();
      if (dragon instanceof ServerLevel level) {
         Entity ledger = event.getEntity();
         if (ledger instanceof EntityStoneStatue statue) {
            CompoundTag marker = statue.getTrappedTag().getCompound("DragonMaidPetrification");
            if (marker.hasUUID("Dragon") && marker.hasUUID("Token")) {
               UUID id = marker.getUUID("Dragon");
               RecallLedger recall = RecallLedger.get(level);
               RecallLedger.Entry tracked = recall.entry(id);
               if (tracked != null) {
                  if (tracked.state() != RecallLedger.State.STONE || !statue.getUUID().equals(tracked.holder()) || !RecallTracking.matches(statue, tracked)) {
                     event.setCanceled(true);
                     return;
                  }

                  repairPreparedPetrification(statue, tracked);
               }

               PetrificationLedger.Entry petrified = PetrificationLedger.get(level).entry(id);
               if (petrified != null && petrified.active() && petrified.token().equals(marker.getUUID("Token"))) {
                  if (tracked == null && petrified.snapshot().hasUUID("Owner")) {
                     tracked = recall.observeStone(id, petrified.snapshot().getUUID("Owner"), petrified.type(), petrified.snapshot(), statue);
                     stampRecallStatue(statue, tracked);
                  }

                  JOINED.put(statue, level);
               } else {
                  event.setCanceled(true);
               }
            }
         } else {
            ledger = event.getEntity();
            if (ledger instanceof EntityDragonBase dragon273) {
               if (RESTORING.get() != dragon273) {
                  PetrificationLedger ledgerR484 = PetrificationLedger.get(level);
                  if (ledgerR484.active(dragon273.getUUID())) {
                     RecallLedger.Entry tracked = RecallLedger.get(level).entry(dragon273.getUUID());
                     if (tracked != null && tracked.state() == RecallLedger.State.WORLD && RecallTracking.matches(dragon273, tracked)) {
                        ledgerR484.complete(ledgerR484.entry(dragon273.getUUID()));
                        ledgerR484.flush();
                     } else {
                        event.setCanceled(true);
                     }
                  }

                  return;
               }
            }

         }
      }
   }

   public static InteractionResult restore(Player player, InteractionHand hand, EntityStoneStatue statue) {
      if (player.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Level marker = player.level();
         if (marker instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)marker;
            if (statue.level() == level && !statue.isRemoved() && !player.isSpectator() && player.getItemInHand(hand).is((Item)ModItems.PETRIFICATION_REMEDY.get()) && inReach(player, statue)) {
               CompoundTag markerR500 = statue.getTrappedTag().getCompound("DragonMaidPetrification");
               if (!statue.getTrappedTag().contains("DragonMaidPetrification", 10)) {
                  return fail(player, statue.getTrappedEntityType() != IafEntities.FIRE_DRAGON.get() && statue.getTrappedEntityType() != IafEntities.ICE_DRAGON.get() && statue.getTrappedEntityType() != IafEntities.LIGHTNING_DRAGON.get() ? "unsupported" : "legacy");
               }

               if (markerR500.hasUUID("Dragon") && markerR500.hasUUID("Token")) {
                  UUID id = markerR500.getUUID("Dragon");
                  PetrificationLedger ledger = PetrificationLedger.get(level);
                  PetrificationLedger.Entry entry = ledger.entry(id);
                  if (entry != null && entry.active() && entry.token().equals(markerR500.getUUID("Token"))) {
                     RecallLedger recall = RecallLedger.get(level);
                     RecallLedger.Entry tracked = recall.entry(id);
                     if (tracked == null && entry.snapshot().hasUUID("Owner")) {
                        tracked = recall.observeStone(id, entry.snapshot().getUUID("Owner"), entry.type(), entry.snapshot(), statue);
                        stampRecallStatue(statue, tracked);
                     }

                     if (tracked != null && !validRecallStatue(statue, tracked)) {
                        return fail(player, "duplicate");
                     }

                     if (!ledger.reserve(id)) {
                        return fail(player, "blocked");
                     }

                     EntityDragonBase restored = null;
                     boolean committed = false;
                     boolean targetInsertionAttempted = false;
                     boolean recallReserved = false;
                     RecallLedger.Transfer transfer = null;
                     boolean var58 = false;

                     InteractionResult var129;
                     label2221: {
                        label2222: {
                           InteractionResult var128;
                           label2223: {
                              InteractionResult targetGone;
                              label2224: {
                                 InteractionResult var139;
                                 label2225: {
                                    InteractionResult var141;
                                    label2226: {
                                       label2227: {
                                          label2228: {
                                             try {
                                                var58 = true;
                                                if (tracked != null) {
                                                   recallReserved = recall.reserve(id);
                                                   if (!recallReserved) {
                                                      var128 = fail(player, "blocked");
                                                      var58 = false;
                                                      break label2223;
                                                   }
                                                }

                                                for(ServerLevel dimension : level.getServer().getAllLevels()) {
                                                   if (dimension.getEntity(id) != null) {
                                                      targetGone = fail(player, "blocked");
                                                      var58 = false;
                                                      break label2224;
                                                   }
                                                }

                                                EntityType<?> type = (EntityType)EntityType.byString(entry.type()).orElse(null);
                                                Entity created = type == null ? null : type.create(level);
                                                if (created instanceof EntityDragonBase) {
                                                   EntityDragonBase dragon = (EntityDragonBase)created;
                                                   restored = dragon;
                                                   dragon.load(entry.snapshot().copy());
                                                   if (statue.getTrappedTag().contains("Hunger", 3)) {
                                                      dragon.setHunger(statue.getTrappedTag().getInt("Hunger"));
                                                   }

                                                   if (id.equals(dragon.getUUID()) && protects(dragon)) {
                                                      dragon.moveTo(statue.getX(), statue.getY(), statue.getZ(), statue.getYRot(), 0.0F);
                                                      dragon.yBodyRot = dragon.yBodyRotO = dragon.yHeadRot = dragon.yHeadRotO = statue.getYRot();
                                                      dragon.setDeltaMovement(Vec3.ZERO);
                                                      dragon.fallDistance = 0.0F;
                                                      dragon.refreshDimensions();
                                                      if (!clearSpace(level, dragon, dragon.getBoundingBox())) {
                                                         var139 = fail(player, "blocked");
                                                         var58 = false;
                                                         break label2225;
                                                      }

                                                      if (tracked != null) {
                                                         CompoundTag snapshot = dragon.saveWithoutId(new CompoundTag());
                                                         snapshot.putString("id", entry.type());
                                                         transfer = recall.prepareTransfer(id, RecallLedger.State.WORLD, level.dimension().location().toString(), dragon.blockPosition(), id, snapshot);
                                                         RecallTracking.stamp(dragon, transfer.after());
                                                      }

                                                      RESTORING.set(dragon);

                                                         boolean added = false;
                                                      try {
                                                         targetInsertionAttempted = true;
                                                         added = level.addFreshEntity(dragon);
                                                      } finally {
                                                         RESTORING.remove();
                                                      }

                                                      if (added && !dragon.isRemoved()) {
                                                         if (transfer != null) {
                                                            recall.commitTransfer(transfer);
                                                            committed = true;
                                                         } else {
                                                            RecallPersistence.saveEntityChunk(level, dragon.chunkPosition());
                                                         }

                                                         ledger.complete(entry);
                                                         ledger.flush();
                                                         committed = true;
                                                         if (!player.getAbilities().instabuild) {
                                                            player.getItemInHand(hand).shrink(1);
                                                         }

                                                         statue.discard();
                                                         notifyRestored(player, dragon);
                                                         DragonPosWorldData.get(level).addDragon(id, dragon.blockPosition());
                                                         level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dragon.getX(), dragon.getY() + 0.7D, dragon.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.0D);
                                                         level.playSound((Player)null, dragon.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
                                                         player.displayClientMessage(Component.translatable("message.dragonmaid.petrification.success"), true);
                                                         var141 = InteractionResult.CONSUME;
                                                         var58 = false;
                                                         break label2226;
                                                      }

                                                      var141 = fail(player, "blocked");
                                                      var58 = false;
                                                      break label2227;
                                                   }

                                                   var139 = fail(player, "corrupt");
                                                   var58 = false;
                                                   break label2228;
                                                }

                                                var139 = fail(player, "corrupt");
                                                var58 = false;
                                             } catch (RuntimeException var123) {
                                                if (committed) {
                                                   if (!statue.isRemoved()) {
                                                      statue.discard();
                                                   }

                                                   LOGGER.warn("Dragon {} restored; a post-restoration notification or cleanup failed", id, var123);
                                                   var129 = InteractionResult.CONSUME;
                                                   var58 = false;
                                                   break label2221;
                                                }

                                                LOGGER.error("Could not restore petrified dragon {}", id, var123);
                                                var129 = fail(player, "corrupt");
                                                var58 = false;
                                                break label2222;
                                             } finally {
                                                if (var58) {
                                                   RESTORING.remove();
                                                   boolean targetGoneR479 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                                   if (!committed && !targetGoneR479) {
                                                      try {
                                                         restored.discard();
                                                      } catch (RuntimeException var94) {
                                                         LOGGER.error("Could not remove failed stone restoration target", var94);
                                                      }

                                                      targetGoneR479 = restored.isRemoved();
                                                   }

                                                   if (!committed) {
                                                      if (!ledger.active(id)) {
                                                         ledger.capture(entry);

                                                         try {
                                                            ledger.flush();
                                                         } catch (RuntimeException var93) {
                                                            LOGGER.error("Could not retain stone identity", var93);
                                                         }
                                                      }

                                                      if (targetGoneR479 && transfer != null && recall.pending(id) != null) {
                                                         try {
                                                            recall.rollbackTransfer(transfer);
                                                         } catch (RuntimeException var92) {
                                                            LOGGER.error("Could not roll back stone restoration", var92);
                                                         }
                                                      }
                                                   }

                                                   if (restored != null && !targetInsertionAttempted) {
                                                      restored.removeParts();
                                                   }

                                                   ledger.release(id);
                                                   if (recallReserved) {
                                                      recall.release(id);
                                                   }

                                                }
                                             }

                                             RESTORING.remove();
                                             boolean targetGoneR478 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                             if (!committed && !targetGoneR478) {
                                                try {
                                                   restored.discard();
                                                } catch (RuntimeException var122) {
                                                   LOGGER.error("Could not remove failed stone restoration target", var122);
                                                }

                                                targetGoneR478 = restored.isRemoved();
                                             }

                                             if (!committed) {
                                                if (!ledger.active(id)) {
                                                   ledger.capture(entry);

                                                   try {
                                                      ledger.flush();
                                                   } catch (RuntimeException var121) {
                                                      LOGGER.error("Could not retain stone identity", var121);
                                                   }
                                                }

                                                if (targetGoneR478 && transfer != null && recall.pending(id) != null) {
                                                   try {
                                                      recall.rollbackTransfer(transfer);
                                                   } catch (RuntimeException var120) {
                                                      LOGGER.error("Could not roll back stone restoration", var120);
                                                   }
                                                }
                                             }

                                             if (restored != null && !targetInsertionAttempted) {
                                                restored.removeParts();
                                             }

                                             ledger.release(id);
                                             if (recallReserved) {
                                                recall.release(id);
                                             }

                                             return var139;
                                          }

                                          RESTORING.remove();
                                          boolean targetGoneR524 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                          if (!committed && !targetGoneR524) {
                                             try {
                                                restored.discard();
                                             } catch (RuntimeException var119) {
                                                LOGGER.error("Could not remove failed stone restoration target", var119);
                                             }

                                             targetGoneR524 = restored.isRemoved();
                                          }

                                          if (!committed) {
                                             if (!ledger.active(id)) {
                                                ledger.capture(entry);

                                                try {
                                                   ledger.flush();
                                                } catch (RuntimeException var118) {
                                                   LOGGER.error("Could not retain stone identity", var118);
                                                }
                                             }

                                             if (targetGoneR524 && transfer != null && recall.pending(id) != null) {
                                                try {
                                                   recall.rollbackTransfer(transfer);
                                                } catch (RuntimeException var117) {
                                                   LOGGER.error("Could not roll back stone restoration", var117);
                                                }
                                             }
                                          }

                                          if (restored != null && !targetInsertionAttempted) {
                                             restored.removeParts();
                                          }

                                          ledger.release(id);
                                          if (recallReserved) {
                                             recall.release(id);
                                          }

                                          return var139;
                                       }

                                       RESTORING.remove();
                                       boolean targetGoneR873 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                       if (!committed && !targetGoneR873) {
                                          try {
                                             restored.discard();
                                          } catch (RuntimeException var115) {
                                             LOGGER.error("Could not remove failed stone restoration target", var115);
                                          }

                                          targetGoneR873 = restored.isRemoved();
                                       }

                                       if (!committed) {
                                          if (!ledger.active(id)) {
                                             ledger.capture(entry);

                                             try {
                                                ledger.flush();
                                             } catch (RuntimeException var114) {
                                                LOGGER.error("Could not retain stone identity", var114);
                                             }
                                          }

                                          if (targetGoneR873 && transfer != null && recall.pending(id) != null) {
                                             try {
                                                recall.rollbackTransfer(transfer);
                                             } catch (RuntimeException var113) {
                                                LOGGER.error("Could not roll back stone restoration", var113);
                                             }
                                          }
                                       }

                                       if (restored != null && !targetInsertionAttempted) {
                                          restored.removeParts();
                                       }

                                       ledger.release(id);
                                       if (recallReserved) {
                                          recall.release(id);
                                       }

                                       return var141;
                                    }

                                    RESTORING.remove();
                                    boolean targetGoneR631 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                    if (!committed && !targetGoneR631) {
                                       try {
                                          restored.discard();
                                       } catch (RuntimeException var112) {
                                          LOGGER.error("Could not remove failed stone restoration target", var112);
                                       }

                                       targetGoneR631 = restored.isRemoved();
                                    }

                                    if (!committed) {
                                       if (!ledger.active(id)) {
                                          ledger.capture(entry);

                                          try {
                                             ledger.flush();
                                          } catch (RuntimeException var111) {
                                             LOGGER.error("Could not retain stone identity", var111);
                                          }
                                       }

                                       if (targetGoneR631 && transfer != null && recall.pending(id) != null) {
                                          try {
                                             recall.rollbackTransfer(transfer);
                                          } catch (RuntimeException var110) {
                                             LOGGER.error("Could not roll back stone restoration", var110);
                                          }
                                       }
                                    }

                                    if (restored != null && !targetInsertionAttempted) {
                                       restored.removeParts();
                                    }

                                    ledger.release(id);
                                    if (recallReserved) {
                                       recall.release(id);
                                    }

                                    return var141;
                                 }

                                 RESTORING.remove();
                                 boolean targetGoneR854 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                                 if (!committed && !targetGoneR854) {
                                    try {
                                       restored.discard();
                                    } catch (RuntimeException var109) {
                                       LOGGER.error("Could not remove failed stone restoration target", var109);
                                    }

                                    targetGoneR854 = restored.isRemoved();
                                 }

                                 if (!committed) {
                                    if (!ledger.active(id)) {
                                       ledger.capture(entry);

                                       try {
                                          ledger.flush();
                                       } catch (RuntimeException var108) {
                                          LOGGER.error("Could not retain stone identity", var108);
                                       }
                                    }

                                    if (targetGoneR854 && transfer != null && recall.pending(id) != null) {
                                       try {
                                          recall.rollbackTransfer(transfer);
                                       } catch (RuntimeException var107) {
                                          LOGGER.error("Could not roll back stone restoration", var107);
                                       }
                                    }
                                 }

                                 if (restored != null && !targetInsertionAttempted) {
                                    restored.removeParts();
                                 }

                                 ledger.release(id);
                                 if (recallReserved) {
                                    recall.release(id);
                                 }

                                 return var139;
                              }

                              RESTORING.remove();
                              boolean targetGoneR673 = restored == null || !targetInsertionAttempted || restored.isRemoved();
                              if (!committed && !targetGoneR673) {
                                 try {
                                    restored.discard();
                                 } catch (RuntimeException var106) {
                                    LOGGER.error("Could not remove failed stone restoration target", var106);
                                 }

                                 targetGoneR673 = restored.isRemoved();
                              }

                              if (!committed) {
                                 if (!ledger.active(id)) {
                                    ledger.capture(entry);

                                    try {
                                       ledger.flush();
                                    } catch (RuntimeException var105) {
                                       LOGGER.error("Could not retain stone identity", var105);
                                    }
                                 }

                                 if (targetGoneR673 && transfer != null && recall.pending(id) != null) {
                                    try {
                                       recall.rollbackTransfer(transfer);
                                    } catch (RuntimeException var104) {
                                       LOGGER.error("Could not roll back stone restoration", var104);
                                    }
                                 }
                              }

                              if (restored != null && !targetInsertionAttempted) {
                                 restored.removeParts();
                              }

                              ledger.release(id);
                              if (recallReserved) {
                                 recall.release(id);
                              }

                              return targetGoneR673 ? InteractionResult.FAIL : InteractionResult.SUCCESS;
                           }

                           RESTORING.remove();
                           boolean targetGone = restored == null || !targetInsertionAttempted || restored.isRemoved();
                           if (!committed && !targetGone) {
                              try {
                                 restored.discard();
                              } catch (RuntimeException var103) {
                                 LOGGER.error("Could not remove failed stone restoration target", var103);
                              }

                              targetGone = restored.isRemoved();
                           }

                           if (!committed) {
                              if (!ledger.active(id)) {
                                 ledger.capture(entry);

                                 try {
                                    ledger.flush();
                                 } catch (RuntimeException var102) {
                                    LOGGER.error("Could not retain stone identity", var102);
                                 }
                              }

                              if (targetGone && transfer != null && recall.pending(id) != null) {
                                 try {
                                    recall.rollbackTransfer(transfer);
                                 } catch (RuntimeException var101) {
                                    LOGGER.error("Could not roll back stone restoration", var101);
                                 }
                              }
                           }

                           if (restored != null && !targetInsertionAttempted) {
                              restored.removeParts();
                           }

                           ledger.release(id);
                           if (recallReserved) {
                              recall.release(id);
                           }

                           return var128;
                        }

                        RESTORING.remove();
                        boolean targetGone = restored == null || !targetInsertionAttempted || restored.isRemoved();
                        if (!committed && !targetGone) {
                           try {
                              restored.discard();
                           } catch (RuntimeException var100) {
                              LOGGER.error("Could not remove failed stone restoration target", var100);
                           }

                           targetGone = restored.isRemoved();
                        }

                        if (!committed) {
                           if (!ledger.active(id)) {
                              ledger.capture(entry);

                              try {
                                 ledger.flush();
                              } catch (RuntimeException var99) {
                                 LOGGER.error("Could not retain stone identity", var99);
                              }
                           }

                           if (targetGone && transfer != null && recall.pending(id) != null) {
                              try {
                                 recall.rollbackTransfer(transfer);
                              } catch (RuntimeException var98) {
                                 LOGGER.error("Could not roll back stone restoration", var98);
                              }
                           }
                        }

                        if (restored != null && !targetInsertionAttempted) {
                           restored.removeParts();
                        }

                        ledger.release(id);
                        if (recallReserved) {
                           recall.release(id);
                        }

                        return var129;
                     }

                     RESTORING.remove();
                     boolean targetGone = restored == null || !targetInsertionAttempted || restored.isRemoved();
                     if (!committed && !targetGone) {
                        try {
                           restored.discard();
                        } catch (RuntimeException var97) {
                           LOGGER.error("Could not remove failed stone restoration target", var97);
                        }

                        targetGone = restored.isRemoved();
                     }

                     if (!committed) {
                        if (!ledger.active(id)) {
                           ledger.capture(entry);

                           try {
                              ledger.flush();
                           } catch (RuntimeException var96) {
                              LOGGER.error("Could not retain stone identity", var96);
                           }
                        }

                        if (targetGone && transfer != null && recall.pending(id) != null) {
                           try {
                              recall.rollbackTransfer(transfer);
                           } catch (RuntimeException var95) {
                              LOGGER.error("Could not roll back stone restoration", var95);
                           }
                        }
                     }

                     if (restored != null && !targetInsertionAttempted) {
                        restored.removeParts();
                     }

                     ledger.release(id);
                     if (recallReserved) {
                        recall.release(id);
                     }

                     return var129;
                  }

                  return fail(player, "duplicate");
               }

               return fail(player, "corrupt");
            }
         }

         return InteractionResult.FAIL;
      }
   }

   public static InteractionResult placeStatue(UseOnContext context) {
      Player player = context.getPlayer();
      if (player != null && context.getClickedFace() == Direction.UP) {
         if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
         } else {
            Level stack = context.getLevel();
            if (!(stack instanceof ServerLevel)) {
               return InteractionResult.FAIL;
            } else {
               ServerLevel level = (ServerLevel)stack;
               ItemStack stackR800 = context.getItemInHand();
               if (!stackR800.isEmpty() && player.getItemInHand(context.getHand()) == stackR800) {
                  CompoundTag nbt = stackR800.getOrCreateTag().getCompound("IAFStoneStatueNBT");
                  CompoundTag marker = nbt.getCompound("StatueEntityTag").getCompound("DragonMaidPetrification");
                  if (marker.hasUUID("Dragon") && marker.hasUUID("Token")) {
                     PetrificationLedger.Entry entry = PetrificationLedger.get(level).entry(marker.getUUID("Dragon"));
                     if (entry != null && entry.active() && entry.token().equals(marker.getUUID("Token"))) {
                        RecallLedger recall = RecallLedger.get(level);
                        RecallLedger.Entry tracked = recall.entry(entry.dragon());
                        if (tracked == null || tracked.state() == RecallLedger.State.STONE && markerMatches(marker, tracked)) {
                           if (tracked != null) {
                              for(ServerLevel dimension : level.getServer().getAllLevels()) {
                                 Entity existing = dimension.getEntity(tracked.holder());
                                 if (existing != null && !existing.isRemoved() && RecallTracking.matches(existing, tracked)) {
                                    return fail(player, "blocked");
                                 }
                              }
                           }

                           EntityStoneStatue statue = (EntityStoneStatue)((EntityType)IafEntities.STONE_STATUE.get()).create(level);
                           if (statue == null) {
                              return fail(player, "blocked");
                           } else {
                              statue.readAdditionalSaveData(nbt);
                              statue.setTrappedEntityTypeString(entry.type());
                              float yaw = player.getYRot() + 180.0F;
                              statue.moveTo((double)context.getClickedPos().getX() + 0.5D, (double)(context.getClickedPos().getY() + 1), (double)context.getClickedPos().getZ() + 0.5D, yaw, 0.0F);
                              statue.yBodyRot = statue.yBodyRotO = statue.yHeadRot = statue.yHeadRotO = yaw;
                              statue.setCrackAmount(0);
                              double radius = (double)statue.getTrappedWidth() / 2.0D;
                              AABB box = new AABB(statue.getX() - radius, statue.getY(), statue.getZ() - radius, statue.getX() + radius, statue.getY() + (double)statue.getTrappedHeight(), statue.getZ() + radius);
                              if (!clearSpace(level, statue, box)) {
                                 return fail(player, "blocked");
                              } else {
                                 if (tracked == null && entry.snapshot().hasUUID("Owner")) {
                                    tracked = recall.observeStone(entry.dragon(), entry.snapshot().getUUID("Owner"), entry.type(), entry.snapshot(), statue);
                                    stampRecallStatue(statue, tracked);
                                    marker.putLong("RecallGeneration", tracked.generation());
                                    marker.putUUID("RecallToken", tracked.token());
                                    nbt.getCompound("StatueEntityTag").put("DragonMaidPetrification", marker);
                                    stackR800.getOrCreateTag().put("IAFStoneStatueNBT", nbt);
                                 }

                                 boolean reserved = tracked != null && recall.reserve(entry.dragon());
                                 if (tracked != null && !reserved) {
                                    return fail(player, "blocked");
                                 } else {
                                    RecallLedger.Transfer transfer = null;
                                    boolean committed = false;

                                    InteractionResult suppressed;
                                    try {
                                       try {
                                          if (tracked != null) {
                                             CompoundTag outer = statue.saveWithoutId(new CompoundTag());
                                             outer.putString("id", ForgeRegistries.ENTITY_TYPES.getKey(statue.getType()).toString());
                                             transfer = recall.prepareTransfer(entry.dragon(), RecallLedger.State.STONE, level.dimension().location().toString(), statue.blockPosition(), statue.getUUID(), outer);
                                             stampRecallStatue(statue, transfer.after());
                                          }

                                          if (!level.addFreshEntity(statue) || statue.isRemoved()) {
                                             throw new IllegalStateException("Statue placement rejected");
                                          }

                                          if (transfer != null) {
                                             recall.commitTransfer(transfer);
                                          } else {
                                             RecallPersistence.saveEntityChunk(level, statue.chunkPosition());
                                          }

                                          committed = true;
                                          BasicDragonPetrification.consumePlacedStatue(player, context.getHand(), stackR800);
                                          if (tracked != null) {
                                             recall.observeStone(entry.dragon(), tracked.owner(), entry.type(), entry.snapshot(), statue);
                                             recall.flush();
                                          }

                                          return InteractionResult.CONSUME;
                                       } catch (RuntimeException var26) {
                                          if (!committed) {
                                             if (!statue.isRemoved()) {
                                                try {
                                                   statue.discard();
                                                } catch (RuntimeException var25) {
                                                   var26.addSuppressed(var25);
                                                }
                                             }

                                             if (statue.isRemoved() && transfer != null && recall.pending(entry.dragon()) != null) {
                                                try {
                                                   recall.rollbackTransfer(transfer);
                                                } catch (RuntimeException var24) {
                                                   var26.addSuppressed(var24);
                                                }
                                             }

                                             LOGGER.error("Could not place managed dragon statue", var26);
                                             return fail(player, "blocked");
                                          }
                                       }

                                       suppressed = InteractionResult.CONSUME;
                                    } finally {
                                       if (reserved) {
                                          recall.release(entry.dragon());
                                       }

                                    }

                                    return suppressed;
                                 }
                              }
                           }
                        } else {
                           return fail(player, "duplicate");
                        }
                     } else {
                        return fail(player, "duplicate");
                     }
                  } else {
                     return fail(player, "corrupt");
                  }
               } else {
                  return InteractionResult.FAIL;
               }
            }
         }
      } else {
         return InteractionResult.FAIL;
      }
   }

   public static void stampRecallStatue(EntityStoneStatue statue, RecallLedger.Entry entry) {
      RecallTracking.stamp(statue, entry);
      CompoundTag trapped = statue.getTrappedTag().copy();
      CompoundTag marker = trapped.getCompound("DragonMaidPetrification");
      marker.putLong("RecallGeneration", entry.generation());
      marker.putUUID("RecallToken", entry.token());
      trapped.put("DragonMaidPetrification", marker);
      statue.setTrappedTag(trapped);
   }

   private static boolean markerMatches(CompoundTag marker, RecallLedger.Entry entry) {
      return marker.hasUUID("RecallToken") && marker.getUUID("RecallToken").equals(entry.token()) && marker.getLong("RecallGeneration") == entry.generation();
   }

   public static boolean validRecallStatue(EntityStoneStatue statue, RecallLedger.Entry entry) {
      Level marker = statue.level();
      if (marker instanceof ServerLevel level) {
         if (entry.state() == RecallLedger.State.STONE && statue.getUUID().equals(entry.holder()) && RecallTracking.matches(statue, entry)) {
            CompoundTag markerR788 = statue.getTrappedTag().getCompound("DragonMaidPetrification");
            if (markerR788.hasUUID("Dragon") && entry.dragon().equals(markerR788.getUUID("Dragon")) && markerR788.hasUUID("Token") && markerMatches(markerR788, entry)) {
               PetrificationLedger.Entry p = PetrificationLedger.get(level).entry(entry.dragon());
               return p != null && p.active() && p.token().equals(markerR788.getUUID("Token")) && p.snapshot().hasUUID("Owner") && entry.owner().equals(p.snapshot().getUUID("Owner"));
            }

            return false;
         }
      }

      return false;
   }

   public static EntityStoneStatue createRecallStatue(ServerLevel level, RecallLedger.Entry entry) {
      if (entry.state() == RecallLedger.State.STONE && !entry.snapshot().isEmpty()) {
         EntityStoneStatue statue = (EntityStoneStatue)((EntityType)IafEntities.STONE_STATUE.get()).create(level);
         if (statue == null) {
            return null;
         } else {
            statue.load(entry.snapshot().copy());
            statue.setUUID(entry.holder());
            stampRecallStatue(statue, entry);
            repairPreparedPetrification(statue, entry);
            return validRecallStatue(statue, entry) ? statue : null;
         }
      } else {
         return null;
      }
   }

   private static void repairPreparedPetrification(EntityStoneStatue statue, RecallLedger.Entry entry) {
      Level pending = statue.level();
      if (pending instanceof ServerLevel level) {
         RecallLedger.Transfer pendingR949 = RecallLedger.get(level).pending(entry.dragon());
         if (pendingR949 != null && pendingR949.before().state() == RecallLedger.State.WORLD && pendingR949.after().state() == RecallLedger.State.STONE) {
            CompoundTag trapped = statue.getTrappedTag();
            CompoundTag marker = trapped.getCompound("DragonMaidPetrification");
            if (marker.hasUUID("Dragon") && marker.hasUUID("Token") && entry.dragon().equals(marker.getUUID("Dragon")) && trapped.hasUUID("Owner") && entry.owner().equals(trapped.getUUID("Owner"))) {
               PetrificationLedger ledger = PetrificationLedger.get(level);
               PetrificationLedger.Entry p = ledger.entry(entry.dragon());
               if (p == null || !p.active() || !p.token().equals(marker.getUUID("Token"))) {
                  CompoundTag snapshot = trapped.copy();
                  snapshot.remove("DragonMaidPetrification");
                  ledger.capture(new PetrificationLedger.Entry(entry.dragon(), marker.getUUID("Token"), entry.type(), snapshot, true));
                  ledger.flush();
               }
            }
         }
      }
   }

   public static void prepareRecalledStatue(EntityStoneStatue statue) {
      Level marker = statue.level();
      if (marker instanceof ServerLevel level) {
         CompoundTag markerR177 = statue.getTrappedTag().getCompound("DragonMaidPetrification");
         if (markerR177.hasUUID("Dragon")) {
            RecallLedger recall = RecallLedger.get(level);
            RecallLedger.Entry tracked = recall.entry(markerR177.getUUID("Dragon"));
            if (tracked != null && validRecallStatue(statue, tracked)) {
               PetrificationLedger ledger = PetrificationLedger.get(level);
               PetrificationLedger.Entry p = ledger.entry(tracked.dragon());
               CompoundTag snapshot = p.snapshot().copy();
               snapshot.putInt("Hunger", 50);
               ledger.capture(new PetrificationLedger.Entry(p.dragon(), p.token(), p.type(), snapshot, true));
               ledger.flush();
               recall.observeStone(p.dragon(), tracked.owner(), p.type(), snapshot, statue);
               recall.flush();
            }
         }
      }
   }

   public static void statueMoved(EntityEvent.EnteringSection event) {
      if (event.didChunkChange()) {
         Entity var3 = event.getEntity();
         if (var3 instanceof EntityStoneStatue) {
            EntityStoneStatue statue = (EntityStoneStatue)var3;
            Level var4 = statue.level();
            if (var4 instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)var4;
               if (statue.getTrappedTag().contains("DragonMaidPetrification")) {
                  JOINED.put(statue, level);
               }
            }
         }
      }

   }

   public static void finishStatueJoin(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END) {
         for(Map.Entry<EntityStoneStatue, ServerLevel> task : new ArrayList<Map.Entry<EntityStoneStatue, ServerLevel>>(JOINED.entrySet())) {
            EntityStoneStatue statue = (EntityStoneStatue)task.getKey();
            ServerLevel level = (ServerLevel)task.getValue();
            if (level.getServer() == event.getServer()) {
               JOINED.remove(statue);
               if (!statue.isRemoved() && level.getEntity(statue.getUUID()) == statue) {
                  CompoundTag marker = statue.getTrappedTag().getCompound("DragonMaidPetrification");
                  if (marker.hasUUID("Dragon")) {
                     RecallLedger recall = RecallLedger.get(level);
                     RecallLedger.Entry tracked = recall.entry(marker.getUUID("Dragon"));
                     if (tracked != null && !recall.isReserved(tracked.dragon()) && validRecallStatue(statue, tracked)) {
                        try {
                           RecallLedger.Transfer pending = recall.pending(tracked.dragon());
                           if (pending != null) {
                              if (!RecallService.safeToFinalizeRecovery(event.getServer(), pending)) {
                                 JOINED.put(statue, level);
                                 continue;
                              }

                              recall.commitTransfer(pending);
                           }

                           PetrificationLedger.Entry p = PetrificationLedger.get(level).entry(tracked.dragon());
                           recall.observeStone(tracked.dragon(), tracked.owner(), p.type(), p.snapshot(), statue);
                           recall.flush();
                        } catch (RuntimeException var10) {
                           LOGGER.error("Could not checkpoint a managed statue", var10);
                        }
                     }
                  }
               }
            }
         }

      }
   }

   public static void serverStopped(ServerStoppedEvent event) {
      JOINED.entrySet().removeIf((e) -> ((ServerLevel)e.getValue()).getServer() == event.getServer());
      PENDING.entrySet().removeIf((e) -> com.example.dragonmaid.util.DragonLevels.of(((RecallDragonPetrification.Pending)e.getValue()).dragon()).getServer() == event.getServer());
   }

   private static boolean clearSpace(ServerLevel level, Entity entity, AABB box) {
      return box.minY >= (double)level.getMinBuildHeight() && box.maxY <= (double)level.getMaxBuildHeight() && level.getWorldBorder().isWithinBounds(box) && !level.getBlockCollisions(entity, box.deflate(1.0E-4D)).iterator().hasNext();
   }

   private static boolean inReach(Player player, EntityStoneStatue statue) {
      Vec3 eye = player.getEyePosition();
      AABB box = statue.getBoundingBox();
      double x = Math.max(box.minX, Math.min(box.maxX, eye.x));
      double y = Math.max(box.minY, Math.min(box.maxY, eye.y));
      double z = Math.max(box.minZ, Math.min(box.maxZ, eye.z));
      return eye.distanceToSqr(x, y, z) <= 64.0D;
   }

   private static void notifyRestored(Player player, EntityDragonBase dragon) {
      try {
         MinecraftForge.EVENT_BUS.post(new DragonDepetrifiedEvent(player, dragon));
      } catch (RuntimeException var3) {
         LOGGER.warn("Dragon {} restored, but a rescue listener failed", dragon.getUUID(), var3);
      }

   }

   private static InteractionResult fail(Player player, String reason) {
      player.displayClientMessage(Component.translatable("message.dragonmaid.petrification." + reason), true);
      return InteractionResult.FAIL;
   }

   private static record Pending(EntityDragonBase dragon, UUID token, CompoundTag snapshot) {
   }
}
