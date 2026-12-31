package com.example.dragonmaid;

import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.example.dragonmaid.config.DragonMaidClientConfig;
import com.example.dragonmaid.config.GlobalBalanceConfig;
import com.example.dragonmaid.combat.BoneSealCombat;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.iafenvoy.uranus.animation.AnimationEvents;
import com.example.dragonmaid.entity.ModEntities;
import com.example.dragonmaid.item.BladeEnchantments;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.example.dragonmaid.learning.KnowledgeUpgrades;
import com.example.dragonmaid.menu.ModMenus;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.particle.ModParticles;
import com.example.dragonmaid.recall.RecallContent;
import com.example.dragonmaid.recipe.ModRecipes;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

@Mod("dragonmaid")
public class DragonMaid {
   public static final String MODID = "dragonmaid";
   private static final Logger LOGGER = LogUtils.getLogger();
   public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "dragonmaid");
   public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "dragonmaid");
   public static final RegistryObject<Block> DRAGON_RECALL_ALTAR = RecallContent.block();
   public static final RegistryObject<CreativeModeTab> DRAGON_MAID_TAB = CREATIVE_MODE_TABS.register("dragon_maid_tab", () -> CreativeModeTab.builder().icon(() -> ((Item)ModItems.DRAGON_MAID_GUIDE.get()).getDefaultInstance()).title(Component.translatable("creativetab.dragonmaid.dragon_maid_tab")).displayItems((parameters, output) -> {
         output.accept((ItemLike)ModItems.DRAGON_MAID_GUIDE.get());
         output.accept((ItemLike)ModItems.TRINITY_DRAGON_GEM.get());
         output.accept((ItemLike)ModItems.REINFORCED_DRAGON_HORN.get());
         output.accept((ItemLike)ModItems.DRAGON_MIRROR.get());
         output.accept((ItemLike)ModItems.DRAGON_RECALL_ALTAR.get());
         output.accept((ItemLike)ModItems.PETRIFICATION_REMEDY.get());
         output.accept((ItemLike)ModItems.KAISHAKU_BLADE.get());
         output.accept((ItemLike)ModItems.MINIATURE_CHARM.get());
         output.accept((ItemLike)ModItems.GUARDIAN_TAG.get());
         output.accept((ItemLike)ModItems.WARDING_EMBLEM.get());
         output.accept((ItemLike)ModItems.GUARDIAN_PENDANT.get());
         output.accept((ItemLike)ModItems.THORNFEATHER_CHARM.get());
         output.accept((ItemLike)ModItems.GUARDIAN_THORNFEATHER_EMBLEM.get());
         output.accept((ItemLike)ModItems.NATURAL_DRAGON_HEART_NECKLACE.get());
         output.accept((ItemLike)ModItems.DRAGON_HEART_EMBLEM_NECKLACE.get());
         output.accept((ItemLike)ModItems.MAJESTY_EYE_PENDANT.get());
         output.accept((ItemLike)ModItems.WILD_PENDANT.get());
         output.accept((ItemLike)ModItems.RENDING_CLAW.get());
         output.accept((ItemLike)ModItems.HUNTER_KING_PENDANT.get());
         output.accept((ItemLike)ModItems.VENOMFANG_PENDANT.get());
         output.accept((ItemLike)ModItems.FROSTY_TAIL_FIN.get());
         output.accept((ItemLike)ModItems.WING_GUARD_LEGEND.get());
         output.accept((ItemLike)ModItems.ANCESTRAL_BONE_SEAL.get());
         output.accept((ItemLike)ModItems.LIVING_MEMORY_SEAL.get());
         if (OldWorldEnderCompat.available()) {
            output.accept((ItemLike)ModItems.OLD_WORLD_ENDER_SEAL.get());
         }

         output.accept((ItemLike)ModItems.BUCKTHORN_DRAGON_MEAL.get());
         output.accept((ItemLike)ModItems.DRAGON_BREATH_EMBLEM.get());
         output.accept((ItemLike)ModItems.STEAMING_DRINK.get());
         output.accept((ItemLike)ModItems.ICY_DRINK.get());
         output.accept((ItemLike)ModItems.LIGHTNING_DISCHARGE_DEVICE.get());
         output.accept((ItemLike)ModItems.ULTIMATE_DRAGON_BREATH_DEVICE.get());
         output.accept((ItemLike)ModItems.SERVICE_DRAGON_ARMOR_HEAD.get());
         output.accept((ItemLike)ModItems.SERVICE_DRAGON_ARMOR_NECK.get());
         output.accept((ItemLike)ModItems.SERVICE_DRAGON_ARMOR_BODY.get());
         output.accept((ItemLike)ModItems.SERVICE_DRAGON_ARMOR_TAIL.get());
         ModItems.addDragonAttireToTab(output);
         ModItems.addBladesToTab(output);
      }).build());

   public DragonMaid() {
      FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
      GeckoLib.initialize();
      IEventBus modEventBus = context.getModEventBus();
      OldWorldEnderCompat.register(modEventBus);
      ModItems.register(modEventBus);
      BladeEnchantments.register(modEventBus);
      ModRecipes.register(modEventBus);
      ModEntities.register(modEventBus);
      ModParticles.TYPES.register(modEventBus);
      ModMenus.MENUS.register(modEventBus);
      DragonNetwork.register();
      ModLoadingContext.get().registerConfig(Type.SERVER, DragonMaidConfig.SPEC, "dragonmaid-sync-server.toml");
      ModLoadingContext.get().registerConfig(Type.CLIENT, DragonMaidClientConfig.SPEC, "dragonmaid-client.toml");
      RecallContent.setup(modEventBus);
      GlobalBalanceConfig.register();
      modEventBus.addListener(this::commonSetup);
      BLOCKS.register(modEventBus);
      CREATIVE_MODE_TABS.register(modEventBus);
      MinecraftForge.EVENT_BUS.register(this);
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> {
         KnowledgeUpgrades.registerDefaults();
         AnimationEvents.TICK.register(LivingSealCombat::nativeMeleeRelease);
         AnimationEvents.TICK.register(DragonCombatAccessories::nativeMeleeRecovery);
         AnimationEvents.TICK.register(BoneSealCombat::nativeChargeRecovery);

         for(ServiceDragonArmorItem.Dyeable armor : ModItems.dyeableServiceArmor()) {
            CauldronInteraction.WATER.put(armor, CauldronInteraction.DYED_ITEM);
         }

      });
   }

   @SubscribeEvent
   public void onServerStarting(ServerStartingEvent event) {
      LOGGER.info("HELLO from server starting");
   }

   @EventBusSubscriber(
      modid = "dragonmaid",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static class ClientModEvents {
      public ClientModEvents() {
      }

      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent event) {
         DragonMaid.LOGGER.info("HELLO FROM CLIENT SETUP");
         DragonMaid.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
      }
   }
}
