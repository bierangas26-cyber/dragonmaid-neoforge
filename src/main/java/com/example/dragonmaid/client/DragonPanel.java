package com.example.dragonmaid.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

public final class DragonPanel {
   private static final ResourceLocation DRAGON_GUI = ResourceLocation.fromNamespaceAndPath("iceandfire", "textures/gui/dragon.png");
   private static final int[][] GEAR_UV = new int[][]{{8, 54}, {8, 18}, {8, 36}, {153, 18}, {153, 36}};

   private DragonPanel() {
   }

   public static void background(GuiGraphics g, int x, int y, int width, int height) {
      g.fill(x, y, x + width, y + height, -15724528);
      g.fill(x + 1, y + 1, x + width - 1, y + height - 1, -11184811);
      g.fill(x + 2, y + 2, x + width - 2, y + height - 2, -3750202);
      g.fill(x + 2, y + 2, x + width - 2, y + 3, -1);
      g.fill(x + 2, y + 2, x + 3, y + height - 2, -1);
   }

   public static void slot(GuiGraphics g, int x, int y) {
      g.fill(x - 1, y - 1, x + 17, y + 17, -9208440);
      g.fill(x, y, x + 17, y + 17, -1);
      g.fill(x, y, x + 16, y + 16, -5524293);
   }

   public static void gearSlot(GuiGraphics g, int x, int y, int index, boolean empty) {
      slot(g, x, y);
      if (empty && index >= 0 && index < GEAR_UV.length) {
         int[] uv = GEAR_UV[index];
         g.blit(DRAGON_GUI, x, y, (float)uv[0], (float)uv[1], 16, 16, 256, 256);
      }
   }

   public static void accessorySlot(GuiGraphics g, int x, int y, boolean empty) {
      slot(g, x, y);
      if (empty) {
         int dark = -9076341;
         int light = -3813418;
         g.fill(x + 5, y + 2, x + 11, y + 3, dark);
         g.fill(x + 4, y + 3, x + 5, y + 7, dark);
         g.fill(x + 11, y + 3, x + 12, y + 7, dark);
         g.fill(x + 5, y + 7, x + 6, y + 9, dark);
         g.fill(x + 10, y + 7, x + 11, y + 9, dark);
         g.fill(x + 6, y + 9, x + 10, y + 10, dark);
         g.fill(x + 6, y + 10, x + 10, y + 13, dark);
         g.fill(x + 7, y + 13, x + 9, y + 14, dark);
         g.fill(x + 5, y + 3, x + 6, y + 6, light);
         g.fill(x + 10, y + 3, x + 11, y + 6, light);
         g.fill(x + 7, y + 11, x + 9, y + 12, light);
      }
   }

   public static void lockedSlot(GuiGraphics g, int x, int y) {
      slot(g, x, y);
      g.fill(x, y, x + 16, y + 16, -865570437);
      lock(g, x, y);
   }

   public static void lock(GuiGraphics g, int x, int y) {
      g.fill(x + 5, y + 3, x + 11, y + 5, -4473925);
      g.fill(x + 4, y + 4, x + 6, y + 9, -4473925);
      g.fill(x + 10, y + 4, x + 12, y + 9, -4473925);
      g.fill(x + 3, y + 8, x + 13, y + 14, -11184811);
      g.fill(x + 4, y + 8, x + 12, y + 13, -5592406);
      g.fill(x + 7, y + 10, x + 9, y + 12, -11184811);
   }

   public static void section(GuiGraphics g, int x, int y, int width, int height) {
      g.fill(x, y, x + width, y + height, -5394519);
      g.fill(x + 1, y + 1, x + width - 1, y + height - 1, -3025716);
   }

   static void developmentOverlay(GuiGraphics g, Font font, int left, int top, int width, int height) {
      int center = left + width / 2;
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 300.0F);
      g.fill(left + 3, top + 24, left + width - 3, top + height - 3, -1859044272);
      int half = Math.min(width / 2 - 10, Math.max(55, font.width(Component.translatable("message.dragonmaid.in_development")) / 2 + 12));
      g.fill(center - half, top + 74, center + half, top + 132, -1182981);
      g.fill(center - half + 1, top + 75, center + half - 1, top + 131, -12496538);
      g.fill(center - half + 3, top + 77, center + half - 3, top + 129, -14273465);
      g.pose().pushPose();
      g.pose().translate((float)(center - 16), (float)(top + 78), 0.0F);
      g.pose().scale(2.0F, 2.0F, 1.0F);
      lock(g, 0, 0);
      g.pose().popPose();
      centered(g, font, Component.translatable("message.dragonmaid.in_development"), center, top + 115, 2 * half - 12, 16777215);
      g.pose().popPose();
   }

   public static Button button(int x, int y, int width, int height, Component label, OnPress action) {
      return new Button(x, y, width, height, label, action, narration -> (MutableComponent)narration.get()) {
         protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            int x = this.getX();
            int y = this.getY();
            g.fill(x, y, x + this.width, y + this.height, -12169656);
            g.fill(x + 1, y + 1, x + this.width - 1, y + this.height - 1, -2630701);
            g.fill(x + 2, y + 2, x + this.width - 1, y + this.height - 1, !this.active ? -5065042 : (this.isHoveredOrFocused() ? -8874622 : -10322580));
            DragonPanel.centered(
               g,
               Minecraft.getInstance().font,
               this.getMessage(),
               x + this.width / 2,
               y + (this.height - 8) / 2,
               this.width - 8,
               this.active ? 16777215 : 5397332
            );
         }
      };
   }

   public static void centered(GuiGraphics g, Font font, Component text, int centerX, int y, int maxWidth, int color) {
      float scale = Math.min(1.0F, (float)maxWidth / (float)Math.max(1, font.width(text)));
      g.pose().pushPose();
      g.pose().translate((float)centerX, (float)y + (1.0F - scale) * 4.0F, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(font, text, -font.width(text) / 2, 0, color, false);
      g.pose().popPose();
   }

   public static boolean hovering(int mouseX, int mouseY, int x, int y) {
      return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
   }
}
