package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.DragonDetailsMenu;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.screen.menu.DragonMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public enum PartnerArt {
   FIRE("fire", 0),
   ICE("ice", 1),
   LIGHTNING("lightning", 2);

   static final int INK = 2437699;
   static final int JADE = 1138249;
   static final Identifier TAB = asset("tab");
   static final Identifier STAGE = asset("stage");
   static final Identifier STUDY = asset("study");
   static final Identifier PICKUP = asset("pickup");
   final Identifier knowledge;
   final Identifier gear;
   final Identifier companion;
   final Identifier silhouette;
   final Identifier filled;
   private final Identifier details;
   private final Identifier crest;
   private final String speciesKey;

   private PartnerArt(String key, int id) {
      this.speciesKey = "starter.dragonmaid.species." + id;
      this.knowledge = asset("knowledge_" + key);
      this.gear = asset("gear_" + key);
      this.companion = asset("companion_" + key);
      this.details = asset("details_" + key);
      this.silhouette = asset("knowledge_silhouette_" + key);
      this.filled = asset("knowledge_silhouette_" + key + "_filled");
      this.crest = asset(key + "_crest");
   }

   static PartnerArt of(DragonBaseEntity dragon) {
      if (dragon instanceof com.iafenvoy.iceandfire.entity.FireDragonEntity) {
         return FIRE;
      } else {
         return dragon instanceof com.iafenvoy.iceandfire.entity.LightningDragonEntity ? LIGHTNING : ICE;
      }
   }

   static Identifier asset(String key) {
      return Identifier.fromNamespaceAndPath("dragonmaid", "textures/gui/partner/" + key + ".png");
   }

   static void image(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h) {
      g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, w, h, w, h);
   }

   static void row(GuiGraphicsExtractor g, Identifier texture, int x, int y, int w, int h, int index, int rows) {
      g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, (float)(index * h), w, h, w, rows * h);
   }

   static void heading(GuiGraphicsExtractor g, Font font, int left, int top, int width, Component title, ItemStack icon, DragonBaseEntity dragon) {
      PartnerArt art = of(dragon);
      g.pose().pushMatrix();
      g.pose().translate((float)(left + 7), (float)(top + 4));
      g.pose().scale(0.85F, 0.85F);
      g.fakeItem(icon, 0, 0);
      g.pose().popMatrix();
      int titleWidth = Math.min(78, font.width(title));
      DragonPanel.centered(g, font, title, left + 24 + titleWidth / 2, top + 7, titleWidth, 2437699);
      int end = left + width - 9;
      int crestMin = left + 29 + titleWidth;
      if (dragon != null) {
         Component form = Component.translatable("label.dragonmaid.knowledge_ui." + (DragonForms.isHumanoid(dragon) ? "human" : "dragon"));
         String info = Component.translatable(
               "label.dragonmaid.partner.identity", new Object[]{dragon.getDragonStage(), Component.translatable(art.speciesKey), form}
            )
            .getString();
         String name = dragon.hasCustomName() ? dragon.getName().getString() : "";
         int max = end - crestMin - 28;
         if (!name.isBlank()) {
            int room = max - font.width(" \u00b7 " + info);
            if (font.width(name) > room) {
               name = font.plainSubstrByWidth(name, Math.max(0, room - font.width("\u2026"))) + "\u2026";
            }

            if (room > font.width("\u2026")) {
               info = name + " \u00b7 " + info;
            }
         }

         int size = Math.min(max, font.width(info));
         DragonPanel.centered(g, font, Component.literal(info), end - size / 2, top + 7, size, 2437699);
         end -= size;
      }

      int crestX = Math.max(crestMin, Math.min(left + 102, end - 28));
      image(g, art.crest, crestX, top + 3, 23, 16);
   }

   static Button pickup(int x, int y, Component label, OnPress action) {
      return new Button(x, y, 68, 18, label, action, supplier -> (MutableComponent)supplier.get()) {
         @Override
         protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
            PartnerArt.actionFace(g, this, PartnerArt.PICKUP);
         }
      };
   }

   static void actionFace(GuiGraphicsExtractor g, Button b, Identifier sprite) {
      int w = b.getWidth();
      int h = b.getHeight();
      row(g, sprite, b.getX(), b.getY(), w, h, !b.active ? 2 : (b.isHoveredOrFocused() ? 1 : 0), 3);
      Font font = Minecraft.getInstance().font;
      if (b.active) {
         DragonPanel.centered(g, font, b.getMessage(), b.getX() + w / 2, b.getY() + 6, w - 6, 873779);
      }

      DragonPanel.centered(g, font, b.getMessage(), b.getX() + w / 2, b.getY() + 5, w - 6, b.active ? 16777215 : 5395294);
   }

   public static void details(GuiGraphicsExtractor g, int left, int top, DragonMenu menu, DragonDetailsMenu extra) {
      PartnerArt art = of(extra.dragonmaid$viewDragon());
      image(g, art.details, left, top, 176, 214);
      image(g, art.crest, left + 142, top, 23, 16);
      g.text(Minecraft.getInstance().font, Component.translatable("button.dragonmaid.equipment"), left + 10, top + 5, 0xFF253243, false);

      for (int i = 0; i < 41; i++) {
         Slot slot = menu.getSlot(i);
         if (i < 5) {
            DragonPanel.gearSlot(g, left + slot.x, top + slot.y, i, !slot.hasItem());
         } else {
            DragonPanel.slot(g, left + slot.x, top + slot.y);
         }
      }
   }
}
