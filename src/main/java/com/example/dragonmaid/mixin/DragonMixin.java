package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.CompanionDefense;
import com.example.dragonmaid.combat.DragonArmor;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.combat.HumanoidCombat;
import com.example.dragonmaid.combat.HumanoidGoal;
import com.example.dragonmaid.combat.HumanoidIdleLook;
import com.example.dragonmaid.combat.HumanoidKnockback;
import com.example.dragonmaid.combat.HumanoidTailSweep;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.MiniatureEscortGoal;
import com.example.dragonmaid.combat.NativeCompanionTargetGoal;
import com.example.dragonmaid.combat.NativeHostileTargetGoal;
import com.example.dragonmaid.combat.RestReturnGoal;
import com.example.dragonmaid.combat.TailSweepSync;
import com.example.dragonmaid.combat.WildDragonCombat;
import com.example.dragonmaid.combat.WildDragonTargetGoal;
import com.example.dragonmaid.compat.HumanoidForge;
import com.example.dragonmaid.data.CompanionGrowth;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.example.dragonmaid.data.HumanoidGroundMount;
import com.example.dragonmaid.data.HumanoidHealth;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.data.InjuryRecovery;
import com.example.dragonmaid.data.LifeStateMigration;
import com.example.dragonmaid.inventory.DragonBagPickupGoal;
import com.example.dragonmaid.item.GemBindingDeaths;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.TrinityDragonGemItem;
import com.example.dragonmaid.learning.Knowledge;
import com.example.dragonmaid.menu.DragonPanelInteraction;
import com.example.dragonmaid.movement.HumanoidAmphibiousNavigation;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.example.dragonmaid.movement.HumanoidGroundNavigation;
import com.example.dragonmaid.movement.HumanoidHazards;
import com.example.dragonmaid.movement.HumanoidMoveControl;
import com.example.dragonmaid.network.ExecutionConfirmation;
import com.example.dragonmaid.network.FeedingEffectMessage;
import com.example.dragonmaid.recall.RecallTracking;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.item.ItemDragonHorn;
import com.iafenvoy.uranus.object.entity.pathfinding.raycoms.AdvancedPathNavigate;
import com.iafenvoy.uranus.object.entity.pathfinding.raycoms.PathingStuckHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityDragonBase.class})
public abstract class DragonMixin extends TamableAnimal implements DragonState, MiniatureForm.Holder, HumanoidFlight.Access, DragonBagPickupGoal.Holder {
   @Unique
   private static final EntityDataAccessor<Integer> DRAGONMAID_KNOWLEDGE = SynchedEntityData.defineId(EntityDragonBase.class, EntityDataSerializers.INT);
   @Unique
   private static final int DRAGONMAID_KNOWLEDGE_MASK = 16383;
   @Unique
   private static final EntityDataAccessor<Boolean> DRAGONMAID_HUMANOID = SynchedEntityData.defineId(EntityDragonBase.class, EntityDataSerializers.BOOLEAN);
   @Unique
   private static final EntityDataAccessor<Integer> DRAGONMAID_ACTION = SynchedEntityData.defineId(EntityDragonBase.class, EntityDataSerializers.INT);
   @Unique
   private static final int DRAGONMAID_IDLE_LOOK_BIT = 256;
   @Unique
   private static final int DRAGONMAID_FROSTY_TAIL_BIT = 512;
   @Unique
   private static final int DRAGONMAID_FAST_CLAW_BIT = 1024;
   @Unique
   private static final int DRAGONMAID_ACTION_FLAGS = 1792;
   @Unique
   private static final EntityDataAccessor<Boolean> DRAGONMAID_EXECUTED = SynchedEntityData.defineId(EntityDragonBase.class, EntityDataSerializers.BOOLEAN);
   @Unique
   private static final EntityDataAccessor<Boolean> DRAGONMAID_LIFE_TRACKED = SynchedEntityData.defineId(EntityDragonBase.class, EntityDataSerializers.BOOLEAN);
   @Unique
   private boolean dragonmaid$lastForm;
   @Unique
   private boolean dragonmaid$mountJumpHeld;
   @Unique
   private HumanoidFlight dragonmaid$flight;
   @Unique
   private long dragonmaid$awakeUntil;
   @Unique
   private long dragonmaid$lastOwnerDamage = Long.MIN_VALUE;
   @Unique
   private boolean dragonmaid$loading;
   @Unique
   private boolean dragonmaid$small;
   @Unique
   private boolean dragonmaid$miniWorn;
   @Unique
   private boolean dragonmaid$recoveryRest;
   @Unique
   private DragonBagPickupGoal dragonmaid$pickupGoal;
   @Unique
   private boolean dragonmaid$combatInterruptedRest;
   @Unique
   private RestReturnGoal dragonmaid$restReturn;
   @Unique
   private int dragonmaid$recoveryTicks;
   @Unique
   private HumanoidGoal dragonmaid$combatGoal;
   @Unique
   private final DragonAccessoryInventory dragonmaid$accessories = new DragonAccessoryInventory((EntityDragonBase)(Object)this);
   @Unique
   private final DragonStorageInventory dragonmaid$storage = new DragonStorageInventory();
   @Unique
   private int dragonmaid$knowledgeLevel;
   @Unique
   private CompoundTag dragonmaid$knowledgeProgress = new CompoundTag();
   // [PORT-DEGRADE task-30] 1.20.1 里该字段名为 remainingFireTicks(f_19802_) 且 private；改为调用公开访问器 getRemainingFireTicks/setRemainingFireTicks，避免 @Shadow 名称与映射双风险。
   @Unique
   private MiniatureEscortGoal dragonmaid$miniEscort;

   @Inject(
      method = {"playSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$humanoidEatingSound(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid() && sound == SoundEvents.GENERIC_EAT) {
         if (!((Level)this.level()).isClientSide && !this.isSilent()) {
            Vec3 mouth = this.getEyePosition();
            ((Level)this.level()).playSound((Player)null, mouth.x, mouth.y, mouth.z, sound, this.getSoundSource(), volume, pitch);
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"spawnItemCrackParticles"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$feedingAtMouth(Item item, CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         if (!((Level)this.level()).isClientSide) {
            FeedingEffectMessage.send((EntityDragonBase)(Object)this, item);
         }

         ci.cancel();
      }
   }

   public boolean dragonmaid$small() {
      return this.dragonmaid$small;
   }

   public boolean dragonmaid$miniWorn() {
      return this.dragonmaid$miniWorn;
   }

   public boolean dragonmaid$readingSize() {
      return this.dragonmaid$loading;
   }

   public void dragonmaid$sizeState(boolean small, boolean worn) {
      this.dragonmaid$small = small;
      this.dragonmaid$miniWorn = worn;
   }

   public DragonBagPickupGoal dragonmaid$pickupGoal() {
      return this.dragonmaid$pickupGoal;
   }

   protected DragonMixin(EntityType<? extends TamableAnimal> type, Level level) {
      super(type, level);
   }

   @Shadow(
      remap = false
   )
   protected abstract void switchNavigator(int var1);

   @Shadow(
      remap = false
   )
   protected abstract boolean isBreakable(BlockPos var1, BlockState var2, float var3, EntityDragonBase var4);

   @Inject(
      method = {"rideTick"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$followVehicleSeat(CallbackInfo ci) {
      Entity vehicle = this.getVehicle();
      if (this.dragonmaid$isHumanoid() && vehicle != null && !(vehicle instanceof Player) && this.isPassenger()) {
         vehicle.positionRider(this);
      }

   }

   public boolean dragonmaid$canBreakBlock(BlockPos pos, BlockState state) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (MiniatureForm.isSmall(dragon)) {
         return false;
      } else {
         // [PORT-FIX] 与 CE 1.3.1 EntityDragonBase#breakBlock 保持同一口径：
         // griefing 开启或未到 stage 4 时硬度阈值 2.0，仅当 griefing 关闭且 stage>3 时为 5.0。
         boolean griefing = IafCommonConfig.INSTANCE.dragon.griefing.getValue();
         float hardness = griefing || dragon.getDragonStage() <= 3 ? 2.0F : 5.0F;
         return this.isBreakable(pos, state, hardness, dragon);
      }
   }

   @Inject(
      method = {"hurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$guardDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (((Level)this.level()).isClientSide && this.dragonmaid$isHumanoid() && dragon.isSleeping() || DragonAccessories.blocksOwnerDamage(dragon, source)) {
         cir.setReturnValue(false);
      }

   }

   @Inject(
      method = {"remove"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$dropAccessoriesOnRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
      if (reason == RemovalReason.KILLED) {
         DragonAccessories.dropAll((EntityDragonBase)(Object)this);
      }

   }

   @Inject(
      method = {"hurt"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$wakeOnDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!((Level)this.level()).isClientSide && DragonForms.unlocked(dragon) && cir.getReturnValue() && !(amount <= 0.0F) && !dragon.isModelDead() && dragon.isAlive()) {
         Entity var6 = source.getEntity();
         LivingEntity var10001;
         if (var6 instanceof LivingEntity) {
            LivingEntity attacker = (LivingEntity)var6;
            var10001 = attacker;
         } else {
            var10001 = null;
         }

         this.dragonmaid$wakeForCombat(var10001);
      }
   }

   public void dragonmaid$wakeForOwnerDamage(long timestamp, LivingEntity attacker) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!((Level)this.level()).isClientSide && DragonForms.unlocked(dragon) && !dragon.isModelDead() && dragon.isAlive() && timestamp != this.dragonmaid$lastOwnerDamage) {
         this.dragonmaid$lastOwnerDamage = timestamp;
         this.dragonmaid$wakeForCombat(attacker);
      }
   }

   public void dragonmaid$wakeForCompanionDamage(LivingEntity attacker) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (CompanionDefense.canRespond(dragon)) {
         this.dragonmaid$wakeForCombat(attacker);
      }
   }

   @Unique
   private void dragonmaid$wakeForCombat(LivingEntity attacker) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      this.dragonmaid$awakeUntil = ((Level)this.level()).getGameTime() + 100L;
      dragon.setInSittingPose(false);
      dragon.sleepProgress = 0.0F;
      dragon.prevAnimationProgresses[1] = 0.0F;
      dragon.lookingForRoostAIFlag = false;
      if (this.dragonmaid$recoveryRest) {
         dragon.setTarget((LivingEntity)null);
      } else {
         if (attacker != null && HumanoidTargetGoal.isEnemy(dragon, attacker) && (!this.dragonmaid$isHumanoid() || GuardEscort.reachableTarget(dragon, attacker))) {
            if (dragon.getCommand() == 1) {
               RestReturnGoal.Spot spot = RestReturnGoal.Spot.at(dragon);
               dragon.setCommand(0);
               this.dragonmaid$setCombatInterruptedRest(true, spot);
            } else if (this.dragonmaid$isReturningToRest()) {
               this.dragonmaid$restReturn.interrupt(this.dragonmaid$restReturn.spot());
            }

            dragon.setTarget(attacker);
         }

      }
   }

   @Inject(
      method = {"setInSittingPose"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$stayAwakeInCombat(boolean sleeping, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!sleeping || !this.dragonmaid$recoveryRest && !HumanoidGroundMount.active(dragon)) {
         if (sleeping && !((Level)this.level()).isClientSide && this.dragonmaid$isReturningToRest()) {
            ci.cancel();
         } else {
            if (sleeping && !((Level)this.level()).isClientSide && (DragonForms.unlocked(dragon) || dragon.isTame() && ((Level)this.level()).getGameTime() < this.dragonmaid$awakeUntil) && !dragon.isModelDead() && (((Level)this.level()).getGameTime() < this.dragonmaid$awakeUntil || dragon.getTarget() != null && HumanoidTargetGoal.isEnemy(dragon, dragon.getTarget()))) {
               ci.cancel();
            }

         }
      } else {
         ci.cancel();
      }
   }

   @Inject(
      method = {"setBreathingFire"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$resetNativeBreathTimer(boolean breathing, CallbackInfo ci) {
      if (!breathing || !this.dragonmaid$recoveryRest && !HumanoidLife.isInjured((EntityDragonBase)(Object)this)) {
         if (!breathing && this.dragonmaid$isHumanoid()) {
            this.setRemainingFireTicks(0);
         }

      } else {
         ci.cancel();
      }
   }

   @Inject(
      method = {"roar"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$humanRoar(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"defineSynchedData"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$define(CallbackInfo ci) {
      this.entityData.define(DRAGONMAID_KNOWLEDGE, 0);
      this.entityData.define(DRAGONMAID_HUMANOID, false);
      this.entityData.define(DRAGONMAID_ACTION, 0);
      this.entityData.define(DRAGONMAID_EXECUTED, false);
      this.entityData.define(DRAGONMAID_LIFE_TRACKED, false);
   }

   public int dragonmaid$getKnowledge() {
      return this.entityData.get(DRAGONMAID_KNOWLEDGE) & 16383;
   }

   public int dragonmaid$flightData() {
      return this.entityData.get(DRAGONMAID_KNOWLEDGE) >>> 14;
   }

   public void dragonmaid$flightData(int flight) {
      this.entityData.set(DRAGONMAID_KNOWLEDGE, flight << 14 | this.dragonmaid$getKnowledge());
   }

   public HumanoidFlight dragonmaid$flightControl() {
      if (this.dragonmaid$flight == null) {
         this.dragonmaid$flight = new HumanoidFlight((EntityDragonBase)(Object)this);
      }

      return this.dragonmaid$flight;
   }

   public CompoundTag dragonmaid$getKnowledgeProgress() {
      return this.dragonmaid$knowledgeProgress;
   }

   public int dragonmaid$getKnowledgeLevel() {
      return Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), this.dragonmaid$knowledgeLevel);
   }

   public void dragonmaid$setKnowledgeLevel(int value) {
      this.dragonmaid$knowledgeLevel = Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), value);
      if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
         this.dragonmaid$accessories.invalidateEffects();
      }

      if (!this.dragonmaid$loading) {
         RecallTracking.changed((EntityDragonBase)(Object)this);
      }

   }

   public void dragonmaid$setKnowledge(int value) {
      this.entityData.set(DRAGONMAID_KNOWLEDGE, this.dragonmaid$flightData() << 14 | Knowledge.clamp(value));
      this.dragonmaid$knowledgeLevel = Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), this.dragonmaid$knowledgeLevel);
      if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
         DragonAccessories.refresh((EntityDragonBase)(Object)this);
      }

      if (!this.dragonmaid$loading) {
         RecallTracking.changed((EntityDragonBase)(Object)this);
      }

   }

   public boolean dragonmaid$isHumanoid() {
      return this.entityData.get(DRAGONMAID_HUMANOID);
   }

   public boolean dragonmaid$isIdleLooking() {
      return (this.entityData.get(DRAGONMAID_ACTION) & 256) != 0;
   }

   public void dragonmaid$setIdleLooking(boolean looking) {
      int action = this.entityData.get(DRAGONMAID_ACTION);
      this.entityData.set(DRAGONMAID_ACTION, looking ? action | 256 : action & -257);
   }

   public void dragonmaid$setHumanoid(boolean value) {
      if (this.dragonmaid$isHumanoid() != value) {
         if (!value && !((Level)this.level()).isClientSide && this.isVehicle()) {
            this.ejectPassengers();
            ((EntityDragonBase)(Object)this).setControlState((byte)0);
         }

         this.entityData.set(DRAGONMAID_HUMANOID, value);
         if (!this.dragonmaid$loading) {
            HumanoidHealth.refresh((EntityDragonBase)(Object)this);
         }

         this.dragonmaid$refreshForm();
         if (!this.dragonmaid$loading) {
            RecallTracking.changed((EntityDragonBase)(Object)this);
         }

      }
   }

   public boolean dragonmaid$hasFrostyTail() {
      return (this.entityData.get(DRAGONMAID_ACTION) & 512) != 0;
   }

   public void dragonmaid$setFrostyTail(boolean equipped) {
      int state = this.entityData.get(DRAGONMAID_ACTION);
      this.entityData.set(DRAGONMAID_ACTION, equipped ? state | 512 : state & -513);
   }

   public int dragonmaid$getAction() {
      return this.entityData.get(DRAGONMAID_ACTION) & 255;
   }

   public int dragonmaid$getMeleeMotion() {
      return this.entityData.get(DRAGONMAID_ACTION) >>> 11;
   }

   public void dragonmaid$setMeleeMotion(int motion) {
      if (!this.dragonmaid$tailOwnsAction()) {
         int old = this.entityData.get(DRAGONMAID_ACTION);
         this.entityData.set(DRAGONMAID_ACTION, old & 1792 | 1 | motion << 11);
      }
   }

   public void dragonmaid$setBladeMotion(int action, int started) {
      if (!this.dragonmaid$tailOwnsAction()) {
         int flags = this.entityData.get(DRAGONMAID_ACTION) & 1792 & -1025;
         this.entityData.set(DRAGONMAID_ACTION, flags | action | started << 11);
      }
   }

   public boolean dragonmaid$isFastClaw() {
      return (this.entityData.get(DRAGONMAID_ACTION) & 1024) != 0;
   }

   @Unique
   private boolean dragonmaid$tailOwnsAction() {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      return !((Level)this.level()).isClientSide && TailSweepSync.isBusy(dragon) && HumanoidTailSweep.canAct(dragon);
   }

   public void dragonmaid$setAction(int value) {
      if (value == 6 || !this.dragonmaid$tailOwnsAction()) {
         int flags = this.entityData.get(DRAGONMAID_ACTION) & 1792;
         if (!((Level)this.level()).isClientSide) {
            if (value == 1 && DragonCombatAccessories.wild((EntityDragonBase)(Object)this)) {
               flags |= 1024;
            } else {
               flags &= -1025;
            }
         }

         int motion = value == 1 ? this.dragonmaid$getMeleeMotion() << 11 : 0;
         this.entityData.set(DRAGONMAID_ACTION, motion | flags | value & 255);
      }
   }

   public boolean dragonmaid$isExecuted() {
      return this.entityData.get(DRAGONMAID_EXECUTED);
   }

   public void dragonmaid$setExecuted(boolean value) {
      boolean newlyExecuted = value && !this.dragonmaid$isExecuted();
      if (newlyExecuted && !this.dragonmaid$loading) {
         RecallTracking.executed((EntityDragonBase)(Object)this);
      }

      this.entityData.set(DRAGONMAID_EXECUTED, value);
      if (newlyExecuted && !this.dragonmaid$loading) {
         GemBindingDeaths.markDead((EntityDragonBase)(Object)this);
      }

      if (newlyExecuted && !this.dragonmaid$loading) {
         DragonAccessories.dropAll((EntityDragonBase)(Object)this);
      }

   }

   public DragonAccessoryInventory dragonmaid$getAccessories() {
      return this.dragonmaid$accessories;
   }

   public DragonStorageInventory dragonmaid$getStorage() {
      return this.dragonmaid$storage;
   }

   public boolean dragonmaid$isLifeTracked() {
      return this.entityData.get(DRAGONMAID_LIFE_TRACKED);
   }

   public void dragonmaid$setLifeTracked(boolean value) {
      this.entityData.set(DRAGONMAID_LIFE_TRACKED, value);
   }

   public boolean dragonmaid$isRecoveryRest() {
      return this.dragonmaid$recoveryRest;
   }

   public boolean dragonmaid$isCombatInterruptedRest() {
      return this.dragonmaid$combatInterruptedRest;
   }

   public boolean dragonmaid$isReturningToRest() {
      return this.dragonmaid$restReturn != null && this.dragonmaid$restReturn.returning();
   }

   public RestReturnGoal.Spot dragonmaid$getInterruptedRestSpot() {
      return this.dragonmaid$restReturn == null ? null : this.dragonmaid$restReturn.spot();
   }

   public void dragonmaid$setCombatInterruptedRest(boolean interrupted, RestReturnGoal.Spot spot) {
      this.dragonmaid$combatInterruptedRest = interrupted;
      if (this.dragonmaid$restReturn != null) {
         this.dragonmaid$restReturn.interrupt(interrupted ? spot : null);
      }

   }

   public int dragonmaid$getNativeBreathTicks() {
      return this.getRemainingFireTicks();
   }

   public void dragonmaid$setNativeBreathTicks(int ticks) {
      this.setRemainingFireTicks(ticks);
   }

   public int dragonmaid$getRecoveryTicks() {
      return this.dragonmaid$recoveryTicks;
   }

   public void dragonmaid$setRecoveryTicks(int ticks) {
      this.dragonmaid$recoveryTicks = Math.max(0, ticks) % 24000;
   }

   @ModifyVariable(
      method = {"setTarget"},
      at = @At("HEAD"),
      argsOnly = true
   )
   private LivingEntity dragonmaid$restWithoutTarget(LivingEntity target) {
      return !this.dragonmaid$recoveryRest && !this.dragonmaid$isReturningToRest() && !HumanoidLife.isInjured((EntityDragonBase)(Object)this) && (this.dragonmaid$miniEscort == null || !this.dragonmaid$miniEscort.rejects(target)) ? target : null;
   }

   public Component getDisplayName() {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      Component name = super.getDisplayName();
      return (Component)(this.dragonmaid$isLifeTracked() && dragon.isModelDead() ? name.copy().append(Component.translatable(this.dragonmaid$isExecuted() ? "label.dragonmaid.fully_dead" : "label.dragonmaid.injured")) : name);
   }

   public void dragonmaid$refreshForm() {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      LivingEntity interruptedTarget = !((Level)this.level()).isClientSide && this.dragonmaid$combatInterruptedRest ? dragon.getTarget() : null;
      if (!((Level)this.level()).isClientSide) {
         TailSweepSync.cancel(dragon);
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$flight != null) {
         this.dragonmaid$flight.reset();
      }

      this.dragonmaid$lastForm = this.dragonmaid$isHumanoid();
      dragon.removeParts();
      dragon.setFlying(false);
      dragon.setHovering(false);
      dragon.setTackling(false);
      dragon.setBreathingFire(false);
      HumanoidCombat.stopBreath(dragon);
      dragon.burningTarget = null;
      dragon.setTarget((LivingEntity)null);
      this.dragonmaid$setAction(0);
      this.navigation.stop();
      if (!((Level)this.level()).isClientSide) {
         this.switchNavigator(0);
      }

      this.refreshDimensions();
      if (!this.dragonmaid$isHumanoid()) {
         dragon.removeParts();
      }

      MiniatureForm.refreshMovement(dragon);
      if (!this.dragonmaid$loading) {
         HumanoidKnockback.refresh(dragon);
      }

      if (interruptedTarget != null && HumanoidTargetGoal.isEnemy(dragon, interruptedTarget)) {
         dragon.setTarget(interruptedTarget);
      }

   }

   @Inject(
      method = {"addAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$save(CompoundTag tag, CallbackInfo ci) {
      CompoundTag state = new CompoundTag();
      state.putInt("Version", 6);
      state.putInt("Knowledge", this.dragonmaid$getKnowledge());
      state.putInt("KnowledgeLevel", this.dragonmaid$getKnowledgeLevel());
      if (!this.dragonmaid$knowledgeProgress.isEmpty()) {
         state.put("KnowledgeProgress", this.dragonmaid$knowledgeProgress.copy());
      }

      state.putBoolean("Humanoid", this.dragonmaid$isHumanoid());
      state.putBoolean("Executed", this.dragonmaid$isExecuted());
      state.putBoolean("LifeTracked", this.dragonmaid$isLifeTracked());
      state.putBoolean("RecoveryRest", this.dragonmaid$recoveryRest);
      state.putBoolean("CombatInterruptedRest", this.dragonmaid$combatInterruptedRest);
      RestReturnGoal.Spot restSpot = this.dragonmaid$getInterruptedRestSpot();
      if (this.dragonmaid$combatInterruptedRest && restSpot != null) {
         state.put("InterruptedRestSpot", restSpot.save());
      }

      state.putInt("RecoveryTicks", this.dragonmaid$recoveryTicks);
      state.put("Accessories", this.dragonmaid$accessories.save());
      if (this.dragonmaid$small) {
         state.putBoolean("MiniatureSize", true);
      }

      if (this.dragonmaid$miniWorn) {
         state.putBoolean("MiniatureWorn", true);
      }

      state.put("Storage", this.dragonmaid$storage.save());
      state.putString("PickupMode", this.dragonmaid$storage.pickupMode().name());
      if (this.dragonmaid$combatGoal != null) {
         state.put("Combat", this.dragonmaid$combatGoal.saveCombatState());
      }

      tag.putBoolean("NoAI", ((EntityDragonBase)(Object)this).isNoAi());
      tag.put("DragonMaid", state);
   }

   @Inject(
      method = {"readAdditionalSaveData"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$beginLoad(CompoundTag tag, CallbackInfo ci) {
      this.dragonmaid$loading = true;
      CompoundTag state = tag.getCompound("DragonMaid");
      this.dragonmaid$knowledgeProgress = state.getCompound("KnowledgeProgress").copy();
      this.dragonmaid$sizeState(state.getBoolean("MiniatureSize"), state.getBoolean("MiniatureWorn"));
   }

   @Inject(
      method = {"readAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$load(CompoundTag tag, CallbackInfo ci) {
      CompoundTag state = tag.getCompound("DragonMaid");
      this.dragonmaid$accessories.load(state.getList("Accessories", 10));
      this.dragonmaid$storage.load(state.getList("Storage", 10));
      this.dragonmaid$storage.loadPickupMode(state.getString("PickupMode"));
      this.dragonmaid$setKnowledge(state.getInt("Knowledge"));
      this.dragonmaid$setKnowledgeLevel(state.contains("KnowledgeLevel", 99) ? state.getInt("KnowledgeLevel") : Knowledge.level(state.getInt("Knowledge")));
      this.dragonmaid$setHumanoid(state.getBoolean("Humanoid"));
      this.dragonmaid$setExecuted(state.getBoolean("Executed"));
      boolean tracked = LifeStateMigration.trackedOnLoad(state, ((EntityDragonBase)(Object)this).getDeathStage());
      this.dragonmaid$setLifeTracked(tracked);
      this.dragonmaid$recoveryRest = state.getBoolean("RecoveryRest") && ((EntityDragonBase)(Object)this).getCommand() == 1;
      this.dragonmaid$setCombatInterruptedRest(state.getBoolean("CombatInterruptedRest") && ((EntityDragonBase)(Object)this).getCommand() == 0, RestReturnGoal.Spot.load(state.getCompound("InterruptedRestSpot")));
      this.dragonmaid$setRecoveryTicks(state.getInt("RecoveryTicks"));
      if (this.dragonmaid$combatGoal != null) {
         this.dragonmaid$combatGoal.loadCombatState(state);
      }

      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (LifeStateMigration.restoreLegacyInjuryAi(tag, dragon.isTame(), dragon.getOwnerUUID() != null, dragon.getDeathStage())) {
         this.setNoAi(false);
      }

      this.dragonmaid$loading = false;
      HumanoidHealth.refresh(dragon);
      HumanoidKnockback.refresh(dragon);
      this.dragonmaid$accessories.invalidateEffects();
   }

   @Inject(
      method = {"setModelDead"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$trackNewInjury(boolean dead, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!dead && !this.dragonmaid$loading && HumanoidLife.isInjured(dragon) && !InjuryRecovery.fullyHealed(this.getHealth(), this.getMaxHealth())) {
         ci.cancel();
      } else {
         if (!((Level)this.level()).isClientSide && !this.dragonmaid$loading && dead && !dragon.isModelDead() && dragon.isTame()) {
            this.dragonmaid$setLifeTracked(true);
            this.dragonmaid$setExecuted(false);
            this.dragonmaid$recoveryRest = false;
            this.dragonmaid$setCombatInterruptedRest(false, (RestReturnGoal.Spot)null);
            this.dragonmaid$recoveryTicks = 0;
         } else if (!((Level)this.level()).isClientSide && !this.dragonmaid$loading && !dead && !dragon.isRemoved() && dragon.getDeathStage() == 0 && HumanoidLife.isInjured(dragon)) {
            dragon.setCommand(1);
            this.dragonmaid$recoveryRest = true;
            this.dragonmaid$awakeUntil = ((Level)this.level()).getGameTime() + 100L;
            dragon.setInSittingPose(false);
            dragon.sleepProgress = 0.0F;
            dragon.prevAnimationProgresses[1] = 0.0F;
            if (this.dragonmaid$isHumanoid()) {
               dragon.modelDeadProgress = 0.0F;
            }

            this.dead = false;
            this.deathTime = 0;
            this.dragonmaid$recoveryTicks = 0;
            dragon.hurtTime = 0;
            dragon.lookingForRoostAIFlag = false;
            dragon.setFlying(false);
            dragon.setHovering(false);
            dragon.setTackling(false);
            dragon.setTarget((LivingEntity)null);
            dragon.setLastHurtByMob((LivingEntity)null);
            dragon.setBreathingFire(false);
            HumanoidCombat.stopBreath(dragon);
            dragon.burningTarget = null;
            this.dragonmaid$setAction(0);
            this.navigation.stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
         }

      }
   }

   @Inject(
      method = {"setCommand"},
      remap = false,
      at = {@At("HEAD")}
   )
   private void dragonmaid$releaseRecoveryRest(int command, CallbackInfo ci) {
      if (command != 1) {
         this.dragonmaid$recoveryRest = false;
      }

      if (!this.dragonmaid$loading && this.dragonmaid$combatInterruptedRest) {
         this.dragonmaid$setCombatInterruptedRest(false, (RestReturnGoal.Spot)null);
      }

   }

   @Inject(
      method = {"setAgeInTicks"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$freezeAgeTicks(int age, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!this.dragonmaid$loading && HumanoidLife.isInjured(dragon) && age > dragon.getAgeInTicks()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"setAgeInDays"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$freezeAgeDays(int days, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!this.dragonmaid$loading && HumanoidLife.isInjured(dragon) && days > dragon.getAgeInDays()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"calculateArmorModifier"},
      remap = false,
      at = {@At("RETURN")},
      cancellable = true
   )
   private void dragonmaid$specialtyArmorBonus(CallbackInfoReturnable<Double> cir) {
      double bonus = DragonArmor.specialtyBonus((EntityDragonBase)(Object)this);
      if (bonus > 0.0D) {
         cir.setReturnValue(cir.getReturnValueD() + bonus);
      }

   }

   @Inject(
      method = {"updateAttributes"},
      remap = false,
      at = {@At("TAIL")}
   )
   private void dragonmaid$accessoryArmorAfterNativeArmor(CallbackInfo ci) {
      if (!this.dragonmaid$loading) {
         CompanionGrowth.refresh((EntityDragonBase)(Object)this);
      }

      if (!this.dragonmaid$loading) {
         HumanoidHealth.refresh((EntityDragonBase)(Object)this);
      }

      if (!this.dragonmaid$loading) {
         HumanoidKnockback.refresh((EntityDragonBase)(Object)this);
      }

      if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
         DragonAccessories.refresh((EntityDragonBase)(Object)this);
         MiniatureForm.refreshMovement((EntityDragonBase)(Object)this);
      }

   }

   @Inject(
      method = {"setAgeInDays"},
      remap = false,
      at = {@At("RETURN")}
   )
   private void dragonmaid$accessoryArmorAfterGrowth(int days, CallbackInfo ci) {
      if (!this.dragonmaid$loading) {
         HumanoidKnockback.refresh((EntityDragonBase)(Object)this);
      }

      if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
         DragonAccessories.refresh((EntityDragonBase)(Object)this);
      }

   }

   @Inject(
      method = {"registerGoals"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$goals(CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      this.dragonmaid$restReturn = new RestReturnGoal(dragon);
      this.goalSelector.addGoal(-11, this.dragonmaid$restReturn);
      this.dragonmaid$combatGoal = new HumanoidGoal(dragon);
      this.goalSelector.addGoal(-10, this.dragonmaid$combatGoal);
      this.dragonmaid$miniEscort = new MiniatureEscortGoal(dragon);
      this.goalSelector.addGoal(-9, this.dragonmaid$miniEscort);
      this.dragonmaid$pickupGoal = new DragonBagPickupGoal(dragon);
      this.goalSelector.addGoal(9, this.dragonmaid$pickupGoal);
      this.targetSelector.addGoal(-10, new HumanoidTargetGoal(dragon));
      this.targetSelector.addGoal(4, new NativeCompanionTargetGoal(dragon));
      this.targetSelector.addGoal(4, new WildDragonTargetGoal(dragon));
      this.targetSelector.addGoal(4, new NativeHostileTargetGoal(dragon));
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$syncForm(CallbackInfo ci) {
      if (this.dragonmaid$lastForm != this.dragonmaid$isHumanoid()) {
         this.dragonmaid$refreshForm();
      }

      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!this.isVehicle()) {
         this.dragonmaid$mountJumpHeld = false;
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$isHumanoid() && this.isVehicle() && !HumanoidGroundMount.canRemainMounted(dragon, this.getFirstPassenger())) {
         this.ejectPassengers();
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$isHumanoid() && (this.dragonmaid$flight != null || dragon.getDragonStage() >= 4 && (this.isVehicle() || dragon.getCommand() == 2))) {
         this.dragonmaid$flightControl().tick();
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$small != this.dragonmaid$miniWorn) {
         MiniatureForm.retry(dragon);
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$miniEscort != null) {
         this.dragonmaid$miniEscort.checkTarget();
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$isIdleLooking() && !HumanoidIdleLook.eligible(dragon)) {
         this.dragonmaid$setIdleLooking(false);
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$combatInterruptedRest && !this.dragonmaid$isReturningToRest() && !dragon.isRemoved() && !dragon.isNoAi() && !dragon.isPassenger() && dragon.getControllingPassenger() == null && !EntityGorgon.isStoneMob(dragon)) {
         LivingEntity target = dragon.getTarget();
         if (dragon.getCommand() != 0) {
            this.dragonmaid$setCombatInterruptedRest(false, (RestReturnGoal.Spot)null);
         } else if (target == null || !HumanoidTargetGoal.isEnemy(dragon, target)) {
            boolean holdingEnemy = dragon.getPassengers().stream().anyMatch((passenger) -> {
               if (passenger instanceof LivingEntity living) {
                  if (HumanoidTargetGoal.isEnemy(dragon, living)) {
                     return true;
                  }
               }

               return false;
            });
            if (!holdingEnemy) {
               LivingEntity alert = this.dragonmaid$isHumanoid() ? null : CompanionDefense.recentAttacker(dragon);
               boolean validAlert = CompanionDefense.canAssist(dragon, alert);
               boolean finishingShake = validAlert && dragon.getAnimation() == EntityDragonBase.ANIMATION_SHAKEPREY;
               if (!finishingShake && validAlert && WildDragonCombat.canAcquireTargets(dragon) && dragon.canMove() && dragon.hasLineOfSight(alert)) {
                  dragon.setTarget(alert);
               } else if (!finishingShake) {
                  this.dragonmaid$awakeUntil = 0L;
                  dragon.setTarget((LivingEntity)null);
                  dragon.burningTarget = null;
                  dragon.setTackling(false);
                  dragon.setBreathingFire(false);
                  HumanoidCombat.stopBreath(dragon);
                  if (!this.dragonmaid$restReturn.begin()) {
                     dragon.getNavigation().stop();
                     dragon.setCommand(1);
                  }
               }
            }
         }
      }

      if (DragonForms.unlocked(dragon) && dragon.hurtTime > 0 && !dragon.isSleeping() && !dragon.isModelDead()) {
         dragon.sleepProgress = 0.0F;
         dragon.prevAnimationProgresses[1] = 0.0F;
      }

   }

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$clearStoppedBreath(CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      DragonAccessories.serverTick(dragon);
      if (!((Level)this.level()).isClientSide && TailSweepSync.isBusy(dragon) && !HumanoidTailSweep.canAct(dragon)) {
         TailSweepSync.cancel(dragon);
         if (this.dragonmaid$getAction() == 6) {
            this.dragonmaid$setAction(0);
         }
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$isHumanoid() && !dragon.isVehicle() && !HumanoidForge.isWorking(dragon) && !HumanoidFlight.airborne(dragon) && (!dragon.isAlive() || dragon.isModelDead() || dragon.isNoAi() || dragon.isSleeping() || dragon.getCommand() == 1 || dragon.isPassenger() || dragon.getTarget() == null || !HumanoidTargetGoal.isEnemy(dragon, dragon.getTarget()))) {
         HumanoidCombat.stopBreath(dragon);
         int action = this.dragonmaid$getAction();
         boolean finishingAttack = (action == 1 || action == 12) && dragon.isAlive() && !dragon.isModelDead() && !dragon.isNoAi() && !dragon.isSleeping() && dragon.getCommand() != 1 && !dragon.isPassenger();
         if (!TailSweepSync.isBusy(dragon) && !finishingAttack) {
            this.dragonmaid$setAction(0);
         }
      }

      if (!((Level)this.level()).isClientSide && this.dragonmaid$isHumanoid() && this.dragonmaid$combatGoal != null) {
         this.dragonmaid$combatGoal.tickMountedCombat();
         this.dragonmaid$combatGoal.tickImmobileLook();
      }

   }

   @Inject(
      method = {"updateBurnTarget"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$safeForge(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid() || this.dragonmaid$recoveryRest || HumanoidLife.isInjured((EntityDragonBase)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"getDimensions"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$dimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(DragonForms.humanoidDimensions((EntityDragonBase)(Object)this, pose));
      }

   }

   @Inject(
      method = {"getScale"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$scale(CallbackInfoReturnable<Float> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(1.0F);
      } else if (this.dragonmaid$small) {
         cir.setReturnValue(Math.min(MiniatureForm.visualSize((EntityDragonBase)(Object)this) * 0.35F, 7.0F));
      }

   }

   @Redirect(
      method = {"refreshDimensions"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;getRenderSize()F",
   remap = false
)
   )
   private float dragonmaid$multipartSize(EntityDragonBase dragon) {
      return MiniatureForm.visualSize(dragon);
   }

   @Redirect(
      method = {"getHeadPosition", "getRideHeightBase", "getRideHorizontalBase", "getRiderPosition", "updatePreyInMouth", "bob", "spawnGroundEffects"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;getRenderSize()F"
)
   )
   private float dragonmaid$attachmentSize(EntityDragonBase dragon) {
      return MiniatureForm.visualSize(dragon);
   }

   @Inject(
      method = {"maxUpStep"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$step(CallbackInfoReturnable<Float> cir) {
      if (this.dragonmaid$isHumanoid()) {
         EntityDragonBase dragon = (EntityDragonBase)(Object)this;
         cir.setReturnValue(!HumanoidGroundMount.active(dragon) ? 0.6F : (this.onGround() && !HumanoidFlight.airborne(dragon) && this.getDeltaMovement().y <= 0.0D ? 1.0F : 0.0F));
      }
   }

   @Inject(
      method = {"removeParts"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$parts(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"updateParts"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noHumanoidParts(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"breakBlocks", "breakBlock"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noSmallGrief(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid() || this.dragonmaid$isReturningToRest() || MiniatureForm.isSmall((EntityDragonBase)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"isBlockExplicitlyPassable"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$smallCannotPathThroughBreakableBlocks(BlockState state, BlockPos pos, BlockPos entityPos, CallbackInfoReturnable<Boolean> cir) {
      if (MiniatureForm.isSmall((EntityDragonBase)(Object)this)) {
         cir.setReturnValue(false);
      }

   }

   @Inject(
      method = {"setFlying", "setHovering"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noFlight(boolean value, CallbackInfo ci) {
      if (value && this.dragonmaid$isHumanoid()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"isAllowedToTriggerFlight"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$grounded(CallbackInfoReturnable<Boolean> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(false);
      }

   }

   @Inject(
      method = {"canAddPassenger"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$humanoidRider(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(!this.isVehicle() && HumanoidGroundMount.eligible((EntityDragonBase)(Object)this, passenger));
      }

   }

   @Inject(
      method = {"updateRider"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$groundRiderControls(CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid() && this.isVehicle()) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"positionRider"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$groundRiderSeat(Entity passenger, Entity.MoveFunction move, CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         if (this.hasPassenger(passenger)) {
            move.accept(passenger, this.getX(), this.getY() + HumanoidGroundMount.seatHeight((EntityDragonBase)(Object)this), this.getZ());
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"getDismountLocationForPassenger"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$groundDismount(LivingEntity passenger, CallbackInfoReturnable<Vec3> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(HumanoidGroundMount.dismount((EntityDragonBase)(Object)this, passenger));
      }

   }

   protected Vec3 getRiddenInput(Player rider, Vec3 input) {
      return this.dragonmaid$isHumanoid() ? new Vec3((double)rider.xxa, 0.0D, (double)rider.zza) : super.getRiddenInput(rider, input);
   }

   protected float getRiddenSpeed(Player rider) {
      return this.dragonmaid$isHumanoid() ? (float)this.getAttributeValue(Attributes.MOVEMENT_SPEED) : super.getRiddenSpeed(rider);
   }

   protected float getFlyingSpeed() {
      return !HumanoidGroundMount.active((EntityDragonBase)(Object)this) ? super.getFlyingSpeed() : this.getSpeed() * 0.19823785F;
   }

   protected void tickRidden(Player rider, Vec3 input) {
      super.tickRidden(rider, input);
      if (this.dragonmaid$isHumanoid()) {
         float yaw = rider.getYRot();
         this.setYRot(yaw);
         this.setYBodyRot(yaw);
         this.setYHeadRot(yaw);
         int action = this.dragonmaid$getAction();
         this.setXRot(action != 2 && action != 3 && action != 14 && (!((Level)rider.level()).isClientSide || !HumanoidFlight.of((EntityDragonBase)(Object)this).wantsBreath()) ? 0.0F : rider.getXRot());
         boolean jumping = ((RiderJumpAccessor)rider).dragonmaid$riderJumping();
         if (jumping && !HumanoidFlight.airborne((EntityDragonBase)(Object)this) && !this.dragonmaid$mountJumpHeld && this.isControlledByLocalInstance() && this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
            this.jumpFromGround();
         }

         this.dragonmaid$mountJumpHeld = jumping;
      }
   }

   @Inject(
      method = {"mobInteract"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$companionInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (DragonPanelInteraction.deferToPlayer(dragon, player, hand)) {
         cir.setReturnValue(InteractionResult.PASS);
      } else if (HumanoidLife.isInjured(dragon) && hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty() && !player.getOffhandItem().isEmpty()) {
         cir.setReturnValue(InteractionResult.PASS);
      } else if (this.dragonmaid$injuryInteraction(player, hand)) {
         cir.setReturnValue(InteractionResult.sidedSuccess(((Level)this.level()).isClientSide));
      } else {
         ItemStack held = player.getItemInHand(hand);
         if (this.dragonmaid$isHumanoid() && held.is(Items.SADDLE) && !player.isShiftKeyDown() && HumanoidGroundMount.eligible(dragon, player)) {
            if (!this.isVehicle() && !player.isPassenger()) {
               if (((Level)this.level()).isClientSide) {
                  cir.setReturnValue(InteractionResult.SUCCESS);
               } else if (HumanoidGroundMount.mount(dragon, player)) {
                  if (this.dragonmaid$combatGoal != null) {
                     this.dragonmaid$combatGoal.stop();
                  }

                  this.refreshDimensions();
                  cir.setReturnValue(InteractionResult.CONSUME);
               }
            }

         } else {
            if (held.is((Item)ModItems.REINFORCED_DRAGON_HORN.get())) {
               cir.setReturnValue(held.interactLivingEntity(player, dragon, hand));
            }

         }
      }
   }

   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   remap = false,
   ordinal = 0,
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;getCommand()I"
)
   )
   private int dragonmaid$logicalCommandForStaff(EntityDragonBase dragon) {
      return this.dragonmaid$combatInterruptedRest ? 1 : dragon.getCommand();
   }

   @Inject(
      method = {"interactAt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$protectInjured(Player player, Vec3 hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (HumanoidLife.isInjured(dragon)) {
         cir.setReturnValue(dragon.mobInteract(player, hand));
      }

   }

   // [PORT-FIX] CE 1.3.1 的 EntityDragonBase.mobInteract 改为比较 dragon.dragonType.getCrystalItem()，
   // 在此调用点重定向：手持三圣龙晶时让它走原生绑定分支，其余情况原样返回对应龙种的龙晶。
   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lcom/iafenvoy/iceandfire/data/DragonType;getCrystalItem()Lnet/minecraft/world/item/Item;"
)
   )
   private Item dragonmaid$universalCrystal(DragonType type, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!player.isSpectator() && stack.is((Item)ModItems.TRINITY_DRAGON_GEM.get())) {
         Level level = (Level)this.level();
         if (level instanceof ServerLevel serverLevel) {
            TrinityDragonGemItem.clearDeadBinding(stack, serverLevel);
         }

         return stack.getItem();
      } else {
         return type.getCrystalItem();
      }
   }

   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;isModelDead()Z"
)
   )
   private boolean dragonmaid$allowInjuryFeeding(EntityDragonBase dragon, Player player, InteractionHand hand) {
      return dragon.isModelDead() && (!HumanoidLife.isInjured(dragon) || !InjuryRecovery.nativeInteraction(dragon, player, hand));
   }

   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;isFood(Lnet/minecraft/world/item/ItemStack;)Z"
)
   )
   private boolean dragonmaid$noInjuredBreeding(EntityDragonBase dragon, ItemStack stack) {
      return !HumanoidLife.isInjured(dragon) && dragon.isFood(stack);
   }

   @Inject(
      method = {"mobInteract"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$finishFeeding(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      InjuryRecovery.finish((EntityDragonBase)(Object)this);
   }

   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;heal(F)V"
)
   )
   private void dragonmaid$mealHealingFloor(EntityDragonBase dragon, float amount, Player player, InteractionHand hand) {
      ItemStack stack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
      dragon.heal(stack.is((Item)IafItems.DRAGON_MEAL.get()) ? InjuryRecovery.mealHealing(amount) : amount);
   }

   @Unique
   private boolean dragonmaid$injuryInteraction(Player player, InteractionHand hand) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!HumanoidLife.isInjured(dragon)) {
         return false;
      } else {
         ItemStack stack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
         if (stack.is((Item)IafItems.SICKLY_DRAGON_MEAL.get())) {
            if (!((Level)this.level()).isClientSide && dragon.isOwnedBy(player) && !player.isSpectator()) {
               player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_sickly_meal"), true);
            }

            return true;
         } else if (InjuryRecovery.nativeInteraction(dragon, player, hand)) {
            return false;
         } else if (dragon.isOwnedBy(player) && !player.isSpectator() && player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
            if (hand == InteractionHand.MAIN_HAND) {
               dragon.openInventory(player);
            }

            return true;
         } else {
            if (!((Level)this.level()).isClientSide && hand == InteractionHand.MAIN_HAND && !player.isSpectator()) {
               if (!dragon.isOwnedBy(player)) {
                  player.displayClientMessage(Component.translatable("message.dragonmaid.execution_owner_only"), true);
               } else if (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
                  player.displayClientMessage(Component.translatable("message.dragonmaid.injury_alive"), true);
               } else if (player.mayBuild() && player.getMainHandItem().is(HumanoidLife.EXECUTION_TOOLS) && player instanceof ServerPlayer) {
                  ServerPlayer serverPlayer = (ServerPlayer)player;
                  if (dragon.getHealth() > 0.0F) {
                     player.displayClientMessage(Component.translatable("message.dragonmaid.execution_requires_zero_health"), true);
                  } else {
                     ExecutionConfirmation.request(serverPlayer, dragon);
                  }
               } else if (player.getItemInHand(hand).getItem() instanceof ItemDragonHorn) {
                  player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_horn"), true);
               } else {
                  player.displayClientMessage(Component.translatable("message.dragonmaid.requires_execution"), true);
               }
            }

            return true;
         }
      }
   }

   @Inject(
      method = {"createNavigator(Lnet/minecraft/world/level/Level;Lcom/iafenvoy/uranus/object/entity/pathfinding/raycoms/AdvancedPathNavigate$MovementType;Lcom/iafenvoy/uranus/object/entity/pathfinding/raycoms/PathingStuckHandler;F)Lnet/minecraft/world/entity/ai/navigation/PathNavigation;"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$navigation(Level world, AdvancedPathNavigate.MovementType type, PathingStuckHandler handler, float width, CallbackInfoReturnable<PathNavigation> cir) {
      if (this.dragonmaid$isHumanoid()) {
         if (HumanoidWater.canDive((EntityDragonBase)(Object)this)) {
            this.navigation = new HumanoidAmphibiousNavigation(this, world);
            cir.setReturnValue(this.navigation);
            return;
         }

         GroundPathNavigation nav = new HumanoidGroundNavigation(this, world);
         nav.setCanFloat(true);
         this.navigation = nav;
         cir.setReturnValue(nav);
      }

   }

   @Inject(
      method = {"switchNavigator"},
      remap = false,
      at = {@At("TAIL")}
   )
   private void dragonmaid$humanMoveControl(int type, CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         this.moveControl = new HumanoidMoveControl((EntityDragonBase)(Object)this);
      }

   }

   public float getPathfindingMalus(BlockPathTypes type) {
      float original = super.getPathfindingMalus(type);
      return this.dragonmaid$isHumanoid() ? HumanoidHazards.malus(this, type, original) : original;
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$walk(Vec3 movement, CallbackInfo ci) {
      if (this.dragonmaid$isHumanoid()) {
         EntityDragonBase dragon = (EntityDragonBase)(Object)this;
         if (HumanoidFlight.airborne(dragon)) {
            boolean var10000;
            label51: {
               LivingEntity var9 = dragon.getControllingPassenger();
               if (var9 instanceof Player) {
                  Player rider = (Player)var9;
                  if (((RiderJumpAccessor)rider).dragonmaid$riderJumping()) {
                     var10000 = true;
                     break label51;
                  }
               }

               var10000 = false;
            }

            boolean jumping = var10000;
            this.dragonmaid$flightControl().travel(movement, jumping);
         } else if (!HumanoidGroundMount.active(dragon)) {
            if (!HumanoidWater.travel(dragon, movement)) {
               super.travel(dragon.canMove() ? movement : Vec3.ZERO);
            }
         } else {
            boolean leavingGround = this.isControlledByLocalInstance() && this.onGround() && !this.isInWaterOrBubble() && !this.isInLava() && !this.shouldDiscardFriction();
            BlockPos ground = leavingGround ? this.getBlockPosBelowThatAffectsMyMovement() : null;
            super.travel(movement);
            if (ground != null && !this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
               float friction = ((Level)this.level()).getBlockState(ground).getFriction(this.level(), ground, this);
               if (friction > 0.0F) {
                  this.setDeltaMovement(this.getDeltaMovement().multiply(1.0D / (double)friction, 1.0D, 1.0D / (double)friction));
               }
            }
         }

         ci.cancel();
      }

   }

   @Inject(
      method = {"isInWater"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$water(CallbackInfoReturnable<Boolean> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(super.isInWater());
      }

   }

   @Inject(
      method = {"getHeadPosition"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$head(CallbackInfoReturnable<Vec3> cir) {
      if (this.dragonmaid$isHumanoid()) {
         cir.setReturnValue(this.getEyePosition());
      }

   }
}
