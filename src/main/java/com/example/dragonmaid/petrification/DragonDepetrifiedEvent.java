package com.example.dragonmaid.petrification;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

public final class DragonDepetrifiedEvent extends Event {
   private final Player player;
   private final EntityDragonBase dragon;

   public DragonDepetrifiedEvent(Player player, EntityDragonBase dragon) {
      this.player = player;
      this.dragon = dragon;
   }

   public Player getPlayer() {
      return this.player;
   }

   public EntityDragonBase getDragon() {
      return this.dragon;
   }
}
