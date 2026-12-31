package com.example.dragonmaid.client;

import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.WardrobeMessages;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public final class WardrobeScreen extends Screen {
   private final StarterCompanionScreen parent;
   private final DragonBaseEntity dragon;
   private final String target;
   private final WardrobeControls.Camera camera;
   private final Identifier wings;
   private final Identifier trim;
   private final Identifier gem;
   private Appearance baseline;
   private Appearance draft;
   private Appearance beforeDetail;
   private Appearance.Slot detail;
   private int left;
   private int right;
   private int area;
   private int view;
   private int footer;
   private int uses;
   private UUID token;
   private WardrobeScreen.Prompt prompt;
   private boolean pending;
   private int waiting;
   private int flash;
   private int detailTop;

   private WardrobeScreen(StarterCompanionScreen parent, DragonBaseEntity dragon, Appearance look, WardrobeControls.Camera camera) {
      super(WardrobeControls.text("title"));
      this.parent = parent;
      this.dragon = dragon;
      this.target = Appearance.key(dragon);
      this.camera = camera;
      this.baseline = this.draft = look.mergeWings(this.target);
      String species = FemaleDragonAssets.of(dragon).species;
      this.wings = WardrobeControls.icon(species + "_wings");
      this.trim = WardrobeControls.icon(species + "_trim");
      this.gem = WardrobeControls.icon(species + "_gem");
   }

   static WardrobeScreen choose(StarterCompanionScreen parent, DragonBaseEntity dragon, Appearance.Slot slot, WardrobeControls.Camera camera) {
      WardrobeScreen screen = new WardrobeScreen(parent, dragon, parent.draft.appearance, camera);
      screen.enter(slot);
      return screen;
   }

   public static void receive(WardrobeMessages.View message) {
      Minecraft mc = Minecraft.getInstance();
      WardrobeScreen current = mc.screen instanceof WardrobeScreen screen ? screen : null;
      if (message.mode() == WardrobeMessages.Mode.REJECTED) {
         if (current != null && message.token().equals(current.token)) {
            current.reject();
         }
      } else if (mc.level != null && mc.level.getEntity(message.id()) instanceof DragonBaseEntity dragon && dragon.getUUID().equals(message.dragon())) {
         Appearance.set(dragon, message.look());
         if (message.mode() != WardrobeMessages.Mode.SYNC) {
            if (message.mode() == WardrobeMessages.Mode.OPEN) {
               if (mc.screen != null && !(mc.screen instanceof WardrobeScreen)) {
                  return;
               }

               WardrobeScreen editor = new WardrobeScreen(null, dragon, message.look(), new WardrobeControls.Camera());
               editor.token = message.token();
               editor.uses = message.remaining();
               mc.setScreen(editor);
            } else if (current != null && current.dragon == dragon && current.pending) {
               current.baseline = current.draft = message.look().mergeWings(current.target);
               current.pending = false;
               current.token = message.token();
               current.uses = message.remaining();
               current.flash = 10;
               if (current.uses <= 0) {
                  mc.setScreen(null);
               } else {
                  current.rebuildWidgets();
               }
            }
         }
      }
   }

   private void reject() {
      if (this.minecraft.player != null) {
         this.minecraft.player.sendOverlayMessage(WardrobeControls.text("failed"));
      }

      this.minecraft.setScreen(null);
   }

   private boolean changed() {
      return this.draft.permittedChange(this.baseline, this.target);
   }

   private void enter(Appearance.Slot slot) {
      this.detail = slot;
      this.beforeDetail = this.draft;
      if (!this.camera.manual) {
         this.camera.aim(this.detail);
      }

      if (this.width > 0 && this.height > 0) {
         this.rebuildWidgets();
      }
   }

   private void select(Appearance.Slot slot, String id) {
      this.draft = this.draft.with(slot, id);
      if (!this.camera.manual) {
         this.camera.aim(slot);
      }

      this.rebuildWidgets();
   }

   private void exitDetail(boolean keep) {
      if (!keep) {
         this.draft = this.beforeDetail;
      }

      if (!this.camera.manual) {
         this.camera.aim(null);
      }

      if (this.parent != null) {
         if (keep) {
            this.parent.draft.appearance = this.draft;
         }

         this.minecraft.setScreen(this.parent);
      } else {
         this.detail = null;
         this.rebuildWidgets();
      }
   }

   private void send() {
      if (!this.pending && this.changed() && this.uses > 0) {
         this.prompt = null;
         this.pending = true;
         this.waiting = 0;
         this.rebuildWidgets();
         DragonNetwork.CHANNEL.sendToServer(new WardrobeMessages.Apply(this.token, this.draft));
      }
   }

   public void onClose() {
      if (!this.pending) {
         if (this.prompt != null) {
            this.prompt = null;
            this.rebuildWidgets();
         } else {
            if (this.detail != null ? this.draft.equals(this.beforeDetail) : !this.changed()) {
               if (this.detail != null) {
                  this.exitDetail(false);
               } else {
                  super.onClose();
               }
            } else {
               this.prompt = WardrobeScreen.Prompt.DISCARD;
               this.rebuildWidgets();
            }
         }
      }
   }

   public boolean isPauseScreen() {
      return this.parent != null;
   }

   public void tick() {
      if (this.flash > 0) {
         this.flash--;
      }

      if (this.parent != null) {
         this.dragon.tickCount++;
      } else {
         if (this.dragon.isRemoved()
            || !this.dragon.isAlive()
            || this.minecraft.level != this.dragon.level()
            || this.minecraft.player == null
            || !this.minecraft.player.isAlive()
            || this.pending && ++this.waiting > 100
            || !this.target.equals(Appearance.key(this.dragon))) {
            this.reject();
         }
      }
   }

   private Button button(int x, int y, int w, Component label, Runnable action) {
      return (Button)this.addRenderableWidget(new WardrobeControls.PartButton(x, y, w, 20, label, null, b -> action.run()));
   }

   protected void init() {
      int panel = Math.min(this.width - 20, 640);
      this.left = (this.width - panel) / 2;
      this.view = Math.max(86, panel * 35 / 100);
      this.right = this.left + this.view + 12;
      this.area = panel - this.view - 12;
      this.footer = this.height - 34;
      if (!this.pending) {
         if (this.prompt != null) {
            int mid = this.width / 2;
            int y = this.height / 2 + 15;
            this.setInitialFocus(this.button(mid - 130, y, 127, WardrobeControls.text("continue"), this::onClose));
            this.button(mid + 3, y, 127, WardrobeControls.text(this.prompt == WardrobeScreen.Prompt.LAST_USE ? "confirm" : "discard"), () -> {
               if (this.prompt == WardrobeScreen.Prompt.LAST_USE) {
                  this.send();
               } else {
                  this.prompt = null;
                  if (this.detail != null) {
                     this.exitDetail(false);
                  } else {
                     this.minecraft.setScreen(null);
                  }
               }
            });
         } else {
            if (this.detail != null) {
               List<String> choices = Appearance.options(this.detail, this.target);
               int half = (this.area - 5) / 2;
               int columns = choices.size() > 3 ? 2 : 1;
               final int cell = columns == 2 ? half : this.area;
               int rows = (choices.size() + columns - 1) / columns;
               this.detailTop = 58 + Math.max(0, (this.footer - 20 - 58 - 31 * rows) / 2);

               for (int i = 0; i < choices.size(); i++) {
                  String id = choices.get(i);
                  String name = id.isEmpty() ? null : Appearance.style(id).author();
                  final Component author = name == null ? WardrobeControls.text("author_default") : WardrobeControls.text("author", name);
                  final Component label = this.detail != Appearance.Slot.WING && this.detail != Appearance.Slot.CHEST
                     ? WardrobeControls.caption(this.detail, i, id, this.target, 0)
                     : WardrobeControls.text(id.isEmpty() ? "default_" + this.detail.key() : id.substring(id.indexOf(58) + 1));
                  var btn = this.addRenderableWidget(
                     new WardrobeControls.PartButton(
                        this.right + i % columns * (cell + 5),
                        this.detailTop + 31 * (i / columns),
                        cell,
                        28,
                        label.copy().append(" \u00b7 ").append(author),
                        null,
                        b -> this.select(this.detail, id)
                     ) {
                        @Override
                        protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
                           this.drawFrame(g);
                           int mid = this.getX() + this.getWidth() / 2;
                           DragonPanel.centered(g, WardrobeScreen.this.font, label, mid, this.getY() + 5, cell - 8, this.active ? 16777215 : -995448);
                           g.pose().pushMatrix();
                           g.pose().translate((float)mid, (float)(this.getY() + 16));
                           g.pose().scale(0.85F, 0.85F);
                           DragonPanel.centered(g, WardrobeScreen.this.font, author, 0, 0, cell - 8, -1842205);
                           g.pose().popMatrix();
                        }
                     }
                  );
                  btn.active = i != WardrobeControls.index(choices, this.draft.id(this.detail));
               }

               this.button(this.right, this.footer, half, WardrobeControls.text("back"), this::onClose);
               this.button(this.right + half + 5, this.footer, half, WardrobeControls.text("choose"), () -> this.exitDetail(true));
               this.button(this.left, this.footer, this.view, WardrobeControls.text("focus"), () -> this.camera.aim(this.detail));
            } else {
               int y = this.gridTop();
               int bottom = WardrobeControls.grid(this::addRenderableWidget, this.right, y, this.area, this.footer - y - 38, this.target, this.draft, this::select, this::enter);
               int creditsWidth = Math.min(this.area, 116);
               this.button(
                  this.right + (this.area - creditsWidth) / 2,
                  bottom + 5,
                  creditsWidth,
                  WardrobeControls.text("thanks"),
                  () -> this.minecraft.setScreen(new WardrobeThanksScreen(this))
               );
               int third = (this.area - 8) / 3;
               this.button(this.right, this.footer, third, WardrobeControls.text("reset"), () -> {
                  this.draft = Appearance.DEFAULT;
                  this.rebuildWidgets();
               }).active = !this.draft.resolved(this.target).parts().isEmpty();
               this.button(this.right + third + 4, this.footer, third, WardrobeControls.text("back"), this::onClose);
               this.button(this.right + 2 * third + 8, this.footer, third, WardrobeControls.text("apply"), () -> {
                  if (this.uses == 1) {
                     this.prompt = WardrobeScreen.Prompt.LAST_USE;
                     this.rebuildWidgets();
                  } else {
                     this.send();
                  }
               }).active = this.changed();
            }
         }
      }
   }

   private int gridTop() {
      return Math.max(60, this.height / 2 - (this.area < 263 ? 56 : 42));
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      double y = event.y();
      double x = event.x();
      int button = event.button();
      if (this.prompt == null && button == 0 && this.camera.contains(x, y)) {
         this.camera.drag(dx, dy);
         return true;
      } else {
         return super.mouseDragged(event, dx, dy);
      }
   }

   @Override
   public boolean mouseScrolled(double x, double y, double horizontal, double delta) {
      if (this.prompt == null && this.camera.contains(x, y)) {
         this.camera.wheel(delta);
         return true;
      } else {
         return super.mouseScrolled(x, y, horizontal, delta);
      }
   }

   private void line(GuiGraphicsExtractor g, int center, int y, int length) {
      g.fill(this.left, y, center - length, y + 1, -7176095);
      g.fill(center + length, y, this.width - this.left, y + 1, -7176095);
   }

   private Component identity() {
      int species = Appearance.species(this.dragon);
      return StarterCompanionScreen.text("color." + species + "." + Appearance.color(this.dragon))
         .copy()
         .append(" ")
         .append(StarterCompanionScreen.text("species." + species))
         .append(" \u00b7 ")
         .append(StarterCompanionScreen.text(this.dragon.isMale() ? "male" : "female"))
         .append(" \u00b7 ")
         .append(StarterCompanionScreen.text("stage", this.dragon.getDragonStage()));
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      if (this.parent != null) {
         super.extractBackground(g, mouseX, mouseY, partial);
      } else {
         g.fill(0, 0, this.width, this.height, -451340261);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      int mid = this.width / 2;
      int gap = this.font.width(this.title) / 2 + 8;
      int bottom = this.footer - 20;
      this.line(g, mid, 21, gap + 33);
      g.centeredText(this.font, this.title, mid, 17, 0xFFFFFFFF);
      g.blit(RenderPipelines.GUI_TEXTURED, this.wings, mid - gap - 28, 13, 0.0F, 0.0F, 28, 15, 28, 15);
      g.blit(RenderPipelines.GUI_TEXTURED, this.wings, mid + gap, 13, 28.0F, 0.0F, 28, 15, -28, 15, 28, 15);
      this.line(g, mid, this.footer - 10, 21);
      g.blit(RenderPipelines.GUI_TEXTURED, this.trim, mid - 15, this.footer - 15, 0.0F, 0.0F, 31, 11, 31, 11);
      g.fill(this.left - 1, 37, this.left + this.view + 1, bottom + 1, this.flash > 0 ? -8824 : -8226966);
      g.fill(this.left, 38, this.left + this.view, bottom, -15262944);
      boolean compare = this.minecraft.hasShiftDown() && this.prompt == null;
      this.camera.render(g, this.dragon, compare ? this.baseline : this.draft, this.left, 38, this.view, bottom - 52, partial);
      g.fill(this.left, bottom - 14, this.left + this.view, bottom, -15262944);
      DragonPanel.centered(
         g, this.font, WardrobeControls.text(compare ? "original" : "compare"), this.left + this.view / 2, bottom - 10, this.view - 4, 13948116
      );
      int labelY = this.detail == null ? this.gridTop() - 19 : this.detailTop - 18;
      DragonPanel.centered(g, this.font, this.identity(), this.right + this.area / 2, labelY, this.area, 16768938);
      if (this.detail == null) {
         int next = this.changed() ? this.uses - 1 : this.uses;
         DragonPanel.centered(
            g,
            this.font,
            this.changed() ? WardrobeControls.text("cost", this.uses, next) : WardrobeControls.text("uses", this.uses),
            this.left + this.view / 2,
            this.footer - 1,
            this.view,
            16768938
         );

         for (int i = 0; i < 3; i++) {
            int u = this.left + this.view / 2 - 20 + 14 * i;
            g.blit(RenderPipelines.GUI_TEXTURED, this.gem, u, this.footer + 10, 0.0F, 0.0F, 11, 11, 11, 11, i >= this.uses ? 0xFF525252 : 0xFFFFFFFF);
         }
      }

      if (this.prompt != null || this.pending) {
         g.fill(0, 0, this.width, this.height, -1073741824);
         DragonPanel.centered(
            g,
            this.font,
            WardrobeControls.text(this.pending ? "waiting" : (this.prompt == WardrobeScreen.Prompt.LAST_USE ? "last" : "question")),
            mid,
            this.height / 2 - 27,
            this.width - 20,
            16777215
         );
         MutableComponent list = Component.empty();
         Appearance original = this.detail == null ? this.baseline : this.beforeDetail;

         for (Appearance.Slot slot : Appearance.Slot.values()) {
            if (!this.draft.id(slot).equals(original.id(slot))) {
               if (!list.getSiblings().isEmpty()) {
                  list.append(" \u00b7 ");
               }

               list.append(WardrobeControls.text(slot.key()));
            }
         }

         DragonPanel.centered(g, this.font, list, mid, this.height / 2 - 6, this.width - 24, 16768150);
      }

      super.extractRenderState(g, mouseX, mouseY, partial);
   }

   private static enum Prompt {
      DISCARD,
      LAST_USE;

      private Prompt() {
      }
   }
}
