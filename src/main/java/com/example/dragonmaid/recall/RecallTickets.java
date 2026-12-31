package com.example.dragonmaid.recall;

import com.example.dragonmaid.compat.RO;
import com.example.dragonmaid.compat.Reg;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;

/** Chunk tickets no longer have per-dragon keys. Retain each until the last transfer finishes. */
final class RecallTickets {
    private static final Reg<TicketType> TYPES = Reg.create(BuiltInRegistries.TICKET_TYPE, "dragonmaid");
    private static final RO<TicketType> RECALL = TYPES.register("recall", () -> new TicketType(
        TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    private static final Map<ServerLevel, Map<ChunkPos, Integer>> COUNTS = new WeakHashMap<>();

    static void register(IEventBus bus) { TYPES.register(bus); }

    static void acquire(ServerLevel level, ChunkPos chunk) {
        Map<ChunkPos, Integer> counts = COUNTS.computeIfAbsent(level, ignored -> new HashMap<>());
        if (!counts.containsKey(chunk)) level.getChunkSource().addTicketWithRadius(RECALL.get(), chunk, 2);
        counts.merge(chunk, 1, Integer::sum);
    }

    static void release(ServerLevel level, ChunkPos chunk) {
        Map<ChunkPos, Integer> counts = COUNTS.get(level);
        if (counts == null) return;
        Integer count = counts.get(chunk);
        if (count == null) return;
        if (count > 1) counts.put(chunk, count - 1);
        else {
            level.getChunkSource().removeTicketWithRadius(RECALL.get(), chunk, 2);
            counts.remove(chunk);
        }
    }
}
