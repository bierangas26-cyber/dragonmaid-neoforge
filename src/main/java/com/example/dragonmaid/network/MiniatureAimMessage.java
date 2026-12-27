package com.example.dragonmaid.network;

import com.example.dragonmaid.combat.MiniatureShoulder;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record MiniatureAimMessage(ResourceLocation dimension, int dragonId, UUID dragonUuid, int targetId) {
   public static MiniatureAimMessage of(EntityDragonBase dragon, int targetId) {
      return new MiniatureAimMessage(com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location(), dragon.getId(), dragon.getUUID(), targetId);
   }

   public static void encode(MiniatureAimMessage m, FriendlyByteBuf out) {
      out.writeResourceLocation(m.dimension);
      out.writeVarInt(m.dragonId);
      out.writeUUID(m.dragonUuid);
      out.writeVarInt(m.targetId);
   }

   public static MiniatureAimMessage decode(FriendlyByteBuf in) {
      return new MiniatureAimMessage(in.readResourceLocation(), in.readVarInt(), in.readUUID(), in.readVarInt());
   }

   public static void handle(MiniatureAimMessage m, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MiniatureAimMessage.Client.apply(m)));
      context.setPacketHandled(true);
   }

   private static final class Client {
      private Client() {
      }

      static void apply(MiniatureAimMessage m) {
         ClientLevel world = Minecraft.getInstance().level;
         if (world != null && world.dimension().location().equals(m.dimension)) {
            Entity var3 = world.getEntity(m.dragonId);
            if (var3 instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)var3;
               if (dragon.getUUID().equals(m.dragonUuid)) {
                  ((MiniatureShoulder.AimHolder)dragon).dragonmaid$shoulderAim(m.targetId);
               }
            }
         }

      }
   }
}
