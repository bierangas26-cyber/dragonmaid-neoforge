package com.example.dragonmaid.item;

import com.example.dragonmaid.recall.RecallContent;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "dragonmaid");
   public static final RegistryObject<Item> TEST_EXECUTION_BLADE = ITEMS.register("test_execution_blade", TestExecutionBladeItem::new);
   public static final RegistryObject<Item> KAISHAKU_BLADE = ITEMS.register("kaishaku_blade", KaishakuBladeItem::new);
   public static final RegistryObject<PetrificationRemedyItem> PETRIFICATION_REMEDY = ITEMS.register("petrification_remedy", PetrificationRemedyItem::new);
   public static final RegistryObject<TrinityDragonGemItem> TRINITY_DRAGON_GEM = ITEMS.register("trinity_dragon_gem", TrinityDragonGemItem::new);
   public static final RegistryObject<ReinforcedDragonHornItem> REINFORCED_DRAGON_HORN = ITEMS.register("reinforced_dragon_horn", ReinforcedDragonHornItem::new);
   public static final RegistryObject<DragonMirrorItem> DRAGON_MIRROR = ITEMS.register("dragon_mirror", DragonMirrorItem::new);
   public static final RegistryObject<GuardianTagItem> GUARDIAN_TAG = ITEMS.register("guardian_tag", GuardianTagItem::new);
   public static final RegistryObject<DragonBreathEmblemItem> DRAGON_BREATH_EMBLEM = ITEMS.register("dragon_breath_emblem", DragonBreathEmblemItem::new);
   public static final RegistryObject<SpeciesBreathAccessoryItem> LIGHTNING_DISCHARGE_DEVICE = ITEMS.register("lightning_discharge_device", () -> new SpeciesBreathAccessoryItem(SpeciesBreathAccessoryItem.Species.LIGHTNING, "lightning_discharge_device"));
   public static final RegistryObject<SpeciesBreathAccessoryItem> STEAMING_DRINK = ITEMS.register("steaming_drink", () -> new SpeciesBreathAccessoryItem(SpeciesBreathAccessoryItem.Species.FIRE, "steaming_drink"));
   public static final RegistryObject<SpeciesBreathAccessoryItem> ICY_DRINK = ITEMS.register("icy_drink", () -> new SpeciesBreathAccessoryItem(SpeciesBreathAccessoryItem.Species.ICE, "icy_drink"));
   public static final RegistryObject<UltimateDragonBreathDeviceItem> ULTIMATE_DRAGON_BREATH_DEVICE = ITEMS.register("ultimate_dragon_breath_device", UltimateDragonBreathDeviceItem::new);
   public static final RegistryObject<SustainingAccessoryItem> WARDING_EMBLEM = ITEMS.register("warding_emblem", () -> new SustainingAccessoryItem(true, false));
   public static final RegistryObject<SustainingAccessoryItem> NATURAL_DRAGON_HEART_NECKLACE = ITEMS.register("natural_dragon_heart_necklace", () -> new SustainingAccessoryItem(false, true));
   public static final RegistryObject<SustainingAccessoryItem> DRAGON_HEART_EMBLEM_NECKLACE = ITEMS.register("dragon_heart_emblem_necklace", () -> new SustainingAccessoryItem(true, true));
   public static final RegistryObject<ServiceDragonArmorItem.Dyeable> SERVICE_DRAGON_ARMOR_HEAD = ITEMS.register("service_dragon_armor_head", () -> new ServiceDragonArmorItem.Dyeable(0));
   public static final RegistryObject<ServiceDragonArmorItem.Dyeable> SERVICE_DRAGON_ARMOR_NECK = ITEMS.register("service_dragon_armor_neck", () -> new ServiceDragonArmorItem.Dyeable(1));
   public static final RegistryObject<ServiceDragonArmorItem.Dyeable> SERVICE_DRAGON_ARMOR_BODY = ITEMS.register("service_dragon_armor_body", () -> new ServiceDragonArmorItem.Dyeable(2));
   public static final RegistryObject<ServiceDragonArmorItem.Dyeable> SERVICE_DRAGON_ARMOR_TAIL = ITEMS.register("service_dragon_armor_tail", () -> new ServiceDragonArmorItem.Dyeable(3));
   private static final List<RegistryObject<ServiceDragonArmorItem>> KIMONO_ARMOR = registerDragonAttire("kimono", ServiceDragonArmorItem.Style.KIMONO);
   private static final List<RegistryObject<ServiceDragonArmorItem>> XIA_ARMOR = registerDragonAttire("xia", ServiceDragonArmorItem.Style.XIA);
   private static final List<RegistryObject<ServiceDragonArmorItem>> VIKING_ARMOR = registerDragonAttire("viking", ServiceDragonArmorItem.Style.VIKING);
   public static final RegistryObject<Item> ICON_NEW_JOURNEY = ITEMS.register("icon_new_journey", () -> new Item(new Item.Properties()));
   public static final RegistryObject<Item> ICON_CLOSER_COMPANION = ITEMS.register("icon_closer_companion", () -> new Item(new Item.Properties()));
   public static final RegistryObject<Item> ICON_MAID_FOR_HUNTING = ITEMS.register("icon_maid_for_hunting", () -> new Item(new Item.Properties()));
   public static final RegistryObject<Item> ICON_TRINITY_OF_DRAGONS = ITEMS.register("icon_trinity_of_dragons", () -> new Item((new Item.Properties()).rarity(Rarity.EPIC)));
   public static final RegistryObject<Item> DRAGON_MAID_GUIDE = ITEMS.register("dragon_maid_guide", () -> new DragonMaidGuideItem((new Item.Properties()).stacksTo(1)));
   public static final RegistryObject<SustainingAccessoryItem> GUARDIAN_PENDANT = ITEMS.register("guardian_pendant", () -> new SustainingAccessoryItem(true, false, true));
   public static final RegistryObject<Item> DRAGON_RECALL_ALTAR = RecallContent.item();
   public static final RegistryObject<CombatAccessoryItem> MAJESTY_EYE_PENDANT = ITEMS.register("majesty_eye_pendant", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.MAJESTY));
   public static final RegistryObject<CombatAccessoryItem> THORNFEATHER_CHARM = ITEMS.register("thornfeather_charm", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.THORNFEATHER));
   public static final RegistryObject<CombatAccessoryItem> VENOMFANG_PENDANT = ITEMS.register("venomfang_pendant", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.VENOMFANG));
   public static final RegistryObject<CombatAccessoryItem> FROSTY_TAIL_FIN = ITEMS.register("frosty_tail_fin", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.FROSTY_TAIL));
   public static final RegistryObject<CombatAccessoryItem> WILD_PENDANT = ITEMS.register("wild_pendant", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.WILD));
   public static final RegistryObject<CombatAccessoryItem> RENDING_CLAW = ITEMS.register("rending_claw", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.RENDING));
   public static final RegistryObject<CombatAccessoryItem> GUARDIAN_THORNFEATHER_EMBLEM = ITEMS.register("guardian_thornfeather_emblem", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.GUARDIAN_THORNFEATHER));
   public static final RegistryObject<CombatAccessoryItem> HUNTER_KING_PENDANT = ITEMS.register("hunter_king_pendant", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.HUNTER_KING));
   public static final RegistryObject<CombatAccessoryItem> WING_GUARD_LEGEND = ITEMS.register("wing_guard_legend", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.WING_GUARD));
   public static final RegistryObject<CombatAccessoryItem> MINIATURE_CHARM = ITEMS.register("miniaturization_charm", () -> new CombatAccessoryItem(CombatAccessoryItem.Kind.MINI));
   private static final List<ModItems.BladePair> CREATIVE_BLADES;
   private static final List<RegistryObject<ServiceDragonArmorItem>> FROSTSILVER_ARMOR;
   public static final RegistryObject<AncestralBoneSealItem> ANCESTRAL_BONE_SEAL;
   public static final RegistryObject<LivingMemorySealItem> LIVING_MEMORY_SEAL;
   public static final RegistryObject<OldWorldEnderSealItem> OLD_WORLD_ENDER_SEAL;
   public static final RegistryObject<BuckthornDragonMealItem> BUCKTHORN_DRAGON_MEAL;

   public ModItems() {
   }

   public static List<ServiceDragonArmorItem.Dyeable> dyeableServiceArmor() {
      return List.of((ServiceDragonArmorItem.Dyeable)SERVICE_DRAGON_ARMOR_HEAD.get(), (ServiceDragonArmorItem.Dyeable)SERVICE_DRAGON_ARMOR_NECK.get(), (ServiceDragonArmorItem.Dyeable)SERVICE_DRAGON_ARMOR_BODY.get(), (ServiceDragonArmorItem.Dyeable)SERVICE_DRAGON_ARMOR_TAIL.get());
   }

   private static List<RegistryObject<ServiceDragonArmorItem>> registerDragonAttire(String set, ServiceDragonArmorItem.Style style) {
      return List.of(ITEMS.register(set + "_dragon_armor_head", () -> new ServiceDragonArmorItem(style, 0)), ITEMS.register(set + "_dragon_armor_neck", () -> new ServiceDragonArmorItem(style, 1)), ITEMS.register(set + "_dragon_armor_body", () -> new ServiceDragonArmorItem(style, 2)), ITEMS.register(set + "_dragon_armor_tail", () -> new ServiceDragonArmorItem(style, 3)));
   }

   public static void addDragonAttireToTab(CreativeModeTab.Output output) {
      KIMONO_ARMOR.forEach((item) -> output.accept((ItemLike)item.get()));
      XIA_ARMOR.forEach((item) -> output.accept((ItemLike)item.get()));
      VIKING_ARMOR.forEach((item) -> output.accept((ItemLike)item.get()));
      FROSTSILVER_ARMOR.forEach((item) -> output.accept((ItemLike)item.get()));
   }

   private static ModItems.BladePair blades(String material, Supplier<Tier> tier, float guardReduction, boolean silver) {
      return new ModItems.BladePair(ITEMS.register(material + "_jian", () -> new CompanionBladeItem((Tier)tier.get(), true, guardReduction, silver)), ITEMS.register(material + "_katana", () -> new CompanionBladeItem((Tier)tier.get(), false, 0.0F, silver)));
   }

   private static ModItems.BladePair bloodBlades(String element, Supplier<Tier> tier, Supplier<Item> originalSword) {
      return new ModItems.BladePair(ITEMS.register("dragonbone_jian_" + element, () -> new DragonBloodBladeItem((Tier)tier.get(), true, originalSword)), ITEMS.register("dragonbone_katana_" + element, () -> new DragonBloodBladeItem((Tier)tier.get(), false, originalSword)));
   }

   private static ModItems.BladePair dragonsteelBlades(String element, Supplier<Item> originalSword) {
      return new ModItems.BladePair(ITEMS.register("dragonsteel_" + element + "_jian", () -> new DragonsteelBladeItem(true, (SwordItem)originalSword.get())), ITEMS.register("dragonsteel_" + element + "_katana", () -> new DragonsteelBladeItem(false, (SwordItem)originalSword.get())));
   }

   public static void addBladesToTab(CreativeModeTab.Output output) {
      for(ModItems.BladePair blades : CREATIVE_BLADES) {
         output.accept((ItemLike)blades.longsword().get());
      }

      for(ModItems.BladePair blades : CREATIVE_BLADES) {
         output.accept((ItemLike)blades.katana().get());
      }

   }

   public static void register(IEventBus eventBus) {
      ITEMS.register(eventBus);
   }

   static {
      ModItems.BladePair wooden = blades("wooden", () -> Tiers.WOOD, 0.25F, false);
      ModItems.BladePair stone = blades("stone", () -> Tiers.STONE, 0.3F, false);
      ModItems.BladePair copper = blades("copper", () -> IafItems.COPPER_TOOL_MATERIAL, 0.3F, false);
      ModItems.BladePair iron = blades("iron", () -> Tiers.IRON, 0.4F, false);
      ModItems.BladePair golden = blades("golden", () -> Tiers.GOLD, 0.25F, false);
      ModItems.BladePair diamond = blades("diamond", () -> Tiers.DIAMOND, 0.5F, false);
      ModItems.BladePair netherite = blades("netherite", () -> Tiers.NETHERITE, 0.6F, false);
      ModItems.BladePair dragonbone = blades("dragonbone", () -> IafItems.DRAGONBONE_TOOL_MATERIAL, 0.6F, false);
      ModItems.BladePair silver = blades("silver", () -> Tiers.STONE, 0.3F, true);
      ModItems.BladePair fire = bloodBlades("fire", () -> IafItems.FIRE_DRAGONBONE_TOOL_MATERIAL, () -> IafItems.DRAGONBONE_SWORD_FIRE.get());
      ModItems.BladePair ice = bloodBlades("ice", () -> IafItems.ICE_DRAGONBONE_TOOL_MATERIAL, () -> IafItems.DRAGONBONE_SWORD_ICE.get());
      ModItems.BladePair lightning = bloodBlades("lightning", () -> IafItems.LIGHTNING_DRAGONBONE_TOOL_MATERIAL, () -> IafItems.DRAGONBONE_SWORD_LIGHTNING.get());
      ModItems.BladePair fireSteel = dragonsteelBlades("fire", () -> IafItems.DRAGONSTEEL_FIRE_SWORD.get());
      ModItems.BladePair iceSteel = dragonsteelBlades("ice", () -> IafItems.DRAGONSTEEL_ICE_SWORD.get());
      ModItems.BladePair lightningSteel = dragonsteelBlades("lightning", () -> IafItems.DRAGONSTEEL_LIGHTNING_SWORD.get());
      CREATIVE_BLADES = List.of(wooden, stone, copper, silver, iron, golden, diamond, netherite, dragonbone, fire, ice, lightning, fireSteel, iceSteel, lightningSteel);
      FROSTSILVER_ARMOR = registerDragonAttire("frostsilver", ServiceDragonArmorItem.Style.FROSTSILVER);
      ANCESTRAL_BONE_SEAL = ITEMS.register("ancestral_bone_seal", AncestralBoneSealItem::new);
      LIVING_MEMORY_SEAL = ITEMS.register("living_bone_seal", LivingMemorySealItem::new);
      OLD_WORLD_ENDER_SEAL = ITEMS.register("old_world_ender_seal", OldWorldEnderSealItem::new);
      BUCKTHORN_DRAGON_MEAL = ITEMS.register("wild_dragon_trial_bait", BuckthornDragonMealItem::new);
   }

   private static record BladePair(RegistryObject<Item> longsword, RegistryObject<Item> katana) {
   }
}
