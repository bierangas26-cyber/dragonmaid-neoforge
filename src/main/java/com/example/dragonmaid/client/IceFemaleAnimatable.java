package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.DataTicket;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

final class IceFemaleAnimatable implements GeoReplacedEntity {
   private static final boolean LIBRARY_INTERPOLATES = ((ModContainer)ModList.get().getModContainerById("geckolib").orElseThrow()).getModInfo().getVersion().compareTo(new DefaultArtifactVersion("4.8")) >= 0;
   static final DataTicket<Boolean> SLEEP_POSE = new DataTicket("dragonmaid_sleep_pose", Boolean.class);
   static final DataTicket<Boolean> RESUME_SEATED = new DataTicket("dragonmaid_resume_seated", Boolean.class);
   private final RawAnimation enter;
   private final RawAnimation sleep;
   private final RawAnimation exit;
   private final RawAnimation enterFromSit;
   private final RawAnimation exitToSit;
   private AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private Level level;
   private final FemaleDragonAssets assets;
   private final Map<EntityDragonBase, IceFemaleAnimatable.SeatedPose> seatedPoses = new WeakHashMap();

   IceFemaleAnimatable(FemaleDragonAssets assets) {
      this.assets = assets;
      this.enterFromSit = RawAnimation.begin().thenPlay(assets.seatedSleepEnter()).thenLoop(assets.sleepPrefix + ".sleep");
      this.sleep = RawAnimation.begin().thenLoop(assets.sleepPrefix + ".sleep");
      this.exitToSit = RawAnimation.begin().thenPlay(assets.seatedSleepExit());
      this.enter = assets.kneelingSleep() ? RawAnimation.begin().thenPlay(assets.sitPrefix + ".sit_enter").thenPlay(assets.sleepPrefix + ".sleep_enter").thenLoop(assets.sleepPrefix + ".sleep") : RawAnimation.begin().thenPlay(assets.sleepPrefix + ".sleep_enter").thenLoop(assets.sleepPrefix + ".sleep");
      this.exit = assets.kneelingSleep() ? RawAnimation.begin().thenPlay(assets.sleepPrefix + ".sleep_exit").thenPlay(assets.sitPrefix + ".sit_exit") : RawAnimation.begin().thenPlay(assets.sleepPrefix + ".sleep_exit");
   }

   void rememberSeatedPose(EntityDragonBase dragon, boolean seated, int generation) {
      IceFemaleAnimatable.SeatedPose previous = (IceFemaleAnimatable.SeatedPose)this.seatedPoses.get(dragon);
      if (previous == null || previous.tick != dragon.tickCount || previous.seated != seated || previous.generation != generation) {
         this.seatedPoses.put(dragon, new IceFemaleAnimatable.SeatedPose(seated, dragon.tickCount, generation));
      }

   }

   private boolean wasSeated(EntityDragonBase dragon, int generation) {
      IceFemaleAnimatable.SeatedPose pose = (IceFemaleAnimatable.SeatedPose)this.seatedPoses.get(dragon);
      return pose != null && pose.seated && pose.generation == generation && dragon.tickCount >= pose.tick && dragon.tickCount - pose.tick <= 5;
   }

   void prepare(EntityDragonBase dragon) {
      if (this.level != com.example.dragonmaid.util.DragonLevels.of(dragon)) {
         this.clearWorldState();
         this.level = com.example.dragonmaid.util.DragonLevels.of(dragon);
      }

   }

   boolean clearWorldState() {
      boolean usedWorld = this.level != null;
      this.level = null;
      this.cache = GeckoLibUtil.createInstanceCache(this);
      this.seatedPoses.clear();
      return usedWorld;
   }

   public EntityType<?> getReplacingEntityType() {
      return this.assets.entityType();
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public double getTick(Object entity) {
      return ReplacedEntityAnimationClock.tick((double)((Entity)entity).tickCount, Minecraft.getInstance().getFrameTime(), LIBRARY_INTERPOLATES);
   }

   public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
      IceFemaleAnimatable.SleepSequence sequence = new IceFemaleAnimatable.SleepSequence();
      controllers.add(new AnimationController[]{new IceFemaleAnimatable.SleepController(this, sequence)});
   }

   private static record SeatedPose(boolean seated, int tick, int generation) {
   }

   static final class SleepController extends AnimationController<IceFemaleAnimatable> {
      private double clipTick;

      SleepController(IceFemaleAnimatable owner, IceFemaleAnimatable.SleepSequence sequence) {
         super(owner, "sleep", 0, sequence::animate);
      }

      protected double adjustTick(double tick) {
         return this.clipTick = super.adjustTick(tick);
      }

      WardrobeWings.Rest wings(boolean kneeling) {
         if (this.getCurrentAnimation() == null) {
            return null;
         } else {
            WardrobeWings.Rest rest = WardrobeWings.Rest.of(this.getCurrentAnimation().animation(), this.clipTick);
            return kneeling && rest.phase().startsWith("sleep_") ? new WardrobeWings.Rest(rest.phase().equals("sleep_enter") ? "sit_sleep_enter" : "sleep_sit_exit", rest.tick(), rest.length()) : rest;
         }
      }
   }

   private final class SleepSequence {
      private boolean initialized;
      private boolean wasSleeping;
      private boolean exiting;
      private RawAnimation sleepingAnimation = IceFemaleAnimatable.this.enter;
      private RawAnimation wakingAnimation = IceFemaleAnimatable.this.exit;
      private boolean wakeToSeated;
      private int lastTick;
      private int motionGeneration = Integer.MIN_VALUE;

      private SleepSequence() {
      }

      PlayState animate(AnimationState<IceFemaleAnimatable> state) {
         EntityDragonBase dragon = (EntityDragonBase)state.getData(DataTickets.ENTITY);
         LocomotionMotion motion = HumanoidMotion.get(dragon);
         if (this.motionGeneration != motion.generation()) {
            this.initialized = false;
            this.exiting = false;
            this.motionGeneration = motion.generation();
         }

         AnimationController<IceFemaleAnimatable> controller = state.getController();
         state.setData(IceFemaleAnimatable.SLEEP_POSE, false);
         state.setData(IceFemaleAnimatable.RESUME_SEATED, false);
         if (dragon.isModelDead()) {
            this.initialized = false;
            this.exiting = false;
            return PlayState.STOP;
         } else {
            if (this.initialized && (dragon.tickCount < this.lastTick || dragon.tickCount - this.lastTick > 5)) {
               this.initialized = false;
            }

            this.lastTick = dragon.tickCount;
            boolean sleeping = dragon.isSleeping();
            if (sleeping || dragon.hurtTime <= 0 && !(motion.weight(1.0F) > 0.1F) && DragonForms.state(dragon).dragonmaid$getAction() == 0) {
               if (!this.initialized) {
                  this.initialized = true;
                  this.wasSleeping = sleeping;
                  this.exiting = false;
                  this.sleepingAnimation = sleeping && dragon.sleepProgress >= 20.0F ? IceFemaleAnimatable.this.sleep : (IceFemaleAnimatable.this.wasSeated(dragon, motion.generation()) ? IceFemaleAnimatable.this.enterFromSit : IceFemaleAnimatable.this.enter);
                  controller.forceAnimationReset();
               } else if (sleeping != this.wasSleeping) {
                  this.wasSleeping = sleeping;
                  this.exiting = !sleeping;
                  this.sleepingAnimation = IceFemaleAnimatable.this.wasSeated(dragon, motion.generation()) ? IceFemaleAnimatable.this.enterFromSit : IceFemaleAnimatable.this.enter;
                  controller.forceAnimationReset();
                  if (this.exiting) {
                     this.wakeToSeated = DragonForms.isSeated(dragon);
                     this.wakingAnimation = this.wakeToSeated ? IceFemaleAnimatable.this.exitToSit : IceFemaleAnimatable.this.exit;
                     state.setData(IceFemaleAnimatable.SLEEP_POSE, true);
                     return state.setAndContinue(this.wakingAnimation);
                  }
               }

               if (sleeping) {
                  state.setData(IceFemaleAnimatable.SLEEP_POSE, true);
                  return state.setAndContinue(this.sleepingAnimation);
               } else if (this.exiting && this.wakeToSeated != DragonForms.isSeated(dragon)) {
                  this.exiting = false;
                  controller.forceAnimationReset();
                  state.setData(IceFemaleAnimatable.RESUME_SEATED, DragonForms.isSeated(dragon));
                  return PlayState.STOP;
               } else if (this.exiting && !controller.hasAnimationFinished()) {
                  state.setData(IceFemaleAnimatable.SLEEP_POSE, true);
                  return state.setAndContinue(this.wakingAnimation);
               } else {
                  if (this.exiting && this.wakeToSeated) {
                     state.setData(IceFemaleAnimatable.RESUME_SEATED, true);
                  }

                  this.exiting = false;
                  return PlayState.STOP;
               }
            } else {
               this.initialized = true;
               this.wasSleeping = false;
               this.exiting = false;
               controller.forceAnimationReset();
               return PlayState.STOP;
            }
         }
      }
   }
}
