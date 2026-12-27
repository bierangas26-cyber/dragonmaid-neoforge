package com.example.dragonmaid.petrification;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.world.DragonPosWorldData;
import com.mojang.logging.LogUtils;
import java.util.Iterator;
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
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

public final class BasicDragonPetrification {
   public static final String MARKER = "DragonMaidPetrification";
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Map<EntityStoneStatue, BasicDragonPetrification.Pending> PENDING = new WeakHashMap();
   private static final ThreadLocal<EntityDragonBase> RESTORING = new ThreadLocal();

   private BasicDragonPetrification() {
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

         PENDING.put(statue, new BasicDragonPetrification.Pending(dragon, token, snapshot));
         return statue;
      } else {
         return statue;
      }
   }

   public static boolean addStatue(Level world, Entity entity) {
      BasicDragonPetrification.Pending var10000;
      if (entity instanceof EntityStoneStatue statue) {
         var10000 = (BasicDragonPetrification.Pending)PENDING.remove(statue);
      } else {
         var10000 = null;
      }

      BasicDragonPetrification.Pending pending = var10000;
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
                  boolean committed = false;

                  boolean ex;
                  try {
                     if (level.addFreshEntity(entity) && !entity.isRemoved()) {
                        ledger.capture(new PetrificationLedger.Entry(dragon.getUUID(), pending.token(), ForgeRegistries.ENTITY_TYPES.getKey(dragon.getType()).toString(), pending.snapshot().copy(), true));
                        dragon.ejectPassengers();
                        dragon.stopRiding();
                        dragon.remove(RemovalReason.DISCARDED);
                        committed = true;
                        DragonPosWorldData.get(level).removeDragon(dragon.getUUID());
                        return true;
                     }

                     ex = false;
                  } catch (RuntimeException var13) {
                     if (!committed && !dragon.isRemoved()) {
                        ledger.rollbackCapture(dragon.getUUID(), previous);
                        if (!entity.isRemoved()) {
                           entity.discard();
                        }

                        LOGGER.error("Could not petrify dragon {}; preserving the original", dragon.getUUID(), var13);
                        return false;
                     }

                     LOGGER.warn("Dragon {} transferred, but statue cleanup failed", dragon.getUUID(), var13);
                     return true;
                  } finally {
                     ledger.release(dragon.getUUID());
                  }

                  return ex;
               }

               return false;
            }
         }

         return false;
      }
   }

   public static void preventDuplicateDragon(EntityJoinLevelEvent event) {
      Level var3 = event.getLevel();
      if (var3 instanceof ServerLevel level) {
         Entity var4 = event.getEntity();
         if (var4 instanceof EntityDragonBase dragon) {
            if (RESTORING.get() != dragon) {
               if (PetrificationLedger.get(level).active(dragon.getUUID())) {
                  event.setCanceled(true);
               }

               return;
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
               CompoundTag markerR872 = statue.getTrappedTag().getCompound("DragonMaidPetrification");
               if (!statue.getTrappedTag().contains("DragonMaidPetrification", 10)) {
                  return fail(player, statue.getTrappedEntityType() != IafEntities.FIRE_DRAGON.get() && statue.getTrappedEntityType() != IafEntities.ICE_DRAGON.get() && statue.getTrappedEntityType() != IafEntities.LIGHTNING_DRAGON.get() ? "unsupported" : "legacy");
               }

               if (markerR872.hasUUID("Dragon") && markerR872.hasUUID("Token")) {
                  UUID id = markerR872.getUUID("Dragon");
                  PetrificationLedger ledger = PetrificationLedger.get(level);
                  PetrificationLedger.Entry entry = ledger.entry(id);
                  if (entry != null && entry.active() && entry.token().equals(markerR872.getUUID("Token"))) {
                     if (!ledger.reserve(id)) {
                        return fail(player, "blocked");
                     }

                     EntityDragonBase restored = null;
                     boolean committed = false;

                     InteractionResult dragon;
                     try {
                        Iterator ex = level.getServer().getAllLevels().iterator();

                        ServerLevel dimension;
                        do {
                           if (!ex.hasNext()) {
                              EntityType<?> type = (EntityType)EntityType.byString(entry.type()).orElse(null);
                              Entity created = type == null ? null : type.create(level);
                              if (created instanceof EntityDragonBase) {
                                 EntityDragonBase dragonR895 = (EntityDragonBase)created;
                                 restored = dragonR895;
                                 dragonR895.load(entry.snapshot().copy());
                                 if (id.equals(dragonR895.getUUID()) && protects(dragonR895)) {
                                    dragonR895.moveTo(statue.getX(), statue.getY(), statue.getZ(), statue.getYRot(), 0.0F);
                                    dragonR895.yBodyRot = dragonR895.yBodyRotO = dragonR895.yHeadRot = dragonR895.yHeadRotO = statue.getYRot();
                                    dragonR895.setDeltaMovement(Vec3.ZERO);
                                    dragonR895.fallDistance = 0.0F;
                                    dragonR895.refreshDimensions();
                                    if (!clearSpace(level, dragonR895, dragonR895.getBoundingBox())) {
                                       return fail(player, "blocked");
                                    }

                                    RESTORING.set(dragonR895);

                                    boolean added;
                                    try {
                                       added = level.addFreshEntity(dragonR895);
                                    } finally {
                                       RESTORING.remove();
                                    }

                                    if (added && !dragonR895.isRemoved()) {
                                       ledger.complete(entry);
                                       committed = true;
                                       if (!player.getAbilities().instabuild) {
                                          player.getItemInHand(hand).shrink(1);
                                       }

                                       statue.discard();
                                       notifyRestored(player, dragonR895);
                                       DragonPosWorldData.get(level).addDragon(id, dragonR895.blockPosition());
                                       level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dragonR895.getX(), dragonR895.getY() + 0.7D, dragonR895.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.0D);
                                       level.playSound((Player)null, dragonR895.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
                                       player.displayClientMessage(Component.translatable("message.dragonmaid.petrification.success"), true);
                                       return InteractionResult.CONSUME;
                                    }

                                    return fail(player, "blocked");
                                 }

                                 return fail(player, "corrupt");
                              }

                              return fail(player, "corrupt");
                           }

                           dimension = (ServerLevel)ex.next();
                        } while(dimension.getEntity(id) == null);

                        dragon = fail(player, "blocked");
                     } catch (RuntimeException var23) {
                        if (committed) {
                           if (!statue.isRemoved()) {
                              statue.discard();
                           }

                           LOGGER.warn("Dragon {} restored; a post-restoration notification or cleanup failed", id, var23);
                           return InteractionResult.CONSUME;
                        }

                        LOGGER.error("Could not restore petrified dragon {}", id, var23);
                        return fail(player, "corrupt");
                     } finally {
                        RESTORING.remove();
                        if (!committed && restored != null && level.getEntity(id) == restored) {
                           restored.discard();
                        }

                        if (!committed && !ledger.active(id)) {
                           ledger.capture(entry);
                        }

                        if (restored != null && level.getEntity(id) != restored) {
                           restored.removeParts();
                        }

                        ledger.release(id);
                     }

                     return dragon;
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
      if (player != null && !player.isSpectator() && context.getClickedFace() == Direction.UP) {
         if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
         } else {
            Level stack = context.getLevel();
            if (stack instanceof ServerLevel) {
               ServerLevel level = (ServerLevel)stack;
               ItemStack stackR696 = context.getItemInHand();
               if (!stackR696.isEmpty() && player.getItemInHand(context.getHand()) == stackR696) {
                  CompoundTag nbt = stackR696.getOrCreateTag().getCompound("IAFStoneStatueNBT");
                  CompoundTag marker = nbt.getCompound("StatueEntityTag").getCompound("DragonMaidPetrification");
                  if (marker.hasUUID("Dragon") && marker.hasUUID("Token")) {
                     PetrificationLedger.Entry entry = PetrificationLedger.get(level).entry(marker.getUUID("Dragon"));
                     if (entry != null && entry.active() && entry.token().equals(marker.getUUID("Token"))) {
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
                           if (clearSpace(level, statue, box) && level.addFreshEntity(statue) && !statue.isRemoved()) {
                              consumePlacedStatue(player, context.getHand(), stackR696);
                              return InteractionResult.CONSUME;
                           } else {
                              return fail(player, "blocked");
                           }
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
            } else {
               return InteractionResult.FAIL;
            }
         }
      } else {
         return InteractionResult.FAIL;
      }
   }

   public static void consumePlacedStatue(Player player, InteractionHand hand, ItemStack original) {
      ItemStack remainder = original.copy();
      remainder.shrink(1);
      player.setItemInHand(hand, remainder);
      player.getInventory().setChanged();
   }

   public static void serverStopped(ServerStoppedEvent event) {
      PENDING.entrySet().removeIf((e) -> {
         Level patt13856$temp = com.example.dragonmaid.util.DragonLevels.of(((BasicDragonPetrification.Pending)e.getValue()).dragon());
         if (patt13856$temp instanceof ServerLevel level) {
            if (level.getServer() == event.getServer()) {
               return true;
            }
         }

         return false;
      });
      RESTORING.remove();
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
