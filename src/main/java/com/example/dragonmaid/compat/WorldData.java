package com.example.dragonmaid.compat;

import java.util.UUID;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.OwnableEntity;

/** Storage predicates retained for existing companion snapshots and offline owners. */
public final class WorldData {
    private WorldData() { }

    public static boolean pvp(Entity entity) {
        return entity.level() instanceof ServerLevel level && level.getGameRules().get(GameRules.PVP);
    }

    public static CompoundTag snapshot(Entity entity) {
        var reporter = new ProblemReporter.Collector();
        var output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
        entity.saveWithoutId(output);
        if (!reporter.isEmpty()) throw new IllegalStateException(reporter.getReport());
        return output.buildResult();
    }

    public static boolean save(Entity entity, CompoundTag target) {
        var reporter = new ProblemReporter.Collector();
        var output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
        if (!entity.save(output) || !reporter.isEmpty()) return false;
        target.merge(output.buildResult());
        return true;
    }

    public static ValueInput input(Entity entity, CompoundTag tag) {
        return TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), tag);
    }

    public static void load(Entity entity, CompoundTag tag) {
        var reporter = new ProblemReporter.Collector();
        entity.load(TagValueInput.create(reporter, entity.registryAccess(), tag));
        if (!reporter.isEmpty()) throw new IllegalArgumentException(reporter.getReport());
    }

    public static UUID ownerId(OwnableEntity entity) {
        var owner = entity.getOwnerReference();
        return owner == null ? null : owner.getUUID();
    }

    public static boolean contains(CompoundTag data, String key, int type) {
        Tag value = data.get(key);
        return type == 99 ? value instanceof NumericTag : value != null && value.getId() == type;
    }
}
