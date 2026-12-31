package com.example.dragonmaid.menu;

import com.example.dragonmaid.data.CompanionAffinity;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.network.AccessoryMenuAction;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public final class RelationshipMenu extends AbstractContainerMenu {
   public static final int OPEN = 6;
   private final EntityDragonBase dragon;
   private final Player viewer;
   private int hundredths = -1;

   public RelationshipMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
      this(id, inventory, readDragon(inventory, buffer));
   }

   public RelationshipMenu(int id, Inventory inventory, final EntityDragonBase dragon) {
      super((MenuType)ModMenus.RELATIONSHIP.get(), id);
      this.dragon = dragon;
      this.viewer = inventory.player;
      this.addDataSlot(
         new DataSlot() {
            public int get() {
               return RelationshipMenu.this.viewer instanceof ServerPlayer && RelationshipMenu.this.stillValid(RelationshipMenu.this.viewer)
                  ? (int)Math.round(CompanionAffinity.value(dragon) * 100.0)
                  : RelationshipMenu.this.hundredths;
            }

            public void set(int value) {
               RelationshipMenu.this.hundredths = value;
            }
         }
      );
   }

   private static EntityDragonBase readDragon(Inventory inventory, FriendlyByteBuf buffer) {
      Entity entity = inventory.player.level().getEntity(buffer.readVarInt());
      UUID uuid = buffer.readUUID();
      if (entity instanceof EntityDragonBase dragon && dragon.getUUID().equals(uuid)) {
         return dragon;
      }

      return null;
   }

   public EntityDragonBase dragon() {
      return this.dragon;
   }

   public int hundredths() {
      return this.hundredths;
   }

   public boolean stillValid(Player player) {
      return player == this.viewer && DragonForms.canManage(this.dragon, player);
   }

   public boolean clickMenuButton(Player player, int button) {
      if (player instanceof ServerPlayer serverPlayer && player.containerMenu == this && this.stillValid(player)) {
         return switch (button) {
            case 1 -> {
               this.dragon.openInventory(player);
               yield true;
            }
            case 2 -> AccessoryMenuAction.openKnowledge(serverPlayer, this.dragon);
            case 3 -> AccessoryMenuAction.open(serverPlayer, this.dragon);
            case 4 -> AccessoryMenuAction.transform(serverPlayer, this.dragon);
            default -> false;
         };
      }

      return false;
   }

   public ItemStack quickMoveStack(Player player, int index) {
      return ItemStack.EMPTY;
   }
}
