package com.example.dragonmaid.combat;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

record WaterfowlLeap(Vec3 velocity, int flightTicks, double gravity) {
   static final double STANDOFF = 2.4D;
   static final double MAX_DISTANCE = 12.0D;
   private static final double HORIZONTAL_DRAG = (double)0.91F;
   private static final double VERTICAL_DRAG = (double)0.98F;
   private static final int MAX_LOW_ARC_TICKS = 17;
   private static final double MAX_LAUNCH_SPEED = 1.28D;
   private static final double MAX_JUMP_HEIGHT = 2.8D;

   static WaterfowlLeap toward(EntityDragonBase dragon, LivingEntity enemy) {
      Vec3 offset = enemy.position().subtract(dragon.position());
      Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
      double distance = horizontal.length();
      double travel = Math.max(0.0D, distance - 2.4D);
      if (!dragon.isNoGravity() && !dragon.hasEffect(MobEffects.SLOW_FALLING) && !dragon.hasEffect(MobEffects.LEVITATION)) {
         double gravity = dragon.getAttributeValue((Attribute)ForgeMod.ENTITY_GRAVITY.get());
         Vec3 heading = horizontal.normalize();
         int preferredTicks = (int)Math.round(Mth.lerp(Mth.clamp(travel / 9.6D, 0.0D, 1.0D), 14.0D, 17.0D));
         double gravityFactor = (double)0.98F * gravity / (double)0.01999998F;
         double maxLift = Double.POSITIVE_INFINITY;

         for(int tick = 1; tick <= 17; ++tick) {
            double sum = dragSum((double)0.98F, tick);
            maxLift = Math.min(maxLift, (2.8D + gravityFactor * ((double)tick - sum)) / sum);
         }

         for(int ticks = preferredTicks; ticks >= 14; --ticks) {
            double verticalSum = dragSum((double)0.98F, ticks);
            double lift = Math.min(maxLift, (gravityFactor * ((double)ticks - verticalSum) - 0.01D) / verticalSum);
            double previousSum = dragSum((double)0.98F, ticks - 1);
            double forward = travel / dragSum((double)0.91F, ticks);
            if (lift > 0.0D && lift * previousSum > gravityFactor * ((double)(ticks - 1) - previousSum) && forward * forward + lift * lift <= 1.6384D) {
               return new WaterfowlLeap(new Vec3(heading.x * forward, lift, heading.z * forward), ticks, gravity);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static double dragSum(double drag, int ticks) {
      return (1.0D - Math.pow(drag, (double)ticks)) / (1.0D - drag);
   }

   boolean clear(EntityDragonBase dragon) {
      Vec3 position = dragon.position();
      Vec3 delta = Vec3.ZERO;
      Vec3 tickVelocity = this.velocity;
      AABB box = dragon.getBoundingBox().deflate(0.01D);

      for(int tick = 0; tick < this.flightTicks; ++tick) {
         Vec3 next = delta.add(tickVelocity);
         if (tick == this.flightTicks - 1) {
            next = new Vec3(next.x, Math.max(0.0D, next.y), next.z);
         }

         AABB swept = box.move(delta).expandTowards(next.subtract(delta));
         if (!HumanoidArmedSweep.clear(dragon, swept) || com.example.dragonmaid.util.DragonLevels.of(dragon).containsAnyLiquid(swept)) {
            return false;
         }

         delta = next;
         tickVelocity = new Vec3(tickVelocity.x * (double)0.91F, (tickVelocity.y - this.gravity) * (double)0.98F, tickVelocity.z * (double)0.91F);
      }

      return HumanoidArmedSweep.supported(dragon, position.add(delta), position.y);
   }
}
