package com.example.dragonmaid.gametest;

import com.example.dragonmaid.combat.BladeCompat;
import com.example.dragonmaid.combat.BladeMotion;
import com.example.dragonmaid.combat.LongswordParry;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.BladeEnchantments;
import com.example.dragonmaid.recipe.DragonBloodBladeRecipe;
import com.iafenvoy.iceandfire.registry.IafEntities;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("dragonmaid")
@PrefixGameTestTemplate(false)
public final class BladeGameTests {
    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void enchantingTableOffersOnlyMatchingBlades(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var pool = registry.getTag(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow();
        var katana = item("dragonmaid:silver_katana");
        var sword = item("dragonmaid:silver_jian");
        for (var key : List.of(BladeEnchantments.windstep(), BladeEnchantments.secondChance(),
                BladeEnchantments.steadyGuard(), BladeEnchantments.deflection(), BladeEnchantments.quickDraw())) {
            var enchant = registry.getHolderOrThrow(key);
            boolean forKatana = key.equals(BladeEnchantments.windstep()) || key.equals(BladeEnchantments.quickDraw());
            var weapon = forKatana ? katana : sword;
            helper.assertTrue(weapon.supportsEnchantment(enchant)
                && !(forKatana ? sword : katana).supportsEnchantment(enchant), "weapon mismatch for " + key);
            helper.assertTrue(enchant.value().getWeight() == 2 && enchant.value().getAnvilCost() == 4,
                "wrong rarity or anvil cost for " + key);
            for (int level = 1; level <= 3; level++) {
                int cost = 10 + (level - 1) * 8;
                int expected = level;
                helper.assertTrue(enchant.value().getMaxCost(level) == cost + 20, "wrong max cost " + key);
                var offers = EnchantmentHelper.getAvailableEnchantmentResults(cost, weapon, pool.stream());
                helper.assertTrue(offers.stream().anyMatch(e -> e.enchantment.is(key) && e.level == expected),
                    "enchanting table lacks " + key + " at level " + level);
            }
        }
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void bladeEffectsMatchAllFourLevels(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var katana = item("dragonmaid:silver_katana");
        var sword = item("dragonmaid:silver_jian");
        int base = LongswordParry.windowTicks(sword);
        float[] speed = {0.4F, 0.6F, 0.9F, 1.2F};
        float[] counter = {0, 0.125F, 0.25F, 0.35F};
        float[] deflect = {0, 0.15F, 0.30F, 0.50F};
        for (int i = 0; i <= 3; i++) {
            if (i > 0) {
                katana.enchant(registry.getHolderOrThrow(BladeEnchantments.windstep()), i);
                katana.enchant(registry.getHolderOrThrow(BladeEnchantments.quickDraw()), i);
                sword.enchant(registry.getHolderOrThrow(BladeEnchantments.steadyGuard()), i);
                sword.enchant(registry.getHolderOrThrow(BladeEnchantments.secondChance()), i);
                sword.enchant(registry.getHolderOrThrow(BladeEnchantments.deflection()), i);
            }
            helper.assertTrue(BladeEnchantments.chargeStageTicks(katana) == 20 - 4 * i, "quick draw " + i);
            helper.assertTrue(BladeEnchantments.chargeMovement(katana) == speed[i], "windstep " + i);
            helper.assertTrue(BladeEnchantments.counterChance(sword) == counter[i], "second chance " + i);
            helper.assertTrue(LongswordParry.windowTicks(sword) == base + 5 * i, "steady guard " + i);
            helper.assertTrue(BladeEnchantments.deflectionChance(sword) == deflect[i], "deflection " + i);
        }
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void bladeMotionKeepsStartTick(GameTestHelper helper) {
        var dragon = IafEntities.ICE_DRAGON.get().create(helper.getLevel());
        var state = DragonForms.state(dragon);
        state.dragonmaid$setBladeMotion(BladeMotion.KATANA_RELEASE, 0x1FFFFF);
        helper.assertTrue(state.dragonmaid$getMeleeMotion() == 0x1FFFFF, "lost high bits of action");
        BladeMotion.begin(dragon, BladeMotion.LONG_GUARD);
        helper.assertTrue(BladeMotion.isGuard(dragon) && BladeMotion.age(dragon) == 0, "wrong guard start");
        helper.assertTrue(BladeMotion.frame(dragon, 0).clip().endsWith("longsword_enter"), "skipped first frame");
        state.dragonmaid$setBladeMotion(BladeMotion.KATANA_RELEASE, (int) helper.getLevel().getGameTime() - 19);
        helper.assertTrue(BladeMotion.frame(dragon, 0).clip().endsWith("katana_recover"), "missing recovery");
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void dragonBloodKeepsCustomDataAndUsesNewBaseStats(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipe = (DragonBloodBladeRecipe) level.getRecipeManager()
            .byKey(ResourceLocation.parse("dragonmaid:dragonbone_katana_fire")).orElseThrow().value();
        var blade = item("dragonmaid:dragonbone_katana");
        blade.set(DataComponents.CUSTOM_NAME, Component.literal("GameTest"));
        blade.setDamageValue(7);
        blade.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
            .getHolderOrThrow(BladeEnchantments.windstep()), 2);
        var grid = CraftingInput.of(2, 1, List.of(blade, item("iceandfire:fire_dragon_blood")));
        helper.assertTrue(recipe.matches(grid, level), "dragon blood ingredients rejected");
        var result = recipe.assemble(grid, level.registryAccess());
        var expected = item("dragonmaid:dragonbone_katana_fire");
        helper.assertTrue(result.is(expected.getItem()) && result.getCount() == 1, "wrong result");
        helper.assertTrue(result.getDamageValue() == 7 && result.getHoverName().getString().equals("GameTest")
            && BladeEnchantments.chargeMovement(result) == 0.9F, "lost blade data");
        helper.assertTrue(result.getMaxDamage() == expected.getMaxDamage()
            && result.get(DataComponents.ATTRIBUTE_MODIFIERS).equals(expected.get(DataComponents.ATTRIBUTE_MODIFIERS)),
            "old material stats leaked into upgraded blade");
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void vanillaBonusesApplyToCustomAttacks(GameTestHelper helper) {
        var level = helper.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var sword = item("dragonmaid:silver_jian");
        sword.enchant(registry.getHolderOrThrow(Enchantments.SHARPNESS), 3);
        var trident = new ItemStack(Items.TRIDENT);
        trident.enchant(registry.getHolderOrThrow(Enchantments.IMPALING), 2);
        var cow = EntityType.COW.create(level);
        helper.assertTrue(BladeCompat.damageBonus(sword, cow) == 2, "sharpness III");
        helper.assertTrue(BladeCompat.damageBonus(trident, cow) == 0, "impaling affected cow");
        helper.assertTrue(BladeCompat.damageBonus(trident, EntityType.SQUID.create(level)) == 5, "impaling II");
        helper.succeed();
    }
}
