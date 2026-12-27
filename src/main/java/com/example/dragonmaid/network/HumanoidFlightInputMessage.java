package com.example.dragonmaid.network;

import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public record HumanoidFlightInputMessage(int vehicle, boolean descend, boolean breathe, boolean strike, boolean guard) {
   public HumanoidFlightInputMessage(int vehicle, boolean descend, boolean breathe, boolean strike) {
      this(vehicle, descend, breathe, strike, false);
   }

   static void encode(HumanoidFlightInputMessage message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.vehicle);
      buffer.writeByte((message.descend ? 1 : 0) | (message.breathe ? 2 : 0) | (message.strike ? 4 : 0) | (message.guard ? 8 : 0));
   }

   static HumanoidFlightInputMessage decode(FriendlyByteBuf buffer) {
      int vehicle = buffer.readVarInt();
      int flags = buffer.readUnsignedByte();
      return new HumanoidFlightInputMessage(vehicle, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0);
   }

   static void handle(HumanoidFlightInputMessage message, Supplier<NetworkEvent.Context> context) {
      NetworkEvent.Context event = (NetworkEvent.Context)context.get();
      event.enqueueWork(() -> message.applyFor(event.getSender()));
      event.setPacketHandled(true);
   }

   public boolean applyFor(ServerPlayer player) {
      if (player != null) {
         Entity flight = player.getVehicle();
         if (flight instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)flight;
            if (dragon.getId() == this.vehicle && HumanoidFlight.validRider(dragon, player)) {
               HumanoidFlight flightR733 = HumanoidFlight.of(dragon);
               boolean descending = this.descend && HumanoidFlight.validPilot(dragon, player);
               flightR733.setDescend(descending);
               flightR733.setRiderAttacks(this.breathe, this.strike);
               boolean guarding = this.guard && HumanoidFlight.emptyHands(player);
               flightR733.setRiderGuard(guarding);
               return this.guard ? guarding : !this.descend || descending || this.breathe || this.strike;
            }
         }
      }

      return false;
   }
}
