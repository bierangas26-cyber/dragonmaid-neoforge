package com.example.dragonmaid.data;

import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class HumanoidHealth {
   private static final UUID MODIFIER_ID = UUID.fromString("f5fa59ab-8723-4ad1-b906-e90bde230c40");

   private HumanoidHealth() {
   }

   public static void refresh(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         AttributeInstance attribute = dragon.getAttribute(Attributes.MAX_HEALTH);
         if (attribute != null) {
            double multiplier = CompanionGrowth.owned(dragon) && DragonForms.isHumanoid(dragon) ? CompanionBalanceConfig.values().humanoidHealthMultiplier() : 1.0D;
            double amount = multiplier - 1.0D;
            AttributeModifier previous = attribute.getModifier(MODIFIER_ID);
            if ((previous != null || amount != 0.0D) && (previous == null || previous.getAmount() != amount || previous.getOperation() != Operation.MULTIPLY_TOTAL)) {
               float health = dragon.getHealth();
               float maximum = dragon.getMaxHealth();
               if (previous != null) {
                  attribute.removeModifier(MODIFIER_ID);
               }

               if (amount != 0.0D) {
                  attribute.addPermanentModifier(new AttributeModifier(MODIFIER_ID, "Dragon Maid human-form health", amount, Operation.MULTIPLY_TOTAL));
               }

               float fraction = maximum > 0.0F ? Mth.clamp(health / maximum, 0.0F, 1.0F) : 0.0F;
               dragon.setHealth(fraction * dragon.getMaxHealth());
            }
         }
      }
   }
}
