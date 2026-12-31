package com.example.dragonmaid.accessory;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public interface DragonAccessoryBehavior {
    Identifier OWNER_PROTECTION = Identifier.fromNamespaceAndPath("dragonmaid", "owner_protection");
    Identifier ARMOR = Identifier.fromNamespaceAndPath("dragonmaid", "armor");
    Identifier REGENERATION = Identifier.fromNamespaceAndPath("dragonmaid", "regeneration");
    Identifier BREATH_TIMING = Identifier.fromNamespaceAndPath("dragonmaid", "breath_timing");
    Identifier BREATH_DAMAGE = Identifier.fromNamespaceAndPath("dragonmaid", "breath_damage");
    Identifier STORAGE = Identifier.fromNamespaceAndPath("dragonmaid", "storage");
    // 1.2 新增：战斗类饰品的 effect key（CombatAccessoryItem 会 override activeEffects/exclusiveEffects）
    Identifier ROAR_MAJESTY = Identifier.fromNamespaceAndPath("dragonmaid", "roar_majesty");
    Identifier THORNS = Identifier.fromNamespaceAndPath("dragonmaid", "thorns");
    Identifier FIRE_FANG = Identifier.fromNamespaceAndPath("dragonmaid", "fire_fang");
    Identifier ICE_TAIL = Identifier.fromNamespaceAndPath("dragonmaid", "ice_tail");
    Identifier MELEE_DAMAGE = Identifier.fromNamespaceAndPath("dragonmaid", "melee_damage");
    Identifier WILD_RHYTHM = Identifier.fromNamespaceAndPath("dragonmaid", "wild_rhythm");
    Identifier CLAW_SWEEP = Identifier.fromNamespaceAndPath("dragonmaid", "claw_sweep");
    Identifier MINIATURE = Identifier.fromNamespaceAndPath("dragonmaid", "miniature");
    // 1.2.7: 翼卫（仅雷电龙 + 已驯服，起手一次翼助推；见 combat/SpecialWeapons）
    Identifier WING_GUARD = Identifier.fromNamespaceAndPath("dragonmaid", "wing_guard");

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

    default Set<Identifier> exclusiveEffects(ItemStack stack, DragonBaseEntity dragon) {
        Set<Identifier> set = new HashSet<>();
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
    default Set<Identifier> activeEffects(ItemStack stack, DragonBaseEntity dragon) {
        return this.exclusiveEffects(stack, dragon);
    }
}
