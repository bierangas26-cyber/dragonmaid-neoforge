package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.BladeCombat;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.combat.SpecialWeapons;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public abstract class PlayerLongswordSweepMixin {
   public PlayerLongswordSweepMixin() {
   }

   @Inject(
      method = {"sweepAttack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$longswordSweepVisual(CallbackInfo ci) {
      Player player = (Player)(Object)this;
      if (!((Level)player.level()).isClientSide && SpecialWeapons.isLongsword(player.getMainHandItem())) {
         BladeCombat.playerLongswordSweepVisual(player);
         ci.cancel();
      }
   }
}
