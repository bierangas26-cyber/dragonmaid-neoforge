package com.example.dragonmaid.client;

import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.example.dragonmaid.menu.ModMenus;
import com.example.dragonmaid.particle.ModParticles;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.LavaParticle.Provider;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(
    modid = "dragonmaid",
    value = {Dist.CLIENT}
)
public final class ClientRegistration {
    static final Map<FemaleDragonAssets, IceFemaleRenderer[]> dragonRenderers = new EnumMap<>(FemaleDragonAssets.class);

    public ClientRegistration() {
    }

    /**
     * 1.2.7: 四套龙铠（service/kimono/xia/viking/frostsilver）各有自己的 armor contract 与物种贴图；
     * 这里按 Style 逐套注册 reload listener（旧写法只注册 service 单例，其余四套会退化成 service 外观）。
     * 另加两条 1.2.7 新增资源：连续翼膜网格、第一人称刀动作 JSON。
     */

    @SubscribeEvent
    public static void chestplateResources(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath("dragonmaid", "femalechestplateresources"), FemaleChestplateResources.INSTANCE);

        for (ServiceDragonArmorItem.Style style : ServiceDragonArmorItem.Style.values()) {
            event.addListener(Identifier.fromNamespaceAndPath("dragonmaid", "armor_" + style.name().toLowerCase(java.util.Locale.ROOT)), ServiceArmorResources.of(style));
        }

        event.addListener(Identifier.fromNamespaceAndPath("dragonmaid", "continuouswingresources"), ContinuousWingResources.INSTANCE);
        event.addListener(Identifier.fromNamespaceAndPath("dragonmaid", "wardrobetextures"), WardrobeTextures.INSTANCE);
        event.addListener(Identifier.fromNamespaceAndPath("dragonmaid", "playerblademotion"), PlayerBladeMotion.INSTANCE);
    }

    static void clearWorldState() {
        HumanoidStatueRenderer.clear();
        boolean flag = false;

        for (IceFemaleRenderer[] aicefemalerenderer : dragonRenderers.values()) {
            for (IceFemaleRenderer icefemalerenderer : aicefemalerenderer) {
                flag |= icefemalerenderer.clearWorldState();
            }
        }


    }

    @SubscribeEvent
    public static void groups(net.neoforged.neoforge.client.event.RegisterParticleGroupsEvent event) {
        event.register(BladeSweepParticle.GROUP, BladeSweepParticle.Group::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(
            ModParticles.FIRE_WISP.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.WISP)
        );
        event.registerSpriteSet(
            ModParticles.FIRE_IMPACT.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.FIRE_IMPACT)
        );
        event.registerSpriteSet(
            ModParticles.ICE_IMPACT.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.ICE_IMPACT)
        );
        event.registerSpriteSet(ModParticles.FIRE_EMBER.get(), s -> nativeFire(s, false));
        event.registerSpriteSet(ModParticles.FIRE_CORE.get(), s -> nativeFire(s, true));
        event.registerSpriteSet(
            ModParticles.FIRE_SPARK.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SPARK)
        );
        event.registerSpriteSet(
            ModParticles.FIRE_SMOKE.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SMOKE)
        );
        event.registerSpriteSet(
            ModParticles.ICE_MIST.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.MIST)
        );
        event.registerSpriteSet(
            ModParticles.ICE_SHARD.get(),
            s -> (t, l, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(l, x, y, z, dx, dy, dz, s, BreathParticleStyle.SHARD)
        );
        event.registerSpriteSet(
            ModParticles.FIRE_BREATH.get(),
            sprites -> (type, level, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(level, x, y, z, dx, dy, dz, sprites, BreathParticleStyle.FIRE)
        );
        event.registerSpriteSet(
            ModParticles.ICE_BREATH.get(),
            sprites -> (type, level, x, y, z, dx, dy, dz, random) -> new FadingBreathParticle(level, x, y, z, dx, dy, dz, sprites, BreathParticleStyle.ICE)
        );
        // 1.2.7: 太刀/长剑的弧形刀光。网络速度分量被复用成参数：
        //   dx = yaw（弧度）、dy = ±reach（负值表示太刀前倾弧）、dz = 半弧角/俯仰。
        event.registerSpriteSet(
            ModParticles.BLADE_SWEEP.get(),
            sprites -> (type, level, x, y, z, yaw, radius, angleOrPitch, random) ->
                new BladeSweepParticle((ClientLevel)level, x, y, z, yaw, radius, angleOrPitch, sprites)
        );
    }

    private static ParticleProvider<SimpleParticleType> nativeFire(SpriteSet sprites, boolean stream) {
        Provider provider = new Provider(sprites);
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            Particle particle = provider.createParticle(type, level, x, y, z, dx, dy, dz, random);
            if (particle != null && stream) {
                particle.setParticleSpeed(dx, dy + 0.04, dz);
                particle.setLifetime(BreathFxTuning.fireCoreLifetime() + level.getRandom().nextInt(3));
            }

            return particle;
        };
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.KNOWLEDGE.get(), KnowledgeScreen::new);
        event.register(ModMenus.ACCESSORIES.get(), AccessoryScreen::new);
        event.register(ModMenus.RELATIONSHIP.get(), RelationshipScreen::new);
    }


    @SubscribeEvent
    public static void renderers(AddLayers event) {
        clearWorldState();
        dragonRenderers.clear();

        for (FemaleDragonAssets femaledragonassets : FemaleDragonAssets.values()) {
            dragonRenderers.put(femaledragonassets, femaleStages(event.getContext(), femaledragonassets));
        }

        for (var skin : event.getSkins()) {
            var renderer = event.getPlayerRenderer(skin);
            if (renderer != null) renderer.addLayer(new KatanaSheathLayer(renderer));
        }
    }

    private record Preview(com.example.dragonmaid.appearance.Appearance look, float yaw, float partial) { }
    private static final java.util.Map<net.minecraft.client.renderer.entity.state.EntityRenderState, Preview> PREVIEWS = new java.util.WeakHashMap<>();

    public static void preview(net.minecraft.client.renderer.entity.state.EntityRenderState state,
                               com.example.dragonmaid.appearance.Appearance look, float yaw, float partial) {
        PREVIEWS.put(state, new Preview(look, yaw, partial));
    }

    public static boolean submit(com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState<?> state,
                                 com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector) {
        if (!(state.entity instanceof com.iafenvoy.iceandfire.entity.DragonBaseEntity dragon)) return false;
        Preview preview = PREVIEWS.get(state);
        if (preview == null && !com.example.dragonmaid.data.DragonForms.isHumanoid(dragon)) return false;
        if (state.isInvisibleToPlayer) return true;
        var stages = dragonRenderers.get(FemaleDragonAssets.of(dragon));
        if (stages == null) return false;
        var renderer = stages[FemaleDragonAssets.stageIndex(com.example.dragonmaid.accessory.MiniatureForm.humanoidModelStage(dragon))];
        try (DragonGeometry geometry = new DragonGeometry(collector)) {
            if (preview == null) renderer.render(dragon, state.bodyRot, state.partialTick, pose, geometry, state.lightCoords);
            else renderer.renderFitting(dragon, preview.look(), preview.yaw(), pose, geometry, state.lightCoords, preview.partial());
        }
        return true;
    }

    private static IceFemaleRenderer[] femaleStages(Context context, FemaleDragonAssets assets) {
        return new IceFemaleRenderer[]{
            new IceFemaleRenderer(context, assets, 3), new IceFemaleRenderer(context, assets, 4), new IceFemaleRenderer(context, assets, 5)
        };
    }
}
