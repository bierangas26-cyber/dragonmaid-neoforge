package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.BladeEnchantments;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class BladeMovementInput {
   private BladeMovementInput() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void move(MovementInputUpdateEvent event) {
      Player charging = event.getEntity();
      if (charging instanceof LocalPlayer player) {
         if (!player.isPassenger() && SpecialWeapons.isKatana(player.getMainHandItem())) {
            boolean chargingR190 = charging(player);
            boolean windstepSwing = windstepSwing(player);
            boolean drawing = windstepSwing || !player.isUsingItem() && player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem());
            if (!chargingR190 && !drawing) {
               return;
            }

            Input input = event.getInput();
            float scale;
            if (chargingR190) {
               scale = 5.0F;
            } else {
               scale = !windstepSwing && !player.isMovingSlowly() ? Mth.clamp(0.3F + EnchantmentHelper.getSneakingSpeedBonus(player), 0.0F, 1.0F) : 1.0F;
            }

            player.setSprinting(false);
            input.leftImpulse *= scale;
            input.forwardImpulse *= scale;
            return;
         }
      }

   }

   public static boolean charging(LocalPlayer player) {
      return !player.isPassenger() && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND && SpecialWeapons.isKatana(player.getUseItem());
   }

   public static boolean windstepSwing(LocalPlayer player) {
      return !player.isPassenger() && !player.isUsingItem() && PlayerBladeAnimation.isKatanaSwinging(player) && BladeEnchantments.hasWindstep(player.getMainHandItem());
   }
}
