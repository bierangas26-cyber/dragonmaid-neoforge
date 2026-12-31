package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.network.CombatListMessages;
import com.example.dragonmaid.network.DragonNetwork;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CombatSettingsScreen extends Screen {
   private static final int PANEL_WIDTH = 250;
   private static final int PANEL_HEIGHT = 202;
   private static final int INK = 2437699;
   private static final Identifier ATLAS = PartnerArt.asset("combat_lists");
   private static final ItemStack TITLE_ICON = new ItemStack(Items.IRON_SWORD);
   private static final CombatLists.Rule[] TABS = new CombatLists.Rule[]{CombatLists.Rule.ATTACK, CombatLists.Rule.COUNTER, CombatLists.Rule.NEVER};
   private static final CombatCatalog.Group[] GROUPS = CombatCatalog.Group.values();
   private final Supplier<DragonBaseEntity> dragon;
   final Screen parent;
   private final CombatLists lists = new CombatLists();
   private CombatCatalog catalog;
   private List<CombatCatalog.Entry> results = List.of();
   private int left;
   private int top;
   private int menuId;
   private int scroll;
   private int filter;
   private int menuScroll;
   private int modIndex;
   private int dragOffset = -1;
   private CombatLists.Rule tab = CombatLists.Rule.ATTACK;
   private CombatCatalog.Group category = CombatCatalog.Group.ALL;
   private boolean adding;
   private boolean requested;
   private boolean denied;
   private boolean draggingMenu;
   private EditBox search;
   private int mx;
   private int my;
   private List<Component> tip;

   CombatSettingsScreen(Screen parent, Supplier<DragonBaseEntity> dragon) {
      super(Component.translatable("menu.dragonmaid.combat_list"));
      this.parent = parent;
      this.dragon = dragon;
   }

   protected void init() {
      this.left = (this.width - 250 - 66 - 2) / 2;
      this.top = (this.height - 202) / 2;
      int tabsX = DragonScreenTabs.x(this.left, 250);
      List<DragonScreenTabs.PageButton> sourceTabs = this.parent
         .children()
         .stream()
         .filter(DragonScreenTabs.PageButton.class::isInstance)
         .map(DragonScreenTabs.PageButton.class::cast)
         .toList();

      for (DragonScreenTabs.PageButton source : sourceTabs) {
         if (source.getMessage().equals(this.title)) {
            int sourceTop = source.getY() - 128;

            for (DragonScreenTabs.PageButton other : sourceTabs) {
               if (other.getX() == source.getX() && other != source) {
                  this.addRenderableWidget(other.copyForNavigation(tabsX, this.top + other.getY() - sourceTop, this::onClose));
               }
            }
            break;
         }
      }

      this.addRenderableWidget(DragonScreenTabs.currentPage(tabsX, this.top + 128, "menu.dragonmaid.combat_list"));
      String old = this.search == null ? "" : this.search.getValue();
      this.search = new EditBox(this.font, this.left + 26, this.top + 72, 194, 12, text("search"));
      this.search.setMaxLength(256);
      this.search.setBordered(false);
      this.search.setTextColor(0xFF405F75);
      this.search.setValue(old);
      this.search.setResponder(s -> this.refresh(true));
      this.addWidget(this.search);
      if (!this.requested && this.minecraft.player != null && this.dragon.get() != null) {
         this.requested = true;
         this.menuId = this.minecraft.player.containerMenu.containerId;
         this.send(CombatListMessages.Action.READ, null, null);
      }
   }

   public static void receive(CombatListMessages.View message) {
      if (Minecraft.getInstance().screen instanceof CombatSettingsScreen ui
         && ui.menuId == message.menuId()
         && ui.dragon.get() != null
         && message.uuid().equals(ui.dragon.get().getUUID())) {
         ui.denied = !message.valid();
         if (ui.denied) {
            ui.catalog = null;
            ui.filter = 0;
            ui.dragOffset = -1;
            return;
         }

         ui.lists.load(message.data());
         ui.catalog = new CombatCatalog(ui.lists);
         ui.refresh(true);
         return;
      }
   }

   private void send(CombatListMessages.Action action, Identifier id, CombatLists.Rule rule) {
      DragonNetwork.CHANNEL.sendToServer(new CombatListMessages.Edit(this.menuId, this.dragon.get().getUUID(), action, id, rule));
   }

   private int rows() {
      return this.adding ? 5 : 4;
   }

   private int limit() {
      return Math.max(0, this.results.size() - this.rows());
   }

   private int menuLimit() {
      return this.filter == 2 ? Math.max(0, this.catalog.mods.size() + 1 - 6) : 0;
   }

   private void refresh(boolean reset) {
      if (this.catalog != null) {
         this.results = this.catalog
            .search(
               this.search.getValue(), this.category, this.modIndex == 0 ? null : this.catalog.mods.get(this.modIndex - 1), this.lists, this.tab, this.adding
            );
         this.scroll = reset ? 0 : Math.min(this.scroll, this.limit());
      }
   }

   private void page(boolean add) {
      this.adding = add;
      this.filter = 0;
      if (add) {
         this.category = CombatCatalog.Group.ALL;
         this.modIndex = 0;
      }

      this.search.setValue("");
      this.refresh(true);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      this.minecraft.popGuiLayer();
   }

   public void tick() {
      if (this.dragon.get() == null || this.minecraft.player == null || this.minecraft.player.containerMenu.containerId != this.menuId) {
         this.onClose();
      }
   }

   private static Component text(String key, Object... args) {
      return Component.translatable("text.dragonmaid.combat." + key, args);
   }

   private static Component label(CombatLists.Rule rule) {
      return text(rule.name().toLowerCase(Locale.ROOT));
   }

   private Component option(int menu, int index) {
      if (menu == 1) {
         return text("group." + GROUPS[index].name().toLowerCase(Locale.ROOT));
      } else {
         return (Component)(index == 0 ? text("mods") : Component.literal(CombatCatalog.modName(this.catalog.mods.get(index - 1))));
      }
   }

   private boolean over(int x, int y, int w, int h) {
      return this.mx >= x && this.mx < x + w && this.my >= y && this.my < y + h;
   }

   private boolean hot(int x, int y, int w, int h) {
      return this.filter == 0 && this.over(x, y, w, h);
   }

   private void slice(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
      g.blit(RenderPipelines.GUI_TEXTURED, ATLAS, this.left + x, this.top + y, (float)u, (float)v, w, h, 256, 480);
   }

   private void center(GuiGraphicsExtractor g, Component c, int x, int y, int width, int color) {
      DragonPanel.centered(g, this.font, c, this.left + x, this.top + y, width, color);
   }

   private void line(GuiGraphicsExtractor g, String s, int x, int y, int width, int color) {
      if (this.font.width(s) > width) {
         s = this.font.plainSubstrByWidth(s, width - this.font.width("\u2026")) + "\u2026";
      }

      g.text(this.font, s, this.left + x, this.top + y, 0xFF000000 | color, false);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      this.mx = mouseX - this.left;
      this.my = mouseY - this.top;
      this.tip = null;
      super.extractRenderState(g, mouseX, mouseY, partial);
      PartnerArt.image(g, PartnerArt.of(this.dragon.get()).companion, this.left, this.top, 250, 202);
      PartnerArt.heading(g, this.font, this.left, this.top, 250, this.adding ? text("add") : this.title, TITLE_ICON, this.dragon.get());
      if (this.catalog == null) {
         this.center(g, text(this.denied ? "denied" : "loading"), 125, 99, 225, 2437699);
      } else {
         if (this.adding) {
            this.renderAdd(g);
         } else {
            this.renderTabs(g);
         }

         this.slice(g, 9, 67, 0, this.search.isFocused() ? 178 : 157, 232, 19);
         this.slice(g, 224, 69, 234, this.search.getValue().isEmpty() ? 199 : (this.hot(224, 69, 16, 15) ? 178 : 157), 16, 15);
         if (this.search.getValue().isEmpty() && !this.search.isFocused()) {
            this.line(g, text("search").getString(), 26, 72, 194, 5400955);
         }

         this.search.extractRenderState(g, mouseX, mouseY, partial);
         this.slice(g, 8, 97, 0, 282, 234, 14);
         this.line(g, text("entity").getString(), 13, 100, 50, 2437699);
         this.line(g, text("id").getString(), 69, 100, 117, 2437699);
         this.center(g, text(this.adding ? "action" : "remove"), 212, 100, 42, 2437699);
         if (this.results.isEmpty()) {
            this.center(g, text(!this.adding && this.search.getValue().isBlank() ? "empty" : "none"), 125, this.adding ? 144 : 137, 220, 2437699);
         }

         for (int i = 0; i < this.rows() && this.scroll + i < this.results.size(); i++) {
            this.renderRow(g, i);
         }

         if (this.limit() > 0) {
            this.renderBar(g, 235, 111, this.rows() * 15, this.scroll, this.limit(), false);
         } else if (!this.results.isEmpty() && !this.adding) {
            this.slice(g, 235, 111, 251, 236, 5, 60);
         }

         if (this.filter != 0) {
            this.renderFilter(g);
         } else if (this.tip != null) {
            g.setComponentTooltipForNextFrame(this.font, this.tip, mouseX, mouseY);
         }
      }
   }

   private void renderTabs(GuiGraphicsExtractor g) {
      boolean hover = this.hot(10, 28, 230, 15);
      this.slice(g, 11, 30, (this.lists.exclusive() ? 194 : 152) + (hover ? 14 : 0), 80, 12, 12);
      this.line(g, text("exclusive").getString(), 28, 32, 211, 2437699);
      if (hover) {
         this.tip = List.of(text("exclusive.tip"));
      }

      for (int i = 0; i < 3; i++) {
         int x = 8 + i * 57;
         boolean selected = this.tab == TABS[i];
         boolean h = this.hot(x, 45, 54, 18);
         this.slice(g, x, 45, (selected ? 112 : 0) + (h ? 56 : 0), i * 20, 54, 18);
         this.center(g, label(TABS[i]), x + 33, 50, 39, selected ? 16777215 : 2437699);
         if (h) {
            this.tip = List.of(text(TABS[i].name().toLowerCase(Locale.ROOT) + ".tip"));
         }
      }

      this.slice(g, 179, 45, this.hot(179, 45, 63, 18) ? 65 : 0, 60, 63, 18);
      this.center(g, text("add"), 216, 50, 48, 16777215);
      this.slice(g, 15, 174, 0, 451, 220, 2);
      int w = Math.min(202, this.font.width(text("safe")));
      this.slice(g, 125 - (w + 14) / 2, 179, 174, 236, 10, 10);
      this.center(g, text("safe"), 132, 180, 202, 2437699);
   }

   private void renderAdd(GuiGraphicsExtractor g) {
      this.slice(g, 10, 28, this.hot(10, 28, 48, 15) ? 50 : 0, 80, 48, 15);
      this.center(g, text("back"), 40, 31, 31, 2437699);
      Component title = text("to", label(this.tab));
      int w = Math.min(154, this.font.width(title));
      this.slice(g, 238 - w - 14, 30, 187 + 12 * (this.tab.ordinal() - 1), 236, 10, 10);
      this.center(g, title, 238 - w / 2, 31, 154, 2437699);

      for (int i = 1; i <= 2; i++) {
         int x = i == 1 ? 9 : 127;
         this.slice(g, x, 45, this.filter == i ? 116 : 0, this.over(x, 45, 114, 18) ? 117 : 97, 114, 18);
         String name = this.option(i, i == 1 ? this.category.ordinal() : this.modIndex).getString();
         this.line(g, name, x + 7, 50, 87, this.filter == i ? 16777215 : 2437699);
         if (this.hot(x, 45, 114, 18) && this.font.width(name) > 87) {
            this.tip = List.of(Component.literal(name));
         }
      }
   }

   private void renderRow(GuiGraphicsExtractor g, int i) {
      int y = 111 + 15 * i;
      CombatCatalog.Entry e = this.results.get(this.scroll + i);
      CombatLists.Rule old = this.lists.entries().getOrDefault(e.id(), CombatLists.Rule.DEFAULT);
      boolean hover = this.hot(8, y, 227, 15);
      boolean move = this.adding && old != CombatLists.Rule.DEFAULT && old != this.tab;
      boolean action = hover && (move ? this.over(191, y + 1, 42, 13) : this.over(203, y + 1, 18, 13));
      this.slice(g, 8, y, 0, hover ? 332 : (i % 2 == 0 ? 298 : 315), 234, 15);
      this.line(g, e.name(), 13, y + 3, 48, 2437699);
      this.line(g, e.id().toString(), 69, y + 3, 117, 4282735);
      if (move) {
         this.slice(g, 191, y + 1, action ? 44 : 0, 236 + 15 * (old.ordinal() - 1), 42, 13);
         this.center(g, text("move"), 218, y + 3, 25, 2437699);
      } else {
         int u = !this.adding ? 62 : (old == this.tab ? 164 : 0);
         this.slice(g, 203, y + 1, u + (action && u != 164 ? 20 : 0), 221, 18, 13);
      }

      if (action) {
         this.tip = List.of(
            !this.adding
               ? text("remove.tip")
               : (move ? text("move.tip", label(old), label(this.tab)) : (old == this.tab ? text("already") : text("to", label(this.tab))))
         );
      } else if (hover) {
         this.tip = List.of(Component.literal(e.name()), Component.literal(e.id().toString()), Component.literal(e.mod()));
      }
   }

   private void renderBar(GuiGraphicsExtractor g, int x, int y, int height, int pos, int max, boolean menu) {
      int h = Math.min(height, 75);
      this.slice(g, x, y, 243, 236, 6, h);
      if (height > h) {
         this.slice(g, x, y + h, 243, 311 - (height - h), 6, height - h);
      }

      int offset = (height - 15) * pos / max;
      boolean glow = this.filter != 0 == menu && this.over(x, y + offset, 6, 15);
      this.slice(g, x, y + offset, glow ? 153 : 145, 236, 6, 15);
   }

   private int filterX() {
      return this.filter == 1 ? 9 : 127;
   }

   private int optionCount() {
      return this.filter == 1 ? GROUPS.length : this.catalog.mods.size() + 1;
   }

   private void renderFilter(GuiGraphicsExtractor g) {
      int x = this.filterX();
      this.slice(g, x, 63, 0, 349, 114, 100);

      for (int i = 0; i < 6 && this.menuScroll + i < this.optionCount(); i++) {
         int y = 65 + i * 16;
         int index = i + this.menuScroll;
         boolean selected = index == (this.filter == 1 ? this.category.ordinal() : this.modIndex);
         boolean hover = this.over(x + 2, y, 102, 16);
         this.slice(g, x + 2, y, 118, selected ? 386 : (hover ? 368 : 350), 109, 16);
         String label = this.option(this.filter, index).getString();
         this.line(g, label, x + 7, y + 4, 85, 2437699);
         if (hover && this.font.width(label) > 85) {
            this.tip = List.of(Component.literal(label));
         }
      }

      if (this.menuLimit() > 0) {
         this.renderBar(g, x + 104, 66, 92, this.menuScroll, this.menuLimit(), true);
      }

      if (this.tip != null) {
         g.setComponentTooltipForNextFrame(this.font, this.tip, this.left + this.mx, this.top + this.my);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double x = event.x(), y = event.y();
      int button = event.button();
      this.mx = (int)x - this.left;
      this.my = (int)y - this.top;
      if (button != 0 || this.catalog == null) {
         return super.mouseClicked(event, doubleClick);
      } else if (this.filter != 0) {
         if (this.menuLimit() > 0 && this.over(this.filterX() + 104, 66, 6, 92)) {
            return this.startDrag(true);
         } else {
            if (this.over(this.filterX() + 2, 65, 109, 96)) {
               int index = (this.my - 65) / 16 + this.menuScroll;
               if (index < this.optionCount()) {
                  if (this.filter == 1) {
                     this.category = GROUPS[index];
                  } else {
                     this.modIndex = index;
                  }

                  this.refresh(true);
               }
            }

            this.filter = 0;
            return true;
         }
      } else if (this.over(224, 69, 16, 15)) {
         this.search.setValue("");
         this.setFocused(this.search);
         return true;
      } else if (this.over(9, 67, 232, 19)) {
         this.setFocused(this.search);
         this.search.mouseClicked(event, doubleClick);
         return true;
      } else {
         this.setFocused(null);
         if (this.adding) {
            if (this.over(10, 28, 48, 15)) {
               this.page(false);
               return true;
            }

            if (this.over(9, 45, 114, 18) || this.over(127, 45, 114, 18)) {
               this.filter = this.mx < 127 ? 1 : 2;
               this.menuScroll = this.filter == 1 ? 0 : Math.min(this.modIndex, this.menuLimit());
               return true;
            }
         } else {
            if (this.over(10, 28, 230, 15)) {
               this.lists.exclusive(!this.lists.exclusive());
               this.send(this.lists.exclusive() ? CombatListMessages.Action.RESTRICT : CombatListMessages.Action.UNRESTRICT, null, null);
               return true;
            }

            if (this.over(179, 45, 63, 18)) {
               this.page(true);
               return true;
            }

            for (int i = 0; i < 3; i++) {
               if (this.over(8 + 57 * i, 45, 54, 18)) {
                  this.tab = TABS[i];
                  this.refresh(true);
                  return true;
               }
            }
         }

         if (this.limit() > 0 && this.over(235, 111, 6, this.rows() * 15)) {
            return this.startDrag(false);
         } else if (!this.over(8, 111, 227, this.rows() * 15)) {
            return super.mouseClicked(event, doubleClick);
         } else {
            int ix = (this.my - 111) / 15;
            if (this.scroll + ix >= this.results.size()) {
               return true;
            } else {
               Identifier id = this.results.get(this.scroll + ix).id();
               CombatLists.Rule previous = this.lists.entries().getOrDefault(id, CombatLists.Rule.DEFAULT);
               if (this.adding && previous == this.tab) {
                  return true;
               } else {
                  boolean move = this.adding && previous != CombatLists.Rule.DEFAULT;
                  if (this.over(move ? 191 : 203, 112 + ix * 15, move ? 42 : 18, 13)) {
                     CombatLists.Rule next = this.adding ? this.tab : CombatLists.Rule.DEFAULT;
                     this.send(CombatListMessages.Action.SET, id, next);
                     this.lists.set(id, next);
                     this.refresh(false);
                  }

                  return true;
               }
            }
         }
      }
   }

   private boolean startDrag(boolean menu) {
      this.draggingMenu = menu;
      int offset = menu ? this.my - 66 - 77 * this.menuScroll / this.menuLimit() : this.my - 111 - (this.rows() - 1) * 15 * this.scroll / this.limit();
      this.dragOffset = offset >= 0 && offset < 15 ? offset : 7;
      this.drag(this.my);
      return true;
   }

   private void drag(int y) {
      if (this.draggingMenu) {
         this.menuScroll = Mth.clamp(Math.round((float)((y - 66 - this.dragOffset) * this.menuLimit()) / 77.0F), 0, this.menuLimit());
      } else {
         this.scroll = Mth.clamp(Math.round((float)((y - 111 - this.dragOffset) * this.limit()) / ((float)(this.rows() - 1) * 15.0F)), 0, this.limit());
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      double y = event.y();
      if (this.dragOffset < 0) {
         return super.mouseDragged(event, dx, dy);
      } else {
         this.drag((int)y - this.top);
         return true;
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragOffset = -1;
      return super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(double x, double y, double horizontal, double delta) {
      int step = -((int)Math.signum(delta));
      if (this.filter != 0) {
         this.menuScroll = Mth.clamp(this.menuScroll + step, 0, this.menuLimit());
      } else {
         this.scroll = Mth.clamp(this.scroll + step, 0, this.limit());
      }

      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (key == 256) {
         if (this.filter != 0) {
            this.filter = 0;
         } else if (this.adding) {
            this.page(false);
         } else {
            this.onClose();
         }

         return true;
      } else {
         return super.keyPressed(event);
      }
   }
}
