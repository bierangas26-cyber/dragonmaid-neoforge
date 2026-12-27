package com.example.dragonmaid.recipe;

import com.example.dragonmaid.item.CompanionBladeItem;
import com.example.dragonmaid.item.DragonBloodBladeItem;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.registries.ForgeRegistries;

public final class DragonBloodBladeRecipe extends ShapelessRecipe {
   private DragonBloodBladeRecipe(ShapelessRecipe source) {
      super(source.getId(), source.getGroup(), source.category(), source.getResultItem(RegistryAccess.EMPTY), source.getIngredients());
   }

   public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
      for(int slot = 0; slot < grid.getContainerSize(); ++slot) {
         ItemStack original = grid.getItem(slot);
         if (original.getItem() instanceof CompanionBladeItem && !(original.getItem() instanceof DragonBloodBladeItem)) {
            CompoundTag data = original.save(new CompoundTag());
            data.putString("id", ForgeRegistries.ITEMS.getKey(this.getResultItem(registries).getItem()).toString());
            data.putByte("Count", (byte)1);
            return ItemStack.of(data);
         }
      }

      return ItemStack.EMPTY;
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer)ModRecipes.DRAGON_BLOOD_BLADE.get();
   }

   public static final class Serializer implements RecipeSerializer<DragonBloodBladeRecipe> {
      public Serializer() {
      }

      public DragonBloodBladeRecipe fromJson(ResourceLocation id, JsonObject json) {
         return new DragonBloodBladeRecipe((ShapelessRecipe)RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
      }

      public DragonBloodBladeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
         return new DragonBloodBladeRecipe((ShapelessRecipe)RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buffer));
      }

      public void toNetwork(FriendlyByteBuf buffer, DragonBloodBladeRecipe recipe) {
         RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, recipe);
      }
   }
}
