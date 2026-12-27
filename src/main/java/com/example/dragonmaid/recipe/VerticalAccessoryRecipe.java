package com.example.dragonmaid.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class VerticalAccessoryRecipe extends ShapedRecipe {
   private VerticalAccessoryRecipe(ShapedRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY).copy(), recipe.showNotification());
      if (recipe.getWidth() != 1 || recipe.getHeight() != 3 || recipe.getIngredients().stream().anyMatch((ingredient) -> ingredient.isEmpty())) {
         throw new JsonSyntaxException("A vertical accessory recipe requires three nonempty rows in one column");
      }
   }

   public boolean matches(CraftingContainer grid, Level level) {
      if (!this.canCraftInDimensions(grid.getWidth(), grid.getHeight())) {
         return false;
      } else {
         int first = -1;
         int count = 0;
         int slot = 0;

         while(true) {
            if (slot >= grid.getContainerSize()) {
               return count == 3 && this.matchesIngredients(grid, first, 0, 0);
            }

            if (!grid.getItem(slot).isEmpty()) {
               if (first < 0) {
                  first = slot;
               }

               if (slot != first + count * grid.getWidth()) {
                  break;
               }

               ++count;
               if (count > 3) {
                  break;
               }
            }

            ++slot;
         }

         return false;
      }
   }

   private boolean matchesIngredients(CraftingContainer grid, int first, int row, int used) {
      if (row == 3) {
         return true;
      } else {
         ItemStack stack = grid.getItem(first + row * grid.getWidth());

         for(int ingredient = 0; ingredient < 3; ++ingredient) {
            int bit = 1 << ingredient;
            if ((used & bit) == 0 && ((Ingredient)this.getIngredients().get(ingredient)).test(stack) && this.matchesIngredients(grid, first, row + 1, used | bit)) {
               return true;
            }
         }

         return false;
      }
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.VERTICAL_ACCESSORY.get();
   }

   public static final class Serializer implements RecipeSerializer<VerticalAccessoryRecipe> {
      public Serializer() {
      }

      public VerticalAccessoryRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new VerticalAccessoryRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
      }

      public VerticalAccessoryRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new VerticalAccessoryRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, VerticalAccessoryRecipe recipe) {
         RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
