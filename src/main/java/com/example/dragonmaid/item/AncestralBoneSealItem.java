package com.example.dragonmaid.item;

import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.example.dragonmaid.compat.StackNbt;
import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;

public class AncestralBoneSealItem extends DragonAccessoryItem {
   private static final Set<ResourceLocation> EFFECTS = Set.of(ResourceLocation.fromNamespaceAndPath("dragonmaid", "ancestral_bone_seal"));
   private static final String TOOLTIP = "tooltip.dragonmaid.ancestral_bone_seal.";

   public AncestralBoneSealItem() {
   }

   protected AncestralBoneSealItem(Properties properties) {
      super(properties);
   }

   @Override
   public Set<ResourceLocation> exclusiveEffects(ItemStack stack, DragonBaseEntity dragon) {
      return EFFECTS;
   }

   public static BoneSealBonuses.Skull skull(ItemStack stack) {
      if (stack.is((Item)IafItems.DRAGON_SKULL_FIRE.get())) {
         return BoneSealBonuses.Skull.FIRE;
      } else if (stack.is((Item)IafItems.DRAGON_SKULL_ICE.get())) {
         return BoneSealBonuses.Skull.ICE;
      } else {
         return stack.is((Item)IafItems.DRAGON_SKULL_LIGHTNING.get()) ? BoneSealBonuses.Skull.LIGHTNING : null;
      }
   }

   public static int skullStage(ItemStack stack) {
      var skull = stack.get(IafDataComponents.DRAGON_SKULL.get());
      if (skull != null && skull.stage() >= 1 && skull.stage() <= 5) {
         return skull.stage();
      }
      // Retain legacy stacks that still carry the pre-components Stage field.
      CompoundTag tag = StackNbt.getTag(stack);
      if (tag != null && tag.contains("Stage", 3)) {
         int stage = tag.getInt("Stage");
         return stage >= 1 && stage <= 5 ? stage : 0;
      } else {
         return 0;
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.dragonmaid.ancestral_bone_seal.anvil").withStyle(ChatFormatting.GRAY));
      if (!showDetails()) {
         tooltip.add(Component.translatable("tooltip.dragonmaid.ancestral_bone_seal.details").withStyle(ChatFormatting.DARK_GRAY));
      } else {
         appendBonuses(stack, tooltip);
      }
   }

   protected static boolean showDetails() {
      return FMLEnvironment.dist.isClient() && AncestralBoneSealItem.ClientTooltip.shiftDown();
   }

   protected static void appendBonuses(ItemStack stack, List<Component> tooltip) {
      BoneSealBonuses bonuses = BoneSealBonuses.read(stack);
      if (bonuses.values().isEmpty()) {
         tooltip.add(Component.translatable("tooltip.dragonmaid.ancestral_bone_seal.empty").withStyle(ChatFormatting.GRAY));
      } else {
         for (BoneSealBonuses.Stat stat : BoneSealBonuses.Stat.values()) {
            int value = bonuses.percent(stat);
            if (value > 0) {
               tooltip.add(Component.translatable("tooltip.dragonmaid.ancestral_bone_seal." + stat.key, new Object[]{value}).withStyle(ChatFormatting.AQUA));
            }
         }
      }
   }

   private static final class ClientTooltip {
      private ClientTooltip() {
      }

      private static boolean shiftDown() {
         return Screen.hasShiftDown();
      }
   }
}
