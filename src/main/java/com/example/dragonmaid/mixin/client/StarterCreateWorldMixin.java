package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.StarterCompanionScreen;
import com.example.dragonmaid.client.StarterWorldOptions;
import com.example.dragonmaid.starter.StarterConfig;
import com.example.dragonmaid.starter.StarterSettings;
import com.example.dragonmaid.starter.StarterWorldData;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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

   public StarterSettings dragonmaid$starter() {
      if (this.dragonmaid$starterSettings == null) {
         this.dragonmaid$starterSettings = new StarterSettings();
         this.dragonmaid$starterSettings.normalize(StarterConfig.limits(true));
      }

      return this.dragonmaid$starterSettings;
   }

   public void dragonmaid$starter(StarterSettings settings) {
      this.dragonmaid$starterSettings = settings.copy();
      this.dragonmaid$refreshEntry();
   }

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

   @Inject(
      method = {"init"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$appendEntry(CallbackInfo ci) {
      this.dragonmaid$entry = null;
      if (StarterConfig.showEntry()) {
         Tab grid = this.tabManager.getCurrentTab();
         if (grid instanceof GridLayoutTab) {
            GridLayoutTab tab = (GridLayoutTab)grid;
            GridLayout var7 = ((StarterTabAccessor)tab).dragonmaid$layout();
            int row = 0;

            for(Object cell : ((StarterGridAccessor)var7).dragonmaid$occupiedCells()) {
               row = Math.max(row, ((StarterGridCellInvoker)cell).dragonmaid$lastRow() + 1);
            }

            Button entry = Button.builder(Component.empty(), (b) -> this.minecraft.setScreen(new StarterCompanionScreen((CreateWorldScreen)(Object)this))).width(210).build();
            this.dragonmaid$entry = entry;
            this.dragonmaid$refreshEntry();
            this.dragonmaid$entryX = Integer.MIN_VALUE;
            var7.addChild(entry, row, 0);
            this.addRenderableWidget(entry);
            this.repositionElements();
         }
      }
   }

   @Unique
   private boolean dragonmaid$free(int x, int y, int w) {
      if (x >= 4 && x + w <= this.width - 4 && y >= 34 && y + 20 <= this.height - 40) {
         for(GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget) {
               AbstractWidget widget = (AbstractWidget)child;
               if (widget != this.dragonmaid$entry && widget.visible && x < widget.getX() + widget.getWidth() && x + w > widget.getX() && y < widget.getY() + widget.getHeight() && y + 20 > widget.getY()) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$avoidExternalButtons(GuiGraphics graphics, int mouseX, int mouseY, float partial, CallbackInfo ci) {
      Button entry = this.dragonmaid$entry;
      if (entry != null && this.children().contains(entry)) {
         if (entry.getX() != this.dragonmaid$entryX || entry.getY() != this.dragonmaid$entryY || entry.getWidth() != this.dragonmaid$entryWidth) {
            if (!this.dragonmaid$free(entry.getX(), entry.getY(), entry.getWidth())) {
               boolean placed = false;

               for(int w : new int[]{210, 24}) {
                  for(int y = 34; y <= this.height - 60 && !placed; y += 2) {
                     for(int x : new int[]{(this.width - w) / 2, 4, this.width - w - 4}) {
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
      }
   }

   @Inject(
      method = {"createNewWorldDirectory"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void dragonmaid$saveStarter(CallbackInfoReturnable<Optional<LevelStorageSource.LevelStorageAccess>> cir) {
      Optional<LevelStorageSource.LevelStorageAccess> access = (Optional)cir.getReturnValue();
      if (!access.isEmpty() && StarterConfig.showEntry()) {
         try {
            StarterSettings settings = this.dragonmaid$starter().copy();
            settings.normalize(StarterConfig.limits(true));
            StarterWorldData.writeNewWorld(((LevelStorageSource.LevelStorageAccess)access.get()).getLevelPath(LevelResource.ROOT), settings, this.minecraft.getUser().getGameProfile().getId());
         } catch (IOException var4) {
            throw new IllegalStateException("Could not save starting companion options", var4);
         }
      }
   }
}
