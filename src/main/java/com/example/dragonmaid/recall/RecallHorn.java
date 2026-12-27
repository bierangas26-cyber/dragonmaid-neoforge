package com.example.dragonmaid.recall;

import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.item.ItemDragonHorn;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

public final class RecallHorn {
   static final String RECEIPT = "DragonMaidRecall";

   private RecallHorn() {
   }

   public static InteractionResult capture(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      if (target instanceof EntityDragonBase dragon) {
         if (RecallTracking.supported(dragon)) {
            if (!player.isSpectator() && hand == InteractionHand.MAIN_HAND && dragon.isOwnedBy(player)) {
               ItemStack held = player.getItemInHand(hand);
               if (held.getItem() instanceof ItemDragonHorn && held.getCount() == 1 && ItemStack.isSameItemSameTags(stack, held)) {
                  if (HumanoidLife.isInjured(dragon)) {
                     if (!player.level().isClientSide) {
                        player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_horn"), true);
                     }

                     return InteractionResult.FAIL;
                  }

                  if (dragon.isAlive() && !dragon.isModelDead() && !dragon.isPassenger() && !dragon.isVehicle() && (!held.hasTag() || held.getTag().getCompound("EntityTag").isEmpty() && held.getTag().getString("DragonHornEntityID").isEmpty())) {
                     Level ledger = player.level();
                     if (!(ledger instanceof ServerLevel)) {
                        return InteractionResult.SUCCESS;
                     }

                     ServerLevel level = (ServerLevel)ledger;
                     RecallLedger ledgerR497 = RecallLedger.get(level);
                     RecallLedger.Entry current = ledgerR497.observe(dragon);
                     if (current != null && current.state() == RecallLedger.State.WORLD && RecallTracking.matches(dragon, current) && ledgerR497.reserve(dragon.getUUID())) {
                        RecallLedger.Transfer transfer = null;
                        CompoundTag oldTag = held.getTag() == null ? null : held.getTag().copy();
                        boolean snapshotWritten = false;

                        InteractionResult var28;
                        try {
                           CompoundTag snapshot = new CompoundTag();
                           if (dragon.save(snapshot) && snapshot.hasUUID("UUID") && dragon.getUUID().equals(snapshot.getUUID("UUID")) && player.getItemInHand(hand) == held && !dragon.isRemoved()) {
                              transfer = ledgerR497.prepareTransfer(dragon.getUUID(), RecallLedger.State.HORN, level.dimension().location().toString(), player.blockPosition(), dragon.getUUID(), snapshot);
                              CompoundTag horn = held.getOrCreateTag();
                              horn.put("EntityTag", transfer.after().snapshot().copy());
                              horn.putString("DragonHornEntityID", ForgeRegistries.ENTITY_TYPES.getKey(dragon.getType()).toString());
                              writeReceipt(horn, transfer.after());
                              snapshotWritten = true;
                              if (player.getItemInHand(hand) != held) {
                                 throw new IllegalStateException("The held horn changed during capture");
                              }

                              dragon.discard();
                              if (!dragon.isRemoved()) {
                                 throw new IllegalStateException("Dragon remained in world after horn capture");
                              }

                              ledgerR497.commitTransfer(transfer);
                              player.swing(hand);
                              level.playSound((Player)null, player.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.NEUTRAL, 3.0F, 0.75F);
                              return InteractionResult.SUCCESS;
                           }

                           var28 = InteractionResult.FAIL;
                        } catch (RuntimeException var22) {
                           if (!dragon.isRemoved()) {
                              if (transfer != null && ledgerR497.pending(dragon.getUUID()) != null) {
                                 try {
                                    ledgerR497.rollbackTransfer(transfer);
                                    held.setTag(oldTag);
                                 } catch (RuntimeException var20) {
                                    var22.addSuppressed(var20);
                                 }
                              }

                              LoggerFactory.getLogger("DragonMaid/Recall").error("Horn capture failed; original retained", var22);
                              return InteractionResult.FAIL;
                           }

                           if (transfer != null && ledgerR497.pending(dragon.getUUID()) != null) {
                              try {
                                 ledgerR497.commitTransfer(transfer);
                              } catch (RuntimeException var21) {
                                 var22.addSuppressed(var21);
                              }
                           }

                           LoggerFactory.getLogger("DragonMaid/Recall").error("Horn capture encountered an error; stored snapshot retained", var22);
                           return snapshotWritten ? InteractionResult.SUCCESS : InteractionResult.FAIL;
                        } finally {
                           ledgerR497.release(dragon.getUUID());
                        }

                        return var28;
                     }

                     return InteractionResult.FAIL;
                  }

                  return InteractionResult.FAIL;
               }

               return InteractionResult.FAIL;
            }

            return InteractionResult.FAIL;
         }
      }

      return null;
   }

   public static InteractionResult release(UseOnContext context) {
      ItemStack stack = context.getItemInHand();
      CompoundTag horn = stack.getTag();
      if (horn != null && !horn.getCompound("EntityTag").isEmpty()) {
         EntityType<?> type = EntityType.byString(horn.getString("DragonHornEntityID")).orElse(null);
         if (type != null && supportedType(type)) {
            if (context.getClickedFace() == Direction.UP && (context.getPlayer() == null || !context.getPlayer().isSpectator())) {
               Level world = context.getLevel();
               if (world instanceof ServerLevel) {
                  ServerLevel level = (ServerLevel)world;
                  RecallLedger.Entry entry = null;

                  try {
                     entry = observe(stack, level, context.getClickedPos());
                  } catch (RuntimeException var23) {
                     LoggerFactory.getLogger("DragonMaid/Recall").warn("Horn release is waiting for storage", var23);
                     if (context.getPlayer() != null) {
                        context.getPlayer().displayClientMessage(Component.translatable("message.dragonmaid.recall.horn_storage"), true);
                     }

                     return InteractionResult.FAIL;
                  }

                  if (entry == null) {
                     String message = horn.getCompound("EntityTag").isEmpty() ? "horn_expired" : "horn_unverified";
                     Player var30 = context.getPlayer();
                     if (var30 instanceof ServerPlayer) {
                        ServerPlayer player = (ServerPlayer)var30;
                        if (!horn.getCompound("EntityTag").isEmpty()) {
                           try {
                              if (RecallHornRecovery.request(player, stack)) {
                                 message = "horn_checking";
                              }
                           } catch (RuntimeException var22) {
                              LoggerFactory.getLogger("DragonMaid/Recall").warn("Horn recovery could not start", var22);
                              message = "horn_storage";
                           }
                        }
                     }

                     if (context.getPlayer() != null) {
                        context.getPlayer().displayClientMessage(Component.translatable("message.dragonmaid.recall." + message), true);
                     }

                     return InteractionResult.FAIL;
                  } else if (!level.areEntitiesLoaded((new ChunkPos(context.getClickedPos())).toLong())) {
                     if (context.getPlayer() != null) {
                        context.getPlayer().displayClientMessage(Component.translatable("message.dragonmaid.recall.horn_destination_loading"), true);
                     }

                     return InteractionResult.FAIL;
                  } else {
                     RecallLedger ledger = RecallLedger.get(level);
                     if (!ledger.reserve(entry.dragon())) {
                        return InteractionResult.FAIL;
                     } else {
                        RecallLedger.Transfer transfer = null;
                        EntityDragonBase dragon = null;

                        InteractionResult rollbackFailure;
                        try {
                           Entity created = type.create(level);
                           if (created instanceof EntityDragonBase) {
                              EntityDragonBase loaded = (EntityDragonBase)created;
                              loaded.load(entry.snapshot().copy());
                              loaded.setUUID(entry.dragon());
                              loaded.absMoveTo((double)context.getClickedPos().getX() + 0.5D, (double)(context.getClickedPos().getY() + 1), (double)context.getClickedPos().getZ() + 0.5D, 180.0F + context.getHorizontalDirection().toYRot(), 0.0F);
                              CompoundTag current = new CompoundTag();
                              if (!loaded.save(current)) {
                                 return InteractionResult.FAIL;
                              }

                              transfer = ledger.prepareTransfer(entry.dragon(), RecallLedger.State.WORLD, level.dimension().location().toString(), loaded.blockPosition(), loaded.getUUID(), current);
                              RecallTracking.stamp(loaded, transfer.after());
                              if (!level.addFreshEntity(loaded)) {
                                 throw new IllegalStateException("Dragon release target was not accepted");
                              }

                              ledger.commitTransfer(transfer);
                              clear(stack);
                              return InteractionResult.SUCCESS;
                           }

                           rollbackFailure = InteractionResult.FAIL;
                        } catch (RuntimeException var24) {
                           if (transfer != null && ledger.pending(entry.dragon()) != null) {
                              boolean targetGone = dragon == null || dragon.isRemoved();
                              if (!targetGone) {
                                 try {
                                    dragon.discard();
                                 } catch (RuntimeException var21) {
                                    var24.addSuppressed(var21);
                                 }

                                 targetGone = dragon.isRemoved();
                              }

                              if (targetGone) {
                                 try {
                                    ledger.rollbackTransfer(transfer);
                                 } catch (RuntimeException var20) {
                                    var24.addSuppressed(var20);
                                 }
                              }
                           }

                           LoggerFactory.getLogger("DragonMaid/Recall").error("Horn release failed; escrow retained", var24);
                           return InteractionResult.FAIL;
                        } finally {
                           ledger.release(entry.dragon());
                        }

                        return rollbackFailure;
                     }
                  }
               } else {
                  return InteractionResult.SUCCESS;
               }
            } else {
               return InteractionResult.FAIL;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean supportedType(EntityType<?> type) {
      return type == IafEntities.FIRE_DRAGON.get() || type == IafEntities.ICE_DRAGON.get() || type == IafEntities.LIGHTNING_DRAGON.get();
   }

   static ServerLevel captureSource(ServerLevel level, RecallLedger.Transfer transfer) {
      ResourceLocation id = ResourceLocation.tryParse(transfer.before().dimension());
      return id == null ? null : level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
   }

   static RecallHorn.CaptureRecovery recoverCapture(ServerLevel level, RecallLedger ledger, RecallLedger.Transfer transfer) {
      if (transfer.before().state() == RecallLedger.State.WORLD && transfer.after().state() == RecallLedger.State.HORN) {
         ServerLevel source = captureSource(level, transfer);
         if (source == null) {
            return RecallHorn.CaptureRecovery.WAIT;
         } else {
            for(ServerLevel dimension : level.getServer().getAllLevels()) {
               Entity live = dimension.getEntity(transfer.before().dragon());
               if (live != null && !live.isRemoved()) {
                  if (live instanceof EntityDragonBase && RecallTracking.matches(live, transfer.before())) {
                     ledger.rollbackTransfer(transfer);
                     return RecallHorn.CaptureRecovery.ROLLED_BACK;
                  }

                  return RecallHorn.CaptureRecovery.WAIT;
               }
            }

            return source.areEntitiesLoaded((new ChunkPos(transfer.before().pos())).toLong()) ? RecallHorn.CaptureRecovery.READY : RecallHorn.CaptureRecovery.WAIT;
         }
      } else {
         return RecallHorn.CaptureRecovery.READY;
      }
   }

   public static void inventoryTick(ItemStack stack, Entity carrier) {
      Level failure = carrier.level();
      if (failure instanceof ServerLevel level) {
         if (level.getGameTime() % 20L == 0L && stack.getItem() instanceof ItemDragonHorn && stack.hasTag() && !stack.getTag().getCompound("EntityTag").isEmpty()) {
            try {
               observe(stack, level, carrier.blockPosition());
            } catch (RuntimeException var4) {
               LoggerFactory.getLogger("DragonMaid/Recall").warn("Horn discovery is waiting for storage", var4);
            }
         }
      }

   }

   public static RecallLedger.Entry observe(ItemStack stack, ServerLevel level, BlockPos pos) {
      CompoundTag horn = stack.getTag();
      if (horn == null) {
         return null;
      } else {
         CompoundTag snapshot = horn.getCompound("EntityTag");
         if (!snapshot.isEmpty() && snapshot.hasUUID("Owner") && snapshot.hasUUID("UUID")) {
            String type = horn.getString("DragonHornEntityID");
            EntityType<?> entityType = (EntityType)EntityType.byString(type).orElse(null);
            if (entityType != null && supportedType(entityType)) {
               UUID id = horn.hasUUID("EntityUUID") ? horn.getUUID("EntityUUID") : snapshot.getUUID("UUID");
               RecallLedger ledger = RecallLedger.get(level);
               RecallLedger.Entry entry = ledger.entry(id);
               if (entry == null) {
                  CompoundTag migration = snapshot.copy();
                  migration.putUUID("UUID", id);

                  try {
                     entry = ledger.importHorn(type, migration, level.dimension().location().toString(), pos);
                  } catch (RuntimeException var15) {
                     LoggerFactory.getLogger("DragonMaid/Recall").warn("Legacy horn import is waiting for storage", var15);
                     return null;
                  }

                  if (entry != null) {
                     horn.put("EntityTag", entry.snapshot().copy());
                     writeReceipt(horn, entry);
                  }
               }

               CompoundTag receipt = horn.getCompound("DragonMaidRecall");
               RecallLedger.Transfer outstanding = ledger.pending(id);
               if (outstanding != null && outstanding.before().state() == RecallLedger.State.HORN && outstanding.after().state() == RecallLedger.State.WORLD && matchesReceipt(receipt, outstanding.before())) {
                  return null;
               } else if (entry != null && entry.state() == RecallLedger.State.HORN && ledger.pending(id) == null && matchesReceipt(receipt, entry)) {
                  return entry;
               } else {
                  RecallLedger.Transfer pending = ledger.pending(id);
                  if (entry != null && pending != null && entry.state() == RecallLedger.State.HORN && matchesReceipt(receipt, entry)) {
                     if (ledger.isReserved(id)) {
                        return null;
                     } else {
                        try {
                           RecallHorn.CaptureRecovery recovery = recoverCapture(level, ledger, pending);
                           if (recovery == RecallHorn.CaptureRecovery.WAIT) {
                              return null;
                           } else if (recovery == RecallHorn.CaptureRecovery.ROLLED_BACK) {
                              clear(stack);
                              return null;
                           } else {
                              ledger.commitTransfer(pending);
                              return ledger.entry(id);
                           }
                        } catch (RuntimeException var14) {
                           LoggerFactory.getLogger("DragonMaid/Recall").warn("Horn recovery is waiting for storage", var14);
                           return null;
                        }
                     }
                  } else {
                     clear(stack);
                     return null;
                  }
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   static boolean matchesReceipt(CompoundTag receipt, RecallLedger.Entry entry) {
      return receipt.hasUUID("Dragon") && entry.dragon().equals(receipt.getUUID("Dragon")) && receipt.hasUUID("Token") && entry.token().equals(receipt.getUUID("Token")) && receipt.getLong("Generation") == entry.generation();
   }

   private static void writeReceipt(CompoundTag horn, RecallLedger.Entry entry) {
      CompoundTag receipt = new CompoundTag();
      receipt.putUUID("Dragon", entry.dragon());
      receipt.putLong("Generation", entry.generation());
      receipt.putUUID("Token", entry.token());
      horn.put("DragonMaidRecall", receipt);
   }

   public static void clear(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         tag.remove("DragonHornEntityID");
         tag.remove("EntityTag");
         tag.remove("EntityUUID");
         tag.remove("DragonMaidRecall");
      }

   }

   static enum CaptureRecovery {
      ROLLED_BACK,
      READY,
      WAIT;

      private CaptureRecovery() {
      }
   }
}
