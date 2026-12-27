package com.example.dragonmaid.learning;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.example.dragonmaid.recall.RecallTracking;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

public final class KnowledgeUpgrades {
   public static final int MAX_LEVEL = 5;
   public static final int CURRENT_MAX_LEVEL = 3;
   private static final Map<Integer, KnowledgeUpgrades.Requirement> REQUIREMENTS = new ConcurrentHashMap();
   private static final Map<Item, Function<ItemStack, ListTag>> BOOK_CARRIERS = new ConcurrentHashMap();
   private static final KnowledgeUpgrades.Requirement FIRST_LEVEL = new KnowledgeUpgrades.Requirement(300, 0, 0, 0, (stack) -> false);
   private static final KnowledgeUpgrades.Progress NO_PROGRESS = new KnowledgeUpgrades.Progress(0, 0);

   private KnowledgeUpgrades() {
   }

   public static void registerDefaults() {
      register(2, new KnowledgeUpgrades.Requirement(1000, 0, 1, 0, KnowledgeUpgrades::isNonCursedBook));
      register(3, new KnowledgeUpgrades.Requirement(2500, 0, 2, 1, KnowledgeUpgrades::isNonCursedBook));
   }

   public static void register(int targetLevel, KnowledgeUpgrades.Requirement requirement) {
      if (targetLevel >= 2 && targetLevel <= 5) {
         if (REQUIREMENTS.putIfAbsent(targetLevel, (KnowledgeUpgrades.Requirement)Objects.requireNonNull(requirement)) != null) {
            throw new IllegalArgumentException("Knowledge advancement already registered: " + targetLevel);
         }
      } else {
         throw new IllegalArgumentException("Invalid knowledge level");
      }
   }

   public static void unregister(int targetLevel) {
      REQUIREMENTS.remove(targetLevel);
   }

   public static KnowledgeUpgrades.Requirement nextRequirement(EntityDragonBase dragon) {
      if (dragon == null) {
         return null;
      } else {
         int rank = DragonForms.state(dragon).dragonmaid$getKnowledgeLevel();
         return rank == 0 ? FIRST_LEVEL : (KnowledgeUpgrades.Requirement)REQUIREMENTS.get(rank + 1);
      }
   }

   public static boolean available(EntityDragonBase dragon) {
      return nextRequirement(dragon) != null;
   }

   public static int learningLimit(EntityDragonBase dragon) {
      if (dragon == null) {
         return 300;
      } else {
         KnowledgeUpgrades.Requirement next = nextRequirement(dragon);
         if (next != null) {
            return Math.max(300, next.minimumKnowledge());
         } else {
            DragonState state = DragonForms.state(dragon);
            int limit = Math.max(300, state.dragonmaid$getKnowledge());

            for(Map.Entry<Integer, KnowledgeUpgrades.Requirement> entry : REQUIREMENTS.entrySet()) {
               if (entry.getKey() <= state.dragonmaid$getKnowledgeLevel()) {
                  limit = Math.max(limit, ((KnowledgeUpgrades.Requirement)entry.getValue()).minimumKnowledge());
               }
            }

            return limit;
         }
      }
   }

   public static void registerBookCarrier(Item item, Function<ItemStack, ListTag> reader) {
      Objects.requireNonNull(item);
      Objects.requireNonNull(reader);
      if (item == Items.ENCHANTED_BOOK || BOOK_CARRIERS.putIfAbsent(item, reader) != null) {
         throw new IllegalArgumentException("Book carrier already registered");
      }
   }

   public static void unregisterBookCarrier(Item item) {
      BOOK_CARRIERS.remove(item);
   }

   public static boolean isBookCandidate(ItemStack stack) {
      return !stack.isEmpty() && (stack.is(Items.ENCHANTED_BOOK) || BOOK_CARRIERS.containsKey(stack.getItem()));
   }

   static int bookLearningExperience(ItemStack stack, int knowledgeLevel) {
      if (knowledgeLevel >= 1 && isBookCandidate(stack)) {
         ListTag entries;
         if (stack.is(Items.ENCHANTED_BOOK)) {
            CompoundTag tag = stack.getTag();
            if (tag == null) {
               return 0;
            }

            Tag seen = tag.get("StoredEnchantments");
            if (!(seen instanceof ListTag)) {
               return 0;
            }

            ListTag list = (ListTag)seen;
            entries = list;
         } else {
            Function<ItemStack, ListTag> reader = (Function)BOOK_CARRIERS.get(stack.getItem());
            if (reader == null) {
               return 0;
            }

            try {
               entries = (ListTag)reader.apply(stack.copy());
            } catch (RuntimeException var15) {
               return 0;
            }
         }

         if (entries != null && !entries.isEmpty() && entries.getElementType() == 10) {
            long total = 0L;
            HashSet<ResourceLocation> seen = new HashSet();
            int i = 0;

            while(i < entries.size()) {
               CompoundTag entry = entries.getCompound(i);
               if (entry.contains("id", 8)) {
                  Tag id = entry.get("lvl");
                  if (id instanceof NumericTag) {
                     NumericTag levelTag = (NumericTag)id;
                     ResourceLocation idR605 = ResourceLocation.tryParse(entry.getString("idR605"));
                     if (idR605 != null && seen.add(idR605)) {
                        Enchantment enchantment = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(idR605);
                        double level = levelTag.getAsDouble();
                        if (enchantment != null && Double.isFinite(level) && !(level < 1.0D) && level == Math.floor(level)) {
                           if (enchantment.isCurse() && knowledgeLevel < 2) {
                              return 0;
                           }

                           int maxLevel = enchantment.getMaxLevel();
                           if (maxLevel < 1) {
                              return 0;
                           }

                           int amount;
                           if (!enchantment.isCurse() && maxLevel != 1) {
                              if (maxLevel == 2) {
                                 amount = level == 1.0D ? 20 : (int)(25.0D * Math.min(level, 10.0D));
                              } else if (maxLevel <= 5) {
                                 amount = Math.max(15, (int)Math.round(60.0D * Math.min(level, 10.0D) / (double)maxLevel));
                              } else {
                                 amount = 50;
                              }
                           } else {
                              amount = 60;
                           }

                           total += (long)amount;
                           if (total > 10000L) {
                              return 0;
                           }

                           ++i;
                           continue;
                        }

                        return 0;
                     }

                     return 0;
                  }
               }

               return 0;
            }

            return (int)total;
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static KnowledgeUpgrades.BookKind bookKind(ItemStack stack) {
      if (stack.isEmpty()) {
         return KnowledgeUpgrades.BookKind.INVALID;
      } else {
         ListTag entries;
         if (stack.is(Items.ENCHANTED_BOOK)) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains("StoredEnchantments")) {
               return KnowledgeUpgrades.BookKind.INVALID;
            }

            Tag i = tag.get("StoredEnchantments");
            if (!(i instanceof ListTag)) {
               return KnowledgeUpgrades.BookKind.UNKNOWN;
            }

            ListTag list = (ListTag)i;
            entries = list;
         } else {
            Function<ItemStack, ListTag> reader = (Function)BOOK_CARRIERS.get(stack.getItem());
            if (reader == null) {
               return KnowledgeUpgrades.BookKind.UNSUPPORTED;
            }

            try {
               entries = (ListTag)reader.apply(stack.copy());
            } catch (RuntimeException var8) {
               return KnowledgeUpgrades.BookKind.UNKNOWN;
            }

            if (entries == null) {
               return KnowledgeUpgrades.BookKind.UNKNOWN;
            }
         }

         if (entries.isEmpty()) {
            return KnowledgeUpgrades.BookKind.INVALID;
         } else if (entries.getElementType() != 10) {
            return KnowledgeUpgrades.BookKind.UNKNOWN;
         } else {
            boolean regular = false;
            boolean curse = false;
            int i = 0;

            while(i < entries.size()) {
               CompoundTag entry = entries.getCompound(i);
               if (entry.contains("id", 8) && entry.contains("lvl", 99)) {
                  ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
                  if (id != null && ForgeRegistries.ENCHANTMENTS.containsKey(id)) {
                     Enchantment enchantment = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(id);
                     if (enchantment == null) {
                        return KnowledgeUpgrades.BookKind.UNKNOWN;
                     }

                     if (entry.getInt("lvl") > 0) {
                        if (enchantment.isCurse()) {
                           curse = true;
                        } else {
                           regular = true;
                        }
                     }

                     ++i;
                     continue;
                  }

                  return KnowledgeUpgrades.BookKind.UNKNOWN;
               }

               return KnowledgeUpgrades.BookKind.UNKNOWN;
            }

            return curse ? KnowledgeUpgrades.BookKind.CURSE : (regular ? KnowledgeUpgrades.BookKind.REGULAR : KnowledgeUpgrades.BookKind.INVALID);
         }
      }
   }

   public static boolean acceptsBook(ItemStack stack) {
      KnowledgeUpgrades.BookKind kind = bookKind(stack);
      return kind == KnowledgeUpgrades.BookKind.REGULAR || kind == KnowledgeUpgrades.BookKind.CURSE;
   }

   public static boolean isNonCursedBook(ItemStack stack) {
      return bookKind(stack) == KnowledgeUpgrades.BookKind.REGULAR;
   }

   public static boolean isCursedBook(ItemStack stack) {
      return bookKind(stack) == KnowledgeUpgrades.BookKind.CURSE;
   }

   public static KnowledgeUpgrades.Progress progress(EntityDragonBase dragon) {
      KnowledgeUpgrades.Requirement requirement = nextRequirement(dragon);
      if (dragon != null && requirement != null) {
         DragonState state = DragonForms.state(dragon);
         String key = Integer.toString(state.dragonmaid$getKnowledgeLevel() + 1);
         CompoundTag all = state.dragonmaid$getKnowledgeProgress();
         if (!all.contains(key, 10)) {
            return NO_PROGRESS;
         } else {
            CompoundTag saved = all.getCompound(key);
            return new KnowledgeUpgrades.Progress(Math.max(0, Math.min(requirement.bookCount(), saved.getInt("Regular"))), Math.max(0, Math.min(requirement.cursedBookCount(), saved.getInt("Curse"))));
         }
      } else {
         return NO_PROGRESS;
      }
   }

   private static boolean mayAdvance(EntityDragonBase dragon) {
      return dragon != null && !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && dragon.isAlive() && !dragon.isModelDead() && !dragon.isRemoved() && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 1 && nextRequirement(dragon) != null;
   }

   public static KnowledgeUpgrades.Contribution contribution(EntityDragonBase dragon, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      KnowledgeUpgrades.Requirement requirement = nextRequirement(dragon);
      if (requirement != null && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 1) {
         KnowledgeUpgrades.Progress paid = progress(dragon);
         int missing = requirement.bookCount() - paid.regular();
         int a = missing > 0 && matchesPrimary(requirement, regularA) ? 1 : 0;
         int b = missing > a && regularB != regularA && matchesPrimary(requirement, regularB) ? 1 : 0;
         int c = requirement.cursedBookCount() <= paid.curse() || !isCursedBook(curse) || a != 0 && curse == regularA || b != 0 && curse == regularB ? 0 : 1;
         return new KnowledgeUpgrades.Contribution(a, b, c);
      } else {
         return new KnowledgeUpgrades.Contribution(0, 0, 0);
      }
   }

   public static boolean canLearnBooks(EntityDragonBase dragon, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      return mayAdvance(dragon) && !contribution(dragon, regularA, regularB, curse).empty();
   }

   public static boolean canUpgradeAt(EntityDragonBase dragon, int knowledge, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      if (!mayAdvance(dragon)) {
         return false;
      } else {
         KnowledgeUpgrades.Requirement requirement = nextRequirement(dragon);
         KnowledgeUpgrades.Progress paid = progress(dragon);
         KnowledgeUpgrades.Contribution incoming = contribution(dragon, regularA, regularB, curse);
         return knowledge >= requirement.minimumKnowledge() && paid.regular() + incoming.regular() >= requirement.bookCount() && paid.curse() + incoming.curse() >= requirement.cursedBookCount();
      }
   }

   public static boolean canUpgrade(EntityDragonBase dragon, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      return dragon != null && canUpgradeAt(dragon, DragonForms.state(dragon).dragonmaid$getKnowledge(), regularA, regularB, curse);
   }

   private static boolean matchesPrimary(KnowledgeUpgrades.Requirement requirement, ItemStack stack) {
      return acceptsBook(stack) && requirement.bookPredicate().test(stack);
   }

   private static void consumeAndRecord(EntityDragonBase dragon, KnowledgeUpgrades.Contribution incoming, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      KnowledgeUpgrades.Progress paid = progress(dragon);
      regularA.shrink(incoming.regularA());
      regularB.shrink(incoming.regularB());
      curse.shrink(incoming.curse());
      CompoundTag saved = new CompoundTag();
      saved.putInt("Regular", paid.regular() + incoming.regular());
      saved.putInt("Curse", paid.curse() + incoming.curse());
      DragonState state = DragonForms.state(dragon);
      state.dragonmaid$getKnowledgeProgress().put(Integer.toString(state.dragonmaid$getKnowledgeLevel() + 1), saved);
      RecallTracking.changed(dragon);
   }

   public static boolean learnBooks(EntityDragonBase dragon, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      if (!canLearnBooks(dragon, regularA, regularB, curse)) {
         return false;
      } else {
         consumeAndRecord(dragon, contribution(dragon, regularA, regularB, curse), regularA, regularB, curse);
         tryUpgrade(dragon, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
         return true;
      }
   }

   public static boolean tryUpgrade(EntityDragonBase dragon, ItemStack regularA, ItemStack regularB, ItemStack curse) {
      if (!canUpgrade(dragon, regularA, regularB, curse)) {
         return false;
      } else {
         DragonState state = DragonForms.state(dragon);
         int nextLevel = state.dragonmaid$getKnowledgeLevel() + 1;
         KnowledgeUpgrades.Requirement requirement = (KnowledgeUpgrades.Requirement)REQUIREMENTS.get(nextLevel);
         KnowledgeUpgrades.Contribution incoming = contribution(dragon, regularA, regularB, curse);
         if (!incoming.empty()) {
            consumeAndRecord(dragon, incoming, regularA, regularB, curse);
         }

         if (requirement.knowledgeCost() > 0) {
            state.dragonmaid$setKnowledge(state.dragonmaid$getKnowledge() - requirement.knowledgeCost());
         }

         state.dragonmaid$setKnowledgeLevel(nextLevel);
         state.dragonmaid$getKnowledgeProgress().remove(Integer.toString(nextLevel));
         return true;
      }
   }

   public static boolean tryUpgrade(EntityDragonBase dragon, ItemStack book) {
      return tryUpgrade(dragon, book, ItemStack.EMPTY, ItemStack.EMPTY);
   }

   public static enum BookKind {
      REGULAR,
      CURSE,
      UNKNOWN,
      UNSUPPORTED,
      INVALID;

      private BookKind() {
      }
   }

   public static record Contribution(int regularA, int regularB, int curse) {
      public int regular() {
         return this.regularA + this.regularB;
      }

      public boolean empty() {
         return this.regular() + this.curse == 0;
      }
   }

   public static record Progress(int regular, int curse) {
   }

   public static record Requirement(int minimumKnowledge, int knowledgeCost, int bookCount, int cursedBookCount, Predicate<ItemStack> bookPredicate) {
      public Requirement(int minimumKnowledge, int knowledgeCost, int bookCount, int cursedBookCount, Predicate<ItemStack> bookPredicate) {
         if (minimumKnowledge >= 0 && minimumKnowledge <= 10000 && knowledgeCost >= 0 && knowledgeCost <= minimumKnowledge && bookCount >= 0 && bookCount <= 2 && cursedBookCount >= 0 && cursedBookCount <= 1) {
            Objects.requireNonNull(bookPredicate);
            this.minimumKnowledge = minimumKnowledge;
            this.knowledgeCost = knowledgeCost;
            this.bookCount = bookCount;
            this.cursedBookCount = cursedBookCount;
            this.bookPredicate = bookPredicate;
         } else {
            throw new IllegalArgumentException("Invalid knowledge advancement requirement");
         }
      }

      public Requirement(int minimumKnowledge, int knowledgeCost, int bookCount, Predicate<ItemStack> bookPredicate) {
         this(minimumKnowledge, knowledgeCost, bookCount, 0, bookPredicate);
      }
   }
}
