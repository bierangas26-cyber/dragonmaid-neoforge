package com.example.dragonmaid.network;

import com.example.dragonmaid.client.ClientBreathWaves;
import com.example.dragonmaid.combat.BreathFan;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record BreathWaveMessage(ResourceLocation dimension, BreathFan fan, boolean ice, long gameTime, int sourceId, UUID sourceUuid) {
   public BreathWaveMessage(ResourceLocation dimension, BreathFan fan, boolean ice, long gameTime) {
      this(dimension, fan, ice, gameTime, -1, (UUID)null);
   }

   public static void encode(BreathWaveMessage message, FriendlyByteBuf buffer) {
      buffer.writeResourceLocation(message.dimension);
      writeVector(buffer, message.fan.origin());
      writeVector(buffer, message.fan.forward());
      buffer.writeDouble(message.fan.range());
      buffer.writeDouble(message.fan.halfAngle());
      buffer.writeDouble(message.fan.speed());
      buffer.writeBoolean(message.ice);
      buffer.writeLong(message.gameTime);
      buffer.writeBoolean(message.sourceUuid != null);
      if (message.sourceUuid != null) {
         buffer.writeVarInt(message.sourceId);
         buffer.writeUUID(message.sourceUuid);
      }

   }

   public static BreathWaveMessage decode(FriendlyByteBuf buffer) {
      ResourceLocation dimension = buffer.readResourceLocation();
      BreathFan fan = new BreathFan(readVector(buffer), readVector(buffer), buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
      boolean ice = buffer.readBoolean();
      long time = buffer.readLong();
      return buffer.isReadable() && buffer.readBoolean() ? new BreathWaveMessage(dimension, fan, ice, time, buffer.readVarInt(), buffer.readUUID()) : new BreathWaveMessage(dimension, fan, ice, time);
   }

   private static void writeVector(FriendlyByteBuf buffer, Vec3 vector) {
      buffer.writeDouble(vector.x);
      buffer.writeDouble(vector.y);
      buffer.writeDouble(vector.z);
   }

   private static Vec3 readVector(FriendlyByteBuf buffer) {
      return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
   }

   public static void handle(BreathWaveMessage message, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientBreathWaves.accept(message)));
      context.setPacketHandled(true);
   }
}
