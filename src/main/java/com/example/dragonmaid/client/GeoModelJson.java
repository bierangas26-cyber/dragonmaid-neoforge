package com.example.dragonmaid.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Normalize the generated armor fragments before passing them to GeckoLib's loader. */
final class GeoModelJson {
    private GeoModelJson() {
    }

    /** Deep-copies a bedrock geometry JSON and fills the bone defaults GeckoLib 4.9 no longer tolerates. */
    static JsonObject normalize(JsonObject geo) {
        JsonObject copy = geo.deepCopy();
        JsonArray geometries = copy.getAsJsonArray("minecraft:geometry");
        if (geometries == null) {
            return copy;
        }

        for (JsonElement geometry : geometries) {
            if (!geometry.isJsonObject()) {
                continue;
            }
            JsonArray bones = geometry.getAsJsonObject().getAsJsonArray("bones");
            if (bones == null) {
                continue;
            }
            for (JsonElement boneElement : bones) {
                if (!boneElement.isJsonObject()) {
                    continue;
                }
                JsonObject bone = boneElement.getAsJsonObject();
                if (!bone.has("pivot")) {
                    bone.add("pivot", vector(0.0, 0.0, 0.0));
                }
                if (!bone.has("rotation")) {
                    bone.add("rotation", vector(0.0, 0.0, 0.0));
                }
                if (!bone.has("cubes")) {
                    bone.add("cubes", new JsonArray());
                }
            }
        }

        return copy;
    }

    private static JsonArray vector(double x, double y, double z) {
        JsonArray array = new JsonArray();
        array.add(x);
        array.add(y);
        array.add(z);
        return array;
    }
}
