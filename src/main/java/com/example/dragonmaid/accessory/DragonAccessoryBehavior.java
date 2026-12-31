package com.example.dragonmaid.accessory;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public interface DragonAccessoryBehavior {
    ResourceLocation OWNER_PROTECTION = ResourceLocation.fromNamespaceAndPath("dragonmaid", "owner_protection");
    ResourceLocation ARMOR = ResourceLocation.fromNamespaceAndPath("dragonmaid", "armor");
    ResourceLocation REGENERATION = ResourceLocation.fromNamespaceAndPath("dragonmaid", "regeneration");
    ResourceLocation BREATH_TIMING = ResourceLocation.fromNamespaceAndPath("dragonmaid", "breath_timing");
    ResourceLocation BREATH_DAMAGE = ResourceLocation.fromNamespaceAndPath("dragonmaid", "breath_damage");
    ResourceLocation STORAGE = ResourceLocation.fromNamespaceAndPath("dragonmaid", "storage");
    // 1.2 新增：战斗类饰品的 effect key（CombatAccessoryItem 会 override activeEffects/exclusiveEffects）
    ResourceLocation ROAR_MAJESTY = ResourceLocation.fromNamespaceAndPath("dragonmaid", "roar_majesty");
    ResourceLocation THORNS = ResourceLocation.fromNamespaceAndPath("dragonmaid", "thorns");
    ResourceLocation FIRE_FANG = ResourceLocation.fromNamespaceAndPath("dragonmaid", "fire_fang");
    ResourceLocation ICE_TAIL = ResourceLocation.fromNamespaceAndPath("dragonmaid", "ice_tail");
    ResourceLocation MELEE_DAMAGE = ResourceLocation.fromNamespaceAndPath("dragonmaid", "melee_damage");
    ResourceLocation WILD_RHYTHM = ResourceLocation.fromNamespaceAndPath("dragonmaid", "wild_rhythm");
    ResourceLocation CLAW_SWEEP = ResourceLocation.fromNamespaceAndPath("dragonmaid", "claw_sweep");
    ResourceLocation MINIATURE = ResourceLocation.fromNamespaceAndPath("dragonmaid", "miniature");
    // 1.2.7: 翼卫（仅雷电龙 + 已驯服，起手一次翼助推；见 combat/SpecialWeapons）
    ResourceLocation WING_GUARD = ResourceLocation.fromNamespaceAndPath("dragonmaid", "wing_guard");

    default boolean canEquip(ItemStack stack, DragonBaseEntity dragon) {
        return true;
    }

    default boolean preventsOwnerDamage(ItemStack stack, DragonBaseEntity dragon) {
        return false;
    }

    default double armorBonus(ItemStack stack, DragonBaseEntity dragon) {
        return 0.0;
    }

    default double armorToughnessBonus(ItemStack stack, DragonBaseEntity dragon) {
        return 0.0;
    }

    default boolean regeneratesHealth(ItemStack stack, DragonBaseEntity dragon) {
        return false;
    }

    default boolean enhancesBreath(ItemStack stack, DragonBaseEntity dragon) {
        return false;
    }

    default double breathDamageBonus(ItemStack stack, DragonBaseEntity dragon) {
        return 0.0;
    }

    default int storageSlots(ItemStack stack, DragonBaseEntity dragon) {
        return 0;
    }

    default Set<ResourceLocation> exclusiveEffects(ItemStack stack, DragonBaseEntity dragon) {
        Set<ResourceLocation> set = new HashSet<>();
        if (this.preventsOwnerDamage(stack, dragon)) {
            set.add(OWNER_PROTECTION);
        }

        if (this.regeneratesHealth(stack, dragon)) {
            set.add(REGENERATION);
        }

        if (this.enhancesBreath(stack, dragon)) {
            set.add(BREATH_TIMING);
        }

        double d0 = this.breathDamageBonus(stack, dragon);
        if (Double.isFinite(d0) && d0 > 0.0) {
            set.add(BREATH_DAMAGE);
        }

        if (this.storageSlots(stack, dragon) > 0) {
            set.add(STORAGE);
        }

        return set;
    }

    // 1.2 新增：饰品当前的激活效果集合（默认等同互斥效果）。战斗饰品会自己 override。
    default Set<ResourceLocation> activeEffects(ItemStack stack, DragonBaseEntity dragon) {
        return this.exclusiveEffects(stack, dragon);
    }
}
