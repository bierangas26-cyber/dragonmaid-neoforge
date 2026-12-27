package com.example.dragonmaid.recipe;

import com.example.dragonmaid.item.ModItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class UltimateDragonBreathRecipe extends ShapedRecipe {
   private UltimateDragonBreathRecipe(ShapedRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY).copy(), recipe.showNotification());
      if (recipe.getWidth() != 3 || recipe.getHeight() != 2) {
         throw new JsonSyntaxException("The ultimate dragon breath recipe requires its canonical two-row pattern");
      }
   }

   public boolean canCraftInDimensions(int width, int height) {
      return width == 3 && height == 3;
   }

   public boolean matches(CraftingContainer grid, Level level) {
      if (this.canCraftInDimensions(grid.getWidth(), grid.getHeight()) && grid.getItem(4).is((Item)ModItems.DRAGON_BREATH_EMBLEM.get())) {
         for(int slot = 0; slot < grid.getContainerSize(); ++slot) {
            ItemStack stack = grid.getItem(slot);
            boolean var10000;
            switch (slot) {
               case 1:
                  var10000 = stack.is((Item)ModItems.LIGHTNING_DISCHARGE_DEVICE.get());
                  break;
               case 2:
               default:
                  var10000 = stack.isEmpty();
                  break;
               case 3:
                  var10000 = stack.is((Item)ModItems.STEAMING_DRINK.get());
                  break;
               case 4:
                  var10000 = stack.is((Item)ModItems.DRAGON_BREATH_EMBLEM.get());
                  break;
               case 5:
                  var10000 = stack.is((Item)ModItems.ICY_DRINK.get());
            }

            boolean expected = var10000;
            if (!expected) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.ULTIMATE_DRAGON_BREATH.get();
   }

   public static final class Serializer implements RecipeSerializer<UltimateDragonBreathRecipe> {
      public Serializer() {
      }

      public UltimateDragonBreathRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new UltimateDragonBreathRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
      }

      public UltimateDragonBreathRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new UltimateDragonBreathRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, UltimateDragonBreathRecipe recipe) {
         RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
