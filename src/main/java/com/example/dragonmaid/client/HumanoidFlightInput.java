package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.DragonShield;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.HumanoidFlightInputMessage;
import com.iafenvoy.iceandfire.registry.IafKeybindings;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class HumanoidFlightInput {
   private static EntityDragonBase previousMount;
   private static boolean wasDescending;
   private static boolean wasBreathing;
   private static boolean wasStriking;
   private static boolean wasGuarding;

   private HumanoidFlightInput() {
   }

   @SubscribeEvent
   public static void tick(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft minecraft = Minecraft.getInstance();
         LocalPlayer player = minecraft.player;
         if (player != null) {
            Entity usable = player.getVehicle();
            if (usable instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)usable;
               if (HumanoidFlight.validRider(dragon, player)) {
                  boolean usableR872 = minecraft.screen == null;
                  boolean descend = usableR872 && IafKeybindings.DRAGON_DOWN != null && IafKeybindings.DRAGON_DOWN.isDown();
                  boolean breathe = usableR872 && IafKeybindings.DRAGON_BREATH != null && IafKeybindings.DRAGON_BREATH.isDown();
                  boolean strike = usableR872 && IafKeybindings.DRAGON_STRIKE != null && IafKeybindings.DRAGON_STRIKE.isDown();
                  boolean guard = usableR872 && minecraft.options.keyUse.isDown() && HumanoidFlight.emptyHands(player) && DragonShield.hasGuardEquipment(dragon);
                  HumanoidFlight.of(dragon).setDescend(descend);
                  HumanoidFlight.of(dragon).setRiderAttacks(breathe, strike);
                  if (dragon != previousMount || descend != wasDescending || breathe != wasBreathing || strike != wasStriking || guard != wasGuarding) {
                     previousMount = dragon;
                     wasDescending = descend;
                     wasBreathing = breathe;
                     wasStriking = strike;
                     wasGuarding = guard;
                     DragonNetwork.CHANNEL.sendToServer(new HumanoidFlightInputMessage(dragon.getId(), descend, breathe, strike, guard));
                  }

                  return;
               }
            }
         }

         previousMount = null;
         wasDescending = false;
         wasBreathing = false;
         wasStriking = false;
         wasGuarding = false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void reserveGuardUse(InputEvent.InteractionKeyMappingTriggered event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (event.isUseItem() && player != null) {
         Entity var3 = player.getVehicle();
         if (var3 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var3;
            if (HumanoidFlight.validRider(dragon, player) && HumanoidFlight.emptyHands(player) && DragonShield.hasGuardEquipment(dragon)) {
               event.setSwingHand(false);
               event.setCanceled(true);
            }
         }
      }

   }
}
