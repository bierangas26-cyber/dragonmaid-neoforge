package com.example.dragonmaid.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

final class WardrobeThanksScreen extends Screen {
   private static final Identifier WINGS = WardrobeControls.icon("ice_wings");
   private static final int TOP = 47;
   private final Screen parent;
   private final WardrobeThanksScreen.Artist[] artists = new WardrobeThanksScreen.Artist[]{
      new WardrobeThanksScreen.Artist("\u5f4c\u4e9e", "miya.jpg", false, -18231),
      new WardrobeThanksScreen.Artist("\u53d1\u5149\u7684\u4e09\u6781\u7ba1", "triode.png", true, -3425537)
   };
   private int left;
   private int right;
   private int bottom;
   private int portrait;
   private int cardWidth;
   private int cardHeight;
   private long lastFrame;

   WardrobeThanksScreen(Screen parent) {
      super(WardrobeControls.text("thanks"));
      this.parent = parent;
   }

   protected void init() {
      this.left = Math.max(12, (this.width - 640) / 2);
      this.right = this.width - this.left;
      this.bottom = this.height - 41;
      this.portrait = Mth.clamp((this.bottom - 47) / 3 / 8, 4, 8) * 8;
      this.cardWidth = Math.max(78, this.portrait + 14);
      this.cardHeight = this.portrait + 23;

      for (int i = 0; i < this.artists.length; i++) {
         WardrobeThanksScreen.Artist a = this.artists[i];
         a.x = (float)this.left + ((float)i + 0.5F) * (float)(this.right - this.left) / (float)this.artists.length - (float)this.cardWidth / 2.0F;
         a.y = 47.0F + (float)(this.bottom - 47 - this.cardHeight) * (i % 2 == 0 ? 0.2F : 0.8F);
         a.vx = (float)((i % 2 == 0 ? 1 : -1) * (52 + i * 7));
         a.vy = (float)((i % 2 == 0 ? 1 : -1) * (37 + i * 6));
      }

      this.lastFrame = Util.getMillis();
      this.addRenderableWidget(
         new WardrobeControls.PartButton(this.width / 2 - 58, this.height - 30, 116, 20, WardrobeControls.text("back"), null, b -> this.onClose())
      );
   }

   public boolean isPauseScreen() {
      return this.parent.isPauseScreen();
   }

   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   public void tick() {
      if (this.parent instanceof WardrobeScreen mirror) {
         mirror.tick();
      }
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      // The credits paint a full-screen gradient before the buttons.
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      long now = Util.getMillis();
      float seconds = Mth.clamp((float)(now - this.lastFrame) / 1000.0F, 0.0F, 0.1F);
      this.lastFrame = now;

      for (WardrobeThanksScreen.Artist a : this.artists) {
         a.move(seconds);
      }

      g.fillGradient(0, 0, this.width, this.height, -14672342, -15526112);
      int mid = this.width / 2;
      int gap = this.font.width(this.title) / 2 + 8;
      g.blit(RenderPipelines.GUI_TEXTURED, WINGS, mid - gap - 28, 10, 0.0F, 0.0F, 28, 15, 28, 15);
      g.blit(RenderPipelines.GUI_TEXTURED, WINGS, mid + gap, 10, 28.0F, 0.0F, 28, 15, -28, 15, 28, 15);
      g.centeredText(this.font, this.title, mid, 14, -995448);
      DragonPanel.centered(g, this.font, WardrobeControls.text("thanks_note"), mid, 30, this.right - this.left, -1449000);
      g.fill(this.left - 2, 45, this.right + 2, this.bottom + 2, -7176095);
      g.fillGradient(this.left - 1, 46, this.right + 1, this.bottom + 1, -15591648, -14080967);

      for (WardrobeThanksScreen.Artist a : this.artists) {
         a.draw(g);
      }

      super.extractRenderState(g, mx, my, partial);
   }

   private final class Artist {
      final Component name;
      final Identifier image;
      final boolean skin;
      final int accent;
      float x;
      float y;
      float vx;
      float vy;

      Artist(String name, String file, boolean skin, int accent) {
         this.name = Component.literal(name);
         this.image = Identifier.fromNamespaceAndPath("dragonmaid", "textures/gui/wardrobe/credits/" + file);
         this.skin = skin;
         this.accent = accent;
      }

      void move(float seconds) {
         this.x = this.x + this.vx * seconds;
         this.y = this.y + this.vy * seconds;
         if (this.x < (float)WardrobeThanksScreen.this.left || this.x > (float)(WardrobeThanksScreen.this.right - WardrobeThanksScreen.this.cardWidth)) {
            this.vx = -this.vx;
         }

         if (this.y < 47.0F || this.y > (float)(WardrobeThanksScreen.this.bottom - WardrobeThanksScreen.this.cardHeight)) {
            this.vy = -this.vy;
         }

         this.x = Mth.clamp(this.x, (float)WardrobeThanksScreen.this.left, (float)(WardrobeThanksScreen.this.right - WardrobeThanksScreen.this.cardWidth));
         this.y = Mth.clamp(this.y, 47.0F, (float)(WardrobeThanksScreen.this.bottom - WardrobeThanksScreen.this.cardHeight));
      }

      void draw(GuiGraphicsExtractor g) {
         int cx = Math.round(this.x) + WardrobeThanksScreen.this.cardWidth / 2;
         int top = Math.round(this.y);
         int px = cx - WardrobeThanksScreen.this.portrait / 2;
         int py = top + 2;
         g.fill(px - 2, top, px + WardrobeThanksScreen.this.portrait + 2, py + WardrobeThanksScreen.this.portrait + 2, -15724775);
         g.fill(px - 1, py - 1, px + WardrobeThanksScreen.this.portrait + 1, py + WardrobeThanksScreen.this.portrait + 1, this.accent);
         if (this.skin) {
            g.blit(RenderPipelines.GUI_TEXTURED, this.image, px, py, 8.0F, 8.0F, WardrobeThanksScreen.this.portrait, WardrobeThanksScreen.this.portrait, 8, 8, 64, 64);
            g.blit(RenderPipelines.GUI_TEXTURED, this.image, px, py, 40.0F, 8.0F, WardrobeThanksScreen.this.portrait, WardrobeThanksScreen.this.portrait, 8, 8, 64, 64);
         } else {
            g.blit(RenderPipelines.GUI_TEXTURED, this.image, px, py, 0.0F, 0.0F, WardrobeThanksScreen.this.portrait, WardrobeThanksScreen.this.portrait, 64, 64, 64, 64);
         }

         int label = top + WardrobeThanksScreen.this.cardHeight - 16;
         g.fill(cx - WardrobeThanksScreen.this.cardWidth / 2, label, cx + WardrobeThanksScreen.this.cardWidth / 2, label + 16, -15724775);
         g.fill(cx - WardrobeThanksScreen.this.cardWidth / 2, label, cx + WardrobeThanksScreen.this.cardWidth / 2, label + 1, this.accent);
         DragonPanel.centered(g, WardrobeThanksScreen.this.font, this.name, cx, label + 4, WardrobeThanksScreen.this.cardWidth - 6, -1);
      }
   }
}
