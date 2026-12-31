package com.example.dragonmaid.recipe;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/** Leave vanilla recipe-book data and synchronization to the wrapped recipe. */
abstract class CompanionRecipe extends NormalCraftingRecipe {
    private final NormalCraftingRecipe vanilla;

    protected CompanionRecipe(NormalCraftingRecipe vanilla) {
        super(new CommonInfo(vanilla.showNotification()), new CraftingBookInfo(vanilla.category(), vanilla.group()));
        this.vanilla = vanilla;
    }

    @Override protected PlacementInfo createPlacementInfo() { return vanilla.placementInfo(); }
    @Override public List<RecipeDisplay> display() { return vanilla.display(); }
    @Override public boolean matches(CraftingInput grid, Level level) { return vanilla.matches(grid, level); }
    @Override public ItemStack assemble(CraftingInput grid) { return vanilla.assemble(grid); }
}
