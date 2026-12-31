package com.example.dragonmaid.compat;

import auviotre.enigmatic.legacy.handlers.EnigmaticHandler;
import com.example.dragonmaid.item.ModItems;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class OldWorldEnderCompat {
   private static final ThreadLocal<ItemStack> RESTORING_SEAL = new ThreadLocal<>();

   private OldWorldEnderCompat() {
   }

   public static boolean available() {
      return ModList.get().isLoaded("enigmaticlegacyplus") && ModList.get().isLoaded("curios");
   }

   public static void register(IEventBus modBus) {
      if (available()) {
         OldWorldEnderCompat.Loaded.register(modBus);
      }
   }

   public static boolean wearsCursedRing(Player player) {
      return available() && OldWorldEnderCompat.Loaded.wearsCursedRing(player);
   }

   public static double sufferingFraction(Player player) {
      return available() ? OldWorldEnderCompat.Loaded.sufferingFraction(player) : 0.0;
   }

   public static ItemStack equippedSeal(Player player) {
      return available() ? OldWorldEnderCompat.Loaded.equippedSeal(player) : ItemStack.EMPTY;
   }

   public static boolean validateRestoredSeal(ItemStack stack, BooleanSupplier validate) {
      ItemStack previous = RESTORING_SEAL.get();
      RESTORING_SEAL.set(stack);

      try {
         return validate.getAsBoolean();
      } finally {
         if (previous == null) {
            RESTORING_SEAL.remove();
         } else {
            RESTORING_SEAL.set(previous);
         }
      }
   }

   private static final class Loaded {
      private Loaded() {
      }

      private static void register(IEventBus modBus) {
         modBus.addListener(OldWorldEnderCompat.Loaded::setup);
      }

      private static void setup(FMLCommonSetupEvent event) {
         event.enqueueWork(
            () -> CuriosApi.registerCurio(
                  (Item)ModItems.OLD_WORLD_ENDER_SEAL.get(),
                  new ICurioItem() {
                     public boolean canEquip(SlotContext slot, ItemStack stack) {
                        return !slot.cosmetic()
                           && slot.identifier().equals("charm")
                           && slot.entity() instanceof Player player
                           && (OldWorldEnderCompat.RESTORING_SEAL.get() == stack || OldWorldEnderCompat.Loaded.wearsCursedRing(player));
                     }
                  }
               )
         );
      }

      private static boolean wearsCursedRing(Player player) {
         return EnigmaticHandler.isTheCursedOne(player);
      }

      private static double sufferingFraction(Player player) {
         return EnigmaticHandler.getSufferingFraction(player);
      }

      private static ItemStack equippedSeal(Player player) {
         IDynamicStackHandler charms = CuriosApi.getCuriosInventory(player)
            .flatMap(inventory -> inventory.getStacksHandler("charm"))
            .<IDynamicStackHandler>map(ICurioStacksHandler::getStacks)
            .orElse(null);
         if (charms == null) {
            return ItemStack.EMPTY;
         } else {
            for (int slot = 0; slot < charms.getSlots(); slot++) {
               ItemStack stack = charms.getStackInSlot(slot);
               if (stack.is((Item)ModItems.OLD_WORLD_ENDER_SEAL.get())) {
                  return wearsCursedRing(player) ? stack : ItemStack.EMPTY;
               }
            }

            return ItemStack.EMPTY;
         }
      }
   }
}
