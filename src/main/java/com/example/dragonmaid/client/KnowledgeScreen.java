package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.learning.KnowledgeUpgrades;
import com.example.dragonmaid.menu.KnowledgeMenu;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class KnowledgeScreen extends AbstractContainerScreen<KnowledgeMenu> {
   private static final Identifier PURE_SLOT = PartnerArt.asset("pure_slot");
   private static final Identifier CURSE_SLOT = PartnerArt.asset("curse_slot");
   private static final Identifier PURE = PartnerArt.asset("pure");
   private static final Identifier CURSE = PartnerArt.asset("curse");
   private static final int INK_WIDTH = 69;
   private static final int INK_HEIGHT = 66;
   private static final int TEXT = 2437699;
   private static final int GREEN = 1138249;
   private static final String[] RANKS = new String[]{"0", "\u2160", "\u2161", "\u2162", "\u2163", "\u2164"};
   private final ItemStack headingIcon = new ItemStack((ItemLike)ModItems.DRAGON_MAID_GUIDE.get());
   private final Button[] stages = new Button[4];
   private Button learn;
   private Button upgrade;
   private Button transform;
   private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.ROOT);

   public KnowledgeScreen(KnowledgeMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 250, 216);
      this.inventoryLabelX = 83;
      this.inventoryLabelY = 128;
   }

   protected void init() {
      super.init();
      this.leftPos = (this.width - this.imageWidth - 66 - 2) / 2;
      this.learn = (Button)this.addRenderableWidget(new KnowledgeScreen.StudyButton(188, 41, 0));
      this.upgrade = (Button)this.addRenderableWidget(new KnowledgeScreen.StudyButton(188, 100, 4));

      for (int rank = 0; rank < this.stages.length; rank++) {
         this.stages[rank] = (Button)this.addRenderableWidget(new KnowledgeScreen.StageButton(rank));
      }

      int x = DragonScreenTabs.x(this.leftPos, this.imageWidth);
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 8, "button.dragonmaid.equipment", b -> this.sendAction(1)));
      this.addRenderableWidget(DragonScreenTabs.currentPage(x, this.topPos + 32, "button.dragonmaid.knowledge"));
      this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 56, "button.dragonmaid.accessories", b -> this.sendAction(2)));
      this.transform = (Button)this.addRenderableWidget(DragonScreenTabs.button(x, this.topPos + 80, "button.dragonmaid.to_human", b -> this.sendAction(3)));
      this.addRenderableWidget(DragonScreenTabs.relationship(x, this.topPos + 104, b -> this.sendAction(6)));
      this.addRenderableWidget(DragonScreenTabs.battle(x, this.topPos + 128, ((KnowledgeMenu)this.menu)::dragon));
      this.updateButtons();
   }

   private void sendAction(int action) {
      if (action >= 0 && this.minecraft != null && this.minecraft.gameMode != null) {
         this.minecraft.gameMode.handleInventoryButtonClick(((KnowledgeMenu)this.menu).containerId, action);
      }
   }

   private void updateButtons() {
      boolean manage = this.minecraft != null && DragonForms.canManage(((KnowledgeMenu)this.menu).dragon(), this.minecraft.player);
      this.learn.active = manage && ((KnowledgeMenu)this.menu).previewCount() > 0;
      this.learn.setMessage(Component.translatable(((KnowledgeMenu)this.menu).learningWillUpgrade() ? "button.dragonmaid.upgrade" : "button.dragonmaid.learn"));
      String learningHint = !((KnowledgeMenu)this.menu).canLearn()
         ? "label.dragonmaid.learning_max"
         : (
            ((KnowledgeMenu)this.menu).getSlot(0).hasItem() && ((KnowledgeMenu)this.menu).perItem() > 0 && ((KnowledgeMenu)this.menu).previewCount() == 0
               ? "label.dragonmaid.learning_no_room"
               : this.learningMaterialsHint()
         );
      this.learn.setTooltip(Tooltip.create(Component.translatable(learningHint)));
      this.upgrade.visible = ((KnowledgeMenu)this.menu).knowledgeLevel() > 0 && ((KnowledgeMenu)this.menu).upgradeAvailable();
      this.upgrade.active = this.upgrade.visible && manage && (((KnowledgeMenu)this.menu).upgradeReady() || ((KnowledgeMenu)this.menu).canLearnBooks());
      this.upgrade
         .setMessage(
            (Component)(!((KnowledgeMenu)this.menu).upgradeReady() && ((KnowledgeMenu)this.menu).canLearnBooks()
               ? Component.translatable("button.dragonmaid.learn")
               : label("advance", rankNumber(((KnowledgeMenu)this.menu).nextLevel())))
         );
      Component reason = ((KnowledgeMenu)this.menu).upgradeReady()
         ? null
         : (
            ((KnowledgeMenu)this.menu).canLearnBooks()
               ? Component.translatable("label.dragonmaid.upgrade_save_books")
               : (
                  ((KnowledgeMenu)this.menu).knowledge() < ((KnowledgeMenu)this.menu).learningLimit()
                     ? Component.translatable(
                        "label.dragonmaid.upgrade_missing_knowledge",
                        new Object[]{((KnowledgeMenu)this.menu).learningLimit() - ((KnowledgeMenu)this.menu).knowledge()}
                     )
                     : Component.translatable("label.dragonmaid.upgrade_missing_books")
               )
         );
      this.upgrade.setTooltip(reason == null ? null : Tooltip.create(reason));
      DragonScreenTabs.updateTransform(this.transform, ((KnowledgeMenu)this.menu).dragon());
   }

   private String learningMaterialsHint() {
      return ((KnowledgeMenu)this.menu).knowledgeLevel() >= 2
         ? "label.dragonmaid.learning_materials_curse"
         : (((KnowledgeMenu)this.menu).knowledgeLevel() >= 1 ? "label.dragonmaid.learning_materials_enchanted" : "label.dragonmaid.learning_materials");
   }

   protected void containerTick() {
      super.containerTick();
      this.updateButtons();
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      super.extractBackground(g, mouseX, mouseY, partial);
      PartnerArt art = PartnerArt.of(((KnowledgeMenu)this.menu).dragon());
      PartnerArt.image(g, art.knowledge, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);

      for (int i = 0; i < ((KnowledgeMenu)this.menu).slots.size(); i++) {
         Slot slot = ((KnowledgeMenu)this.menu).getSlot(i);
         int x = this.leftPos + slot.x;
         int y = this.topPos + slot.y;
         if (!slot.isActive() && !this.bookPaid(i)) {
            DragonPanel.lockedSlot(g, x, y);
         } else {
            DragonPanel.slot(g, x, y);
            if (i <= 3) {
               if (this.bookPaid(i) && !slot.hasItem()) {
                  g.fill(x, y, x + 16, y + 16, -2954276);

                  for (int j = 0; j < 3; j++) {
                     g.fill(x + 3 + j, y + 7 + j, x + 5 + j, y + 9 + j, -14651052);
                  }

                  for (int j = 0; j < 7; j++) {
                     g.fill(x + 6 + j, y + 10 - j, x + 8 + j, y + 12 - j, -14651052);
                  }
               } else if (i != 0 && !slot.hasItem()) {
                  PartnerArt.image(g, i == 3 ? CURSE_SLOT : PURE_SLOT, x, y, 16, 16);
               }

               if (slot.isActive() && !((KnowledgeMenu)this.menu).getCarried().isEmpty() && slot.mayPlace(((KnowledgeMenu)this.menu).getCarried())) {
                  g.outline(x - 1, y - 1, 18, 18, -14838169);
               }
            }
         }
      }

      int limit = this.progressLimit();
      int x = this.leftPos + 7;
      int y = this.topPos + 26;
      PartnerArt.image(g, art.silhouette, x, y, 69, 66);
      long earned = (long)Math.min(((KnowledgeMenu)this.menu).knowledge(), limit);
      int filled = (int)(66L * earned / (long)limit);
      if (filled > 0) {
         int unfilled = 66 - filled;
         g.blit(RenderPipelines.GUI_TEXTURED, art.filled, x, y + unfilled, 0.0F, (float)unfilled, 69, filled, 69, 66);
      }

      int current = (int)(66L * earned / (long)limit);
      int preview = (int)(66L * Math.min(earned + (long)((KnowledgeMenu)this.menu).previewExperience(), (long)limit) / (long)limit);
      g.fill(x, this.topPos + 113, x + 68, this.topPos + 117, -11511469);
      g.fill(x + 1, this.topPos + 114, x + 67, this.topPos + 116, -6445139);
      g.fill(x + 1, this.topPos + 114, x + 1 + current, this.topPos + 116, -13272983);
      g.fill(x + 1 + current, this.topPos + 114, x + 1 + preview, this.topPos + 116, -6501192);
   }

   private boolean bookPaid(int index) {
      if (((KnowledgeMenu)this.menu).upgradeAvailable() && !((KnowledgeMenu)this.menu).bookSlotEnabled(index)) {
         return switch (index) {
            case 1 -> ((KnowledgeMenu)this.menu).regularRequired() > 0;
            case 2 -> ((KnowledgeMenu)this.menu).regularRequired() > 1;
            case 3 -> ((KnowledgeMenu)this.menu).curseRequired() > 0;
            default -> false;
         };
      } else {
         return false;
      }
   }

   private int progressLimit() {
      return Math.max(1, ((KnowledgeMenu)this.menu).upgradeAvailable() ? ((KnowledgeMenu)this.menu).learningLimit() : 2500);
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      PartnerArt.heading(g, this.font, 0, 0, this.imageWidth, this.title, this.headingIcon, ((KnowledgeMenu)this.menu).dragon());
      int rank = ((KnowledgeMenu)this.menu).knowledgeLevel();
      DragonPanel.centered(g, this.font, label("level", rankNumber(rank)), 41, 94, 68, 2437699);
      DragonPanel.centered(
         g, this.font, Component.literal(this.number(((KnowledgeMenu)this.menu).knowledge()) + " / " + this.number(this.progressLimit())), 41, 104, 68, 2437699
      );
      this.fitLabel(g, caption("abilities"), 8, 129, 66, 2437699, false);
      int detail = Math.min(rank, this.stages.length - 1);

      for (int i = 0; i < this.stages.length; i++) {
         if (this.stages[i].isHoveredOrFocused()) {
            detail = i;
         }
      }

      DragonPanel.centered(g, this.font, this.stages[detail].getMessage(), 41, 162, 66, 1138249);
      List<FormattedCharSequence> lines = this.font.split(caption("stage." + detail + ".brief"), 83);
      g.pose().pushMatrix();
      g.pose().translate(41.0F, 175.0F);
      g.pose().scale(0.8F, 0.8F);

      for (int ix = 0; ix < Math.min(4, lines.size()); ix++) {
         g.text(this.font, lines.get(ix), -this.font.width(lines.get(ix)) / 2, ix * 11, 0xFF253243, false);
      }

      g.pose().popMatrix();
      this.fitLabel(g, label("gain"), 89, 29, 148, 2437699, false);
      if (((KnowledgeMenu)this.menu).previewCount() > 0) {
         this.fitLabel(g, Component.literal("\u00d7" + ((KnowledgeMenu)this.menu).previewCount()), 107, 46, 20, 2437699, false);
         this.fitLabel(g, label("xp", this.number(((KnowledgeMenu)this.menu).previewExperience())), 130, 46, 54, 1138249, false);
      } else {
         Component prompt = !((KnowledgeMenu)this.menu).canLearn()
            ? caption("experience_full")
            : (((KnowledgeMenu)this.menu).getSlot(0).hasItem() ? label("no_gain") : caption("empty_material"));
         this.fitLabel(g, prompt, 108, 46, 75, 2437699, false);
      }

      this.fitLabel(g, label("books"), 89, 69, 89, 2437699, false);
      this.drawBookProgress(g, false, 86, ((KnowledgeMenu)this.menu).regularLearned(), ((KnowledgeMenu)this.menu).regularRequired());
      this.drawBookProgress(g, true, 134, ((KnowledgeMenu)this.menu).curseLearned(), ((KnowledgeMenu)this.menu).curseRequired());
      if (((KnowledgeMenu)this.menu).upgradeAvailable()) {
         int missing = Math.max(0, ((KnowledgeMenu)this.menu).learningLimit() - ((KnowledgeMenu)this.menu).knowledge());
         DragonPanel.centered(g, this.font, label("gap"), 214, 72, 56, 2437699);
         DragonPanel.centered(
            g,
            this.font,
            (Component)(missing == 0 ? caption("enough_experience") : Component.literal(this.number(missing))),
            214,
            86,
            56,
            missing == 0 ? 1138249 : 2437699
         );
         if (rank == 0) {
            DragonPanel.centered(g, this.font, label("first"), 214, 103, 57, 1138249);
         }
      } else {
         DragonPanel.centered(g, this.font, caption("complete"), 214, 89, 57, 1138249);
      }

      for (int ix = 0; ix < 3; ix++) {
         g.fill(83 + ix, 129 + ix, 88 - ix, 130 + ix, -14198451);
      }

      this.fitLabel(g, label("inventory"), 91, this.inventoryLabelY, 31, 2437699, false);
   }

   @Override
   protected void extractSlots(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      super.extractSlots(g, mouseX, mouseY);
      // Book badges belong above the slot items and below the cursor stack.
      g.nextStratum();

      for (int i = 4; i < 40; i++) {
         Slot slot = ((KnowledgeMenu)this.menu).getSlot(i);
         ItemStack book = slot.getItem();
         if (KnowledgeUpgrades.isBookCandidate(book)) {
            Identifier mark = switch (KnowledgeUpgrades.bookKind(book)) {
               case REGULAR -> PURE;
               case CURSE -> CURSE;
               default -> null;
            };
            if (mark != null) {
               PartnerArt.image(g, mark, slot.x + 9, slot.y + (book.getCount() == 1 ? 9 : 0), 7, 7);
            }
         }
      }

   }

   private void drawBookProgress(GuiGraphicsExtractor g, boolean cursed, int x, int read, int required) {
      Component value = label(cursed ? "curse" : "pure", read, required);
      int tint = required > 0 && read >= required ? 1138249 : (cursed ? 8730456 : 7754530);
      this.fitLabel(g, value, x, 82, 41, tint, false);
   }

   private static Component label(String key, Object... args) {
      return Component.translatable("label.dragonmaid.partner." + key, args);
   }

   private String number(int n) {
      return this.numbers.format((long)n);
   }

   private void fitLabel(GuiGraphicsExtractor g, Component value, int x, int y, int width, int color, boolean right) {
      int textWidth = this.font.width(value);
      float scale = Math.min(1.0F, (float)width / (float)Math.max(1, textWidth));
      g.pose().pushMatrix();
      g.pose().translate((float)x, (float)y + (1.0F - scale) * 4.0F);
      g.pose().scale(scale, scale);
      g.text(this.font, value, right ? -textWidth : 0, 0, 0xFF000000 | color, false);
      g.pose().popMatrix();
   }

   private static String rankNumber(int rank) {
      return rank >= 0 && rank < RANKS.length ? RANKS[rank] : Integer.toString(rank);
   }

   private static Component caption(String label) {
      return Component.translatable("label.dragonmaid.knowledge_ui." + label);
   }

   private static Component stageName(int rank) {
      return caption("stage." + rank);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      super.extractRenderState(g, mouseX, mouseY, partial);


      for (int index = 1; index <= 3; index++) {
         Slot slot = ((KnowledgeMenu)this.menu).getSlot(index);
         if (!slot.hasItem() && DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
            g.setTooltipForNextFrame(
               this.font,
               Component.translatable(
                  ((KnowledgeMenu)this.menu).knowledgeLevel() == 0
                     ? "label.dragonmaid.knowledge_first_step"
                     : (
                        !((KnowledgeMenu)this.menu).upgradeAvailable()
                           ? "label.dragonmaid.knowledge_max"
                           : (
                              this.bookPaid(index)
                                 ? "label.dragonmaid.partner.paid"
                                 : (
                                    !((KnowledgeMenu)this.menu).bookSlotEnabled(index)
                                       ? "label.dragonmaid.upgrade_slot_locked"
                                       : (index == 3 ? "label.dragonmaid.upgrade_curse_slot" : "label.dragonmaid.upgrade_regular_slot")
                                 )
                           )
                     )
               ),
               mouseX,
               mouseY
            );
         }
      }

      Slot material = ((KnowledgeMenu)this.menu).getSlot(0);
      if (!material.hasItem() && DragonPanel.hovering(mouseX, mouseY, this.leftPos + material.x, this.topPos + material.y)) {
         g.setTooltipForNextFrame(this.font, Component.translatable(this.learningMaterialsHint()), mouseX, mouseY);
      }
   }

   private final class StageButton extends Button {
      private final int rank;

      private StageButton(int rank) {
         super(
            KnowledgeScreen.this.leftPos + 7 + 17 * rank,
            KnowledgeScreen.this.topPos + 141,
            17,
            14,
            Component.translatable("label.dragonmaid.knowledge_ui.stage_row", new Object[]{KnowledgeScreen.rankNumber(rank), KnowledgeScreen.stageName(rank)}),
            b -> {
            },
            DEFAULT_NARRATION
         );
         this.rank = rank;
         this.setTooltip(Tooltip.create(KnowledgeScreen.caption("stage." + rank + ".details")));
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         boolean selected = this.rank == ((KnowledgeMenu)KnowledgeScreen.this.menu).knowledgeLevel();
         PartnerArt.row(g, PartnerArt.STAGE, this.getX(), this.getY(), this.width, this.height, selected ? 2 : (this.isHoveredOrFocused() ? 1 : 0), 3);
         DragonPanel.centered(
            g,
            KnowledgeScreen.this.font,
            Component.literal(KnowledgeScreen.rankNumber(this.rank)),
            this.getX() + 8,
            this.getY() + 3,
            this.width - 3,
            selected ? 604968 : 2437699
         );
      }
   }

   private final class StudyButton extends Button {
      private StudyButton(int x, int y, int action) {
         super(
            KnowledgeScreen.this.leftPos + x,
            KnowledgeScreen.this.topPos + y,
            52,
            17,
            Component.empty(),
            b -> KnowledgeScreen.this.sendAction(action),
            DEFAULT_NARRATION
         );
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         PartnerArt.actionFace(g, this, PartnerArt.STUDY);
      }
   }
}
