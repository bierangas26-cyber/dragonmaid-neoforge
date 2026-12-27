package com.example.dragonmaid.client;

import com.example.dragonmaid.item.TrinityDragonGemItem;
import com.example.dragonmaid.mixin.client.CreativeGemSlotAccessor;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.GemModeMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class GemModeInput {
   private static Screen consumed;

   public GemModeInput() {
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
      if (event.getButton() == 1 && Screen.hasShiftDown()) {
         Screen var2 = event.getScreen();
         if (var2 instanceof AbstractContainerScreen) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen)var2;
            if (toggle(screen, event.getMouseX(), event.getMouseY())) {
               consumed = screen;
               event.setCanceled(true);
            }

            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
      if (event.getButton() == 1 && consumed != null) {
         if (event.getScreen() == consumed) {
            event.setCanceled(true);
         }

         consumed = null;
      }

   }

   public static boolean toggle(AbstractContainerScreen<?> screen, double x, double y) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && !player.isSpectator()) {
         AbstractContainerMenu menu = screen.getMenu();
         if (menu.getCarried().getItem() instanceof TrinityDragonGemItem) {
            if (screen instanceof CreativeModeInventoryScreen) {
               TrinityDragonGemItem.toggleMode(menu.getCarried());
            } else {
               DragonNetwork.CHANNEL.sendToServer(new GemModeMessage(menu.containerId, -1, menu.getCarried().copy()));
            }

            return true;
         } else {
            Slot slot = null;

            for(Slot candidate : menu.slots) {
               if (candidate.isActive() && x >= (double)(screen.getGuiLeft() + candidate.x - 1) && x < (double)(screen.getGuiLeft() + candidate.x + 17) && y >= (double)(screen.getGuiTop() + candidate.y - 1) && y < (double)(screen.getGuiTop() + candidate.y + 17)) {
                  slot = candidate;
                  break;
               }
            }

            if (slot != null && slot.getItem().getItem() instanceof TrinityDragonGemItem) {
               int id = slot.index;
               int menuId = menu.containerId;
               if (screen instanceof CreativeModeInventoryScreen) {
                  Slot var10000;
                  if (slot instanceof CreativeGemSlotAccessor) {
                     CreativeGemSlotAccessor wrapper = (CreativeGemSlotAccessor)slot;
                     var10000 = wrapper.dragonmaid$realGemSlot();
                  } else {
                     var10000 = slot;
                  }

                  Slot real = var10000;
                  if (real.container != player.getInventory()) {
                     ItemStack preview = slot.getItem().copy();
                     TrinityDragonGemItem.toggleMode(preview);
                     slot.set(preview);
                     return true;
                  }

                  id = -1;

                  for(Slot actual : player.inventoryMenu.slots) {
                     if (actual.container == real.container && actual.getContainerSlot() == real.getContainerSlot()) {
                        id = actual.index;
                        break;
                     }
                  }

                  if (id < 0) {
                     return false;
                  }

                  menuId = player.inventoryMenu.containerId;
               }

               DragonNetwork.CHANNEL.sendToServer(new GemModeMessage(menuId, id, slot.getItem().copy()));
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }
}
