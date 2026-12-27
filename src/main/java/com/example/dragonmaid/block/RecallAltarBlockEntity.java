package com.example.dragonmaid.block;

import com.example.dragonmaid.recall.RecallContent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RecallAltarBlockEntity extends BlockEntity {
   private static final float GEM_HOVER_HEIGHT = 1.0F;
   private final AABB renderBounds;
   private int time;
   private float previousYaw;
   private float yaw;
   private float targetYaw;

   public RecallAltarBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)RecallContent.ALTAR_ENTITY.get(), pos, state);
      this.renderBounds = (new AABB(pos, pos.offset(1, 1, 1))).expandTowards(0.0D, 0.25D, 0.0D);
   }

   public AABB getRenderBoundingBox() {
      return this.renderBounds;
   }

   void animate(Level level) {
      Vec3 center = this.getBlockPos().getCenter();
      Player player = level.getNearestPlayer(center.x, center.y, center.z, 3.0D, false);
      this.previousYaw = this.yaw;
      this.targetYaw = player == null ? wrapRadians(this.targetYaw + 0.02F) : (float)Mth.atan2(player.getZ() - center.z, player.getX() - center.x);
      this.yaw = wrapRadians(this.yaw + wrapRadians(this.targetYaw - this.yaw) * 0.4F);
      ++this.time;
   }

   public float gemYaw(float partialTick) {
      return this.previousYaw + wrapRadians(this.yaw - this.previousYaw) * partialTick;
   }

   public float gemHeight(float partialTick) {
      return 1.0F + Mth.sin(((float)this.time + partialTick) * 0.1F) * 0.01F;
   }

   private static float wrapRadians(float angle) {
      if (angle >= (float)Math.PI) {
         return angle - ((float)Math.PI * 2F);
      } else {
         return angle < -(float)Math.PI ? angle + ((float)Math.PI * 2F) : angle;
      }
   }
}
