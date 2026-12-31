package com.example.dragonmaid.combat;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

record RescueArc(float yaw, List<LivingEntity> targets) {
   private static final double HALF = 120.0;

   static RescueArc aim(EntityDragonBase dragon, double radius, UUID attacker, float fallback) {
      ArrayList<RescueArc.Bearing> bearings = new ArrayList<>();
      ArrayList<LivingEntity> hits = new ArrayList<>();

      for (LivingEntity target : com.example.dragonmaid.util.DragonLevels.of(dragon)
         .getEntitiesOfClass(LivingEntity.class, dragon.getBoundingBox().inflate(radius, 2.0, radius), e -> HumanoidTargetGoal.isEnemy(dragon, e))) {
         double dx = target.getX() - dragon.getX();
         double dz = target.getZ() - dragon.getZ();
         if (!(dx * dx + dz * dz > radius * radius) && dragon.hasLineOfSight(target)) {
            if (dx == 0.0 && dz == 0.0) {
               hits.add(target);
            } else {
               bearings.add(new RescueArc.Bearing(target, Math.toDegrees(Math.atan2(-dx, dz))));
            }
         }
      }

      bearings.sort(Comparator.comparingDouble(RescueArc.Bearing::angle));
      int n = bearings.size();
      int primary = -1;

      for (int i = 0; i < n; i++) {
         if (bearings.get(i).target.getUUID().equals(attacker)) {
            primary = i;
         }
      }

      int start = 0;
      int count = 0;
      double bestYaw = (double)fallback;
      double bestTurn = Double.POSITIVE_INFINITY;
      int left = 0;

      for (int right = 0; left < n; left++) {
         double first = bearings.get(left).angle;

         while (right < left + n && angle(bearings, right) - first <= 240.0) {
            right++;
         }

         if ((primary < 0 || (primary < left ? primary + n : primary) < right) && right - left >= count) {
            double last = angle(bearings, right - 1);
            double center = (first + last) / 2.0;
            double slack = Math.max(0.0, 120.0 - (last - first) / 2.0 - 10.0);
            double yaw = center + Mth.clamp(Mth.wrapDegrees((double)fallback - center), -slack, slack);
            double turn = Math.abs(Mth.wrapDegrees(yaw - (double)fallback));
            if (right - left != count || !(turn >= bestTurn)) {
               start = left;
               count = right - left;
               bestYaw = yaw;
               bestTurn = turn;
            }
         }
      }

      for (int ix = start; ix < start + count; ix++) {
         hits.add(bearings.get(ix % n).target);
      }

      return new RescueArc((float)Mth.wrapDegrees(bestYaw), hits);
   }

   private static double angle(List<RescueArc.Bearing> sorted, int index) {
      return sorted.get(index % sorted.size()).angle + (double)(index >= sorted.size() ? 360 : 0);
   }

   private static record Bearing(LivingEntity target, double angle) {
   }
}
