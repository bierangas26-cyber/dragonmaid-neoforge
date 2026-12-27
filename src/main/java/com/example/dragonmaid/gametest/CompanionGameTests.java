package com.example.dragonmaid.gametest;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.network.DragonHandsMessage;
import com.iafenvoy.iceandfire.registry.IafEntities;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Items;
import com.example.dragonmaid.item.GemBindingDeaths;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.TrinityDragonGemItem;
import com.example.dragonmaid.starter.StarterSettings;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.world.DragonSummoning;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("dragonmaid")
@PrefixGameTestTemplate(false)
public final class CompanionGameTests {
    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void handSyncHandlesEmptySlots(GameTestHelper helper) {
        var level = helper.getLevel();
        var dragon = IafEntities.ICE_DRAGON.get().create(level);
        DragonForms.state(dragon).dragonmaid$setKnowledgeLevel(3);
        var hands = DragonHands.inventory(dragon);
        for (int mask = 0; mask < 4; mask++) {
            boolean main = (mask & 1) != 0;
            boolean off = (mask & 2) != 0;
            hands.setItem(0, main ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
            hands.setItem(1, off ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                DragonHandsMessage.encode(DragonHandsMessage.of(dragon), buffer);
                var decoded = DragonHandsMessage.decode(buffer);
                var weapon = decoded.mainStack(level.registryAccess());
                var shield = decoded.offStack(level.registryAccess());
                helper.assertTrue(main ? weapon.is(Items.IRON_SWORD) : weapon.isEmpty(), "main hand mask " + mask);
                helper.assertTrue(off ? shield.is(Items.SHIELD) : shield.isEmpty(), "off hand mask " + mask);
                helper.assertTrue(!buffer.isReadable(), "extra hand packet data");
            } finally {
                buffer.release();
            }
        }
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void trinityGemKeepsModeAndRebindsAfterDeath(GameTestHelper helper) {
        var player = GameTestSupport.mockPlayer(helper);
        DragonBaseEntity first = null;
        DragonBaseEntity second = null;
        try {
            first = GameTestSupport.spawnTamedDragon(helper, player, GameTestSupport.CENTRE);
            second = GameTestSupport.spawnTamedDragon(helper, player, GameTestSupport.CENTRE);
            var gem = new ItemStack(ModItems.TRINITY_DRAGON_GEM.get());
            TrinityDragonGemItem.toggleMode(gem);
            player.setItemInHand(InteractionHand.MAIN_HAND, gem);
            first.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(first.getUUID().equals(DragonSummoning.boundDragon(gem)), "initial binding failed");
            helper.assertTrue(TrinityDragonGemItem.continuous(gem), "binding erased mode");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            GemBindingDeaths.markDead(first);
            player.setItemInHand(InteractionHand.MAIN_HAND, gem);
            second.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(second.getUUID().equals(DragonSummoning.boundDragon(gem)), "stale binding blocked reuse");
            helper.assertTrue(TrinityDragonGemItem.continuous(gem), "rebinding erased mode");
            helper.succeed();
        } finally {
            GameTestSupport.discard(first);
            GameTestSupport.discard(second);
            GameTestSupport.releasePlayer(helper, player);
        }
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void starterSettingsCreateAllVariants(GameTestHelper helper) {
        var owner = UUID.randomUUID();
        var settings = new StarterSettings();
        settings.enabled = true;
        settings.name = "Frost";
        settings.accessories.set(0, new ItemStack(ModItems.GUARDIAN_PENDANT.get()));
        for (int species = 0; species < 3; species++) {
            for (int color = 0; color < 4; color++) {
                settings.species = species;
                settings.color = color;
                var copy = settings.copy();
                helper.assertTrue(copy.enabled && !copy.accessories.get(0).isEmpty(), "settings lost accessory");
                var dragon = copy.create(helper.getLevel(), owner);
                var state = DragonForms.state(dragon);
                helper.assertTrue(owner.equals(dragon.getOwnerUUID()) && dragon.isTame(), "starter missing owner");
                helper.assertTrue(state.dragonmaid$isHumanoid() && state.dragonmaid$getKnowledgeLevel() == 1,
                    "starter form or knowledge mismatch");
                helper.assertTrue(dragon.getAgeInDays() == 75 && dragon.getName().getString().equals("Frost"),
                    "starter age or name mismatch");
                helper.assertTrue(copy.createEgg().is(DragonColor.getById(dragon.getVariant()).getEggItem()),
                    "starter and egg disagree for " + species + "/" + color + ": " + dragon.getVariant());
            }
        }
        helper.succeed();
    }
}
