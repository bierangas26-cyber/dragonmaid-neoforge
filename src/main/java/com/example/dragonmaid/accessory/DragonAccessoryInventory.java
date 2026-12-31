package com.example.dragonmaid.accessory;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

public final class DragonAccessoryInventory extends SimpleContainer {
   public static final int CAPACITY = 5;
   private final EntityDragonBase owner;
   private boolean loading;
   final DragonAccessoryInventory.Effects effects = new DragonAccessoryInventory.Effects();

   public DragonAccessoryInventory() {
      this((EntityDragonBase)null);
   }

   public DragonAccessoryInventory(EntityDragonBase owner) {
      super(5);
      this.owner = owner;
   }

   public void setChanged() {
      super.setChanged();
      this.invalidateEffects();
   }

   public void invalidateEffects() {
      this.effects.dirty = true;
      if (this.owner != null && !this.loading) {
         DragonAccessories.refresh(this.owner);
      }

   }

   public ItemStack removeItemNoUpdate(int slot) {
      ItemStack removed = super.removeItemNoUpdate(slot);
      if (!removed.isEmpty()) {
         this.invalidateEffects();
      }

      return removed;
   }

   public int getMaxStackSize() {
      return 1;
   }

   public void setItem(int slot, ItemStack stack) {
      if (stack.getCount() > 1) {
         stack = stack.copy();
         stack.setCount(1);
      }

      super.setItem(slot, stack);
   }

   public ListTag save() {
      ListTag result = new ListTag();

      for(int slot = 0; slot < 5; ++slot) {
         ItemStack stack = this.getItem(slot);
         if (!stack.isEmpty()) {
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("Slot", (byte)slot);
            result.add(entry);
         }
      }

      return result;
   }

   public void load(ListTag entries) {
      this.loading = true;

      try {
         this.clearContent();

         for(int i = 0; i < entries.size(); ++i) {
            CompoundTag entry = entries.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot >= 0 && slot < 5 && entry.contains("Slot", 99)) {
               this.setItem(slot, ItemStack.of(entry));
            }
         }
      } finally {
         this.loading = false;
         this.effects.healingTicks = 0;
         this.invalidateEffects();
      }

   }

   static final class Effects {
      boolean dirty = true;
      int stage = -1;
      int slots = -1;
      int adapters = -1;
      boolean eligible;
      double armor;
      double armorToughness;
      boolean regenerates;
      boolean enhancesBreath;
      double breathDamageBonus;
      BoneSealBonuses boneSeal = BoneSealBonuses.EMPTY;
      int livingSeal;
      int storageSlots;
      int healingTicks;
      Set<ResourceLocation> activeEffects = Set.of();

      Effects() {
      }
   }
}
