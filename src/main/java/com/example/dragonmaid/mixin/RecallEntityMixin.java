package com.example.dragonmaid.mixin;

import com.example.dragonmaid.recall.RecallTracking;
import net.minecraft.world.level.Level;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class RecallEntityMixin {
   @Unique
   private long dragonmaid$nextVoidAttempt;

   public RecallEntityMixin() {
   }

   @Inject(
      method = {"setCustomName"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$recallName(Component name, CallbackInfo ci) {
      if ((Object)this instanceof EntityDragonBase dragon) {
         RecallTracking.changed(dragon);
      }

   }

   @Inject(
      method = {"checkBelowWorld"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$escrowVoidDragon(CallbackInfo ci) {
      if ((Object)this instanceof EntityDragonBase dragon) {
         if (!((Level)dragon.level()).isClientSide && dragon.getY() < (double)(((Level)dragon.level()).getMinBuildHeight() - 64)) {
            long now = ((Level)dragon.level()).getGameTime();
            if (now < this.dragonmaid$nextVoidAttempt) {
               ci.cancel();
               return;
            }

            try {
               if (RecallTracking.rescueVoid(dragon)) {
                  ci.cancel();
               }
            } catch (RuntimeException var6) {
               this.dragonmaid$nextVoidAttempt = now + 100L;
               LoggerFactory.getLogger("DragonMaid/Recall").error("Could not escrow void dragon; original retained", var6);
               ci.cancel();
            }
         }
      }

   }
}
