package com.example.dragonmaid.client;

import com.example.dragonmaid.item.CombatAccessoryItem;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.menu.RelationshipMenu;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class RelationshipScreen extends AbstractContainerScreen<RelationshipMenu> {
   private Button transform;
   private NumberFormat scoreFormat;

   public RelationshipScreen(RelationshipMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 250;
      this.imageHeight = 202;
   }

   protected void init() {
      super.init();
      this.leftPos = Math.max(0, (this.width - this.imageWidth - 66 - 2) / 2);
      this.scoreFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag(this.minecraft.getLanguageManager().getSelected().replace('_', '-')));
      this.scoreFormat.setMaximumFractionDigits(2);
      int x = DragonScreenTabs.x(this.leftPos, this.imageWidth);
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 8, "button.dragonmaid.equipment", b -> this.send(1)));
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 32, "button.dragonmaid.knowledge", b -> this.send(2)));
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 56, "button.dragonmaid.accessories", b -> this.send(3)));
      this.addRenderableWidget(DragonScreenTabs.relationship(x, this.topPos + 104, b -> {
      }).current());
      this.addRenderableWidget(DragonScreenTabs.battle(x, this.topPos + 128, ((RelationshipMenu)this.menu)::dragon));
      this.transform = (Button)this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 80, "button.dragonmaid.to_human", b -> this.send(4)));
      DragonScreenTabs.updateTransform(this.transform, ((RelationshipMenu)this.menu).dragon());
   }

   private void send(int button) {
      if (this.minecraft.gameMode != null) {
         this.minecraft.gameMode.handleInventoryButtonClick(((RelationshipMenu)this.menu).containerId, button);
      }
   }

   protected void containerTick() {
      super.containerTick();
      DragonScreenTabs.updateTransform(this.transform, ((RelationshipMenu)this.menu).dragon());
   }

   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(graphics);
      super.render(graphics, mouseX, mouseY, partialTick);
      if (mouseX >= this.leftPos + 10 && mouseX < this.leftPos + this.imageWidth - 10 && mouseY >= this.topPos + 153 && mouseY < this.topPos + 182) {
         graphics.renderTooltip(this.font, Component.translatable("text.dragonmaid.relationship.meal"), mouseX, mouseY);
      }
   }

   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      PartnerArt.image(graphics, PartnerArt.of(((RelationshipMenu)this.menu).dragon()).companion, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
      ItemStack charm = ((CombatAccessoryItem)ModItems.MINIATURE_CHARM.get()).getDefaultInstance();
      PartnerArt.heading(graphics, this.font, this.leftPos, this.topPos, this.imageWidth, this.title, charm, ((RelationshipMenu)this.menu).dragon());
      graphics.pose().pushPose();
      graphics.pose().translate((float)(this.leftPos + 10), (float)(this.topPos + 30), 0.0F);
      graphics.pose().scale(1.6F, 1.6F, 1.0F);
      graphics.renderFakeItem(charm, 0, 0);
      graphics.pose().popPose();
      int start = this.leftPos + 12;
      int end = this.leftPos + this.imageWidth - 12;
      int y = this.topPos + 61;
      graphics.fill(start - 1, y - 1, end + 1, y + 6, -10919333);
      graphics.fill(start, y, end, y + 5, -6378312);
      int score = ((RelationshipMenu)this.menu).hundredths();
      if (score >= 0) {
         int filled = (end - start) * score / 20000;
         if (filled > 0) {
            graphics.fill(start, y, start + filled, y + 5, -14516123);
         }
      }

      int middle = (start + end) / 2;
      graphics.fill(start, y + 5, start + 1, y + 10, -10919333);
      graphics.fill(middle, y + 5, middle + 1, y + 10, -10919333);
      graphics.fill(end - 1, y + 5, end, y + 10, -10919333);
      graphics.fill(this.leftPos + 10, this.topPos + 138, this.leftPos + 12, this.topPos + 150, -14516123);
      graphics.renderFakeItem(((Item)IafItems.DRAGON_MEAL.get()).getDefaultInstance(), this.leftPos + 11, this.topPos + 159);
   }

   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
      int center = this.imageWidth / 2;
      int value = ((RelationshipMenu)this.menu).hundredths();
      Component score = Component.translatable(
         "text.dragonmaid.relationship.score", new Object[]{value >= 0 ? this.scoreFormat.format((double)value / 100.0) : "\u2014", 200}
      );
      graphics.drawString(this.font, score, 238 - this.font.width(score), 40, 3161397, false);
      graphics.drawString(this.font, Component.translatable("text.dragonmaid.relationship.current"), 42, 40, 4213317, false);
      graphics.drawString(this.font, Component.literal("0"), 12, 74, 5464663, false);
      DragonPanel.centered(graphics, this.font, Component.literal("100"), center, 74, 32, 5464663);
      String max = Integer.toString(200);
      graphics.drawString(this.font, max, 238 - this.font.width(max), 74, 5464663, false);
      List<FormattedCharSequence> lines = this.font.split(Component.translatable("text.dragonmaid.relationship.meal"), 220);
      int lineY = 110 - (lines.size() - 1) * (9 + 1) / 2;

      for (FormattedCharSequence line : lines) {
         graphics.drawString(this.font, line, center - this.font.width(line) / 2, lineY, 2437699, false);
         lineY += 9 + 1;
      }

      graphics.drawString(this.font, Component.translatable("text.dragonmaid.relationship.care"), 16, 140, 1138249, false);
      graphics.drawString(this.font, ((Item)IafItems.DRAGON_MEAL.get()).getDescription(), 34, 156, 3161397, false);
      graphics.drawString(this.font, Component.translatable("text.dragonmaid.relationship.meal_progress"), 34, 168, 5464663, false);
   }
}
