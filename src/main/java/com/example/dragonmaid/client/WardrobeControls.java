package com.example.dragonmaid.client;

import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.math.Axis;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class WardrobeControls {
   private WardrobeControls() {
   }

   static Component text(String key, Object... args) {
      return Component.translatable("wardrobe.dragonmaid." + key, args);
   }

   static Identifier icon(String key) {
      return Identifier.fromNamespaceAndPath("dragonmaid", "textures/gui/wardrobe/" + key + ".png");
   }

   static Component caption(Appearance.Slot slot, int index) {
      return text(slot.key()).copy().append(" " + (index + 1));
   }

   static Component caption(Appearance.Slot slot, int index, String id, String target, int gridWidth) {
      Appearance.Style style = Appearance.style(id);
      if (style != null && style.label() != null) {
         return text(style.label());
      } else {
         Appearance.Variant part = Appearance.variant(id, target);
         if (part != null && part.sheetLabel() != null) {
            Component label = text(part.sheetLabel());
            if (gridWidth == 0) {
               return label;
            } else {
               MutableComponent title = text(slot.key()).copy().append(" \u00b7 ").append(label);
               return (Component)(Minecraft.getInstance().font.width(title) > gridWidth - 20 ? label : title);
            }
         } else {
            return caption(slot, index);
         }
      }
   }

   static int index(List<String> options, String id) {
      return Math.max(0, options.indexOf(id));
   }

   static int grid(
      Consumer<Button> add,
      int x,
      int y,
      int width,
      int available,
      String target,
      Appearance look,
      final BiConsumer<Appearance.Slot, String> change,
      Consumer<Appearance.Slot> detail
   ) {
      look = look.mergeWings(target);
      int cols = width >= 398 ? 4 : (width < 263 && available >= 76 ? 2 : 3);
      int rows = (8 + cols - 1) / cols;
      int stepY = Math.min(28, available / rows);
      int gap = width < 270 ? 3 : 8;
      int stepX = (width + gap) / cols;
      int w = stepX - gap;
      int h = Math.min(20, stepY - 2);
      int arrow = Mth.clamp(w / 6, 10, 17);

      for (final Appearance.Slot slot : Appearance.Slot.values()) {
         int i = slot.ordinal();
         int left = x + i % cols * stepX;
         int top = y + i / cols * stepY;
         final List<String> choices = Appearance.options(slot, target);
         final int current = index(choices, look.id(slot));

         for (int delta : new int[]{-1, 1}) {
            WardrobeControls.PartButton btn = new WardrobeControls.PartButton(
               left + (delta < 0 ? 0 : w - arrow),
               top,
               arrow,
               h,
               Component.literal(delta < 0 ? "\u2039" : "\u203a"),
               null,
               b -> change.accept(slot, choices.get(Math.floorMod(current + delta, choices.size())))
            );
            btn.active = choices.size() > 1;
            add.accept(btn);
         }

         int centerWidth = w - 2 * arrow - 2;
         Component title = caption(slot, current, choices.get(current), target, centerWidth);
         add.accept(new WardrobeControls.PartButton(left + arrow + 1, top, centerWidth, h, title, slot, b -> detail.accept(slot)) {
            @Override
            public boolean keyPressed(KeyEvent event) {
               int key = event.key();
               if ((key == 262 || key == 263) && choices.size() > 1) {
                  change.accept(slot, choices.get(Math.floorMod(current + (key == 262 ? 1 : -1), choices.size())));
                  return true;
               } else {
                  return super.keyPressed(event);
               }
            }
         });
      }

      int start = 7 % cols * stepX;
      WardrobeControls.PartButton workshop = new WardrobeControls.PartButton(
         x + start, y + 7 / cols * stepY, width - start, h, text(width - start < 120 ? "workshop_short" : "workshop"), null, b -> {
         }
      );
      workshop.active = false;
      add.accept(workshop);
      return y + (rows - 1) * stepY + h;
   }

   static final class Camera {
      float yaw = 180.0F;
      float pitch = 0.0F;
      float zoom = 1.0F;
      float focus = 1.25F;
      boolean manual;
      private int x;
      private int y;
      private int w;
      private int h;

      Camera() {
      }

      boolean contains(double mx, double my) {
         return mx >= (double)this.x && mx < (double)(this.x + this.w) && my >= (double)this.y && my < (double)(this.y + this.h);
      }

      void aim(Appearance.Slot slot) {
         this.manual = false;
         this.yaw = slot == Appearance.Slot.WING ? 0.0F : (slot == Appearance.Slot.TAIL ? 38.0F : (slot == Appearance.Slot.CHEST ? 125.0F : 180.0F));
         this.pitch = 0.0F;
         this.zoom = slot != Appearance.Slot.FACE && slot != Appearance.Slot.HAIR ? (slot == Appearance.Slot.CHEST ? 1.45F : 1.0F) : 1.8F;
         this.focus = slot == Appearance.Slot.CHEST ? 1.38F : (this.zoom > 1.0F ? 1.78F : 1.25F);
      }

      void drag(double dx, double dy) {
         this.manual = true;
         this.yaw = (float)((double)this.yaw + dx * 1.5);
         this.pitch = Mth.clamp(this.pitch + (float)dy, -45.0F, 45.0F);
      }

      void wheel(double step) {
         this.manual = true;
         this.zoom = Mth.clamp(this.zoom + (float)step * 0.13F, 0.55F, 2.6F);
      }

      void render(GuiGraphicsExtractor g, DragonBaseEntity dragon, Appearance look, int x, int y, int width, int height, float partial) {
         this.x = x;
         this.y = y;
         this.w = width;
         this.h = height;
         if (this.w >= 12 && this.h >= 20 && dragon != null) {
            float scale = DragonForms.modelScale(dragon);
            float size = this.zoom * Math.min((this.w - 10) / (2.7F * scale), (this.h - 12) / (2.8F * scale));
            preview(g, dragon, look, true, x, y, width, height, size, this.focus * scale, this.yaw, this.pitch, partial);
         }
      }
   }

   static void preview(GuiGraphicsExtractor graphics, DragonBaseEntity dragon, Appearance look, boolean humanoid,
                       int x, int y, int width, int height, float size, float pivot, float yaw, float pitch, float partial) {
      if (!(size > 0.0F) || width <= 0 || height <= 0) {
         return;
      }

      var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
      EntityRenderState state = dispatcher.getRenderer(dragon).createRenderState(dragon, partial);
      state.shadowPieces.clear();
      state.nameTag = null;
      state.outlineColor = 0;
      state.lightCoords = 15728880;
      if (state instanceof LivingEntityRenderState living) {
         living.bodyRot = yaw;
         living.yRot = humanoid ? 0.0F : yaw - 180.0F;
         living.xRot = humanoid ? 0.0F : -pitch;
      }
      if (humanoid) {
         ClientRegistration.preview(state, look, yaw, partial);
      }

      Quaternionf tilt = Axis.XP.rotationDegrees(pitch);
      Quaternionf rotation = Axis.ZP.rotationDegrees(180.0F).mul(tilt);
      // The GUI renderer translates first, so rotate the focus offset along with the model.
      Vector3f translation = new Vector3f(0.0F, -pivot, 0.0F).rotate(rotation);
      graphics.entity(state, size, translation, rotation, tilt, x, y, x + width, y + height);
   }

   static class PartButton extends Button {
      final Identifier image;

      PartButton(int x, int y, int w, int h, Component title, Appearance.Slot slot, OnPress press) {
         super(x, y, w, h, title, press, DEFAULT_NARRATION);
         this.image = slot == null ? null : WardrobeControls.icon(slot.key());
      }

      protected void drawFrame(GuiGraphicsExtractor g) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hot = this.active && this.isHoveredOrFocused();
         g.fill(x, y, x + w, y + h, hot ? -1118465 : -15724528);
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, this.active ? -7763575 : -11250604);
         g.fill(x + 2, y + 2, x + w - 1, y + h - 1, hot ? -9143912 : (this.active ? -10329502 : -12961738));
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
         this.drawFrame(g);
         Font font = Minecraft.getInstance().font;
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         int icon = this.image != null && w >= 46 ? Math.min(h - 3, 14) : 0;
         int offset = icon == 0 ? 0 : icon + 2;
         int total = Math.min(w - 4, font.width(this.getMessage()) + offset);
         if (icon > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, this.image, x + (w - total) / 2, y + (h - icon) / 2, 0.0F, 0.0F, icon, icon, 16, 16, 16, 16);
         }

         DragonPanel.centered(g, font, this.getMessage(), x + (w + offset) / 2, y + (h - 8) / 2, w - offset - 4, this.active ? 16777215 : 11184810);
      }
   }
}
