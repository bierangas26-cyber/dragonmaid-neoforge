package com.example.dragonmaid.combat;

import java.util.Arrays;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TailSweepCollision {
   private TailSweepCollision() {
   }

   public static Vec3 contact(Vec3 start, Vec3 end, AABB box, double radius) {
      double[] origin = new double[]{start.x, start.y, start.z};
      double[] delta = new double[]{end.x - start.x, end.y - start.y, end.z - start.z};
      double[] lower = new double[]{box.minX, box.minY, box.minZ};
      double[] upper = new double[]{box.maxX, box.maxY, box.maxZ};
      double[] cuts = new double[8];
      int size = 2;
      cuts[0] = 0.0D;
      cuts[1] = 1.0D;

      for(int axis = 0; axis < 3; ++axis) {
         if (!(Math.abs(delta[axis]) < 1.0E-12D)) {
            double enter = (lower[axis] - origin[axis]) / delta[axis];
            double exit = (upper[axis] - origin[axis]) / delta[axis];
            if (enter > 0.0D && enter < 1.0D) {
               cuts[size++] = enter;
            }

            if (exit > 0.0D && exit < 1.0D) {
               cuts[size++] = exit;
            }
         }
      }

      Arrays.sort(cuts, 0, size);
      double bestDistance = Double.POSITIVE_INFINITY;
      double bestTime = 0.0D;

      for(int interval = 0; interval < size - 1; ++interval) {
         double left = cuts[interval];
         double right = cuts[interval + 1];
         double middle = (left + right) * 0.5D;
         double a = 0.0D;
         double b = 0.0D;

         for(int axis = 0; axis < 3; ++axis) {
            double point = origin[axis] + delta[axis] * middle;
            double boundary;
            if (point < lower[axis]) {
               boundary = lower[axis];
            } else {
               if (!(point > upper[axis])) {
                  continue;
               }

               boundary = upper[axis];
            }

            a += delta[axis] * delta[axis];
            b += delta[axis] * (origin[axis] - boundary);
         }

         double time = a > 1.0E-20D ? clamp(-b / a, left, right) : left;
         double distance = 0.0D;

         for(int axis = 0; axis < 3; ++axis) {
            double point = origin[axis] + delta[axis] * time;
            double difference = point - clamp(point, lower[axis], upper[axis]);
            distance += difference * difference;
         }

         if (distance < bestDistance) {
            bestDistance = distance;
            bestTime = time;
         }
      }

      return Double.isFinite(radius) && !(radius < 0.0D) && !(bestDistance > radius * radius + 1.0E-12D) ? new Vec3(clamp(origin[0] + delta[0] * bestTime, lower[0], upper[0]), clamp(origin[1] + delta[1] * bestTime, lower[1], upper[1]), clamp(origin[2] + delta[2] * bestTime, lower[2], upper[2])) : null;
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }
}
