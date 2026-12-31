package com.example.dragonmaid.compat;

import java.util.function.Supplier;
import com.iafenvoy.iceandfire.registry.IafRegistrationContext;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Reg<T> {
    private final DeferredRegister<T> delegate;

    private Reg(DeferredRegister<T> delegate) { this.delegate = delegate; }

    public static <T> Reg<T> create(Registry<T> registry, String modid) {
        return new Reg<>(DeferredRegister.create(registry, modid));
    }

    public static <T> Reg<T> create(ResourceKey<Registry<T>> key, String modid) {
        return new Reg<>(DeferredRegister.create(key, modid));
    }

    @SuppressWarnings("unchecked")
    public <V extends T> RO<V> register(String name, Supplier<? extends V> supplier) {
        // CE items construct their own Properties. Use CE's scoped registration context
        // so those constructors also receive the actual Dragon Maid item or block key.
        DeferredHolder<T, V> holder = delegate.register(name, id -> {
            if (delegate.getRegistryKey().equals(Registries.ITEM)) {
                return (V) IafRegistrationContext.createItem(id, (Supplier<? extends Item>) supplier);
            }
            if (delegate.getRegistryKey().equals(Registries.BLOCK)) {
                return (V) IafRegistrationContext.createBlock(id, (Supplier<? extends Block>) supplier);
            }
            return supplier.get();
        });
        return new RO<>(holder);
    }

    public void register(IEventBus bus) { delegate.register(bus); }
}
