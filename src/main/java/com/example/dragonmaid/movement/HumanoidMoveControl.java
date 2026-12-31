package com.example.dragonmaid.movement;

import com.example.dragonmaid.combat.DragonShield;
import com.example.dragonmaid.data.HumanoidWater;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class HumanoidMoveControl extends MoveControl {
   private static final double LONGSWORD_WALK_MULTIPLIER = 0.55D;
   private final EntityDragonBase dragon;
   private boolean wasInWater;
   private Path shorePath;
   private Vec3 shore;
   private int shoreUntil;

   public HumanoidMoveControl(EntityDragonBase dragon) {
      super(dragon);
      this.dragon = dragon;
   }

   public void setWantedPosition(double x, double y, double z, double speed) {
      if (DragonShield.of(this.dragon).autonomousLongswordGuard()) {
         speed *= 0.55D;
      }

      super.setWantedPosition(x, y, z, speed);
   }

   public boolean steering() {
      return this.operation == Operation.MOVE_TO && !this.dragon.getNavigation().isDone() && this.dragon.canMove() && !this.dragon.isNoAi() && (HumanoidWater.active(this.dragon) || this.remainingShoreExit() != null);
   }

   public void rememberShoreExit(Vec3 destination) {
      this.shore = destination;
      this.shorePath = this.dragon.getNavigation().getPath();
      this.shoreUntil = this.dragon.tickCount + 12;
   }

   public Vec3 remainingShoreExit() {
      return this.shore != null && this.dragon.tickCount < this.shoreUntil && this.dragon.getNavigation().getPath() == this.shorePath && !this.dragon.getNavigation().isDone() && this.dragon.canMove() && !this.dragon.isNoAi() && !this.dragon.isPassenger() && !(this.dragon.position().distanceToSqr(this.shore) < 0.25D) ? this.shore : null;
   }

   public void tick() {
      if (!this.dragon.isInWater() && this.remainingShoreExit() == null) {
         if (this.wasInWater) {
            this.dragon.setXRot(0.0F);
         }

         this.wasInWater = false;
         super.tick();
      } else {
         this.wasInWater = true;
         this.dragon.setXxa(0.0F);
         this.dragon.setYya(0.0F);
         if (!this.steering()) {
            this.dragon.setSpeed(0.0F);
            this.dragon.setZza(0.0F);
            this.dragon.setXRot(this.rotlerp(this.dragon.getXRot(), 0.0F, 5.0F));
         } else {
            double dx = this.wantedX - this.dragon.getX();
            double dz = this.wantedZ - this.dragon.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal > 0.05D) {
               float yaw = (float)(Mth.atan2(dz, dx) * (double)(180F / (float)Math.PI)) - 90.0F;
               this.dragon.setYRot(this.rotlerp(this.dragon.getYRot(), yaw, 30.0F));
               this.dragon.yBodyRot = this.dragon.getYRot();
            }

            this.dragon.setSpeed((float)Math.min(0.35D, this.speedModifier * this.dragon.getAttributeValue(Attributes.MOVEMENT_SPEED)));
            this.dragon.setZza(horizontal > 0.05D ? 1.0F : 0.0F);
            float pitch = HumanoidWater.canDive(this.dragon) && HumanoidWater.submerged(this.dragon) ? (float)(-Math.toDegrees(Math.atan2(this.wantedY - this.dragon.getY(), Math.max(horizontal, 0.1D)))) : 0.0F;
            this.dragon.setXRot(this.rotlerp(this.dragon.getXRot(), Mth.clamp(pitch, -60.0F, 60.0F), 5.0F));
         }
      }
   }
}
