package com.example.dragonmaid.petrification;

import com.example.dragonmaid.recall.RecallDragonPetrification;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonPetrification {
   public static final String MARKER = "DragonMaidPetrification";

   private DragonPetrification() {
   }

   public static boolean isRestoring(EntityDragonBase dragon) {
      return RecallDragonPetrification.isRestoring(dragon);
   }

   public static boolean protects(Entity entity) {
      return RecallDragonPetrification.protects(entity);
   }

   public static boolean isEligibleDragon(EntityDragonBase dragon) {
      return RecallDragonPetrification.isEligibleDragon(dragon);
   }

   public static EntityStoneStatue buildStatue(LivingEntity target) {
      return RecallDragonPetrification.buildStatue(target);
   }

   public static boolean addStatue(Level world, Entity entity) {
      return RecallDragonPetrification.addStatue(world, entity);
   }

   public static InteractionResult restore(Player player, InteractionHand hand, EntityStoneStatue statue) {
      return RecallDragonPetrification.restore(player, hand, statue);
   }

   public static InteractionResult placeStatue(UseOnContext context) {
      return RecallDragonPetrification.placeStatue(context);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void preventDuplicateDragon(EntityJoinLevelEvent event) {
      RecallDragonPetrification.preventDuplicateDragon(event);
   }

   @SubscribeEvent
   public static void statueMoved(EntityEvent.EnteringSection event) {
      RecallDragonPetrification.statueMoved(event);
   }

   @SubscribeEvent
   public static void finishStatueJoin(TickEvent.ServerTickEvent event) {
      RecallDragonPetrification.finishStatueJoin(event);
   }

   @SubscribeEvent
   public static void serverStopped(ServerStoppedEvent event) {
      RecallDragonPetrification.serverStopped(event);
   }
}
