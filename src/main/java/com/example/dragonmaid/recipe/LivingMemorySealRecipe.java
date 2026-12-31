package com.example.dragonmaid.recipe;

import com.example.dragonmaid.item.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public final class LivingMemorySealRecipe extends ShapedRecipe {
    private final ShapedRecipe base;

    private LivingMemorySealRecipe(ShapedRecipe source) {
        super(source.getGroup(), source.category(), source.pattern, source.getResultItem(RegistryAccess.EMPTY).copy(), source.showNotification());
        this.base = source;
    }

    public ShapedRecipe base() {
        return this.base;
    }

    @Override
    public ItemStack assemble(CraftingInput grid, net.minecraft.core.HolderLookup.Provider registries) {
        if (grid.width() < 3 || grid.height() < 3) {
            return ItemStack.EMPTY;
        }
        ItemStack seal = grid.getItem(1, 1);
        if (!seal.is(ModItems.ANCESTRAL_BONE_SEAL.get())) {
            return ItemStack.EMPTY;
        }
        return seal.transmuteCopy(getResultItem(registries).getItem(), 1);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.LIVING_MEMORY_SEAL.get();
    }

    public static final class Serializer implements RecipeSerializer<LivingMemorySealRecipe> {
        public static final MapCodec<LivingMemorySealRecipe> CODEC =
            RecipeSerializer.SHAPED_RECIPE.codec().xmap(LivingMemorySealRecipe::new, LivingMemorySealRecipe::base);
        public static final StreamCodec<RegistryFriendlyByteBuf, LivingMemorySealRecipe> STREAM_CODEC =
            RecipeSerializer.SHAPED_RECIPE.streamCodec().map(LivingMemorySealRecipe::new, LivingMemorySealRecipe::base);

        public Serializer() {
        }

        @Override
        public MapCodec<LivingMemorySealRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LivingMemorySealRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
