package com.example.dragonmaid.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.fml.ModList;

public final class HumanoidWallOcclusion {
   private static final boolean SHADERS = ModList.get().isLoaded("oculus") || ModList.get().isLoaded("iris");

   private HumanoidWallOcclusion() {
   }

   public static boolean hidden(AABB bounds, double x, double y, double z) {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      Camera camera = minecraft.gameRenderer.getMainCamera();
      Vec3 eye = camera.getPosition();
      if (level != null && camera.isInitialized() && camera.getEntity() != null && !(eye.distanceToSqr(x, y, z) > 1.0E-6D) && !bounds.contains(eye) && !inShadowPass()) {
         Vec3 center = bounds.getCenter();
         double distance = eye.distanceToSqr(center);
         if (!(distance < 36.0D) && !(distance > 2304.0D)) {
            BlockHitResult hit = level.clip(new ClipContext(eye, center, Block.VISUAL, Fluid.NONE, camera.getEntity()));
            if (hit.getType() == Type.BLOCK && !hit.isInside()) {
               BlockPos pos = hit.getBlockPos();
               Direction.Axis axis = hit.getDirection().getAxis();
               Direction.Axis u = axis == Axis.X ? Axis.Y : Axis.X;
               Direction.Axis v = axis == Axis.Z ? Axis.Y : Axis.Z;
               int slice = pos.get(axis);
               double plane = (double)slice + 0.5D;
               double eyeA = eye.get(axis);
               double eyeU = eye.get(u);
               double eyeV = eye.get(v);
               double minA = bounds.min(axis);
               double maxA = bounds.max(axis);
               if (eyeA < plane && plane < minA || eyeA > plane && plane > maxA) {
                  double t0 = (plane - eyeA) / (minA - eyeA);
                  double t1 = (plane - eyeA) / (maxA - eyeA);
                  double tMin = Math.min(t0, t1);
                  double tMax = Math.max(t0, t1);
                  int minU = lower(eyeU, bounds.min(u), tMin, tMax);
                  int maxU = upper(eyeU, bounds.max(u), tMin, tMax);
                  int minV = lower(eyeV, bounds.min(v), tMin, tMax);
                  int maxV = upper(eyeV, bounds.max(v), tMin, tMax);
                  if (((long)(maxU - minU) + 1L) * ((long)(maxV - minV) + 1L) > 64L) {
                     return false;
                  } else {
                     BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();

                     for(int col = minU; col <= maxU; ++col) {
                        for(int row = minV; row <= maxV; ++row) {
                           block.set(axis == Axis.X ? slice : col, axis == Axis.Y ? slice : (axis == Axis.X ? col : row), axis == Axis.Z ? slice : row);
                           if (!level.hasChunkAt(block)) {
                              return false;
                           }

                           BlockState state = level.getBlockState(block);
                           if (state.getRenderShape() != RenderShape.MODEL || state.hasBlockEntity() || state.getLightBlock(level, block) != level.getMaxLightLevel() || !state.isSolidRender(level, block) || !state.isCollisionShapeFullBlock(level, block)) {
                              return false;
                           }
                        }
                     }

                     return true;
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int lower(double eye, double edge, double tMin, double tMax) {
      return Mth.floor(eye + (edge - eye) * (edge < eye ? tMax : tMin) - 1.0E-4D);
   }

   private static int upper(double eye, double edge, double tMin, double tMax) {
      return Mth.floor(eye + (edge - eye) * (edge < eye ? tMin : tMax) + 1.0E-4D);
   }

   private static boolean inShadowPass() {
      // [PORT-DEGRADE] Forge 1.20.1 没有 IrisApi 编译期 API：加载光影栈时无法区分 shadow pass，
      // 保守地一律按 shadow pass 处理（hidden() 返回 false），即默认关闭遮挡剔除。
      return SHADERS;
   }
}
