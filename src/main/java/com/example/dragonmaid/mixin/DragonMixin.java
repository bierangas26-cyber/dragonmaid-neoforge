package com.example.dragonmaid.mixin;

import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.combat.BondRescueGoal;
import com.example.dragonmaid.combat.BuckthornLure;
import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.DragonRetaliation;
import com.example.dragonmaid.combat.HumanoidRoar;
import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.example.dragonmaid.combat.MiniatureEscortGoal;
import com.example.dragonmaid.combat.NativeHostileTargetGoal;
import com.example.dragonmaid.combat.NativeRetaliationGoal;
import com.example.dragonmaid.combat.ReunionGoal;
import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.item.BuckthornDragonMealItem;
import com.example.dragonmaid.item.GemBindingDeaths;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.At.Shift;
import net.neoforged.neoforge.registries.DeferredItem;
import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.CompanionDefense;
import com.example.dragonmaid.combat.DragonArmor;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.inventory.DragonBagPickupGoal;
import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.combat.HumanoidCombat;
import com.example.dragonmaid.combat.HumanoidGoal;
import com.example.dragonmaid.combat.HumanoidIdleLook;
import com.example.dragonmaid.combat.HumanoidTailSweep;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.NativeCompanionTargetGoal;
import com.example.dragonmaid.combat.RestReturnGoal;
import com.example.dragonmaid.combat.TailSweepSync;
import com.example.dragonmaid.combat.WildDragonCombat;
import com.example.dragonmaid.combat.WildDragonTargetGoal;
import com.example.dragonmaid.compat.HumanoidForge;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.example.dragonmaid.data.HumanoidGroundMount;
import com.example.dragonmaid.data.HumanoidHealth;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.data.InjuryRecovery;
import com.example.dragonmaid.data.LifeStateMigration;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.TrinityDragonGemItem;
import net.minecraft.server.level.ServerLevel;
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
import com.example.dragonmaid.compat.IafCompatConfig;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.GorgonEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.item.DragonHornItem;
import com.iafenvoy.uranus.object.entity.pathfinding.raycoms.PathingStuckHandler;
import com.iafenvoy.uranus.object.entity.pathfinding.raycoms.AdvancedPathNavigate.MovementType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.entity.Entity.MoveFunction;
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
import net.minecraft.world.level.pathfinder.PathType;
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

@Mixin(remap = false, value = {DragonBaseEntity.class})
public abstract class DragonMixin extends TamableAnimal implements DragonState, CombatLists.Holder, MiniatureForm.Holder, HumanoidFlight.Access, DragonBagPickupGoal.Holder {
    @Unique
    private static final EntityDataAccessor<Integer> DRAGONMAID_KNOWLEDGE = SynchedEntityData.defineId(DragonBaseEntity.class, EntityDataSerializers.INT);
    @Unique
    private static final EntityDataAccessor<Boolean> DRAGONMAID_HUMANOID = SynchedEntityData.defineId(DragonBaseEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Integer> DRAGONMAID_ACTION = SynchedEntityData.defineId(DragonBaseEntity.class, EntityDataSerializers.INT);
    /** 1.2.7: knowledge 只占低 14 位，高 18 位让给 {@link HumanoidFlight} 的同步状态。 */
    @Unique
    private static final int DRAGONMAID_KNOWLEDGE_MASK = 16383;
    @Unique
    private static final int DRAGONMAID_IDLE_LOOK_BIT = 256;
    @Unique
    private static final int DRAGONMAID_FROSTY_TAIL_BIT = 512;
    @Unique
    private static final int DRAGONMAID_FAST_CLAW_BIT = 1024;
    @Unique
    private static final int DRAGONMAID_SEAL_SWIFTNESS_BIT = 128;
    @Unique
    private static final int DRAGONMAID_ACTION_MASK = 127;
    @Unique
    private static final int DRAGONMAID_ACTION_FLAGS = 1920;
    @Unique
    private static final EntityDataAccessor<Boolean> DRAGONMAID_EXECUTED = SynchedEntityData.defineId(DragonBaseEntity.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private static final EntityDataAccessor<Boolean> DRAGONMAID_LIFE_TRACKED = SynchedEntityData.defineId(
        DragonBaseEntity.class, EntityDataSerializers.BOOLEAN
    );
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
    private int dragonmaid$ignoredOwnerId = -1;
    @Unique
    private int dragonmaid$ignoredOwnerHit;
    @Unique
    private CompanionAffinity.Meal dragonmaid$handFedMeal;
    @Unique
    private LivingEntity dragonmaid$retaliationAttacker;
    @Unique
    private int dragonmaid$retaliationHitTick;
    @Unique
    private MiniatureEscortGoal dragonmaid$miniEscort;
    @Unique
    private Appearance dragonmaid$appearance = Appearance.DEFAULT;
    @Unique
    private final CombatLists dragonmaid$rules = new CombatLists();
    @Unique
    private boolean dragonmaid$combatInterruptedRest;
    @Unique
    private RestReturnGoal dragonmaid$restReturn;
    @Unique
    private int dragonmaid$recoveryTicks;
    @Unique
    private HumanoidGoal dragonmaid$combatGoal;
    @Unique
    private final DragonAccessoryInventory dragonmaid$accessories = new DragonAccessoryInventory((DragonBaseEntity)(Object)this);
    @Unique
    private final DragonStorageInventory dragonmaid$storage = new DragonStorageInventory();
    @Unique
    private int dragonmaid$knowledgeLevel;
    @Unique
    private CompoundTag dragonmaid$knowledgeProgress = new CompoundTag();
    @Unique
    private boolean dragonmaid$small;
    @Unique
    private boolean dragonmaid$miniWorn;
    @Unique
    private DragonBagPickupGoal dragonmaid$pickupGoal;

    @Inject(
        method = {"playSound"},
        at = {@At(
            value = "FIELD",
            remap = false,
            opcode = 180,
            ordinal = 0,
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;headPart:Lcom/iafenvoy/iceandfire/entity/DragonPartEntity;"
        )},
        cancellable = true
    )
    private void dragonmaid$humanoidVoiceAtHead(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
            if (sound == SoundEvents.GENERIC_EAT) {
                Vec3 head = this.getEyePosition();
                this.level().playSound(null, head.x, head.y, head.z, sound, this.getSoundSource(), volume, pitch);
            } else {
                float voicePitch = dragon.getDragonStage() == 3 ? pitch + 0.5F : pitch;
                this.level().playSound(null, dragon, sound, this.getSoundSource(), volume, voicePitch);
            }

            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"spawnItemCrackParticles"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$feedingAtMouth(Item item, CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            if (!this.level().isClientSide) {
                FeedingEffectMessage.send((DragonBaseEntity)(Object)this, item);
            }

            ci.cancel();
        }
    }

    protected DragonMixin(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Shadow(remap = false)
    protected abstract void switchNavigator(int var1);

    @Shadow(remap = false)
    protected abstract boolean isBreakable(BlockPos var1, BlockState var2, float var3, DragonBaseEntity var4);

    @Override
    public boolean dragonmaid$canBreakBlock(BlockPos pos, BlockState state) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        float f = IafCompatConfig.dragonGriefing != 1 && entitydragonbase.getDragonStage() > 3 ? 5.0F : 2.0F;
        return this.isBreakable(pos, state, f, entitydragonbase);
    }

    @Inject(remap = false, method = {"hurt"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$guardDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        // 1.2.7: 人形龙睡着时客户端侧的伤害也不该走原版处理（否则会先播受击动画再被服务端纠正）。
        if (this.level().isClientSide && this.dragonmaid$isHumanoid() && dragon.isSleeping()
            || DragonAccessories.blocksOwnerDamage(dragon, source)) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(
        method = {"hurt"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/TamableAnimal;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
        )
    )
    private boolean dragonmaid$settleOwnerHit(TamableAnimal ignored, DamageSource source, float amount) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        if (!this.level().isClientSide
            && source.getEntity() instanceof Player owner
            && source.getDirectEntity() == owner
            && dragon.isTame()
            && dragon.isOwnedBy(owner)) {
            float health = this.getHealth();
            float maxHealth = this.getMaxHealth();
            boolean injured = HumanoidLife.isInjured(dragon);
            boolean inCombat = dragon.getTarget() != null && HumanoidTargetGoal.isEnemy(dragon, dragon.getTarget());
            boolean accepted = super.hurt(source, amount);
            if (accepted) {
                CompanionAffinity.ownerHit(dragon, owner.getUUID(), health - this.getHealth(), maxHealth, inCombat, !injured && HumanoidLife.isInjured(dragon));
            }

            return accepted;
        } else {
            return super.hurt(source, amount);
        }
    }

    @Inject(
        method = {"remove"},
        at = {@At("HEAD")}
    )
    private void dragonmaid$dropAccessoriesOnRemoval(RemovalReason reason, CallbackInfo ci) {
        if (reason == RemovalReason.KILLED) {
            DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
            if (dragon.isTame()) {
                CompanionAffinity.archive(dragon);
            }

            DragonAccessories.dropAll(dragon);
        }
    }

    @Inject(
        method = {"hurt"},
        at = {@At("RETURN")}
    )
    private void dragonmaid$wakeOnDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        if (!this.level().isClientSide && dragon.isTame() && (Boolean)cir.getReturnValue() && !(amount <= 0.0F) && DragonRetaliation.canRespond(dragon)) {
            if (source.getEntity() instanceof LivingEntity attacker && HumanoidTargetGoal.isEnemy(dragon, attacker)) {
                if (!DragonRetaliation.inRange(dragon, attacker)) {
                    return;
                }

                this.dragonmaid$retaliationAttacker = attacker;
                this.dragonmaid$retaliationHitTick = this.tickCount;
                this.dragonmaid$wakeForCombat(attacker);
                return;
            }

            if (DragonForms.unlocked(dragon)) {
                this.dragonmaid$wakeForCombat(null);
            }
        }
    }

    @Override
    public void dragonmaid$wakeForOwnerDamage(long timestamp, LivingEntity attacker) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        if (!this.level().isClientSide
            && DragonForms.unlocked(dragon)
            && !dragon.isModelDead()
            && dragon.isAlive()
            && timestamp != this.dragonmaid$lastOwnerDamage) {
            this.dragonmaid$lastOwnerDamage = timestamp;
            if (CompanionAffinity.sleepsThroughOwnerDamage(dragon)) {
                this.dragonmaid$ignoreOwnerHurtMemory(dragon.getOwner());
            } else {
                this.dragonmaid$wakeForCombat(attacker);
            }
        }
    }

    @Override
    public boolean dragonmaid$ignoreOwnerHurtMemory(LivingEntity owner) {
        if (owner != null && owner.getLastHurtByMob() != null && !this.level().isClientSide) {
            int hit = owner.getLastHurtByMobTimestamp();
            if (CompanionAffinity.sleepsThroughOwnerDamage((DragonBaseEntity)(Object)this)) {
                this.dragonmaid$ignoredOwnerId = owner.getId();
                this.dragonmaid$ignoredOwnerHit = hit;
                return true;
            } else {
                return this.dragonmaid$ignoredOwnerId == owner.getId() && this.dragonmaid$ignoredOwnerHit == hit;
            }
        } else {
            return false;
        }
    }

    @Override
    public void dragonmaid$wakeForCompanionDamage(LivingEntity attacker) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (CompanionDefense.canRespond(entitydragonbase)) {
            this.dragonmaid$wakeForCombat(attacker);
        }
    }

    @Unique
    private void dragonmaid$wakeForCombat(LivingEntity attacker) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        this.dragonmaid$awakeUntil = this.level().getGameTime() + 100L;
        dragon.setInSittingPose(false);
        dragon.sleepProgress = 0.0F;
        dragon.prevAnimationProgresses[1] = 0.0F;
        dragon.lookingForRoostAIFlag = false;
        boolean canTarget = attacker != null
            && HumanoidTargetGoal.isEnemy(dragon, attacker)
            && (!this.dragonmaid$isHumanoid() || GuardEscort.reachableTarget(dragon, attacker));
        if (canTarget || BondRescueGoal.sweeping(dragon)) {
            if (dragon.getCommand() == 1) {
                RestReturnGoal.Spot spot = RestReturnGoal.Spot.at(dragon);
                dragon.setCommand(0);
                this.dragonmaid$setCombatInterruptedRest(true, spot);
            } else if (this.dragonmaid$isReturningToRest()) {
                this.dragonmaid$restReturn.interrupt(this.dragonmaid$restReturn.spot());
            }

            if (canTarget) {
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
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        if (sleeping && HumanoidGroundMount.active(dragon)) {
            ci.cancel();
        } else if (sleeping && !this.level().isClientSide && this.dragonmaid$isReturningToRest()) {
            ci.cancel();
        } else if (sleeping && !this.level().isClientSide && BuckthornLure.isChasing(dragon)) {
            ci.cancel();
        } else {
            if (sleeping
                && !this.level().isClientSide
                && (DragonForms.unlocked(dragon) || dragon.isTame() && this.level().getGameTime() < this.dragonmaid$awakeUntil)
                && !dragon.isModelDead()
                && (this.level().getGameTime() < this.dragonmaid$awakeUntil || dragon.getTarget() != null && HumanoidTargetGoal.isEnemy(dragon, dragon.getTarget()))
                )
             {
                ci.cancel();
            }
        }
    }

    @Inject(
        method = {"setBreathingFire"},
        remap = false,
        at = {@At("HEAD")},
        cancellable = true
    )
    private void dragonmaid$resetNativeBreathTimer(boolean breathing, CallbackInfo ci) {
        if (breathing && HumanoidLife.isInjured((DragonBaseEntity)(Object)this)) {
            ci.cancel();
        } else {
            if (!breathing && !this.level().isClientSide) {
                LivingSealCombat.endBreath((DragonBaseEntity)(Object)this);
            }

            if (!breathing && this.dragonmaid$isHumanoid()) {
                this.dragonmaid$setNativeBreathTicks(0);
            }
        }
    }

    @Inject(
        method = {"roar"},
        remap = false,
        at = {@At("HEAD")},
        cancellable = true
    )
    private void dragonmaid$skipHumanRoarWhileUnavailable(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()
            && (this.level().isClientSide || !this.isAlive() || this.isSleeping() || this.isSilent() || HumanoidRoar.isRoaring((DragonBaseEntity)(Object)this))) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"defineSynchedData"},
        at = {@At("TAIL")})
    private void dragonmaid$define(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(DRAGONMAID_KNOWLEDGE, 0);
        builder.define(DRAGONMAID_HUMANOID, false);
        builder.define(DRAGONMAID_ACTION, 0);
        builder.define(DRAGONMAID_EXECUTED, false);
        builder.define(DRAGONMAID_LIFE_TRACKED, false);
    }

    @Override
    public CombatLists dragonmaid$combatLists() {
        return this.dragonmaid$rules;
    }

    @Override
    public Appearance dragonmaid$getAppearance() {
        return this.dragonmaid$appearance;
    }

    @Override
    public void dragonmaid$setAppearance(Appearance look) {
        this.dragonmaid$appearance = look;
    }

    @Override
    public int dragonmaid$getKnowledge() {
        return (Integer)this.entityData.get(DRAGONMAID_KNOWLEDGE) & DRAGONMAID_KNOWLEDGE_MASK;
    }

    /** 1.2.7: 复用人形 synched data 的高位同步飞行状态（{@link HumanoidFlight.Access}）。 */
    @Override
    public int dragonmaid$flightData() {
        return (Integer)this.entityData.get(DRAGONMAID_KNOWLEDGE) >>> 14;
    }

    @Override
    public void dragonmaid$flightData(int flight) {
        this.entityData.set(DRAGONMAID_KNOWLEDGE, flight << 14 | this.dragonmaid$getKnowledge());
    }

    @Override
    public HumanoidFlight dragonmaid$flightControl() {
        if (this.dragonmaid$flight == null) {
            this.dragonmaid$flight = new HumanoidFlight((DragonBaseEntity)(Object)this);
        }

        return this.dragonmaid$flight;
    }

    @Override
    public CompoundTag dragonmaid$getKnowledgeProgress() {
        return this.dragonmaid$knowledgeProgress;
    }

    @Override
    public int dragonmaid$getKnowledgeLevel() {
        return Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), this.dragonmaid$knowledgeLevel);
    }

    @Override
    public void dragonmaid$setKnowledgeLevel(int value) {
        this.dragonmaid$knowledgeLevel = Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), value);
        if ((Object)this instanceof KnowledgeSupport.FireRiderAccess fire) {
            fire.dragonmaid$setFireRiderProtection(this.dragonmaid$knowledgeLevel >= 3);
        }

        if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
            this.dragonmaid$accessories.invalidateEffects();
        }

        if (!this.dragonmaid$loading) {
            RecallTracking.changed((DragonBaseEntity)(Object)this);
        }
    }

    @Override
    public void dragonmaid$setKnowledge(int value) {
        this.entityData.set(DRAGONMAID_KNOWLEDGE, this.dragonmaid$flightData() << 14 | Knowledge.clamp(value));
        this.dragonmaid$knowledgeLevel = Knowledge.normalizeLevel(this.dragonmaid$getKnowledge(), this.dragonmaid$knowledgeLevel);
        if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
            DragonAccessories.refresh((DragonBaseEntity)(Object)this);
        }

        if (!this.dragonmaid$loading) {
            RecallTracking.changed((DragonBaseEntity)(Object)this);
        }
    }

    @Override
    public boolean dragonmaid$isHumanoid() {
        return (Boolean)this.entityData.get(DRAGONMAID_HUMANOID);
    }

    @Override
    public boolean dragonmaid$isIdleLooking() {
        return ((Integer)this.entityData.get(DRAGONMAID_ACTION) & 256) != 0;
    }

    @Override
    public void dragonmaid$setIdleLooking(boolean looking) {
        int i = (Integer)this.entityData.get(DRAGONMAID_ACTION);
        this.entityData.set(DRAGONMAID_ACTION, looking ? i | 256 : i & -257);
    }

    @Override
    public void dragonmaid$setHumanoid(boolean value) {
        if (this.dragonmaid$isHumanoid() != value) {
            // 1.2.7: 从人形切回龙形时先把乘客放下，否则会带着人变成龙体尺寸。
            if (!value && !this.level().isClientSide && this.isVehicle()) {
                this.ejectPassengers();
                ((DragonBaseEntity)(Object)this).setControlState((byte)0);
            }

            this.entityData.set(DRAGONMAID_HUMANOID, value);
            if (!this.dragonmaid$loading) {
                HumanoidHealth.refresh((DragonBaseEntity)(Object)this);
            }

            this.dragonmaid$refreshForm();
            if (!this.dragonmaid$loading) {
                RecallTracking.changed((DragonBaseEntity)(Object)this);
            }
        }
    }

    @Override
    public boolean dragonmaid$hasFrostyTail() {
        return ((Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_FROSTY_TAIL_BIT) != 0;
    }

    @Override
    public void dragonmaid$setFrostyTail(boolean equipped) {
        int state = (Integer)this.entityData.get(DRAGONMAID_ACTION);
        this.entityData.set(DRAGONMAID_ACTION, equipped ? state | DRAGONMAID_FROSTY_TAIL_BIT : state & ~DRAGONMAID_FROSTY_TAIL_BIT);
    }

    @Override
    public boolean dragonmaid$hasSealSwiftness() {
        return ((Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_SEAL_SWIFTNESS_BIT) != 0;
    }

    @Override
    public void dragonmaid$setSealSwiftness(boolean equipped) {
        int state = (Integer)this.entityData.get(DRAGONMAID_ACTION);
        this.entityData.set(DRAGONMAID_ACTION, equipped ? state | DRAGONMAID_SEAL_SWIFTNESS_BIT : state & ~DRAGONMAID_SEAL_SWIFTNESS_BIT);
    }

    @Inject(
        method = {"getFlightSpeedModifier"},
        at = {@At("RETURN")},
        cancellable = true,
        remap = false
    )
    private void dragonmaid$sealFlightSpeed(CallbackInfoReturnable<Double> cir) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        if (this.dragonmaid$hasSealSwiftness() && !this.dragonmaid$isHumanoid() && (dragon.isFlying() || dragon.isHovering())) {
            cir.setReturnValue(cir.getReturnValueD() * 1.2);
        }
    }

    @Override
    public boolean dragonmaid$isFastClaw() {
        return ((Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_FAST_CLAW_BIT) != 0;
    }

    @Override
    public int dragonmaid$getMeleeMotion() {
        return (Integer)this.entityData.get(DRAGONMAID_ACTION) >>> 11;
    }

    @Override
    public void dragonmaid$setMeleeMotion(int motion) {
        if (!this.dragonmaid$tailOwnsAction()) {
            int old = (Integer)this.entityData.get(DRAGONMAID_ACTION);
            this.entityData.set(DRAGONMAID_ACTION, old & DRAGONMAID_ACTION_FLAGS | 1 | motion << 11);
        }
    }

    @Override
    public void dragonmaid$setBladeMotion(int action, int started) {
        if (!this.dragonmaid$tailOwnsAction()) {
            int flags = (Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_ACTION_FLAGS & ~DRAGONMAID_FAST_CLAW_BIT;
            this.entityData.set(DRAGONMAID_ACTION, flags | action & DRAGONMAID_ACTION_MASK | started << 11);
        }
    }

    /** 尾扫进行中时它占用 action 通道，别的动作不能改写，避免尾扫被打断。 */
    @Unique
    private boolean dragonmaid$tailOwnsAction() {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        return !this.level().isClientSide && TailSweepSync.isBusy(dragon) && HumanoidTailSweep.canAct(dragon);
    }

    @Override
    public boolean dragonmaid$small() {
        return this.dragonmaid$small;
    }

    @Override
    public boolean dragonmaid$miniWorn() {
        return this.dragonmaid$miniWorn;
    }

    @Override
    public boolean dragonmaid$readingSize() {
        return this.dragonmaid$loading;
    }

    @Override
    public void dragonmaid$sizeState(boolean small, boolean worn) {
        this.dragonmaid$small = small;
        this.dragonmaid$miniWorn = worn;
    }

    @Override
    public DragonBagPickupGoal dragonmaid$pickupGoal() {
        return this.dragonmaid$pickupGoal;
    }

    @Override
    public int dragonmaid$getAction() {
        return (Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_ACTION_MASK;
    }

    @Override
    public void dragonmaid$setAction(int value) {
        if (value == 6 || !this.dragonmaid$tailOwnsAction()) {
            int flags = (Integer)this.entityData.get(DRAGONMAID_ACTION) & DRAGONMAID_ACTION_FLAGS;
            if (!this.level().isClientSide) {
                if (value == 1 && DragonCombatAccessories.wild((DragonBaseEntity)(Object)this)) {
                    flags |= DRAGONMAID_FAST_CLAW_BIT;
                } else {
                    flags &= ~DRAGONMAID_FAST_CLAW_BIT;
                }
            }

            int motion = value == 1 ? this.dragonmaid$getMeleeMotion() << 11 : 0;
            this.entityData.set(DRAGONMAID_ACTION, motion | flags | value & DRAGONMAID_ACTION_MASK);
        }
    }

    @Override
    public boolean dragonmaid$isExecuted() {
        return (Boolean)this.entityData.get(DRAGONMAID_EXECUTED);
    }

    @Override
    public void dragonmaid$setExecuted(boolean value) {
        boolean newlyExecuted = value && !this.dragonmaid$isExecuted();
        if (newlyExecuted && !this.dragonmaid$loading) {
            RecallTracking.executed((DragonBaseEntity)(Object)this);
        }

        this.entityData.set(DRAGONMAID_EXECUTED, value);
        if (newlyExecuted && !this.dragonmaid$loading) {
            CompanionAffinity.archive((DragonBaseEntity)(Object)this);
        }

        if (newlyExecuted && !this.dragonmaid$loading) {
            GemBindingDeaths.markDead((DragonBaseEntity)(Object)this);
        }

        if (newlyExecuted && !this.dragonmaid$loading) {
            DragonAccessories.dropAll((DragonBaseEntity)(Object)this);
        }
    }

    @Override
    public DragonAccessoryInventory dragonmaid$getAccessories() {
        return this.dragonmaid$accessories;
    }

    @Override
    public DragonStorageInventory dragonmaid$getStorage() {
        return this.dragonmaid$storage;
    }

    @Override
    public boolean dragonmaid$isLifeTracked() {
        return (Boolean)this.entityData.get(DRAGONMAID_LIFE_TRACKED);
    }

    @Override
    public void dragonmaid$setLifeTracked(boolean value) {
        this.entityData.set(DRAGONMAID_LIFE_TRACKED, value);
    }

    @Override
    public LivingEntity dragonmaid$getRetaliationAttacker() {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        LivingEntity attacker = this.dragonmaid$retaliationAttacker;
        return attacker == null || dragon.getTarget() != attacker && this.tickCount - this.dragonmaid$retaliationHitTick > 200 ? null : attacker;
    }

    @Override
    public boolean dragonmaid$isCombatInterruptedRest() {
        return this.dragonmaid$combatInterruptedRest;
    }

    @Override
    public void dragonmaid$setCombatInterruptedRest(boolean interrupted) {
        this.dragonmaid$setCombatInterruptedRest(interrupted, null);
    }

    /** 1.2.7: 打断休息时记下休息点，战斗结束后自主飞回去。 */
    public void dragonmaid$setCombatInterruptedRest(boolean interrupted, RestReturnGoal.Spot spot) {
        this.dragonmaid$combatInterruptedRest = interrupted;
        if (this.dragonmaid$restReturn != null) {
            this.dragonmaid$restReturn.interrupt(interrupted ? spot : null);
        }
    }

    @Override
    public boolean dragonmaid$isReturningToRest() {
        return this.dragonmaid$restReturn != null && this.dragonmaid$restReturn.returning();
    }

    public RestReturnGoal.Spot dragonmaid$getInterruptedRestSpot() {
        return this.dragonmaid$restReturn == null ? null : this.dragonmaid$restReturn.spot();
    }

    @Override
    public int dragonmaid$getNativeBreathTicks() {
        return ((DragonBaseEntity)(Object)this).fireBreathTicks;
    }

    @Override
    public void dragonmaid$setNativeBreathTicks(int ticks) {
        ((DragonBaseEntity)(Object)this).fireBreathTicks = ticks;
    }

    @Override
    public int dragonmaid$getRecoveryTicks() {
        return this.dragonmaid$recoveryTicks;
    }

    @Override
    public void dragonmaid$setRecoveryTicks(int ticks) {
        this.dragonmaid$recoveryTicks = Math.max(0, ticks) % 24000;
    }

    @ModifyVariable(
        method = {"setTarget"},
        at = @At("HEAD"),
        argsOnly = true
    )
    private LivingEntity dragonmaid$restWithoutTarget(LivingEntity target) {
        if (CombatLists.rejects((DragonBaseEntity)(Object)this, target)) {
            return null;
        } else {
            return !this.dragonmaid$isReturningToRest()
                    && !HumanoidLife.isInjured((DragonBaseEntity)(Object)this)
                    && (this.dragonmaid$miniEscort == null || !this.dragonmaid$miniEscort.rejects(target))
                ? BuckthornLure.target((DragonBaseEntity)(Object)this, target)
                : null;
        }
    }

    public Component getDisplayName() {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        Component component = super.getDisplayName();
        return (Component)(this.dragonmaid$isLifeTracked() && entitydragonbase.isModelDead()
            ? component.copy().append(Component.translatable(this.dragonmaid$isExecuted() ? "label.dragonmaid.fully_dead" : "label.dragonmaid.injured"))
            : component);
    }

    @Override
    public void dragonmaid$refreshForm() {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        LivingEntity livingentity = !this.level().isClientSide && this.dragonmaid$combatInterruptedRest ? entitydragonbase.getTarget() : null;
        if (!this.level().isClientSide) {
            TailSweepSync.cancel(entitydragonbase);
        }

        if (!this.level().isClientSide && this.dragonmaid$flight != null) {
            this.dragonmaid$flight.reset();
        }

        this.dragonmaid$lastForm = this.dragonmaid$isHumanoid();
        // 1.21.1 / IAF CE 2.0: updateParts() 不再做 null 检查（headPart.copyPosition 直接 NPE）。
        // 客户端不管理 part 实体（part 的增删由服务端 removeParts/updateScale 后随实体同步下发），
        // 故这里只在服务端处理；且服务端重建必须用 updateScale()（对 null part 会创建），不能用 updateParts()。
        if (!this.level().isClientSide) {
            entitydragonbase.removeParts();
            if (!this.dragonmaid$isHumanoid()) {
                entitydragonbase.updateScale(entitydragonbase.getRenderSize() / 3.0F);
            }
        }

        entitydragonbase.setFlying(false);
        entitydragonbase.setHovering(false);
        entitydragonbase.setTackling(false);
        entitydragonbase.setBreathingFire(false);
        HumanoidCombat.stopBreath(entitydragonbase);
        entitydragonbase.burningTarget = null;
        entitydragonbase.setTarget(null);
        this.dragonmaid$setAction(0);
        this.navigation.stop();
        if (!this.level().isClientSide) {
            this.switchNavigator(0);
        }

        this.refreshDimensions();

        if (livingentity != null && HumanoidTargetGoal.isEnemy(entitydragonbase, livingentity)) {
            entitydragonbase.setTarget(livingentity);
        }
    }

    @Inject(remap = false, method = {"addAdditionalSaveData"},
        at = {@At("TAIL")})
    private void dragonmaid$save(CompoundTag tag, CallbackInfo ci) {
        CompoundTag compoundtag = new CompoundTag();
        compoundtag.putInt("Version", 6);
        compoundtag.putInt("Knowledge", this.dragonmaid$getKnowledge());
        compoundtag.putInt("KnowledgeLevel", this.dragonmaid$getKnowledgeLevel());
        compoundtag.put("KnowledgeProgress", this.dragonmaid$knowledgeProgress.copy());
        compoundtag.putBoolean("Miniature", this.dragonmaid$small);
        compoundtag.putBoolean("MiniWorn", this.dragonmaid$miniWorn);
        compoundtag.putString("PickupMode", this.dragonmaid$storage.pickupMode().name());
        compoundtag.putBoolean("Humanoid", this.dragonmaid$isHumanoid());
        compoundtag.putBoolean("Executed", this.dragonmaid$isExecuted());
        compoundtag.putBoolean("LifeTracked", this.dragonmaid$isLifeTracked());
        this.dragonmaid$appearance.mergeWings(Appearance.key((DragonBaseEntity)(Object)this)).save(compoundtag);
        this.dragonmaid$rules.save(compoundtag);
        compoundtag.putBoolean("CombatInterruptedRest", this.dragonmaid$combatInterruptedRest);
        RestReturnGoal.Spot restSpot = this.dragonmaid$getInterruptedRestSpot();
        if (this.dragonmaid$combatInterruptedRest && restSpot != null) {
            compoundtag.put("InterruptedRestSpot", restSpot.save());
        }

        compoundtag.putInt("RecoveryTicks", this.dragonmaid$recoveryTicks);
        compoundtag.put("Accessories", this.dragonmaid$accessories.save());
        compoundtag.put("Storage", this.dragonmaid$storage.save());
        if (this.dragonmaid$combatGoal != null) {
            compoundtag.put("Combat", this.dragonmaid$combatGoal.saveCombatState());
        }

        tag.putBoolean("NoAI", ((DragonBaseEntity)(Object)this).isNoAi());
        tag.put("DragonMaid", compoundtag);
    }

    @Inject(remap = false, method = {"readAdditionalSaveData"},
        at = {@At("HEAD")})
    private void dragonmaid$beginLoad(CompoundTag tag, CallbackInfo ci) {
        this.dragonmaid$loading = true;
        CompoundTag state = tag.getCompound("DragonMaid");
        this.dragonmaid$appearance = Appearance.load(state);
        this.dragonmaid$rules.load(state);
    }

    @Inject(remap = false, method = {"readAdditionalSaveData"},
        at = {@At("TAIL")})
    private void dragonmaid$load(CompoundTag tag, CallbackInfo ci) {
        CompoundTag compoundtag = tag.getCompound("DragonMaid");
        this.dragonmaid$accessories.load(compoundtag.getList("Accessories", 10));
        this.dragonmaid$storage.load(compoundtag.getList("Storage", 10));
        this.dragonmaid$setKnowledge(compoundtag.getInt("Knowledge"));
        this.dragonmaid$setKnowledgeLevel(
            compoundtag.contains("KnowledgeLevel", 99) ? compoundtag.getInt("KnowledgeLevel") : Knowledge.level(compoundtag.getInt("Knowledge"))
        );
        this.dragonmaid$knowledgeProgress = compoundtag.getCompound("KnowledgeProgress").copy();
        this.dragonmaid$small = compoundtag.getBoolean("Miniature");
        this.dragonmaid$miniWorn = compoundtag.getBoolean("MiniWorn");
        this.dragonmaid$storage.loadPickupMode(compoundtag.getString("PickupMode"));
        this.dragonmaid$setHumanoid(compoundtag.getBoolean("Humanoid"));
        this.dragonmaid$setExecuted(compoundtag.getBoolean("Executed"));
        boolean flag = LifeStateMigration.trackedOnLoad(compoundtag, ((DragonBaseEntity)(Object)this).getDeathStage());
        this.dragonmaid$setLifeTracked(flag);
        this.dragonmaid$appearance = this.dragonmaid$appearance.mergeWings(Appearance.key((DragonBaseEntity)(Object)this));
        this.dragonmaid$setCombatInterruptedRest(
            compoundtag.getBoolean("CombatInterruptedRest") && ((DragonBaseEntity)(Object)this).getCommand() == 0,
            RestReturnGoal.Spot.load(compoundtag.getCompound("InterruptedRestSpot"))
        );
        this.dragonmaid$setRecoveryTicks(compoundtag.getInt("RecoveryTicks"));
        if (this.dragonmaid$combatGoal != null) {
            this.dragonmaid$combatGoal.loadCombatState(compoundtag);
        }

        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (LifeStateMigration.restoreLegacyInjuryAi(tag, entitydragonbase.isTame(), entitydragonbase.getOwnerUUID() != null, entitydragonbase.getDeathStage())) {
            this.setNoAi(false);
        }

        this.dragonmaid$loading = false;
        HumanoidHealth.refresh((DragonBaseEntity)(Object)this);
        this.dragonmaid$accessories.invalidateEffects();
    }

    @Inject(remap = false, method = {"setModelDead"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$trackNewInjury(boolean dead, CallbackInfo ci) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (!dead && !this.dragonmaid$loading && HumanoidLife.isInjured(entitydragonbase) && !InjuryRecovery.fullyHealed(this.getHealth(), this.getMaxHealth())) {
            ci.cancel();
        } else {
            if (!this.level().isClientSide && !this.dragonmaid$loading && dead && !entitydragonbase.isModelDead() && entitydragonbase.isTame()) {
                this.dragonmaid$setLifeTracked(true);
                this.dragonmaid$setExecuted(false);
                this.dragonmaid$retaliationAttacker = null;
                this.dragonmaid$setCombatInterruptedRest(false, null);
                this.dragonmaid$recoveryTicks = 0;
            } else if (!this.level().isClientSide
                && !this.dragonmaid$loading
                && !dead
                && !entitydragonbase.isRemoved()
                && entitydragonbase.getDeathStage() == 0
                && HumanoidLife.isInjured(entitydragonbase)) {
                entitydragonbase.setCommand(1);
                this.dragonmaid$awakeUntil = this.level().getGameTime() + 100L;
                entitydragonbase.setInSittingPose(false);
                entitydragonbase.sleepProgress = 0.0F;
                entitydragonbase.prevAnimationProgresses[1] = 0.0F;
                if (this.dragonmaid$isHumanoid()) {
                    entitydragonbase.modelDeadProgress = 0.0F;
                }

                this.dead = false;
                this.deathTime = 0;
                this.dragonmaid$recoveryTicks = 0;
                entitydragonbase.hurtTime = 0;
                entitydragonbase.lookingForRoostAIFlag = false;
                entitydragonbase.setFlying(false);
                entitydragonbase.setHovering(false);
                entitydragonbase.setTackling(false);
                entitydragonbase.setTarget(null);
                entitydragonbase.setLastHurtByMob(null);
                entitydragonbase.setBreathingFire(false);
                HumanoidCombat.stopBreath(entitydragonbase);
                entitydragonbase.burningTarget = null;
                this.dragonmaid$setAction(0);
                this.navigation.stop();
                this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            }
        }
    }

    @Inject(
        method = {"setCommand"},
        remap = false,
        at = {@At("HEAD")}
    )
    private void dragonmaid$replaceInterruptedRest(int command, CallbackInfo ci) {
        if (!this.dragonmaid$loading && command == 1) {
            this.dragonmaid$retaliationAttacker = null;
        }

        if (!this.dragonmaid$loading && this.dragonmaid$combatInterruptedRest) {
            this.dragonmaid$setCombatInterruptedRest(false, null);
        }
    }

    @Inject(remap = false, method = {"setAgeInTicks"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$freezeAgeTicks(int age, CallbackInfo ci) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (!this.dragonmaid$loading && HumanoidLife.isInjured(entitydragonbase) && age > entitydragonbase.getAgeInTicks()) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"setAgeInDays"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$freezeAgeDays(int days, CallbackInfo ci) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (!this.dragonmaid$loading && HumanoidLife.isInjured(entitydragonbase) && days > entitydragonbase.getAgeInDays()) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"refreshDirtyAttributes"},
        at = {@At("TAIL")})
    private void dragonmaid$accessoryArmorAfterNativeArmor(CallbackInfo ci) {
        if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
            DragonAccessories.refresh((DragonBaseEntity)(Object)this);
        }
    }

    @Inject(remap = false, method = {"setAgeInDays"},
        at = {@At("RETURN")})
    private void dragonmaid$accessoryArmorAfterGrowth(int days, CallbackInfo ci) {
        if (!this.dragonmaid$loading && this.dragonmaid$accessories != null) {
            DragonAccessories.refresh((DragonBaseEntity)(Object)this);
        }
    }

    /** 1.2.7: 四套龙铠的专属加成（火焰/冰霜/雷电亲和）叠到 IAF 原生的 armor 属性上。 */
    @Inject(remap = false, method = {"calculateArmorModifier"},
        at = {@At("RETURN")},
        cancellable = true)
    private void dragonmaid$specialtyArmorBonus(CallbackInfoReturnable<Double> cir) {
        double bonus = DragonArmor.specialtyBonus((DragonBaseEntity)(Object)this);
        if (bonus > 0.0) {
            cir.setReturnValue(cir.getReturnValueD() + bonus);
        }
    }

    @Inject(
        method = {"registerGoals"},
        at = {@At("TAIL")}
    )
    private void dragonmaid$goals(CallbackInfo ci) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        this.dragonmaid$restReturn = new RestReturnGoal(dragon);
        this.goalSelector.addGoal(-11, this.dragonmaid$restReturn);
        this.goalSelector.addGoal(-11, new ReunionGoal(dragon));
        this.goalSelector.addGoal(-12, new BondRescueGoal(dragon));
        this.dragonmaid$combatGoal = new HumanoidGoal(dragon);
        this.goalSelector.addGoal(-10, this.dragonmaid$combatGoal);
        this.dragonmaid$miniEscort = new MiniatureEscortGoal(dragon);
        this.goalSelector.addGoal(-9, this.dragonmaid$miniEscort);
        this.goalSelector.addGoal(-8, new BuckthornLure(dragon));
        this.dragonmaid$pickupGoal = new DragonBagPickupGoal(dragon);
        this.goalSelector.addGoal(9, this.dragonmaid$pickupGoal);
        this.targetSelector.addGoal(-10, new HumanoidTargetGoal(dragon));
        this.targetSelector.removeAllGoals(goal -> goal.getClass() == HurtByTargetGoal.class);
        this.targetSelector.addGoal(3, new NativeRetaliationGoal(dragon));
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

        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        BuckthornLure.check(dragon);
        if (!this.level().isClientSide
            && this.dragonmaid$retaliationAttacker != null
            && (this.dragonmaid$getRetaliationAttacker() == null || !DragonRetaliation.inRange(dragon, this.dragonmaid$retaliationAttacker))) {
            if (dragon.getTarget() == this.dragonmaid$retaliationAttacker) {
                dragon.setTarget(null);
            }

            this.dragonmaid$retaliationAttacker = null;
        }

        if (!this.isVehicle()) {
            this.dragonmaid$mountJumpHeld = false;
        }

        if (!this.level().isClientSide
            && this.dragonmaid$isHumanoid()
            && this.isVehicle()
            && !HumanoidGroundMount.canRemainMounted(dragon, this.getFirstPassenger())) {
            this.ejectPassengers();
        }

        if (!this.level().isClientSide
            && this.dragonmaid$isHumanoid()
            && (this.dragonmaid$flight != null || dragon.getDragonStage() >= 4 && (this.isVehicle() || dragon.getCommand() == 2))) {
            this.dragonmaid$flightControl().tick();
        }

        if (!this.level().isClientSide && this.dragonmaid$small != this.dragonmaid$miniWorn) {
            MiniatureForm.retry(dragon);
        }

        if (!this.level().isClientSide && this.dragonmaid$miniEscort != null) {
            this.dragonmaid$miniEscort.checkTarget();
        }

        if (!this.level().isClientSide && this.dragonmaid$isIdleLooking() && !HumanoidIdleLook.eligible(dragon)) {
            this.dragonmaid$setIdleLooking(false);
        }

        if (!this.level().isClientSide
            && this.dragonmaid$combatInterruptedRest
            && !this.dragonmaid$isReturningToRest()
            && !BondRescueGoal.sweeping(dragon)
            && !dragon.isRemoved()
            && !dragon.isNoAi()
            && !dragon.isPassenger()
            && dragon.getControllingPassenger() == null
            && !GorgonEntity.isStoneMob(dragon)) {
            LivingEntity target = dragon.getTarget();
            if (dragon.getCommand() != 0) {
                this.dragonmaid$setCombatInterruptedRest(false, null);
            } else if (target == null || !HumanoidTargetGoal.isEnemy(dragon, target)) {
                boolean holdingEnemy = dragon.getPassengers().stream().anyMatch(passenger -> {
                    if (passenger instanceof LivingEntity living && HumanoidTargetGoal.isEnemy(dragon, living)) {
                        return true;
                    }

                    return false;
                });
                if (!holdingEnemy) {
                    LivingEntity alert = this.dragonmaid$isHumanoid() ? null : CompanionDefense.recentAttacker(dragon);
                    boolean validAlert = CompanionDefense.canAssist(dragon, alert);
                    boolean finishingShake = validAlert && dragon.getAnimation() == DragonBaseEntity.ANIMATION_SHAKEPREY;
                    if (!finishingShake && validAlert && WildDragonCombat.canAcquireTargets(dragon) && dragon.canMove() && dragon.hasLineOfSight(alert)) {
                        dragon.setTarget(alert);
                    } else if (!finishingShake) {
                        this.dragonmaid$awakeUntil = 0L;
                        dragon.setTarget(null);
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
        at = {@At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/util/dragon/IafDragonFlightManager;update()V",
            shift = Shift.AFTER,
            remap = false
        )}
    )
    private void dragonmaid$landNearBait(CallbackInfo ci) {
        BuckthornLure.approachFlight((DragonBaseEntity)(Object)this);
    }

    @Inject(remap = false, method = {"tick"},
        at = {@At("TAIL")})
    private void dragonmaid$clearStoppedBreath(CallbackInfo ci) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        DragonAccessories.serverTick(entitydragonbase);
        if (!this.level().isClientSide && TailSweepSync.isBusy(entitydragonbase) && !HumanoidTailSweep.canAct(entitydragonbase)) {
            TailSweepSync.cancel(entitydragonbase);
            if (this.dragonmaid$getAction() == 6) {
                this.dragonmaid$setAction(0);
            }
        }

        // 1.2.7: 骑乘战斗每 tick 单独推进（上游在 tick 尾部调用同一方法）。
        if (!this.level().isClientSide && this.dragonmaid$isHumanoid() && this.dragonmaid$combatGoal != null) {
            this.dragonmaid$combatGoal.tickMountedCombat();
        }

        if (!this.level().isClientSide
            && this.dragonmaid$isHumanoid()
            && !entitydragonbase.isVehicle()
            && !HumanoidForge.isWorking(entitydragonbase)
            && !HumanoidFlight.airborne(entitydragonbase)
            && (
                !entitydragonbase.isAlive()
                    || entitydragonbase.isModelDead()
                    || entitydragonbase.isNoAi()
                    || entitydragonbase.isSleeping()
                    || entitydragonbase.getCommand() == 1
                    || entitydragonbase.isPassenger()
                    || entitydragonbase.getTarget() == null
                    || !HumanoidTargetGoal.isEnemy(entitydragonbase, entitydragonbase.getTarget())
            )) {
            HumanoidCombat.stopBreath(entitydragonbase);
            int action = this.dragonmaid$getAction();
            boolean finishingAttack = action == 1 || action == 12;
            if (!TailSweepSync.isBusy(entitydragonbase) && !finishingAttack) {
                this.dragonmaid$setAction(0);
            }
        }
    }

    @Inject(remap = false, method = {"updateBurnTarget"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$safeForge(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid() || HumanoidLife.isInjured((DragonBaseEntity)(Object)this)) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"getDimensions"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$dimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (this.dragonmaid$isHumanoid()) {
            cir.setReturnValue(DragonForms.humanoidDimensions((DragonBaseEntity)(Object)this, pose));
        }
    }

    @Inject(remap = false, method = {"maxUpStep"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$step(CallbackInfoReturnable<Float> cir) {
        if (this.dragonmaid$isHumanoid()) {
            DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
            // 1.2.7: 地面坐骑在地面上时给 1.0 步高（能上台阶），空中给 0 避免"空中贴墙"。
            cir.setReturnValue(
                !HumanoidGroundMount.active(dragon)
                    ? 0.6F
                    : (this.onGround() && !HumanoidFlight.airborne(dragon) && this.getDeltaMovement().y <= 0.0 ? 1.0F : 0.0F)
            );
        }
    }

    @Inject(remap = false, method = {"removeParts"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$parts(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"updateParts"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$noParts(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"breakBlocks", "breakMovementObstructions"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$noGrief(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()
            || this.dragonmaid$isReturningToRest()
            || MiniatureForm.isSmall((DragonBaseEntity)(Object)this)) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"setFlying", "setHovering"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$noFlight(boolean value, CallbackInfo ci) {
        if (value && this.dragonmaid$isHumanoid()) {
            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"isAllowedToTriggerFlight"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$grounded(CallbackInfoReturnable<Boolean> cir) {
        if (this.dragonmaid$isHumanoid()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(remap = false, method = {"canAddPassenger"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$humanoidRider(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if (this.dragonmaid$isHumanoid()) {
            // 1.2.7: 人形龙不再一律拒绝乘客，而是走"地面坐骑"资格判定（鞍 + 已驯服 + 体型足够）。
            cir.setReturnValue(!this.isVehicle() && HumanoidGroundMount.eligible((DragonBaseEntity)(Object)this, passenger));
        }
    }

    /** 1.2.7: 地面坐骑的转向由 {@code tickRidden} 接管，IAF 原生的 updateRider 不再干预。 */
    @Inject(remap = false, method = {"updateRider"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$groundRiderControls(CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid() && this.isVehicle()) {
            ci.cancel();
        }
    }

    @ModifyArg(
        method = {"updateRider"},
        remap = false,
        index = 2,
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/util/dragon/DragonUtils;riderLookingAtEntity(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;D)Lnet/minecraft/world/entity/LivingEntity;"
        )
    )
    private double dragonmaid$mountedNativeBiteReach(double reach) {
        return this.dragonmaid$isHumanoid() ? reach : DragonCombatAccessories.clawRadius((DragonBaseEntity)(Object)this, reach);
    }

    @Inject(remap = false, method = {"positionRider"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$groundRiderSeat(Entity passenger, MoveFunction move, CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            if (this.hasPassenger(passenger)) {
                move.accept(passenger, this.getX(), this.getY() + HumanoidGroundMount.seatHeight((DragonBaseEntity)(Object)this), this.getZ());
            }

            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"getDismountLocationForPassenger"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$groundDismount(LivingEntity passenger, CallbackInfoReturnable<Vec3> cir) {
        if (this.dragonmaid$isHumanoid()) {
            cir.setReturnValue(HumanoidGroundMount.dismount((DragonBaseEntity)(Object)this, passenger));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return this.dragonmaid$isHumanoid() ? new Vec3((double)rider.xxa, 0.0, (double)rider.zza) : super.getRiddenInput(rider, input);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return this.dragonmaid$isHumanoid() ? (float)this.getAttributeValue(Attributes.MOVEMENT_SPEED) : super.getRiddenSpeed(rider);
    }

    @Override
    protected float getFlyingSpeed() {
        return !HumanoidGroundMount.active((DragonBaseEntity)(Object)this) ? super.getFlyingSpeed() : this.getSpeed() * 0.19823785F;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (!this.dragonmaid$isHumanoid()) {
            return;
        }

        float yaw = rider.getYRot();
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
        int action = this.dragonmaid$getAction();
        this.setXRot(
            action != 2 && action != 3 && action != 14 && (!rider.level().isClientSide || !HumanoidFlight.of((DragonBaseEntity)(Object)this).wantsBreath())
                ? 0.0F
                : rider.getXRot()
        );
        boolean jumping = rider instanceof RiderJumpAccessor jump && jump.dragonmaid$riderJumping();
        if (jumping
            && !HumanoidFlight.airborne((DragonBaseEntity)(Object)this)
            && !this.dragonmaid$mountJumpHeld
            && this.isControlledByLocalInstance()
            && this.onGround()
            && !this.isInWaterOrBubble()
            && !this.isInLava()) {
            this.jumpFromGround();
        }

        this.dragonmaid$mountJumpHeld = jumping;
    }

    @Inject(
        method = {"mobInteract"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void dragonmaid$companionInteract(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        this.dragonmaid$handFedMeal = null;
        ItemStack mirror = player.getItemInHand(hand);
        if (mirror.is((Item)ModItems.DRAGON_MIRROR.get())) {
            cir.setReturnValue(mirror.interactLivingEntity(player, dragon, hand));
        } else if (hand == InteractionHand.MAIN_HAND && mirror.isEmpty() && player.getOffhandItem().is((Item)ModItems.DRAGON_MIRROR.get())) {
            cir.setReturnValue(InteractionResult.PASS);
        } else if (DragonPanelInteraction.deferToPlayer(dragon, player, hand)) {
            cir.setReturnValue(InteractionResult.PASS);
        } else if (HumanoidLife.isInjured(dragon)
            && hand == InteractionHand.MAIN_HAND
            && player.getMainHandItem().isEmpty()
            && !player.getOffhandItem().isEmpty()) {
            cir.setReturnValue(InteractionResult.PASS);
        } else if (this.dragonmaid$injuryInteraction(player, hand)) {
            cir.setReturnValue(InteractionResult.sidedSuccess(this.level().isClientSide));
        } else {
            ItemStack held = player.getItemInHand(hand);
            if (this.dragonmaid$isHumanoid() && held.is(Items.SADDLE) && !player.isShiftKeyDown() && HumanoidGroundMount.eligible(dragon, player)) {
                if (!this.isVehicle() && !player.isPassenger()) {
                    if (this.level().isClientSide) {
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

    @Inject(
        method = {"mobInteract"},
        at = {@At(
            value = "INVOKE",
            ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;isShiftKeyDown()Z"
        )},
        cancellable = true
    )
    private void dragonmaid$skipNativeEmptyHandMount(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (this.dragonmaid$isHumanoid() && !player.isShiftKeyDown()) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    // CE 1.3.4 / 2.2.4 gate the meal branch on a second isTame call. Older builds
    // only ask isTame when choosing the growth limit, so leave their first call intact.
    @Redirect(method = "mobInteract", require = 0, at = @At(value = "INVOKE", ordinal = 1,
        target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;isTame()Z"))
    private boolean dragonmaid$allowWildBait(DragonBaseEntity dragon, Player player, InteractionHand hand) {
        return dragon.isTame() || (BuckthornDragonMealItem.isBeingUsed(player, hand)
            && BuckthornDragonMealItem.canFeed(player, dragon));
    }

    @Redirect(
        method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;isOwnedBy(Lnet/minecraft/world/entity/LivingEntity;)Z"
        )
    )
    private boolean dragonmaid$openNativeMealBranch(DragonBaseEntity dragon, LivingEntity owner, Player player, InteractionHand hand) {
        return BuckthornDragonMealItem.isBeingUsed(player, hand) ? BuckthornDragonMealItem.canFeed(player, dragon) : dragon.isOwnedBy(owner);
    }

    @Redirect(
        method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            ordinal = 1,
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;tame(Lnet/minecraft/world/entity/player/Player;)V"
        )
    )
    private void dragonmaid$keepBaitFedDragonWild(DragonBaseEntity dragon, Player owner, Player player, InteractionHand hand) {
        if (!BuckthornDragonMealItem.isBeingUsed(player, hand)) {
            dragon.tame(owner);
        }
    }

    @Redirect(
        method = {"mobInteract"},
        slice = @Slice(
            from = @At(
                value = "FIELD",
                remap = false,
                target = "Lcom/iafenvoy/iceandfire/registry/IafItems;DRAGON_MEAL:Lnet/neoforged/neoforge/registries/DeferredItem;"
            ),
            to = @At(
                value = "INVOKE",
                remap = false,
                target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;growDragon(I)V"
            )
        ),
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lnet/neoforged/neoforge/registries/DeferredItem;get()Ljava/lang/Object;"
        )
    )
    private Object dragonmaid$recognizeBaitAsNativeMeal(DeferredItem<?> regularMeal, Player player, InteractionHand hand) {
        return BuckthornDragonMealItem.isBeingUsed(player, hand) ? ModItems.BUCKTHORN_DRAGON_MEAL.get() : regularMeal.get();
    }

    @Inject(
        method = {"mobInteract"},
        slice = {@Slice(
            from = @At(
                value = "INVOKE",
                remap = false,
                target = "Lcom/iafenvoy/uranus/object/item/FoodUtils;getFoodPoints(Lnet/minecraft/world/item/ItemStack;ZZ)I"
            ),
            to = @At(
                value = "FIELD",
                remap = false,
                target = "Lcom/iafenvoy/iceandfire/registry/IafItems;DRAGON_MEAL:Lnet/neoforged/neoforge/registries/DeferredItem;"
            )
        )},
        at = {@At(
            value = "INVOKE",
            remap = false,
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;setHunger(I)V"
        )}
    )
    private void dragonmaid$startMeat(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
        this.dragonmaid$handFedMeal = !this.level().isClientSide && dragon.isOwnedBy(player) && !HumanoidLife.isInjured(dragon)
            ? CompanionAffinity.Meal.meat(dragon)
            : null;
    }

    @Redirect(
        method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            remap = false,
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;growDragon(I)V"
        )
    )
    private void dragonmaid$growFromBait(DragonBaseEntity dragon, int days, Player player, InteractionHand hand) {
        this.dragonmaid$handFedMeal = null;
        if (BuckthornDragonMealItem.isBeingUsed(player, hand)) {
            BuckthornDragonMealItem.grow(dragon, player);
        } else if (!this.level().isClientSide
            && dragon.isOwnedBy(player)
            && !HumanoidLife.isInjured(dragon)
            && player.getItemInHand(hand).is((Item)IafItems.DRAGON_MEAL.get())) {
            this.dragonmaid$handFedMeal = CompanionAffinity.Meal.grow(dragon, days);
        } else {
            dragon.growDragon(days);
        }
    }

    @Redirect(remap = false, method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            ordinal = 0,
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;getCommand()I"
        ))
    private int dragonmaid$logicalCommandForStaff(DragonBaseEntity dragon) {
        return this.dragonmaid$combatInterruptedRest ? 1 : dragon.getCommand();
    }

    @Inject(remap = false, method = {"interactAt"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$protectInjured(Player player, Vec3 hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (HumanoidLife.isInjured(entitydragonbase)) {
            cir.setReturnValue(entitydragonbase.mobInteract(player, hand));
        }
    }

    @Redirect(remap = false, method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/data/DragonType;getCrystalItem()Lnet/minecraft/world/item/Item;"
        ))
    private Item dragonmaid$universalCrystal(DragonType type, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
        if (!player.isSpectator() && itemstack.is(ModItems.TRINITY_DRAGON_GEM.get())) {
            if (player.level() instanceof ServerLevel level) {
                TrinityDragonGemItem.prepareBinding(itemstack, level);
            }
            return itemstack.getItem();
        }
        return type.getCrystalItem();
    }

    @Redirect(remap = false, method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;isModelDead()Z"
        ))
    private boolean dragonmaid$allowInjuryFeeding(DragonBaseEntity dragon, Player player, InteractionHand hand) {
        return dragon.isModelDead() && (!HumanoidLife.isInjured(dragon) || !InjuryRecovery.nativeInteraction(dragon, player, hand));
    }

    @Redirect(remap = false, method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;isFood(Lnet/minecraft/world/item/ItemStack;)Z"
        ))
    private boolean dragonmaid$noInjuredBreeding(DragonBaseEntity dragon, ItemStack stack) {
        return !HumanoidLife.isInjured(dragon) && dragon.isFood(stack);
    }

    @Inject(remap = false, method = {"mobInteract"},
        at = {@At("RETURN")})
    private void dragonmaid$finishFeeding(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        // CE has no eatFoodBonus callback. Finalize after hunger and healing have both been applied.
        CompanionAffinity.Meal meal = this.dragonmaid$handFedMeal;
        this.dragonmaid$handFedMeal = null;
        if (meal != null && cir.getReturnValue().consumesAction()) {
            meal.finish((DragonBaseEntity)(Object)this);
        }
        InjuryRecovery.finish((DragonBaseEntity)(Object)this);
    }

    @Redirect(
        method = {"mobInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;heal(F)V"
        )
    )
    private void dragonmaid$mealHealingFloor(DragonBaseEntity dragon, float amount, Player player, InteractionHand hand) {
        if (BuckthornDragonMealItem.isBeingUsed(player, hand)) {
            dragon.heal(dragon.getMaxHealth() * 0.75F);
        } else {
            ItemStack stack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
            dragon.heal(stack.is((Item)IafItems.DRAGON_MEAL.get()) ? InjuryRecovery.mealHealing(amount) : amount);
        }
    }

    @Unique
    private boolean dragonmaid$injuryInteraction(Player player, InteractionHand hand) {
        DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
        if (!HumanoidLife.isInjured(entitydragonbase)) {
            return false;
        } else {
            ItemStack itemstack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
            if (itemstack.is((Item)IafItems.SICKLY_DRAGON_MEAL.get())) {
                if (!this.level().isClientSide && entitydragonbase.isOwnedBy(player) && !player.isSpectator()) {
                    player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_sickly_meal"), true);
                }

                return true;
            } else if (InjuryRecovery.nativeInteraction(entitydragonbase, player, hand)) {
                return false;
            } else if (entitydragonbase.isOwnedBy(player)
                && !player.isSpectator()
                && player.isShiftKeyDown()
                && player.getMainHandItem().isEmpty()
                && player.getOffhandItem().isEmpty()) {
                if (hand == InteractionHand.MAIN_HAND) {
                    player.openMenu(entitydragonbase);
                }

                return true;
            } else {
                if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND && !player.isSpectator()) {
                    if (!entitydragonbase.isOwnedBy(player)) {
                        player.displayClientMessage(Component.translatable("message.dragonmaid.execution_owner_only"), true);
                    } else if (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
                        player.displayClientMessage(Component.translatable("message.dragonmaid.injury_alive"), true);
                    } else if (player.mayBuild() && player.getMainHandItem().is(HumanoidLife.EXECUTION_TOOLS) && player instanceof ServerPlayer serverplayer) {
                        if (entitydragonbase.getHealth() > 0.0F) {
                            player.displayClientMessage(Component.translatable("message.dragonmaid.execution_requires_zero_health"), true);
                        } else {
                            ExecutionConfirmation.request(serverplayer, entitydragonbase);
                        }
                    } else if (player.getItemInHand(hand).getItem() instanceof DragonHornItem) {
                        player.displayClientMessage(Component.translatable("message.dragonmaid.injury_no_horn"), true);
                    } else {
                        player.displayClientMessage(Component.translatable("message.dragonmaid.requires_execution"), true);
                    }
                }

                return true;
            }
        }
    }

    @Inject(remap = false, method = {"createNavigator(Lnet/minecraft/world/level/Level;Lcom/iafenvoy/uranus/object/entity/pathfinding/raycoms/AdvancedPathNavigate$MovementType;Lcom/iafenvoy/uranus/object/entity/pathfinding/raycoms/PathingStuckHandler;F)Lnet/minecraft/world/entity/ai/navigation/PathNavigation;"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$navigation(
        Level world, MovementType type, PathingStuckHandler handler, float width, CallbackInfoReturnable<PathNavigation> cir
    ) {
        if (this.dragonmaid$isHumanoid()) {
            if (HumanoidWater.canDive((DragonBaseEntity)(Object)this)) {
                this.navigation = new HumanoidAmphibiousNavigation(this, world);
                cir.setReturnValue(this.navigation);
                return;
            }

            GroundPathNavigation groundpathnavigation = new HumanoidGroundNavigation(this, world);
            groundpathnavigation.setCanFloat(true);
            this.navigation = groundpathnavigation;
            cir.setReturnValue(groundpathnavigation);
        }
    }

    @Inject(remap = false, method = {"switchNavigator"},
        at = {@At("TAIL")})
    private void dragonmaid$humanMoveControl(int type, CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            this.moveControl = new HumanoidMoveControl((DragonBaseEntity)(Object)this);
        }
    }

    public float getPathfindingMalus(PathType type) {
        float f = super.getPathfindingMalus(type);
        return this.dragonmaid$isHumanoid() ? HumanoidHazards.malus(this, type, f) : f;
    }

    @Inject(remap = false, method = {"travel"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$walk(Vec3 movement, CallbackInfo ci) {
        if (this.dragonmaid$isHumanoid()) {
            DragonBaseEntity entitydragonbase = (DragonBaseEntity)(Object)this;
            if (HumanoidFlight.airborne(entitydragonbase)) {
                // 1.2.7: 空中由飞行状态机接管移动，骑手按跳跃 = 上升。
                this.dragonmaid$flightControl().travel(movement);
            } else if (!HumanoidGroundMount.active(entitydragonbase)) {
                if (!HumanoidWater.travel(entitydragonbase, movement)) {
                    super.travel(entitydragonbase.canMove() ? movement : Vec3.ZERO);
                }
            } else {
                // 地面坐骑：贴地走时按方块摩擦修正，起跳离地那一 tick 额外给摩擦补偿。
                boolean leavingGround = this.isControlledByLocalInstance()
                    && this.onGround()
                    && !this.isInWaterOrBubble()
                    && !this.isInLava()
                    && !this.shouldDiscardFriction();
                BlockPos ground = leavingGround ? this.getBlockPosBelowThatAffectsMyMovement() : null;
                super.travel(movement);
                if (ground != null && !this.onGround() && !this.isInWaterOrBubble() && !this.isInLava()) {
                    float friction = this.level().getBlockState(ground).getFriction(this.level(), ground, this);
                    if (friction > 0.0F) {
                        this.setDeltaMovement(this.getDeltaMovement().multiply(1.0 / (double)friction, 1.0, 1.0 / (double)friction));
                    }
                }
            }

            ci.cancel();
        }
    }

    @Inject(remap = false, method = {"isInWater"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$water(CallbackInfoReturnable<Boolean> cir) {
        if (this.dragonmaid$isHumanoid()) {
            cir.setReturnValue(super.isInWater());
        }
    }

    @Inject(remap = false, method = {"getHeadPosition"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$head(CallbackInfoReturnable<Vec3> cir) {
        if (this.dragonmaid$isHumanoid()) {
            cir.setReturnValue(this.getEyePosition());
        }
    }
}
