package com.example.dragonmaid.compat;

import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Component (de)serialisation helpers replacing the removed FriendlyByteBuf#writeComponent. */
public final class NetBuf {
    private NetBuf() { }

    public static void writeComponent(FriendlyByteBuf buf, Component component) {
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, component);
    }

    public static MutableComponent readComponent(FriendlyByteBuf buf) {
        return ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf).copy();
    }
}
