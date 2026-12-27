package com.example.dragonmaid.recipe;

import com.iafenvoy.iceandfire.registry.IafItems;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;

public final class ReinforcedDragonHornRecipe extends ShapedRecipe {
   private ReinforcedDragonHornRecipe(ShapedRecipe source) {
      super(source.getId(), source.getGroup(), source.category(), source.getWidth(), source.getHeight(), source.getIngredients(), source.getResultItem(RegistryAccess.EMPTY).copy(), source.showNotification());
   }

   public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
      ItemStack original = ItemStack.EMPTY;

      for(int slot = 0; slot < grid.getContainerSize(); ++slot) {
         if (grid.getItem(slot).is((Item)IafItems.DRAGON_HORN.get())) {
            if (!original.isEmpty()) {
               return ItemStack.EMPTY;
            }

            original = grid.getItem(slot);
         }
      }

      if (original.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         CompoundTag data = original.save(new CompoundTag());
         data.putString("id", ForgeRegistries.ITEMS.getKey(this.getResultItem(registries).getItem()).toString());
         data.putByte("Count", (byte)1);
         return ItemStack.of(data);
      }
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.REINFORCED_DRAGON_HORN.get();
   }

   public static final class Serializer implements RecipeSerializer<ReinforcedDragonHornRecipe> {
      public Serializer() {
      }

      public ReinforcedDragonHornRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new ReinforcedDragonHornRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
      }

      public ReinforcedDragonHornRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new ReinforcedDragonHornRecipe((ShapedRecipe)RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, ReinforcedDragonHornRecipe recipe) {
         RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
