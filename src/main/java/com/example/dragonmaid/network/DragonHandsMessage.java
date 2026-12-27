package com.example.dragonmaid.network;

import com.example.dragonmaid.accessory.DragonHands;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record DragonHandsMessage(ResourceLocation dimension, int entityId, UUID uuid, ItemStack main, ItemStack off, boolean tridentAway) {
   public DragonHandsMessage(ResourceLocation dimension, int entityId, UUID uuid, ItemStack main, ItemStack off) {
      this(dimension, entityId, uuid, main, off, false);
   }

   public static DragonHandsMessage of(EntityDragonBase dragon) {
      return new DragonHandsMessage(com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location(), dragon.getId(), dragon.getUUID(), DragonHands.mainHand(dragon).copy(), DragonHands.offHand(dragon).copy(), DragonHands.inventory(dragon).tridentAway());
   }

   public static void encode(DragonHandsMessage message, FriendlyByteBuf buffer) {
      buffer.writeResourceLocation(message.dimension);
      buffer.writeVarInt(message.entityId);
      buffer.writeUUID(message.uuid);
      buffer.writeItem(message.main);
      buffer.writeItem(message.off);
      if (message.tridentAway) {
         buffer.writeBoolean(true);
      }

   }

   public static DragonHandsMessage decode(FriendlyByteBuf buffer) {
      return new DragonHandsMessage(buffer.readResourceLocation(), buffer.readVarInt(), buffer.readUUID(), buffer.readItem(), buffer.readItem(), buffer.isReadable() && buffer.readBoolean());
   }

   public static void handle(DragonHandsMessage message, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DragonHandsMessage.Client.accept(message)));
      context.setPacketHandled(true);
   }

   private static final class Client {
      private Client() {
      }

      static void accept(DragonHandsMessage message) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null && level.dimension().location().equals(message.dimension)) {
            Entity hands = level.getEntity(message.entityId);
            if (hands instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)hands;
               if (dragon.getUUID().equals(message.uuid)) {
                  DragonHands handsR370 = DragonHands.inventory(dragon);
                  handsR370.setItem(0, message.main);
                  handsR370.setItem(1, message.off);
                  handsR370.applyFlightView(message.tridentAway);
                  return;
               }
            }
         }

      }
   }
}
