package com.example.dragonmaid.data;

import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.uranus.object.item.FoodUtils;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class InjuryRecovery {
   public static final int DAY_TICKS = 24000;
   public static final float DAILY_HEAL = 10.0F;
   public static final float MINIMUM_MEAL_HEAL = 32.0F;

   private InjuryRecovery() {
   }

   public static boolean fullyHealed(float health, float maximum) {
      return maximum > 0.0F && health >= maximum;
   }

   public static int nextTick(int elapsed) {
      return (Math.max(0, elapsed) % 24000 + 1) % 24000;
   }

   public static float mealHealing(float nativeAmount) {
      return Math.max(32.0F, nativeAmount);
   }

   public static void tick(EntityDragonBase dragon) {
      DragonState state = DragonForms.state(dragon);
      if (!HumanoidLife.isInjured(dragon)) {
         state.dragonmaid$setRecoveryTicks(0);
      } else if (!finish(dragon)) {
         int elapsed = nextTick(state.dragonmaid$getRecoveryTicks());
         state.dragonmaid$setRecoveryTicks(elapsed);
         if (elapsed == 0) {
            dragon.heal(10.0F);
            finish(dragon);
         }

      }
   }

   public static boolean finish(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && !dragon.isRemoved() && HumanoidLife.isInjured(dragon) && dragon.getDeathStage() == 0 && fullyHealed(dragon.getHealth(), dragon.getMaxHealth())) {
         dragon.setModelDead(false);
         DragonForms.state(dragon).dragonmaid$setRecoveryTicks(0);
         return true;
      } else {
         return false;
      }
   }

   public static boolean nativeInteraction(EntityDragonBase dragon, Player player, InteractionHand hand) {
      if (dragon.isOwnedBy(player) && !player.isSpectator()) {
         ItemStack stack = player.getMainHandItem().isEmpty() ? player.getItemInHand(hand) : player.getMainHandItem();
         Item item = stack.getItem();
         if (item == IafItems.SICKLY_DRAGON_MEAL.get()) {
            return false;
         } else {
            return item == dragon.dragonType.getCrystalItem() || stack.is((Item)ModItems.TRINITY_DRAGON_GEM.get()) || item == IafItems.DRAGON_MEAL.get() || item == IafItems.CREATIVE_DRAGON_MEAL.get() || FoodUtils.getFoodPoints(stack, true, dragon.dragonType.isPiscivore()) > 0;
         }
      } else {
         return false;
      }
   }
}
