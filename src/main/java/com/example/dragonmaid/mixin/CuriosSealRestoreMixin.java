package com.example.dragonmaid.mixin;

import com.example.dragonmaid.compat.OldWorldEnderCompat;
import com.example.dragonmaid.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

@Pseudo
@Mixin(
   targets = {"top.theillusivec4.curios.common.capability.CurioInventory"},
   remap = false
)
abstract class CuriosSealRestoreMixin {
   // Curios 9.5.1 validates equipped stacks before cosmetics while rebuilding a slot.
   @Redirect(
      method = {"lambda$init$0"},
      at = @At(
         value = "INVOKE",
         ordinal = 0,
         target = "Ltop/theillusivec4/curios/api/type/inventory/IDynamicStackHandler;isItemValid(ILnet/minecraft/world/item/ItemStack;)Z"
      ),
      require = 0
   )
   private boolean dragonmaid$validateRestoredSeal(IDynamicStackHandler slots, int index, ItemStack stack) {
      return stack.is((Item)ModItems.OLD_WORLD_ENDER_SEAL.get())
         ? OldWorldEnderCompat.validateRestoredSeal(stack, () -> slots.isItemValid(index, stack))
         : slots.isItemValid(index, stack);
   }
}
