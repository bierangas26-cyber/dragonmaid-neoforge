package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonHands;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonBase.class})
public abstract class DragonHandsMixin implements DragonHands.Holder {
   @Unique
   private final DragonHands dragonmaid$hands = new DragonHands((EntityDragonBase)(Object)this);

   public DragonHandsMixin() {
   }

   public DragonHands dragonmaid$getHands() {
      return this.dragonmaid$hands;
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$tickFlight(CallbackInfo ci) {
      this.dragonmaid$hands.tickFlight();
   }

   @Inject(
      method = {"addAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$writeHands(CompoundTag tag, CallbackInfo ci) {
      if (this.dragonmaid$hands.isEmpty()) {
         tag.remove("DragonMaidHands");
      } else {
         tag.put("DragonMaidHands", this.dragonmaid$hands.saveHands());
      }

   }

   @Inject(
      method = {"readAdditionalSaveData"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$readHands(CompoundTag tag, CallbackInfo ci) {
      this.dragonmaid$hands.loadHands(tag.getCompound("DragonMaidHands"));
   }
}
