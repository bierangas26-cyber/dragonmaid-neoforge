package com.example.dragonmaid.data;

import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.combat.RestReturnGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

public interface DragonState {
   Appearance dragonmaid$getAppearance();

   void dragonmaid$setAppearance(Appearance var1);

   DragonAccessoryInventory dragonmaid$getAccessories();

   DragonStorageInventory dragonmaid$getStorage();

   int dragonmaid$getKnowledgeLevel();

   void dragonmaid$setKnowledgeLevel(int var1);

   int dragonmaid$getKnowledge();

   void dragonmaid$setKnowledge(int var1);

   CompoundTag dragonmaid$getKnowledgeProgress();

   boolean dragonmaid$isHumanoid();

   void dragonmaid$setHumanoid(boolean var1);

   boolean dragonmaid$isIdleLooking();

   void dragonmaid$setIdleLooking(boolean var1);

   boolean dragonmaid$hasFrostyTail();

   void dragonmaid$setFrostyTail(boolean var1);

   boolean dragonmaid$hasSealSwiftness();

   void dragonmaid$setSealSwiftness(boolean var1);

   boolean dragonmaid$isFastClaw();

   int dragonmaid$getMeleeMotion();

   void dragonmaid$setMeleeMotion(int var1);

   void dragonmaid$setBladeMotion(int var1, int var2);

   int dragonmaid$getAction();

   void dragonmaid$setAction(int var1);

   boolean dragonmaid$isExecuted();

   void dragonmaid$setExecuted(boolean var1);

   boolean dragonmaid$isLifeTracked();

   void dragonmaid$setLifeTracked(boolean var1);

   LivingEntity dragonmaid$getRetaliationAttacker();

   boolean dragonmaid$isCombatInterruptedRest();

   boolean dragonmaid$isReturningToRest();

   RestReturnGoal.Spot dragonmaid$getInterruptedRestSpot();

   void dragonmaid$setCombatInterruptedRest(boolean var1, RestReturnGoal.Spot var2);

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
