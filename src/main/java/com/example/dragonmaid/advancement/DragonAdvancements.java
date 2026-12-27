package com.example.dragonmaid.advancement;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonAdvancements {
   public static final ResourceLocation WELCOME = id("root");
   public static final ResourceLocation CLOSER_COMPANION = id("closer_companion");
   public static final ResourceLocation MAID_FOR_HUNTING = id("maid_for_hunting");
   public static final ResourceLocation TRINITY_OF_DRAGONS = id("trinity_of_dragons");
   private static final String CRITERION = "completed";
   private static final Map<LivingEntity, DragonAdvancements.Hit> RECENT_HITS = new WeakHashMap();

   private DragonAdvancements() {
   }

   private static ResourceLocation id(String path) {
      return new ResourceLocation("dragonmaid", path);
   }

   public static void award(ServerPlayer player, ResourceLocation id) {
      Advancement advancement = player.server.getAdvancements().getAdvancement(id);
      if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
         player.getAdvancements().award(advancement, "completed");
      }

   }

   @SubscribeEvent
   public static void login(PlayerEvent.PlayerLoggedInEvent event) {
      Player welcome = event.getEntity();
      if (welcome instanceof ServerPlayer player) {
         Advancement welcomeR459 = player.server.getAdvancements().getAdvancement(WELCOME);
         boolean firstJoin = welcomeR459 != null && !player.getAdvancements().getOrStartProgress(welcomeR459).isDone();
         award(player, WELCOME);
         if (firstJoin && DragonMaidConfig.GIVE_STARTER_GUIDE.get()) {
            ItemStack guide = ((Item)ModItems.DRAGON_MAID_GUIDE.get()).getDefaultInstance();
            if (!player.getInventory().add(guide)) {
               player.drop(guide, false);
            }
         }

         HumanoidCompanions.check(player);
      }

   }

   private static boolean eligible(EntityDragonBase dragon) {
      return dragon.isTame() && dragon.getOwnerUUID() != null && DragonForms.isHumanoid(dragon);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void damaged(LivingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      Level attacker = victim.level();
      if (attacker instanceof ServerLevel level) {
         if (!(event.getAmount() <= 0.0F) && victim.getType().getCategory() == MobCategory.MONSTER) {
            Entity attackerR197 = event.getSource().getEntity();
            if (attackerR197 instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)attackerR197;
               if (eligible(dragon)) {
                  RECENT_HITS.put(victim, new DragonAdvancements.Hit(dragon.getUUID(), dragon.getOwnerUUID(), level.getGameTime()));
                  return;
               }
            }

            if (attackerR197 != null) {
               RECENT_HITS.remove(victim);
            }

            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void died(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      Level hit = victim.level();
      if (hit instanceof ServerLevel level) {
         DragonAdvancements.Hit var7 = (DragonAdvancements.Hit)RECENT_HITS.remove(victim);
         if (victim.getType().getCategory() == MobCategory.MONSTER) {
            UUID owner;
            label38: {
               owner = null;
               Entity attacker = event.getSource().getEntity();
               if (attacker instanceof EntityDragonBase) {
                  EntityDragonBase dragon = (EntityDragonBase)attacker;
                  if (eligible(dragon)) {
                     owner = dragon.getOwnerUUID();
                     break label38;
                  }
               }

               if (attacker == null && event.getSource().is(DamageTypes.ON_FIRE) && var7 != null && level.getGameTime() - var7.time >= 0L && level.getGameTime() - var7.time <= 100L && victim.getLastHurtByMob() != null && victim.getLastHurtByMob().getUUID().equals(var7.dragon)) {
                  owner = var7.owner;
               }
            }

            if (owner != null) {
               ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
               if (player != null) {
                  award(player, MAID_FOR_HUNTING);
               }
            }

         }
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      RECENT_HITS.clear();
   }

   private static record Hit(UUID dragon, UUID owner, long time) {
   }
}
