package com.example.dragonmaid.item;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.compat.StackNbt;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.SummoningCrystalItem;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** IAF CE replaces the entire crystal component on binding. Keep the mode in custom data. */
public final class TrinityDragonGemItem extends SummoningCrystalItem {
    private static final String CONTINUOUS = "ContinuousBinding";

    private static CompoundTag crystal(ItemStack stack) {
        CompoundTag tag = stack.get(IafDataComponents.CRYSTAL_DRAGON_DATA.get());
        return tag == null ? new CompoundTag() : tag.copy();
    }

    private static void setCrystal(ItemStack stack, CompoundTag tag) {
        if (tag.isEmpty()) {
            stack.remove(IafDataComponents.CRYSTAL_DRAGON_DATA.get());
        } else {
            stack.set(IafDataComponents.CRYSTAL_DRAGON_DATA.get(), tag);
        }
    }

    public static boolean continuous(ItemStack stack) {
        CompoundTag custom = StackNbt.getTag(stack);
        return custom.contains(CONTINUOUS) ? custom.getBooleanOr(CONTINUOUS, false) : crystal(stack).getBooleanOr(CONTINUOUS, false);
    }

    public static void toggleMode(ItemStack stack) {
        StackNbt.update(stack, data -> data.putBoolean(CONTINUOUS, !continuous(stack)));
    }

    public static void prepareBinding(ItemStack stack, ServerLevel level) {
        // Preserve the mode on older stacks before CE writes a fresh Dragon compound.
        if (crystal(stack).contains(CONTINUOUS) && !StackNbt.getTag(stack).contains(CONTINUOUS)) {
            StackNbt.update(stack, data -> data.putBoolean(CONTINUOUS, continuous(stack)));
        }
        clearDeadBinding(stack, level);
    }

    // CE stores an undashed string. Legacy crystals used the four-int UUID encoding.
    private static UUID boundDragon(CompoundTag crystal) {
        return crystal.getCompoundOrEmpty("Dragon").read("DragonUUID", UUIDUtil.AUTHLIB_CODEC).orElse(null);
    }

    public static void clearDeadBinding(ItemStack stack, ServerLevel level) {
        CompoundTag tag = crystal(stack);
        if (WorldData.contains(tag, "Dragon", 10)) {
            UUID bound = boundDragon(tag);
            if (bound != null && GemBindingDeaths.get(level).contains(bound)) {
                tag.remove("Dragon");
                setCrystal(stack, tag);
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
            ItemStack stack = context.getItemInHand();
            prepareBinding(stack, level);
            CompoundTag saved = crystal(stack);
            boolean keep = continuous(stack);
            InteractionResult result = super.useOn(context);
            if (keep && !hasDragon(stack)) {
                UUID bound = boundDragon(saved);
                if (bound != null && level.getEntity(bound) instanceof DragonBaseEntity dragon
                    && !DragonForms.state(dragon).dragonmaid$isExecuted()
                    && dragon.isAlive()) {
                    setCrystal(stack, saved);
                    dragon.setCrystalBound(true);
                }
            }

            return result;
        }

        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(
            Component.translatable("tooltip.dragonmaid.trinity_dragon_gem.mode." + (continuous(stack) ? "continuous" : "once"))
                .withStyle(ChatFormatting.GOLD)
        );
        tooltip.accept(Component.translatable("tooltip.dragonmaid.trinity_dragon_gem.switch").withStyle(ChatFormatting.DARK_GRAY));
        boolean bound = hasDragon(stack);
        tooltip.accept(Component.translatable("tooltip.dragonmaid.trinity_dragon_gem." + (bound ? "bound" : "unbound")).withStyle(ChatFormatting.GRAY));
        if (bound) {
            String name = crystal(stack).getCompoundOrEmpty("Dragon").getStringOr("CustomName", "");
            if (!name.isBlank()) {
                tooltip.accept(Component.literal(name).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
