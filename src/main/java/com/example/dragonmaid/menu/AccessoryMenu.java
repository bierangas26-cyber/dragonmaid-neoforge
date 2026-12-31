package com.example.dragonmaid.menu;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.accessory.DragonStorage;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.network.AccessoryMenuAction;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AccessoryMenu extends AbstractContainerMenu {
   public static final int GEAR_START = 0;
   public static final int GEAR_END = 5;
   public static final int ACCESSORY_START = 5;
   public static final int ACCESSORY_SLOTS = 5;
   public static final int ACCESSORY_END = 10;
   public static final int STORAGE_START = 10;
   public static final int STORAGE_END = 37;
   public static final int PLAYER_START = 37;
   public static final int PLAYER_MAIN_END = 64;
   public static final int PLAYER_END = 73;
   public static final int HAND_START = 73;
   public static final int HAND_END = 75;
   public static final int CYCLE_PICKUP = 4;
   public static final int SWITCH_INVENTORY = 5;
   private static final int[] EQUIP_ORDER = equipOrder();
   private final EntityDragonBase dragon;
   private final Player viewer;
   private final Container gear;
   private final SimpleContainer accessories;
   private final SimpleContainer storage;
   private final SimpleContainerData data = new SimpleContainerData(4);

   private static int[] equipOrder() {
      int[] order = new int[12];
      order[0] = 73;
      order[1] = 74;

      for(int i = 0; i < 10; order[i + 2] = i++) {
      }

      return order;
   }

   public AccessoryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
      this(id, inventory, readDragon(inventory, buffer));
   }

   private static EntityDragonBase readDragon(Inventory inventory, FriendlyByteBuf buffer) {
      int entityId = buffer.readVarInt();
      UUID uuid = buffer.readUUID();
      Entity entity = inventory.player.level().getEntity(entityId);
      if (entity instanceof EntityDragonBase dragon) {
         if (dragon.getUUID().equals(uuid)) {
            return dragon;
         }
      }

      return null;
   }

   public AccessoryMenu(int id, Inventory inventory, EntityDragonBase dragon) {
      super((MenuType)ModMenus.ACCESSORIES.get(), id);
      this.dragon = dragon;
      this.viewer = inventory.player;
      boolean server = dragon != null && !inventory.player.level().isClientSide;
      if (server) {
         DragonHands.stowOldWeapon(dragon);
      }

      this.gear = server ? dragon.dragonInventory : new SimpleContainer(5);
      this.accessories = server ? DragonForms.state(dragon).dragonmaid$getAccessories() : new DragonAccessoryInventory();
      this.storage = server ? DragonForms.state(dragon).dragonmaid$getStorage() : new DragonStorageInventory();
      int[] gearX = new int[]{154, 82, 100, 118, 136};

      for(int i = 0; i < 5; ++i) {
         this.addSlot(DragonEquipmentSlots.gear(this.gear, i, gearX[i], 31, () -> this.stillValid(this.viewer)));
      }

      for(int i = 0; i < 5; ++i) {
         this.addSlot(DragonEquipmentSlots.accessory(this.accessories, i, 82 + i * 18, 59, dragon, this::unlockedSlots, () -> this.stillValid(this.viewer)));
      }

      for(int i = 0; i < 27; ++i) {
         final int storageIndex = i;
         this.addSlot(new Slot(this.storage, i, 82 + i % 9 * 18, 87 + i / 9 * 18) {
            public boolean isActive() {
               return storageIndex < AccessoryMenu.this.storageSlots();
            }

            public boolean mayPlace(ItemStack stack) {
               return storageIndex < AccessoryMenu.this.storageSlots() && AccessoryMenu.this.stillValid(AccessoryMenu.this.viewer);
            }

            public boolean mayPickup(Player player) {
               return this.isActive() && AccessoryMenu.this.stillValid(player);
            }
         });
      }

      for(int row = 0; row < 3; ++row) {
         for(int col = 0; col < 9; ++col) {
            this.addSlot(this.playerSlot(inventory, col + row * 9 + 9, 82 + col * 18, 155 + row * 18));
         }
      }

      for(int col = 0; col < 9; ++col) {
         this.addSlot(this.playerSlot(inventory, col, 82 + col * 18, 211));
      }

      SimpleContainer hands = (SimpleContainer)(server ? DragonHands.inventory(dragon) : new SimpleContainer(2));

      for(int i = 0; i < 2; ++i) {
         final int hand = i;
         this.addSlot(new Slot(hands, i, 8 + i * 18, 121) {
            public boolean isActive() {
               return DragonHands.unlocked(AccessoryMenu.this.knowledgeLevel());
            }

            public boolean mayPlace(ItemStack stack) {
               return this.isActive() && AccessoryMenu.this.stillValid(AccessoryMenu.this.viewer) && DragonHands.accepts(hand, stack);
            }

            public boolean mayPickup(Player player) {
               return this.isActive() && AccessoryMenu.this.stillValid(player);
            }

            public int getMaxStackSize() {
               return 1;
            }

            public int getMaxStackSize(ItemStack stack) {
               return 1;
            }
         });
      }

      this.addDataSlots(this.data);
      this.updateData();
      this.gear.startOpen(this.viewer);
      this.accessories.startOpen(this.viewer);
      this.storage.startOpen(this.viewer);
   }

   private Slot playerSlot(Inventory inventory, int index, int x, int y) {
      return new Slot(inventory, index, x, y);
   }

   private void updateData() {
      if (this.dragon != null && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide) {
         this.data.set(0, DragonAccessories.knowledgeLevel(this.dragon));
         this.data.set(1, DragonAccessories.unlockedSlots(this.dragon));
         this.data.set(2, DragonStorage.unlockedSlots(this.dragon));
         this.data.set(3, DragonStorage.pickupMode(this.dragon).ordinal());
      }

   }

   public void broadcastChanges() {
      this.updateData();
      super.broadcastChanges();
   }

   public int knowledgeLevel() {
      return this.dragon != null && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide ? DragonAccessories.knowledgeLevel(this.dragon) : Math.max(0, this.data.get(0));
   }

   public int unlockedSlots() {
      return this.dragon != null && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide ? DragonAccessories.unlockedSlots(this.dragon) : Math.max(0, Math.min(5, this.data.get(1)));
   }

   public int storageSlots() {
      return this.dragon != null && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide ? DragonStorage.unlockedSlots(this.dragon) : Math.max(0, Math.min(27, this.data.get(2)));
   }

   public EntityDragonBase dragon() {
      return this.dragon;
   }

   public Container gear() {
      return this.gear;
   }

   public SimpleContainer accessories() {
      return this.accessories;
   }

   public SimpleContainer storage() {
      return this.storage;
   }

   public boolean showingPlayer() {
      return true;
   }

   public int pickupMode() {
      return this.data.get(3);
   }

   public boolean stillValid(Player player) {
      return DragonAccessories.canManage(this.dragon, player) && (player.level().isClientSide || !this.dragon.hasInventoryChanged(this.gear));
   }

   private boolean current(Player player) {
      return player.containerMenu == this && this.stillValid(player);
   }

   public void clicked(int slot, int button, ClickType type, Player player) {
      if (slot < this.slots.size() && (slot < 0 || ((Slot)this.slots.get(slot)).isActive())) {
         if (this.current(player)) {
            super.clicked(slot, button, type, player);
         }

      }
   }

   public boolean canDragTo(Slot slot) {
      return slot.isActive() && this.stillValid(this.viewer) && super.canDragTo(slot);
   }

   public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
      return slot.isActive() && this.stillValid(this.viewer) && super.canTakeItemForPickAll(stack, slot);
   }

   public boolean clickMenuButton(Player player, int button) {
      if (player instanceof ServerPlayer serverPlayer) {
         if (this.current(player)) {
            if (button == 6) {
               return AccessoryMenuAction.openRelationship(serverPlayer, this.dragon);
            }

            if (button == 1) {
               this.dragon.openInventory(player);
               return true;
            }

            if (button == 2) {
               return AccessoryMenuAction.openKnowledge(serverPlayer, this.dragon);
            }

            if (button == 5) {
               return false;
            }

            if (button == 4 && this.storageSlots() > 0) {
               DragonStorage.cyclePickupMode(this.dragon);
               this.updateData();
               return true;
            }

            return button == 3 && AccessoryMenuAction.transform(serverPlayer, this.dragon);
         }
      }

      return false;
   }

   public ItemStack quickMoveStack(Player player, int index) {
      if (this.current(player) && index >= 0 && index < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(index);
         if (slot.isActive() && slot.mayPickup(player) && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index >= 37 && index < 73) {
               boolean moved = false;

               for(int i : EQUIP_ORDER) {
                  Slot destination = this.getSlot(i);
                  if (destination.isActive() && !destination.hasItem() && destination.mayPlace(stack)) {
                     destination.setByPlayer(stack.split(Math.min(stack.getCount(), destination.getMaxStackSize(stack))));
                     moved = true;
                     break;
                  }
               }

               if (!moved && !this.moveItemStackTo(stack, 10, 10 + this.storageSlots(), false)) {
                  return ItemStack.EMPTY;
               }
            } else if (!this.moveItemStackTo(stack, 37, 73, true)) {
               return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
               slot.setByPlayer(ItemStack.EMPTY);
            } else {
               slot.setChanged();
            }

            slot.onTake(player, stack);
            return original;
         } else {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }

   public void removed(Player player) {
      super.removed(player);
      this.gear.stopOpen(player);
      this.accessories.stopOpen(player);
      this.storage.stopOpen(player);
   }
}
