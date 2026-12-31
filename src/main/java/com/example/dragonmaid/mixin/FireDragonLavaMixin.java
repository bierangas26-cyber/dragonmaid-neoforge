package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({FireDragonEntity.class})
public abstract class FireDragonLavaMixin extends DragonBaseEntity implements KnowledgeSupport.FireRiderAccess {
   @Unique
   private static final EntityDataAccessor<Boolean> DRAGONMAID_FIRE_RIDER_PROTECTION = SynchedEntityData.defineId(
      FireDragonEntity.class, EntityDataSerializers.BOOLEAN
   );

   protected FireDragonLavaMixin(EntityType<? extends DragonBaseEntity> type, Level level) {
      super(type, level, com.iafenvoy.iceandfire.registry.IafDragonTypes.FIRE, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
   }

   protected void defineSynchedData(SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DRAGONMAID_FIRE_RIDER_PROTECTION, false);
   }

   @Override
   public boolean dragonmaid$hasFireRiderProtection() {
      return (Boolean)this.entityData.get(DRAGONMAID_FIRE_RIDER_PROTECTION);
   }

   @Override
   public void dragonmaid$setFireRiderProtection(boolean learned) {
      this.entityData.set(DRAGONMAID_FIRE_RIDER_PROTECTION, learned);
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$riddenLavaTravel(Vec3 movement, CallbackInfo ci) {
      if (HumanoidFlight.swimsInLava(this)) {
         HumanoidFlight.of(this).travel(movement);
         ci.cancel();
      }
   }
}
