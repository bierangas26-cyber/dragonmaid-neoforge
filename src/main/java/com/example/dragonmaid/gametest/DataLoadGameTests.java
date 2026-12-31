package com.example.dragonmaid.gametest;

import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.recipe.ModRecipes;
import com.example.dragonmaid.recipe.LivingMemorySealRecipe;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.DyeRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Datapack content must survive a real server start: every shipped recipe has to deserialise with
 * the mod's own serialisers, the root advancement has to exist and the mercy-killing tag has to
 * resolve to the two execution blades.
 */
public final class DataLoadGameTests {
    private DataLoadGameTests() {
    }

    public static void sealUpgradeAndDyeableArmor(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipe = (LivingMemorySealRecipe) level.recipeAccess()
            .byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("dragonmaid:living_bone_seal"))).orElseThrow().value();
        var seal = new ItemStack(ModItems.ANCESTRAL_BONE_SEAL.get());
        var name = Component.literal("Keepsake");
        seal.set(DataComponents.CUSTOM_NAME, name);
        var grid = new ArrayList<ItemStack>();
        for (String id : List.of("amphithere_feather", "hippogryph_talon", "stymphalian_bird_feather",
                "cyclops_eye", "seal", "cockatrice_eye", "troll_tusk", "hydra_fang", "sea_serpent_fang")) {
            grid.add(id.equals("seal") ? seal : new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath("iceandfire", id))));
        }
        var sealInput = CraftingInput.of(3, 3, grid);
        helper.assertTrue(recipe.matches(sealInput, level), "seal ingredients did not match");
        var result = recipe.assemble(sealInput);
        helper.assertTrue(result.is(ModItems.LIVING_MEMORY_SEAL.get()) && name.equals(result.get(DataComponents.CUSTOM_NAME)),
            "seal upgrade lost components");
        helper.assertTrue(seal.is(ModItems.ANCESTRAL_BONE_SEAL.get()), "craft edited input");
        for (var armor : ModItems.dyeableServiceArmor()) {
            var dyeKey = BuiltInRegistries.ITEM.getKey(armor).withSuffix("_dyed");
            var dye = (DyeRecipe) level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, dyeKey))
                .orElseThrow().value();
            var input = CraftingInput.of(2, 1, List.of(new ItemStack(armor), new ItemStack(Items.BLUE_DYE)));
            helper.assertTrue(dye.matches(input, level) && dye.assemble(input).has(DataComponents.DYED_COLOR),
                "dye recipe failed for " + armor);
        }
        helper.succeed();
    }

    public static void recipesLoaded(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().recipeAccess();
        List<String> missing = new ArrayList<>();
        var resources = helper.getLevel().getServer().getResourceManager()
            .listResources("recipe", id -> id.getNamespace().equals("dragonmaid") && id.getPath().endsWith(".json"));
        helper.assertTrue(resources.size() >= 87, "expected at least 87 dragonmaid recipes, found " + resources.size());
        for (Identifier file : resources.keySet()) {
            String name = file.getPath().substring("recipe/".length(), file.getPath().length() - ".json".length());
            if (manager.byKey(ResourceKey.create(Registries.RECIPE, file.withPath(name))).isEmpty()) {
                missing.add(name);
            }
        }

        helper.assertTrue(missing.isEmpty(), "missing dragonmaid recipes: " + missing);

        RecipeHolder<?> kaishaku = manager.byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("dragonmaid", "kaishaku_blade"))).orElseThrow();
        helper.assertTrue(
            kaishaku.value().getSerializer() == ModRecipes.KAISHAKU_BLADE.get(),
            "dragonmaid:kaishaku_blade used serializer " + kaishaku.value().getSerializer()
        );
        RecipeHolder<?> horn = manager.byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("dragonmaid", "reinforced_dragon_horn"))).orElseThrow();
        helper.assertTrue(
            horn.value().getSerializer() == ModRecipes.REINFORCED_DRAGON_HORN.get(),
            "dragonmaid:reinforced_dragon_horn used serializer " + horn.value().getSerializer()
        );
        helper.succeed();
    }

    public static void rootAdvancementLoaded(GameTestHelper helper) {
        Identifier root = Identifier.fromNamespaceAndPath("dragonmaid", "root");
        helper.assertTrue(
            helper.getLevel().getServer().getAdvancements().get(root) != null,
            "advancement dragonmaid:root is not loaded"
        );
        for (String name : List.of("closer_companion", "maid_for_hunting", "trinity_of_dragons")) {
            Identifier id = Identifier.fromNamespaceAndPath("dragonmaid", name);
            helper.assertTrue(
                helper.getLevel().getServer().getAdvancements().get(id) != null,
                "advancement " + id + " is not loaded"
            );
        }
        helper.succeed();
    }

    public static void mercyKillingTagLoaded(GameTestHelper helper) {
        TagKey<Item> key = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("dragonmaid", "mercy_killing_tools"));
        var registry = helper.getLevel().registryAccess().lookup(Registries.ITEM).orElseThrow();
        var tag = registry.get(key).orElse(null);
        helper.assertTrue(tag != null, "item tag dragonmaid:mercy_killing_tools is not loaded");

        List<Item> contents = tag.stream().map(Holder::value).collect(Collectors.toList());
        helper.assertTrue(
            contents.contains(ModItems.KAISHAKU_BLADE.get()),
            "mercy_killing_tools is missing dragonmaid:kaishaku_blade, contents=" + contents
        );
        helper.assertTrue(
            contents.contains(ModItems.TEST_EXECUTION_BLADE.get()),
            "mercy_killing_tools is missing dragonmaid:test_execution_blade, contents=" + contents
        );
        helper.succeed();
    }
}
