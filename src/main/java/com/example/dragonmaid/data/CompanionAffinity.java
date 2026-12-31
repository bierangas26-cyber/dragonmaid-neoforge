package com.example.dragonmaid.data;

import com.example.dragonmaid.compat.WorldData;

import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.resources.Identifier;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

public final class CompanionAffinity extends SavedData {
   public static final String ID = "dragonmaid_affinity";
   private static final SavedDataType<CompanionAffinity> TYPE = new SavedDataType<>(
      Identifier.fromNamespaceAndPath("dragonmaid", ID), CompanionAffinity::new,
      CompoundTag.CODEC.xmap(CompanionAffinity::load, data -> data.save(new CompoundTag())));
   public static final int INITIAL = 100;
   public static final int MAX = 200;
   private static final CompanionBond NEW_BOND = new CompanionBond();
   private final Map<UUID, Map<UUID, CompanionBond>> dragons = new HashMap<>();
   private final Set<UUID> archived = new HashSet<>();

   public CompanionAffinity() {
   }

   public static CompanionAffinity get(ServerLevel level) {
      return level.getServer().getDataStorage().computeIfAbsent(TYPE);
   }

   public static double value(DragonBaseEntity dragon) {
      return current(dragon).points();
   }

   public double value(UUID dragon, UUID owner) {
      return this.bond(dragon, owner).points();
   }

   public static boolean delaysPatrolReturn(DragonBaseEntity dragon) {
      return current(dragon).slowReturn();
   }

   public static boolean sleepsThroughOwnerDamage(DragonBaseEntity dragon) {
      return dragon.isSleeping() && current(dragon).deepSleep();
   }

   private static CompanionBond current(DragonBaseEntity dragon) {
      UUID owner = WorldData.ownerId(dragon);
      return owner != null && dragon.isTame() && dragon.level() instanceof ServerLevel level ? get(level).bond(dragon.getUUID(), owner) : NEW_BOND;
   }

   private CompanionBond bond(UUID dragon, UUID owner) {
      Map<UUID, CompanionBond> owners = this.dragons.get(dragon);
      return owners == null ? NEW_BOND : owners.getOrDefault(owner, NEW_BOND);
   }

   private CompanionBond writableBond(UUID dragon, UUID owner) {
      return this.dragons.computeIfAbsent(dragon, ignored -> new HashMap<>()).computeIfAbsent(owner, ignored -> new CompanionBond());
   }

   static void tickTogether(DragonBaseEntity dragon, Player owner) {
      if (owner.isAlive() && !owner.isSpectator() && !(dragon.distanceToSqr(owner) > 1024.0)) {
         CompanionAffinity data = get((ServerLevel)dragon.level());
         UUID id = dragon.getUUID();
         if (!data.archived.contains(id)) {
            CompanionBond bond = data.writableBond(id, owner.getUUID());
            if (bond.tickHealing(dragon.getHealth() >= dragon.getMaxHealth())) {
               dragon.heal(1.0F);
            }

            if (!(bond.points() >= 200.0)) {
               int gain = bond.tickTogether();
               if (gain > 0) {
                  data.gain(dragon, bond, gain);
               } else {
                  data.setDirty();
               }
            }
         }
      }
   }

   public static void ownerHit(DragonBaseEntity dragon, UUID owner, float damage, float maxHealth, boolean inCombat, boolean enteredInjury) {
      if (CompanionBond.countsAsHit(damage) && dragon.level() instanceof ServerLevel level && dragon.isTame() && owner.equals(WorldData.ownerId(dragon))) {
         CompanionAffinity data = get(level);
         UUID id = dragon.getUUID();
         if (!data.archived.contains(id)) {
            data.writableBond(id, owner).ownerHit(level.getGameTime(), damage, maxHealth, inCombat, enteredInjury);
            data.setDirty();
         }
      }
   }

   private void gain(DragonBaseEntity dragon, CompanionBond bond, int amount) {
      if (bond.restoresWakeOnHit(amount) && dragon.isSleeping()) {
         DragonEvents.consumePendingOwnerDamage(dragon);
      }

      bond.gain(amount);
      this.setDirty();
   }

   public static void archive(DragonBaseEntity dragon) {
      if (dragon.level() instanceof ServerLevel level) {
         CompanionAffinity var4 = get(level);
         UUID id = dragon.getUUID();
         if (var4.dragons.containsKey(id) && var4.archived.add(id)) {
            var4.setDirty();
         }
      }
   }

   public static CompanionAffinity load(CompoundTag root) {
      CompanionAffinity data = new CompanionAffinity();

      for (Tag tag : root.getListOrEmpty("Bonds")) {
         CompoundTag entry = (CompoundTag)tag;
         if (entry.read("Dragon", net.minecraft.core.UUIDUtil.CODEC).isPresent() && entry.read("Owner", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            double points = entry.getDoubleOr("Points", 0D);
            if (Double.isFinite(points)) {
               UUID dragon = entry.read("Dragon", net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
               CompanionBond bond = CompanionBond.restore(
                  points,
                  entry.contains("LastHit") ? entry.getLongOr("LastHit", 0L) : Long.MIN_VALUE,
                  entry.getBooleanOr("SlowReturn", false),
                  entry.getBooleanOr("DeepSleep", false),
                  entry.getIntOr("TogetherTicks", 0)
               );
               data.dragons.computeIfAbsent(dragon, ignored -> new HashMap<>()).put(entry.read("Owner", net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), bond);
               if (entry.getBooleanOr("Archived", false)) {
                  data.archived.add(dragon);
               }
            }
         }
      }

      return data;
   }

   private CompoundTag save(CompoundTag root) {
      ListTag entries = new ListTag();
      this.dragons.forEach((dragon, owners) -> owners.forEach((owner, bond) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Dragon", net.minecraft.core.UUIDUtil.CODEC, dragon);
            entry.store("Owner", net.minecraft.core.UUIDUtil.CODEC, owner);
            entry.putDouble("Points", bond.points());
            entry.putLong("LastHit", bond.lastHit());
            entry.putBoolean("SlowReturn", bond.slowReturn());
            entry.putBoolean("DeepSleep", bond.deepSleep());
            entry.putInt("TogetherTicks", bond.togetherTicks());
            if (this.archived.contains(dragon)) {
               entry.putBoolean("Archived", true);
            }

            entries.add(entry);
         }));
      root.put("Bonds", entries);
      return root;
   }

   public static record Meal(int growthBonus, int hunger, float health) {
      public static CompanionAffinity.Meal meat(DragonBaseEntity dragon) {
         return new CompanionAffinity.Meal(0, dragon.getHunger(), dragon.getHealth());
      }

      public static CompanionAffinity.Meal grow(DragonBaseEntity dragon, int days) {
         int age = dragon.getAgeInDays();
         int hunger = dragon.getHunger();
         dragon.growDragon(days);
         return new CompanionAffinity.Meal(dragon.getAgeInDays() > age ? 3 : 0, hunger, dragon.getHealth());
      }

      public void finish(DragonBaseEntity dragon) {
         UUID owner = WorldData.ownerId(dragon);
         if (owner != null && dragon.isTame() && dragon.level() instanceof ServerLevel level) {
            int points = CompanionBond.mealPoints(dragon.getHunger() - this.hunger, dragon.getHealth() - this.health, this.growthBonus);
            if (points != 0) {
               CompanionAffinity data = CompanionAffinity.get(level);
               UUID id = dragon.getUUID();
               if (!data.archived.contains(id)) {
                  data.gain(dragon, data.writableBond(id, owner), points);
               }
            }
         }
      }
   }
}
