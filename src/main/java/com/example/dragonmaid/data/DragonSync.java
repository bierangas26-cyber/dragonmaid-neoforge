package com.example.dragonmaid.data;

import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tracking clients receive these attachments from NeoForge. The existing DragonMaid
 * save data stays authoritative across restarts, including the packed flight state.
 */
public final class DragonSync {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "dragonmaid");

    public static final Field<Integer> KNOWLEDGE = number("knowledge");
    public static final Field<Integer> ACTION = number("action");
    public static final Field<Boolean> HUMANOID = flag("humanoid");
    public static final Field<Boolean> EXECUTED = flag("executed");
    public static final Field<Boolean> LIFE_TRACKED = flag("life_tracked");
    public static final Field<Boolean> FIRE_RIDER_PROTECTION = flag("fire_rider_protection");

    private DragonSync() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    private static Field<Boolean> flag(String id) {
        return new Field<>(TYPES.register(id, () -> AttachmentType.builder(() -> false)
                .sync(ByteBufCodecs.BOOL).build()), false);
    }

    private static Field<Integer> number(String id) {
        return new Field<>(TYPES.register(id, () -> AttachmentType.builder(() -> 0)
                .sync(ByteBufCodecs.VAR_INT).build()), 0);
    }

    public record Field<T>(Supplier<AttachmentType<T>> type, T initial) {
        public T get(Entity dragon) {
            T value = dragon.getExistingDataOrNull(type);
            return value == null ? initial : value;
        }

        public void set(Entity dragon, T value) {
            if (!value.equals(get(dragon))) {
                dragon.setData(type, value);
            }
        }
    }
}
