package com.example.dragonmaid.movement;

import com.example.dragonmaid.combat.AirTridentThrow;
import com.example.dragonmaid.combat.BreathProfile;
import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.TailSweepSync;
import com.example.dragonmaid.command.CompanionTeleport;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidGroundMount;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.mixin.RiderJumpAccessor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HumanoidFlight {
   private static final int TAKEOFF_TICKS = 12;
   private static final int TAKEOFF_HOLD_TICKS = 21;
   private static final int TOUCHDOWN_TICKS = 27;
   private static final int PLAN_INTERVAL = 8;
   private static final int CATCHUP_PLAN_INTERVAL = 4;
   private static final double CATCHUP_START_DISTANCE = 12.0D;
   private static final double CATCHUP_STOP_DISTANCE = 8.0D;
   private static final double CATCHUP_MIN_SPEED = 2.25D;
   private static final double CATCHUP_MAX_SPEED = 4.0D;
   private static final double CATCHUP_SPEED_ADVANTAGE = 0.55D;
   private static final double FLIGHT_RESPONSE = 0.35D;
   private static final int CATCHUP_BRAKE_TICKS = 5;
   private static final double CATCHUP_BRAKE_RESPONSE = 0.15D;
   private static final int LEDGE_PATH_INTERVAL = 20;
   private static final int TAKEOFF_SEARCH_RADIUS = 16;
   private static final double INDOOR_LANDING_DISTANCE_SQR = 256.0D;
   private static final int INDOOR_LANDING_RADIUS = 6;
   private static final double ESCORT_LIFTOFF_HEIGHT = 1.8D;
   private static final double ESCORT_LIFT_CLEARANCE = 4.0D;
   private static final double LEDGE_RISE = 1.25D;
   private static final double LIFT_SPEED = 0.23D;
   private static final double LAND_SPEED = 0.18D;
   private static final double RIDDEN_ASCENT_SPEED = 0.46D;
   private static final double RIDDEN_DESCENT_SPEED = 0.52D;
   private static final double RIDDEN_VERTICAL_RESPONSE = 0.5D;
   private static final double RIDDEN_VERTICAL_BRAKING = 0.6D;
   private static final double LAVA_SWIM_SPEED_FACTOR = 0.55D;
   private static final double LAVA_RISE_SPEED = 0.26D;
   private static final double LAVA_DIVE_SPEED = 0.28D;
   private static final double LAVA_SURFACE_DEPTH = 0.08D;
   private static final double LAVA_TAKEOFF_DEPTH = 0.4D;
   private static final float BREATH_BODY_TURN = 20.0F;
   private static final float BREATH_HEAD_TURN = 30.0F;
   private static final int[] BYPASS_ANGLES = new int[]{45, -45, 90, -90, 135, -135};
   private final EntityDragonBase dragon;
   private Vec3 waypoint;
   private Vec3 landing;
   private Vec3 takeoff;
   private Player orbitOwner;
   private Player landingNearShelterFor;
   private Vec3 ownerStillAnchor;
   private long ownerStillSince;
   private Player sampledOwner;
   private Vec3 sampledOwnerPosition;
   private long sampledOwnerTick;
   private boolean catchingUp;
   private double waypointBoostSpeed;
   private int catchupBrakeTicks;
   private long nextPlan;
   private long nextObstacleCheck;
   private long nextLedgePathCheck;
   private long nextTakeoffSearch;
   private long nextWaterTakeoffCheck;
   private Path takeoffPath;
   private Player walkingToTakeoffFor;
   private int ownerGroundTicks;
   private int blockedTicks;
   private int heldJumpTicks;
   private boolean unescortedLanding;
   private boolean requestedLanding;
   private boolean ridden;
   private boolean descend;
   private boolean breathe;
   private boolean strike;
   private boolean returningFromCombat;
   private boolean ledgeEscort;
   private boolean guardHeld;

   public HumanoidFlight(EntityDragonBase dragon) {
      this.dragon = dragon;
   }

   public static HumanoidFlight of(EntityDragonBase dragon) {
      return ((HumanoidFlight.Access)dragon).dragonmaid$flightControl();
   }

   public static HumanoidFlight.Phase phase(EntityDragonBase dragon) {
      return HumanoidFlight.Phase.decode(((HumanoidFlight.Access)dragon).dragonmaid$flightData() & 7);
   }

   public static int phaseAge(EntityDragonBase dragon) {
      int phaseStart = ((HumanoidFlight.Access)dragon).dragonmaid$flightData() >>> 3;
      int elapsed = (int)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - phaseStart & 32767;
      return elapsed > 16384 ? 0 : elapsed;
   }

   public static boolean airborne(EntityDragonBase dragon) {
      return DragonForms.isHumanoid(dragon) && phase(dragon).airborne();
   }

   public static boolean hasBreathFacing(EntityDragonBase dragon) {
      if (!autonomousInAir(dragon)) {
         return false;
      } else {
         int action = DragonForms.state(dragon).dragonmaid$getAction();
         return action == 2 || action == 3;
      }
   }

   public static boolean autonomousInAir(EntityDragonBase dragon) {
      return !dragon.isVehicle() && DragonForms.isHumanoid(dragon) && phase(dragon) == HumanoidFlight.Phase.AIR;
   }

   public boolean allowsCombat() {
      return !this.unescortedLanding && !this.returningFromCombat && !this.catchingUp;
   }

   public boolean landedNearShelter(LivingEntity owner) {
      return this.landingNearShelterFor == owner;
   }

   public void glance(Vec3 target, boolean trackingEnemy) {
      boolean hovering = (this.waypoint == null || this.dragon.position().distanceToSqr(this.waypoint) < 0.25D) && this.dragon.getDeltaMovement().lengthSqr() < 0.0025D;
      aimAt(this.dragon, target, hovering ? (float)(trackingEnemy ? 8 : 3) : 0.0F, trackingEnemy ? 14.0F : 7.0F, false);
   }

   public static boolean aimBreath(EntityDragonBase dragon, Vec3 target) {
      return aimAt(dragon, target, 20.0F, 30.0F, true);
   }

   private static boolean aimAt(EntityDragonBase dragon, Vec3 target, float bodySpeed, float headSpeed, boolean immediate) {
      Vec3 delta = target.subtract(dragon.getEyePosition());
      if (delta.horizontalDistanceSqr() < 1.0E-6D) {
         Vec3 forward = dragon.position().add(Vec3.directionFromRotation(0.0F, dragon.getYHeadRot()).scale(0.001D));
         dragon.getLookControl().setLookAt(forward.x, target.y, forward.z, headSpeed, headSpeed);
         return true;
      } else {
         float desired = (float)(Mth.atan2(delta.z, delta.x) * (double)(180F / (float)Math.PI)) - 90.0F;
         float facing = dragon.getYRot();
         float limit = (float)dragon.getMaxHeadYRot();
         float relative = Mth.wrapDegrees(desired - facing);
         float bodyTurn = relative - Mth.clamp(relative, -limit, limit);
         facing += Mth.clamp(bodyTurn, -bodySpeed, bodySpeed);
         dragon.setYRot(facing);
         dragon.setYBodyRot(facing);
         relative = Mth.wrapDegrees(desired - facing);
         float aim = facing + Mth.clamp(relative, -limit, limit);
         if (immediate) {
            dragon.setYHeadRot(aim);
         }

         Vec3 glance = dragon.position().add(Vec3.directionFromRotation(0.0F, aim).scale(delta.horizontalDistance()));
         dragon.getLookControl().setLookAt(glance.x, target.y, glance.z, headSpeed, headSpeed);
         return Math.abs(relative) <= limit + 0.01F;
      }
   }

   public static boolean eligible(EntityDragonBase dragon) {
      return DragonForms.isHumanoid(dragon) && dragon.getDragonStage() >= 4 && dragon.isTame() && dragon.isAlive() && !dragon.isModelDead() && !dragon.isPassenger() && !dragon.isSleeping() && !dragon.isNoAi() && !HumanoidLife.isInjured(dragon) && !EntityGorgon.isStoneMob(dragon) && (!dragon.isInLava() || swimsInLava(dragon)) && !dragon.isLeashed();
   }

   public static boolean validPilot(EntityDragonBase dragon, Player player) {
      return validRider(dragon, player) && eligible(dragon);
   }

   public static boolean validRider(EntityDragonBase dragon, Player player) {
      return player != null && dragon.getControllingPassenger() == player && player.getVehicle() == dragon && HumanoidGroundMount.canRemainMounted(dragon, player) && !dragon.isSleeping() && !HumanoidLife.isInjured(dragon);
   }

   public static boolean swimsInLava(EntityDragonBase dragon) {
      if (dragon instanceof EntityFireDragon && dragon.isInLava()) {
         LivingEntity var2 = dragon.getControllingPassenger();
         if (var2 instanceof Player) {
            Player rider = (Player)var2;
            if (validRider(dragon, rider)) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean groundedForMelee(EntityDragonBase dragon) {
      if (!airborne(dragon) && !dragon.isInWaterOrBubble() && !dragon.isInLava()) {
         if (dragon.onGround()) {
            return true;
         } else {
            return dragon.getDeltaMovement().y <= 0.0D && com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockCollisions(dragon, dragon.getBoundingBox().deflate(1.0E-5D, 0.0D, 1.0E-5D).move(0.0D, -0.002D, 0.0D)).iterator().hasNext();
         }
      } else {
         return false;
      }
   }

   public static boolean dismountInAir(Player player) {
      Entity var2 = player.getVehicle();
      if (var2 instanceof EntityDragonBase dragon) {
         if (airborne(dragon) && !dragon.onGround()) {
            return true;
         }
      }

      return false;
   }

   public static double cruiseSpeed(EntityDragonBase dragon) {
      return dragon.getAttributeValue(Attributes.MOVEMENT_SPEED) / 0.45399999999999996D;
   }

   public static boolean ownerFlying(EntityDragonBase dragon, Player owner) {
      Entity var3 = owner.getVehicle();
      if (var3 instanceof EntityDragonBase mount) {
         return mount != dragon && (airborne(mount) || mount.isFlying() || mount.isHovering());
      } else if (!owner.onGround() && !owner.isInWaterOrBubble() && !owner.isInLava()) {
         return owner.getAbilities().flying || owner.isFallFlying() || PerchFlight.supportsAirMovement(owner) && PerchFlight.count(owner) == 3;
      } else {
         return false;
      }
   }

   private static boolean ownerStillAloft(Player owner) {
      Entity support = (Entity)(owner.getVehicle() != null ? owner.getVehicle() : owner);
      return !support.onGround() && !support.isInWaterOrBubble() && !support.isInLava();
   }

   public void setDescend(boolean down) {
      this.descend = down;
   }

   public void setRiderAttacks(boolean breathe, boolean strike) {
      this.breathe = breathe;
      this.strike = strike;
   }

   public boolean wantsBreath() {
      return this.breathe;
   }

   public boolean wantsStrike() {
      return this.strike;
   }

   public void setRiderGuard(boolean held) {
      this.guardHeld = held;
   }

   public boolean wantsGuard() {
      return this.guardHeld;
   }

   public static boolean emptyHands(Player player) {
      return player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
   }

   public void clearRiderInput() {
      this.descend = this.breathe = this.strike = false;
      this.setRiderGuard(false);
   }

   public void reset() {
      this.clearTakeoffWalk();
      this.releaseOrbit();
      this.clearCatchup();
      this.unescortedLanding = false;
      this.ledgeEscort = false;
      this.landingNearShelterFor = null;
      if (phase(this.dragon) != HumanoidFlight.Phase.GROUND) {
         this.change(HumanoidFlight.Phase.GROUND);
         this.waypoint = this.landing = this.takeoff = null;
         this.requestedLanding = this.ridden = false;
         this.returningFromCombat = false;
         this.ownerGroundTicks = this.blockedTicks = 0;
      }
   }

   public void tick() {
      HumanoidFlight.Phase phase = phase(this.dragon);
      if (!this.dragon.isVehicle()) {
         this.clearRiderInput();
      }

      if (!eligible(this.dragon)) {
         this.heldJumpTicks = 0;
         this.reset();
      } else {
         boolean inWater = this.dragon.isInWaterOrBubble();
         boolean inLava = this.dragon.isInLava();
         boolean inLiquid = inWater || inLava;
         if (!inLiquid || phase != HumanoidFlight.Phase.AIR && phase != HumanoidFlight.Phase.LANDING && (!inLava || phase != HumanoidFlight.Phase.TOUCHDOWN)) {
            if (phase == HumanoidFlight.Phase.TOUCHDOWN) {
               if (phaseAge(this.dragon) >= 27 || !this.dragon.onGround() && !this.hasFooting()) {
                  this.reset();
               }

            } else {
               LivingEntity driver = this.dragon.getControllingPassenger();
               Player var10000;
               if (driver instanceof Player) {
                  Player player = (Player)driver;
                  var10000 = player;
               } else {
                  var10000 = null;
               }

               Player pilot = var10000;
               if (phase == HumanoidFlight.Phase.GROUND && this.dragon.isVehicle()) {
                  this.clearTakeoffWalk();
                  if (validPilot(this.dragon, pilot) && ((RiderJumpAccessor)pilot).dragonmaid$riderJumping() && (!inLava || !this.descend)) {
                     if (++this.heldJumpTicks >= 21) {
                        this.heldJumpTicks = 16;
                        if (!GuardEscort.hasChain(this.dragon)) {
                           if (inLava) {
                              this.startFromFluid(true, false, FluidTags.LAVA);
                           } else if (inWater) {
                              this.startFromFluid(true, false, FluidTags.WATER);
                           } else {
                              this.start(true);
                           }
                        }
                     }
                  } else {
                     this.heldJumpTicks = 0;
                  }

               } else {
                  this.heldJumpTicks = 0;
                  if (phase == HumanoidFlight.Phase.GROUND && this.dragon.getCommand() != 2) {
                     this.clearTakeoffWalk();
                  } else {
                     LivingEntity escort = GuardEscort.owner(this.dragon);
                     if (escort instanceof Player) {
                        Player player = (Player)escort;
                        var10000 = player;
                     } else {
                        var10000 = null;
                     }

                     Player owner = var10000;
                     if (phase == HumanoidFlight.Phase.GROUND) {
                        this.tickGroundEscort(owner, inWater);
                     } else {
                        this.dragon.resetFallDistance();
                        if (pilot != null) {
                           pilot.resetFallDistance();
                        }

                        if (phase == HumanoidFlight.Phase.TAKEOFF && !inLiquid && phaseAge(this.dragon) >= 12) {
                           this.change(HumanoidFlight.Phase.AIR);
                           phase = HumanoidFlight.Phase.AIR;
                        }

                        if (phase != HumanoidFlight.Phase.TAKEOFF && (this.dragon.onGround() || phase == HumanoidFlight.Phase.LANDING || this.ridden && this.descend) && this.hasFooting()) {
                           this.change(HumanoidFlight.Phase.TOUCHDOWN);
                           this.releaseOrbit();
                           this.clearCatchup();
                        } else {
                           if (this.ridden && !validPilot(this.dragon, pilot)) {
                              this.ridden = false;
                              this.requestedLanding = true;
                              this.nextPlan = 0L;
                           }

                           if (this.ridden) {
                              this.releaseOrbit();
                              if (phase != HumanoidFlight.Phase.TAKEOFF) {
                                 this.change(this.descend ? HumanoidFlight.Phase.LANDING : HumanoidFlight.Phase.AIR);
                              }

                           } else {
                              boolean follow = owner != null && !this.dragon.isOrderedToSit() && !GuardEscort.hasChain(this.dragon) && !this.requestedLanding;
                              this.unescortedLanding = !follow;
                              this.ledgeEscort = follow && owner.onGround() && (this.ledgeEscort || this.higherGround(owner));
                              if (this.orbitOwner != null && (!follow || owner != this.orbitOwner)) {
                                 this.releaseOrbit();
                              }

                              boolean ownerAloft = follow && ownerStillAloft(owner);
                              if (ownerAloft) {
                                 this.ownerGroundTicks = 0;
                                 if (phase == HumanoidFlight.Phase.LANDING && ownerFlying(this.dragon, owner)) {
                                    this.landingNearShelterFor = null;
                                    this.change(HumanoidFlight.Phase.AIR);
                                    phase = HumanoidFlight.Phase.AIR;
                                    this.nextPlan = 0L;
                                 }
                              } else {
                                 ++this.ownerGroundTicks;
                                 this.catchupBrakeTicks = 0;
                              }

                              if (phase != HumanoidFlight.Phase.TAKEOFF) {
                                 double catchupDistance = this.catchingUp && owner == this.sampledOwner ? 8.0D : 12.0D;
                                 if (!ownerAloft && this.dragon.getTarget() != null) {
                                    catchupDistance = Math.max(catchupDistance, GuardEscort.combatMovementRadius(this.dragon, this.dragon.getTarget()));
                                 }

                                 boolean shouldCatchUp = follow && phase == HumanoidFlight.Phase.AIR && this.dragon.distanceToSqr(owner) > catchupDistance * catchupDistance;
                                 if (shouldCatchUp != this.catchingUp) {
                                    this.catchupBrakeTicks = !shouldCatchUp && ownerAloft && owner == this.sampledOwner && this.waypointBoostSpeed > 0.0D ? 5 : 0;
                                    this.catchingUp = shouldCatchUp;
                                    this.nextPlan = 0L;
                                 }

                                 long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
                                 if (now >= this.nextPlan) {
                                    this.nextPlan = now + 8L;
                                    this.waypointBoostSpeed = 0.0D;
                                    boolean shouldLand = !follow || this.ownerGroundTicks >= 6 || phase == HumanoidFlight.Phase.LANDING;
                                    Vec3 anchor = follow ? owner.position() : this.dragon.position();
                                    if (!follow || phase != HumanoidFlight.Phase.AIR || now < this.nextObstacleCheck || !this.rejoinIfObstructed(owner, now)) {
                                       if (!ownerAloft && !this.catchingUp) {
                                          this.clearCatchup();
                                       } else {
                                          long elapsed = now - this.sampledOwnerTick;
                                          if (this.catchingUp) {
                                             Vec3 motion = owner == this.sampledOwner && elapsed > 0L && elapsed <= 16L ? anchor.subtract(this.sampledOwnerPosition).scale(1.0D / (double)elapsed) : owner.getDeltaMovement();
                                             this.nextPlan = now + 4L;
                                             this.releaseOrbit();
                                             Vec3 destination = anchor.add(0.0D, ownerAloft ? 0.8D : 2.0D, 0.0D);
                                             double ownerSpeed = motion.length();
                                             double speed = Mth.clamp(ownerSpeed + 0.55D, 2.25D, 4.0D);
                                             Vec3 lead = motion.scale(Math.min(3.0D, 9.0D / Math.max(ownerSpeed, 0.01D)));
                                             this.waypoint = this.boostRoute(destination.add(lead), speed);
                                             if (this.waypoint != null) {
                                                this.waypointBoostSpeed = speed;
                                             } else {
                                                this.waypoint = this.route(destination);
                                             }
                                          }

                                          this.sampledOwner = owner;
                                          this.sampledOwnerPosition = anchor;
                                          this.sampledOwnerTick = now;
                                          if (this.catchingUp) {
                                             return;
                                          }
                                       }

                                       double ownerHorizontalDistance = anchor.subtract(this.dragon.position()).horizontalDistanceSqr();
                                       boolean nearOwner = !follow || ownerHorizontalDistance <= 64.0D;
                                       if (shouldLand && follow && ownerHorizontalDistance <= 256.0D && com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunkAt(owner.blockPosition()) && !this.exposed(owner.blockPosition())) {
                                          Vec3 approach = new Vec3(this.dragon.getX(), anchor.y, this.dragon.getZ());
                                          Vec3 point = this.findLanding(approach, Double.NEGATIVE_INFINITY, true);
                                          if (point != null) {
                                             this.beginLanding(point, this.indoorLandingApproach(point));
                                             this.landingNearShelterFor = owner;
                                             return;
                                          }
                                       }

                                       this.landingNearShelterFor = null;
                                       boolean aboveLedge = !this.ledgeEscort || phase == HumanoidFlight.Phase.LANDING || this.dragon.getY() >= anchor.y + 0.5D;
                                       if (shouldLand && nearOwner && aboveLedge) {
                                          Vec3 point = this.findLanding(anchor, this.ledgeEscort ? anchor.y - 1.0D : Double.NEGATIVE_INFINITY, false);
                                          Vec3 approach = point == null ? null : this.route(point);
                                          if (approach != null) {
                                             this.beginLanding(point, approach);
                                             return;
                                          }
                                       }

                                       if (phase == HumanoidFlight.Phase.LANDING) {
                                          this.change(HumanoidFlight.Phase.AIR);
                                       }

                                       if (!follow) {
                                          Vec3 lower = this.dragon.position().add(0.0D, -3.0D, 0.0D);
                                          this.waypoint = !GuardEscort.hasChain(this.dragon) && this.corridor(lower) ? lower : null;
                                       } else {
                                          LivingEntity target = this.dragon.getTarget();
                                          double guardRadius = GuardEscort.combatMovementRadius(this.dragon, target);
                                          boolean fighting = target != null && HumanoidTargetGoal.isEnemy(this.dragon, target) && GuardEscort.reachableTarget(this.dragon, target);
                                          double returnRadius = this.returningFromCombat ? guardRadius - 1.5D : guardRadius;
                                          this.returningFromCombat = fighting && this.dragon.distanceToSqr(owner) > returnRadius * returnRadius;
                                          if (fighting && !this.returningFromCombat) {
                                             this.releaseOrbit();
                                             this.waypoint = this.combatWaypoint(target, anchor, guardRadius);
                                          } else {
                                             this.orbitOwner = owner;
                                             if (this.ownerStillAnchor == null || anchor.distanceToSqr(this.ownerStillAnchor) > 0.12249999999999998D) {
                                                this.ownerStillAnchor = anchor;
                                                this.ownerStillSince = now;
                                             }

                                             Vec3 offset = EscortFlightOrbit.offset(owner, this.dragon.getUUID(), this.dragon.position().subtract(anchor), now, !shouldLand && !fighting && now - this.ownerStillSince >= 16L, this.dragon.getRandom());
                                             double radius = offset.horizontalDistance();
                                             double approachRadius = shouldLand ? 6.0D : (this.returningFromCombat ? guardRadius - 2.0D : radius);
                                             if (radius > approachRadius) {
                                                offset = offset.scale(approachRadius / radius);
                                             }

                                             double altitude = this.returningFromCombat ? 0.6D : offset.y;
                                             if (shouldLand) {
                                                altitude = nearOwner ? (double)(this.ledgeEscort ? 3 : 2) : Math.max(2.0D, this.dragon.getY() - anchor.y);
                                             }

                                             Vec3 destination = anchor.add(offset.x, altitude, offset.z);
                                             if (this.ledgeEscort && nearOwner && this.dragon.getY() < anchor.y + 0.5D) {
                                                Vec3 rise = this.dragon.position().add(0.0D, Math.min(2.0D, destination.y - this.dragon.getY()), 0.0D);
                                                if (this.corridor(rise)) {
                                                   this.waypoint = rise;
                                                   return;
                                                }
                                             }

                                             this.waypoint = this.route(destination);
                                             if (this.waypoint == null) {
                                                this.waypoint = this.route(destination.add(0.0D, 1.5D, 0.0D));
                                             }

                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         } else {
            this.reset();
         }
      }
   }

   private boolean rejoinIfObstructed(Player owner, long now) {
      if (!this.dragon.isVehicle() && CompanionTeleport.enabled(owner)) {
         Level distance = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
         if (distance instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)distance;
            double var15 = GuardEscort.teleportDistance(this.dragon);
            if (this.dragon.distanceToSqr(owner) <= var15 * var15) {
               return false;
            }

            this.nextObstacleCheck = now + 10L;
            Vec3 origin = this.dragon.getBoundingBox().getCenter();
            Vec3 target = owner.getBoundingBox().getCenter();
            if (this.loaded(new AABB(origin, target)) && this.obstructed(origin, target)) {
               int start = this.dragon.getRandom().nextInt(8);

               for(int i = 0; i < 16; ++i) {
                  double angle = (double)(start + i & 7) * Math.PI / 4.0D;
                  Vec3 point = owner.position().add(2.5D * Math.cos(angle), i < 8 ? 1.0D : 0.0D, 2.5D * Math.sin(angle));
                  AABB box = this.dragon.getBoundingBox().move(point.subtract(this.dragon.position()));
                  if (this.clear(point) && GuardEscort.loadedAndSafe(this.dragon, level, box) && this.loaded(new AABB(box.getCenter(), target)) && !this.obstructed(box.getCenter(), target)) {
                     this.releaseOrbit();
                     this.clearCatchup();
                     this.waypoint = this.landing = this.takeoff = null;
                     this.returningFromCombat = false;
                     this.blockedTicks = 0;
                     this.nextPlan = 0L;
                     this.dragon.getNavigation().stop();
                     this.dragon.moveTo(point.x, point.y, point.z, this.dragon.getYRot(), this.dragon.getXRot());
                     this.dragon.setDeltaMovement(Vec3.ZERO);
                     this.dragon.resetFallDistance();
                     return true;
                  }
               }

               return false;
            }

            return false;
         }
      }

      return false;
   }

   private boolean obstructed(Vec3 from, Vec3 to) {
      return com.example.dragonmaid.util.DragonLevels.of(this.dragon).clip(new ClipContext(from, to, Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.dragon)).getType() == Type.BLOCK;
   }

   private boolean higherGround(Player owner) {
      return owner.onGround() && owner.getY() - this.dragon.getY() > 1.25D && !owner.isInWaterOrBubble() && !owner.isInLava();
   }

   private boolean shouldApproachLedgeByAir(Player owner) {
      if (!this.higherGround(owner)) {
         return false;
      } else {
         double radius = GuardEscort.combatMovementRadius(this.dragon, this.dragon.getTarget());
         return this.dragon.distanceToSqr(owner) > radius * radius;
      }
   }

   private void tickGroundEscort(Player owner, boolean inWater) {
      if (owner != null && !this.dragon.isOrderedToSit() && !TailSweepSync.isBusy(this.dragon) && com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunkAt(owner.blockPosition())) {
         boolean flyingOwner = ownerFlying(this.dragon, owner);
         if ((flyingOwner || this.shouldApproachLedgeByAir(owner)) && !GuardEscort.hasChain(this.dragon)) {
            if (inWater || this.hasFooting()) {
               if (flyingOwner || this.needsLedgeFlight(owner)) {
                  boolean requireOpenSky = this.exposed(owner.blockPosition());
                  if (inWater) {
                     long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
                     if (now < this.nextWaterTakeoffCheck) {
                        return;
                     }

                     this.nextWaterTakeoffCheck = now + 20L;
                     if (this.startFromFluid(false, requireOpenSky, FluidTags.WATER)) {
                        this.clearTakeoffWalk();
                        this.ledgeEscort = !flyingOwner;
                        return;
                     }
                  } else if (this.escortTakeoffSpace(this.dragon.getBoundingBox(), requireOpenSky)) {
                     this.clearTakeoffWalk();
                     this.start(false);
                     this.ledgeEscort = !flyingOwner && phase(this.dragon) == HumanoidFlight.Phase.TAKEOFF;
                     return;
                  }

                  if (this.walkingToTakeoffFor != owner) {
                     this.clearTakeoffWalk();
                     this.walkingToTakeoffFor = owner;
                  }

               }
            }
         } else {
            this.clearTakeoffWalk();
         }
      } else {
         this.clearTakeoffWalk();
      }
   }

   public boolean walkToTakeoff(LivingEntity owner) {
      if (owner != this.walkingToTakeoffFor) {
         return false;
      } else {
         PathNavigation navigation = this.dragon.getNavigation();
         if (!navigation.isDone() && navigation.getPath() == this.takeoffPath) {
            return true;
         } else {
            long now = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime();
            if (now < this.nextTakeoffSearch) {
               return false;
            } else {
               this.nextTakeoffSearch = now + 20L;
               Set<BlockPos> candidates = this.takeoffCandidates(this.exposed(owner.blockPosition()));
               if (candidates.isEmpty()) {
                  return false;
               } else {
                  Path path = navigation.createPath(candidates, 0);
                  if (path != null && path.canReach() && navigation.moveTo(path, 1.1D)) {
                     this.takeoffPath = navigation.getPath();
                     return true;
                  } else {
                     return false;
                  }
               }
            }
         }
      }
   }

   private Set<BlockPos> takeoffCandidates(boolean requireOpenSky) {
      HashSet<BlockPos> candidates = new HashSet();
      BlockPos start = this.dragon.blockPosition();

      for(int dx = -1; dx <= 1; ++dx) {
         for(int dz = -1; dz <= 1; ++dz) {
            if (dx != 0 || dz != 0) {
               for(int distance = 2; distance <= 16; distance += 2) {
                  BlockPos column = start.offset(dx * distance, 0, dz * distance);
                  if (!com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunkAt(column)) {
                     break;
                  }

                  BlockPos point = this.takeoffPoint(column, requireOpenSky);
                  if (point != null) {
                     candidates.add(point);
                     if (distance > 4) {
                        break;
                     }
                  }
               }
            }
         }
      }

      return candidates;
   }

   private BlockPos takeoffPoint(BlockPos column, boolean requireOpenSky) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
      int top = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
      int startY = column.getY();
      if (requireOpenSky && Math.abs(top - startY) > 3) {
         return null;
      } else {
         int minimumY = requireOpenSky ? top : startY - 3;

         for(int y = Math.min(top, startY + 3); y >= minimumY; --y) {
            BlockPos feet = new BlockPos(column.getX(), y, column.getZ());
            BlockPathTypes type = HumanoidHazards.pathType(this.dragon, level, feet.getX(), y, feet.getZ(), WalkNodeEvaluator.getBlockPathTypeStatic(level, feet.mutable()));
            if (type == BlockPathTypes.WALKABLE) {
               Vec3 point = Vec3.atBottomCenterOf(feet);
               AABB box = this.dragon.getBoundingBox().move(point.subtract(this.dragon.position()));
               if (this.escortTakeoffSpace(box, requireOpenSky)) {
                  return feet;
               }
            }
         }

         return null;
      }
   }

   private boolean escortTakeoffSpace(AABB feet, boolean requireOpenSky) {
      AABB clearance = feet.expandTowards(0.0D, 4.0D, 0.0D);
      Vec3 center = feet.getCenter();
      return this.loaded(clearance) && (!requireOpenSky || this.exposed(BlockPos.containing(center.x, feet.minY, center.z))) && !this.touchesBlocks(clearance) && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).containsAnyLiquid(clearance);
   }

   private boolean exposed(BlockPos position) {
      return com.example.dragonmaid.util.DragonLevels.of(this.dragon).getHeight(Types.MOTION_BLOCKING_NO_LEAVES, position.getX(), position.getZ()) <= position.getY();
   }

   private void clearTakeoffWalk() {
      if (this.walkingToTakeoffFor != null) {
         PathNavigation navigation = this.dragon.getNavigation();
         if (this.takeoffPath != null && navigation.getPath() == this.takeoffPath) {
            navigation.stop();
         }

         this.walkingToTakeoffFor = null;
         this.takeoffPath = null;
         this.nextTakeoffSearch = 0L;
      }
   }

   private boolean needsLedgeFlight(Player owner) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
      long now = level.getGameTime();
      if (now >= this.nextLedgePathCheck && (this.dragon.onGround() || this.dragon.isInWaterOrBubble()) && level.hasChunkAt(owner.blockPosition())) {
         this.nextLedgePathCheck = now + 20L;
         Path path = this.dragon.getNavigation().createPath(owner, 0);
         return path == null || !path.canReach() || (double)path.getEndNode().y < owner.getY() - 0.5D;
      } else {
         return false;
      }
   }

   private Vec3 combatWaypoint(LivingEntity target, Vec3 owner, double guardRadius) {
      BreathProfile profile = BreathProfile.forDragon(this.dragon);
      Vec3 origin = this.dragon.position();
      Vec3 eye = this.dragon.getEyePosition();
      Vec3 toEnemy = target.getBoundingBox().getCenter().subtract(eye);
      double distance = Math.sqrt(BreathProfile.distanceToTargetSqr(this.dragon, target, eye));
      double near = Math.min(6.0D, profile.range() * 0.8D);
      Vec3 forward = (new Vec3(toEnemy.x, 0.0D, toEnemy.z)).normalize();
      if (forward.lengthSqr() < 0.001D) {
         forward = Vec3.directionFromRotation(0.0F, this.dragon.getYRot());
      }

      Vec3 side = (new Vec3(-forward.z, 0.0D, forward.x)).scale((this.dragon.getId() & 1) == 0 ? 2.75D : -2.75D);
      double limit = guardRadius * guardRadius;
      if (!(distance < near) && !(distance > profile.range())) {
         if (profile.canHitFrom(this.dragon, target, eye)) {
            return null;
         }
      } else {
         Vec3 movement = distance < near ? forward.scale(-Mth.clamp(near + 0.8D - distance, 1.0D, 3.0D)) : toEnemy.normalize().scale(Math.min(3.5D, distance - profile.range() * 0.85D));
         Vec3 next = this.route(origin.add(movement));
         if (next != null && next.distanceToSqr(owner) <= limit) {
            return next;
         }
      }

      Vec3 rise = new Vec3(0.0D, 1.5D, 0.0D);

      for(Vec3 offset : new Vec3[]{side, side.reverse(), rise, side.add(rise), side.reverse().add(rise), rise.scale(2.0D)}) {
         Vec3 next = origin.add(offset);
         if (next.distanceToSqr(owner) <= limit && this.loaded(this.bodyBox().move(offset)) && profile.canHitFrom(this.dragon, target, eye.add(offset)) && this.corridor(next)) {
            return next;
         }
      }

      return null;
   }

   private void releaseOrbit() {
      if (this.orbitOwner != null) {
         EscortFlightOrbit.release(this.orbitOwner, this.dragon.getUUID());
         this.orbitOwner = null;
         this.ownerStillAnchor = null;
      }
   }

   private void clearCatchup() {
      this.catchingUp = false;
      this.waypointBoostSpeed = 0.0D;
      this.catchupBrakeTicks = 0;
      this.sampledOwner = null;
      this.sampledOwnerPosition = null;
   }

   private void start(boolean carrying) {
      if ((carrying || this.hasFooting()) && this.corridor(this.dragon.position().add(0.0D, 1.0D, 0.0D))) {
         this.liftOff(carrying, this.dragon.position().add(0.0D, 1.8D, 0.0D));
      }
   }

   private boolean startFromFluid(boolean carrying, boolean requireOpenSky, TagKey<Fluid> fluidTag) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
      AABB body = this.bodyBox();
      if (!this.loaded(body)) {
         return false;
      } else {
         double depth = this.dragon.getFluidHeight(fluidTag);
         if (fluidTag == FluidTags.LAVA && depth > 0.4D) {
            return false;
         } else {
            double surface = this.dragon.getY() + depth;
            BlockPos.MutableBlockPos column = this.dragon.blockPosition().mutable();

            while(column.getY() < level.getMaxBuildHeight()) {
               FluidState fluid = level.getFluidState(column);
               if (!fluid.is(fluidTag)) {
                  break;
               }

               surface = Math.max(surface, (double)((float)column.getY() + fluid.getHeight(level, column)));
               column.move(Direction.UP);
            }

            double rise = Math.max(0.0D, surface - this.dragon.getY());
            if (fluidTag == FluidTags.LAVA && rise > 0.4D) {
               return false;
            } else if (requireOpenSky && !this.exposed(BlockPos.containing(this.dragon.getX(), Math.ceil(surface), this.dragon.getZ()))) {
               return false;
            } else {
               AABB exit = body.move(0.0D, rise + 1.8D, 0.0D);
               AABB clearance = body.expandTowards(0.0D, rise + (carrying ? 1.8D : 4.0D), 0.0D);
               if (this.loaded(clearance) && !this.touchesBlocks(clearance) && !level.containsAnyLiquid(exit)) {
                  for(BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(clearance.minX, clearance.minY, clearance.minZ), BlockPos.containing(clearance.maxX, clearance.maxY, clearance.maxZ))) {
                     FluidState fluid = level.getFluidState(pos);
                     if (!fluid.isEmpty() && !fluid.is(fluidTag)) {
                        return false;
                     }
                  }

                  this.liftOff(carrying, this.dragon.position().add(0.0D, rise + 1.8D, 0.0D));
                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private void liftOff(boolean carrying, Vec3 destination) {
      this.clearCatchup();
      this.ridden = carrying;
      this.requestedLanding = false;
      this.unescortedLanding = false;
      this.returningFromCombat = false;
      this.blockedTicks = this.ownerGroundTicks = 0;
      this.nextPlan = 0L;
      this.landing = this.waypoint = null;
      this.takeoff = destination;
      this.dragon.getNavigation().stop();
      this.dragon.setInSittingPose(false);
      this.dragon.setOrderedToSit(false);
      this.dragon.burningTarget = null;
      this.change(HumanoidFlight.Phase.TAKEOFF);
   }

   public void travel(Vec3 input) {
      HumanoidFlight.Phase phase = phase(this.dragon);
      boolean local = this.dragon.isControlledByLocalInstance();
      if (local) {
         boolean manualFlight = phase != HumanoidFlight.Phase.TAKEOFF && this.dragon.isVehicle();
         boolean swimmingLava = manualFlight && swimsInLava(this.dragon);
         Vec3 velocity;
         if (phase == HumanoidFlight.Phase.TAKEOFF) {
            velocity = new Vec3(0.0D, 0.23D, 0.0D);
            if (this.takeoff != null && !this.ridden && this.dragon.getY() >= this.takeoff.y) {
               velocity = Vec3.ZERO;
            }
         } else if (phase == HumanoidFlight.Phase.LANDING && this.landing != null && this.waypoint != null && !this.dragon.isVehicle()) {
            Vec3 goal = this.waypoint;
            velocity = this.towards(goal, goal.distanceToSqr(this.landing) < 0.01D ? 0.28D : cruiseSpeed(this.dragon), 0.18D);
            if (goal.subtract(this.dragon.position()).horizontalDistanceSqr() < 0.04D && goal.y < this.dragon.getY()) {
               velocity = new Vec3(velocity.x, Math.min(velocity.y, -0.035D), velocity.z);
            }
         } else if (manualFlight) {
            boolean var10000;
            label182: {
               LivingEntity swept = this.dragon.getControllingPassenger();
               if (swept instanceof Player) {
                  Player rider = (Player)swept;
                  if (((RiderJumpAccessor)rider).dragonmaid$riderJumping()) {
                     var10000 = true;
                     break label182;
                  }
               }

               var10000 = false;
            }

            boolean jumping = var10000;
            Vec3 horizontal = new Vec3(input.x, 0.0D, input.z);
            if (horizontal.lengthSqr() > 1.0D) {
               horizontal = horizontal.normalize();
            }

            double speed = cruiseSpeed(this.dragon) * (swimmingLava ? 0.55D : 1.0D);
            horizontal = horizontal.yRot(-this.dragon.getYRot() * ((float)Math.PI / 180F)).scale(speed);
            double ascent = swimmingLava ? 0.26D : 0.46D;
            double descent = swimmingLava ? 0.28D : 0.52D;
            velocity = new Vec3(horizontal.x, this.descend ? -descent : (jumping ? ascent : 0.0D), horizontal.z);
         } else if (this.waypointBoostSpeed > 0.0D && this.waypoint != null) {
            Vec3 offset = this.waypoint.subtract(this.dragon.position());
            double distance = offset.length();
            velocity = offset.scale(Math.min(0.55D, this.waypointBoostSpeed / Math.max(distance, 0.01D)));
         } else {
            velocity = this.waypoint == null ? Vec3.ZERO : this.towards(this.waypoint, cruiseSpeed(this.dragon), 0.23D);
         }

         if (DragonForms.state(this.dragon).dragonmaid$hasSealSwiftness()) {
            velocity = velocity.scale(1.2D);
         }

         Vec3 previous = this.dragon.getDeltaMovement();
         Vec3 step = previous.lerp(velocity, 0.35D);
         if (phase == HumanoidFlight.Phase.AIR && !manualFlight && this.ownerGroundTicks == 0 && this.catchupBrakeTicks > 0) {
            double blend = 1.0D - (double)(this.catchupBrakeTicks--) / 5.0D;
            double speed = step.length();
            double previousSpeed = previous.length();
            if (speed > 0.005D && speed < previousSpeed) {
               double response = Mth.lerp(blend, 0.15D, 0.35D);
               step = step.scale(Mth.lerp(response / 0.35D, previousSpeed, speed) / speed);
            }
         }

         if (manualFlight) {
            double response = velocity.y == 0.0D ? 0.6D : 0.5D;
            step = new Vec3(step.x, Mth.lerp(response, previous.y, velocity.y), step.z);
         }

         if (swimmingLava && step.y > 0.0D) {
            double rise = Math.max(0.0D, this.dragon.getFluidHeight(FluidTags.LAVA) - 0.08D);
            step = new Vec3(step.x, Math.min(step.y, rise), step.z);
         }

         if (step.lengthSqr() < 2.5E-5D) {
            step = Vec3.ZERO;
         }

         AABB swept = this.bodyBox().expandTowards(step);
         if (!this.loaded(swept)) {
            step = Vec3.ZERO;
         }

         if (step.lengthSqr() > 0.0D && this.dragon.isVehicle() && this.touchesBlocks(this.bodyBox().move(step))) {
            if (step.y > 0.0D) {
               step = new Vec3(step.x, 0.0D, step.z);
            }

            if (step.horizontalDistanceSqr() > 0.0D && this.touchesBlocks(this.bodyBox().move(step))) {
               step = new Vec3(0.0D, step.y, 0.0D);
            }
         }

         this.dragon.resetFallDistance();
         Vec3 start = this.dragon.position();
         this.dragon.setDeltaMovement(step);
         this.dragon.move(MoverType.SELF, step);
         Vec3 moved = this.dragon.position().subtract(start);
         this.dragon.setDeltaMovement(moved);
         if (swimmingLava) {
            this.dragon.calculateEntityAnimation(false);
         }

         if (!this.dragon.isVehicle() && moved.horizontalDistanceSqr() > 4.0E-4D && !AirTridentThrow.playing(this.dragon) && !hasBreathFacing(this.dragon)) {
            float yaw = (float)Math.toDegrees(Math.atan2(-moved.x, moved.z));
            this.dragon.setYRot(this.dragon.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - this.dragon.getYRot()), -22.0F, 22.0F));
            this.dragon.yBodyRot = this.dragon.getYRot();
         }

         if (!com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide) {
            if (step.lengthSqr() > 0.001D && moved.lengthSqr() < 1.0E-4D) {
               if (++this.blockedTicks >= 3) {
                  this.nextPlan = 0L;
               }

               if (phase == HumanoidFlight.Phase.TAKEOFF && this.blockedTicks >= 3 && (this.hasFooting() || this.dragon.isInWaterOrBubble() || this.dragon.isInLava())) {
                  this.reset();
               }
            } else {
               this.blockedTicks = 0;
            }
         }

      }
   }

   private Vec3 towards(Vec3 point, double horizontalSpeed, double verticalSpeed) {
      Vec3 offset = point.subtract(this.dragon.position());
      double horizontal = Math.min(horizontalSpeed, offset.horizontalDistance() * 0.34D);
      Vec3 flat = (new Vec3(offset.x, 0.0D, offset.z)).normalize().scale(horizontal);
      return new Vec3(flat.x, Mth.clamp(offset.y * 0.34D, -verticalSpeed, verticalSpeed), flat.z);
   }

   private Vec3 boostRoute(Vec3 goal, double speed) {
      Vec3 origin = this.dragon.position();
      Vec3 offset = goal.subtract(origin);
      Vec3 ahead = offset.normalize().scale(Math.min(offset.length(), speed * 4.0D + 2.0D));
      AABB box = this.bodyBox();
      int segments = Mth.ceil(ahead.length() / 3.0D);
      if (segments == 0) {
         return null;
      } else {
         Vec3 segment = ahead.scale(1.0D / (double)segments);

         for(int index = 0; index < segments; ++index) {
            AABB swept = box.expandTowards(segment);
            if (!this.loaded(swept) || this.touchesBlocks(swept) || com.example.dragonmaid.util.DragonLevels.of(this.dragon).containsAnyLiquid(swept)) {
               return null;
            }

            box = box.move(segment);
         }

         return origin.add(ahead);
      }
   }

   private Vec3 route(Vec3 goal) {
      Vec3 origin = this.dragon.position();
      Vec3 offset = goal.subtract(origin);
      double length = offset.length();
      Vec3 probe = origin.add(offset.scale(length > 4.0D ? 4.0D / length : 1.0D));
      if (this.corridor(probe)) {
         return length > 4.0D ? probe : goal;
      } else {
         Vec3 up = origin.add(0.0D, 1.5D, 0.0D);
         Vec3 raised = probe.add(0.0D, 1.5D, 0.0D);
         if (this.corridor(up)) {
            if (this.corridor(raised)) {
               return raised;
            }

            if (goal.y > origin.y + 0.5D) {
               return up;
            }
         }

         Vec3 direction = (new Vec3(offset.x, 0.0D, offset.z)).normalize();
         if (direction.lengthSqr() < 0.01D) {
            return this.corridor(up) ? up : null;
         } else {
            for(int angle : BYPASS_ANGLES) {
               Vec3 candidate = origin.add(direction.yRot((float)angle * ((float)Math.PI / 180F)).scale(2.5D));
               if (this.corridor(candidate)) {
                  return candidate;
               }
            }

            return null;
         }
      }
   }

   private boolean corridor(Vec3 end) {
      Vec3 start = this.dragon.position();
      int samples = Math.max(1, Mth.ceil(start.distanceTo(end) / 0.5D));

      for(int step = 1; step <= samples; ++step) {
         if (!this.clear(start.lerp(end, (double)step / (double)samples))) {
            return false;
         }
      }

      return true;
   }

   private void beginLanding(Vec3 point, Vec3 approach) {
      this.landing = point;
      this.waypoint = approach;
      this.change(HumanoidFlight.Phase.LANDING);
      this.releaseOrbit();
   }

   private Vec3 indoorLandingApproach(Vec3 point) {
      if (this.corridor(point)) {
         return point;
      } else {
         Vec3 above = new Vec3(point.x, this.dragon.getY(), point.z);
         AABB descent = this.bodyBox().move(point.subtract(this.dragon.position())).expandTowards(0.0D, above.y - point.y, 0.0D);
         return this.loaded(descent) && !this.touchesBlocks(descent) && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).containsAnyLiquid(descent) && this.corridor(above) ? above : null;
      }
   }

   private Vec3 findLanding(Vec3 anchor, double minimumY, boolean indoorArrival) {
      BlockPos center = BlockPos.containing(anchor);
      CollisionContext collision = CollisionContext.of(this.dragon);
      Vec3 best = null;
      double bestScore = Double.POSITIVE_INFINITY;
      int radius = indoorArrival ? 6 : 2;

      for(int x = -radius; x <= radius; ++x) {
         for(int z = -radius; z <= radius; ++z) {
            if (indoorArrival || this.ridden || !(anchor.distanceToSqr(this.dragon.position()) > 1.0D) || x * x + z * z >= 4) {
               BlockPos top = center.offset(x, 1, z);
               if (com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunkAt(top) && (!indoorArrival || this.exposed(top))) {
                  int drop = this.requestedLanding ? 18 : 3;

                  for(int depth = 0; depth <= drop; ++depth) {
                     BlockPos support = top.below(depth + 1);
                     if (com.example.dragonmaid.util.DragonLevels.of(this.dragon).isOutsideBuildHeight(support)) {
                        break;
                     }

                     BlockState state = com.example.dragonmaid.util.DragonLevels.of(this.dragon).getBlockState(support);
                     if (!state.getFluidState().isEmpty()) {
                        break;
                     }

                     VoxelShape shape = state.getCollisionShape(com.example.dragonmaid.util.DragonLevels.of(this.dragon), support, collision);
                     if (!shape.isEmpty()) {
                        double y = (double)support.getY() + shape.max(Axis.Y);
                        if (y < minimumY || indoorArrival && y > this.dragon.getY()) {
                           break;
                        }

                        Vec3 point = new Vec3((double)support.getX() + 0.5D, y, (double)support.getZ() + 0.5D);
                        BlockPos feet = BlockPos.containing(point.add(0.0D, 0.01D, 0.0D));
                        AABB box = this.bodyBox().move(point.subtract(this.dragon.position()));
                        if (!this.loaded(box.inflate(1.0D, 0.0D, 1.0D))) {
                           break;
                        }

                        BlockPathTypes path = HumanoidHazards.pathType(this.dragon, com.example.dragonmaid.util.DragonLevels.of(this.dragon), feet.getX(), feet.getY(), feet.getZ(), WalkNodeEvaluator.getBlockPathTypeStatic(com.example.dragonmaid.util.DragonLevels.of(this.dragon), feet.mutable()));
                        double score = point.distanceToSqr(this.dragon.position());
                        if (path != BlockPathTypes.DAMAGE_OTHER && path != BlockPathTypes.DAMAGE_FIRE && path != BlockPathTypes.DANGER_OTHER && path != BlockPathTypes.DANGER_FIRE && path != BlockPathTypes.BLOCKED && score < bestScore && this.clear(point) && com.example.dragonmaid.util.DragonLevels.of(this.dragon).getBlockCollisions(this.dragon, box.move(0.0D, -0.01D, 0.0D)).iterator().hasNext() && (!indoorArrival || this.indoorLandingApproach(point) != null)) {
                           best = point;
                           bestScore = score;
                        }
                        break;
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private AABB bodyBox() {
      Entity seat = this.dragon.getFirstPassenger();
      if (seat instanceof Player pilot) {
         double var5 = HumanoidGroundMount.seatHeight(this.dragon);
         AABB passenger = pilot.getBoundingBox().move(this.dragon.getX() - pilot.getX(), this.dragon.getY() + var5 - pilot.getY(), this.dragon.getZ() - pilot.getZ());
         return this.dragon.getBoundingBox().minmax(passenger);
      } else {
         return this.dragon.getBoundingBox();
      }
   }

   private boolean clear(Vec3 point) {
      Vec3 offset = point.subtract(this.dragon.position());
      AABB box = this.bodyBox().move(offset);
      return this.loaded(box) && !this.touchesBlocks(box) && com.example.dragonmaid.util.DragonLevels.of(this.dragon).getEntityCollisions(this.dragon, this.dragon.getBoundingBox().move(offset)).isEmpty() && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).containsAnyLiquid(box);
   }

   private boolean loaded(AABB box) {
      Level level = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
      return box.minY >= (double)level.getMinBuildHeight() && box.maxY <= (double)level.getMaxBuildHeight() && level.getWorldBorder().isWithinBounds(box) && level.hasChunksAt(Mth.floor(box.minX), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxZ));
   }

   private boolean touchesBlocks(AABB box) {
      return com.example.dragonmaid.util.DragonLevels.of(this.dragon).getBlockCollisions(this.dragon, box).iterator().hasNext();
   }

   private boolean hasFooting() {
      AABB box = this.dragon.getBoundingBox();
      AABB feet = new AABB(box.minX, box.minY - 0.02D, box.minZ, box.maxX, box.minY, box.maxZ);
      return this.loaded(feet) && com.example.dragonmaid.util.DragonLevels.of(this.dragon).getBlockCollisions(this.dragon, feet).iterator().hasNext();
   }

   private void change(HumanoidFlight.Phase next) {
      if (phase(this.dragon) != next) {
         int tick = (int)com.example.dragonmaid.util.DragonLevels.of(this.dragon).getGameTime() & 32767;
         ((HumanoidFlight.Access)this.dragon).dragonmaid$flightData(tick << 3 | next.ordinal());
      }

   }

   public interface Access {
      int dragonmaid$flightData();

      void dragonmaid$flightData(int var1);

      HumanoidFlight dragonmaid$flightControl();
   }

   public static enum Phase {
      GROUND,
      TAKEOFF,
      AIR,
      LANDING,
      TOUCHDOWN;

      private static final HumanoidFlight.Phase[] VALUES = values();

      private Phase() {
      }

      public static HumanoidFlight.Phase decode(int value) {
         return value >= 0 && value < VALUES.length ? VALUES[value] : GROUND;
      }

      public boolean airborne() {
         return this == TAKEOFF || this == AIR || this == LANDING;
      }
   }
}
