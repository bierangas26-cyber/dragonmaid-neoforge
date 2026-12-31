package com.example.dragonmaid.client;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.ModelProperties;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Resolve the short GeckoLib 5 identifiers only at the API boundary. */
final class PoseGeometry {
    private static final Map<BakedGeoModel, PoseGeometry> CACHE = new WeakHashMap<>();
    private final List<PoseBone> roots;
    private final Map<String, PoseBone> bones = new LinkedHashMap<>();
    private final ModelProperties properties;

    PoseGeometry(List<PoseBone> roots, ModelProperties properties) {
        this.roots = roots;
        this.properties = properties;
        roots.forEach(this::register);
    }

    PoseGeometry(BakedGeoModel source) {
        this(Arrays.stream(source.topLevelBones()).map(bone -> new PoseBone(null, bone)).toList(), source.properties());
    }

    private void register(PoseBone bone) {
        bones.put(bone.getName(), bone);
        bone.getChildBones().forEach(this::register);
    }

    static Identifier key(Identifier path) {
        String value = path.getPath();
        if (value.startsWith("geo/")) value = "geckolib/models/" + value.substring(4);
        if (value.startsWith("animations/")) value = "geckolib/" + value;
        return GeckoLibResources.stripPrefixAndSuffix(path.withPath(value));
    }

    static PoseGeometry model(Identifier path) {
        BakedGeoModel baked = GeckoLibResources.getBakedModels().cache().get(key(path));
        if (baked == null) return null;
        synchronized (CACHE) { return CACHE.computeIfAbsent(baked, PoseGeometry::new); }
    }

    static PoseGeometry bake(JsonObject json) {
        return new PoseGeometry(new GeckoLibGsonLoader().bakeGeckoLibModelFile(
            Identifier.fromNamespaceAndPath("dragonmaid", "armor_geometry"), json));
    }

    static Vector3f position(GeoVertex v) { return new Vector3f(v.posX(), v.posY(), v.posZ()); }
    List<PoseBone> topLevelBones() { return roots; }
    Optional<PoseBone> getBone(String name) { return Optional.ofNullable(bones.get(name)); }
    Collection<PoseBone> bones() { return bones.values(); }
    ModelProperties properties() { return properties; }
}
