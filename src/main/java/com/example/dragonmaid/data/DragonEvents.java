package com.example.dragonmaid.data;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.accessory.DragonStorage;
import com.example.dragonmaid.combat.BondRescueGoal;
import com.example.dragonmaid.combat.CompanionDefense;
import com.example.dragonmaid.compat.HumanoidForge;
import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.example.dragonmaid.inventory.DragonBagFeeding;
import com.example.dragonmaid.inventory.DragonBagPickupGoal;
import com.iafenvoy.iceandfire.api.IafEvents;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonEvents {
   private static final String LAST_MOLT = "DragonMaidLastGrowthDay";
   private static final Map<Player, DragonEvents.OwnerDamage> OWNER_DAMAGE = new WeakHashMap();

   static {
      IafEvents.ON_GRIEF_BREAK_BLOCK.register(DragonEvents::griefCallback);
   }

   private DragonEvents() {
   }

   @SubscribeEvent
   public static void mount(EntityMountEvent event) {
      if (!event.getLevel().isClientSide && event.isMounting()) {
         Entity var3 = event.getEntityMounting();
         if (var3 instanceof Player) {
            Player player = (Player)var3;
            var3 = event.getEntityBeingMounted();
            if (var3 instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)var3;
               if (DragonForms.isHumanoid(dragon) && (dragon.isVehicle() || !player.isHolding(Items.SADDLE) && !HumanoidGroundMount.isRestoringRider(player, dragon) || !HumanoidGroundMount.eligible(dragon, player))) {
                  event.setCanceled(true);
               }
            }
         }
      }

   }

   private static boolean griefCallback(LivingEntity entity, double x, double y, double z) {
      return !DragonForms.isHumanoid(entity);
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide) {
         Entity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            if (!dragon.getPersistentData().contains("DragonMaidLastGrowthDay")) {
               dragon.getPersistentData().putInt("DragonMaidLastGrowthDay", dragon.getAgeInDays());
            }

            CompanionGrowth.refresh(dragon);
            BondRescueGoal.syncWeakness(dragon);
         }
      }

   }

   @SubscribeEvent
   public static void tick(LivingEvent.LivingTickEvent event) {
      if (event.getEntity() instanceof EntityDragonBase dragon) {
         if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
            BondRescueGoal.syncWeakness(dragon);
            DragonBagPickupGoal.livingTick(dragon);
            DragonBagFeeding.tick(dragon);
            if (dragon.tickCount % 20 == 0) {
               CompanionGrowth.check(dragon);
               updateMolting(dragon);
            }

            if (DragonForms.isHumanoid(dragon) && dragon.getCommand() == 1 && dragon.isOrderedToSit()) {
               HumanoidForge.tryWork(dragon);
            }

            if (!dragon.isModelDead() && dragon.isAlive()) {
               if (dragon.isTame() && !DragonForms.state(dragon).dragonmaid$isLifeTracked()) {
                  DragonForms.state(dragon).dragonmaid$setLifeTracked(true);
               }

               if (dragon.isTame()) {
                  LivingEntity damage = dragon.getOwner();
                  if (damage instanceof Player) {
                     Player owner = (Player)damage;
                     if (owner.level() == com.example.dragonmaid.util.DragonLevels.of(dragon)) {
                        CompanionAffinity.tickTogether(dragon, owner);
                        CompanionDefense.tick(dragon);
                        if (!DragonForms.unlocked(dragon)) {
                           return;
                        }

                        DragonEvents.OwnerDamage damageR166 = (DragonEvents.OwnerDamage)OWNER_DAMAGE.get(owner);
                        if (damageR166 != null && com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - damageR166.time >= 0L && com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - damageR166.time <= 100L) {
                           Entity source = damageR166.attacker == null ? null : ((ServerLevel)com.example.dragonmaid.util.DragonLevels.of(dragon)).getEntity(damageR166.attacker);
                           DragonState var10000 = DragonForms.state(dragon);
                           long var10001 = damageR166.time;
                           LivingEntity var10002;
                           if (source instanceof LivingEntity) {
                              LivingEntity attacker = (LivingEntity)source;
                              var10002 = attacker;
                           } else {
                              var10002 = null;
                           }

                           var10000.dragonmaid$wakeForOwnerDamage(var10001, var10002);
                        }

                        return;
                     }
                  }
               }

               return;
            }

            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void ownerDamaged(LivingDamageEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof Player player) {
         if (!player.level().isClientSide && event.getAmount() > 0.0F) {
            recordOwnerDamage(player, event.getSource());
         }
      }

   }

   static void consumePendingOwnerDamage(EntityDragonBase dragon) {
      if (dragon.getOwner() instanceof Player owner) {
         DragonState state = DragonForms.state(dragon);
         state.dragonmaid$ignoreOwnerHurtMemory(owner);
         DragonEvents.OwnerDamage pending = (DragonEvents.OwnerDamage)OWNER_DAMAGE.get(owner);
         if (pending != null) {
            state.dragonmaid$wakeForOwnerDamage(pending.time(), (LivingEntity)null);
         }

      }
   }

   public static void recordOwnerDamage(Player player, DamageSource source) {
      if (!player.level().isClientSide) {
         long gameTime = player.level().getGameTime();
         Entity attackerEntity = source.getEntity();
         UUID attackerId = attackerEntity instanceof LivingEntity attacker ? attacker.getUUID() : null;
         OWNER_DAMAGE.put(player, new DragonEvents.OwnerDamage(gameTime, attackerId));
      }
   }

   public static void updateMolting(EntityDragonBase dragon) {
      int age = dragon.getAgeInDays();
      CompoundTag data = dragon.getPersistentData();
      int previous = data.contains("DragonMaidLastGrowthDay") ? data.getInt("DragonMaidLastGrowthDay") : age;
      data.putInt("DragonMaidLastGrowthDay", Math.max(previous, age));
      int fullGrowth = CompanionBalanceConfig.values().fullGrowthDays();
      if (CompanionGrowth.owned(dragon) && dragon.isAlive() && !dragon.isModelDead() && age > fullGrowth && age > previous) {
         long days = (long)age - (long)Math.max(fullGrowth, previous);
         int scales = CompanionGrowth.scales(days, DragonMaidConfig.MATURE_SCALES.get(), CompanionBalanceConfig.values().scaleChance(), dragon.getRandom());
         if (scales > 0) {
            ItemStack shed = new ItemStack(com.example.dragonmaid.util.DragonVariants.scaleItem(dragon), scales);
            ItemStack excess = DragonStorage.insert(dragon, shed);
            if (!excess.isEmpty()) {
               dragon.spawnAtLocation(excess);
            }
         }

      }
   }

   private static record OwnerDamage(long time, UUID attacker) {
   }
}
