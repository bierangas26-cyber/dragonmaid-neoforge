package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.LivingSealImprint;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class BoneSealAnvil {
   public static final int TOO_EXPENSIVE = 40;
   private static final int FIRST_IMPRINT_COST = 5;

   private BoneSealAnvil() {
   }

   public static boolean capped(ItemStack seal, ItemStack material) {
      if (acceptsDragonSkulls(seal) && AncestralBoneSealItem.skullStage(material) != 0) {
         BoneSealBonuses.Skull skull = AncestralBoneSealItem.skull(material);
         return skull != null && !BoneSealBonuses.read(seal).canUpgrade(skull);
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void update(AnvilUpdateEvent event) {
      ItemStack left = event.getLeft();
      ItemStack right = event.getRight();
      if (left.is((Item)ModItems.LIVING_MEMORY_SEAL.get()) || left.is((Item)ModItems.OLD_WORLD_ENDER_SEAL.get())) {
         LivingSealImprint imprint = LivingSealImprint.skull(right);
         if (imprint != null) {
            if (!imprint.unlocked(left)) {
               ItemStack output = left.copyWithCount(1);
               imprint.unlock(output);
               setResult(event, output, 5 + LivingSealImprint.unlockedCount(left));
            }

            return;
         }
      }

      if (acceptsDragonSkulls(left)) {
         BoneSealBonuses.Skull skull = AncestralBoneSealItem.skull(right);
         int stage = AncestralBoneSealItem.skullStage(right);
         if (skull != null && stage != 0) {
            BoneSealBonuses bonuses = BoneSealBonuses.read(left);
            if (bonuses.canUpgrade(skull)) {
               ItemStack output = left.copyWithCount(1);
               bonuses.applyUpgrade(output, skull, stage);
               setResult(event, output, stage);
            }
         }
      }
   }

   private static boolean acceptsDragonSkulls(ItemStack seal) {
      return seal.is((Item)ModItems.ANCESTRAL_BONE_SEAL.get()) || seal.is((Item)ModItems.OLD_WORLD_ENDER_SEAL.get());
   }

   private static void setResult(AnvilUpdateEvent event, ItemStack output, int cost) {
      ItemStack left = event.getLeft();
      String name = event.getName();
      if (name != null && !name.isBlank() && !name.equals(left.getHoverName().getString())) {
         output.setHoverName(Component.literal(name));
      } else if (name != null && name.isBlank() && left.hasCustomHoverName()) {
         output.resetHoverName();
      }

      event.setOutput(output);
      event.setCost(cost);
      event.setMaterialCost(1);
   }
}
