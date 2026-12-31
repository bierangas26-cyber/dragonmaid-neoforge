package com.example.dragonmaid.network;

import com.example.dragonmaid.client.CombatSettingsScreen;
import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.menu.AccessoryMenu;
import com.example.dragonmaid.menu.DragonDetailsMenu;
import com.example.dragonmaid.menu.KnowledgeMenu;
import com.example.dragonmaid.menu.RelationshipMenu;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

public final class CombatListMessages {
   private CombatListMessages() {
   }

   public static void register() {
      DragonNetwork.CHANNEL
         .registerMessage(
            20,
            CombatListMessages.Edit.class,
            CombatListMessages.Edit::encode,
            CombatListMessages.Edit::decode,
            CombatListMessages.Edit::handle,
            Optional.of(NetworkDirection.PLAY_TO_SERVER)
         );
      DragonNetwork.CHANNEL
         .registerMessage(
            21,
            CombatListMessages.View.class,
            CombatListMessages.View::encode,
            CombatListMessages.View::decode,
            CombatListMessages.View::handle,
            Optional.of(NetworkDirection.PLAY_TO_CLIENT)
         );
   }

   public static enum Action {
      READ,
      RESTRICT,
      UNRESTRICT,
      SET;

      private Action() {
      }
   }

   public static record Edit(int menuId, UUID uuid, CombatListMessages.Action action, ResourceLocation id, CombatLists.Rule rule) {
      void encode(FriendlyByteBuf buf) {
         buf.writeVarInt(this.menuId).writeUUID(this.uuid).writeEnum(this.action);
         if (this.action == CombatListMessages.Action.SET) {
            buf.writeResourceLocation(this.id).writeEnum(this.rule);
         }
      }

      static CombatListMessages.Edit decode(FriendlyByteBuf buf) {
         int menu = buf.readVarInt();
         UUID uuid = buf.readUUID();
         CombatListMessages.Action action = (CombatListMessages.Action)buf.readEnum(CombatListMessages.Action.class);
         return action == CombatListMessages.Action.SET
            ? new CombatListMessages.Edit(menu, uuid, action, buf.readResourceLocation(), (CombatLists.Rule)buf.readEnum(CombatLists.Rule.class))
            : new CombatListMessages.Edit(menu, uuid, action, null, null);
      }

      public CombatLists applyFor(ServerPlayer player) {
         if (player != null && player.containerMenu.containerId == this.menuId) {
            AbstractContainerMenu menu = player.containerMenu;
            EntityDragonBase dragon;
            if (menu instanceof DragonDetailsMenu details) {
               dragon = details.dragonmaid$viewDragon();
            } else if (menu instanceof KnowledgeMenu knowledge) {
               dragon = knowledge.dragon();
            } else if (menu instanceof AccessoryMenu equipment) {
               dragon = equipment.dragon();
            } else {
               if (!(menu instanceof RelationshipMenu relationship)) {
                  return null;
               }

               dragon = relationship.dragon();
            }

            if (dragon != null && DragonForms.canManage(dragon, player) && dragon.getUUID().equals(this.uuid) && menu.stillValid(player)) {
               CombatLists lists = CombatLists.of(dragon);
               switch (this.action) {
                  case READ:
                     return lists;
                  case RESTRICT:
                  case UNRESTRICT:
                     lists.exclusive(this.action == CombatListMessages.Action.RESTRICT);
                     break;
                  case SET:
                     IForgeRegistry<EntityType<?>> registry = ForgeRegistries.ENTITY_TYPES;
                     if (this.rule != CombatLists.Rule.DEFAULT
                        && (!registry.containsKey(this.id) || !CombatLists.selectable((EntityType<?>)registry.getValue(this.id)))) {
                        return null;
                     }

                     lists.set(this.id, this.rule);
               }

               LivingEntity target = dragon.getTarget();
               if (target != null && !HumanoidTargetGoal.isEnemy(dragon, target)) {
                  dragon.setTarget(null);
                  dragon.getNavigation().stop();
                  dragon.setBreathingFire(false);
               }

               return lists;
            } else {
               return null;
            }
         } else {
            return null;
         }
      }

      void handle(Supplier<Context> context) {
         Context ctx = context.get();
         ctx.enqueueWork(
            () -> {
               ServerPlayer player = ctx.getSender();
               if (player != null) {
                  CombatLists lists = this.applyFor(player);
                  if (lists == null || this.action == CombatListMessages.Action.READ) {
                     CompoundTag data = new CompoundTag();
                     if (lists != null) {
                        lists.save(data);
                     }

                     DragonNetwork.CHANNEL
                        .send(PacketDistributor.PLAYER.with(() -> player), new CombatListMessages.View(this.menuId, this.uuid, lists != null, data));
                  }
               }
            }
         );
         ctx.setPacketHandled(true);
      }
   }

   public static record View(int menuId, UUID uuid, boolean valid, CompoundTag data) {
      void encode(FriendlyByteBuf buf) {
         buf.writeVarInt(this.menuId).writeUUID(this.uuid).writeBoolean(this.valid);
         buf.writeNbt(this.data);
      }

      static CombatListMessages.View decode(FriendlyByteBuf buf) {
         return new CombatListMessages.View(buf.readVarInt(), buf.readUUID(), buf.readBoolean(), buf.readNbt());
      }

      void handle(Supplier<Context> context) {
         Context ctx = context.get();
         ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CombatSettingsScreen.receive(this)));
         ctx.setPacketHandled(true);
      }
   }
}
