package com.example.dragonmaid.compat.jei;

import com.example.dragonmaid.client.AccessoryScreen;
import com.example.dragonmaid.client.DragonScreenTabs;
import com.example.dragonmaid.client.KnowledgeScreen;
import com.iafenvoy.iceandfire.screen.gui.DragonScreen;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class DragonMaidJeiPlugin implements IModPlugin {
   private static final ResourceLocation UID = new ResourceLocation("dragonmaid", "dragon_sidebar");

   public DragonMaidJeiPlugin() {
   }

   public ResourceLocation getPluginUid() {
      return UID;
   }

   public void registerGuiHandlers(IGuiHandlerRegistration registration) {
      registration.addGuiContainerHandler(DragonScreen.class, new DragonMaidJeiPlugin.SidebarHandler());
      registration.addGuiContainerHandler(KnowledgeScreen.class, new DragonMaidJeiPlugin.SidebarHandler());
      registration.addGuiContainerHandler(AccessoryScreen.class, new DragonMaidJeiPlugin.SidebarHandler());
   }

   private static final class SidebarHandler<T extends AbstractContainerScreen<?>> implements IGuiContainerHandler<T> {
      private SidebarHandler() {
      }

      public List<Rect2i> getGuiExtraAreas(T screen) {
         int left = Integer.MAX_VALUE;
         int top = Integer.MAX_VALUE;
         int right = Integer.MIN_VALUE;
         int bottom = Integer.MIN_VALUE;

         for(GuiEventListener child : screen.children()) {
            if (child instanceof DragonScreenTabs.PageButton button) {
               if (button.visible) {
                  left = Math.min(left, button.getX());
                  top = Math.min(top, button.getY());
                  right = Math.max(right, button.getX() + button.getWidth());
                  bottom = Math.max(bottom, button.getY() + button.getHeight());
               }
            }
         }

         return left == Integer.MAX_VALUE ? List.of() : List.of(new Rect2i(left, top, right - left, bottom - top));
      }
   }
}
