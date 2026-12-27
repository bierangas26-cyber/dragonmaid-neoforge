package com.example.dragonmaid.data;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

public final class InjuryAnnouncement {
   private InjuryAnnouncement() {
   }

   public static void notifyOwner(EntityDragonBase dragon) {
      Level owner = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (owner instanceof ServerLevel level) {
         if (dragon.getOwnerUUID() != null && level.getGameRules().getBoolean(GameRules.RULE_SHOWDEATHMESSAGES)) {
            ServerPlayer ownerR853 = level.getServer().getPlayerList().getPlayer(dragon.getOwnerUUID());
            if (ownerR853 == null) {
               return;
            }

            BlockPos position = dragon.blockPosition();
            ownerR853.sendSystemMessage(Component.translatable("message.dragonmaid.dragon_injured", new Object[]{dragon.getDisplayName(), Component.translatable(level.dimension().location().toLanguageKey("dimension")), position.getX(), position.getY(), position.getZ()}));
            return;
         }
      }

   }
}
