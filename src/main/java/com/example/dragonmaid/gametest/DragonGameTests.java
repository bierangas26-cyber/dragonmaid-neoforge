package com.example.dragonmaid.gametest;

import com.example.dragonmaid.starter.StarterDeliveryGameTests;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "dragonmaid")
public final class DragonGameTests {
    private record Test(String name, int timeout, Consumer<GameTestHelper> run) {
        Identifier id() {
            return Identifier.fromNamespaceAndPath("dragonmaid", name);
        }
    }

    private static final List<Test> TESTS = List.of(
        new Test("accessory_menu_slot_ranges", 100, AccessoryGameTests::accessoryMenuSlotRanges),
        new Test("feed_wild_dragon_by_hand", 100, PartnerGameTests::feedWildDragonByHand),
        new Test("combat_lists_validate_menu_and_targets", 100, PartnerGameTests::combatListsValidateMenuAndTargets),
        new Test("affinity_tracks_meals_damage_and_thresholds", 100, PartnerGameTests::affinityTracksMealsDamageAndThresholds),
        new Test("wardrobe_persists_starter_and_entity", 100, PartnerGameTests::wardrobePersistsStarterAndEntity),
        new Test("seal_reads_dragon_skull_and_keeps_imprints", 100, PartnerGameTests::sealReadsDragonSkullAndKeepsImprints),
        new Test("wild_dragon_bait_has_single_consumer", 100, PartnerGameTests::wildDragonBaitHasSingleConsumer),
        new Test("warding_emblem_raises_armor", 200, AccessoryGameTests::wardingEmblemRaisesArmor),
        new Test("altar_opens_recall_menu", 200, AltarInteractionGameTests::altarOpensRecallMenu),
        new Test("bag_auto_feeds_hungry_dragon", 200, BackpackGameTests::bagAutoFeedsHungryDragon),
        new Test("pickup_mode_cycle_and_filtering", 200, BackpackGameTests::pickupModeCycleAndFiltering),
        new Test("knowledge_gates_bag_slots", 200, BackpackGameTests::knowledgeGatesBagSlots),
        new Test("enchanting_table_offers_only_matching_blades", 100, BladeGameTests::enchantingTableOffersOnlyMatchingBlades),
        new Test("blade_effects_match_all_four_levels", 100, BladeGameTests::bladeEffectsMatchAllFourLevels),
        new Test("blade_motion_keeps_start_tick", 100, BladeGameTests::bladeMotionKeepsStartTick),
        new Test("dragon_blood_keeps_custom_data_and_uses_new_base_stats", 100, BladeGameTests::dragonBloodKeepsCustomDataAndUsesNewBaseStats),
        new Test("vanilla_bonuses_apply_to_custom_attacks", 100, BladeGameTests::vanillaBonusesApplyToCustomAttacks),
        new Test("hand_sync_handles_empty_slots", 100, CompanionGameTests::handSyncHandlesEmptySlots),
        new Test("trinity_gem_keeps_mode_and_rebinds_after_death", 100, CompanionGameTests::trinityGemKeepsModeAndRebindsAfterDeath),
        new Test("starter_settings_create_all_variants", 100, CompanionGameTests::starterSettingsCreateAllVariants),
        new Test("seal_upgrade_and_dyeable_armor", 100, DataLoadGameTests::sealUpgradeAndDyeableArmor),
        new Test("recipes_loaded", 100, DataLoadGameTests::recipesLoaded),
        new Test("root_advancement_loaded", 100, DataLoadGameTests::rootAdvancementLoaded),
        new Test("mercy_killing_tag_loaded", 100, DataLoadGameTests::mercyKillingTagLoaded),
        new Test("humanoid_ice_dragon_swims_and_dives", 200, HumanoidWaterGameTests::humanoidIceDragonSwimsAndDives),
        new Test("dry_humanoid_falls_back_to_vanilla_travel", 200, HumanoidWaterGameTests::dryHumanoidFallsBackToVanillaTravel),
        new Test("enchanted_book_yields_learning_experience", 100, KnowledgeUpgradeGameTests::enchantedBookYieldsLearningExperience),
        new Test("faerie_wish_toggles_miniature", 200, MiniatureGameTests::faerieWishTogglesMiniature),
        new Test("statue_round_trip_keeps_dragon", 300, PetrificationGameTests::statueRoundTripKeepsDragon),
        new Test("saved_snapshot_keeps_recall_token", 100, PetrificationGameTests::savedSnapshotKeepsRecallToken),
        new Test("capture_and_release_keeps_uuid", 300, RecallHornGameTests::captureAndReleaseKeepsUuid),
        new Test("guide_granted_only_on_first_login", 100, StarterDeliveryGameTests::guideGrantedOnlyOnFirstLogin),
        new Test("starter_horn_releases_once_for_owner", 100, StarterDeliveryGameTests::starterHornReleasesOnceForOwner)
    );

    @SubscribeEvent
    public static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> {
            for (Test test : TESTS) {
                registry.register(test.id(), test.run());
            }
        });
    }

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Identifier.parse("dragonmaid:empty"));
        var template = Identifier.fromNamespaceAndPath("dragonmaid", GameTestSupport.TEMPLATE);
        for (Test test : TESTS) {
            var data = new TestData<>(environment, template, test.timeout(), 0, true);
            var function = ResourceKey.create(Registries.TEST_FUNCTION, test.id());
            event.registerTest(test.id(), new FunctionGameTestInstance(function, data));
        }
    }
}
