package com.example.dragonmaid.smoke;

import com.example.dragonmaid.combat.BladeMotion;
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
        check(loaded >= 69, "expected 69 recipes, loaded " + loaded);
        checkBlades();
        checkCompanions(level);
        checkIncubation(level);
        LogUtils.getLogger().info("DRAGONMAID_SMOKE_PASS recipes={} enchantments=4 variants=12 motion=true crystals=2 eggs=12", loaded);
    }

    private static void checkBlades() {
        var katana = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("dragonmaid:silver_katana")));
        var sword = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("dragonmaid:silver_jian")));
        int base = LongswordParry.windowTicks(sword);
        check(BladeEnchantments.WINDSTEP.get().canEnchant(katana)
            && !BladeEnchantments.WINDSTEP.get().canEnchant(sword), "windstep eligibility");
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
                guard.enchant(BladeEnchantments.STEADY_GUARD.get(), i);
                guard.enchant(BladeEnchantments.SECOND_CHANCE.get(), i);
                guard.enchant(BladeEnchantments.DEFLECTION.get(), i);
            }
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
