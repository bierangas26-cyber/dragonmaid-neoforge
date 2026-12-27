package com.example.dragonmaid.inventory;

import com.example.dragonmaid.accessory.DragonStorage;
import com.example.dragonmaid.accessory.DragonStorageInventory;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.InjuryRecovery;
import com.iafenvoy.uranus.object.item.FoodUtils;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class DragonBagFeeding {
   private static final int HUNGER_THRESHOLD = 80;
   private static final int COMBAT_INTERVAL = 20;
   private static final String LAST_BITE = "DragonMaidPackLastBite";
   private static final String CALM_DELAY = "DragonMaidPackCalmDelay";
   private static final Map<DragonStorageInventory, DragonBagFeeding.Checked> NO_FOOD = new WeakHashMap();

   private DragonBagFeeding() {
   }

   public static void tick(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && dragon.isTame() && dragon.getOwnerUUID() != null && dragon.isAlive() && !dragon.isModelDead() && !(dragon.getHealth() <= 0.0F) && needsFood(dragon)) {
         int slots = DragonStorage.unlockedSlots(dragon);
         if (slots != 0) {
            DragonStorageInventory bag = DragonForms.state(dragon).dragonmaid$getStorage();
            DragonBagFeeding.Checked checked = (DragonBagFeeding.Checked)NO_FOOD.get(bag);
            boolean canGainHunger = dragon.getHunger() < 100;
            if (checked == null || checked.slots() != slots || checked.revision() != bag.revision() || checked.canGainHunger() != canGainHunger) {
               long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
               if (!coolingDown(dragon, now)) {
                  for(int i = 0; i < slots; ++i) {
                     ItemStack stack = bag.getItem(i);
                     if (!stack.isEmpty() && !stack.is((Item)IafItems.CREATIVE_DRAGON_MEAL.get()) && !stack.is((Item)IafItems.SICKLY_DRAGON_MEAL.get())) {
                        boolean dragonMeal = stack.is((Item)IafItems.DRAGON_MEAL.get());
                        int food = dragonMeal ? 20 : FoodUtils.getFoodPoints(stack, true, dragon.dragonType.isPiscivore());
                        if (food > 0 && (canGainHunger || dragonMeal || food >= 10)) {
                           ItemStack bite = bag.removeItem(i, 1);
                           CompoundTag data = dragon.getPersistentData();
                           data.putLong("DragonMaidPackLastBite", now);
                           data.putInt("DragonMaidPackCalmDelay", 80 + dragon.getRandom().nextInt(41));
                           if (dragonMeal) {
                              dragon.growDragon(1);
                           }

                           dragon.setHunger(dragon.getHunger() + food);
                           if (dragonMeal) {
                              float normal = Math.min(dragon.getHealth(), (float)((int)(dragon.getMaxHealth() / 2.0F)));
                              dragon.heal(InjuryRecovery.mealHealing(normal));
                           } else if (food >= 10) {
                              dragon.setHealth(Math.min(dragon.getMaxHealth(), (float)((int)(dragon.getHealth() + (float)(food / 10)))));
                           }

                           feedback(dragon, bite, dragonMeal);
                           // [PORT-DEGRADE] CE 1.3.1 的 EntityDragonBase 没有 eatFoodBonus(ItemStack)；饥饿/治疗加成已在上方显式结算。
                           return;
                        }
                     }
                  }

                  NO_FOOD.put(bag, new DragonBagFeeding.Checked(bag.revision(), slots, canGainHunger));
               }
            }
         }
      }
   }

   private static boolean coolingDown(EntityDragonBase dragon, long now) {
      CompoundTag data = dragon.getPersistentData();
      if (!data.contains("DragonMaidPackLastBite")) {
         return false;
      } else {
         long elapsed = now - data.getLong("DragonMaidPackLastBite");
         if (elapsed >= 0L && elapsed < (long)data.getInt("DragonMaidPackCalmDelay")) {
            if (elapsed < 20L) {
               return true;
            } else {
               LivingEntity target = dragon.getTarget();
               if (target != null && target.isAlive() && target.level() == dragon.level()) {
                  if (target instanceof EntityDragonBase) {
                     EntityDragonBase other = (EntityDragonBase)target;
                     if (other.isModelDead()) {
                        return true;
                     }
                  }

                  return false;
               } else {
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private static void feedback(EntityDragonBase dragon, ItemStack bite, boolean dragonMeal) {
      if (!dragon.isSilent()) {
         Vec3 mouth = dragon.getHeadPosition();
         com.example.dragonmaid.util.DragonLevels.of(dragon).playSound((Player)null, mouth.x, mouth.y, mouth.z, SoundEvents.GENERIC_EAT, dragon.getSoundSource(), 1.0F, dragon.getVoicePitch());
      }

      dragon.spawnItemCrackParticles(bite.getItem());
      if (dragonMeal) {
         dragon.spawnItemCrackParticles(Items.BONE);
         dragon.spawnItemCrackParticles(Items.BONE_MEAL);
      }

   }

   private static boolean needsFood(EntityDragonBase dragon) {
      return dragon.getHunger() < 80 || dragon.getHealth() < dragon.getMaxHealth();
   }

   private static record Checked(int revision, int slots, boolean canGainHunger) {
   }
}
