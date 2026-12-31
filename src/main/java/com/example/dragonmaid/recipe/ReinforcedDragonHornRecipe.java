package com.example.dragonmaid.recipe;

import com.iafenvoy.iceandfire.registry.IafItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public final class ReinforcedDragonHornRecipe extends CompanionRecipe {
    private final ShapedRecipe base;

    private ReinforcedDragonHornRecipe(ShapedRecipe source) {
        super(source);
        this.base = source;
    }

    public ShapedRecipe base() {
        return this.base;
    }

    @Override
    public ItemStack assemble(CraftingInput grid) {
        ItemStack itemstack = ItemStack.EMPTY;

        for (int i = 0; i < grid.size(); i++) {
            if (grid.getItem(i).is(IafItems.DRAGON_HORN.get())) {
                if (!itemstack.isEmpty()) {
                    return ItemStack.EMPTY;
                }

                itemstack = grid.getItem(i);
            }
        }

        if (itemstack.isEmpty()) {
            return ItemStack.EMPTY;
        } else {
            ItemStack result = super.assemble(grid);
            if (itemstack.has(DataComponents.CUSTOM_DATA)) {
                result.set(DataComponents.CUSTOM_DATA, itemstack.get(DataComponents.CUSTOM_DATA));
            }
            return result;
        }
    }

    @Override
    public RecipeSerializer<ReinforcedDragonHornRecipe> getSerializer() {
        return ModRecipes.REINFORCED_DRAGON_HORN.get();
    }

    public static RecipeSerializer<ReinforcedDragonHornRecipe> serializer() {
        return new RecipeSerializer<>(
            ShapedRecipe.MAP_CODEC.xmap(ReinforcedDragonHornRecipe::new, ReinforcedDragonHornRecipe::base),
            ShapedRecipe.STREAM_CODEC.map(ReinforcedDragonHornRecipe::new, ReinforcedDragonHornRecipe::base));
    }
}
