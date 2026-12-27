package com.example.dragonmaid.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class ReinforcedHornItemEntity extends ItemEntity {
   private static final String RISING = "DragonMaidHornRising";
   private static final String HOVERING = "DragonMaidHornHovering";
   private boolean rising;
   private boolean hovering;

   public ReinforcedHornItemEntity(EntityType<? extends ItemEntity> type, Level level) {
      super(type, level);
      this.setUnlimitedLifetime();
      this.lifespan = Integer.MAX_VALUE;
   }

   public static ReinforcedHornItemEntity fromDrop(Level level, ItemEntity original, ItemStack stack) {
      ReinforcedHornItemEntity replacement = new ReinforcedHornItemEntity((EntityType)ModEntities.REINFORCED_HORN.get(), level);
      replacement.load(original.saveWithoutId(new CompoundTag()));
      replacement.setItem(stack.copy());
      return replacement;
   }

   public void tick() {
      if (!this.level().isClientSide && !this.getItem().isEmpty()) {
         boolean belowFloor = this.getY() < (double)this.level().getMinBuildHeight() + 1.0D;
         boolean inLiquid = this.isInWater() || this.isInLava();
         if (!belowFloor && !inLiquid) {
            if (this.rising || this.hovering) {
               this.rising = false;
               this.hovering = true;
               this.setNoGravity(true);
               if (this.getDeltaMovement().lengthSqr() != 0.0D) {
                  this.setDeltaMovement(Vec3.ZERO);
                  this.hasImpulse = true;
               }

               this.fallDistance = 0.0F;
            }
         } else {
            this.rising = true;
            this.hovering = false;
            this.setNoGravity(true);
            Vec3 previous = this.getDeltaMovement();
            double upward = belowFloor ? 0.16D : 0.08D;
            this.setDeltaMovement(previous.x * 0.85D, upward, previous.z * 0.85D);
            this.hasImpulse = true;
            this.fallDistance = 0.0F;
         }
      }

      super.tick();
   }

   public boolean fireImmune() {
      return true;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   protected void onBelowWorld() {
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("DragonMaidHornRising", this.rising);
      tag.putBoolean("DragonMaidHornHovering", this.hovering);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.rising = tag.getBoolean("DragonMaidHornRising");
      this.hovering = tag.getBoolean("DragonMaidHornHovering");
      this.setUnlimitedLifetime();
      this.lifespan = Integer.MAX_VALUE;
      if (this.rising || this.hovering) {
         this.setNoGravity(true);
      }

   }

   public int getAge() {
      return this.tickCount;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
