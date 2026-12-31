package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityFireDragon.class})
public abstract class FireDragonLavaMixin implements KnowledgeSupport.FireRiderAccess {
   @Unique
   private static final EntityDataAccessor<Boolean> DRAGONMAID_FIRE_RIDER_PROTECTION = SynchedEntityData.defineId(
      EntityFireDragon.class, EntityDataSerializers.BOOLEAN
   );

   @Override
   public void dragonmaid$defineFireRiderProtection() {
      ((EntityFireDragon)(Object)this).getEntityData().define(DRAGONMAID_FIRE_RIDER_PROTECTION, false);
   }

   @Override
   public boolean dragonmaid$hasFireRiderProtection() {
      return (Boolean)((EntityFireDragon)(Object)this).getEntityData().get(DRAGONMAID_FIRE_RIDER_PROTECTION);
   }

   @Override
   public void dragonmaid$setFireRiderProtection(boolean learned) {
      ((EntityFireDragon)(Object)this).getEntityData().set(DRAGONMAID_FIRE_RIDER_PROTECTION, learned);
   }

   @Inject(
      method = {"travel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$riddenLavaTravel(Vec3 movement, CallbackInfo ci) {
      EntityFireDragon dragon = (EntityFireDragon)(Object)this;
      if (HumanoidFlight.swimsInLava(dragon)) {
         HumanoidFlight.of(dragon).travel(movement);
         ci.cancel();
      }
   }
}
