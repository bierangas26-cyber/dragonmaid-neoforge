package com.example.dragonmaid.network;

import com.example.dragonmaid.compat.StackCodec;
import com.example.dragonmaid.compat.net.NetworkDirection;
import com.example.dragonmaid.compat.net.PacketDistributor;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public record OldWorldEnderActivation(ItemStack stack) {
    static void register() {
        DragonNetwork.CHANNEL.registerMessage(
            24,
            OldWorldEnderActivation.class,
            (message, buffer) -> buffer.writeNbt(StackCodec.save(message.stack, new CompoundTag())),
            buffer -> new OldWorldEnderActivation(StackCodec.load(buffer.readNbt())),
            (message, supplier) -> {
                var context = supplier.get();
                context.enqueueWork(() -> Minecraft.getInstance().gameRenderer.displayItemActivation(message.stack));
                context.setPacketHandled(true);
            },
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void send(ServerPlayer player, ItemStack stack) {
        if (player.connection != null) {
            DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OldWorldEnderActivation(stack.copy()));
        }
    }
}
