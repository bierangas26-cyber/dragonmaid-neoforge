package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.AccessoryMenu;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class AccessoryScreen extends AbstractContainerScreen<AccessoryMenu> {
   private static final String[] PICKUP_KEYS = new String[]{"all", "off", "matching"};
   private Button knowledge;
   private Button transform;
   private Button pickup;

   public AccessoryScreen(AccessoryMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 252;
      this.imageHeight = 232;
   }

   protected void init() {
      super.init();
      this.leftPos = Math.max(0, (this.width - this.imageWidth - 66 - 2) / 2);
      this.topPos = Math.max(0, (this.height - this.imageHeight) / 2);
      int x = DragonScreenTabs.x(this.leftPos, this.imageWidth);
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 8, "button.dragonmaid.equipment", (b) -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 1)));
      this.knowledge = (Button)this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 32, "button.dragonmaid.knowledge", (b) -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 2)));
      this.addRenderableWidget(DragonScreenTabs.currentPage(x, this.topPos + 56, "button.dragonmaid.accessories"));
      this.transform = (Button)this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 96, "button.dragonmaid.to_human", (b) -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 3)));
      this.pickup = (Button)this.addRenderableWidget(DragonScreenTabs.button(this.leftPos + 176, this.topPos + 40, "button.dragonmaid.pickup.off", (b) -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 4)));
      this.updateButtons();
   }

   private void updateButtons() {
      this.knowledge.active = this.minecraft != null && DragonForms.canManage(((AccessoryMenu)this.menu).dragon(), this.minecraft.player);
      this.knowledge.setTooltip(this.knowledge.active ? null : Tooltip.create(Component.translatable("message.dragonmaid.cannot_manage")));
      DragonScreenTabs.updateTransform(this.transform, ((AccessoryMenu)this.menu).dragon());
      this.pickup.active = ((AccessoryMenu)this.menu).storageSlots() > 0;
      int mode = ((AccessoryMenu)this.menu).pickupMode();
      this.pickup.setMessage(Component.translatable("button.dragonmaid.pickup." + PICKUP_KEYS[mode >= 0 && mode < PICKUP_KEYS.length ? mode : 1]));
   }

   protected void containerTick() {
      super.containerTick();
      this.updateButtons();
   }

   protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
      DragonPanel.background(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
      g.fill(this.leftPos + 7, this.topPos + 17, this.leftPos + 73, this.topPos + 128, -13158601);
      g.fill(this.leftPos + 8, this.topPos + 18, this.leftPos + 72, this.topPos + 127, -15263977);
      EntityDragonBase dragon = ((AccessoryMenu)this.menu).dragon();
      if (dragon != null) {
         g.enableScissor(this.leftPos + 8, this.topPos + 18, this.leftPos + 72, this.topPos + 127);
         int size = DragonForms.isHumanoid(dragon) ? 31 : Math.max(1, (int)(6.8F / Math.max(0.4F, dragon.getScale())));
         InventoryScreen.renderEntityInInventoryFollowsMouse(g, this.leftPos + 40, this.topPos + 122, size, (float)(this.leftPos + 40 - mouseX), (float)(this.topPos + 70 - mouseY), dragon);
         g.disableScissor();
      }

      for(int index = 0; index < 5; ++index) {
         Slot slot = (Slot)((AccessoryMenu)this.menu).slots.get(index);
         int x = this.leftPos + slot.x;
         int y = this.topPos + slot.y;
         DragonPanel.gearSlot(g, x, y, index, !slot.hasItem());
      }

      g.drawManaged(() -> {
         for(int index = 5; index < 37; ++index) {
            Slot slot = (Slot)((AccessoryMenu)this.menu).slots.get(index);
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;
            if (!slot.isActive()) {
               DragonPanel.lockedSlot(g, x, y);
            } else if (index < 10) {
               DragonPanel.accessorySlot(g, x, y, !slot.hasItem());
            } else {
               DragonPanel.slot(g, x, y);
            }
         }

         for(int index = 37; index < 73; ++index) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(index);
            DragonPanel.slot(g, this.leftPos + slot.x, this.topPos + slot.y);
         }

         for(int index = 73; index < 75; ++index) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(index);
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;
            if (!slot.isActive()) {
               DragonPanel.lockedSlot(g, x, y);
            } else {
               DragonPanel.slot(g, x, y);
               if (!slot.hasItem()) {
                  drawHandOutline(g, x, y, index == 73);
               }
            }
         }

      });
   }

   private static void drawHandOutline(GuiGraphics g, int x, int y, boolean main) {
      int shade = -10329502;
      if (main) {
         for(int i = 2; i <= 12; ++i) {
            g.fill(x + i, y + 14 - i, x + i + 2, y + 16 - i, shade);
         }

         g.fill(x + 3, y + 8, x + 5, y + 10, shade);
         g.fill(x + 7, y + 12, x + 9, y + 14, shade);
      } else {
         g.fill(x + 3, y + 2, x + 13, y + 4, shade);
         g.fill(x + 3, y + 4, x + 5, y + 10, shade);
         g.fill(x + 11, y + 4, x + 13, y + 10, shade);
         g.fill(x + 5, y + 10, x + 7, y + 12, shade);
         g.fill(x + 9, y + 10, x + 11, y + 12, shade);
         g.fill(x + 7, y + 12, x + 9, y + 14, shade);
      }

   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      g.drawString(this.font, this.title, 8, 6, 4210752, false);
      Component inventoryName = Component.translatable("label.dragonmaid.dragon_storage").append(" \u00b7 " + ((AccessoryMenu)this.menu).storageSlots() + " / 27");
      DragonPanel.centered(g, this.font, inventoryName, 162, 63, 160, 4210752);
      g.drawString(this.font, this.playerInventoryTitle, 82, 138, 4210752, false);
      DragonPanel.centered(g, this.font, Component.translatable("label.dragonmaid.accessory_knowledge", new Object[]{((AccessoryMenu)this.menu).knowledgeLevel()}), 40, 141, 64, 4210752);
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      this.renderBackground(g);
      super.render(g, mouseX, mouseY, partial);
      this.renderTooltip(g, mouseX, mouseY);

      for(int i = ((AccessoryMenu)this.menu).unlockedSlots(); i < 5; ++i) {
         Slot slot = ((AccessoryMenu)this.menu).getSlot(5 + i);
         if (DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
            g.renderTooltip(this.font, Component.translatable("label.dragonmaid.accessory_locked"), mouseX, mouseY);
         }
      }

      for(int i = ((AccessoryMenu)this.menu).storageSlots(); i < 27; ++i) {
         Slot slot = ((AccessoryMenu)this.menu).getSlot(10 + i);
         if (DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
            g.renderTooltip(this.font, Component.translatable("label.dragonmaid.storage_locked"), mouseX, mouseY);
         }
      }

      for(int i = 73; i < 75; ++i) {
         Slot slot = ((AccessoryMenu)this.menu).getSlot(i);
         if (!slot.hasItem() && DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
            MutableComponent hint = Component.translatable(i == 73 ? "label.dragonmaid.hand_weapon" : "label.dragonmaid.hand_shield");
            if (!slot.isActive()) {
               hint.append(" \u00b7 ").append(Component.translatable("label.dragonmaid.hands_locked"));
            }

            g.renderTooltip(this.font, hint, mouseX, mouseY);
         }
      }

   }
}
