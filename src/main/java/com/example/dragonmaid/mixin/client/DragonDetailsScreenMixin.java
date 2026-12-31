package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.DragonPanel;
import com.example.dragonmaid.client.PartnerArt;
import com.example.dragonmaid.menu.DragonDetailsMenu;
import com.iafenvoy.iceandfire.screen.gui.DragonScreen;
import com.iafenvoy.iceandfire.screen.menu.DragonMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Add the companion frame after CE draws its backing texture and before its dragon preview. */
@Mixin(remap = false, value = {DragonScreen.class})
public abstract class DragonDetailsScreenMixin extends AbstractContainerScreen<DragonMenu> {
    protected DragonDetailsScreenMixin(DragonMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "extractBackground", at = @At(
        value = "INVOKE", shift = Shift.AFTER,
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private void dragonmaid$frame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (this.menu instanceof DragonDetailsMenu details) {
            PartnerArt.details(graphics, this.leftPos, this.topPos, this.menu, details);
        }
    }

    @Inject(remap = false, method = {"extractBackground"},
        at = {@At("TAIL")})
    private void dragonmaid$drawAccessorySlots(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        if (this.menu instanceof DragonDetailsMenu) {
            for (int i = DragonDetailsMenu.ACCESSORY_START; i < DragonDetailsMenu.ACCESSORY_END; i++) {
                Slot slot = this.menu.getSlot(i);
                int j = this.leftPos + slot.x;
                int k = this.topPos + slot.y;
                if (slot.isActive()) {
                    DragonPanel.accessorySlot(graphics, j, k, !slot.hasItem());
                } else {
                    DragonPanel.lockedSlot(graphics, j, k);
                }
            }
        }
    }
}
