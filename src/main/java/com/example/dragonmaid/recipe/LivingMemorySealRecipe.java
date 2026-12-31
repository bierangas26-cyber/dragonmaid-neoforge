package com.example.dragonmaid.recipe;

import com.example.dragonmaid.item.ModItems;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public final class LivingMemorySealRecipe extends CompanionRecipe {
    private final ShapedRecipe base;

    private LivingMemorySealRecipe(ShapedRecipe source) {
        super(source);
        this.base = source;
    }

    public ShapedRecipe base() {
        return this.base;
    }

    @Override
    public ItemStack assemble(CraftingInput grid) {
        if (grid.width() < 3 || grid.height() < 3) {
            return ItemStack.EMPTY;
        }
        ItemStack seal = grid.getItem(1, 1);
        if (!seal.is(ModItems.ANCESTRAL_BONE_SEAL.get())) {
            return ItemStack.EMPTY;
        }
        return seal.transmuteCopy(super.assemble(grid).getItem(), 1);
    }

    @Override
    public RecipeSerializer<LivingMemorySealRecipe> getSerializer() {
        return ModRecipes.LIVING_MEMORY_SEAL.get();
    }

    public static RecipeSerializer<LivingMemorySealRecipe> serializer() {
        return new RecipeSerializer<>(
                ShapedRecipe.MAP_CODEC.xmap(LivingMemorySealRecipe::new, LivingMemorySealRecipe::base),
                ShapedRecipe.STREAM_CODEC.map(LivingMemorySealRecipe::new, LivingMemorySealRecipe::base));
    }
}
