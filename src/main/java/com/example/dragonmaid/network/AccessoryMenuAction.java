package com.example.dragonmaid.network;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.AccessoryMenu;
import com.example.dragonmaid.menu.KnowledgeMenu;
import com.example.dragonmaid.menu.RelationshipMenu;
import com.example.dragonmaid.mixin.DragonMenuAccessor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.screen.handler.DragonScreenHandler;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public record AccessoryMenuAction(int menuId, int entityId, UUID uuid, boolean relationship) {
   public AccessoryMenuAction(int menuId, int entityId, UUID uuid) {
      this(menuId, entityId, uuid, false);
   }

   public static void encode(AccessoryMenuAction message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.menuId);
      buffer.writeVarInt(message.entityId);
      buffer.writeUUID(message.uuid);
      buffer.writeBoolean(message.relationship);
   }

   public static AccessoryMenuAction decode(FriendlyByteBuf buffer) {
      return new AccessoryMenuAction(buffer.readVarInt(), buffer.readVarInt(), buffer.readUUID(), buffer.readBoolean());
   }

   public static void handle(AccessoryMenuAction message, Supplier<NetworkEvent.Context> supplier) {
      NetworkEvent.Context context = (NetworkEvent.Context)supplier.get();
      context.enqueueWork(() -> message.openFor(context.getSender()));
      context.setPacketHandled(true);
   }

   /**
    * [PORT-DEGRADE] CE 1.3.1 的 DragonScreenHandler 没有 dragon 字段；通过 mixin accessor 的
    * getDragonId() 取 id，再在 ServerLevel 里解析实体。解析不到返回 null，调用方跳过原逻辑。
    */
   public static EntityDragonBase dragonFromMenu(ServerPlayer player, AbstractContainerMenu menu) {
      if (menu instanceof DragonScreenHandler handler && player != null && player.level() instanceof ServerLevel level) {
         int id = ((DragonMenuAccessor)handler).dragonmaid$getDragonId();
         Entity entity = level.getEntity(id);
         if (entity instanceof EntityDragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }

   public boolean openFor(ServerPlayer player) {
      if (player != null && player.containerMenu.containerId == this.menuId && player.containerMenu instanceof DragonScreenHandler) {
         EntityDragonBase dragon = dragonFromMenu(player, player.containerMenu);
         if (dragon != null && DragonAccessories.canManage(dragon, player) && dragon.getId() == this.entityId && dragon.getUUID().equals(this.uuid) && player.containerMenu.stillValid(player)) {
            return this.relationship ? openRelationship(player, dragon) : open(player, dragon);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean open(ServerPlayer player, EntityDragonBase dragon) {
      if (!DragonAccessories.canManage(dragon, player)) {
         return false;
      } else {
         NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) -> new AccessoryMenu(id, inventory, dragon), Component.translatable("menu.dragonmaid.accessories")), (buffer) -> {
            buffer.writeVarInt(dragon.getId());
            buffer.writeUUID(dragon.getUUID());
         });
         AbstractContainerMenu var3 = player.containerMenu;
         if (var3 instanceof AccessoryMenu) {
            AccessoryMenu menu = (AccessoryMenu)var3;
            if (menu.dragon() == dragon) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean openKnowledge(ServerPlayer player, EntityDragonBase dragon) {
      if (!DragonForms.canManage(dragon, player)) {
         return false;
      } else {
         NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) -> new KnowledgeMenu(id, inventory, dragon), Component.translatable("menu.dragonmaid.knowledge")), (buffer) -> {
            buffer.writeVarInt(dragon.getId());
            buffer.writeUUID(dragon.getUUID());
         });
         AbstractContainerMenu var3 = player.containerMenu;
         if (var3 instanceof KnowledgeMenu) {
            KnowledgeMenu menu = (KnowledgeMenu)var3;
            if (menu.dragon() == dragon) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean openRelationship(ServerPlayer player, EntityDragonBase dragon) {
      if (!DragonForms.canManage(dragon, player)) {
         return false;
      } else {
         NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) -> new RelationshipMenu(id, inventory, dragon), Component.translatable("menu.dragonmaid.relationship")), (buffer) -> {
            buffer.writeVarInt(dragon.getId());
            buffer.writeUUID(dragon.getUUID());
         });
         AbstractContainerMenu var3 = player.containerMenu;
         if (var3 instanceof RelationshipMenu) {
            RelationshipMenu menu = (RelationshipMenu)var3;
            if (menu.dragon() == dragon) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean transform(ServerPlayer player, EntityDragonBase dragon) {
      if (player != null && DragonForms.canManage(dragon, player) && player.containerMenu.stillValid(player)) {
         AbstractContainerMenu current = player.containerMenu;
         EntityDragonBase var10000;
         if (current instanceof DragonScreenHandler) {
            var10000 = dragonFromMenu(player, current);
         } else if (current instanceof AccessoryMenu) {
            AccessoryMenu menu = (AccessoryMenu)current;
            var10000 = menu.dragon();
         } else if (current instanceof KnowledgeMenu) {
            KnowledgeMenu menu = (KnowledgeMenu)current;
            var10000 = menu.dragon();
         } else if (current instanceof RelationshipMenu) {
            RelationshipMenu menu = (RelationshipMenu)current;
            var10000 = menu.dragon();
         } else {
            var10000 = null;
         }

         EntityDragonBase viewed = var10000;
         if (viewed == dragon && DragonForms.toggle(dragon, player)) {
            player.closeContainer();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
