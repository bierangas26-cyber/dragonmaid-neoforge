package com.example.dragonmaid.entity;

import com.example.dragonmaid.combat.BuckthornLure;
import com.example.dragonmaid.item.BuckthornDragonMealItem;
import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public final class BuckthornBait extends PathfinderMob {
   public static final int RANGE = 64;
   public static final float MODEL_SCALE = 3.25F;
   static final float SIZE_RELATIVE_TO_SHEEP = 1.1818181F;
   private static final int PULSE_INTERVAL = 20;
   private UUID placer;
   private UUID eater;

   public BuckthornBait(EntityType<? extends BuckthornBait> type, Level level) {
      super(type, level);
      this.setNoAi(true);
   }

   public void place(BlockPos pos, Player player) {
      this.snapTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, player.getYRot(), 0.0F);
      this.placer = player.getUUID();
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel level && this.tickCount % 20 == 1) {
         this.pulse(level);
      }
   }

   public boolean isControlledByLocalInstance() {
      return !this.level().isClientSide();
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty() && !player.isSpectator() && this.isAlive()) {
         if (!this.level().isClientSide()) {
            this.removeBait();
            player.setItemInHand(hand, new ItemStack((ItemLike)ModItems.BUCKTHORN_DRAGON_MEAL.get()));
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.PASS;
      }
   }

   private void pulse(ServerLevel level) {
      if (level.isPositionEntityTicking(this.blockPosition())) {
         for (DragonBaseEntity dragon : level.getEntitiesOfClass(
            DragonBaseEntity.class,
            this.getBoundingBox().inflate(64.0),
            d -> d.distanceToSqr(this) <= 4096.0 && level.isPositionEntityTicking(d.blockPosition())
         )) {
            BuckthornLure.offer(dragon, this);
         }
      }
   }

   public boolean claim(DragonBaseEntity dragon) {
      if (this.isAlive() && this.eater == null) {
         this.eater = dragon.getUUID();
         return true;
      } else {
         return false;
      }
   }

   public void release(DragonBaseEntity dragon) {
      if (dragon.getUUID().equals(this.eater)) {
         this.eater = null;
      }
   }

   public boolean eat(DragonBaseEntity dragon) {
      if (this.level() instanceof ServerLevel level && this.isAlive() && dragon.getUUID().equals(this.eater)) {
         this.removeBait();
         level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.HOSTILE, 1.15F, 0.85F);
         level.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, ModItems.BUCKTHORN_DRAGON_MEAL.get()),
            this.getX(),
            this.getY() + 0.2,
            this.getZ(),
            24,
            0.35,
            0.22,
            0.35,
            0.15
         );
         if (dragon.getDragonStage() < 5) {
            BuckthornDragonMealItem.grow(dragon, this.placer == null ? null : level.getPlayerByUUID(this.placer));
            dragon.setHunger(Math.min(100, dragon.getHunger() + 20));
            dragon.heal(dragon.getMaxHealth() * 0.75F);
         }

         return true;
      }

      return false;
   }

   private void removeBait() {
      this.discard();
      BuckthornLure.releaseFollowers(this);
   }

   @Override
   public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
      return false;
   }

   public boolean canBeAffected(MobEffectInstance effect) {
      return false;
   }

   public void heal(float amount) {
   }

   public boolean isPushable() {
      return false;
   }

   public void push(Entity entity) {
   }

   @Override
   public boolean startRiding(Entity entity, boolean force, boolean sendEventAndTriggers) {
      return false;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
      super.addAdditionalSaveData(tag);
      if (this.placer != null) {
         tag.store("Placer", net.minecraft.core.UUIDUtil.CODEC, this.placer);
      }
   }

   public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
      super.readAdditionalSaveData(tag);
      this.setNoGravity(false);
      if (!this.getActiveEffects().isEmpty()) {
         this.removeAllEffects();
      }

      this.placer = tag.read("Placer", net.minecraft.core.UUIDUtil.CODEC).isPresent() ? tag.read("Placer", net.minecraft.core.UUIDUtil.CODEC).orElseThrow() : null;
   }
}
