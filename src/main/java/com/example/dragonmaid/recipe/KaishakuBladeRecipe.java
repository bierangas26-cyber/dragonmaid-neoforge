package com.example.dragonmaid.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

public final class KaishakuBladeRecipe extends CompanionRecipe {
    private final ShapedRecipe base;

    private KaishakuBladeRecipe(ShapedRecipe recipe) {
        super(recipe);
        this.base = recipe;
    }

    public ShapedRecipe base() {
        return this.base;
    }

    @Override
    public boolean matches(CraftingInput grid, Level level) {
        for (int i = 0; i <= grid.width() - base.getWidth(); i++) {
            for (int j = 0; j <= grid.height() - base.getHeight(); j++) {
                if (this.matchesAt(grid, i, j)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean matchesAt(CraftingInput grid, int offsetX, int offsetY) {
        for (int i = 0; i < grid.height(); i++) {
            for (int j = 0; j < grid.width(); j++) {
                int k = j - offsetX;
                int l = i - offsetY;
                Ingredient ingredient = k >= 0 && k < base.getWidth() && l >= 0 && l < base.getHeight()
                    ? base.getIngredients().get(l * base.getWidth() + k).orElse(null)
                    : null;
                if (ingredient == null ? !grid.getItem(i * grid.width() + j).isEmpty() : !ingredient.test(grid.getItem(i * grid.width() + j))) {
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public RecipeSerializer<KaishakuBladeRecipe> getSerializer() {
        return ModRecipes.KAISHAKU_BLADE.get();
    }

    public static RecipeSerializer<KaishakuBladeRecipe> serializer() {
        return new RecipeSerializer<>(
            ShapedRecipe.MAP_CODEC.xmap(KaishakuBladeRecipe::new, KaishakuBladeRecipe::base),
            ShapedRecipe.STREAM_CODEC.map(KaishakuBladeRecipe::new, KaishakuBladeRecipe::base));
    }
}
