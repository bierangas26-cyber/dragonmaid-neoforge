package com.example.dragonmaid.accessory;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.InjuryRecovery;
import com.example.dragonmaid.item.DragonAccessoryItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class DragonAccessories {
   private static final CopyOnWriteArrayList<DragonAccessories.AdapterEntry> ADAPTERS = new CopyOnWriteArrayList();
   private static final UUID ARMOR_ID = UUID.fromString("ad50241b-983f-4b85-9134-e89459abe1e0");
   public static final int REGENERATION_INTERVAL = 50;
   public static final int MAX_SLOTS = 5;

   private DragonAccessories() {
   }

   public static synchronized void registerAdapter(ResourceLocation id, DragonAccessoryAdapter adapter) {
      if (ADAPTERS.stream().anyMatch((entry) -> entry.id().equals(id))) {
         throw new IllegalArgumentException("Duplicate dragon accessory adapter: " + String.valueOf(id));
      } else {
         ADAPTERS.add(new DragonAccessories.AdapterEntry(id, adapter));
      }
   }

   private static DragonAccessoryBehavior behavior(ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      } else {
         ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
         if (id != null && "dragonmaid".equals(id.getNamespace())) {
            Item entry = stack.getItem();
            if (entry instanceof DragonAccessoryItem) {
               DragonAccessoryItem accessory = (DragonAccessoryItem)entry;
               return accessory;
            }
         }

         for(DragonAccessories.AdapterEntry entry : ADAPTERS) {
            DragonAccessoryBehavior behavior = entry.adapter().resolve(stack);
            if (behavior != null) {
               return behavior;
            }
         }

         return null;
      }
   }

   public static boolean accepts(ItemStack stack) {
      return behavior(stack) != null;
   }

   public static boolean accepts(ItemStack stack, EntityDragonBase dragon) {
      return accepts(stack, dragon, -1);
   }

   public static boolean accepts(ItemStack stack, EntityDragonBase dragon, int replacingSlot) {
      return dragon != null && accepts(stack, dragon, DragonForms.state(dragon).dragonmaid$getAccessories(), unlockedSlots(dragon), replacingSlot);
   }

   public static boolean accepts(ItemStack stack, EntityDragonBase dragon, Container equipped, int activeSlots, int replacingSlot) {
      DragonAccessoryBehavior behavior = behavior(stack);
      if (dragon != null && equipped != null && behavior != null && behavior.canEquip(stack, dragon)) {
         int count = Math.max(0, Math.min(activeSlots, equipped.getContainerSize()));
         if (replacingSlot >= -1 && replacingSlot < count) {
            Set<ResourceLocation> effects = behavior.exclusiveEffects(stack, dragon);
            if (effects.isEmpty()) {
               return true;
            } else {
               for(int slot = 0; slot < count; ++slot) {
                  if (slot != replacingSlot) {
                     ItemStack worn = equipped.getItem(slot);
                     DragonAccessoryBehavior other = behavior(worn);
                     if (other != null && other.canEquip(worn, dragon) && other.exclusiveEffects(worn, dragon).stream().anyMatch((effect) -> !DragonAccessoryBehavior.ARMOR.equals(effect) && effects.contains(effect))) {
                        return false;
                     }
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int knowledgeLevel(EntityDragonBase dragon) {
      return DragonForms.state(dragon).dragonmaid$getKnowledgeLevel();
   }

   public static int unlockedSlots(EntityDragonBase dragon) {
      return unlockedSlots(dragon.getDragonStage(), knowledgeLevel(dragon));
   }

   public static int unlockedSlots(int growthStage, int knowledgeLevel) {
      int growthSlots = growthStage >= 3 ? 2 : 1;
      return growthSlots + Math.max(0, Math.min(3, knowledgeLevel));
   }

   static int bonusStorageSlots(EntityDragonBase dragon) {
      DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && (effects.dirty || effects.adapters != ADAPTERS.size() || effects.slots != unlockedSlots(dragon) || effects.stage != dragon.getDragonStage() || effects.eligible != effectsAllowed(dragon))) {
         refresh(dragon);
      }

      return effects.storageSlots;
   }

   public static boolean canManage(EntityDragonBase dragon, Player player) {
      return dragon != null && player != null && player.isAlive() && !player.isSpectator() && !dragon.isRemoved() && dragon.level() == player.level() && dragon.isTame() && dragon.isOwnedBy(player) && DragonForms.withinManagementReach(dragon, player) && (dragon.isAlive() && !dragon.isModelDead() || HumanoidLife.isInjured(dragon) && dragon.getDeathStage() == 0);
   }

   private static boolean effectsAllowed(EntityDragonBase dragon) {
      return !dragon.isRemoved() && dragon.getDeathStage() == 0 && !DragonForms.state(dragon).dragonmaid$isExecuted() && (dragon.isAlive() && !dragon.isModelDead() || HumanoidLife.isInjured(dragon));
   }

   public static void refresh(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         if (inventory != null) {
            DragonAccessoryInventory.Effects effects = inventory.effects;
            int stage = dragon.getDragonStage();
            int slots = unlockedSlots(dragon);
            boolean eligible = effectsAllowed(dragon);
            if (effects.dirty || effects.stage != stage || effects.slots != slots || effects.adapters != ADAPTERS.size() || effects.eligible != eligible) {
               double armor = 0.0D;
               boolean regenerates = false;
               boolean enhancesBreath = false;
               double breathDamageBonus = 0.0D;
               int storageSlots = 0;
               Set<ResourceLocation> activeEffects = new HashSet();
               if (eligible) {
                  for(int slot = 0; slot < slots; ++slot) {
                     ItemStack stack = inventory.getItem(slot);
                     DragonAccessoryBehavior behavior = behavior(stack);
                     if (behavior != null && behavior.canEquip(stack, dragon)) {
                        activeEffects.addAll(behavior.activeEffects(stack, dragon));
                        double bonus = behavior.armorBonus(stack, dragon);
                        if (Double.isFinite(bonus) && bonus > 0.0D) {
                           armor = Math.min(Double.MAX_VALUE, armor + bonus);
                        }

                        regenerates |= behavior.regeneratesHealth(stack, dragon);
                        enhancesBreath |= behavior.enhancesBreath(stack, dragon);
                        double damageBonus = behavior.breathDamageBonus(stack, dragon);
                        if (Double.isFinite(damageBonus)) {
                           breathDamageBonus = Math.max(breathDamageBonus, damageBonus);
                        }

                        storageSlots = Math.max(storageSlots, Math.min(27, behavior.storageSlots(stack, dragon)));
                     }
                  }
               }

               if (!regenerates || !effects.regenerates) {
                  effects.healingTicks = 0;
               }

               effects.armor = armor;
               effects.regenerates = regenerates;
               effects.enhancesBreath = enhancesBreath;
               effects.breathDamageBonus = breathDamageBonus;
               effects.storageSlots = storageSlots;
               effects.activeEffects = Set.copyOf(activeEffects);
               if (dragon instanceof EntityFireDragon && activeEffects.contains(DragonAccessoryBehavior.FIRE_FANG) && dragon.hasEffect(MobEffects.POISON)) {
                  dragon.removeEffect(MobEffects.POISON);
               }

               DragonForms.state(dragon).dragonmaid$setFrostyTail(activeEffects.contains(DragonAccessoryBehavior.ICE_TAIL));
               effects.stage = stage;
               effects.slots = slots;
               effects.adapters = ADAPTERS.size();
               effects.eligible = eligible;
               effects.dirty = false;
               MiniatureForm.equipmentChanged(dragon, activeEffects.contains(DragonAccessoryBehavior.MINIATURE));
            }

            AttributeInstance armor = dragon.getAttribute(Attributes.ARMOR);
            if (armor != null) {
               AttributeModifier previous = armor.getModifier(ARMOR_ID);
               if (previous != null && (effects.armor <= 0.0D || previous.getAmount() != effects.armor)) {
                  armor.removeModifier(ARMOR_ID);
                  previous = null;
               }

               if (effects.armor > 0.0D && previous == null) {
                  armor.addTransientModifier(new AttributeModifier(ARMOR_ID, "Dragon Maid accessory armor", effects.armor, Operation.ADDITION));
               }

            }
         }
      }
   }

   public static boolean hasEffect(EntityDragonBase dragon, ResourceLocation effect) {
      if (dragon != null && effect != null && !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         if (inventory == null) {
            return false;
         } else {
            DragonAccessoryInventory.Effects effects = inventory.effects;
            if (effects.dirty || effects.stage != dragon.getDragonStage() || effects.slots != unlockedSlots(dragon) || effects.adapters != ADAPTERS.size() || effects.eligible != effectsAllowed(dragon)) {
               refresh(dragon);
            }

            return effects.activeEffects.contains(effect);
         }
      } else {
         return false;
      }
   }

   public static boolean enhancesBreath(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && DragonForms.isHumanoid(dragon)) {
         DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
         if (effects.dirty || effects.stage != dragon.getDragonStage() || effects.slots != unlockedSlots(dragon) || effects.adapters != ADAPTERS.size() || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         return effects.enhancesBreath;
      } else {
         return false;
      }
   }

   public static float breathDamageMultiplier(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && (DragonForms.isHumanoid(dragon) || MiniatureForm.isMatureMini(dragon)) && dragon.isAlive() && !dragon.isModelDead()) {
         DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
         if (effects.dirty || effects.stage != dragon.getDragonStage() || effects.slots != unlockedSlots(dragon) || effects.adapters != ADAPTERS.size() || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         return (float)(1.0D + effects.breathDamageBonus);
      } else {
         return 1.0F;
      }
   }

   public static int breathRecoveryTicks(EntityDragonBase dragon, int baseTicks) {
      return !(dragon instanceof EntityLightningDragon) && enhancesBreath(dragon) ? (int)(((long)baseTicks * 85L + 99L) / 100L) : baseTicks;
   }

   public static void serverTick(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         DragonAccessoryInventory.Effects effects = inventory.effects;
         if (effects.dirty || effects.stage != dragon.getDragonStage() || effects.slots != unlockedSlots(dragon) || effects.adapters != ADAPTERS.size() || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         if (effects.regenerates && effects.eligible && !(dragon.getHealth() >= dragon.getMaxHealth())) {
            if (++effects.healingTicks >= 50) {
               effects.healingTicks = 0;
               dragon.heal(HumanoidLife.isInjured(dragon) ? 0.1F : 1.0F);
               InjuryRecovery.finish(dragon);
            }
         } else {
            effects.healingTicks = 0;
         }
      }
   }

   public static boolean blocksOwnerDamage(EntityDragonBase dragon, DamageSource source) {
      Entity attacker = source.getEntity();
      if (dragon.isTame() && attacker != null && dragon.getOwnerUUID() != null && dragon.getOwnerUUID().equals(attacker.getUUID())) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();

         for(int slot = 0; slot < unlockedSlots(dragon); ++slot) {
            ItemStack stack = inventory.getItem(slot);
            DragonAccessoryBehavior behavior = behavior(stack);
            if (behavior != null && behavior.canEquip(stack, dragon) && behavior.preventsOwnerDamage(stack, dragon)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void dropAll(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonHands.dropAll(dragon);
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();

         for(int slot = 0; slot < 5; ++slot) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
               dragon.spawnAtLocation(stack);
            }
         }

         inventory.setChanged();
         DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();

         for(int slot = 0; slot < storage.getContainerSize(); ++slot) {
            ItemStack stack = storage.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
               dragon.spawnAtLocation(stack);
            }
         }

         storage.setChanged();
      }
   }

   private static record AdapterEntry(ResourceLocation id, DragonAccessoryAdapter adapter) {
   }
}
