package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.AccessoryMenu;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.DragonArmorItem;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Slots 0–4 hold armor, 5–9 accessories, 10–36 storage, 37–72 player inventory and 73–74 held items. */
public final class AccessoryScreen extends AbstractContainerScreen<AccessoryMenu> {
    private static final String[] PICKUP_KEYS = new String[]{"all", "off", "matching"};
    private Button knowledge;
    private Button transform;
    private Button pickup;

    public AccessoryScreen(AccessoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 252, 232);
    }

    protected void init() {
        super.init();
        this.leftPos = Math.max(0, (this.width - this.imageWidth - 66 - 2) / 2);
        this.topPos = Math.max(0, (this.height - this.imageHeight) / 2);
        int i = DragonScreenTabs.x(this.leftPos, this.imageWidth);
        this.addRenderableWidget(
            DragonScreenTabs.button(
                i, this.topPos + 8, "button.dragonmaid.equipment", b -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 1)
            )
        );
        this.knowledge = (Button)this.addRenderableWidget(
            DragonScreenTabs.button(
                i, this.topPos + 32, "button.dragonmaid.knowledge", b -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 2)
            )
        );
        this.addRenderableWidget(DragonScreenTabs.currentPage(i, this.topPos + 56, "button.dragonmaid.accessories"));
        this.addRenderableWidget(
            DragonScreenTabs.relationship(i, this.topPos + 104, b -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 6))
        );
        this.addRenderableWidget(DragonScreenTabs.battle(i, this.topPos + 128, ((AccessoryMenu)this.menu)::dragon));
        this.transform = (Button)this.addRenderableWidget(
            DragonScreenTabs.button(
                i, this.topPos + 80, "button.dragonmaid.to_human", b -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 3)
            )
        );
        this.pickup = (Button)this.addRenderableWidget(
            PartnerArt.pickup(
                this.leftPos + 176,
                this.topPos + 57,
                Component.translatable("button.dragonmaid.pickup.off"),
                b -> this.minecraft.gameMode.handleInventoryButtonClick(((AccessoryMenu)this.menu).containerId, 4)
            )
        );
        this.updateButtons();
    }

    private void updateButtons() {
        this.knowledge.active = this.minecraft != null && DragonForms.canManage(((AccessoryMenu)this.menu).dragon(), this.minecraft.player);
        this.knowledge.setTooltip(this.knowledge.active ? null : Tooltip.create(Component.translatable("message.dragonmaid.cannot_manage")));
        DragonScreenTabs.updateTransform(this.transform, ((AccessoryMenu)this.menu).dragon());
        this.pickup.active = ((AccessoryMenu)this.menu).storageSlots() > 0;
        int i = ((AccessoryMenu)this.menu).pickupMode();
        this.pickup.setMessage(Component.translatable("button.dragonmaid.pickup." + PICKUP_KEYS[i >= 0 && i < PICKUP_KEYS.length ? i : 1]));
    }

    protected void containerTick() {
        super.containerTick();
        this.updateButtons();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        DragonBaseEntity entitydragonbase = ((AccessoryMenu)this.menu).dragon();
        PartnerArt.image(g, PartnerArt.of(entitydragonbase).gear, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        if (entitydragonbase != null) {
            boolean human = DragonForms.isHumanoid(entitydragonbase);
            int size = human ? 27 : Math.max(1, Math.round(38.0F / Math.max(1.0F, entitydragonbase.getRenderSize())));
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, this.leftPos + 8, this.topPos + 23, this.leftPos + 72,
                this.topPos + 104, size, 0.0F, (float)mouseX, (float)mouseY, entitydragonbase);
        }

        for (int j = AccessoryMenu.GEAR_START; j < AccessoryMenu.GEAR_END; j++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(j);
            DragonPanel.gearSlot(g, this.leftPos + slot.x, this.topPos + slot.y, j, !slot.hasItem());
        }

        for (int k = AccessoryMenu.ACCESSORY_START; k < AccessoryMenu.STORAGE_END; k++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(k);
            int l = this.leftPos + slot.x;
            int i1 = this.topPos + slot.y;
            if (!slot.isActive()) {
                DragonPanel.lockedSlot(g, l, i1);
            } else if (k < AccessoryMenu.ACCESSORY_END) {
                DragonPanel.accessorySlot(g, l, i1, !slot.hasItem());
            } else {
                DragonPanel.slot(g, l, i1);
            }
        }

        for (int k = AccessoryMenu.PLAYER_START; k < AccessoryMenu.PLAYER_END; k++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(k);
            DragonPanel.slot(g, this.leftPos + slot.x, this.topPos + slot.y);
        }

        for (int k = AccessoryMenu.HAND_START; k < AccessoryMenu.HAND_END; k++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(k);
            int l = this.leftPos + slot.x;
            int i1 = this.topPos + slot.y;
            if (!slot.isActive()) {
                DragonPanel.lockedSlot(g, l, i1);
            } else {
                DragonPanel.slot(g, l, i1);
                if (!slot.hasItem()) {
                    drawHandOutline(g, l, i1, k == AccessoryMenu.HAND_START);
                }
            }
        }
    }

    private static void drawHandOutline(GuiGraphicsExtractor g, int x, int y, boolean main) {
        int i = -10329502;
        if (main) {
            for (int j = 2; j <= 12; j++) {
                g.fill(x + j, y + 14 - j, x + j + 2, y + 16 - j, i);
            }

            g.fill(x + 3, y + 8, x + 5, y + 10, i);
            g.fill(x + 7, y + 12, x + 9, y + 14, i);
        } else {
            g.fill(x + 3, y + 2, x + 13, y + 4, i);
            g.fill(x + 3, y + 4, x + 5, y + 10, i);
            g.fill(x + 11, y + 4, x + 13, y + 10, i);
            g.fill(x + 5, y + 10, x + 7, y + 12, i);
            g.fill(x + 9, y + 10, x + 11, y + 12, i);
            g.fill(x + 7, y + 12, x + 9, y + 14, i);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        DragonBaseEntity dragon = ((AccessoryMenu)this.menu).dragon();
        PartnerArt.heading(
            g, this.font, 0, 0, this.imageWidth, this.title, ((DragonArmorItem)IafItems.DRAGONARMOR_IRON_BODY.get()).getDefaultInstance(), dragon
        );
        if (dragon != null) {
            this.gauge(g, "health", 163, (int)Math.ceil((double)dragon.getHealth()), (int)Math.ceil((double)dragon.getMaxHealth()), -4761511);
            this.gauge(g, "hunger", 188, dragon.getHunger(), 100, -5343693);
        }

        g.text(this.font, Component.translatable("label.dragonmaid.equipment.armor"), 82, 21, 0xFF253243, false);
        g.text(this.font, Component.translatable("label.dragonmaid.equipment.accessories"), 82, 49, 0xFF253243, false);
        g.text(this.font, Component.translatable("label.dragonmaid.equipment.pickup"), 176, 47, 0xFF253243, false);
        DragonPanel.centered(g, this.font, Component.translatable("label.dragonmaid.equipment.hands"), 40, 110, 64, 2437699);
        g.text(this.font, Component.translatable("label.dragonmaid.dragon_storage"), 82, 77, 0xFF253243, false);
        String capacity = ((AccessoryMenu)this.menu).storageSlots() + " / 27";
        g.text(this.font, capacity, 242 - this.font.width(capacity), 77, 0xFF536257, false);
        g.text(this.font, this.playerInventoryTitle, 82, 145, 0xFF253243, false);
        DragonPanel.centered(
            g,
            this.font,
            Component.translatable("label.dragonmaid.accessory_knowledge", new Object[]{((AccessoryMenu)this.menu).knowledgeLevel()}),
            40,
            141,
            64,
            4210752
        );
    }

    private void gauge(GuiGraphicsExtractor g, String key, int y, int value, int max, int color) {
        DragonPanel.centered(g, this.font, Component.translatable("label.dragonmaid.partner." + key, new Object[]{value, max}), 40, y, 62, 2437699);
        int amount = Math.max(0, Math.min(58, value * 58 / Math.max(1, max)));
        g.fill(10, y + 11, 70, y + 16, -9141614);
        g.fill(11, y + 12, 69, y + 15, -1576713);
        g.fill(11, y + 12, 11 + amount, y + 15, color);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);


        for (int i = ((AccessoryMenu)this.menu).unlockedSlots(); i < AccessoryMenu.ACCESSORY_SLOTS; i++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(AccessoryMenu.ACCESSORY_START + i);
            if (DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
                g.setTooltipForNextFrame(this.font, Component.translatable("label.dragonmaid.accessory_locked"), mouseX, mouseY);
            }
        }

        for (int j = ((AccessoryMenu)this.menu).storageSlots(); j < 27; j++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(AccessoryMenu.STORAGE_START + j);
            if (DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
                g.setTooltipForNextFrame(this.font, Component.translatable("label.dragonmaid.storage_locked"), mouseX, mouseY);
            }
        }

        for (int k = AccessoryMenu.HAND_START; k < AccessoryMenu.HAND_END; k++) {
            Slot slot = ((AccessoryMenu)this.menu).getSlot(k);
            if (!slot.hasItem() && DragonPanel.hovering(mouseX, mouseY, this.leftPos + slot.x, this.topPos + slot.y)) {
                MutableComponent mutablecomponent = Component.translatable(k == AccessoryMenu.HAND_START ? "label.dragonmaid.hand_weapon" : "label.dragonmaid.hand_shield");
                if (!slot.isActive()) {
                    mutablecomponent.append(" \u00b7 ").append(Component.translatable("label.dragonmaid.hands_locked"));
                }

                g.setTooltipForNextFrame(this.font, mutablecomponent, mouseX, mouseY);
            }
        }
    }
}
