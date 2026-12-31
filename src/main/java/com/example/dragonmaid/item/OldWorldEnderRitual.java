package com.example.dragonmaid.item;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.compat.StackNbt;
import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.network.OldWorldEnderActivation;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonPartEntity;
import com.iafenvoy.iceandfire.entity.StoneStatueEntity;
import java.util.Comparator;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.WeakHashMap;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.neoforged.neoforge.event.level.LevelEvent.Unload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class OldWorldEnderRitual {
   static final double REQUIRED_CURSED_FRACTION = 0.995;
   private static final Identifier STONE = Identifier.fromNamespaceAndPath("enigmaticlegacyplus", "cursed_stone");
   private static final int THUNDER_DURATION = 2400;
   private static final int RING_BOLTS = 6;
   private static final int OUTER_RING_BOLTS = 16;
   private static final int OUTER_RING_DELAY = 7;
   private static final int OUTER_RING_SPACING = 8;
   private static final double OUTER_RING_MIN_RADIUS = 44.0;
   private static final double OUTER_RING_MAX_RADIUS = 48.0;
   private static final Map<ServerLevel, PriorityQueue<OldWorldEnderRitual.OuterStrike>> OUTER_STRIKES = new WeakHashMap<>();
   private static final String MESSAGE = "message.dragonmaid.old_world_ender_seal.";

   private OldWorldEnderRitual() {
   }

   @SubscribeEvent
   public static void hit(EntityInteractSpecific event) {
      handle(event, event.getTarget(), event.getTarget().position().add(event.getLocalPos()));
   }

   @SubscribeEvent
   public static void interact(EntityInteract event) {
      handle(event, event.getTarget(), event.getTarget().getBoundingBox().getCenter());
   }

   private static void handle(PlayerInteractEvent event, Entity selected, Vec3 effectAt) {
      Player player = event.getEntity();
      if (OldWorldEnderCompat.available()
         && event.getHand() == InteractionHand.MAIN_HAND
         && !player.isSpectator()
         && !player.isSecondaryUseActive()
         && player.getMainHandItem().is((Item)ModItems.LIVING_MEMORY_SEAL.get())) {
         Entity target = selected instanceof DragonPartEntity part ? part.getParent() : selected;
         if (target instanceof DragonBaseEntity || target instanceof StoneStatueEntity) {
            ItemStack offering = player.getOffhandItem();
            boolean hasStone = !offering.isEmpty() && STONE.equals(BuiltInRegistries.ITEM.getKey(offering.getItem()));
            if (hasStone || target instanceof DragonBaseEntity dragon && dragon.isModelDead()) {
               consume(event, InteractionResult.SUCCESS);
               if (!(player instanceof ServerPlayer serverPlayer)) {
                  return;
               }

               if (!(target instanceof DragonBaseEntity dragonx) || !validRemains(dragonx)) {
                  player.sendOverlayMessage(Component.translatable("message.dragonmaid.old_world_ender_seal.remains"));
                  return;
               }

               if (!hasStone) {
                  player.sendOverlayMessage(Component.translatable("message.dragonmaid.old_world_ender_seal.stone"));
               } else if (!OldWorldEnderCompat.wearsCursedRing(player)) {
                  player.sendOverlayMessage(Component.translatable("message.dragonmaid.old_world_ender_seal.ring"));
               } else if (!(OldWorldEnderCompat.sufferingFraction(player) >= 0.995)) {
                  player.sendOverlayMessage(Component.translatable("message.dragonmaid.old_world_ender_seal.time"));
               } else {
                  Vec3 safePoint = selected.getBoundingBox().inflate(0.5).contains(effectAt) ? effectAt : selected.getBoundingBox().getCenter();
                  convert(serverPlayer, dragonx, safePoint, offering);
               }
            }
         }
      }
   }

   private static void consume(PlayerInteractEvent event, InteractionResult result) {
      if (event instanceof EntityInteractSpecific specific) {
         specific.setCanceled(true);
         specific.setCancellationResult(result);
      } else if (event instanceof EntityInteract interact) {
         interact.setCanceled(true);
         interact.setCancellationResult(result);
      }
   }

   private static boolean validRemains(DragonBaseEntity dragon) {
      return !dragon.isRemoved()
         && dragon.isModelDead()
         && !HumanoidLife.isInjured(dragon)
         && dragon.getDragonStage() == 5
         && !dragon.isTame()
         && WorldData.ownerId(dragon) == null;
   }

   private static void convert(ServerPlayer player, DragonBaseEntity remains, Vec3 effectAt, ItemStack offering) {
      ItemStack result = new ItemStack((ItemLike)ModItems.OLD_WORLD_ENDER_SEAL.get());
      CompoundTag original = StackNbt.getTag(player.getMainHandItem());
      if (original != null) {
         StackNbt.setTag(result, original.copy());
      }

      offering.shrink(1);
      player.setItemInHand(InteractionHand.MAIN_HAND, result);
      ServerLevel level = player.level();
      if (level.dimension() == Level.OVERWORLD) {
         level.getServer().setWeatherParameters(0, 2400, true, true);
      }

      for (int i = 0; i < 6; i++) {
         double angle = ((double)i + level.getRandom().nextDouble()) * 2.0 * Math.PI / 6.0;
         double radius = 6.0 + level.getRandom().nextDouble() * 4.0;
         BlockPos ground = BlockPos.containing(remains.getX() + radius * Math.cos(angle), remains.getY(), remains.getZ() + radius * Math.sin(angle));
         if (level.hasChunkAt(ground)) {
            BlockPos surface = level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, ground);
            if (Math.abs((double)surface.getY() - remains.getY()) <= 6.0) {
               ground = surface;
            }

            strike(level, Vec3.atBottomCenterOf(ground));
         }
      }

      strike(level, player.position());
      scheduleOuterRing(level, player.position());
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, effectAt.x, effectAt.y, effectAt.z, 30, 0.4, 0.55, 0.4, 0.08);
      level.playSound(null, effectAt.x, effectAt.y, effectAt.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
      OldWorldEnderActivation.send(player, result);
   }

   private static void scheduleOuterRing(ServerLevel level, Vec3 origin) {
      BlockPos[] targets = new BlockPos[16];
      double phase = level.getRandom().nextDouble() * 2.0 * Math.PI;

      for (int i = 0; i < targets.length; i++) {
         double angle = phase + ((double)i + level.getRandom().nextDouble()) * 2.0 * Math.PI / (double)targets.length;
         double radius = 44.0 + level.getRandom().nextDouble() * 4.0;
         targets[i] = BlockPos.containing(origin.x + radius * Math.cos(angle), origin.y, origin.z + radius * Math.sin(angle));
      }

      PriorityQueue<OldWorldEnderRitual.OuterStrike> queue = OUTER_STRIKES.computeIfAbsent(
         level, ignored -> new PriorityQueue<>(Comparator.comparingLong(OldWorldEnderRitual.OuterStrike::tick))
      );
      long slot = level.getGameTime() + 7L;

      for (BlockPos column : Util.shuffledCopy(targets, level.getRandom())) {
         queue.add(new OldWorldEnderRitual.OuterStrike(slot + (long)level.getRandom().nextInt(8), column));
         slot += 8L;
      }
   }

   @SubscribeEvent
   public static void tickOuterRing(LevelTickEvent.Post event) {
      if (event.getLevel() instanceof ServerLevel level) {
         PriorityQueue<OldWorldEnderRitual.OuterStrike> queue = OUTER_STRIKES.get(level);
         if (queue != null) {
            while (!queue.isEmpty() && queue.peek().tick() <= level.getGameTime()) {
               BlockPos column = queue.remove().column();
               if (level.hasChunkAt(column) && level.getWorldBorder().isWithinBounds(column)) {
                  BlockPos ground = level.dimensionType().hasCeiling() ? column : level.getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, column);
                  OldWorldEnderRitual.OuterLightning bolt = new OldWorldEnderRitual.OuterLightning(level);
                  bolt.snapTo(Vec3.atBottomCenterOf(ground));
                  level.addFreshEntity(bolt);
               }
            }

            if (queue.isEmpty()) {
               OUTER_STRIKES.remove(level);
            }
         }
      }
   }

   @SubscribeEvent
   public static void clearOuterRing(Unload event) {
      if (event.getLevel() instanceof ServerLevel level) {
         OUTER_STRIKES.remove(level);
      }
   }

   private static void strike(ServerLevel level, Vec3 pos) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
      if (bolt != null) {
         bolt.snapTo(pos);
         level.addFreshEntity(bolt);
      }
   }

   private static final class OuterLightning extends LightningBolt {
      OuterLightning(ServerLevel level) {
         super(EntityType.LIGHTNING_BOLT, level);
         this.setVisualOnly(true);
      }

      public void tick() {
         if (this.tickCount >= 40) {
            this.discard();
         }
      }
   }

   private static record OuterStrike(long tick, BlockPos column) {
   }
}
