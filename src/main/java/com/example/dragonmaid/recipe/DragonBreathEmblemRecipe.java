package com.example.dragonmaid.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public final class DragonBreathEmblemRecipe extends ShapedRecipe {
   private final NonNullList<Ingredient> placementIngredients = NonNullList.create();

   private DragonBreathEmblemRecipe(ShapedRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY).copy(), recipe.showNotification());
      this.placementIngredients.addAll(recipe.getIngredients());
      String[] bloods = new String[]{"fire_dragon_blood", "ice_dragon_blood", "lightning_dragon_blood"};

      for(int i = 0; i < bloods.length; ++i) {
         this.placementIngredients.set((new int[]{3, 5, 7})[i], Ingredient.of(new ItemLike[]{(ItemLike)ForgeRegistries.ITEMS.getValue(new ResourceLocation("iceandfire", bloods[i]))}));
      }

   }

   public NonNullList<Ingredient> getIngredients() {
      return this.placementIngredients;
   }

   public boolean matches(CraftingContainer grid, Level level) {
      if (!super.matches(grid, level)) {
         return false;
      } else {
         int bloods = 0;

         for(int slot = 0; slot < grid.getContainerSize(); ++slot) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(grid.getItem(slot).getItem());
            if (id != null && id.getNamespace().equals("iceandfire")) {
               byte var10000;
               switch (id.getPath()) {
                  case "fire_dragon_blood":
                     var10000 = 1;
                     break;
                  case "ice_dragon_blood":
                     var10000 = 2;
                     break;
                  case "lightning_dragon_blood":
                     var10000 = 4;
                     break;
                  default:
                     var10000 = 0;
               }

               int species = var10000;
               if ((bloods & species) != 0) {
                  return false;
               }

               bloods |= species;
            }
         }

         return bloods == 7;
      }
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.DRAGON_BREATH_EMBLEM.get();
   }

   public static final class Serializer implements RecipeSerializer<DragonBreathEmblemRecipe> {
      public Serializer() {
      }

      public DragonBreathEmblemRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new DragonBreathEmblemRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
      }

      public DragonBreathEmblemRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new DragonBreathEmblemRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, DragonBreathEmblemRecipe recipe) {
         RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
