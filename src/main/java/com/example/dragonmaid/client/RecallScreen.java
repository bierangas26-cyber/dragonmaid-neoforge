package com.example.dragonmaid.client;

import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.menu.RecallMenu;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.RecallRequestMessage;
import com.example.dragonmaid.network.RecallRosterMessage;
import com.example.dragonmaid.recall.RecallCosts;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;

public final class RecallScreen extends AbstractContainerScreen<RecallMenu> {
   private final List<Button> rows = new ArrayList();
   private Button previous;
   private Button next;
   private Button recall;
   private UUID selected;
   private int confirmedCost = -1;

   public RecallScreen(RecallMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 320;
      this.imageHeight = 234;
   }

   public static void receive(RecallRosterMessage message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         AbstractContainerMenu screen = mc.player.containerMenu;
         if (screen instanceof RecallMenu) {
            RecallMenu menu = (RecallMenu)screen;
            if (menu.containerId == message.menuId()) {
               menu.roster = message;
               Screen var4 = mc.screen;
               if (var4 instanceof RecallScreen) {
                  RecallScreen screenR684 = (RecallScreen)var4;
                  if (screenR684.menu == menu) {
                     screenR684.updateRows();
                  }
               }
            }
         }
      }

   }

   protected void init() {
      super.init();
      this.rows.clear();

      for(int i = 0; i < 6; ++i) {
         final int index = i;
         this.rows.add((Button)this.addRenderableWidget(new Button(this.leftPos + 8, this.topPos + 36 + i * 23, 120, 21, Component.empty(), (b) -> {
            if (((RecallMenu)this.menu).roster != null && index < ((RecallMenu)this.menu).roster.rows().size()) {
               this.selected = ((RecallRosterMessage.Row)((RecallMenu)this.menu).roster.rows().get(index)).id();
               this.confirmedCost = -1;
               this.updateRows();
            }

         }, (narration) -> (MutableComponent)narration.get()) {
            protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
               int x = this.getX();
               int y = this.getY();
               RecallRosterMessage.Row row = (RecallRosterMessage.Row)((RecallMenu)RecallScreen.this.menu).roster.rows().get(index);
               boolean chosen = row.id().equals(RecallScreen.this.selected);
               g.fill(x, y, x + this.width, y + this.height, -5393752);
               g.fill(x + 1, y + 1, x + this.width - 1, y + this.height - 1, this.isHoveredOrFocused() ? -4470083 : (chosen ? -5390673 : -2893872));
               if (chosen) {
                  g.fill(x + 1, y + 1, x + 3, y + this.height - 1, -10913434);
               }

               g.drawString(RecallScreen.this.font, this.getMessage(), x + 7, y + 7, 3161397, false);
            }
         }));
      }

      this.previous = (Button)this.addRenderableWidget(DragonPanel.button(this.leftPos + 8, this.topPos + 182, 22, 20, Component.literal("<"), (b) -> this.page(0)));
      this.next = (Button)this.addRenderableWidget(DragonPanel.button(this.leftPos + 106, this.topPos + 182, 22, 20, Component.literal(">"), (b) -> this.page(1)));
      this.addRenderableWidget(DragonPanel.button(this.leftPos + 8, this.topPos + 207, 120, 20, tr("refresh"), (b) -> this.page(2)));
      this.recall = (Button)this.addRenderableWidget(DragonPanel.button(this.leftPos + 140, this.topPos + 182, 172, 20, tr("recall"), (b) -> this.confirm()));
      this.updateRows();
   }

   private void page(int action) {
      this.confirmedCost = -1;
      if (this.minecraft != null && this.minecraft.gameMode != null) {
         this.minecraft.gameMode.handleInventoryButtonClick(((RecallMenu)this.menu).containerId, action);
      }

   }

   private RecallRosterMessage.Row selectedRow() {
      return ((RecallMenu)this.menu).roster == null ? null : (RecallRosterMessage.Row)((RecallMenu)this.menu).roster.rows().stream().filter((row) -> row.id().equals(this.selected)).findFirst().orElse(null);
   }

   private void confirm() {
      RecallRosterMessage.Row row = this.selectedRow();
      if (row != null && row.cost() >= 0 && !((RecallMenu)this.menu).roster.pending()) {
         if (this.confirmedCost != row.cost()) {
            this.confirmedCost = row.cost();
            this.updateRows();
         } else {
            DragonNetwork.CHANNEL.sendToServer(new RecallRequestMessage(((RecallMenu)this.menu).containerId, row.id(), this.confirmedCost));
            this.confirmedCost = -1;
            this.recall.active = false;
         }
      }
   }

   private void updateRows() {
      if (!this.rows.isEmpty()) {
         RecallRosterMessage roster = ((RecallMenu)this.menu).roster;
         if (roster != null && this.selectedRow() == null) {
            this.selected = roster.rows().isEmpty() ? null : ((RecallRosterMessage.Row)roster.rows().get(0)).id();
            this.confirmedCost = -1;
         }

         for(int i = 0; i < this.rows.size(); ++i) {
            Button b = (Button)this.rows.get(i);
            b.visible = roster != null && i < roster.rows().size();
            if (b.visible) {
               RecallRosterMessage.Row row = (RecallRosterMessage.Row)roster.rows().get(i);
               b.setMessage(Component.literal(this.font.plainSubstrByWidth(displayName(row), 106)));
               b.setTooltip(Tooltip.create(Component.literal(displayName(row))));
            }
         }

         this.previous.active = roster != null && roster.page() > 0;
         this.next.active = roster != null && roster.page() + 1 < roster.pages();
         RecallRosterMessage.Row row = this.selectedRow();
         if (row != null && row.cost() != this.confirmedCost) {
            this.confirmedCost = -1;
         }

         this.recall.active = row != null && row.cost() >= 0 && !roster.pending();
         this.recall.setMessage(row != null && this.confirmedCost >= 0 ? tr("confirm", this.font.plainSubstrByWidth(displayName(row), 100)) : tr("recall"));
      }
   }

   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      DragonPanel.background(graphics, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
      DragonPanel.section(graphics, this.leftPos + 5, this.topPos + 4, this.imageWidth - 10, 19);
      DragonPanel.section(graphics, this.leftPos + 7, this.topPos + 25, 122, 154);
      DragonPanel.section(graphics, this.leftPos + 138, this.topPos + 25, 176, 154);
      DragonPanel.section(graphics, this.leftPos + 139, this.topPos + 205, 174, 23);
   }

   protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
      g.renderFakeItem(((Item)ModItems.DRAGON_RECALL_ALTAR.get()).getDefaultInstance(), 8, 5);
      g.drawString(this.font, this.title, 28, 10, 3161397, false);
      if (this.minecraft.player != null) {
         Component balance = tr("balance", RecallCosts.availablePoints(this.minecraft.player));
         DragonPanel.centered(g, this.font, balance, 246, 10, 128, 4941398);
      }

      RecallRosterMessage roster = ((RecallMenu)this.menu).roster;
      g.drawString(this.font, tr("companions"), 12, 27, 4215881, false);
      if (roster == null || roster.rows().isEmpty()) {
         g.drawWordWrap(this.font, tr("empty"), 12, 38, 120, 5592405);
      }

      if (roster != null) {
         DragonPanel.centered(g, this.font, tr("page", roster.page() + 1, roster.pages()), 68, 188, 66, 4213317);
      }

      RecallRosterMessage.Row row = this.selectedRow();
      if (row != null) {
         g.drawString(this.font, this.font.plainSubstrByWidth(displayName(row), 170), 142, 29, 2236962, false);
         String entityKey = "entity." + row.type().replace(':', '.');
         g.drawString(this.font, Component.translatable(entityKey), 142, 45, 4473924, false);
         this.line(g, tr(row.male() ? "male" : "female").append(" \u00b7 ").append(tr(row.humanoid() ? "humanoid" : "dragon")), 59);
         this.line(g, tr("state." + row.state().name().toLowerCase(Locale.ROOT)).append(row.injured() ? Component.literal(" \u00b7 ").append(tr("state.injured")) : Component.empty()), 73);
         this.line(g, tr("age", row.ageTicks() / 24000), 91);
         this.line(g, tr("knowledge", row.knowledgeLevel(), row.knowledge()), 105);
         g.drawString(this.font, "UID", 142, 118, 7829367, false);
         String uuid = row.id().toString();
         g.drawString(this.font, uuid.substring(0, 18), 142, 128, 7829367, false);
         g.drawString(this.font, uuid.substring(18), 142, 138, 7829367, false);
         if (row.cost() >= 0) {
            this.line(g, tr("cost", row.cost()), 153);
         }

         this.line(g, distance(row), 165);
      } else {
         this.line(g, tr("select"), 40);
      }

      if (roster != null) {
         g.drawWordWrap(this.font, (FormattedText)(roster.pending() ? tr("pending") : roster.status()), 142, 209, 170, 5592405);
      }

   }

   private static String displayName(RecallRosterMessage.Row row) {
      return row.name().isBlank() ? tr("unnamed").getString() : row.name();
   }

   private static Component distance(RecallRosterMessage.Row row) {
      if (row.distance() == -1) {
         return tr(row.lastKnown() ? "distance_recorded_dimension" : "distance_dimension");
      } else {
         return row.distance() < 0 ? tr("distance_unknown") : tr(row.lastKnown() ? "distance_recorded" : "distance_current", row.distance());
      }
   }

   private void line(GuiGraphics graphics, Component text, int y) {
      graphics.drawString(this.font, this.font.plainSubstrByWidth(text.getString(), 170), 142, y, 4473924, false);
   }

   public void render(GuiGraphics graphics, int x, int y, float partialTick) {
      this.renderBackground(graphics);
      super.render(graphics, x, y, partialTick);
      this.renderTooltip(graphics, x, y);
   }

   private static MutableComponent tr(String suffix, Object... args) {
      return Component.translatable("screen.dragonmaid.recall." + suffix, args);
   }
}
