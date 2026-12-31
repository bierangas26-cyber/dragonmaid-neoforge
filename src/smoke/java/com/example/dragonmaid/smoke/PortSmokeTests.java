package com.example.dragonmaid.smoke;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.LivingSealImprint;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.combat.BladeMotion;
import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.data.CompanionBond;
import com.example.dragonmaid.item.BoneSealAnvil;
import com.example.dragonmaid.item.DragonsteelBladeItem;
import com.iafenvoy.iceandfire.registry.IafItems;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.AnvilUpdateEvent;
import com.example.dragonmaid.combat.LongswordParry;
import com.example.dragonmaid.command.EggIncubation;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.BladeEnchantments;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.TrinityDragonGemItem;
import com.example.dragonmaid.starter.StarterSettings;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.item.ItemDragonEgg;
import com.iafenvoy.iceandfire.item.ItemSummoningCrystal;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Compiled only with -PsmokeTests. Run on a disposable world with the production SRG mappings. */
@Mod.EventBusSubscriber(modid = "dragonmaid")
public final class PortSmokeTests {
    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        var server = event.getServer();
        var level = server.overworld();
        long loaded = server.getRecipeManager().getRecipes().stream()
            .filter(recipe -> recipe.getId().getNamespace().equals("dragonmaid")).count();
        check(loaded == 83, "expected 83 recipes, loaded " + loaded);
        checkBlades();
        checkWardrobe();
        checkSeals(level);
        checkGrowth(level);
        checkCompanions(level);
        checkIncubation(level);
        LogUtils.getLogger().info("DRAGONMAID_SMOKE_PASS recipes={} enchantments=5 variants=12 motion=true crystals=2 eggs=12 wardrobe=72 imprints=8 dragonsteel=6 affinity=true rules=true bait=true", loaded);
    }

    private static void checkWardrobe() {
        int entries = 0;
        for (int species = 0; species < 3; species++) {
            for (boolean male : new boolean[]{true, false}) {
                for (int stage = 3; stage <= 5; stage++) {
                    for (int color = 0; color < 4; color++) {
                        String key = Appearance.key(species, male, stage, color);
                        check(Appearance.target(key) != null, "wardrobe target " + key);
                        var look = Appearance.DEFAULT;
                        for (var slot : Appearance.Slot.values()) {
                            var variants = Appearance.options(slot, key);
                            if (variants.size() > 1) look = look.with(slot, variants.get(1));
                        }
                        check(!look.parts().isEmpty() && look.resolved(key).equals(look), "wardrobe parts " + key);
                        var tag = new CompoundTag();
                        look.save(tag);
                        check(Appearance.load(tag).equals(look), "wardrobe save " + key);
                        var packet = new FriendlyByteBuf(Unpooled.buffer());
                        try {
                            look.write(packet);
                            check(Appearance.read(packet).equals(look) && !packet.isReadable(), "wardrobe sync " + key);
                        } finally {
                            packet.release();
                        }
                        entries++;
                    }
                }
            }
        }
        check(entries == 72, "wardrobe entries");
    }

    private static void checkSeals(ServerLevel level) {
        var owner = FakePlayerFactory.getMinecraft(level);
        var seal = new ItemStack(ModItems.ANCESTRAL_BONE_SEAL.get());
        var skull = new ItemStack(IafItems.DRAGON_SKULL_FIRE.get());
        skull.getOrCreateTag().putInt("Stage", 5);
        var upgrade = new AnvilUpdateEvent(seal, skull, null, 0, owner);
        BoneSealAnvil.update(upgrade);
        check(upgrade.getCost() == 5 && upgrade.getMaterialCost() == 1, "skull anvil cost");
        check(BoneSealBonuses.read(upgrade.getOutput()).percent(BoneSealBonuses.Stat.MELEE) == 5, "fire skull bonus");
        var living = new ItemStack(ModItems.LIVING_MEMORY_SEAL.get());
        int n = 0;
        for (String id : new String[]{"cyclops", "troll", "hydra", "cockatrice", "seaserpent", "hippogryph", "amphithere", "stymphalian"}) {
            var material = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("iceandfire", id + "_skull")));
            var event = new AnvilUpdateEvent(living, material, null, 0, owner);
            BoneSealAnvil.update(event);
            check(event.getCost() == 5 + n && event.getMaterialCost() == 1, "imprint cost " + id);
            living = event.getOutput();
            check(LivingSealImprint.unlockedCount(living) == ++n, "imprint " + id);
            check(!LivingSealImprint.skull(material).unlock(living), "duplicate imprint " + id);
        }
        check(LivingSealImprint.appearanceStage(living) == 3, "living seal stage");
    }

    private static void checkGrowth(ServerLevel level) {
        var owner = FakePlayerFactory.getMinecraft(level);
        var settings = new StarterSettings();
        settings.species = 0;
        settings.knowledge = 3;
        var dragon = settings.create(level, owner.getUUID());
        var state = DragonForms.state(dragon);
        dragon.setRemainingFireTicks(31);
        state.dragonmaid$setNativeBreathTicks(42);
        check(dragon.fireBreathTicks == 42 && state.dragonmaid$getNativeBreathTicks() == 42
            && dragon.getRemainingFireTicks() == 31, "breath counter overwrote ignition");
        check(((KnowledgeSupport.FireRiderAccess)dragon).dragonmaid$hasFireRiderProtection(), "lava protection");
        var zombie = EntityType.ZOMBIE.create(level);
        CombatLists.of(dragon).set(new ResourceLocation("minecraft:zombie"), CombatLists.Rule.NEVER);
        CombatLists.of(dragon).exclusive(true);
        check(CombatLists.protectedFrom(dragon, zombie), "combat protection");
        var appearance = Appearance.random(Appearance.key(dragon), dragon.getRandom());
        Appearance.set(dragon, appearance);
        var restored = settings.create(level, owner.getUUID());
        restored.load(dragon.saveWithoutId(new CompoundTag()));
        check(CombatLists.of(restored).exclusive() && CombatLists.of(restored).rule(zombie) == CombatLists.Rule.NEVER,
            "combat list persistence");
        check(Appearance.of(restored).equals(appearance), "appearance persistence");
        check(CompanionAffinity.value(dragon) == CompanionBond.INITIAL, "starting affinity");
        dragon.setHunger(35);
        level.players().add(owner);
        try {
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IafItems.DRAGON_MEAL.get()));
            int days = dragon.getAgeInDays();
            dragon.mobInteract(owner, InteractionHand.MAIN_HAND);
            check(dragon.getAgeInDays() == days + 1 && CompanionAffinity.value(dragon) > CompanionBond.INITIAL,
                "dragon meal growth and affinity");
            var wild = IafEntities.FIRE_DRAGON.get().create(level);
            wild.setAgeInDays(20);
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUCKTHORN_DRAGON_MEAL.get()));
            wild.mobInteract(owner, InteractionHand.MAIN_HAND);
            check(!wild.isTame() && wild.getAgeInDays() == 45, "wild bait must grow without taming");
        } finally {
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.players().remove(owner);
        }
    }

    private static void checkBlades() {
        for (String element : new String[]{"fire", "ice", "lightning"}) {
            String id = "dragonmaid:dragonsteel_" + element;
            var guard = (DragonsteelBladeItem)ForgeRegistries.ITEMS.getValue(new ResourceLocation(id + "_jian"));
            var draw = (DragonsteelBladeItem)ForgeRegistries.ITEMS.getValue(new ResourceLocation(id + "_katana"));
            check(guard.guardReduction() == 0.8F && guard.getDamage() - draw.getDamage() == 2.0F, id);
            check(SpecialWeapons.isLongsword(new ItemStack(guard)) && SpecialWeapons.isKatana(new ItemStack(draw)), "blade tags " + id);
        }
        var katana = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("dragonmaid:silver_katana")));
        var sword = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("dragonmaid:silver_jian")));
        int base = LongswordParry.windowTicks(sword);
        check(BladeEnchantments.WINDSTEP.get().canEnchant(katana)
            && !BladeEnchantments.WINDSTEP.get().canEnchant(sword), "windstep eligibility");
        check(BladeEnchantments.QUICK_DRAW.get().canEnchant(katana)
            && !BladeEnchantments.QUICK_DRAW.get().canEnchant(sword), "quick draw eligibility");
        check(BladeEnchantments.DEFLECTION.get().canEnchant(sword)
            && !BladeEnchantments.DEFLECTION.get().canEnchant(katana), "deflection eligibility");
        float[] speed = {0.4F, 0.6F, 0.9F, 1.2F};
        float[] counter = {0, 0.125F, 0.25F, 0.35F};
        float[] deflect = {0, 0.15F, 0.30F, 0.50F};
        for (int i = 0; i <= 3; i++) {
            var blade = katana.copy();
            var guard = sword.copy();
            if (i > 0) {
                blade.enchant(BladeEnchantments.WINDSTEP.get(), i);
                blade.enchant(BladeEnchantments.QUICK_DRAW.get(), i);
                guard.enchant(BladeEnchantments.STEADY_GUARD.get(), i);
                guard.enchant(BladeEnchantments.SECOND_CHANCE.get(), i);
                guard.enchant(BladeEnchantments.DEFLECTION.get(), i);
            }
            check(BladeEnchantments.chargeStageTicks(blade) == 20 - 4 * i, "quick draw " + i);
            check(BladeEnchantments.chargeMovement(blade) == speed[i], "windstep " + i);
            check(BladeEnchantments.counterChance(guard) == counter[i], "second chance " + i);
            check(LongswordParry.windowTicks(guard) == base + 5 * i, "steady guard " + i);
            check(BladeEnchantments.deflectionChance(guard) == deflect[i], "deflection " + i);
        }
    }

    private static void checkIncubation(ServerLevel level) {
        var owner = FakePlayerFactory.getMinecraft(level);
        var origin = level.getSharedSpawnPos().above(10);
        owner.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        var source = owner.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        var settings = new StarterSettings();
        var types = new DragonType[]{DragonType.FIRE, DragonType.ICE, DragonType.LIGHTNING};
        for (int species = 0; species < types.length; species++) {
            for (int color = 0; color < 4; color++) {
                settings.species = species;
                settings.color = color;
                var item = (ItemDragonEgg) settings.createEgg().getItem();
                check(item.type.dragonType() == types[species], "egg species");
                var egg = IafEntities.DRAGON_EGG.get().create(level);
                egg.setEggType(item.type);
                egg.setPos(owner.position());
                check(level.addFreshEntity(egg), "spawn egg");
                try {
                    EggIncubation.setNearest(source, 5);
                    check(types[species] != DragonType.ICE, "ice egg must be in ice");
                    check(egg.getDragonAge() == IafCommonConfig.INSTANCE.dragon.eggBornTime.getValue() + 1 - 100,
                        "egg countdown");
                } catch (CommandSyntaxException error) {
                    check(types[species] == DragonType.ICE &&
                        Component.translatable("debug.dragonmaid.error.ice_egg").equals(error.getRawMessage()),
                        "unexpected egg command failure " + error);
                } finally {
                    egg.discard();
                }
            }
        }
    }

    private static void checkCompanions(ServerLevel level) {
        var owner = FakePlayerFactory.getMinecraft(level);
        var settings = new StarterSettings();
        settings.enabled = true;
        settings.name = "Test";
        for (int species = 0; species < 3; species++) {
            for (int color = 0; color < 4; color++) {
                settings.species = species;
                settings.color = color;
                var dragon = settings.copy().create(level, owner.getUUID());
                var state = DragonForms.state(dragon);
                check(owner.getUUID().equals(dragon.getOwnerUUID()) && dragon.isTame(), "starter owner");
                check(state.dragonmaid$isHumanoid() && state.dragonmaid$getKnowledgeLevel() == 1, "starter form");
                check(dragon.getAgeInDays() == 75 && dragon.getName().getString().equals("Test"), "starter age or name");
                check(!settings.createEgg().isEmpty() && dragon.getVariantName(color).equals(dragon.getVariant()),
                    "starter variant " + species + "/" + color);
                BladeMotion.begin(dragon, BladeMotion.LONG_GUARD);
                check(BladeMotion.isGuard(dragon) && BladeMotion.age(dragon) == 0, "guard start");
            }
        }
        // Vanilla isOwnedBy resolves its owner through the level player list.
        settings.form = StarterSettings.Form.DRAGON;
        settings.species = 1;
        level.players().add(owner);
        try {
            for (boolean universal : new boolean[]{true, false}) {
                var dragon = settings.create(level, owner.getUUID());
                var gem = new ItemStack(universal ? ModItems.TRINITY_DRAGON_GEM.get() : dragon.dragonType.getCrystalItem());
                if (universal) TrinityDragonGemItem.toggleMode(gem);
                owner.setItemInHand(InteractionHand.MAIN_HAND, gem);
                dragon.mobInteract(owner, InteractionHand.MAIN_HAND);
                check(ItemSummoningCrystal.hasDragon(gem) && dragon.isBoundToCrystal()
                    && dragon.getUUID().equals(gem.getTag().getCompound("Dragon").getUUID("DragonUUID")),
                    "crystal binding, universal=" + universal);
                check(!universal || TrinityDragonGemItem.continuous(gem), "binding erased mode");
            }
        } finally {
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.players().remove(owner);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError("DRAGONMAID_SMOKE_FAIL " + message);
    }
}
