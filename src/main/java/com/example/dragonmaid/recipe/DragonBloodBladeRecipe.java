package com.example.dragonmaid.recipe;

import com.example.dragonmaid.item.CompanionBladeItem;
import com.example.dragonmaid.item.DragonBloodBladeItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** Keep the blade's custom component patch, inheriting base stats from the new material. */
public final class DragonBloodBladeRecipe extends CompanionRecipe {
    private final ShapelessRecipe base;

    private DragonBloodBladeRecipe(ShapelessRecipe source) {
        super(source);
        this.base = source;
    }

    public ShapelessRecipe base() {
        return this.base;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack original = input.getItem(slot);
            if (original.getItem() instanceof CompanionBladeItem
                    && !(original.getItem() instanceof DragonBloodBladeItem)) {
                return original.transmuteCopy(super.assemble(input).getItem(), 1);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<DragonBloodBladeRecipe> getSerializer() {
        return ModRecipes.DRAGON_BLOOD_BLADE.get();
    }

    public static RecipeSerializer<DragonBloodBladeRecipe> serializer() {
        return new RecipeSerializer<>(
            ShapelessRecipe.MAP_CODEC.xmap(DragonBloodBladeRecipe::new, DragonBloodBladeRecipe::base),
            ShapelessRecipe.STREAM_CODEC.map(DragonBloodBladeRecipe::new, DragonBloodBladeRecipe::base));
    }
}
