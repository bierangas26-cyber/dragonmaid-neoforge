package com.example.dragonmaid.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.example.dragonmaid.client.StarterCompanionScreen;
import com.example.dragonmaid.client.StarterWorldOptions;
import com.example.dragonmaid.starter.StarterConfig;
import com.example.dragonmaid.starter.StarterSettings;
import com.example.dragonmaid.starter.StarterWorldData;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.network.chat.MutableComponent;

/**
 * Keep the selection on this screen while the user switches tabs and edits their world.
 * In 26.1 the directory factory is static. Its caller still owns the chosen settings and
 * can write them before the world loader takes over the new storage access.
 */
@Mixin({CreateWorldScreen.class})
public abstract class StarterCreateWorldMixin extends Screen implements StarterWorldOptions {
    @Shadow
    @Final
    private TabManager tabManager;

    @Unique
    private StarterSettings dragonmaid$starterSettings;
    @Unique
    private Button dragonmaid$entry;
    @Unique
    private int dragonmaid$entryX = Integer.MIN_VALUE;
    @Unique
    private int dragonmaid$entryY;
    @Unique
    private int dragonmaid$entryWidth;

    @Shadow
    public abstract void repositionElements();

    protected StarterCreateWorldMixin(Component title) {
        super(title);
    }

    @Override
    public StarterSettings dragonmaid$starter() {
        if (this.dragonmaid$starterSettings == null) {
            this.dragonmaid$starterSettings = new StarterSettings();
            this.dragonmaid$starterSettings.normalize(StarterConfig.limits(true));
        }

        return this.dragonmaid$starterSettings;
    }

    @Override
    public void dragonmaid$starter(StarterSettings settings) {
        this.dragonmaid$starterSettings = settings.copy();
        this.dragonmaid$refreshEntry();
    }

    @Override
    public Button dragonmaid$starterEntry() {
        return this.dragonmaid$entry;
    }

    @Unique
    private void dragonmaid$refreshEntry() {
        if (this.dragonmaid$entry != null) {
            boolean enabled = this.dragonmaid$starter().enabled;
            MutableComponent label = Component.translatable(enabled ? "starter.dragonmaid.entry.enabled" : "starter.dragonmaid.entry.disabled");
            boolean compact = this.dragonmaid$entry.getWidth() == 24;
            this.dragonmaid$entry.setMessage(compact ? Component.literal(enabled ? "DM+" : "DM-") : label);
            this.dragonmaid$entry.setTooltip(compact ? Tooltip.create(label) : null);
        }
    }

    @Inject(method = {"init"}, at = {@At("TAIL")})
    private void dragonmaid$appendEntry(CallbackInfo ci) {
        this.dragonmaid$entry = null;
        if (!StarterConfig.showEntry()) {
            return;
        }

        if (this.tabManager.getCurrentTab() instanceof GridLayoutTab tab) {
            GridLayout layout = ((StarterTabAccessor) tab).dragonmaid$layout();
            int row = 0;

            for (Object cell : ((StarterGridAccessor) layout).dragonmaid$occupiedCells()) {
                row = Math.max(row, ((StarterGridCellInvoker) cell).dragonmaid$lastRow() + 1);
            }

            Button entry = Button
                .builder(Component.empty(), b -> this.minecraft.setScreen(new StarterCompanionScreen((CreateWorldScreen) (Object) this)))
                .width(210)
                .build();
            this.dragonmaid$entry = entry;
            this.dragonmaid$refreshEntry();
            this.dragonmaid$entryX = Integer.MIN_VALUE;
            layout.addChild(entry, row, 0);
            this.addRenderableWidget(entry);
            this.repositionElements();
        }
    }

    @Unique
    private boolean dragonmaid$free(int x, int y, int w) {
        if (x < 4 || x + w > this.width - 4 || y < 34 || y + 20 > this.height - 40) {
            return false;
        }

        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget
                && widget != this.dragonmaid$entry
                && widget.visible
                && x < widget.getX() + widget.getWidth()
                && x + w > widget.getX()
                && y < widget.getY() + widget.getHeight()
                && y + 20 > widget.getY()) {
                return false;
            }
        }

        return true;
    }

    @Inject(method = {"extractRenderState"}, at = {@At("HEAD")})
    private void dragonmaid$avoidExternalButtons(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
        Button entry = this.dragonmaid$entry;
        if (entry == null || !this.children().contains(entry)) {
            return;
        }

        if (entry.getX() == this.dragonmaid$entryX && entry.getY() == this.dragonmaid$entryY && entry.getWidth() == this.dragonmaid$entryWidth) {
            return;
        }

        if (!this.dragonmaid$free(entry.getX(), entry.getY(), entry.getWidth())) {
            boolean placed = false;

            for (int w : new int[]{210, 24}) {
                for (int y = 34; y <= this.height - 60 && !placed; y += 2) {
                    for (int x : new int[]{(this.width - w) / 2, 4, this.width - w - 4}) {
                        if (this.dragonmaid$free(x, y, w)) {
                            entry.setWidth(w);
                            entry.setX(x);
                            entry.setY(y);
                            this.dragonmaid$refreshEntry();
                            placed = true;
                            break;
                        }
                    }
                }

                if (placed) {
                    break;
                }
            }
        }

        this.dragonmaid$entryX = entry.getX();
        this.dragonmaid$entryY = entry.getY();
        this.dragonmaid$entryWidth = entry.getWidth();
    }

    @ModifyExpressionValue(method = "createNewWorld", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;createNewWorldDirectory(Lnet/minecraft/client/Minecraft;Ljava/lang/String;Ljava/nio/file/Path;)Ljava/util/Optional;"))
    private Optional<LevelStorageAccess> dragonmaid$saveStarter(Optional<LevelStorageAccess> access) {
        if (access.isEmpty() || !StarterConfig.showEntry()) {
            return access;
        }

        try {
            StarterSettings settings = this.dragonmaid$starter().copy();
            settings.normalize(StarterConfig.limits(true));
            StarterWorldData.writeNewWorld(
                access.get().getLevelPath(LevelResource.ROOT),
                settings,
                this.minecraft.getUser().getProfileId()
            );
            return access;
        } catch (IOException exception) {
            access.get().safeClose();
            org.slf4j.LoggerFactory.getLogger("DragonMaidStarter").error("Could not save starting companion options", exception);
            return Optional.empty();
        }
    }
}
