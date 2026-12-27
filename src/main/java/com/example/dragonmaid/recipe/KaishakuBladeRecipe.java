package com.example.dragonmaid.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class KaishakuBladeRecipe extends ShapedRecipe {
   private KaishakuBladeRecipe(ShapedRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY).copy(), recipe.showNotification());
   }

   public boolean matches(CraftingContainer grid, Level level) {
      for(int x = 0; x <= grid.getWidth() - this.getWidth(); ++x) {
         for(int y = 0; y <= grid.getHeight() - this.getHeight(); ++y) {
            if (this.matchesAt(grid, x, y)) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean matchesAt(CraftingContainer grid, int offsetX, int offsetY) {
      for(int y = 0; y < grid.getHeight(); ++y) {
         for(int x = 0; x < grid.getWidth(); ++x) {
            int localX = x - offsetX;
            int localY = y - offsetY;
            Ingredient expected = localX >= 0 && localX < this.getWidth() && localY >= 0 && localY < this.getHeight() ? (Ingredient)this.getIngredients().get(localY * this.getWidth() + localX) : Ingredient.EMPTY;
            if (!expected.test(grid.getItem(y * grid.getWidth() + x))) {
               return false;
            }
         }
      }

      return true;
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.KAISHAKU_BLADE.get();
   }

   public static final class Serializer implements RecipeSerializer<KaishakuBladeRecipe> {
      public Serializer() {
      }

      public KaishakuBladeRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new KaishakuBladeRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
      }

      public KaishakuBladeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new KaishakuBladeRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, KaishakuBladeRecipe recipe) {
         RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
