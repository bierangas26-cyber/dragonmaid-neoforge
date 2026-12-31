package com.example.dragonmaid.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;

/** The 1.21.1 Enigmatic Legacy Plus and Curios APIs are unavailable on 26.1.2. */
public final class OldWorldEnderCompat {
    private OldWorldEnderCompat() {}
    public static boolean available() { return false; }
    public static void register(IEventBus bus) {}
    public static boolean wearsCursedRing(Player player) { return false; }
    public static double sufferingFraction(Player player) { return 0.0; }
    public static ItemStack equippedSeal(Player player) { return ItemStack.EMPTY; }
}
