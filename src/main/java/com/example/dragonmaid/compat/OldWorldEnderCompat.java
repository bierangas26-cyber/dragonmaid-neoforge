package com.example.dragonmaid.compat;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import com.example.dragonmaid.item.ModItems;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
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
      return ModList.get().isLoaded("enigmaticlegacy") && ModList.get().isLoaded("curios");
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

      boolean var3;
      try {
         var3 = validate.getAsBoolean();
      } finally {
         if (previous == null) {
            RESTORING_SEAL.remove();
         } else {
            RESTORING_SEAL.set(previous);
         }
      }

      return var3;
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

      // Resolve the optional API only after both mods are loaded.
      private static final Method CURSED = findHandler("isTheCursedOne");
      private static final Method SUFFERING = findHandler("getSufferingFraction");

      private static Method findHandler(String name) {
         try {
            return Class.forName("com.aizistral.enigmaticlegacy.handlers.SuperpositionHandler", false,
               Loaded.class.getClassLoader()).getMethod(name, Player.class);
         } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("Cannot resolve Enigmatic Legacy API {}", name, e);
            return null;
         }
      }

      private static Object call(Method method, Player player) {
         if (method == null) return null;
         try {
            return method.invoke(null, player);
         } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Enigmatic Legacy integration failed", e);
         }
      }

      private static boolean wearsCursedRing(Player player) {
         return Boolean.TRUE.equals(call(CURSED, player));
      }

      private static double sufferingFraction(Player player) {
         return call(SUFFERING, player) instanceof Number value ? value.doubleValue() : 0.0;
      }

      private static ItemStack equippedSeal(Player player) {
         IDynamicStackHandler charms = CuriosApi.getCuriosInventory(player)
            .resolve()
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
