package com.example.dragonmaid.accessory;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.item.ItemStack;

public final class DragonStorage {
   public static final int CAPACITY = 27;

   private DragonStorage() {
   }

   public static int unlockedSlots(EntityDragonBase dragon) {
      if (dragon != null && dragon.isTame() && dragon.getOwnerUUID() != null) {
         int rows = Math.min(3, DragonAccessories.knowledgeLevel(dragon));
         int basic = Math.max(0, rows) * 9;
         return basic == 27 ? 27 : Math.min(27, basic + DragonAccessories.bonusStorageSlots(dragon));
      } else {
         return 0;
      }
   }

   public static DragonStorage.PickupMode pickupMode(EntityDragonBase dragon) {
      return DragonForms.state(dragon).dragonmaid$getStorage().pickupMode();
   }

   public static void cyclePickupMode(EntityDragonBase dragon) {
      DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && unlockedSlots(dragon) > 0) {
         storage.setPickupMode(storage.pickupMode().next());
      }

   }

   public static boolean canPickup(EntityDragonBase dragon, ItemStack incoming) {
      if (!incoming.isEmpty() && pickupMode(dragon) != DragonStorage.PickupMode.OFF) {
         DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();
         int slots = unlockedSlots(dragon);
         boolean known = storage.pickupMode() == DragonStorage.PickupMode.ALL;
         boolean room = false;

         for(int i = 0; i < slots; ++i) {
            ItemStack stored = storage.getItem(i);
            if (stored.is(incoming.getItem())) {
               known = true;
            }

            if (stored.isEmpty() || ItemStack.isSameItemSameTags(stored, incoming) && stored.getCount() < Math.min(storage.getMaxStackSize(), stored.getMaxStackSize())) {
               room = true;
            }

            if (known && room) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean hasPickupRoom(EntityDragonBase dragon) {
      DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();
      if (storage.pickupMode() == DragonStorage.PickupMode.OFF) {
         return false;
      } else {
         int slots = unlockedSlots(dragon);
         boolean known = storage.pickupMode() == DragonStorage.PickupMode.ALL;
         boolean room = false;

         for(int i = 0; i < slots; ++i) {
            ItemStack stack = storage.getItem(i);
            if (!stack.isEmpty()) {
               known = true;
            }

            if (stack.isEmpty() || stack.getCount() < Math.min(storage.getMaxStackSize(), stack.getMaxStackSize())) {
               room = true;
            }

            if (known && room) {
               return true;
            }
         }

         return false;
      }
   }

   public static ItemStack insert(EntityDragonBase dragon, ItemStack incoming) {
      if (!incoming.isEmpty() && !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         int slots = unlockedSlots(dragon);
         if (slots == 0) {
            return incoming;
         } else {
            DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();
            ItemStack rest = incoming.copy();
            int limit = Math.min(storage.getMaxStackSize(), rest.getMaxStackSize());

            for(int i = 0; i < slots && !rest.isEmpty(); ++i) {
               ItemStack stored = storage.getItem(i);
               if (!stored.isEmpty() && ItemStack.isSameItemSameTags(stored, rest)) {
                  int count = Math.min(rest.getCount(), limit - stored.getCount());
                  if (count > 0) {
                     stored.grow(count);
                     rest.shrink(count);
                     storage.setChanged();
                  }
               }
            }

            for(int i = 0; i < slots && !rest.isEmpty(); ++i) {
               if (storage.getItem(i).isEmpty()) {
                  storage.setItem(i, rest.split(limit));
               }
            }

            return rest.isEmpty() ? ItemStack.EMPTY : rest;
         }
      } else {
         return incoming;
      }
   }

   public static enum PickupMode {
      ALL,
      OFF,
      MATCHING;

      private PickupMode() {
      }

      public DragonStorage.PickupMode next() {
         DragonStorage.PickupMode var10000;
         switch (this) {
            case OFF:
               var10000 = MATCHING;
               break;
            case MATCHING:
               var10000 = ALL;
               break;
            case ALL:
               var10000 = OFF;
               break;
            default:
               throw new IncompatibleClassChangeError();
         }

         return var10000;
      }
   }
}
