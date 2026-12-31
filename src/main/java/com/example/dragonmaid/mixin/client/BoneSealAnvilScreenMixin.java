package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.item.BoneSealAnvil;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({AnvilScreen.class})
abstract class BoneSealAnvilScreenMixin {
   BoneSealAnvilScreenMixin() {
   }

   @Redirect(
      method = {"extractLabels"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;hasInfiniteMaterials()Z"
      )
   )
   private boolean dragonmaid$showBoneSealCapInCreative(LocalPlayer player) {
      AnvilMenu menu = (AnvilMenu)((AnvilScreen)(Object)this).getMenu();
      return player.hasInfiniteMaterials() && !BoneSealAnvil.capped(menu.getSlot(0).getItem(), menu.getSlot(1).getItem());
   }
}
