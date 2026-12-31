package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.BladeEnchantments;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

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
      if (event.getEntity() instanceof LocalPlayer player && !player.isPassenger() && SpecialWeapons.isKatana(player.getMainHandItem())) {
         boolean charging = charging(player);
         boolean windstepDraw = windstepDraw(player);
         boolean drawing = windstepDraw || !player.isUsingItem() && drawCoolingDown(player);
         if (!charging && !drawing) {
            return;
         }

         ClientInput input = event.getInput();
         float scale;
         if (charging) {
            scale = 5.0F;
         } else {
            scale = !windstepDraw && !player.isMovingSlowly() ? Mth.clamp((float)player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SNEAKING_SPEED), 0.0F, 1.0F) : 1.0F;
         }

         player.setSprinting(false);
         ((com.example.dragonmaid.mixin.client.ClientInputAccessor) input).dragonmaid$setMovement(input.getMoveVector().scale(scale));
         return;
      }
   }

   public static boolean charging(LocalPlayer player) {
      return !player.isPassenger()
         && player.isUsingItem()
         && player.getUsedItemHand() == InteractionHand.MAIN_HAND
         && SpecialWeapons.isKatana(player.getUseItem());
   }

   private static boolean drawCoolingDown(LocalPlayer player) {
      return player.getCooldowns().isOnCooldown(player.getMainHandItem());
   }

   public static boolean windstepDraw(LocalPlayer player) {
      return !player.isPassenger()
         && !player.isUsingItem()
         && SpecialWeapons.isKatana(player.getMainHandItem())
         && (drawCoolingDown(player) || PlayerBladeAnimation.isKatanaSwinging(player))
         && BladeEnchantments.hasWindstep(player.getMainHandItem());
   }
}
