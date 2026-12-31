package com.example.dragonmaid.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** ItemStack NBT (de)serialisation for the 1.21.1 registry-aware codec API. */
public final class StackCodec {
    private StackCodec() { }

    public static HolderLookup.Provider provider() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? RegistryAccess.EMPTY : server.registryAccess();
    }

    public static CompoundTag save(ItemStack stack, CompoundTag tag) {
        // parseOptional represents an empty slot with an empty compound. ItemStack.save rejects it.
        if (stack.isEmpty()) {
            return tag;
        }
        Tag saved = ItemStack.CODEC.encodeStart(provider().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack).getOrThrow();
        return saved instanceof CompoundTag compound ? tag.merge(compound) : tag;
    }

    public static ItemStack load(CompoundTag tag) {
        return load(provider(), tag);
    }

    public static ItemStack load(HolderLookup.Provider registries, CompoundTag tag) {
        return ItemStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag)
            .result().orElse(ItemStack.EMPTY);
    }
}
