package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.DragonPanel;
import com.example.dragonmaid.client.PartnerArt;
import com.example.dragonmaid.menu.DragonDetailsMenu;

import com.iafenvoy.iceandfire.screen.gui.DragonScreen;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.screen.handler.DragonScreenHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({DragonScreen.class})
public abstract class DragonDetailsScreenMixin extends AbstractContainerScreen<DragonScreenHandler> {
   protected DragonDetailsScreenMixin(DragonScreenHandler menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
   }

   // [PORT-DEGRADE task-27] 原 @Redirect 目标 com.iafenvoy.iceandfire.CommonProxy.getReferencedMob() 在 CE 1.3.1 已不存在（CommonProxy 类被移除），
   // "客户端龙预览"子功能降级为不拦截，直接使用服务端下发的实体引用。

   @Inject(
      method = {"renderBg"},
      at = {@At(
   value = "INVOKE",
   shift = Shift.AFTER,
   target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
)}
   )
   private void dragonmaid$frame(GuiGraphics graphics, float partial, int mouseX, int mouseY, CallbackInfo ci) {
      AbstractContainerMenu var7 = this.menu;
      if (var7 instanceof DragonDetailsMenu details) {
         PartnerArt.details(graphics, this.leftPos, this.topPos, (DragonScreenHandler)this.menu, details);
      }

   }

   @Inject(
      method = {"renderBg"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$drawAccessorySlots(GuiGraphics graphics, float partial, int mouseX, int mouseY, CallbackInfo ci) {
      if (this.menu instanceof DragonDetailsMenu) {
         graphics.drawManaged(() -> {
            for(int index = 41; index < 46; ++index) {
               Slot slot = ((DragonScreenHandler)this.menu).getSlot(index);
               int x = this.leftPos + slot.x;
               int y = this.topPos + slot.y;
               if (slot.isActive()) {
                  DragonPanel.accessorySlot(graphics, x, y, !slot.hasItem());
               } else {
                  DragonPanel.lockedSlot(graphics, x, y);
               }
            }

         });
      }
   }
}
