package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.DragonForms;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.menu.DragonPanelInteraction;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class})
public abstract class PlayerDragonPanelMixin {
   public PlayerDragonPanelMixin() {
   }

   @Inject(
      method = {"interactOn"},
      at = {@At("TAIL")},
      cancellable = true
   )
   private void dragonmaid$handleCompanionClick(Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> result) {
      if (result.getReturnValue() == InteractionResult.PASS) {
         Player player = (Player)(Object)this;
         if (entity instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)entity;
            result.setReturnValue(DragonPanelInteraction.afterPass(dragon, player, InteractionResult.PASS));
         } else if (entity instanceof EntityDragonPart) {
            EntityDragonPart part = (EntityDragonPart)entity;
            if (((Level)player.level()).isClientSide() && player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
               Entity var8 = DragonForms.multipartParent(part);
               if (var8 instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)var8;
                  if (!DragonForms.isHumanoid(dragon)) {
                     result.setReturnValue(DragonPanelInteraction.afterPass(dragon, player, InteractionResult.PASS));
                  }
               }
            }
         }

      }
   }
}
