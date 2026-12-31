package com.example.dragonmaid.item;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.accessory.AccessoryRules;

public final class SustainingAccessoryItem extends DragonAccessoryItem {
    private final boolean armor;
    private final boolean regeneration;
    private final boolean ownerProtection;

    public SustainingAccessoryItem(boolean armor, boolean regeneration) {
        this(armor, regeneration, false);
    }

    public SustainingAccessoryItem(boolean armor, boolean regeneration, boolean ownerProtection) {
        this.armor = armor;
        this.regeneration = regeneration;
        this.ownerProtection = ownerProtection;
    }

    @Override
    public double armorBonus(ItemStack stack, DragonBaseEntity dragon) {
        return this.armor ? (double)wardingArmorBonus(dragon) : 0.0;
    }

    @Override
    public double armorToughnessBonus(ItemStack stack, DragonBaseEntity dragon) {
        return this.armor ? (double)wardingToughnessBonus(dragon) : 0.0;
    }

    static int wardingArmorBonus(DragonBaseEntity dragon) {
        return AccessoryRules.wardingArmor(dragon.getDragonStage());
    }

    static int wardingToughnessBonus(DragonBaseEntity dragon) {
        return AccessoryRules.wardingToughness(dragon.getDragonStage());
    }

    @Override
    public boolean regeneratesHealth(ItemStack stack, DragonBaseEntity dragon) {
        return this.regeneration;
    }

    @Override
    public boolean preventsOwnerDamage(ItemStack stack, DragonBaseEntity dragon) {
        return this.ownerProtection;
    }

    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        if (this.armor) {
            tooltip.accept(line("armor"));
        }

        if (this.regeneration) {
            tooltip.accept(line("regeneration"));
        }

        if (this.ownerProtection) {
            tooltip.accept(Component.translatable("tooltip.dragonmaid.guardian_tag.protection").withStyle(ChatFormatting.GRAY));
        }
    }

    private static Component line(String key) {
        return Component.translatable("tooltip.dragonmaid.accessory." + key).withStyle(ChatFormatting.GRAY);
    }
}
