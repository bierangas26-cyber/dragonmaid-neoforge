package com.example.dragonmaid.mixin;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({EntityDragonBase.class})
public interface DragonCommandAccessor {
   @Invoker(
      value = "updateAttributes",
      remap = false
   )
   void dragonmaid$refreshCommandAttributes();
}
