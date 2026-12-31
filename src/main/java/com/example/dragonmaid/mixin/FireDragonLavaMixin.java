package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.example.dragonmaid.data.DragonSync;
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

   protected FireDragonLavaMixin(EntityType<? extends DragonBaseEntity> type, Level level) {
      super(type, level, com.iafenvoy.iceandfire.registry.IafDragonTypes.FIRE, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
   }

   @Override
   public boolean dragonmaid$hasFireRiderProtection() {
      return DragonSync.FIRE_RIDER_PROTECTION.get(this);
   }

   @Override
   public void dragonmaid$setFireRiderProtection(boolean learned) {
      DragonSync.FIRE_RIDER_PROTECTION.set(this, learned);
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
