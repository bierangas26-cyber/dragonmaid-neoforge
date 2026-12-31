package com.example.dragonmaid.gametest;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.LivingSealImprint;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.CombatLists.Rule;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.data.CompanionBond;
import com.example.dragonmaid.entity.ModEntities;
import com.example.dragonmaid.item.AncestralBoneSealItem;
import com.example.dragonmaid.item.BuckthornDragonMealItem;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.menu.RelationshipMenu;
import com.example.dragonmaid.network.CombatListMessages.Action;
import com.example.dragonmaid.network.CombatListMessages.Edit;
import com.example.dragonmaid.starter.StarterSettings;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.component.DragonSkullComponent;
import com.iafenvoy.iceandfire.registry.IafDataComponents;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("dragonmaid")
@PrefixGameTestTemplate(false)
public final class PartnerGameTests {
    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void combatListsValidateMenuAndTargets(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestSupport.mockPlayer(helper);
        var original = player.containerMenu;
        DragonBaseEntity dragon = null;
        try {
            dragon = GameTestSupport.spawnTamedDragon(helper, player, GameTestSupport.CENTRE);
            UUID id = dragon.getUUID();
            var menu = new RelationshipMenu(17, player.getInventory(), dragon);
            player.containerMenu = menu;
            var cowId = ResourceLocation.parse("minecraft:cow");
            var cow = EntityType.COW.create(level);
            var lists = CombatLists.of(dragon);
            helper.assertTrue(menu.stillValid(player), "owner cannot manage nearby dragon");
            helper.assertTrue(new Edit(18, id, Action.RESTRICT, null, null).applyFor(player) == null
                && new Edit(17, UUID.randomUUID(), Action.RESTRICT, null, null).applyFor(player) == null
                && !lists.exclusive(), "stale combat menu changed restrictions");
            helper.assertTrue(new Edit(17, id, Action.SET, ResourceLocation.parse("minecraft:player"), Rule.ATTACK)
                .applyFor(player) == null && !CombatLists.selectable(ModEntities.BUCKTHORN_BAIT.get()),
                "protected entity type was selectable");
            helper.assertTrue(new Edit(17, id, Action.RESTRICT, null, null).applyFor(player) == lists
                && lists.exclusive() && CombatLists.rejects(dragon, cow), "exclusive list ignored");
            helper.assertTrue(new Edit(17, id, Action.SET, cowId, Rule.ATTACK).applyFor(player) == lists
                && HumanoidTargetGoal.isEnemy(dragon, cow), "explicit attack rule ignored");
            dragon.setTarget(cow);
            new Edit(17, id, Action.SET, cowId, Rule.NEVER).applyFor(player);
            helper.assertTrue(dragon.getTarget() == null && CombatLists.protectedFrom(dragon, cow),
                "protected target was retained");
            var snapshot = dragon.saveWithoutId(new CompoundTag());
            var copy = IafEntities.ICE_DRAGON.get().create(level);
            copy.load(snapshot);
            helper.assertTrue(CombatLists.of(copy).exclusive() && CombatLists.of(copy).rule(cow) == Rule.NEVER,
                "entity save lost combat rules");
            new Edit(17, id, Action.SET, cowId, Rule.DEFAULT).applyFor(player);
            helper.assertTrue(lists.entries().isEmpty(), "reset left stale combat rules");
            helper.succeed();
        } finally {
            player.containerMenu = original;
            GameTestSupport.discard(dragon);
            GameTestSupport.releasePlayer(helper, player);
        }
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void affinityTracksMealsDamageAndThresholds(GameTestHelper helper) {
        var level = helper.getLevel();
        UUID owner = UUID.randomUUID();
        var dragon = new StarterSettings().create(level, owner);
        dragon.setHunger(30);
        var meal = CompanionAffinity.Meal.meat(dragon);
        dragon.setHunger(59);
        meal.finish(dragon);
        helper.assertTrue(CompanionAffinity.value(dragon) == 102.0, "meal did not award two whole hunger points");
        CompanionAffinity.ownerHit(dragon, UUID.randomUUID(), 12, 100, false, true);
        helper.assertTrue(CompanionAffinity.value(dragon) == 102.0, "non-owner damage lowered affinity");
        CompanionAffinity.ownerHit(dragon, owner, 12, 100, false, true);
        helper.assertTrue(CompanionAffinity.value(dragon) == 92.0, "owner injury penalty missing");
        CompanionAffinity.archive(dragon);
        CompanionAffinity.ownerHit(dragon, owner, 12, 100, false, true);
        helper.assertTrue(CompanionAffinity.value(dragon) == 92.0, "archived affinity changed");
        var bond = CompanionBond.restore(60, 0, true, true, 23999);
        helper.assertTrue(bond.tickTogether() == 2 && bond.togetherTicks() == 0, "lost daily affinity gain");
        bond.gain(4);
        helper.assertTrue(bond.deepSleep() && bond.restoresWakeOnHit(1), "wrong sleep recovery threshold");
        bond.gain(1);
        helper.assertTrue(!bond.deepSleep() && bond.slowReturn(), "sleep recovery changed patrol behavior");
        bond.gain(25);
        helper.assertTrue(!bond.slowReturn(), "patrol penalty persisted at 90 affinity");
        bond.gain(200);
        helper.assertTrue(bond.points() == 200, "affinity exceeded cap");
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void wardrobePersistsStarterAndEntity(GameTestHelper helper) {
        var level = helper.getLevel();
        var starter = new StarterSettings();
        starter.species = 1;
        starter.color = 0;
        starter.male = false;
        starter.days = 80;
        var look = Appearance.DEFAULT.with(Appearance.Slot.HAIR, "dragonmaid:hair_miya")
            .with(Appearance.Slot.WING, "dragonmaid:native_short_wings")
            .with(Appearance.Slot.CHEST, "dragonmaid:chest_split_form");
        starter.appearance = look;
        var dragon = starter.copy().create(level, UUID.randomUUID());
        String key = Appearance.key(dragon);
        helper.assertTrue(look.permittedChange(Appearance.DEFAULT, key) && look.resolved(key).equals(look),
            "wardrobe assets unavailable for " + key);
        helper.assertTrue(!look.with(Appearance.Slot.FACE, "dragonmaid:missing_style").permittedChange(Appearance.DEFAULT, key),
            "unknown wardrobe style accepted");
        helper.assertTrue(look.equals(Appearance.of(dragon)), "starter dropped appearance parts");
        var copy = IafEntities.ICE_DRAGON.get().create(level);
        var snapshot = dragon.saveWithoutId(new CompoundTag());
        copy.load(snapshot);
        helper.assertTrue(look.equals(Appearance.of(copy)), "entity save dropped appearance parts");
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            look.write(buffer);
            helper.assertTrue(look.equals(Appearance.read(buffer)) && !buffer.isReadable(), "wardrobe packet round trip failed");
        } finally {
            buffer.release();
        }
        var legacy = new CompoundTag();
        var parts = new CompoundTag();
        parts.putString("outfit", "dragonmaid:outfit_miya");
        legacy.put("Appearance", parts);
        helper.assertTrue(Appearance.load(legacy).id(Appearance.Slot.LEGS).equals("dragonmaid:legs_miya"),
            "old outfits lost leg textures");
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void sealReadsDragonSkullAndKeepsImprints(GameTestHelper helper) {
        var skull = new ItemStack(IafItems.DRAGON_SKULL_FIRE.get());
        skull.set(IafDataComponents.DRAGON_SKULL.get(), new DragonSkullComponent(4, 80));
        int stage = AncestralBoneSealItem.skullStage(skull);
        helper.assertTrue(stage == 4 && AncestralBoneSealItem.skull(skull) == BoneSealBonuses.Skull.FIRE,
            "Ice and Fire skull component not recognized");
        var seal = new ItemStack(ModItems.LIVING_MEMORY_SEAL.get());
        var stat = BoneSealBonuses.Stat.FIRE_BREATH;
        BoneSealBonuses.read(seal).applyUpgrade(seal, BoneSealBonuses.Skull.FIRE, stage);
        helper.assertTrue(BoneSealBonuses.percent(seal, stat) == Math.min(8, stat.cap()), "wrong skull bonus");
        for (var imprint : LivingSealImprint.values()) {
            helper.assertTrue(imprint.unlock(seal) && !imprint.unlock(seal), "duplicate imprint " + imprint);
        }
        var copy = seal.copy();
        helper.assertTrue(LivingSealImprint.unlockedCount(copy) == 8 && LivingSealImprint.appearanceStage(copy) == 3,
            "seal lost imprints on stack copy");
        for (int i = 0; i < 20; ++i) {
            BoneSealBonuses.read(copy).applyUpgrade(copy, BoneSealBonuses.Skull.FIRE, 5);
        }
        helper.assertTrue(BoneSealBonuses.percent(copy, stat) == stat.cap()
            && !BoneSealBonuses.read(copy).canUpgrade(BoneSealBonuses.Skull.FIRE)
            && LivingSealImprint.unlockedCount(copy) == 8, "upgrading broke caps or erased imprints");
        helper.succeed();
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void wildDragonBaitHasSingleConsumer(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestSupport.mockPlayer(helper);
        var bait = ModEntities.BUCKTHORN_BAIT.get().create(level);
        try {
            var first = IafEntities.ICE_DRAGON.get().create(level);
            var second = IafEntities.FIRE_DRAGON.get().create(level);
            first.setAgeInDays(5);
            first.setHunger(40);
            bait.place(helper.absolutePos(GameTestSupport.CENTRE), player);
            first.setPos(bait.getX(), bait.getY(), bait.getZ());
            helper.assertTrue(BuckthornDragonMealItem.canFeed(player, first), "growing wild dragon rejected bait");
            second.setTame(true, false);
            helper.assertTrue(!BuckthornDragonMealItem.canFeed(player, second), "tamed dragon accepted trial bait");
            second.setTame(false, false);
            helper.assertTrue(bait.claim(second) && !bait.claim(first) && !bait.eat(first), "bait had two consumers");
            bait.release(second);
            helper.assertTrue(bait.claim(first) && bait.eat(first), "released bait could not be eaten");
            helper.assertTrue(bait.isRemoved() && !bait.eat(first) && first.getAgeInDays() == 30
                && first.getHunger() == 60, "bait did not apply exactly one growth and hunger bonus");
            first.setAgeInDays(125);
            helper.assertTrue(!BuckthornDragonMealItem.canFeed(player, first), "fully grown dragon accepted trial bait");
            helper.succeed();
        } finally {
            if (bait != null && !bait.isRemoved()) {
                bait.discard();
            }
            GameTestSupport.releasePlayer(helper, player);
        }
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void feedWildDragonByHand(GameTestHelper helper) {
        var player = GameTestSupport.mockPlayer(helper);
        var dragon = IafEntities.ICE_DRAGON.get().create(helper.getLevel());
        try {
            dragon.setAgeInDays(5);
            dragon.setHunger(40);
            dragon.setPos(player.getX(), player.getY(), player.getZ() + 1);
            var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            player.setItemInHand(hand, new ItemStack(ModItems.BUCKTHORN_DRAGON_MEAL.get()));
            var interaction = dragon.interact(player, hand);
            helper.assertTrue(interaction.consumesAction() && dragon.getAgeInDays() == 30 && !dragon.isTame(),
                "native meal interaction must grow the wild dragon exactly once without taming it");
        } finally {
            GameTestSupport.discard(dragon);
            GameTestSupport.releasePlayer(helper, player);
        }
        helper.succeed();
    }
}
