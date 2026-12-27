package com.example.dragonmaid.brewing;

import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@EventBusSubscriber(
   modid = "dragonmaid",
   bus = Bus.MOD
)
public final class RemedyBrewing extends BrewingRecipe {
   private RemedyBrewing() {
      super(Ingredient.of(new ItemStack[]{mundaneBottle()}), Ingredient.of(new ItemLike[]{(ItemLike)IafItems.GORGON_HEAD.get()}), new ItemStack((ItemLike)ModItems.PETRIFICATION_REMEDY.get()));
   }

   @SubscribeEvent
   public static void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> BrewingRecipeRegistry.addRecipe(new RemedyBrewing()));
   }

   public static ItemStack mundaneBottle() {
      return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.MUNDANE);
   }

   public boolean isInput(ItemStack stack) {
      return stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.MUNDANE && PotionUtils.getCustomEffects(stack).isEmpty();
   }
}
