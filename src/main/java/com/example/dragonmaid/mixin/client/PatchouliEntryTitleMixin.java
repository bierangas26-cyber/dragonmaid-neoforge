package com.example.dragonmaid.mixin.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.button.GuiButtonEntry;

@Pseudo
@Mixin(remap = false, value = {GuiButtonEntry.class})
public abstract class PatchouliEntryTitleMixin {
    private static final Identifier DRAGON_MAID_GUIDE = Identifier.fromNamespaceAndPath("dragonmaid", "dragon_maid_guide");
    private static final float MAX_ENTRY_WIDTH = 96.0F;
    @Shadow(remap = false)
    @Final
    private GuiBook parent;

    public PatchouliEntryTitleMixin() {
    }

    @Redirect(remap = false, method = {"extractContents"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"
            ),
        require = 0)
    private void dragonmaid$fitEntryTitle(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color, boolean shadow) {
        int width = font.width(text);
        if (!DRAGON_MAID_GUIDE.equals(this.parent.book.id) || width <= MAX_ENTRY_WIDTH) {
            graphics.text(font, text, x, y, color, shadow);
            return;
        }
        float scale = MAX_ENTRY_WIDTH / width;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate((float)x, (float)y);
            graphics.pose().scale(scale, scale);
            graphics.text(font, text, 0, 0, color, shadow);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
