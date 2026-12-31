package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.combat.OldWorldEnderCombat;
import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.math.BigDecimal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class OldWorldEnderSealItem extends AncestralBoneSealItem {
   private static final String TOOLTIP = "tooltip.dragonmaid.old_world_ender_seal.";

   public OldWorldEnderSealItem() {
      super(new Properties().rarity(Rarity.EPIC));
   }

   @Override
   public boolean canEquip(ItemStack stack, DragonBaseEntity dragon) {
      return dragon.isTame() && OldWorldEnderCompat.available();
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(Component.translatable("tooltip.dragonmaid.old_world_ender_seal.curse").withStyle(ChatFormatting.GRAY));
      if (LivingMemorySealItem.appendImprints(stack, tooltip)) {
         BoneSealBonuses bonuses = BoneSealBonuses.read(stack);
         if (bonuses == BoneSealBonuses.EMPTY) {
            tooltip.accept(Component.translatable("tooltip.dragonmaid.ancestral_bone_seal.empty").withStyle(ChatFormatting.GRAY));
         } else {
            tooltip.accept(Component.translatable("tooltip.dragonmaid.old_world_ender_seal.player_bonuses").withStyle(ChatFormatting.GRAY));
            damageLine(tooltip, "attack", OldWorldEnderCombat.rangedDamagePercent(bonuses));
            damageLine(tooltip, "melee", (double)bonuses.percent(BoneSealBonuses.Stat.MELEE));
            damageLine(tooltip, "against_fire", OldWorldEnderCombat.dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.AGAINST_FIRE));
            damageLine(tooltip, "against_ice", OldWorldEnderCombat.dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.AGAINST_ICE));
            damageLine(tooltip, "attack_speed", (double)bonuses.percent(BoneSealBonuses.Stat.BREATH_RECOVERY));
            damageLine(tooltip, "damage_reduction", (double)bonuses.percent(BoneSealBonuses.Stat.DAMAGE_REDUCTION));
            damageLine(tooltip, "fire_resistance", OldWorldEnderCombat.dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.FIRE_RESISTANCE));
            damageLine(tooltip, "ice_resistance", OldWorldEnderCombat.dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.ICE_RESISTANCE));
            damageLine(tooltip, "lightning_resistance", OldWorldEnderCombat.dragonMatchupPercent(bonuses, BoneSealBonuses.Stat.LIGHTNING_RESISTANCE));
         }
      }
   }

   private static void damageLine(java.util.function.Consumer<Component> tooltip, String key, double percent) {
      if (percent > 0.0) {
         tooltip.accept(
            Component.translatable(
                  "tooltip.dragonmaid.old_world_ender_seal." + key, new Object[]{BigDecimal.valueOf(percent).stripTrailingZeros().toPlainString()}
               )
               .withStyle(ChatFormatting.AQUA)
         );
      }
   }
}
