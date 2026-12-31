package com.example.dragonmaid.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 1.2.7: 调 {@code GridLayout.ChildContainer#getLastOccupiedRow()}（嵌套类为私有）。
 */
@Mixin(targets = {"net.minecraft.client.gui.layouts.GridLayout$ChildContainer"})
public interface StarterGridCellInvoker {
    @Invoker("getLastOccupiedRow")
    int dragonmaid$lastRow();
}
