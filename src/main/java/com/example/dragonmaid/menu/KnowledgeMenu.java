package com.example.dragonmaid.menu;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.learning.Knowledge;
import com.example.dragonmaid.learning.KnowledgeMaterials;
import com.example.dragonmaid.learning.KnowledgeUpgrades;
import com.example.dragonmaid.network.AccessoryMenuAction;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;

public final class KnowledgeMenu extends AbstractContainerMenu {
   public static final int MATERIAL_SLOT = 0;
   public static final int UPGRADE_SLOT = 1;
   public static final int REGULAR_A_SLOT = 1;
   public static final int REGULAR_B_SLOT = 2;
   public static final int CURSE_SLOT = 3;
   public static final int PLAYER_START = 4;
   public static final int PLAYER_MAIN_END = 31;
   public static final int PLAYER_END = 40;
   private final EntityDragonBase dragon;
   private final Player viewer;
   private final SimpleContainer input = new SimpleContainer(4);
   private final SimpleContainerData data = new SimpleContainerData(18);

   public KnowledgeMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
      this(id, inventory, readDragon(inventory, buffer));
   }

   private static EntityDragonBase readDragon(Inventory inventory, FriendlyByteBuf buffer) {
      int entityId = buffer.readVarInt();
      UUID uuid = buffer.readUUID();
      Entity entity = inventory.player.level().getEntity(entityId);
      if (entity instanceof EntityDragonBase dragon) {
         if (entity.getUUID().equals(uuid)) {
            return dragon;
         }
      }

      return null;
   }

   public KnowledgeMenu(int id, Inventory inventory, EntityDragonBase dragon) {
      super((MenuType)ModMenus.KNOWLEDGE.get(), id);
      this.dragon = dragon;
      this.viewer = inventory.player;
      this.addSlot(new Slot(this.input, 0, 86, 42) {
         public boolean mayPlace(ItemStack stack) {
            return KnowledgeMenu.this.stillValid(KnowledgeMenu.this.viewer) && KnowledgeMenu.this.canLearn() && KnowledgeMaterials.accepts(stack, KnowledgeMenu.this.knowledgeLevel());
         }

         public boolean mayPickup(Player player) {
            return KnowledgeMenu.this.stillValid(player);
         }
      });
      this.addBookSlot(1, 86);
      this.addBookSlot(2, 105);
      this.addBookSlot(3, 135);

      for(int row = 0; row < 3; ++row) {
         for(int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inventory, col + row * 9 + 9, 83 + col * 18, 139 + row * 18));
         }
      }

      for(int col = 0; col < 9; ++col) {
         this.addSlot(new Slot(inventory, col, 83 + col * 18, 196));
      }

      this.addDataSlots(this.data);
      this.updateData();
   }

   private void addBookSlot(int index, int x) {
      this.addSlot(new Slot(this.input, index, x, 94) {
         public boolean isActive() {
            return KnowledgeMenu.this.bookSlotEnabled(this.index) || this.hasItem();
         }

         public boolean mayPlace(ItemStack stack) {
            return KnowledgeMenu.this.bookSlotEnabled(this.index) && KnowledgeMenu.this.stillValid(KnowledgeMenu.this.viewer) && KnowledgeMenu.matchesSlot(this.index, stack);
         }

         public boolean mayPickup(Player player) {
            return KnowledgeMenu.this.stillValid(player);
         }

         public int getMaxStackSize() {
            return 1;
         }
      });
   }

   private boolean server() {
      return this.dragon != null && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide;
   }

   private void updateData() {
      if (this.server()) {
         SimpleContainerData var10000;
         byte var10002;
         label70: {
            label69: {
               KnowledgeUpgrades.Requirement requirement = KnowledgeUpgrades.nextRequirement(this.dragon);
               this.data.set(0, DragonForms.state(this.dragon).dragonmaid$getKnowledge());
               ItemStack material = this.input.getItem(0);
               int perItem = KnowledgeMaterials.experience(material, this.knowledgeLevel());
               this.data.set(1, Math.min(10001, perItem));
               this.data.set(2, DragonForms.state(this.dragon).dragonmaid$getKnowledgeLevel());
               this.data.set(3, KnowledgeUpgrades.learningLimit(this.dragon));
               this.data.set(4, requirement != null ? 1 : 0);
               this.data.set(5, requirement == null ? 0 : requirement.bookCount());
               this.data.set(6, requirement == null ? 0 : requirement.cursedBookCount());
               this.data.set(7, (KnowledgeUpgrades.isNonCursedBook(this.input.getItem(1)) ? 1 : 0) + (KnowledgeUpgrades.isNonCursedBook(this.input.getItem(2)) ? 1 : 0));
               this.data.set(8, KnowledgeUpgrades.isCursedBook(this.input.getItem(3)) ? 1 : 0);
               this.data.set(9, KnowledgeUpgrades.canUpgrade(this.dragon, this.input.getItem(1), this.input.getItem(2), this.input.getItem(3)) ? 1 : 0);
               this.data.set(10, requirement == null ? 0 : this.knowledgeLevel() + 1);
               this.data.set(11, requirement == null ? DragonAccessories.unlockedSlots(this.dragon) : DragonAccessories.unlockedSlots(this.dragon.getDragonStage(), this.knowledgeLevel() + 1));
               int count = this.completeItemsToLearn(material, perItem);
               this.data.set(12, count);
               this.data.set(13, Knowledge.afterLearning(this.knowledge(), count, perItem, 10000) - this.knowledge());
               KnowledgeUpgrades.Progress paid = KnowledgeUpgrades.progress(this.dragon);
               this.data.set(14, paid.regular());
               this.data.set(15, paid.curse());
               this.data.set(16, KnowledgeUpgrades.canLearnBooks(this.dragon, this.input.getItem(1), this.input.getItem(2), this.input.getItem(3)) ? 1 : 0);
               var10000 = this.data;
               if (count > 0) {
                  if (this.knowledgeLevel() == 0) {
                     if (this.knowledge() + this.data.get(13) >= 300) {
                        break label69;
                     }
                  } else if (KnowledgeUpgrades.canUpgradeAt(this.dragon, this.knowledge() + this.data.get(13), this.input.getItem(1), this.input.getItem(2), this.input.getItem(3))) {
                     break label69;
                  }
               }

               var10002 = 0;
               break label70;
            }

            var10002 = 1;
         }

         var10000.set(17, var10002);
      }
   }

   public void broadcastChanges() {
      this.updateData();
      super.broadcastChanges();
   }

   public int knowledge() {
      return this.server() ? DragonForms.state(this.dragon).dragonmaid$getKnowledge() : this.data.get(0);
   }

   public int perItem() {
      return this.data.get(1);
   }

   public int knowledgeLevel() {
      return this.server() ? DragonForms.state(this.dragon).dragonmaid$getKnowledgeLevel() : Math.max(0, this.data.get(2));
   }

   public int learningLimit() {
      return this.server() ? KnowledgeUpgrades.learningLimit(this.dragon) : Math.max(300, this.data.get(3));
   }

   public boolean upgradeAvailable() {
      return this.server() ? KnowledgeUpgrades.available(this.dragon) : this.data.get(4) != 0;
   }

   public boolean canLearn() {
      return this.knowledge() < 2500;
   }

   public int previewCount() {
      return this.data.get(12);
   }

   public int previewExperience() {
      return this.data.get(13);
   }

   private int completeItemsToLearn(ItemStack material, int perItem) {
      if (!material.isEmpty() && perItem > 0 && this.canLearn()) {
         int batch = Knowledge.itemsToConsume(this.knowledge(), material.getCount(), perItem, Knowledge.batchLimit(this.knowledge()));
         return Math.min(batch, (10000 - this.knowledge()) / perItem);
      } else {
         return 0;
      }
   }

   public int regularRequired() {
      KnowledgeUpgrades.Requirement requirement = this.server() ? KnowledgeUpgrades.nextRequirement(this.dragon) : null;
      return this.server() ? (requirement == null ? 0 : requirement.bookCount()) : this.data.get(5);
   }

   public int curseRequired() {
      KnowledgeUpgrades.Requirement requirement = this.server() ? KnowledgeUpgrades.nextRequirement(this.dragon) : null;
      return this.server() ? (requirement == null ? 0 : requirement.cursedBookCount()) : this.data.get(6);
   }

   public int regularPlaced() {
      return this.data.get(7);
   }

   public int cursePlaced() {
      return this.data.get(8);
   }

   public int regularLearned() {
      return this.server() ? KnowledgeUpgrades.progress(this.dragon).regular() : this.data.get(14);
   }

   public int curseLearned() {
      return this.server() ? KnowledgeUpgrades.progress(this.dragon).curse() : this.data.get(15);
   }

   public boolean canLearnBooks() {
      return this.server() ? KnowledgeUpgrades.canLearnBooks(this.dragon, this.input.getItem(1), this.input.getItem(2), this.input.getItem(3)) : this.data.get(16) != 0;
   }

   public boolean learningWillUpgrade() {
      return this.data.get(17) != 0;
   }

   public boolean upgradeReady() {
      return this.server() ? KnowledgeUpgrades.canUpgrade(this.dragon, this.input.getItem(1), this.input.getItem(2), this.input.getItem(3)) : this.data.get(9) != 0;
   }

   public int nextLevel() {
      return this.data.get(10);
   }

   public int nextAccessorySlots() {
      return this.data.get(11);
   }

   public boolean bookSlotEnabled(int index) {
      if (this.upgradeAvailable()) {
         switch (index) {
            case 1:
               if (this.regularRequired() > this.regularLearned()) {
                  return true;
               }
               break;
            case 2:
               if (this.regularRequired() - this.regularLearned() > 1) {
                  return true;
               }
               break;
            case 3:
               if (this.curseRequired() > this.curseLearned()) {
                  return true;
               }
         }
      }

      return false;
   }

   private static boolean matchesSlot(int index, ItemStack stack) {
      return index == 3 ? KnowledgeUpgrades.isCursedBook(stack) : KnowledgeUpgrades.isNonCursedBook(stack);
   }

   public EntityDragonBase dragon() {
      return this.dragon;
   }

   public boolean stillValid(Player player) {
      return DragonForms.canManage(this.dragon, player);
   }

   private boolean current(Player player) {
      return player.containerMenu == this && this.stillValid(player);
   }

   private void bookFeedback(Player player, ItemStack stack) {
      if (!player.level().isClientSide && !stack.isEmpty()) {
         String var10000;
         switch (KnowledgeUpgrades.bookKind(stack)) {
            case UNKNOWN:
               var10000 = "upgrade_book_unknown";
               break;
            case UNSUPPORTED:
               var10000 = "upgrade_book_unsupported";
               break;
            case INVALID:
               var10000 = "upgrade_book_invalid";
               break;
            default:
               var10000 = "upgrade_book_wrong_type";
         }

         String key = var10000;
         player.displayClientMessage(Component.translatable("label.dragonmaid." + key), true);
      }
   }

   public void clicked(int slot, int button, ClickType type, Player player) {
      if (this.current(player)) {
         if (slot >= 1 && slot <= 3) {
            ItemStack incoming = type == ClickType.SWAP && button >= 0 && button < 9 ? player.getInventory().getItem(button) : this.getCarried();
            if (!incoming.isEmpty() && this.bookSlotEnabled(slot) && !matchesSlot(slot, incoming)) {
               this.bookFeedback(player, incoming);
            }
         }

         super.clicked(slot, button, type, player);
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
               return AccessoryMenuAction.open(serverPlayer, this.dragon);
            }

            if (button == 3) {
               return AccessoryMenuAction.transform(serverPlayer, this.dragon);
            }

            if (button == 4) {
               ItemStack a = this.input.getItem(1);
               ItemStack b = this.input.getItem(2);
               ItemStack c = this.input.getItem(3);
               if (!KnowledgeUpgrades.tryUpgrade(this.dragon, a, b, c) && !KnowledgeUpgrades.learnBooks(this.dragon, a, b, c)) {
                  return false;
               }

               this.input.setChanged();
               this.broadcastChanges();
               return true;
            }

            if (button == 0 && this.canLearn()) {
               ItemStack material = this.input.getItem(0);
               int perItem = KnowledgeMaterials.experience(material, this.knowledgeLevel());
               if (perItem <= 0) {
                  return false;
               }

               int previous = DragonForms.state(this.dragon).dragonmaid$getKnowledge();
               int previousLevel = this.knowledgeLevel();
               int consumed = this.completeItemsToLearn(material, perItem);
               if (consumed == 0) {
                  return false;
               }

               material.shrink(consumed);
               this.input.setChanged();
               DragonForms.state(this.dragon).dragonmaid$setKnowledge(Knowledge.afterLearning(previous, consumed, perItem, 10000));
               if (this.knowledgeLevel() == previousLevel) {
                  KnowledgeUpgrades.tryUpgrade(this.dragon, this.input.getItem(1), this.input.getItem(2), this.input.getItem(3));
               }

               this.broadcastChanges();
               return true;
            }

            return false;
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
            if (index < 4) {
               if (!this.moveItemStackTo(stack, 4, 40, true)) {
                  return ItemStack.EMPTY;
               }
            } else if (!KnowledgeMaterials.accepts(stack, this.knowledgeLevel()) && !KnowledgeUpgrades.acceptsBook(stack)) {
               if (KnowledgeUpgrades.isBookCandidate(stack) || stack.getItem() instanceof EnchantedBookItem || stack.hasTag() && stack.getTag().contains("StoredEnchantments")) {
                  this.bookFeedback(player, stack);
                  return ItemStack.EMPTY;
               }

               if (index < 31) {
                  if (!this.moveItemStackTo(stack, 31, 40, false)) {
                     return ItemStack.EMPTY;
                  }
               } else if (!this.moveItemStackTo(stack, 4, 31, false)) {
                  return ItemStack.EMPTY;
               }
            } else {
               boolean moved = this.canLearn() && KnowledgeMaterials.accepts(stack, this.knowledgeLevel()) && this.moveItemStackTo(stack, 0, 1, false);
               if (!moved && KnowledgeUpgrades.acceptsBook(stack) && this.upgradeAvailable()) {
                  moved = this.moveItemStackTo(stack, 1, 4, false);
               }

               if (!moved) {
                  return ItemStack.EMPTY;
               }
            }

            if (stack.isEmpty()) {
               slot.setByPlayer(ItemStack.EMPTY);
            } else {
               slot.setChanged();
            }

            slot.onTake(player, stack);
            this.broadcastChanges();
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
      if (!player.level().isClientSide) {
         this.clearContainer(player, this.input);
      }

   }
}
