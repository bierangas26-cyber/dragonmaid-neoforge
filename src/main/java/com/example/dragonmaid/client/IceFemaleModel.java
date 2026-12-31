package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.AirTridentThrow;
import com.example.dragonmaid.combat.BladeMotion;
import com.example.dragonmaid.combat.DragonShield;
import com.example.dragonmaid.combat.HumanoidIdleLook;
import com.example.dragonmaid.combat.HumanoidMeleeTiming;
import com.example.dragonmaid.combat.HumanoidRoar;
import com.example.dragonmaid.config.DragonMaidClientConfig;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidGroundMount;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

final class IceFemaleModel extends GeoModel<IceFemaleAnimatable> {
   private static final String[] CARRYING_BONES = new String[]{"Waist", "Head", "Body", "Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left", "wing_right", "wing_tip_right", "wing_hand_right", "wing_left", "wing_tip_left", "wing_hand_left", "tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6"};
   private static final ResourceLocation[] SHARED_ANIMATIONS = new ResourceLocation[]{asset("animations/shared/dragon_shared.idle_walk.animation.json"), asset("animations/shared/dragon_shared.legacy_tail.animation.json"), asset("animations/shared/dragon_shared.breath_followup.animation.json"), asset("animations/breath/fire_ice/dragon_fire_ice.breath_first.animation.json"), asset("animations/shared/dragon_shared.tail_sweep.animation.json"), asset("animations/shared/dragon_shared.rescue_giant_tail.animation.json"), asset("animations/shared/dragon_shared.armed_tail_spin.animation.json"), asset("animations/shared/dragon_shared.waterfowl_blade_tail.animation.json"), asset("animations/shared/dragon_lightning.wing_thrust.animation.json"), asset("animations/shared/dragon_shared.claw_combo.animation.json"), asset("animations/shared/dragon_shared.sword_combo.animation.json"), asset("animations/shared/dragon_shared.hover_fall_land.animation.json"), asset("animations/shared/dragon_shared.flight_movement.animation.json"), asset("animations/shared/dragon_female.bridal_poses.animation.json")};
   private static final String[] LOWER_ARMS = new String[]{"arm_lower_right", "arm_lower_left", "hand_right", "hand_left"};
   private static final String[] FLYING_CARRY_ARMS = new String[]{"Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left"};
   private static final String[] FLYING_GUARD_BONES = new String[]{"Chest", "Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left"};
   private static final String[] FLIGHT_DIRECTIONS = new String[]{"fly_forward", "fly_backward", "fly_left", "fly_right"};
   private static final String[] TAIL = new String[]{"tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6"};
   private static final String[] BREATH_LEGS = new String[]{"Root", "Right Leg", "Left Leg", "leg_lower_right", "leg_lower_left", "foot_right", "foot_left"};
   private static final String[] WATER_BREATH_BONES = new String[]{"Waist", "Chest", "Head", "Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left", "wing_right", "wing_tip_right", "wing_left", "wing_tip_left"};
   private static final int PLAYER_CARRY_POSE = 600;
   private static final int DRAGON_CARRY_POSE = 601;
   private static final int FLYING_CARRY_POSE = 630;
   private final FemaleDragonAssets assets;
   private final int stage;
   private final ResourceLocation[] animationFallbacks;
   private final HumanoidModel<EntityDragonBase> vanillaPose;
   private SharedAnimationPose rig;
   WardrobeWings.Rest wingRest;
   private float[] targetPose;
   private float[] walkPose;
   private float[] eyePose;
   private float[] legacyTailPose;
   private float[] legacyTailWalkPose;
   private final Map<EntityDragonBase, SharedAnimationPose.Transition> transitions = new WeakHashMap();
   private final Map<EntityDragonBase, BreathPoseLayer> breathLayers = new WeakHashMap();
   private final Map<EntityDragonBase, SitTimeline> sitting = new WeakHashMap();
   private final Map<EntityDragonBase, FemaleLifeTimeline> life = new WeakHashMap();
   private final Map<EntityDragonBase, LightningBreathTimeline> lightningBreath = new WeakHashMap();
   private final Map<EntityDragonBase, ForgeBreathTimeline> forgeBreath = new WeakHashMap();
   private final Map<EntityDragonBase, IceFemaleModel.SitSupport> sitSupports = new WeakHashMap();
   private boolean heldItemsStowed;
   private boolean tridentPose;
   private boolean airTridentPose;
   private boolean airTridentReleased;
   private float tridentGripZ;
   private BakedGeoModel checkedFinModel;

   boolean heldItemsStowed() {
      return this.heldItemsStowed;
   }

   void setHeldItemsStowed(boolean stowed) {
      this.heldItemsStowed = stowed;
   }

   boolean tridentPose() {
      return this.tridentPose;
   }

   boolean airTridentPose() {
      return this.airTridentPose;
   }

   boolean airTridentReleased() {
      return this.airTridentReleased;
   }

   float tridentGripZ() {
      return this.tridentGripZ;
   }

   boolean lightningBreathFinishing(IceFemaleAnimatable animatable, EntityDragonBase dragon, float partial) {
      LightningBreathTimeline timeline = (LightningBreathTimeline)this.lightningBreath.get(dragon);
      return timeline != null && timeline.finishing((double)((float)dragon.tickCount + partial), HumanoidMotion.get(dragon).generation(), this.getAnimation(animatable, this.assets.breathPrefix + ".breath_end").length());
   }

   private static boolean carryPose(int mode) {
      return mode == 600 || mode == 601 || mode >= 630 && mode <= 630 + HumanoidFlight.Phase.TOUCHDOWN.ordinal();
   }

   IceFemaleModel(EntityRendererProvider.Context context, FemaleDragonAssets assets, int stage) {
      this.assets = assets;
      this.stage = stage;
      ArrayList<ResourceLocation> resources = new ArrayList(List.of(SHARED_ANIMATIONS));
      resources.add(assets.sitResource);
      if (assets.lifeResource != null) {
         resources.add(assets.lifeResource);
      }

      if (assets.breathResource != null) {
         resources.add(assets.breathResource);
      }

      if (assets.species.equals("ice")) {
         resources.add(asset("animations/water/dragon_ice_stage" + (3 + FemaleDragonAssets.stageIndex(stage)) + ".swim_tail.animation.json"));
      }

      resources.add(asset("animations/water/dragon_" + this.waterIdleSpecies() + ".water_idle.animation.json"));
      if (assets.species.equals("fire")) {
         resources.add(asset("animations/combat/fire/dragon_axe.combo.animation.json"));
      }

      if (assets.species.equals("ice")) {
         resources.add(asset("animations/combat/ice/dragon_ice.trident.animation.json"));
         resources.add(asset("animations/combat/ice/dragon_ice.trident.air.animation.json"));
      }

      if (assets.species.equals("lightning")) {
         resources.add(asset("animations/combat/lightning/dragon_longsword.animation.json"));
         resources.add(PlayerKatanaPose.DRAGON_KATANA);
      }

      this.animationFallbacks = (ResourceLocation[])resources.toArray((x$0) -> new ResourceLocation[x$0]);
      this.vanillaPose = HumanoidDragonRenderer.createPoseModel(context, !assets.male, false);
   }

   private String waterIdleSpecies() {
      return this.assets.species.equals("ice") ? "fire" : this.assets.species;
   }

   public BakedGeoModel getBakedModel(ResourceLocation location) {
      BakedGeoModel baked = super.getBakedModel(location);
      if (this.assets.species.equals("ice") && location.equals(this.assets.model(this.stage)) && baked != this.checkedFinModel) {
         baked.getBone("tail_6").ifPresent((bone) -> {
            for(GeoCube cube : bone.getCubes()) {
               removeDuplicateFinFace(cube);
            }

         });
         this.checkedFinModel = baked;
      }

      return baked;
   }

   private static void removeDuplicateFinFace(GeoCube cube) {
      if (cube.size().y() == 0.0D && cube.inflate() == 0.0D && !(cube.size().x() <= 0.0D) && !(cube.size().z() <= 0.0D)) {
         GeoQuad[] quads = cube.quads();
         GeoQuad up = null;
         int downIndex = -1;

         for(int i = 0; i < quads.length; ++i) {
            if (quads[i] != null) {
               if (quads[i].direction() == Direction.UP) {
                  up = quads[i];
               }

               if (quads[i].direction() == Direction.DOWN) {
                  downIndex = i;
               }
            }
         }

         if (up != null && downIndex >= 0) {
            GeoQuad down = quads[downIndex];
            if (up.vertices().length == down.vertices().length) {
               for(GeoVertex vertex : up.vertices()) {
                  boolean same = false;

                  for(GeoVertex other : down.vertices()) {
                     if (vertex.position().equals(other.position()) && Float.compare(vertex.texU(), other.texU()) == 0 && Float.compare(vertex.texV(), other.texV()) == 0) {
                        same = true;
                        break;
                     }
                  }

                  if (!same) {
                     return;
                  }
               }

               quads[downIndex] = null;
            }
         }
      }
   }

   private static ResourceLocation asset(String path) {
      return new ResourceLocation("dragonmaid", path);
   }

   public ResourceLocation getModelResource(IceFemaleAnimatable animatable) {
      return this.assets.model(this.stage);
   }

   public ResourceLocation getTextureResource(IceFemaleAnimatable animatable) {
      return this.assets.texture(this.stage, 0);
   }

   public ResourceLocation getAnimationResource(IceFemaleAnimatable animatable) {
      return this.assets.sleepResource;
   }

   public ResourceLocation[] getAnimationResourceFallbacks(IceFemaleAnimatable animatable) {
      return this.animationFallbacks;
   }

   void clearWorldState() {
      this.heldItemsStowed = false;
      this.tridentPose = false;
      this.wingRest = null;
      this.airTridentPose = false;
      this.airTridentReleased = false;
      this.tridentGripZ = 0.0F;
      this.transitions.clear();
      this.breathLayers.clear();
      this.sitting.clear();
      this.life.clear();
      this.lightningBreath.clear();
      this.forgeBreath.clear();
      this.sitSupports.clear();
      this.rig = null;
      this.targetPose = this.walkPose = this.eyePose = this.legacyTailPose = this.legacyTailWalkPose = null;
   }

   public void setCustomAnimations(IceFemaleAnimatable animatable, long instanceId, AnimationState<IceFemaleAnimatable> state) {
      this.wingRest = null;
      this.tridentPose = false;
      this.airTridentPose = false;
      this.airTridentReleased = false;
      this.tridentGripZ = 0.0F;
      EntityDragonBase dragon = (EntityDragonBase)state.getData(DataTickets.ENTITY);
      boolean mounted = HumanoidGroundMount.active(dragon);
      HumanoidFlight.Phase flight = HumanoidFlight.phase(dragon);
      boolean flightPose = flight != HumanoidFlight.Phase.GROUND;
      Collection<CoreGeoBone> bones = this.getAnimationProcessor().getRegisteredBones();
      if (this.rig == null || !this.rig.matches(bones)) {
         this.rig = new SharedAnimationPose(bones);
         this.targetPose = this.rig.buffer();
         this.walkPose = this.rig.buffer();
         this.eyePose = this.rig.buffer();
         this.legacyTailPose = this.rig.buffer();
         this.legacyTailWalkPose = this.rig.buffer();
         this.transitions.clear();
         this.breathLayers.clear();
         this.sitting.clear();
         this.life.clear();
         this.lightningBreath.clear();
         this.forgeBreath.clear();
         this.sitSupports.clear();
      }

      LocomotionMotion motion = HumanoidMotion.get(dragon);
      HumanoidFallTimeline falling = motion.falling();
      BreathTimeline.Frame breath = ClientBreathAnimations.frame(dragon, state.getPartialTick());
      TailSweepTimeline.Frame tailSweep = ClientTailSweepAnimations.frame(dragon, state.getPartialTick());
      double time = (double)((float)dragon.tickCount + state.getPartialTick());
      Animation injuryEnter = this.getAnimation(animatable, this.assets.sitPrefix + ".injury_enter");
      Animation injuryBreath = this.getAnimation(animatable, this.assets.sitPrefix + ".injury_breath");
      Animation dying = this.getAnimation(animatable, this.assets.sitPrefix + ".death");
      Animation injuryExit = this.getAnimation(animatable, this.assets.sitPrefix + ".injury_exit");
      boolean sleepPose = Boolean.TRUE.equals(state.getData(IceFemaleAnimatable.SLEEP_POSE));
      boolean waterPose = HumanoidWater.active(dragon) || HumanoidFlight.swimsInLava(dragon);
      boolean submerged = HumanoidWater.submerged(dragon);
      int action = DragonForms.state(dragon).dragonmaid$getAction();
      if (action == 15) {
         action = 0;
      }

      boolean airThrow = this.assets.species.equals("ice") && action == 14;
      BladeMotion.Frame blade = this.assets.species.equals("lightning") ? BladeMotion.frame(dragon, state.getPartialTick()) : null;
      Animation bladeClip = blade == null ? null : this.getAnimation(animatable, blade.clip());
      long worldTick = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
      HumanoidMeleeTiming melee = action == 1 ? HumanoidMeleeTiming.decode(DragonForms.state(dragon).dragonmaid$getMeleeMotion(), worldTick) : null;
      BreathTimeline.Frame forgeFrame = null;
      if (this.assets.breathResource == null) {
         boolean forgeInterrupt = tailSweep != null || sleepPose || dragon.isSleeping() || dragon.isModelDead() || dragon.isPassenger() || action == 1 || action == 2 || action == 3 || action == 5 || dragon.getAttackAnim(state.getPartialTick()) > 0.0F || HumanoidRoar.isRoaring(dragon);
         forgeFrame = ((ForgeBreathTimeline)this.forgeBreath.computeIfAbsent(dragon, (ignored) -> new ForgeBreathTimeline())).update(time, action == 4, forgeInterrupt, motion.generation());
         if (forgeFrame != null) {
            breath = forgeFrame;
         }
      }

      boolean compactBreath = breath != null && (melee != null || breath.melee() && breath.weight() > 0.0F) && action != 4;
      if (compactBreath && (action == 2 || action == 3)) {
         action = 0;
      }

      boolean seatedForge = this.assets.breathResource == null && (action == 4 || forgeFrame != null);
      LightningBreathTimeline.Frame lightning = null;
      if (this.assets.breathResource != null) {
         boolean interrupt = bladeClip != null || DragonShield.isRaised(dragon) || compactBreath || tailSweep != null || sleepPose || dragon.isSleeping() || dragon.isModelDead() || dragon.isPassenger() || !waterPose && DragonForms.isSeated(dragon) && action != 4 || action == 1 || action == 5 || dragon.getAttackAnim(state.getPartialTick()) > 0.0F || HumanoidRoar.isRoaring(dragon);
         lightning = ((LightningBreathTimeline)this.lightningBreath.computeIfAbsent(dragon, (ignored) -> new LightningBreathTimeline())).update(time, action == 2 || action == 3 || action == 4, interrupt, motion.generation(), this.getAnimation(animatable, this.assets.breathPrefix + ".breath_start").length(), this.getAnimation(animatable, this.assets.breathPrefix + ".breath_loop").length(), this.getAnimation(animatable, this.assets.breathPrefix + ".breath_end").length());
      }

      boolean lightningPose = lightning != null && lightning.active();
      boolean fallPose = falling.phase() != HumanoidFallTimeline.Phase.NONE && !waterPose && !lightningPose && (breath == null || breath.weight() <= 0.0F) && action == 0 && dragon.getAttackAnim(state.getPartialTick()) <= 0.0F && !HumanoidRoar.isRoaring(dragon) && !DragonShield.isRaised(dragon);
      Animation sitEnter = this.getAnimation(animatable, this.assets.sitPrefix + ".sit_enter");
      Animation sitLoop = this.getAnimation(animatable, this.assets.sitPrefix + ".sit");
      Animation sitExit = this.getAnimation(animatable, this.assets.sitPrefix + ".sit_exit");
      boolean sitInterrupted = tailSweep != null || sleepPose || dragon.isSleeping() || dragon.isModelDead() || dragon.hurtTime > 0 || !this.hasSitSupport(dragon) || dragon.isInWaterOrBubble() || dragon.isInLava() || dragon.isPassenger() || mounted || fallPose || flightPose || action != 0 && !seatedForge || dragon.getAttackAnim(state.getPartialTick()) > 0.0F || HumanoidRoar.isRoaring(dragon) || lightningPose || !seatedForge && this.assets.breathResource == null && breath != null && breath.weight() > 0.0F || !DragonForms.isSeated(dragon) && motion.weight(1.0F) > 0.1F;
      FemaleLifeTimeline.Frame lifeFrame = ((FemaleLifeTimeline)this.life.computeIfAbsent(dragon, (ignored) -> new FemaleLifeTimeline())).update(time, dragon.isModelDead(), HumanoidLife.isInjured(dragon), dragon.modelDeadProgress < 20.0F, motion.generation(), injuryEnter.length(), injuryBreath.length(), dying.length(), injuryExit.length(), DragonForms.isSeated(dragon) && !sitInterrupted);
      boolean recovering = lifeFrame.phase() == FemaleLifeTimeline.Phase.RECOVERING;
      SitTimeline sitTimeline = (SitTimeline)this.sitting.computeIfAbsent(dragon, (ignored) -> new SitTimeline());
      if (lifeFrame.resumeSeated() || Boolean.TRUE.equals(state.getData(IceFemaleAnimatable.RESUME_SEATED))) {
         sitTimeline.resumeLoop();
      }

      SitTimeline.Frame sit = sitTimeline.update(time, DragonForms.isSeated(dragon), sitInterrupted || recovering, motion.generation(), sitEnter.length(), sitLoop.length(), sitExit.length());
      this.heldItemsStowed = sleepPose || sit.active();
      if (!sleepPose) {
         animatable.rememberSeatedPose(dragon, sit.active() && sit.phase() != SitTimeline.Phase.EXIT, motion.generation());
      }

      this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(!sleepPose && !sit.active() && !dragon.isModelDead() && !recovering));
      boolean locomotionEyes = false;
      int mode;
      if (sleepPose) {
         AnimationController armedEyelids = state.getController();
         if (armedEyelids instanceof IceFemaleAnimatable.SleepController) {
            IceFemaleAnimatable.SleepController clock = (IceFemaleAnimatable.SleepController)armedEyelids;
            this.wingRest = clock.wings(this.assets.kneelingSleep());
         }

         this.rig.capture(this.targetPose);
         mode = 2;
      } else if (!dragon.isModelDead() && !recovering) {
         if (!flightPose && !airThrow) {
            if (tailSweep != null) {
               double segment = tailSweep.motion().segmentStart(tailSweep.tick());
               this.rig.sampleOnce(this.getAnimation(animatable, tailSweep.motion().animation(segment)), tailSweep.tick() - segment, this.targetPose);
               if (tailSweep.weight() < 1.0F) {
                  this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.walkPose);
                  if (tailSweep.armed()) {
                     this.rig.set(this.walkPose, "sleep_eyelids", 7, 0.0F);
                  }

                  SharedAnimationPose.mix(this.walkPose, this.targetPose, tailSweep.weight(), this.targetPose);
               }

               this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(true));
               mode = Integer.MAX_VALUE;
            } else if (bladeClip != null) {
               if (blade.loop()) {
                  this.rig.sample(bladeClip, blade.ticks(), this.targetPose);
               } else {
                  this.rig.sampleOnce(bladeClip, blade.ticks(), this.targetPose);
               }

               if (action == 7 || action == 8) {
                  this.mixWalkingLegs(animatable, motion, state.getPartialTick(), dragon);
               }

               this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(true));
               mode = 2147483645;
            } else if (melee != null) {
               HumanoidMeleeTiming.Frame frame = melee.frame(worldTick, state.getPartialTick());
               this.tridentPose = melee.trident();
               if (this.tridentPose) {
                  this.tridentGripZ = TridentGrip.offset(frame.clip(), frame.tick());
               }

               this.rig.sampleOnce(this.getAnimation(animatable, frame.clip()), frame.tick(), this.targetPose);
               if (frame.weight() < 1.0F) {
                  float weight = Mth.clamp(frame.weight(), 0.0F, 1.0F);
                  this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.walkPose);
                  SharedAnimationPose.mix(this.walkPose, this.targetPose, weight * weight * (3.0F - 2.0F * weight), this.targetPose);
               }

               if (!melee.throwingTrident()) {
                  this.mixWalkingLegs(animatable, motion, state.getPartialTick(), dragon);
               } else {
                  this.aimThrowPose(dragon, state.getPartialTick(), (double)((float)(worldTick - melee.start()) + state.getPartialTick()), melee.hitTick(), this.targetPose);
               }

               this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(true));
               mode = 2147483646;
            } else if (fallPose) {
               HumanoidFallTimeline.Phase phase = falling.phase();
               Animation clip = this.getAnimation(animatable, phase.clip);
               double age = falling.age(state.getPartialTick());
               if (phase == HumanoidFallTimeline.Phase.FALL) {
                  this.rig.sample(clip, age, this.targetPose);
               } else {
                  this.rig.sampleOnce(clip, age, this.targetPose);
               }

               if (phase == HumanoidFallTimeline.Phase.LAND || phase == HumanoidFallTimeline.Phase.RECOVER) {
                  this.mixWalkingLegs(animatable, motion, state.getPartialTick(), dragon);
               }

               this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(true));
               short var123;
               switch (phase) {
                  case ENTER:
                  case FALL:
                     var123 = 610;
                     break;
                  case BRACE:
                     var123 = 611;
                     break;
                  default:
                     var123 = 612;
               }

               mode = var123;
            } else if (sit.active()) {
               Animation var124;
               switch (sit.phase()) {
                  case ENTER:
                     var124 = sitEnter;
                     break;
                  case LOOP:
                     var124 = sitLoop;
                     break;
                  case EXIT:
                     var124 = sitExit;
                     break;
                  default:
                     throw new IllegalStateException("Inactive sitting pose");
               }

               Animation animation = var124;
               this.wingRest = WardrobeWings.Rest.of(animation, sit.tick());
               if (sit.phase() == SitTimeline.Phase.LOOP) {
                  this.rig.sample(animation, sit.tick(), this.targetPose);
               } else {
                  this.rig.sampleOnce(animation, sit.tick(), this.targetPose);
               }

               if (seatedForge && forgeFrame != null) {
                  ((BreathPoseLayer)this.breathLayers.computeIfAbsent(dragon, (ignored) -> new BreathPoseLayer(this.rig))).apply(this.rig, this.getAnimation(animatable, "animation.dragon_fire_ice.breath_first"), this.getAnimation(animatable, "animation.dragon_shared.breath_followup"), forgeFrame, (double)((float)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + state.getPartialTick()), this.targetPose);
                  EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
                  this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F) * forgeFrame.weight());
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F) * forgeFrame.weight());
               } else if (!seatedForge && sit.phase() == SitTimeline.Phase.LOOP && HumanoidIdleLook.seatedGlance(dragon) && (breath == null || breath.weight() <= 0.0F)) {
                  EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
                  this.rig.add(this.targetPose, "Head", 0, Mth.clamp(head.headPitch(), -25.0F, 25.0F) * ((float)Math.PI / 180F));
                  this.rig.add(this.targetPose, "Head", 1, Mth.clamp(head.netHeadYaw(), -45.0F, 45.0F) * ((float)Math.PI / 180F));
               }

               mode = 100 + sit.revision();
            } else if (waterPose) {
               boolean swimming = HumanoidWater.canDive(dragon) && submerged && !dragon.onGround();
               if (swimming) {
                  this.rig.reset(this.targetPose);
                  EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
                  boolean idleSwimLook = DragonForms.state(dragon).dragonmaid$isIdleLooking() && action == 0 && !lightningPose && breath == null && !dragon.isBreathingFire() && !HumanoidRoar.isRoaring(dragon) && dragon.getAttackAnim(state.getPartialTick()) <= 0.0F;
                  this.vanillaPose.attackTime = 0.0F;
                  this.vanillaPose.young = false;
                  this.vanillaPose.prepareMobModel(dragon, state.getLimbSwing(), state.getLimbSwingAmount(), state.getPartialTick());
                  this.vanillaPose.swimAmount = 1.0F;
                  this.vanillaPose.setupAnim(dragon, state.getLimbSwing(), state.getLimbSwingAmount(), (float)time, -head.netHeadYaw(), -head.headPitch());
                  this.vanillaPose.head.xRot = (-(float)Math.PI / 4F) - (idleSwimLook ? head.headPitch() * ((float)Math.PI / 180F) : 0.0F);
                  this.copyPose("Head", this.vanillaPose.head, 0.0F, 0.0F, 0.0F);
                  this.copyPose("Body", this.vanillaPose.body, 0.0F, 0.0F, 0.0F);
                  this.copyPose("Right Arm", this.vanillaPose.rightArm, -5.0F, 2.0F, 0.0F);
                  this.copyPose("Left Arm", this.vanillaPose.leftArm, 5.0F, 2.0F, 0.0F);
                  this.copyPose("Right Leg", this.vanillaPose.rightLeg, -1.9F, 12.0F, 0.0F);
                  this.copyPose("Left Leg", this.vanillaPose.leftLeg, 1.9F, 12.0F, 0.0F);
                  SwimPose.root(this.rig, this.targetPose, idleSwimLook ? 0.0F : Mth.lerp(state.getPartialTick(), dragon.xRotO, dragon.getXRot()));
                  Animation swimTail = this.getAnimation(animatable, "animation.dragon_ice.swim_tail");
                  if (swimTail != null) {
                     this.rig.sample(swimTail, time, this.walkPose);

                     for(String bone : TAIL) {
                        this.rig.mixBone(bone, this.walkPose, 1.0F, this.targetPose);
                     }
                  }

                  mode = idleSwimLook ? 32 : 30;
               } else {
                  boolean waterIdle = !dragon.onGround() && action == 0 && !lightningPose && breath == null && !dragon.isBreathingFire() && !HumanoidRoar.isRoaring(dragon) && dragon.getAttackAnim(state.getPartialTick()) <= 0.0F;
                  Animation waterIdleAnimation = waterIdle ? this.getAnimation(animatable, "animation.dragon_" + this.waterIdleSpecies() + ".water_idle") : null;
                  waterIdle = waterIdleAnimation != null;
                  this.rig.sample(waterIdle ? waterIdleAnimation : this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.targetPose);
                  if (waterIdle) {
                     this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(false));
                  }

                  float tailWeight = !lightningPose && action != 1 && action != 5 && (breath != null || action != 2 && action != 3 && action != 4) && !(dragon.getAttackAnim(state.getPartialTick()) > 0.0F) && !HumanoidRoar.isRoaring(dragon) ? (breath == null ? 0.0F : breath.weight()) : 1.0F;
                  if (tailWeight > 0.0F) {
                     this.restoreLegacyTailX(animatable, time, 0.0D, 0.0F, tailWeight);
                  }

                  EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
                  this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F));
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F));
                  mode = waterIdle ? 33 : 31;
               }

               for(int i = 0; i < TAIL.length; ++i) {
                  this.rig.add(this.targetPose, TAIL[i], 1, motion.tailRadians(i, state.getPartialTick()));
               }

               EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
               if (lightningPose) {
                  String var125 = this.assets.breathPrefix;
                  String var127;
                  switch (lightning.phase()) {
                     case START:
                        var127 = ".breath_start";
                        break;
                     case LOOP:
                        var127 = ".breath_loop";
                        break;
                     case END:
                        var127 = ".breath_end";
                        break;
                     default:
                        throw new IllegalStateException("Inactive lightning pose");
                  }

                  Animation animation = this.getAnimation(animatable, var125 + var127);
                  this.rig.sampleOnce(animation, lightning.tick(), this.walkPose);

                  for(String bone : WATER_BREATH_BONES) {
                     this.rig.mixBone(bone, this.walkPose, 1.0F, this.targetPose);
                  }

                  this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F) + (swimming ? ((float)Math.PI / 2F) + dragon.getXRot() * ((float)Math.PI / 180F) : 0.0F));
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F));
               } else if (this.assets.breathResource == null && !compactBreath && breath != null && (action == 0 || action == 2 || action == 3 || action == 4)) {
                  ((BreathPoseLayer)this.breathLayers.computeIfAbsent(dragon, (ignored) -> new BreathPoseLayer(this.rig))).apply(this.rig, this.getAnimation(animatable, "animation.dragon_fire_ice.breath_first"), this.getAnimation(animatable, "animation.dragon_shared.breath_followup"), breath, (double)((float)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + state.getPartialTick()), this.targetPose);
                  this.rig.add(this.targetPose, "Head", 0, (head.headPitch() * ((float)Math.PI / 180F) + (swimming ? ((float)Math.PI / 2F) + dragon.getXRot() * ((float)Math.PI / 180F) : 0.0F)) * breath.weight());
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F) * breath.weight());
               }
            } else if (lightningPose) {
               String var126 = this.assets.breathPrefix;
               String var128;
               switch (lightning.phase()) {
                  case START:
                     var128 = ".breath_start";
                     break;
                  case LOOP:
                     var128 = ".breath_loop";
                     break;
                  case END:
                     var128 = ".breath_end";
                     break;
                  default:
                     throw new IllegalStateException("Inactive lightning pose");
               }

               Animation animation = this.getAnimation(animatable, var126 + var128);
               this.rig.sampleOnce(animation, lightning.tick(), this.targetPose);
               EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
               this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F));
               this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F));
               if (!HumanoidMotion.groundMotion(dragon) && (!DragonForms.isSeated(dragon) || !dragon.onGround() || dragon.isInWaterOrBubble() || dragon.isInLava())) {
                  this.vanillaPose.attackTime = 0.0F;
                  this.vanillaPose.young = false;
                  this.vanillaPose.swimAmount = dragon.getSwimAmount(state.getPartialTick());
                  this.vanillaPose.prepareMobModel(dragon, state.getLimbSwing(), state.getLimbSwingAmount(), state.getPartialTick());
                  this.vanillaPose.setupAnim(dragon, state.getLimbSwing(), state.getLimbSwingAmount(), (float)time, -head.netHeadYaw(), -head.headPitch());

                  for(String bone : BREATH_LEGS) {
                     this.rig.resetBone(this.targetPose, bone);
                  }

                  this.copyPose("Right Leg", this.vanillaPose.rightLeg, -1.9F, 12.0F, 0.0F);
                  this.copyPose("Left Leg", this.vanillaPose.leftLeg, 1.9F, 12.0F, 0.0F);
               } else {
                  this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.walk"), motion.walkTick(state.getPartialTick()), this.walkPose);
                  float weight = motion.weight(state.getPartialTick());

                  for(String bone : BREATH_LEGS) {
                     this.rig.mixBone(bone, this.walkPose, weight * weight * (3.0F - 2.0F * weight), this.targetPose);
                  }
               }

               mode = 400 + lightning.revision();
            } else {
               boolean vanillaMovement = !HumanoidMotion.groundMotion(dragon);
               boolean managedBreath = this.assets.breathResource == null && !compactBreath && breath != null && (action == 0 || action == 2 || action == 3 || action == 4);
               boolean combatPose = action != 0 && !managedBreath || dragon.getAttackAnim(state.getPartialTick()) > 0.0F || HumanoidRoar.isRoaring(dragon);
               locomotionEyes = !vanillaMovement && !combatPose;
               EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
               if (vanillaMovement) {
                  this.rig.reset(this.targetPose);
                  mode = 1;
               } else {
                  float walkWeight = motion.weight(state.getPartialTick());
                  if (walkWeight == 0.0F) {
                     this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.targetPose);
                  } else if (walkWeight == 1.0F) {
                     this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.walk"), motion.walkTick(state.getPartialTick()), this.targetPose);
                  } else {
                     this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.targetPose);
                     this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.walk"), motion.walkTick(state.getPartialTick()), this.walkPose);
                     SharedAnimationPose.mix(this.targetPose, this.walkPose, walkWeight * walkWeight * (3.0F - 2.0F * walkWeight), this.targetPose);
                  }

                  for(int i = 0; i < TAIL.length; ++i) {
                     this.rig.add(this.targetPose, TAIL[i], 1, motion.tailRadians(i, state.getPartialTick()));
                  }

                  float tailWeight = combatPose ? 1.0F : (managedBreath ? breath.weight() : 0.0F);
                  if (tailWeight > 0.0F) {
                     this.restoreLegacyTailX(animatable, time, motion.walkTick(state.getPartialTick()), walkWeight, tailWeight);
                  }

                  mode = combatPose ? 10 + action : 0;
               }

               if (vanillaMovement || combatPose) {
                  float attackProgress = dragon.getAttackAnim(state.getPartialTick());
                  this.vanillaPose.attackTime = action == 1 && DragonForms.state(dragon).dragonmaid$isFastClaw() ? Math.min(1.0F, attackProgress * 1.2F) : attackProgress;
                  this.vanillaPose.young = false;
                  this.vanillaPose.swimAmount = dragon.getSwimAmount(state.getPartialTick());
                  float limb = vanillaMovement ? state.getLimbSwing() : 0.0F;
                  float amount = vanillaMovement ? state.getLimbSwingAmount() : 0.0F;
                  this.vanillaPose.prepareMobModel(dragon, limb, amount, state.getPartialTick());
                  this.vanillaPose.setupAnim(dragon, limb, amount, (float)time, -head.netHeadYaw(), -head.headPitch());
                  this.copyPose("Head", this.vanillaPose.head, 0.0F, 0.0F, 0.0F);
                  this.copyPose("Body", this.vanillaPose.body, 0.0F, 0.0F, 0.0F);
                  this.copyPose("Right Arm", this.vanillaPose.rightArm, -5.0F, 2.0F, 0.0F);
                  this.copyPose("Left Arm", this.vanillaPose.leftArm, 5.0F, 2.0F, 0.0F);

                  for(String name : LOWER_ARMS) {
                     this.rig.resetBone(this.targetPose, name);
                  }

                  if (vanillaMovement) {
                     this.copyPose("Right Leg", this.vanillaPose.rightLeg, -1.9F, 12.0F, 0.0F);
                     this.copyPose("Left Leg", this.vanillaPose.leftLeg, 1.9F, 12.0F, 0.0F);
                  }
               }

               if (managedBreath && !combatPose) {
                  ((BreathPoseLayer)this.breathLayers.computeIfAbsent(dragon, (ignored) -> new BreathPoseLayer(this.rig))).apply(this.rig, this.getAnimation(animatable, "animation.dragon_fire_ice.breath_first"), this.getAnimation(animatable, "animation.dragon_shared.breath_followup"), breath, (double)((float)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + state.getPartialTick()), this.targetPose);
               }

               if (!combatPose && !vanillaMovement) {
                  this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F));
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F));
               } else if (managedBreath && !combatPose && breath.weight() > 0.0F) {
                  this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F) * breath.weight());
                  this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F) * breath.weight());
               }
            }
         } else {
            if (flightPose) {
               this.sampleFlight(animatable, dragon, motion, flight, state.getPartialTick(), time);
            } else {
               this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, this.targetPose);
            }

            if (airThrow) {
               double age = AirTridentThrow.age(dragon, state.getPartialTick());
               this.rig.sampleOnce(this.getAnimation(animatable, "animation.dragon_ice.trident.air_throw"), age, this.walkPose);
               this.aimThrowPose(dragon, state.getPartialTick(), age, 13, this.walkPose);
               SharedAnimationPose.mix(this.targetPose, this.walkPose, AirTridentThrow.weight(age), this.targetPose);
               this.tridentPose = this.airTridentPose = true;
               this.airTridentReleased = age >= 13.0D;
               this.tridentGripZ = TridentGrip.offset("animation.dragon_ice.trident.air_throw", age);
            } else if (mounted && bladeClip != null) {
               if (blade.loop()) {
                  this.rig.sample(bladeClip, blade.ticks(), this.walkPose);
               } else {
                  this.rig.sampleOnce(bladeClip, blade.ticks(), this.walkPose);
               }

               for(String bone : FLYING_GUARD_BONES) {
                  this.rig.mixBone(bone, this.walkPose, 1.0F, this.targetPose);
               }
            } else if (flight == HumanoidFlight.Phase.AIR) {
               float weight = breath == null ? 0.0F : breath.weight();
               if (lightningPose) {
                  String var10002 = this.assets.breathPrefix;
                  String var10003;
                  switch (lightning.phase()) {
                     case START:
                        var10003 = ".breath_start";
                        break;
                     case LOOP:
                        var10003 = ".breath_loop";
                        break;
                     case END:
                        var10003 = ".breath_end";
                        break;
                     default:
                        var10003 = ".breath_loop";
                  }

                  Animation clip = this.getAnimation(animatable, var10002 + var10003);
                  this.rig.sampleOnce(clip, lightning.tick(), this.walkPose);
                  this.rig.addRotationFrom("Head", "Head", this.walkPose, 1.0F, this.targetPose);
                  weight = 1.0F;
               } else if (weight > 0.0F) {
                  this.rig.reset(this.walkPose);
                  ((BreathPoseLayer)this.breathLayers.computeIfAbsent(dragon, (ignored) -> new BreathPoseLayer(this.rig))).apply(this.rig, this.getAnimation(animatable, "animation.dragon_fire_ice.breath_first"), this.getAnimation(animatable, "animation.dragon_shared.breath_followup"), breath, time, this.walkPose);
                  this.rig.addRotationFrom("Head", "Head", this.walkPose, 1.0F, this.targetPose);
                  this.rig.addRotationFrom("Waist", "Body", this.walkPose, 0.3F, this.targetPose);
               }

               if (HumanoidFlight.autonomousInAir(dragon)) {
                  weight = 1.0F;
               }

               if (weight > 0.0F) {
                  EntityModelData head = (EntityModelData)state.getData(DataTickets.ENTITY_MODEL_DATA);
                  if (head != null) {
                     this.rig.add(this.targetPose, "Head", 0, head.headPitch() * ((float)Math.PI / 180F) * weight);
                     this.rig.add(this.targetPose, "Head", 1, head.netHeadYaw() * ((float)Math.PI / 180F) * weight);
                  }
               }
            }

            mode = airThrow ? 626 : 620 + flight.ordinal();
         }
      } else {
         Animation var10000;
         switch (lifeFrame.phase()) {
            case ENTER:
               var10000 = injuryEnter;
               break;
            case INJURED:
               var10000 = injuryBreath;
               break;
            case RECOVERING:
               var10000 = injuryExit;
               break;
            case DYING:
               var10000 = dying;
               break;
            default:
               var10000 = this.getAnimation(animatable, this.assets.sitPrefix + ".dead");
         }

         Animation clip = var10000;
         this.rig.sampleOnce(clip, lifeFrame.tick(), this.targetPose);
         mode = -100 - lifeFrame.revision();
      }

      if (!flightPose && compactBreath && bladeClip == null && tailSweep == null && !sleepPose && !sit.active() && !dragon.isModelDead() && !recovering && action != 5) {
         ((BreathPoseLayer)this.breathLayers.computeIfAbsent(dragon, (ignored) -> new BreathPoseLayer(this.rig))).applyMelee(this.rig, this.getAnimation(animatable, "animation.dragon_shared.breath_followup"), breath, this.targetPose);
      }

      if ((!flightPose || mounted) && DragonShield.isRaised(dragon) && action == 0 && melee == null && tailSweep == null && !sleepPose && !sit.active() && !recovering && !dragon.isModelDead() && (mounted || !lightningPose && (breath == null || breath.weight() <= 0.0F))) {
         this.rig.set(this.targetPose, "Left Arm", 0, 0.72F);
         this.rig.set(this.targetPose, "Left Arm", 1, -0.52F);
         this.rig.set(this.targetPose, "Left Arm", 2, 0.12F);
         this.rig.set(this.targetPose, "arm_lower_left", 0, 0.35F);
         this.rig.set(this.targetPose, "arm_lower_left", 1, 0.0F);
         this.rig.set(this.targetPose, "arm_lower_left", 2, 0.0F);
         this.rig.resetBone(this.targetPose, "hand_left");
         mode = 2147483645;
      }

      DragonMaidClientConfig.Appearance riding = mounted ? HumanoidRidingPose.appearance(dragon, state.getPartialTick()) : null;
      if (riding == DragonMaidClientConfig.Appearance.PLAYER_CARRIES_DRAGON) {
         this.rig.sampleOnce(this.getAnimation(animatable, "animation.dragon_female.bridal.being_carried"), 0.0D, this.targetPose);
         this.heldItemsStowed = true;
         mode = 600;
      } else if (riding == DragonMaidClientConfig.Appearance.DRAGON_CARRIES_PLAYER) {
         this.rig.sampleOnce(this.getAnimation(animatable, "animation.dragon_female.bridal.carry_player"), 0.0D, this.legacyTailWalkPose);

         for(String bone : flightPose ? FLYING_CARRY_ARMS : CARRYING_BONES) {
            this.rig.mixBone(bone, this.legacyTailWalkPose, 1.0F, this.targetPose);
         }

         this.heldItemsStowed = true;
         mode = flightPose ? 630 + flight.ordinal() : 601;
      }

      boolean armedEyelids = mode == Integer.MAX_VALUE && tailSweep.armed();
      if (armedEyelids) {
         this.rig.positionScale("sleep_eyelids", this.targetPose, this.eyePose);
      }

      SharedAnimationPose.Transition transition = (SharedAnimationPose.Transition)this.transitions.computeIfAbsent(dragon, (ignored) -> new SharedAnimationPose.Transition(this.targetPose.length));
      boolean changingCarry = mounted && carryPose(transition.mode()) != carryPose(mode);
      double actionAge = mode == Integer.MAX_VALUE ? tailSweep.age() : 0.0D;
      transition.apply(this.targetPose, mode, time, motion.generation(), this.assets.male, changingCarry ? Math.max(actionAge, 4.0D) : actionAge);
      if (armedEyelids) {
         this.rig.positionScale("sleep_eyelids", this.eyePose, this.targetPose);
      }

      if (!airThrow && melee == null && bladeClip == null && tailSweep == null && !fallPose && !waterPose && !sleepPose && !sit.active() && !dragon.isModelDead() && !recovering && !lightningPose) {
         BreathTimeline.EyeFrame eye = dragon.isModelDead() ? BreathTimeline.EyeFrame.OPEN : (this.assets.breathResource == null ? ClientBreathAnimations.eye(dragon, state.getPartialTick()) : BreathTimeline.EyeFrame.OPEN);
         if (!locomotionEyes || !(eye.weight() <= 0.0F) || this.assets.breathResource == null && breath != null && !(breath.weight() <= 0.0F)) {
            this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(eye.weight() <= 0.0F));
            this.rig.sampleOnce(this.getAnimation(animatable, eye.first() ? "animation.dragon_fire_ice.breath_first" : "animation.dragon_shared.breath_followup"), eye.tick(), this.eyePose);
            this.rig.eyelids(this.eyePose, eye.weight(), this.targetPose);
         } else {
            this.rig.sampleBone(this.getAnimation(animatable, "animation.dragon_shared.idle"), time, "sleep_eyelids", this.eyePose);
            this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(false));
            this.rig.eyelids(this.eyePose, 1.0F, this.targetPose);
         }
      }

      this.rig.apply(this.targetPose);
      if (armedEyelids) {
         this.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(bonex.getScaleY() <= 1.0E-4F));
      }

   }

   private void aimThrowPose(EntityDragonBase dragon, float partial, double age, int release, float[] pose) {
      float weight = Mth.clamp((float)Math.min(age / 3.0D, ((double)(release + 6) - age) / 6.0D), 0.0F, 1.0F);
      float pitch = -dragon.getViewXRot(partial) * ((float)Math.PI / 180F) * weight;
      this.rig.add(pose, "Head", 0, Mth.clamp(pitch, -1.25F, 1.25F));
      this.rig.rotateParentX(pose, "Right Arm", Mth.clamp(pitch, -0.9F, 0.9F));
   }

   private void sampleFlight(IceFemaleAnimatable animatable, EntityDragonBase dragon, LocomotionMotion motion, HumanoidFlight.Phase phase, float partial, double time) {
      double age = (double)((float)HumanoidFlight.phaseAge(dragon) + partial);
      if (phase != HumanoidFlight.Phase.TAKEOFF && phase != HumanoidFlight.Phase.TOUCHDOWN) {
         Animation hover = this.getAnimation(animatable, "animation.dragon_shared.hover");
         this.rig.sample(hover, time, this.targetPose);
         float x = motion.flightX(partial);
         float z = motion.flightZ(partial);
         float yaw = Mth.rotLerp(partial, dragon.yBodyRotO, dragon.yBodyRot) * ((float)Math.PI / 180F);
         float forward = -x * Mth.sin(yaw) + z * Mth.cos(yaw);
         float left = x * Mth.cos(yaw) + z * Mth.sin(yaw);
         float pace = (float)Math.max(0.08D, HumanoidFlight.cruiseSpeed(dragon));
         float weight = Mth.clamp((float)Math.hypot((double)forward, (double)left) / pace, 0.0F, 1.0F);
         if (!(weight < 0.02F)) {
            int forwardClip = forward >= 0.0F ? 0 : 1;
            int sideClip = left >= 0.0F ? 2 : 3;
            float mix = Math.abs(left) / (Math.abs(left) + Math.abs(forward));
            if (mix < 1.0F) {
               this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared." + FLIGHT_DIRECTIONS[forwardClip]), time, this.walkPose);
            }

            if (mix > 0.0F) {
               this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared." + FLIGHT_DIRECTIONS[sideClip]), time, this.legacyTailWalkPose);
               if (mix == 1.0F) {
                  System.arraycopy(this.legacyTailWalkPose, 0, this.walkPose, 0, this.walkPose.length);
               } else {
                  SharedAnimationPose.mix(this.walkPose, this.legacyTailWalkPose, mix, this.walkPose);
               }
            }

            SharedAnimationPose.mix(this.targetPose, this.walkPose, weight, this.targetPose);
         }
      } else {
         String clip = phase == HumanoidFlight.Phase.TAKEOFF ? "hover_enter" : (age < 9.0D ? "land" : "land_recover");
         this.rig.sampleOnce(this.getAnimation(animatable, "animation.dragon_shared." + clip), clip.equals("land_recover") ? age - 9.0D : age, this.targetPose);
         if (phase == HumanoidFlight.Phase.TOUCHDOWN) {
            this.mixWalkingLegs(animatable, motion, partial, dragon);
         }

      }
   }

   private void restoreLegacyTailX(IceFemaleAnimatable animatable, double idleTime, double walkTime, float walkWeight, float weight) {
      Animation idle = this.getAnimation(animatable, "animation.dragon_shared.idle_legacy_tail");
      Animation walk = this.getAnimation(animatable, "animation.dragon_shared.walk_legacy_tail");
      if (idle != null && walk != null) {
         if (walkWeight >= 1.0F) {
            this.rig.sample(walk, walkTime, this.legacyTailPose);
         } else {
            this.rig.sample(idle, idleTime, this.legacyTailPose);
            if (walkWeight > 0.0F) {
               this.rig.sample(walk, walkTime, this.legacyTailWalkPose);
               SharedAnimationPose.mix(this.legacyTailPose, this.legacyTailWalkPose, walkWeight * walkWeight * (3.0F - 2.0F * walkWeight), this.legacyTailPose);
            }
         }

         float blend = Mth.clamp(weight, 0.0F, 1.0F);

         for(String bone : TAIL) {
            this.rig.blendChannel(bone, 0, this.legacyTailPose, blend, this.targetPose);
         }

      }
   }

   private void mixWalkingLegs(IceFemaleAnimatable animatable, LocomotionMotion motion, float partialTick, EntityDragonBase dragon) {
      float weight = motion.weight(partialTick);
      if (!(weight <= 0.0F) && HumanoidMotion.groundMotion(dragon)) {
         this.rig.sample(this.getAnimation(animatable, "animation.dragon_shared.walk"), motion.walkTick(partialTick), this.walkPose);
         float blend = weight * weight * (3.0F - 2.0F * weight);

         for(String bone : BREATH_LEGS) {
            this.rig.mixBone(bone, this.walkPose, blend, this.targetPose);
         }

         this.rig.blendChannel("Waist", 4, this.walkPose, blend * 0.25F, this.targetPose);
      }
   }

   private void copyPose(String name, ModelPart part, float x, float y, float z) {
      this.rig.set(this.targetPose, name, 0, -part.xRot);
      this.rig.set(this.targetPose, name, 1, -part.yRot);
      this.rig.set(this.targetPose, name, 2, part.zRot);
      this.rig.set(this.targetPose, name, 3, part.x - x);
      this.rig.set(this.targetPose, name, 4, -(part.y - y));
      this.rig.set(this.targetPose, name, 5, part.z - z);
   }

   private boolean hasSitSupport(EntityDragonBase dragon) {
      if (dragon.onGround()) {
         return true;
      } else if (!DragonForms.isSeated(dragon)) {
         return false;
      } else {
         IceFemaleModel.SitSupport cached = (IceFemaleModel.SitSupport)this.sitSupports.get(dragon);
         if (cached == null || cached.tick() != dragon.tickCount) {
            AABB box = dragon.getBoundingBox();
            AABB feet = new AABB(box.minX + 0.02D, box.minY - 0.08D, box.minZ + 0.02D, box.maxX - 0.02D, box.minY + 0.01D, box.maxZ - 0.02D);
            cached = new IceFemaleModel.SitSupport(dragon.tickCount, com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockCollisions(dragon, feet).iterator().hasNext());
            this.sitSupports.put(dragon, cached);
         }

         return cached.supported();
      }
   }

   private static record SitSupport(int tick, boolean supported) {
   }
}
