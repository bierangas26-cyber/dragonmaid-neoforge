package com.example.dragonmaid.item;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;

/** CE exposes elemental attacks on the sword item. Resolve it only after registration. */
abstract class ElementalBladeItem extends CompanionBladeItem {
    private final Supplier<Item> originalSword;

    ElementalBladeItem(ToolMaterial tier, boolean longsword, float guardReduction, Supplier<Item> originalSword) {
        super(tier, longsword, guardReduction, false);
        this.originalSword = originalSword;
    }

    final Item originalSword() {
        return originalSword.get();
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
        originalSword().hurtEnemy(stack, victim, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip,
            TooltipFlag flags) {
        originalSword().appendHoverText(stack, context, display, tooltip, flags);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return originalSword().isFoil(stack);
    }
}
