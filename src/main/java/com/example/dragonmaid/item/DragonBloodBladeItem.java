package com.example.dragonmaid.item;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class DragonBloodBladeItem extends ElementalBladeItem {
    DragonBloodBladeItem(ToolMaterial tier, boolean longsword, Supplier<Item> originalSword) {
       super(tier, longsword, longsword ? 0.6F : 0.0F, originalSword);
    }
}
