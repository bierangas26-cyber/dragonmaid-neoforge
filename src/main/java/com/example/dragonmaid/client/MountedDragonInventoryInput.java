package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.util.ICustomMoveController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseButton.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class MountedDragonInventoryInput {
   private static EntityDragonBase mount;
   private static MountedDragonInventoryInput.Sneak sneak = MountedDragonInventoryInput.Sneak.IDLE;

   private MountedDragonInventoryInput() {
   }

   @SubscribeEvent
   public static void key(Key event) {
      Options options = Minecraft.getInstance().options;
      handle(
         options.keyShift.matches(event.getKey(), event.getScanCode()), options.keyInventory.matches(event.getKey(), event.getScanCode()), event.getAction()
      );
   }

   @SubscribeEvent
   public static void mouse(Post event) {
      Options options = Minecraft.getInstance().options;
      handle(options.keyShift.matchesMouse(event.getButton()), options.keyInventory.matchesMouse(event.getButton()), event.getAction());
   }

   private static void handle(boolean sneakKey, boolean inventoryKey, int action) {
      if (sneakKey || inventoryKey) {
         Minecraft minecraft = Minecraft.getInstance();
         LocalPlayer player = minecraft.player;
         if (trackMount(minecraft)) {
            if (sneakKey) {
               if (action == 1) {
                  sneak = HumanoidFlight.dismountInAir(player) ? MountedDragonInventoryInput.Sneak.HELD_IN_FLIGHT : MountedDragonInventoryInput.Sneak.HELD;
               } else if (action == 0) {
                  sneak = sneak == MountedDragonInventoryInput.Sneak.HELD ? MountedDragonInventoryInput.Sneak.RELEASED : MountedDragonInventoryInput.Sneak.IDLE;
               }
            }

            if (inventoryKey
               && action != 0
               && sneak != MountedDragonInventoryInput.Sneak.IDLE
               && sneak != MountedDragonInventoryInput.Sneak.RELEASED
               && minecraft.options.keyInventory.consumeClick()) {
               if (sneak != MountedDragonInventoryInput.Sneak.USED_FOR_INVENTORY) {
                  sneak = MountedDragonInventoryInput.Sneak.USED_FOR_INVENTORY;
                  player.sendOpenInventory();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.START) {
         trackMount(Minecraft.getInstance());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void movement(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (event.getEntity() == minecraft.player) {
         trackMount(minecraft);
         if (mount != null) {
            event.getInput().shiftKeyDown = dismountRequested();
            if (sneak == MountedDragonInventoryInput.Sneak.RELEASED) {
               sneak = MountedDragonInventoryInput.Sneak.IDLE;
            }
         }
      }
   }

   public static boolean nativeDismount(ICustomMoveController controller, boolean original) {
      trackMount(Minecraft.getInstance());
      return controller == mount ? dismountRequested() : original;
   }

   private static boolean dismountRequested() {
      return sneak == MountedDragonInventoryInput.Sneak.RELEASED || sneak == MountedDragonInventoryInput.Sneak.HELD_IN_FLIGHT;
   }

   private static boolean trackMount(Minecraft minecraft) {
      EntityDragonBase current = DragonForms.managedMount(minecraft.player);
      boolean acceptsInput = current != null && minecraft.screen == null && minecraft.getOverlay() == null && minecraft.isWindowActive();
      if (current != mount || !acceptsInput) {
         sneak = MountedDragonInventoryInput.Sneak.IDLE;
      }

      mount = current;
      return acceptsInput;
   }

   private static enum Sneak {
      IDLE,
      HELD,
      HELD_IN_FLIGHT,
      USED_FOR_INVENTORY,
      RELEASED;

      private Sneak() {
      }
   }
}
