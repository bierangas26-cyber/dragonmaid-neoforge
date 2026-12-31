package com.example.dragonmaid.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class VerticalAccessoryRecipe extends CompanionRecipe {
    private final ShapedRecipe base;

    private VerticalAccessoryRecipe(ShapedRecipe recipe) {
        super(recipe);
        this.base = recipe;
        if (recipe.getWidth() != 1 || recipe.getHeight() != 3 || recipe.getIngredients().stream().anyMatch(java.util.Optional::isEmpty)) {
            throw new IllegalArgumentException("A vertical accessory recipe requires three nonempty rows in one column");
        }
    }

    public ShapedRecipe base() {
        return this.base;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        if (grid.height() != 3 || grid.width() < 1) {
            return false;
        } else {
            int i = -1;
            int j = 0;

            for (int k = 0; k < grid.size(); k++) {
                if (!grid.getItem(k).isEmpty()) {
                    if (i < 0) {
                        i = k;
                    }

                    if (k != i + j * grid.width() || ++j > 3) {
                        return false;
                    }
                }
            }

            return j == 3 && this.matchesIngredients(grid, i, 0, 0);
        }
    }

    private boolean matchesIngredients(CraftingInput grid, int first, int row, int used) {
        if (row == 3) {
            return true;
        } else {
            ItemStack itemstack = grid.getItem(first + row * grid.width());

            for (int i = 0; i < 3; i++) {
                int j = 1 << i;
                if ((used & j) == 0 && base.getIngredients().get(i).orElseThrow().test(itemstack) && this.matchesIngredients(grid, first, row + 1, used | j)) {
                    return true;
                }
            }

            return false;
        }
    }

    @Override
    public RecipeSerializer<VerticalAccessoryRecipe> getSerializer() {
        return ModRecipes.VERTICAL_ACCESSORY.get();
    }

    public static RecipeSerializer<VerticalAccessoryRecipe> serializer() {
        return new RecipeSerializer<>(
            ShapedRecipe.MAP_CODEC.xmap(VerticalAccessoryRecipe::new, VerticalAccessoryRecipe::base),
            ShapedRecipe.STREAM_CODEC.map(VerticalAccessoryRecipe::new, VerticalAccessoryRecipe::base));
    }
}
