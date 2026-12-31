package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.ICustomMoveController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent.Key;
import net.neoforged.neoforge.client.event.InputEvent.MouseButton.Post;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class MountedDragonInventoryInput {
   private static DragonBaseEntity mount;
   private static MountedDragonInventoryInput.Sneak sneak = MountedDragonInventoryInput.Sneak.IDLE;

   private MountedDragonInventoryInput() {
   }

   @SubscribeEvent
   public static void key(Key event) {
      Options options = Minecraft.getInstance().options;
      handle(
         options.keyShift.matches(event.getKeyEvent()), options.keyInventory.matches(event.getKeyEvent()), event.getAction()
      );
   }

   @SubscribeEvent
   public static void mouse(Post event) {
      Options options = Minecraft.getInstance().options;
      MouseButtonEvent click = new MouseButtonEvent(0.0, 0.0, event.getMouseButtonInfo());
      handle(options.keyShift.matchesMouse(click), options.keyInventory.matchesMouse(click), event.getAction());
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
   public static void tick(ClientTickEvent.Pre event) {
      trackMount(Minecraft.getInstance());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void movement(MovementInputUpdateEvent event) {
      Minecraft minecraft = Minecraft.getInstance();
      if (event.getEntity() == minecraft.player) {
         trackMount(minecraft);
         if (mount != null) {
            Input keys = event.getInput().keyPresses;
            event.getInput().keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), dismountRequested(), keys.sprint());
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
      DragonBaseEntity current = DragonForms.managedMount(minecraft.player);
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
