package com.example.dragonmaid.mixin;

import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForge;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForgeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {BlockEntityDragonForgeInput.class},
   remap = false
)
public interface DragonForgeInputAccessor {
   @Accessor(
      value = "core",
      remap = false
   )
   BlockEntityDragonForge dragonmaid$getForgeCore();
}
