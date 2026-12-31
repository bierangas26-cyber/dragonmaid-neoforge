package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.client.ForgeHooksClient;

public final class DragonScreenTabs {
   public static final int WIDTH = 66;
   public static final int DETAILS = 8;
   public static final int KNOWLEDGE = 32;
   public static final int EQUIPMENT = 56;
   public static final int TRANSFORM = 80;
   public static final int RELATIONSHIP = 104;
   public static final int BATTLE = 128;
   public static final String DEVELOPMENT = "message.dragonmaid.in_development";
   static final String COMBAT_TITLE = "menu.dragonmaid.combat_list";

   private DragonScreenTabs() {
   }

   public static int x(int panelLeft, int panelWidth) {
      return panelLeft + panelWidth + 2;
   }

   public static DragonScreenTabs.PageButton button(int x, int y, String label, Button.OnPress action) {
      DragonScreenTabs.PageButton var10000 = new DragonScreenTabs.PageButton(x, y, Component.translatable(label), action);
      Object var10001;
      switch (label) {
         case "button.dragonmaid.equipment":
            var10001 = (ItemDragonArmor)IafItems.DRAGONARMOR_IRON_HEAD.get();
            break;
         case "button.dragonmaid.knowledge":
            var10001 = (Item)ModItems.DRAGON_MAID_GUIDE.get();
            break;
         case "button.dragonmaid.accessories":
            var10001 = (ItemDragonArmor)IafItems.DRAGONARMOR_IRON_BODY.get();
            break;
         case "button.dragonmaid.to_human":
         case "button.dragonmaid.to_dragon":
            var10001 = (Item)IafItems.DRAGON_HORN.get();
            break;
         case "menu.dragonmaid.combat_list":
            var10001 = Items.IRON_SWORD;
            break;
         case "menu.dragonmaid.relationship":
            var10001 = (Item)IafItems.DRAGON_MEAL.get();
            break;
         default:
            var10001 = null;
      }

      return var10000.icon((ItemLike)var10001);
   }

   public static DragonScreenTabs.PageButton currentPage(int x, int y, String label) {
      return button(x, y, label, (ignored) -> {
      }).current();
   }

   public static DragonScreenTabs.PageButton relationship(int x, int y, Button.OnPress action) {
      return button(x, y, "menu.dragonmaid.relationship", action);
   }

   public static DragonScreenTabs.PageButton battle(int x, int y, Supplier<EntityDragonBase> dragon) {
      return button(x, y, "menu.dragonmaid.combat_list", (ignored) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.screen != null) {
            ForgeHooksClient.pushGuiLayer(mc, new CombatSettingsScreen(mc.screen, dragon));
         }

      });
   }

   public static void updateTransform(Button button, EntityDragonBase dragon) {
      Minecraft mc = Minecraft.getInstance();
      boolean human = dragon != null && DragonForms.isHumanoid(dragon);
      button.setMessage(Component.translatable(human ? "button.dragonmaid.to_dragon" : "button.dragonmaid.to_human"));
      boolean valid = DragonForms.canManage(dragon, mc.player);
      boolean unlocked = human || dragon != null && DragonForms.unlocked(dragon);
      button.active = valid && unlocked;
      button.setTooltip(!valid ? Tooltip.create(Component.translatable("message.dragonmaid.cannot_manage")) : (!unlocked ? Tooltip.create(Component.translatable("message.dragonmaid.locked")) : null));
   }

   public static class PageButton extends Button {
      private ItemStack icon = ItemStack.EMPTY;
      private boolean selected;
      private boolean locked;

      public PageButton(int x, int y, Component label, Button.OnPress action) {
         super(x, y, 66, 20, label, action, DEFAULT_NARRATION);
      }

      public DragonScreenTabs.PageButton icon(ItemLike item) {
         this.icon = item == null ? ItemStack.EMPTY : new ItemStack(item);
         return this;
      }

      public DragonScreenTabs.PageButton current() {
         this.selected = true;
         this.active = false;
         return this;
      }

      public DragonScreenTabs.PageButton locked() {
         this.locked = true;
         this.setTooltip(Tooltip.create(Component.translatable("message.dragonmaid.in_development")));
         return this;
      }

      DragonScreenTabs.PageButton copyForNavigation(int x, int y, Runnable returnToParent) {
         DragonScreenTabs.PageButton copy = new DragonScreenTabs.PageButton(x, y, this.getMessage(), (ignored) -> {
            returnToParent.run();
            if (this.active) {
               this.onPress();
            }

         });
         copy.active = this.active || this.selected;
         copy.visible = this.visible;
         copy.icon = this.icon;
         copy.locked = this.locked;
         copy.setTooltip(this.getTooltip());
         return copy;
      }

      private Component caption() {
         ComponentContents contents = this.getMessage().getContents();
         if (contents instanceof TranslatableContents) {
            TranslatableContents t = (TranslatableContents)contents;
            String var10000;
            switch (t.getKey()) {
               case "button.dragonmaid.equipment":
                  var10000 = "details";
                  break;
               case "button.dragonmaid.knowledge":
                  var10000 = "knowledge";
                  break;
               case "button.dragonmaid.accessories":
                  var10000 = "gear";
                  break;
               case "menu.dragonmaid.relationship":
                  var10000 = "bond";
                  break;
               case "menu.dragonmaid.combat_list":
                  var10000 = "combat";
                  break;
               default:
                  var10000 = null;
            }

            String tab = var10000;
            return (Component)(tab == null ? this.getMessage() : Component.translatable("label.dragonmaid.partner.tab." + tab));
         } else {
            return this.getMessage();
         }
      }

      protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int state = this.selected ? 2 : (this.active && this.isHoveredOrFocused() ? 1 : (!this.locked && this.active ? 0 : 3));
         PartnerArt.row(g, PartnerArt.TAB, x, y, this.width, this.height, state, 4);
         if (!this.icon.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate((float)(x + 3), (float)(y + 3), 0.0F);
            g.pose().scale(0.875F, 0.875F, 1.0F);
            g.renderFakeItem(this.icon, 0, 0);
            g.pose().popPose();
         }

         if (this.locked) {
            g.pose().pushPose();
            g.pose().translate((float)(x + 50), (float)(y + 4), 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            DragonPanel.lock(g, 0, 0);
            g.pose().popPose();
         }

         Font font = Minecraft.getInstance().font;
         DragonPanel.centered(g, font, this.caption(), x + (this.locked ? 34 : 40), y + 6, this.locked ? 32 : 42, this.selected ? 1138249 : (state == 3 ? 4343637 : 2437699));
      }
   }
}
