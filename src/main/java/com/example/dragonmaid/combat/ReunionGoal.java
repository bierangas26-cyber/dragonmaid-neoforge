package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.HumanoidForge;
import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.data.CompanionBond;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class ReunionGoal extends Goal {
   static final int REQUIRED_AFFINITY = 150;
   private static final String MEMORY = "DragonMaidLastMeeting";
   private static final int SEE_RANGE = 32;
   private final DragonBaseEntity dragon;
   private Player owner;
   private Path path;
   private int nextCheck;
   private int deadline;

   public ReunionGoal(DragonBaseEntity dragon) {
      this.dragon = dragon;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   private boolean idle() {
      return this.dragon.getCommand() == 0
         && !this.dragon.isOrderedToSit()
         && !this.dragon.isSleeping()
         && !this.dragon.isFlying()
         && !this.dragon.isHovering()
         && this.dragon.onGround()
         && !this.dragon.isInWater()
         && !this.dragon.isInLava()
         && !this.dragon.isLeashed()
         && !GuardEscort.hasChain(this.dragon)
         && this.dragon.getTarget() == null
         && !this.dragon.isBreathingFire()
         && !this.dragon.isUsingItem()
         && !HumanoidLife.isInjured(this.dragon)
         && CompanionDefense.canRespond(this.dragon)
         && !this.dragon.isVehicle()
         && !TailSweepSync.isBusy(this.dragon)
         && !HumanoidForge.isWorking(this.dragon)
         && !DragonForms.state(this.dragon).dragonmaid$isReturningToRest()
         && !DragonForms.state(this.dragon).dragonmaid$isCombatInterruptedRest()
         && DragonForms.state(this.dragon).dragonmaid$getAction() == 0;
   }

   private double stopDistance() {
      return Math.max(2.5, (double)this.dragon.getBbWidth() * 0.5 + 1.5);
   }

   public boolean canUse() {
      if (this.dragon.tickCount >= this.nextCheck && this.dragon.isTame()) {
         this.nextCheck = this.dragon.tickCount + 10;
         if (this.dragon.getOwner() instanceof Player player
            && player.isAlive()
            && !player.isSpectator()
            && player.level() == this.dragon.level()
            && !(this.dragon.distanceToSqr(player) >= 1024.0)) {
            long day = this.dragon.level().getOverworldClockTime() / 24000L;
            CompoundTag data = this.dragon.getPersistentData();
            CompoundTag seen = data.getCompoundOrEmpty("DragonMaidLastMeeting");
            boolean known = seen.read("Owner", net.minecraft.core.UUIDUtil.CODEC).isPresent() && player.getUUID().equals(seen.read("Owner", net.minecraft.core.UUIDUtil.CODEC).orElseThrow());
            long last = seen.getLongOr("Day", 0L);
            if ((!known || last != day) && this.dragon.hasLineOfSight(player)) {
               seen.store("Owner", net.minecraft.core.UUIDUtil.CODEC, player.getUUID());
               seen.putLong("Day", day);
               data.put("DragonMaidLastMeeting", seen);
               if (CompanionBond.missedFullDay(known, last, day) && this.idle() && !(CompanionAffinity.value(this.dragon) < 150.0)) {
                  Vec3 offset = this.dragon.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
                  if (offset.lengthSqr() <= this.stopDistance() * this.stopDistance()) {
                     return false;
                  }

                  Vec3 destination = player.position().add(offset.normalize().scale(this.stopDistance()));
                  Path route = this.dragon.getNavigation().createPath(destination.x, destination.y, destination.z, 0);
                  if (route != null && route.canReach() && !route.isDone()) {
                     this.owner = player;
                     this.path = route;
                     return true;
                  }

                  return false;
               }

               return false;
            }

            return false;
         }

         return false;
      } else {
         return false;
      }
   }

   public void start() {
      this.deadline = this.dragon.tickCount + 120;
      this.dragon.getNavigation().moveTo(this.path, 1.0);
   }

   public boolean canContinueToUse() {
      return this.owner != null
         && this.owner == this.dragon.getOwner()
         && this.idle()
         && this.dragon.tickCount < this.deadline
         && this.dragon.getNavigation().getPath() == this.path
         && !this.dragon.getNavigation().isDone()
         && this.dragon.distanceToSqr(this.owner) > this.stopDistance() * this.stopDistance()
         && this.dragon.distanceToSqr(this.owner) < 1024.0
         && CompanionAffinity.value(this.dragon) >= 150.0;
   }

   public void tick() {
      this.dragon.getLookControl().setLookAt(this.owner, 20.0F, 15.0F);
   }

   public void stop() {
      if (this.dragon.getNavigation().getPath() == this.path) {
         this.dragon.getNavigation().stop();
      }

      this.owner = null;
      this.path = null;
   }
}
