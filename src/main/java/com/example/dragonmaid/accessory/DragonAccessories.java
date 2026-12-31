package com.example.dragonmaid.accessory;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.InjuryRecovery;
import com.example.dragonmaid.item.AncestralBoneSealItem;
import com.example.dragonmaid.item.DragonAccessoryItem;
import com.example.dragonmaid.item.LivingMemorySealItem;
import com.example.dragonmaid.item.OldWorldEnderSealItem;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.Identifier;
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
import net.minecraft.core.registries.BuiltInRegistries;

public final class DragonAccessories {
   private static final CopyOnWriteArrayList<DragonAccessories.AdapterEntry> ADAPTERS = new CopyOnWriteArrayList<>();
   private static final Identifier ARMOR_ID = Identifier.fromNamespaceAndPath("dragonmaid", "accessory_armor");
   private static final Identifier ARMOR_TOUGHNESS_ID = Identifier.fromNamespaceAndPath("dragonmaid", "accessory_armor_toughness");
   public static final int REGENERATION_INTERVAL = 50;
   public static final int MAX_SLOTS = 5;

   private DragonAccessories() {
   }

   public static synchronized void registerAdapter(Identifier id, DragonAccessoryAdapter adapter) {
      if (ADAPTERS.stream().anyMatch(entry -> entry.id().equals(id))) {
         throw new IllegalArgumentException("Duplicate dragon accessory adapter: " + id);
      } else {
         ADAPTERS.add(new DragonAccessories.AdapterEntry(id, adapter));
      }
   }

   private static DragonAccessoryBehavior behavior(ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      } else {
         Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
         if (id != null && "dragonmaid".equals(id.getNamespace())) {
            Item entry = stack.getItem();
            if (entry instanceof DragonAccessoryItem) {
               return (DragonAccessoryItem)entry;
            }
         }

         for (DragonAccessories.AdapterEntry entry : ADAPTERS) {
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

   public static boolean accepts(ItemStack stack, DragonBaseEntity dragon) {
      return accepts(stack, dragon, -1);
   }

   public static boolean accepts(ItemStack stack, DragonBaseEntity dragon, int replacingSlot) {
      return dragon != null && accepts(stack, dragon, DragonForms.state(dragon).dragonmaid$getAccessories(), unlockedSlots(dragon), replacingSlot);
   }

   public static boolean accepts(ItemStack stack, DragonBaseEntity dragon, Container equipped, int activeSlots, int replacingSlot) {
      DragonAccessoryBehavior behavior = behavior(stack);
      if (dragon != null && equipped != null && behavior != null && behavior.canEquip(stack, dragon)) {
         int count = Math.max(0, Math.min(activeSlots, equipped.getContainerSize()));
         if (replacingSlot >= -1 && replacingSlot < count) {
            Set<Identifier> effects = behavior.exclusiveEffects(stack, dragon);
            if (effects.isEmpty()) {
               return true;
            } else {
               for (int slot = 0; slot < count; slot++) {
                  if (slot != replacingSlot) {
                     ItemStack worn = equipped.getItem(slot);
                     DragonAccessoryBehavior other = behavior(worn);
                     if (other != null
                        && other.canEquip(worn, dragon)
                        && other.exclusiveEffects(worn, dragon)
                           .stream()
                           .anyMatch(effect -> !DragonAccessoryBehavior.ARMOR.equals(effect) && effects.contains(effect))) {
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

   public static int knowledgeLevel(DragonBaseEntity dragon) {
      return DragonForms.state(dragon).dragonmaid$getKnowledgeLevel();
   }

   public static int unlockedSlots(DragonBaseEntity dragon) {
      return unlockedSlots(dragon.getDragonStage(), knowledgeLevel(dragon));
   }

   public static int unlockedSlots(int growthStage, int knowledgeLevel) {
      return AccessoryRules.unlockedSlots(growthStage, knowledgeLevel);
   }

   static int bonusStorageSlots(DragonBaseEntity dragon) {
      DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
      if (!dragon.level().isClientSide()
         && (
            effects.dirty
               || effects.adapters != ADAPTERS.size()
               || effects.slots != unlockedSlots(dragon)
               || effects.stage != dragon.getDragonStage()
               || effects.eligible != effectsAllowed(dragon)
         )) {
         refresh(dragon);
      }

      return effects.storageSlots;
   }

   public static boolean canManage(DragonBaseEntity dragon, Player player) {
      return dragon != null
         && player != null
         && player.isAlive()
         && !player.isSpectator()
         && !dragon.isRemoved()
         && dragon.level() == player.level()
         && dragon.isTame()
         && dragon.isOwnedBy(player)
         && DragonForms.withinManagementReach(dragon, player)
         && (dragon.isAlive() && !dragon.isModelDead() || HumanoidLife.isInjured(dragon) && dragon.getDeathStage() == 0);
   }

   private static boolean effectsAllowed(DragonBaseEntity dragon) {
      return !dragon.isRemoved()
         && dragon.getDeathStage() == 0
         && !DragonForms.state(dragon).dragonmaid$isExecuted()
         && (dragon.isAlive() && !dragon.isModelDead() || HumanoidLife.isInjured(dragon));
   }

   public static void refresh(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide()) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         if (inventory != null) {
            DragonAccessoryInventory.Effects effects = inventory.effects;
            int stage = dragon.getDragonStage();
            int slots = unlockedSlots(dragon);
            boolean eligible = effectsAllowed(dragon);
            if (effects.dirty || effects.stage != stage || effects.slots != slots || effects.adapters != ADAPTERS.size() || effects.eligible != eligible) {
               double armor = 0.0;
               double armorToughness = 0.0;
               boolean regenerates = false;
               boolean enhancesBreath = false;
               double breathDamageBonus = 0.0;
               BoneSealBonuses boneSeal = BoneSealBonuses.EMPTY;
               int livingSeal = 0;
               boolean foundBoneSeal = false;
               int storageSlots = 0;
               Set<Identifier> activeEffects = new HashSet<>();
               if (eligible) {
                  for (int slot = 0; slot < slots; slot++) {
                     ItemStack stack = inventory.getItem(slot);
                     DragonAccessoryBehavior behavior = behavior(stack);
                     if (behavior != null && behavior.canEquip(stack, dragon)) {
                        activeEffects.addAll(behavior.activeEffects(stack, dragon));
                        if (!foundBoneSeal && behavior instanceof AncestralBoneSealItem) {
                           boneSeal = BoneSealBonuses.read(stack);
                           if (behavior instanceof LivingMemorySealItem || behavior instanceof OldWorldEnderSealItem) {
                              livingSeal = LivingSealImprint.unlockedMask(stack);
                           }

                           foundBoneSeal = true;
                        }

                        double bonus = behavior.armorBonus(stack, dragon);
                        if (Double.isFinite(bonus) && bonus > 0.0) {
                           armor = Math.min(Double.MAX_VALUE, armor + bonus);
                        }

                        double toughness = behavior.armorToughnessBonus(stack, dragon);
                        if (Double.isFinite(toughness) && toughness > 0.0) {
                           armorToughness = Math.min(Double.MAX_VALUE, armorToughness + toughness);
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
               effects.armorToughness = armorToughness;
               effects.regenerates = regenerates;
               effects.enhancesBreath = enhancesBreath;
               effects.breathDamageBonus = breathDamageBonus;
               effects.boneSeal = boneSeal;
               effects.livingSeal = livingSeal;
               effects.storageSlots = storageSlots;
               effects.activeEffects = Set.copyOf(activeEffects);
               if (dragon instanceof FireDragonEntity && activeEffects.contains(DragonAccessoryBehavior.FIRE_FANG) && dragon.hasEffect(MobEffects.POISON)) {
                  dragon.removeEffect(MobEffects.POISON);
               }

               DragonForms.state(dragon).dragonmaid$setFrostyTail(activeEffects.contains(DragonAccessoryBehavior.ICE_TAIL));
               DragonForms.state(dragon).dragonmaid$setSealSwiftness(LivingSealImprint.AMPHITHERE.in(livingSeal));
               effects.stage = stage;
               effects.slots = slots;
               effects.adapters = ADAPTERS.size();
               effects.eligible = eligible;
               effects.dirty = false;
               MiniatureForm.equipmentChanged(dragon, activeEffects.contains(DragonAccessoryBehavior.MINIATURE));
            }

            applyDefenseBonus(dragon.getAttribute(Attributes.ARMOR), ARMOR_ID, effects.armor);
            applyDefenseBonus(
               dragon.getAttribute(Attributes.ARMOR_TOUGHNESS), ARMOR_TOUGHNESS_ID, effects.armorToughness
            );
         }
      }
   }

   private static void applyDefenseBonus(AttributeInstance attribute, Identifier id, double amount) {
      if (attribute != null) {
         AttributeModifier previous = attribute.getModifier(id);
         if (previous != null && (amount <= 0.0 || previous.amount() != amount)) {
            attribute.removeModifier(id);
            previous = null;
         }

         if (amount > 0.0 && previous == null) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_VALUE));
         }
      }
   }

   public static boolean hasEffect(DragonBaseEntity dragon, Identifier effect) {
      if (dragon != null && effect != null && !dragon.level().isClientSide()) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         if (inventory == null) {
            return false;
         } else {
            DragonAccessoryInventory.Effects effects = inventory.effects;
            if (effects.dirty
               || effects.stage != dragon.getDragonStage()
               || effects.slots != unlockedSlots(dragon)
               || effects.adapters != ADAPTERS.size()
               || effects.eligible != effectsAllowed(dragon)) {
               refresh(dragon);
            }

            return effects.activeEffects.contains(effect);
         }
      } else {
         return false;
      }
   }

   public static boolean enhancesBreath(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide() && dragon.isTame()) {
         DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
         if (effects.dirty
            || effects.stage != dragon.getDragonStage()
            || effects.slots != unlockedSlots(dragon)
            || effects.adapters != ADAPTERS.size()
            || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         return effects.enhancesBreath;
      } else {
         return false;
      }
   }

   public static float breathDamageMultiplier(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide() && dragon.isTame() && dragon.isAlive() && !dragon.isModelDead()) {
         DragonAccessoryInventory.Effects effects = DragonForms.state(dragon).dragonmaid$getAccessories().effects;
         if (effects.dirty
            || effects.stage != dragon.getDragonStage()
            || effects.slots != unlockedSlots(dragon)
            || effects.adapters != ADAPTERS.size()
            || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         return (float)(1.0 + effects.breathDamageBonus);
      } else {
         return 1.0F;
      }
   }

   public static BoneSealBonuses boneSeal(DragonBaseEntity dragon) {
      DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
      if (inventory != null && !dragon.level().isClientSide()) {
         DragonAccessoryInventory.Effects effects = inventory.effects;
         if (effects.dirty
            || effects.stage != dragon.getDragonStage()
            || effects.slots != unlockedSlots(dragon)
            || effects.adapters != ADAPTERS.size()
            || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         return effects.boneSeal;
      } else {
         return BoneSealBonuses.EMPTY;
      }
   }

   public static int livingSeal(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide() && dragon.isTame()) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         if (inventory == null) {
            return 0;
         } else {
            DragonAccessoryInventory.Effects effects = inventory.effects;
            if (effects.dirty
               || effects.stage != dragon.getDragonStage()
               || effects.slots != unlockedSlots(dragon)
               || effects.adapters != ADAPTERS.size()
               || effects.eligible != effectsAllowed(dragon)) {
               refresh(dragon);
            }

            return effects.livingSeal;
         }
      } else {
         return 0;
      }
   }

   public static int breathRecoveryTicks(DragonBaseEntity dragon, int baseTicks) {
      return !(dragon instanceof LightningDragonEntity) && enhancesBreath(dragon) ? (int)(((long)baseTicks * 85L + 99L) / 100L) : baseTicks;
   }

   public static void serverTick(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide()) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();
         DragonAccessoryInventory.Effects effects = inventory.effects;
         if (effects.dirty
            || effects.stage != dragon.getDragonStage()
            || effects.slots != unlockedSlots(dragon)
            || effects.adapters != ADAPTERS.size()
            || effects.eligible != effectsAllowed(dragon)) {
            refresh(dragon);
         }

         if (!effects.regenerates || !effects.eligible || dragon.getHealth() >= dragon.getMaxHealth()) {
            effects.healingTicks = 0;
         } else if (++effects.healingTicks >= 50) {
            effects.healingTicks = 0;
            dragon.heal(HumanoidLife.isInjured(dragon) ? 0.1F : 1.0F);
            InjuryRecovery.finish(dragon);
         }
      }
   }

   public static boolean blocksOwnerDamage(DragonBaseEntity dragon, DamageSource source) {
      Entity attacker = source.getEntity();
      if (dragon.isTame() && attacker != null && WorldData.ownerId(dragon) != null && WorldData.ownerId(dragon).equals(attacker.getUUID())) {
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();

         for (int slot = 0; slot < unlockedSlots(dragon); slot++) {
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

   public static void dropAll(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide()) {
         DragonHands.dropAll(dragon);
         DragonAccessoryInventory inventory = DragonForms.state(dragon).dragonmaid$getAccessories();

         for (int slot = 0; slot < 5; slot++) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
               dragon.spawnAtLocation((net.minecraft.server.level.ServerLevel)dragon.level(), stack);
            }
         }

         inventory.setChanged();
         DragonStorageInventory storage = DragonForms.state(dragon).dragonmaid$getStorage();

         for (int slotx = 0; slotx < storage.getContainerSize(); slotx++) {
            ItemStack stack = storage.removeItemNoUpdate(slotx);
            if (!stack.isEmpty()) {
               dragon.spawnAtLocation((net.minecraft.server.level.ServerLevel)dragon.level(), stack);
            }
         }

         storage.setChanged();
      }
   }

   private static record AdapterEntry(Identifier id, DragonAccessoryAdapter adapter) {
   }
}
