package com.example.dragonmaid.network;

import com.example.dragonmaid.client.PlayerKatanaPose;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public record PlayerKatanaDrawMessage(int entityId, UUID uuid) {
   private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("dragonmaid", "player_katana_draw"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1"));

   static void register() {
      CHANNEL.registerMessage(0, PlayerKatanaDrawMessage.class, (message, buffer) -> {
         buffer.writeVarInt(message.entityId);
         buffer.writeUUID(message.uuid);
      }, (buffer) -> new PlayerKatanaDrawMessage(buffer.readVarInt(), buffer.readUUID()), (message, supplier) -> {
         NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
         context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlayerKatanaPose.startDraw(message.entityId, message.uuid)));
         context.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   public static void send(ServerPlayer viewer, ServerPlayer wielder) {
      if (viewer.connection.connection.channel() != null && CHANNEL.isRemotePresent(viewer.connection.connection)) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), new PlayerKatanaDrawMessage(wielder.getId(), wielder.getUUID()));
      }

   }
}
