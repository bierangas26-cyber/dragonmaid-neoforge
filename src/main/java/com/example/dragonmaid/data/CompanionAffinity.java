package com.example.dragonmaid.data;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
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
   public static final int INITIAL = 100;
   public static final int MAX = 200;
   private static final CompanionBond NEW_BOND = new CompanionBond();
   private final Map<UUID, Map<UUID, CompanionBond>> dragons = new HashMap<>();
   private final Set<UUID> archived = new HashSet<>();

   public CompanionAffinity() {
   }

   public static CompanionAffinity get(ServerLevel level) {
      return (CompanionAffinity)level.getServer()
         .overworld()
         .getDataStorage()
         .computeIfAbsent(CompanionAffinity::load, CompanionAffinity::new, "dragonmaid_affinity");
   }

   public static double value(EntityDragonBase dragon) {
      return current(dragon).points();
   }

   public double value(UUID dragon, UUID owner) {
      return this.bond(dragon, owner).points();
   }

   public static boolean delaysPatrolReturn(EntityDragonBase dragon) {
      return current(dragon).slowReturn();
   }

   public static boolean sleepsThroughOwnerDamage(EntityDragonBase dragon) {
      return dragon.isSleeping() && current(dragon).deepSleep();
   }

   private static CompanionBond current(EntityDragonBase dragon) {
      UUID owner = dragon.getOwnerUUID();
      return owner != null && dragon.isTame() && com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel level ? get(level).bond(dragon.getUUID(), owner) : NEW_BOND;
   }

   private CompanionBond bond(UUID dragon, UUID owner) {
      Map<UUID, CompanionBond> owners = this.dragons.get(dragon);
      return owners == null ? NEW_BOND : owners.getOrDefault(owner, NEW_BOND);
   }

   private CompanionBond writableBond(UUID dragon, UUID owner) {
      return this.dragons.computeIfAbsent(dragon, ignored -> new HashMap<>()).computeIfAbsent(owner, ignored -> new CompanionBond());
   }

   static void tickTogether(EntityDragonBase dragon, Player owner) {
      if (owner.isAlive() && !owner.isSpectator() && !(dragon.distanceToSqr(owner) > 1024.0)) {
         CompanionAffinity data = get((ServerLevel)com.example.dragonmaid.util.DragonLevels.of(dragon));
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

   public static void ownerHit(EntityDragonBase dragon, UUID owner, float damage, float maxHealth, boolean inCombat, boolean enteredInjury) {
      if (CompanionBond.countsAsHit(damage) && com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel level && dragon.isTame() && owner.equals(dragon.getOwnerUUID())) {
         CompanionAffinity data = get(level);
         UUID id = dragon.getUUID();
         if (!data.archived.contains(id)) {
            data.writableBond(id, owner).ownerHit(level.getGameTime(), damage, maxHealth, inCombat, enteredInjury);
            data.setDirty();
         }
      }
   }

   private void gain(EntityDragonBase dragon, CompanionBond bond, int amount) {
      if (bond.restoresWakeOnHit(amount) && dragon.isSleeping()) {
         DragonEvents.consumePendingOwnerDamage(dragon);
      }

      bond.gain(amount);
      this.setDirty();
   }

   public static void archive(EntityDragonBase dragon) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel level) {
         CompanionAffinity var4 = get(level);
         UUID id = dragon.getUUID();
         if (var4.dragons.containsKey(id) && var4.archived.add(id)) {
            var4.setDirty();
         }
      }
   }

   public static CompanionAffinity load(CompoundTag root) {
      CompanionAffinity data = new CompanionAffinity();

      for (Tag tag : root.getList("Bonds", 10)) {
         CompoundTag entry = (CompoundTag)tag;
         if (entry.hasUUID("Dragon") && entry.hasUUID("Owner")) {
            double points = entry.getDouble("Points");
            if (Double.isFinite(points)) {
               UUID dragon = entry.getUUID("Dragon");
               CompanionBond bond = CompanionBond.restore(
                  points,
                  entry.contains("LastHit") ? entry.getLong("LastHit") : Long.MIN_VALUE,
                  entry.getBoolean("SlowReturn"),
                  entry.getBoolean("DeepSleep"),
                  entry.getInt("TogetherTicks")
               );
               data.dragons.computeIfAbsent(dragon, ignored -> new HashMap<>()).put(entry.getUUID("Owner"), bond);
               if (entry.getBoolean("Archived")) {
                  data.archived.add(dragon);
               }
            }
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag root) {
      ListTag entries = new ListTag();
      this.dragons.forEach((dragon, owners) -> owners.forEach((owner, bond) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Dragon", dragon);
            entry.putUUID("Owner", owner);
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
      public static CompanionAffinity.Meal meat(EntityDragonBase dragon) {
         return new CompanionAffinity.Meal(0, dragon.getHunger(), dragon.getHealth());
      }

      public static CompanionAffinity.Meal grow(EntityDragonBase dragon, int days) {
         int age = dragon.getAgeInDays();
         int hunger = dragon.getHunger();
         dragon.growDragon(days);
         return new CompanionAffinity.Meal(dragon.getAgeInDays() > age ? 3 : 0, hunger, dragon.getHealth());
      }

      public void finish(EntityDragonBase dragon) {
         UUID owner = dragon.getOwnerUUID();
         if (owner != null && dragon.isTame() && com.example.dragonmaid.util.DragonLevels.of(dragon) instanceof ServerLevel level) {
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
