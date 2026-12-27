package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class HumanoidKnockback {
   private static final UUID BONUS = UUID.fromString("df466a2d-466b-41ef-8767-96affb917f4a");

   private HumanoidKnockback() {
   }

   public static void refresh(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         AttributeInstance resistance = dragon.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
         if (resistance != null) {
            double var10000;
            if (!DragonForms.isHumanoid(dragon)) {
               var10000 = 0.0D;
            } else {
               switch (dragon.getDragonStage()) {
                  case 3:
                     var10000 = 0.2D;
                     break;
                  case 4:
                     var10000 = 0.35D;
                     break;
                  case 5:
                     var10000 = 0.5D;
                     break;
                  default:
                     var10000 = 0.0D;
               }
            }

            double amount = var10000;
            AttributeModifier previous = resistance.getModifier(BONUS);
            if (previous == null || previous.getAmount() != amount) {
               resistance.removeModifier(BONUS);
               if (amount > 0.0D) {
                  resistance.addTransientModifier(new AttributeModifier(BONUS, "Humanoid dragon knockback resistance", amount, Operation.ADDITION));
               }

            }
         }
      }
   }
}
