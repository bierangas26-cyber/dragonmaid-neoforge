package com.example.dragonmaid.network;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

public final class ExecutionConfirmation {
   private static final Map<ServerPlayer, ExecutionConfirmation.Pending> PENDING = new WeakHashMap();

   private ExecutionConfirmation() {
   }

   private static boolean canExecute(ServerPlayer player, EntityDragonBase dragon) {
      return player.isAlive() && !player.isSpectator() && player.mayBuild() && !dragon.isRemoved() && dragon.level() == player.level() && dragon.isOwnedBy(player) && HumanoidLife.isInjured(dragon) && dragon.getHealth() == 0.0F && player.getMainHandItem().is(HumanoidLife.EXECUTION_TOOLS) && dragon.getBoundingBox().inflate(6.0D).contains(player.getEyePosition()) && player.hasLineOfSight(dragon);
   }

   public static void request(ServerPlayer player, EntityDragonBase dragon) {
      if (canExecute(player, dragon)) {
         ExecutionConfirmation.Pending pending = new ExecutionConfirmation.Pending(dragon.getUUID(), player.level().dimension(), UUID.randomUUID(), player.level().getGameTime() + 600L);
         PENDING.put(player, pending);
         DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ExecutionPromptMessage(pending.dragon, pending.token, dragon.getName()));
      }
   }

   public static void respond(ServerPlayer player, UUID token, boolean confirmed) {
      ExecutionConfirmation.Pending pending = (ExecutionConfirmation.Pending)PENDING.get(player);
      if (pending != null && pending.token.equals(token)) {
         PENDING.remove(player);
         if (confirmed) {
            if (pending.dimension.equals(player.level().dimension()) && player.level().getGameTime() <= pending.expires) {
               Entity var5 = player.serverLevel().getEntity(pending.dragon);
               if (var5 instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)var5;
                  if (canExecute(player, dragon)) {
                     DragonForms.state(dragon).dragonmaid$setExecuted(true);
                     dragon.setHealth(0.0F);
                     dragon.setInSittingPose(false);
                     dragon.setBreathingFire(false);
                     dragon.setTarget((LivingEntity)null);
                     DragonForms.state(dragon).dragonmaid$setAction(0);
                     player.displayClientMessage(Component.translatable("message.dragonmaid.executed"), true);
                     return;
                  }
               }
            }

            player.displayClientMessage(Component.translatable("message.dragonmaid.execution_expired"), true);
         }
      }
   }

   private static record Pending(UUID dragon, ResourceKey<Level> dimension, UUID token, long expires) {
   }
}
