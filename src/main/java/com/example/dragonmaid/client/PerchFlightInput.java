package com.example.dragonmaid.client;

import com.example.dragonmaid.movement.PerchFlight;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.PerchFlightInputMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class PerchFlightInput {
   private static WeakReference<LocalPlayer> previousPlayer = new WeakReference((Object)null);
   private static boolean previousShift;
   private static int sent = -1;

   private PerchFlightInput() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void read(MovementInputUpdateEvent event) {
      Player input = event.getEntity();
      if (input instanceof LocalPlayer player) {
         Input var8 = event.getInput();
         boolean available = Minecraft.getInstance().screen == null;
         boolean jump = available && var8.jumping;
         boolean shift = available && var8.shiftKeyDown;
         if (previousPlayer.get() != player) {
            previousPlayer = new WeakReference(player);
            sent = -1;
            previousShift = shift;
         }

         boolean pressed = shift && !previousShift;
         previousShift = var8.shiftKeyDown;
         if (player.isVehicle() && !player.getPassengers().stream().noneMatch(EntityDragonBase.class::isInstance)) {
            int keys = (jump ? 1 : 0) | (shift ? 2 : 0);
            PerchFlight.setLocalInput(player, jump, shift);
            if (sent != keys || pressed) {
               sent = keys;
               DragonNetwork.CHANNEL.sendToServer(new PerchFlightInputMessage(jump, shift, pressed && PerchFlight.hasFooting(player)));
            }

         } else {
            sent = -1;
         }
      }
   }
}
