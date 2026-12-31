package com.example.dragonmaid.data;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.advancement.DragonAdvancements;
import com.example.dragonmaid.advancement.HumanoidCompanions;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.registry.tag.IafBlockTags;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonPart;
import com.iafenvoy.iceandfire.entity.EntityMultipartPart;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public final class DragonForms {
   public static final float SEATED_MODEL_DROP = 0.52F;

   private DragonForms() {
   }

   public static boolean isHumanoid(Entity entity) {
      if (entity instanceof DragonState state) {
         if (state.dragonmaid$isHumanoid()) {
            return true;
         }
      }

      return false;
   }

   public static DragonState state(EntityDragonBase dragon) {
      return (DragonState)dragon;
   }

   public static Entity multipartParent(EntityMultipartPart part) {
      Entity parent = part.getParent();
      if (parent == null && part.level().isClientSide()) {
         UUID uuid = part.getParentId();
         if (uuid == null) {
            return null;
         } else {
            Iterator var3 = part.level().getEntitiesOfClass(EntityDragonBase.class, part.getBoundingBox().inflate(64.0D), (dragon) -> dragon.getUUID().equals(uuid)).iterator();
            return var3.hasNext() ? (EntityDragonBase)var3.next() : null;
         }
      } else {
         return parent;
      }
   }

   public static boolean withinManagementReach(EntityDragonBase dragon, Player player) {
      if (player.getVehicle() == dragon && dragon.getControllingPassenger() == player) {
         return true;
      } else if (dragon.distanceToSqr(player) < 64.0D) {
         return true;
      } else if (!isHumanoid(dragon) && dragon.getDragonStage() >= 3) {
         UUID uuid = dragon.getUUID();
         return !com.example.dragonmaid.util.DragonLevels.of(dragon).getEntitiesOfClass(EntityDragonPart.class, player.getBoundingBox().inflate(8.0D), (part) -> !part.isRemoved() && part.distanceToSqr(player) < 64.0D && uuid.equals(part.getParentId())).isEmpty();
      } else {
         return false;
      }
   }

   public static boolean canManage(EntityDragonBase dragon, Player player) {
      return hasManagementPermission(dragon, player) && withinManagementReach(dragon, player);
   }

   public static EntityDragonBase managedMount(Player player) {
      if (player != null) {
         Entity var2 = player.getVehicle();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            if (dragon.getControllingPassenger() == player && hasManagementPermission(dragon, player)) {
               return dragon;
            }
         }
      }

      return null;
   }

   static boolean hasManagementPermission(EntityDragonBase dragon, Player player) {
      return player != null && player.isAlive() && !player.isSpectator() && dragon != null && dragon.isAlive() && !dragon.isModelDead() && !dragon.isRemoved() && com.example.dragonmaid.util.DragonLevels.of(dragon) == player.level() && dragon.isTame() && dragon.isOwnedBy(player);
   }

   public static boolean unlocked(EntityDragonBase dragon) {
      return dragon.isTame() && dragon.hasCustomName() && dragon.getDragonStage() >= 3 && state(dragon).dragonmaid$getKnowledge() >= 300;
   }

   public static float height(EntityDragonBase dragon) {
      return height(dragon, MiniatureForm.isSmall(dragon));
   }

   private static float height(EntityDragonBase dragon, boolean small) {
      float days = small ? 50.0F : (float)dragon.getAgeInDays();
      boolean male = dragon.isMale();
      float stageFour = male ? 2.0F : 1.85F;
      return days <= 75.0F ? Mth.lerp(Mth.clamp((days - 50.0F) / 25.0F, 0.0F, 1.0F), male ? 1.75F : 1.6F, stageFour) : Mth.lerp(Mth.clamp((days - 75.0F) / 50.0F, 0.0F, 1.0F), stageFour, male ? 2.5F : 2.3F);
   }

   public static EntityDimensions humanoidDimensions(EntityDragonBase dragon) {
      return humanoidDimensions(dragon, dragon.getPose());
   }

   public static boolean isSeated(EntityDragonBase dragon) {
      return dragon.isOrderedToSit() && !dragon.isPassenger() && !dragon.isVehicle() && !dragon.isSleeping() && !dragon.isModelDead();
   }

   public static float modelScale(EntityDragonBase dragon) {
      return height(dragon) / 2.0F;
   }

   public static EntityDimensions humanoidDimensions(EntityDragonBase dragon, Pose pose) {
      return humanoidDimensions(dragon, pose, MiniatureForm.isSmall(dragon));
   }

   public static EntityDimensions humanoidDimensions(EntityDragonBase dragon, Pose pose, boolean small) {
      float standing = height(dragon, small);
      float actual = isSeated(dragon) ? standing - 0.52F * (standing / 2.0F) : (pose == Pose.CROUCHING ? standing * 0.85F : standing);
      return EntityDimensions.scalable(0.6F * standing / 1.8F, actual);
   }

   public static EntityDimensions dragonDimensions(EntityDragonBase dragon) {
      return dragon.getType().getDimensions().scale(Math.min(MiniatureForm.visualSize(dragon) * 0.35F, 7.0F));
   }

   public static boolean containedInLoadedWorld(EntityDragonBase dragon, AABB bounds) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(dragon);
      WorldBorder border = level.getWorldBorder();
      return bounds.minY >= (double)level.getMinBuildHeight() && bounds.maxY <= (double)level.getMaxBuildHeight() && bounds.minX >= border.getMinX() && bounds.maxX <= border.getMaxX() && bounds.minZ >= border.getMinZ() && bounds.maxZ <= border.getMaxZ() && level.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ), BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ));
   }

   public static boolean canExpandToDragon(EntityDragonBase dragon, AABB bounds) {
      if (containedInLoadedWorld(dragon, bounds) && com.example.dragonmaid.util.DragonLevels.of(dragon).getEntityCollisions(dragon, bounds).isEmpty()) {
         BlockCollisions<BlockPos> collisions = new BlockCollisions<BlockPos>(com.example.dragonmaid.util.DragonLevels.of(dragon), dragon, bounds, false, (posx, shape) -> posx.immutable());
         if (!collisions.hasNext()) {
            return true;
         } else if (dragon.getDragonStage() >= 3 && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(com.example.dragonmaid.util.DragonLevels.of(dragon), dragon)) {
            while(collisions.hasNext()) {
               BlockPos pos = (BlockPos)collisions.next();
               if (!state(dragon).dragonmaid$canBreakBlock(pos, com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockState(pos))) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean clearIntersectingTrees(EntityDragonBase dragon, AABB bounds) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(dragon);
      List<BlockPos> trees = new ArrayList();
      List<BlockPos> allBlocks = new ArrayList();
      BlockCollisions<BlockPos> collisions = new BlockCollisions<BlockPos>(level, dragon, bounds, false, (posx, shape) -> posx.immutable());

      while(collisions.hasNext()) {
         BlockPos pos = (BlockPos)collisions.next();
         BlockState block = level.getBlockState(pos);
         if (!allBlocks.contains(pos)) {
            allBlocks.add(pos);
         }

         if ((block.is(BlockTags.LOGS) || block.is(BlockTags.LEAVES)) && !trees.contains(pos)) {
            trees.add(pos);
         }
      }

      if (trees.isEmpty()) {
         return true;
      } else if (!level.isClientSide && dragon.getDragonStage() >= 3 && !dragon.isSleeping() && DragonUtils.canGrief(dragon) && ForgeEventFactory.getMobGriefingEvent(level, dragon)) {
         for(BlockPos pos : allBlocks) {
            BlockState block = level.getBlockState(pos);
            if (!state(dragon).dragonmaid$canBreakBlock(pos, block) || !ForgeEventFactory.onEntityDestroyBlock(dragon, pos, block)) {
               return false;
            }
         }

         for(BlockPos pos : trees) {
            BlockState block = level.getBlockState(pos);
            if (block.is(BlockTags.LOGS) || block.is(BlockTags.LEAVES)) {
               if (!state(dragon).dragonmaid$canBreakBlock(pos, block)) {
                  return false;
               }

               boolean drops = !block.is(IafBlockTags.DRAGON_BLOCK_BREAK_NO_DROPS) && (double)dragon.getRandom().nextFloat() <= IafCommonConfig.INSTANCE.dragon.blockBreakingDropChance.getValue();
               if (!level.destroyBlock(pos, drops, dragon)) {
                  return false;
               }
            }
         }

         return canExpandToDragon(dragon, bounds);
      } else {
         return false;
      }
   }

   private static Vec3 nearbyDragonPosition(EntityDragonBase dragon, EntityDimensions dimensions) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(dragon);
      Vec3 origin = dragon.position();

      for(int distanceSquared = 1; distanceSquared <= 16; ++distanceSquared) {
         for(int dx = -4; dx <= 4; ++dx) {
            for(int dz = -4; dz <= 4; ++dz) {
               if (dx * dx + dz * dz == distanceSquared) {
                  Vec3 destination = origin.add((double)dx, 0.0D, (double)dz);
                  AABB bounds = dimensions.makeBoundingBox(destination).deflate(0.01D);
                  AABB path = dragon.getBoundingBox().expandTowards((double)dx, 0.0D, (double)dz).deflate(0.01D);
                  if (containedInLoadedWorld(dragon, bounds) && containedInLoadedWorld(dragon, path)) {
                     BlockPos groundPos = BlockPos.containing(destination.x, destination.y - 0.01D, destination.z);
                     BlockState ground = level.getBlockState(groundPos);
                     if (!ground.is(BlockTags.LEAVES) && !ground.is(BlockTags.LOGS) && ground.isFaceSturdy(level, groundPos, Direction.UP) && level.noCollision(dragon, path) && level.noCollision(dragon, bounds)) {
                        return destination;
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public static boolean toggle(EntityDragonBase dragon, Player player) {
      if (!canManage(dragon, player)) {
         return false;
      } else {
         boolean human = isHumanoid(dragon);
         if (!human && !unlocked(dragon)) {
            player.displayClientMessage(Component.translatable("message.dragonmaid.locked"), true);
            return false;
         } else if (dragon.onGround() && !dragon.isPassenger() && !dragon.isVehicle()) {
            EntityDimensions next = human ? dragonDimensions(dragon) : humanoidDimensions(dragon);
            AABB bounds = next.makeBoundingBox(dragon.position()).deflate(0.01D);
            Vec3 destination = dragon.position();
            if (human && (!canExpandToDragon(dragon, bounds) || !clearIntersectingTrees(dragon, bounds))) {
               destination = nearbyDragonPosition(dragon, next);
            }

            if (destination == null || !human && !com.example.dragonmaid.util.DragonLevels.of(dragon).noCollision(dragon, bounds)) {
               player.displayClientMessage(Component.translatable(human ? "message.dragonmaid.dragon_form_blocked" : "message.dragonmaid.no_space"), true);
               return false;
            } else {
               if (human && !destination.equals(dragon.position())) {
                  dragon.getNavigation().stop();
                  dragon.setPos(destination);
               }

               state(dragon).dragonmaid$setHumanoid(!human);
               dragon.setDeltaMovement(Vec3.ZERO);
               FormChangeEffects.emit(dragon);
               if (!human && player instanceof ServerPlayer) {
                  ServerPlayer serverPlayer = (ServerPlayer)player;
                  DragonAdvancements.award(serverPlayer, DragonAdvancements.CLOSER_COMPANION);
                  HumanoidCompanions.check(serverPlayer);
               }

               player.displayClientMessage(Component.translatable(human ? "message.dragonmaid.dragon_form" : "message.dragonmaid.human_form"), true);
               return true;
            }
         } else {
            player.displayClientMessage(Component.translatable("message.dragonmaid.ground_required"), true);
            return false;
         }
      }
   }
}
