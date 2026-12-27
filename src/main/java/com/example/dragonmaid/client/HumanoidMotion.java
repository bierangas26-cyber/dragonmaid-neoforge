package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidGroundMount;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

final class HumanoidMotion {
   private static final Map<EntityDragonBase, LocomotionMotion> MOTION = new WeakHashMap();

   private HumanoidMotion() {
   }

   static boolean groundMotion(EntityDragonBase dragon) {
      return dragon.onGround() && !dragon.isInWaterOrBubble() && !dragon.isInLava() && !dragon.isPassenger() && !DragonForms.isSeated(dragon) && !dragon.isSleeping() && !dragon.isModelDead() && dragon.getPose() != Pose.CROUCHING;
   }

   static void endTick(Level level) {
      Iterator<Map.Entry<EntityDragonBase, LocomotionMotion>> iterator = MOTION.entrySet().iterator();

      while(iterator.hasNext()) {
         Map.Entry<EntityDragonBase, LocomotionMotion> entry = (Map.Entry)iterator.next();
         EntityDragonBase dragon = (EntityDragonBase)entry.getKey();
         if (!dragon.isRemoved() && dragon.level() == level && DragonForms.isHumanoid(dragon)) {
            update(dragon, (LocomotionMotion)entry.getValue());
         } else {
            iterator.remove();
         }
      }

   }

   static LocomotionMotion get(EntityDragonBase dragon) {
      LocomotionMotion motion = (LocomotionMotion)MOTION.computeIfAbsent(dragon, (ignored) -> new LocomotionMotion());
      update(dragon, motion);
      return motion;
   }

   private static void update(EntityDragonBase dragon, LocomotionMotion motion) {
      boolean tailSweep = ClientTailSweepAnimations.ownsPose(dragon);
      boolean flying = HumanoidFlight.airborne(dragon);
      boolean ground = !flying && groundMotion(dragon);
      boolean canFall = !flying && !tailSweep && !dragon.isPassenger() && !HumanoidGroundMount.active(dragon) && !dragon.isSleeping() && !dragon.isModelDead() && !HumanoidLife.isInjured(dragon) && !dragon.isInWaterOrBubble() && !dragon.isInLava() && !dragon.onClimbable() && !dragon.isNoGravity() && !dragon.isFlying() && !dragon.isHovering();
      motion.update(dragon.tickCount, dragon.getX(), dragon.getZ(), dragon.yBodyRot, DragonForms.modelScale(dragon), !tailSweep && ground, !tailSweep && (ground || HumanoidWater.active(dragon)));
      motion.falling().update(dragon, motion.generation(), canFall);
      if (tailSweep) {
         motion.restartGaitAfterAction();
      }

   }
}
