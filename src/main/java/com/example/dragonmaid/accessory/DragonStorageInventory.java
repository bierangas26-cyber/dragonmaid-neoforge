package com.example.dragonmaid.accessory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public final class DragonStorageInventory extends SimpleContainer {
   private DragonStorage.PickupMode mode = DragonStorage.PickupMode.OFF;
   private int revision;

   public DragonStorageInventory() {
      super(27);
   }

   public DragonStorage.PickupMode pickupMode() {
      return this.mode;
   }

   public void setPickupMode(DragonStorage.PickupMode mode) {
      this.mode = mode;
   }

   public int revision() {
      return this.revision;
   }

   public void setChanged() {
      super.setChanged();
      ++this.revision;
   }

   public ItemStack removeItemNoUpdate(int slot) {
      ItemStack stack = super.removeItemNoUpdate(slot);
      if (!stack.isEmpty()) {
         ++this.revision;
      }

      return stack;
   }

   public void loadPickupMode(String saved) {
      for(DragonStorage.PickupMode choice : DragonStorage.PickupMode.values()) {
         if (choice.name().equals(saved)) {
            this.mode = choice;
            return;
         }
      }

      this.mode = DragonStorage.PickupMode.OFF;
   }

   public ListTag save() {
      ListTag result = new ListTag();

      for(int slot = 0; slot < this.getContainerSize(); ++slot) {
         if (!this.getItem(slot).isEmpty()) {
            CompoundTag entry = this.getItem(slot).save(new CompoundTag());
            entry.putInt("Slot", slot);
            result.add(entry);
         }
      }

      return result;
   }

   public void load(ListTag entries) {
      this.clearContent();

      for(int i = 0; i < entries.size(); ++i) {
         CompoundTag entry = entries.getCompound(i);
         int slot = entry.getInt("Slot");
         if (entry.contains("Slot", 99) && slot >= 0 && slot < this.getContainerSize()) {
            this.setItem(slot, ItemStack.of(entry));
         }
      }

   }
}
