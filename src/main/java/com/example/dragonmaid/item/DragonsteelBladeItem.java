package com.example.dragonmaid.item;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

/** CE defines damage and durability on the elemental tier. CompanionBladeItem applies the katana offset. */
public final class DragonsteelBladeItem extends ElementalBladeItem {
    DragonsteelBladeItem(ToolMaterial tier, boolean longsword, Supplier<Item> originalSword) {
        super(tier, longsword, longsword ? 0.8F : 0.0F, originalSword);
    }
}
