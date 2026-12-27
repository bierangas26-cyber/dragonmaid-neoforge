package com.example.dragonmaid.network;

import com.example.dragonmaid.client.ClientBreathAnimations;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record BreathForecastMessage(ResourceLocation dimension, int entityId, UUID uuid, long round, int revision, int sequence, long fireAt) {
   public static void encode(BreathForecastMessage m, FriendlyByteBuf b) {
      b.writeResourceLocation(m.dimension);
      b.writeVarInt(m.entityId);
      b.writeUUID(m.uuid);
      b.writeLong(m.round);
      b.writeVarInt(m.revision);
      b.writeVarInt(m.sequence);
      b.writeLong(m.fireAt);
   }

   public static BreathForecastMessage decode(FriendlyByteBuf b) {
      return new BreathForecastMessage(b.readResourceLocation(), b.readVarInt(), b.readUUID(), b.readLong(), b.readVarInt(), b.readVarInt(), b.readLong());
   }

   public static void handle(BreathForecastMessage m, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBreathAnimations.forecast(m)));
      context.setPacketHandled(true);
   }
}
