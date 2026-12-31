package com.example.dragonmaid.network;

import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.client.WardrobeScreen;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.recall.RecallTracking;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.common.EventBusSubscriber;
import com.example.dragonmaid.compat.net.NetworkDirection;
import com.example.dragonmaid.compat.net.PacketDistributor;
import com.example.dragonmaid.compat.net.NetworkEvent.Context;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class WardrobeMessages {
   private static final Map<ServerPlayer, WardrobeMessages.Session> sessions = new WeakHashMap<>();

   private WardrobeMessages() {
   }

   static void register() {
      DragonNetwork.CHANNEL
         .registerMessage(
            18,
            WardrobeMessages.View.class,
            WardrobeMessages.View::encode,
            WardrobeMessages.View::decode,
            WardrobeMessages.View::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
         );
      DragonNetwork.CHANNEL
         .registerMessage(
            19,
            WardrobeMessages.Apply.class,
            WardrobeMessages.Apply::encode,
            WardrobeMessages.Apply::decode,
            WardrobeMessages.Apply::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
         );
   }

   private static void send(ServerPlayer player, WardrobeMessages.View message) {
      DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
   }

   private static WardrobeMessages.View sync(DragonBaseEntity dragon) {
      return new WardrobeMessages.View(dragon.getId(), dragon.getUUID(), Appearance.of(dragon), WardrobeMessages.Mode.SYNC, dragon.getUUID(), 0);
   }

   @SubscribeEvent
   public static void tracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof DragonBaseEntity dragon && !Appearance.of(dragon).parts().isEmpty()) {
         send(player, sync(dragon));
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sessions.remove(player);
      }
   }

   private static boolean valid(ServerPlayer player, DragonBaseEntity dragon, ItemStack mirror) {
      return player.containerMenu == player.inventoryMenu
         && mirror.is((Item)ModItems.DRAGON_MIRROR.get())
         && mirror.getDamageValue() < mirror.getMaxDamage()
         && DragonForms.canManage(dragon, player)
         && !HumanoidLife.isInjured(dragon);
   }

   public static boolean open(ServerPlayer player, DragonBaseEntity dragon, InteractionHand hand) {
      ItemStack mirror = player.getItemInHand(hand);
      if (!valid(player, dragon, mirror)) {
         return false;
      } else {
         respond(player, dragon, hand, mirror, WardrobeMessages.Mode.OPEN);
         return true;
      }
   }

   private static void respond(ServerPlayer player, DragonBaseEntity dragon, InteractionHand hand, ItemStack mirror, WardrobeMessages.Mode mode) {
      int remaining = mirror.isEmpty() ? 0 : mirror.getMaxDamage() - mirror.getDamageValue();
      UUID token = UUID.randomUUID();
      if (remaining > 0) {
         sessions.put(
            player, new WardrobeMessages.Session(token, dragon.getUUID(), hand, mirror, mirror.getDamageValue(), Appearance.of(dragon), Appearance.key(dragon))
         );
      }

      send(player, new WardrobeMessages.View(dragon.getId(), dragon.getUUID(), Appearance.of(dragon), mode, token, remaining));
   }

   static boolean apply(ServerPlayer player, WardrobeMessages.Apply message) {
      WardrobeMessages.Session s = sessions.get(player);
      if (s != null && s.token.equals(message.token)) {
         sessions.remove(player);
         if (player.serverLevel().getEntity(s.dragon) instanceof DragonBaseEntity dragon
            && player.getItemInHand(s.hand) == s.mirror
            && s.damage == s.mirror.getDamageValue()
            && valid(player, dragon, s.mirror)
            && s.initial.equals(Appearance.of(dragon))
            && s.target.equals(Appearance.key(dragon))
            && message.look.permittedChange(s.initial, s.target)) {
            Appearance.set(dragon, message.look);
            if (s.damage + 1 >= s.mirror.getMaxDamage()) {
               player.onEquippedItemBroken(s.mirror.getItem(), net.minecraft.world.entity.LivingEntity.getSlotForHand(s.hand));
               s.mirror.shrink(1);
            } else {
               s.mirror.setDamageValue(s.damage + 1);
            }

            player.inventoryMenu.broadcastChanges();
            RecallTracking.changed(dragon);
            DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), sync(dragon));
            respond(player, dragon, s.hand, s.mirror, WardrobeMessages.Mode.APPLIED);
            return true;
         }

         return false;
      } else {
         return false;
      }
   }

   public static record Apply(UUID token, Appearance look) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUUID(this.token);
         this.look.write(buf);
      }

      static WardrobeMessages.Apply decode(FriendlyByteBuf buf) {
         return new WardrobeMessages.Apply(buf.readUUID(), Appearance.read(buf));
      }

      void handle(Supplier<Context> context) {
         Context ctx = context.get();
         ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null && !WardrobeMessages.apply(player, this)) {
               WardrobeMessages.send(player, new WardrobeMessages.View(-1, this.token, Appearance.DEFAULT, WardrobeMessages.Mode.REJECTED, this.token, 0));
            }
         });
         ctx.setPacketHandled(true);
      }
   }

   public static enum Mode {
      SYNC,
      OPEN,
      APPLIED,
      REJECTED;

      private Mode() {
      }
   }

   private static record Session(UUID token, UUID dragon, InteractionHand hand, ItemStack mirror, int damage, Appearance initial, String target) {
   }

   public static record View(int id, UUID dragon, Appearance look, WardrobeMessages.Mode mode, UUID token, int remaining) {
      void encode(FriendlyByteBuf buf) {
         buf.writeVarInt(this.id).writeUUID(this.dragon);
         this.look.write(buf);
         buf.writeEnum(this.mode).writeUUID(this.token).writeVarInt(this.remaining);
      }

      static WardrobeMessages.View decode(FriendlyByteBuf buf) {
         return new WardrobeMessages.View(
            buf.readVarInt(),
            buf.readUUID(),
            Appearance.read(buf),
            (WardrobeMessages.Mode)buf.readEnum(WardrobeMessages.Mode.class),
            buf.readUUID(),
            buf.readVarInt()
         );
      }

      void handle(Supplier<Context> context) {
         Context ctx = context.get();
         ctx.enqueueWork(() -> WardrobeScreen.receive(this));
         ctx.setPacketHandled(true);
      }
   }
}
