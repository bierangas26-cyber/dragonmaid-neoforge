package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.DragonDetailsMenu;
import com.example.dragonmaid.menu.DragonEquipmentSlots;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.uranus.data.EntityPropertyDelegate;
import com.iafenvoy.iceandfire.screen.handler.DragonScreenHandler;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DragonScreenHandler.class})
public abstract class DragonDetailsMenuMixin extends AbstractContainerMenu implements DragonDetailsMenu {
   @Shadow(
      remap = false
   )
   @Final
   private Container dragonInventory;
   // [PORT-DEGRADE task-30] CE 1.3.1 的 DragonScreenHandler 没有 dragon 字段（javap: 仅 dragonInventory / propertyDelegate + getDragonId()）。
   // 改为按 EntityPropertyDelegate.entityId 在 level 中解析；解析不到则保持 null，相关逻辑按 null 降级。
   @Unique
   private EntityDragonBase dragonmaid$dragon;
   @Unique
   private Player dragonmaid$viewer;
   @Unique
   private EntityDragonBase dragonmaid$clientHint;
   @Unique
   private Container dragonmaid$accessoryInventory;
   @Unique
   private SimpleContainerData dragonmaid$pageData;

   protected DragonDetailsMenuMixin(MenuType<?> type, int id) {
      super(type, id);
   }

   @Inject(
      method = {"<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/entity/player/Inventory;Lcom/iafenvoy/uranus/data/EntityPropertyDelegate;)V"},
      remap = false,
      at = {@At("TAIL")}
   )
   private void dragonmaid$appendAccessories(int id, Container gear, Inventory inventory, EntityPropertyDelegate delegate, CallbackInfo ci) {
      this.dragonmaid$viewer = inventory.player;
      this.dragonmaid$dragon = dragonmaid$resolveDragon(delegate, inventory);
      this.dragonmaid$accessoryInventory = this.dragonmaid$dragon != null && !((Level)inventory.player.level()).isClientSide ? DragonForms.state(this.dragonmaid$dragon).dragonmaid$getAccessories() : new DragonAccessoryInventory();
      this.dragonmaid$pageData = new SimpleContainerData(2);

      for(int slot = 0; slot < 5; ++slot) {
         this.addSlot(DragonEquipmentSlots.accessory(this.dragonmaid$accessoryInventory, slot, DragonDetailsMenu.accessoryX(slot), DragonDetailsMenu.accessoryY(slot), this.dragonmaid$viewDragon(), this::dragonmaid$unlockedSlots, () -> this.stillValid(this.dragonmaid$viewer)));
      }

      this.addDataSlots(this.dragonmaid$pageData);
      this.dragonmaid$syncPageData();
      this.dragonmaid$accessoryInventory.startOpen(inventory.player);
   }

   @Unique
   private static EntityDragonBase dragonmaid$resolveDragon(EntityPropertyDelegate delegate, Inventory inventory) {
      if (delegate == null) {
         return null;
      } else {
         Entity resolved = ((Level)inventory.player.level()).getEntity(delegate.entityId);
         return resolved instanceof EntityDragonBase dragon ? dragon : null;
      }
   }

   @Unique
   private void dragonmaid$syncPageData() {
      if (this.dragonmaid$pageData != null && this.dragonmaid$dragon != null && !((Level)this.dragonmaid$dragon.level()).isClientSide) {
         this.dragonmaid$pageData.set(0, DragonAccessories.knowledgeLevel(this.dragonmaid$dragon));
         this.dragonmaid$pageData.set(1, DragonAccessories.unlockedSlots(this.dragonmaid$dragon));
      }

   }

   public void broadcastChanges() {
      this.dragonmaid$syncPageData();
      super.broadcastChanges();
   }

   public EntityDragonBase dragonmaid$viewDragon() {
      return this.dragonmaid$dragon == null ? this.dragonmaid$clientHint : this.dragonmaid$dragon;
   }

   public Container dragonmaid$accessories() {
      return this.dragonmaid$accessoryInventory;
   }

   public int dragonmaid$knowledgeLevel() {
      return this.dragonmaid$dragon != null && !((Level)this.dragonmaid$dragon.level()).isClientSide ? DragonAccessories.knowledgeLevel(this.dragonmaid$dragon) : (this.dragonmaid$pageData == null ? 0 : Math.max(0, this.dragonmaid$pageData.get(0)));
   }

   public int dragonmaid$unlockedSlots() {
      return this.dragonmaid$dragon != null && !((Level)this.dragonmaid$dragon.level()).isClientSide ? DragonAccessories.unlockedSlots(this.dragonmaid$dragon) : (this.dragonmaid$pageData == null ? 0 : Math.max(0, Math.min(5, this.dragonmaid$pageData.get(1))));
   }

   @Inject(
      method = {"stillValid"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$validateOwner(Player player, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase target = this.dragonmaid$viewDragon();
      // [PORT-DEGRADE task-30] 解析不到龙实体时视为菜单不可用，避免下游 NPE
      if (target == null) {
         cir.setReturnValue(false);
         return;
      }
      cir.setReturnValue(DragonAccessories.canManage(target, player) && this.dragonInventory.stillValid(player) && (((Level)player.level()).isClientSide || !target.hasInventoryChanged(this.dragonInventory)));
   }

   public void clicked(int slot, int button, ClickType type, Player player) {
      if (slot < 41 || slot >= 46 || ((Slot)this.slots.get(slot)).isActive()) {
         if (player.containerMenu == this && this.stillValid(player)) {
            super.clicked(slot, button, type, player);
         }

      }
   }

   public boolean canDragTo(Slot slot) {
      return slot.isActive() && this.stillValid(this.dragonmaid$viewer) && super.canDragTo(slot);
   }

   public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
      return slot.isActive() && this.stillValid(this.dragonmaid$viewer) && super.canTakeItemForPickAll(stack, slot);
   }

   @Inject(
      method = {"quickMoveStack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$moveEquipment(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
      cir.setReturnValue(this.dragonmaid$quickMove(player, index));
   }

   @Unique
   private ItemStack dragonmaid$quickMove(Player player, int index) {
      if (player.containerMenu == this && this.stillValid(player) && index >= 0 && index < this.slots.size()) {
         Slot slot = (Slot)this.slots.get(index);
         if (slot.isActive() && slot.mayPickup(player) && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (index >= 5 && index < 41) {
               boolean moved = false;

               for(int gear : new int[]{1, 2, 3, 4, 0}) {
                  if (!((Slot)this.slots.get(gear)).hasItem() && ((Slot)this.slots.get(gear)).mayPlace(stack)) {
                     moved = this.moveItemStackTo(stack, gear, gear + 1, false);
                     break;
                  }
               }

               if (!moved && DragonAccessories.accepts(stack, this.dragonmaid$viewDragon(), this.dragonmaid$accessoryInventory, this.dragonmaid$unlockedSlots(), -1)) {
                  moved = this.moveItemStackTo(stack, 41, 41 + this.dragonmaid$unlockedSlots(), false);
               }

               if (!moved) {
                  moved = index < 32 ? this.moveItemStackTo(stack, 32, 41, false) : this.moveItemStackTo(stack, 5, 32, false);
               }

               if (!moved) {
                  return ItemStack.EMPTY;
               }
            } else if (!this.moveItemStackTo(stack, 5, 41, true)) {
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

   @Inject(
      method = {"removed"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$closeAccessories(Player player, CallbackInfo ci) {
      if (this.dragonmaid$accessoryInventory != null) {
         this.dragonmaid$accessoryInventory.stopOpen(player);
      }

   }
}
