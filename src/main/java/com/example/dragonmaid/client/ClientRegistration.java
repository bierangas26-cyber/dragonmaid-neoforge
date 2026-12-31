package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.LivingSealImprint;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.example.dragonmaid.menu.ModMenus;
import com.example.dragonmaid.particle.ModParticles;
import com.example.dragonmaid.recall.RecallClientContent;
import com.iafenvoy.iceandfire.item.ItemDragonHorn;
import com.iafenvoy.iceandfire.item.ItemSummoningCrystal;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.particle.LavaParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import software.bernie.geckolib.core.molang.MolangParser;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class ClientRegistration {
   static final Map<FemaleDragonAssets, IceFemaleRenderer[]> dragonRenderers = new EnumMap(FemaleDragonAssets.class);

   public ClientRegistration() {
   }

   @SubscribeEvent
   public static void serviceArmorColors(RegisterColorHandlersEvent.Item event) {
      for(ServiceDragonArmorItem.Dyeable armor : ModItems.dyeableServiceArmor()) {
         event.register((stack, layer) -> layer == 0 ? ServiceDragonArmorItem.dyeColor(stack) : -1, new ItemLike[]{armor});
      }

   }

   @SubscribeEvent
   public static void chestplateResources(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener(FemaleChestplateResources.INSTANCE);

      for(ServiceDragonArmorItem.Style style : ServiceDragonArmorItem.Style.values()) {
         event.registerReloadListener(ServiceArmorResources.of(style));
      }

      event.registerReloadListener(ContinuousWingResources.INSTANCE);
      event.registerReloadListener(WardrobeTextures.INSTANCE);
      event.registerReloadListener(PlayerBladeMotion.INSTANCE);
   }

   static void clearWorldState() {
      HumanoidStatueRenderer.clear();
      boolean usedWorld = false;

      for(IceFemaleRenderer[] stages : dragonRenderers.values()) {
         for(IceFemaleRenderer renderer : stages) {
            usedWorld |= renderer.clearWorldState();
         }
      }

      if (usedWorld) {
         MolangParser parser = MolangParser.INSTANCE;
         parser.setValue("query.controller_speed", () -> 0.0D);
         parser.setValue("query.actor_count", () -> 0.0D);
         parser.setValue("query.moon_phase", () -> 0.0D);
      }
   }

   @SubscribeEvent
   public static void particles(RegisterParticleProvidersEvent event) {
      event.registerSpriteSet((ParticleType)ModParticles.BLADE_SWEEP.get(), (sprites) -> (type, level, x, y, z, yaw, radius, halfAngle) -> new BladeSweepParticle(level, x, y, z, yaw, radius, halfAngle, sprites));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_WISP.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.WISP));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_IMPACT.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.FIRE_IMPACT));
      event.registerSpriteSet((ParticleType)ModParticles.ICE_IMPACT.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.ICE_IMPACT));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_EMBER.get(), (s) -> nativeFire(s, false));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_CORE.get(), (s) -> nativeFire(s, true));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_SPARK.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SPARK));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_SMOKE.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SMOKE));
      event.registerSpriteSet((ParticleType)ModParticles.ICE_MIST.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.MIST));
      event.registerSpriteSet((ParticleType)ModParticles.ICE_SHARD.get(), (s) -> (t, l, x, y, z, dx, dy, dz) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SHARD));
      event.registerSpriteSet((ParticleType)ModParticles.FIRE_BREATH.get(), (sprites) -> (type, level, x, y, z, dx, dy, dz) -> new FadingBreathParticle(level, x, y, z, dx, dy, dz, sprites, BreathParticleStyle.FIRE));
      event.registerSpriteSet((ParticleType)ModParticles.ICE_BREATH.get(), (sprites) -> (type, level, x, y, z, dx, dy, dz) -> new FadingBreathParticle(level, x, y, z, dx, dy, dz, sprites, BreathParticleStyle.ICE));
   }

   private static ParticleProvider<SimpleParticleType> nativeFire(SpriteSet sprites, boolean stream) {
      LavaParticle.Provider provider = new LavaParticle.Provider(sprites);
      return (type, level, x, y, z, dx, dy, dz) -> {
         Particle particle = provider.createParticle(type, level, x, y, z, dx, dy, dz);
         if (particle != null && stream) {
            particle.setParticleSpeed(dx, dy + 0.04D, dz);
            particle.setLifetime(BreathFxTuning.fireCoreLifetime() + level.random.nextInt(3));
         }

         return particle;
      };
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         MenuScreens.register((MenuType)ModMenus.KNOWLEDGE.get(), KnowledgeScreen::new);
         MenuScreens.register((MenuType)ModMenus.RELATIONSHIP.get(), RelationshipScreen::new);
         MenuScreens.register((MenuType)ModMenus.ACCESSORIES.get(), AccessoryScreen::new);
         RecallClientContent.setup();
         ItemProperties.register((Item)ModItems.REINFORCED_DRAGON_HORN.get(), new ResourceLocation("iceorfire"), (stack, level, entity, seed) -> (float)ItemDragonHorn.getDragonType(stack) / 4.0F);
         ItemProperties.register((Item)ModItems.TRINITY_DRAGON_GEM.get(), new ResourceLocation("has_dragon"), (stack, level, entity, seed) -> ItemSummoningCrystal.hasDragon(stack) ? 1.0F : 0.0F);
         ItemProperties.register((Item)ModItems.ANCESTRAL_BONE_SEAL.get(), new ResourceLocation("dragonmaid", "bone_seal_stage"), (stack, level, entity, seed) -> (float)(BoneSealBonuses.appearanceStage(stack) - 1) / 2.0F);
         ItemProperties.register((Item)ModItems.LIVING_MEMORY_SEAL.get(), new ResourceLocation("dragonmaid", "seal_stage"), (stack, level, entity, seed) -> (float)(LivingSealImprint.appearanceStage(stack) - 1) / 2.0F);
         ItemProperties.register((Item)ModItems.OLD_WORLD_ENDER_SEAL.get(), new ResourceLocation("dragonmaid", "seal_stage"), (stack, level, entity, seed) -> (float)(LivingSealImprint.appearanceStage(stack) - 1) / 2.0F);
      });
   }

   @SubscribeEvent
   public static void renderers(EntityRenderersEvent.AddLayers event) {
      for(String skin : event.getSkins()) {
         PlayerRenderer player = (PlayerRenderer)event.getSkin(skin);
         if (player != null) {
            player.addLayer(new KatanaSheathLayer(player));
         }
      }

      clearWorldState();
      dragonRenderers.clear();

      for(FemaleDragonAssets assets : FemaleDragonAssets.values()) {
         dragonRenderers.put(assets, femaleStages(event.getContext(), assets));
      }

   }

   private static IceFemaleRenderer[] femaleStages(EntityRendererProvider.Context context, FemaleDragonAssets assets) {
      return new IceFemaleRenderer[]{new IceFemaleRenderer(context, assets, 3), new IceFemaleRenderer(context, assets, 4), new IceFemaleRenderer(context, assets, 5)};
   }
}
