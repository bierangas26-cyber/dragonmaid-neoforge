package com.example.dragonmaid.mixin;

import com.example.dragonmaid.item.ReinforcedDragonHornItem;
import com.iafenvoy.iceandfire.entity.ai.PixieAISteal;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({PixieAISteal.class})
public abstract class PixieStealMixin {
   public PixieStealMixin() {
   }

   @Redirect(
      method = {"tick"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"
)
   )
   private boolean dragonmaid$skipProtectedHorn(ItemStack stack) {
      return stack.isEmpty() || stack.getItem() instanceof ReinforcedDragonHornItem;
   }
}
