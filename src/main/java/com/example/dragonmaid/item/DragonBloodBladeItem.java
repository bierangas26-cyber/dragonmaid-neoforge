package com.example.dragonmaid.item;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;

public final class DragonBloodBladeItem extends ElementalBladeItem {
    DragonBloodBladeItem(Tier tier, boolean longsword, Supplier<Item> originalSword) {
       super(tier, longsword, longsword ? 0.6F : 0.0F, originalSword);
    }
}
