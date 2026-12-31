package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.item.BoneSealAnvil;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({AnvilScreen.class})
abstract class BoneSealAnvilScreenMixin {
   BoneSealAnvilScreenMixin() {
   }

   @Redirect(
      method = {"renderLabels"},
      at = @At(
         value = "FIELD",
         opcode = 180,
         target = "Lnet/minecraft/world/entity/player/Abilities;instabuild:Z"
      )
   )
   private boolean dragonmaid$showBoneSealCapInCreative(Abilities abilities) {
      AnvilMenu menu = (AnvilMenu)((AnvilScreen)(Object)this).getMenu();
      return abilities.instabuild && !BoneSealAnvil.capped(menu.getSlot(0).getItem(), menu.getSlot(1).getItem());
   }
}
