package com.example.dragonmaid.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record BreathFan(Vec3 origin, Vec3 forward, double range, double halfAngle, double speed) {
   public Vec3 right() {
      Vec3 perpendicular = this.forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
      return perpendicular.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : perpendicular.normalize();
   }

   public Vec3 up() {
      return this.right().cross(this.forward).normalize();
   }

   public double width(double distance) {
      return 0.3D + Math.tan(this.halfAngle) * distance;
   }

   public double height(double distance) {
      return 0.25D + this.width(distance) * 0.35D;
   }

   public Vec3 center(double distance) {
      return this.origin.add(this.forward.scale(distance));
   }

   public AABB bounds(double back, double front) {
      return (new AABB(this.center(back), this.center(front))).inflate(this.width(front) + 0.5D);
   }

   public boolean intersects(AABB box, double back, double front) {
      Vec3 delta = box.getCenter().subtract(this.origin);
      double along = delta.dot(this.forward);
      double axialRadius = projectedRadius(box, this.forward);
      if (!(along + axialRadius < back) && !(along - axialRadius > front) && !(along + axialRadius < 0.0D)) {
         double distance = Mth.clamp(along, back, front);
         return Math.abs(delta.dot(this.right())) <= this.width(distance) + projectedRadius(box, this.right()) && Math.abs(delta.dot(this.up())) <= this.height(distance) + projectedRadius(box, this.up());
      } else {
         return false;
      }
   }

   private static double projectedRadius(AABB box, Vec3 axis) {
      return (Math.abs(axis.x) * box.getXsize() + Math.abs(axis.y) * box.getYsize() + Math.abs(axis.z) * box.getZsize()) * 0.5D;
   }
}
