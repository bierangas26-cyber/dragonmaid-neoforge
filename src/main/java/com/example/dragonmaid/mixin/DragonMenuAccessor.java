package com.example.dragonmaid.mixin;

import com.iafenvoy.iceandfire.screen.handler.DragonScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * CE 1.3.1 的 DragonScreenHandler 只暴露 getDragonId()/dragonInventory/propertyDelegate，
 * 没有 dragon 字段，故用 @Invoker 走公开方法而不是 @Accessor 读字段。
 * 消费方（DragonNetwork / AccessoryMenuAction）请改为调用 dragonmaid$getDragonId()。
 */
@Mixin(
   value = {DragonScreenHandler.class},
   remap = false
)
public interface DragonMenuAccessor {
   @Invoker("getDragonId")
   int dragonmaid$getDragonId();
}
