package com.example.dragonmaid.data;

import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.example.dragonmaid.appearance.Appearance;

public interface DragonState {
    Appearance dragonmaid$getAppearance();

    void dragonmaid$setAppearance(Appearance var1);

    DragonAccessoryInventory dragonmaid$getAccessories();

    DragonStorageInventory dragonmaid$getStorage();

    int dragonmaid$getKnowledgeLevel();

    void dragonmaid$setKnowledgeLevel(int var1);

    int dragonmaid$getKnowledge();

    void dragonmaid$setKnowledge(int var1);

    /** 1.2: 分次学习时保存每个知识等级已累计的普通书/诅咒书数量（"<level>": {Regular,Curse}）。 */
    CompoundTag dragonmaid$getKnowledgeProgress();

    boolean dragonmaid$isHumanoid();

    void dragonmaid$setHumanoid(boolean var1);

    /** 1.2: Frosty Tail Fin 触发尾巴冰冻效果的状态位。 */
    boolean dragonmaid$hasFrostyTail();

    void dragonmaid$setFrostyTail(boolean var1);

    boolean dragonmaid$hasSealSwiftness();

    void dragonmaid$setSealSwiftness(boolean equipped);

    /** 1.2: Rending Claw 的快速爪击/近战动作编号（战斗动画同步用）。 */
    boolean dragonmaid$isFastClaw();

    int dragonmaid$getMeleeMotion();

    void dragonmaid$setMeleeMotion(int var1);

    /** Synchronize the action and its 21-bit start tick in the same entity data update. */
    void dragonmaid$setBladeMotion(int action, int started);

    boolean dragonmaid$isIdleLooking();

    void dragonmaid$setIdleLooking(boolean var1);

    int dragonmaid$getAction();

    void dragonmaid$setAction(int var1);

    boolean dragonmaid$isExecuted();

    void dragonmaid$setExecuted(boolean var1);

    boolean dragonmaid$isLifeTracked();

    void dragonmaid$setLifeTracked(boolean var1);

    LivingEntity dragonmaid$getRetaliationAttacker();

    boolean dragonmaid$isCombatInterruptedRest();

    void dragonmaid$setCombatInterruptedRest(boolean var1);

    /**
     * 1.2.7: true while the dragon is flying/driving itself back to the rest spot it left when combat
     * interrupted its rest. Implemented by the dragon mixin from {@code combat/RestReturnGoal}; the
     * default keeps the method optional so non-dragon implementations (and the 1.2.0 wiring) stay
     * source-compatible while {@code mixin/DragonForgeInputMixin} can call it directly.
     */
    default boolean dragonmaid$isReturningToRest() {
        return false;
    }

    int dragonmaid$getNativeBreathTicks();

    void dragonmaid$setNativeBreathTicks(int var1);

    int dragonmaid$getRecoveryTicks();

    void dragonmaid$setRecoveryTicks(int var1);

    void dragonmaid$wakeForOwnerDamage(long var1, LivingEntity var3);

    boolean dragonmaid$ignoreOwnerHurtMemory(LivingEntity var1);

    void dragonmaid$wakeForCompanionDamage(LivingEntity var1);

    void dragonmaid$refreshForm();

    boolean dragonmaid$canBreakBlock(BlockPos var1, BlockState var2);
}
