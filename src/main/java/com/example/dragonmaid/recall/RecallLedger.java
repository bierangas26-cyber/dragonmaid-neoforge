package com.example.dragonmaid.recall;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.LifeStateMigration;
import com.example.dragonmaid.learning.Knowledge;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Component.Serializer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;

public final class RecallLedger extends SavedData {
   public static final String ID = "dragonmaid_recall";
   private final Map<UUID, RecallLedger.Entry> entries = new HashMap();
   private final Map<UUID, Set<UUID>> owners = new HashMap();
   private final Map<UUID, RecallLedger.Transfer> pending = new HashMap();
   private final Set<UUID> reserved = new HashSet();
   private ServerLevel storageLevel;
   private long revision;

   public RecallLedger() {
   }

   public static RecallLedger get(ServerLevel level) {
      ServerLevel overworld = level.getServer().overworld();
      RecallLedger ledger = (RecallLedger)overworld.getDataStorage().computeIfAbsent(RecallLedger::load, RecallLedger::new, "dragonmaid_recall");
      ledger.storageLevel = overworld;
      return ledger;
   }

   public RecallLedger.Entry entry(UUID dragon) {
      return (RecallLedger.Entry)this.entries.get(dragon);
   }

   public long revision() {
      return this.revision;
   }

   public List<RecallLedger.Entry> owned(UUID owner) {
      return ((Set<UUID>)this.owners.getOrDefault(owner, Set.of())).stream().map(this.entries::get).filter((e) -> e != null && e.state() != RecallLedger.State.DEAD).sorted(Comparator.comparing(RecallLedger.Entry::name).thenComparing((e) -> e.dragon().toString())).toList();
   }

   public boolean reserve(UUID dragon) {
      return !this.pending.containsKey(dragon) && this.reserved.add(dragon);
   }

   public boolean isReserved(UUID dragon) {
      return this.reserved.contains(dragon);
   }

   public boolean reserveRecovery(UUID dragon) {
      return this.reserved.add(dragon);
   }

   public void release(UUID dragon) {
      this.reserved.remove(dragon);
   }

   public RecallLedger.Transfer pending(UUID dragon) {
      return (RecallLedger.Transfer)this.pending.get(dragon);
   }

   public Collection<RecallLedger.Transfer> pendingTransfers() {
      return List.copyOf(this.pending.values());
   }

   private void put(RecallLedger.Entry entry) {
      RecallLedger.Entry old = (RecallLedger.Entry)this.entries.put(entry.dragon(), entry);
      if (old != null && !old.owner().equals(entry.owner())) {
         Set<UUID> index = (Set)this.owners.get(old.owner());
         if (index != null) {
            index.remove(entry.dragon());
         }
      }

      ((Set)this.owners.computeIfAbsent(entry.owner(), (ignored) -> new HashSet())).add(entry.dragon());
      ++this.revision;
      this.setDirty();
   }

   public RecallLedger.Entry observe(EntityDragonBase dragon) {
      if (RecallTracking.supported(dragon) && dragon.getOwnerUUID() != null) {
         RecallLedger.Entry old = this.entry(dragon.getUUID());
         if (old == null || old.state() == RecallLedger.State.WORLD && !this.pending.containsKey(old.dragon()) && RecallTracking.matches(dragon, old)) {
            if (DragonForms.state(dragon).dragonmaid$isExecuted()) {
               if (old != null) {
                  this.markDead(dragon.getUUID());
               }

               return this.entry(dragon.getUUID());
            } else if (!dragon.isAlive() && !HumanoidLife.isInjured(dragon)) {
               return old;
            } else {
               DragonState state = DragonForms.state(dragon);
               RecallLedger.Entry next = new RecallLedger.Entry(dragon.getUUID(), dragon.getOwnerUUID(), ForgeRegistries.ENTITY_TYPES.getKey(dragon.getType()).toString(), dragon.getName().getString(), dragon.isMale(), dragon.getAgeInTicks(), state.dragonmaid$getKnowledge(), state.dragonmaid$getKnowledgeLevel(), DragonForms.isHumanoid(dragon), HumanoidLife.isInjured(dragon), RecallLedger.State.WORLD, com.example.dragonmaid.util.DragonLevels.of(dragon).dimension().location().toString(), dragon.blockPosition(), dragon.getUUID(), old == null ? 0L : old.generation(), old == null ? UUID.randomUUID() : old.token(), new CompoundTag());
               if (!next.equals(old)) {
                  this.put(next);
               }

               RecallTracking.stamp(dragon, next);
               return next;
            }
         } else {
            return old;
         }
      } else {
         return null;
      }
   }

   public RecallLedger.Entry importHorn(String type, CompoundTag snapshot, String dimension, BlockPos position) {
      if (snapshot.hasUUID("UUID") && snapshot.hasUUID("Owner")) {
         UUID id = snapshot.getUUID("UUID");
         if (this.entries.containsKey(id)) {
            return null;
         } else {
            CompoundTag maid = snapshot.getCompound("DragonMaid");
            boolean injured = LifeStateMigration.trackedOnLoad(maid, snapshot.getInt("DeathStage")) && snapshot.getBoolean("ModelDead");
            if (!maid.getBoolean("Executed") && (injured || !snapshot.getBoolean("ModelDead") && !(snapshot.getFloat("Health") <= 0.0F))) {
               String name = "";

               try {
                  Component c = Serializer.fromJson(snapshot.getString("CustomName"));
                  if (c != null) {
                     name = c.getString();
                  }
               } catch (RuntimeException var12) {
               }

               RecallLedger.Entry imported = new RecallLedger.Entry(id, snapshot.getUUID("Owner"), type, name, snapshot.getBoolean("Gender"), snapshot.getInt("AgeTicks"), maid.getInt("Knowledge"), knowledgeLevel(maid), maid.getBoolean("Humanoid"), injured, RecallLedger.State.HORN, dimension, position, id, 1L, UUID.randomUUID(), snapshot.copy());
               RecallTracking.stamp(imported.snapshot(), imported);
               this.put(imported);

               try {
                  this.flush();
                  return imported;
               } catch (RuntimeException var11) {
                  this.entries.remove(id);
                  ((Set)this.owners.getOrDefault(imported.owner(), new HashSet())).remove(id);
                  ++this.revision;
                  this.setDirty();
                  throw var11;
               }
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public RecallLedger.Transfer prepareTransfer(UUID dragon, RecallLedger.State target, String dimension, BlockPos pos, UUID holder, CompoundTag authoritativeSnapshot) {
      RecallLedger.Entry before = this.entry(dragon);
      if (before != null && before.state() != RecallLedger.State.DEAD && !this.pending.containsKey(dragon)) {
         if (authoritativeSnapshot != null && !authoritativeSnapshot.isEmpty()) {
            RecallLedger.Entry after = new RecallLedger.Entry(before.dragon(), before.owner(), before.type(), before.name(), before.male(), before.ageTicks(), before.knowledge(), before.knowledgeLevel(), before.humanoid(), before.injured(), target, dimension, pos.immutable(), holder, before.generation() + 1L, UUID.randomUUID(), authoritativeSnapshot.copy());
            RecallTracking.stamp(after.snapshot(), after);
            RecallLedger.Transfer transfer = new RecallLedger.Transfer(UUID.randomUUID(), before, after);
            this.pending.put(dragon, transfer);
            this.put(after);

            try {
               this.flush();
               return transfer;
            } catch (RuntimeException var11) {
               this.pending.remove(dragon);
               this.put(before);
               throw var11;
            }
         } else {
            throw new IllegalArgumentException("A transfer requires an authoritative snapshot");
         }
      } else {
         throw new IllegalStateException("Dragon has no available recall identity: " + String.valueOf(dragon));
      }
   }

   public void commitTransfer(RecallLedger.Transfer transfer) {
      this.requireCurrent(transfer);
      RecallLedger.Entry after = transfer.after();
      if (this.storageLevel != null && (after.state() == RecallLedger.State.WORLD || after.state() == RecallLedger.State.STONE)) {
         RecallPersistence.checkpoint(this.storageLevel, after);
      }

      if (after.state() == RecallLedger.State.WORLD) {
         this.put(withSnapshot(after, new CompoundTag()));
      }

      this.pending.remove(after.dragon());
      this.setDirty();

      try {
         this.flush();
      } catch (RuntimeException var4) {
         this.put(after);
         this.pending.put(after.dragon(), transfer);
         throw var4;
      }
   }

   public void rollbackTransfer(RecallLedger.Transfer transfer) {
      this.requireCurrent(transfer);
      this.put(transfer.before());
      this.pending.remove(transfer.before().dragon());

      try {
         this.flush();
      } catch (RuntimeException var3) {
         this.put(transfer.after());
         this.pending.put(transfer.after().dragon(), transfer);
         throw var3;
      }
   }

   public RecallLedger.Transfer retargetRecovery(RecallLedger.Transfer current, String dimension, BlockPos pos, UUID holder) {
      return this.retargetRecovery(current, dimension, pos, holder, current.after().snapshot());
   }

   public RecallLedger.Transfer retargetRecovery(RecallLedger.Transfer current, String dimension, BlockPos pos, UUID holder, CompoundTag authoritativeSnapshot) {
      this.requireCurrent(current);
      if (authoritativeSnapshot != null && !authoritativeSnapshot.isEmpty()) {
         RecallLedger.Entry e = current.after();
         RecallLedger.Entry after = new RecallLedger.Entry(e.dragon(), e.owner(), e.type(), e.name(), e.male(), e.ageTicks(), e.knowledge(), e.knowledgeLevel(), e.humanoid(), e.injured(), e.state(), dimension, pos.immutable(), holder, e.generation() + 1L, UUID.randomUUID(), authoritativeSnapshot.copy());
         RecallTracking.stamp(after.snapshot(), after);
         RecallLedger.Transfer redirected = new RecallLedger.Transfer(current.id(), current.before(), after);
         this.pending.put(after.dragon(), redirected);
         this.put(after);

         try {
            this.flush();
            return redirected;
         } catch (RuntimeException var10) {
            this.pending.put(e.dragon(), current);
            this.put(e);
            throw var10;
         }
      } else {
         throw new IllegalArgumentException("A transfer requires an authoritative snapshot");
      }
   }

   private void requireCurrent(RecallLedger.Transfer transfer) {
      RecallLedger.Transfer current = (RecallLedger.Transfer)this.pending.get(transfer.after().dragon());
      if (current == null || !current.id().equals(transfer.id()) || current.after().generation() != transfer.after().generation() || !current.after().token().equals(transfer.after().token())) {
         throw new IllegalStateException("Transfer is no longer current");
      }
   }

   public void markDead(UUID dragon) {
      RecallLedger.Entry old = (RecallLedger.Entry)this.entries.get(dragon);
      if (old != null && old.state() != RecallLedger.State.DEAD) {
         RecallLedger.Transfer interrupted = (RecallLedger.Transfer)this.pending.remove(dragon);
         this.put(new RecallLedger.Entry(old.dragon(), old.owner(), old.type(), old.name(), old.male(), old.ageTicks(), old.knowledge(), old.knowledgeLevel(), old.humanoid(), false, RecallLedger.State.DEAD, old.dimension(), old.pos(), old.holder(), old.generation() + 1L, UUID.randomUUID(), new CompoundTag()));

         try {
            this.flush();
         } catch (RuntimeException var5) {
            this.put(old);
            if (interrupted != null) {
               this.pending.put(dragon, interrupted);
            }

            throw var5;
         }
      }
   }

   public RecallLedger.Entry observeStone(UUID dragon, UUID owner, String type, CompoundTag dragonSnapshot, Entity statue) {
      RecallLedger.Entry old = this.entry(dragon);
      if (old == null || old.state() == RecallLedger.State.STONE && !this.pending.containsKey(dragon) && RecallTracking.matches(statue, old)) {
         CompoundTag outer = new CompoundTag();
         if (!statue.save(outer)) {
            return old;
         } else {
            CompoundTag maid = dragonSnapshot.getCompound("DragonMaid");
            String name = old == null ? "" : old.name();
            if (old == null) {
               try {
                  Component c = Serializer.fromJson(dragonSnapshot.getString("CustomName"));
                  if (c != null) {
                     name = c.getString();
                  }
               } catch (RuntimeException var11) {
               }
            }

            RecallLedger.Entry next = new RecallLedger.Entry(dragon, owner, type, name, dragonSnapshot.getBoolean("Gender"), dragonSnapshot.getInt("AgeTicks"), maid.getInt("Knowledge"), knowledgeLevel(maid), maid.getBoolean("Humanoid"), LifeStateMigration.trackedOnLoad(maid, dragonSnapshot.getInt("DeathStage")) && dragonSnapshot.getBoolean("ModelDead"), RecallLedger.State.STONE, statue.level().dimension().location().toString(), statue.blockPosition(), statue.getUUID(), old == null ? 0L : old.generation(), old == null ? UUID.randomUUID() : old.token(), outer);
            RecallTracking.stamp(statue, next);
            RecallTracking.stamp(outer, next);
            if (!next.equals(old)) {
               this.put(next);
            }

            return next;
         }
      } else {
         return old;
      }
   }

   private static RecallLedger.Entry withSnapshot(RecallLedger.Entry e, CompoundTag snapshot) {
      return new RecallLedger.Entry(e.dragon(), e.owner(), e.type(), e.name(), e.male(), e.ageTicks(), e.knowledge(), e.knowledgeLevel(), e.humanoid(), e.injured(), e.state(), e.dimension(), e.pos(), e.holder(), e.generation(), e.token(), snapshot);
   }

   private static int knowledgeLevel(CompoundTag maid) {
      int xp = maid.getInt("Knowledge");
      int rank = maid.contains("KnowledgeLevel", 99) ? maid.getInt("KnowledgeLevel") : Knowledge.level(xp);
      return Knowledge.normalizeLevel(xp, rank);
   }

   public void flush() {
      if (this.storageLevel != null) {
         Path folder = this.storageLevel.getServer().getWorldPath(LevelResource.ROOT).resolve("data");
         Path temporary = null;

         try {
            Files.createDirectories(folder);
            temporary = Files.createTempFile(folder, "dragonmaid_recall-", ".tmp");
            CompoundTag root = new CompoundTag();
            root.put("data", this.save(new CompoundTag()));
            root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            NbtIo.writeCompressed(root, temporary.toFile());

            try {
               Files.move(temporary, folder.resolve("dragonmaid_recall.dat"), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var13) {
               Files.move(temporary, folder.resolve("dragonmaid_recall.dat"), StandardCopyOption.REPLACE_EXISTING);
            }

            this.setDirty(false);
         } catch (IOException var14) {
            throw new IllegalStateException("Cannot durably save the dragon recall ledger", var14);
         } finally {
            if (temporary != null) {
               try {
                  Files.deleteIfExists(temporary);
               } catch (IOException var12) {
               }
            }

         }

      }
   }

   private static CompoundTag encode(RecallLedger.Entry e) {
      CompoundTag tag = new CompoundTag();
      tag.putUUID("Dragon", e.dragon());
      tag.putUUID("Owner", e.owner());
      tag.putString("Type", e.type());
      tag.putString("Name", e.name());
      tag.putBoolean("Male", e.male());
      tag.putInt("Age", e.ageTicks());
      tag.putInt("Knowledge", e.knowledge());
      tag.putInt("KnowledgeLevel", e.knowledgeLevel());
      tag.putBoolean("Humanoid", e.humanoid());
      tag.putBoolean("Injured", e.injured());
      tag.putString("State", e.state().name());
      tag.putString("Dimension", e.dimension());
      tag.putLong("Pos", e.pos().asLong());
      if (e.holder() != null) {
         tag.putUUID("Holder", e.holder());
      }

      tag.putLong("Generation", e.generation());
      tag.putUUID("Token", e.token());
      if (!e.snapshot().isEmpty()) {
         tag.put("Snapshot", e.snapshot().copy());
      }

      return tag;
   }

   private static RecallLedger.Entry decode(CompoundTag tag) {
      return new RecallLedger.Entry(tag.getUUID("Dragon"), tag.getUUID("Owner"), tag.getString("Type"), tag.getString("Name"), tag.getBoolean("Male"), tag.getInt("Age"), tag.getInt("Knowledge"), tag.getInt("KnowledgeLevel"), tag.getBoolean("Humanoid"), tag.getBoolean("Injured"), RecallLedger.State.valueOf(tag.getString("State")), tag.getString("Dimension"), BlockPos.of(tag.getLong("Pos")), tag.hasUUID("Holder") ? tag.getUUID("Holder") : tag.getUUID("Dragon"), tag.getLong("Generation"), tag.getUUID("Token"), tag.getCompound("Snapshot").copy());
   }

   public static RecallLedger load(CompoundTag root) {
      RecallLedger ledger = new RecallLedger();

      for(Tag value : root.getList("Dragons", 10)) {
         try {
            ledger.put(decode((CompoundTag)value));
         } catch (IllegalArgumentException var7) {
         }
      }

      for(Tag value : root.getList("Pending", 10)) {
         CompoundTag tag = (CompoundTag)value;

         try {
            RecallLedger.Transfer transfer = new RecallLedger.Transfer(tag.getUUID("ID"), decode(tag.getCompound("Before")), decode(tag.getCompound("After")));
            ledger.pending.put(transfer.after().dragon(), transfer);
         } catch (IllegalArgumentException var6) {
         }
      }

      return ledger;
   }

   public CompoundTag save(CompoundTag root) {
      ListTag dragons = new ListTag();

      for(RecallLedger.Entry entry : this.entries.values()) {
         dragons.add(encode(entry));
      }

      root.put("Dragons", dragons);
      ListTag transfers = new ListTag();

      for(RecallLedger.Transfer transfer : this.pending.values()) {
         CompoundTag tag = new CompoundTag();
         tag.putUUID("ID", transfer.id());
         tag.put("Before", encode(transfer.before()));
         tag.put("After", encode(transfer.after()));
         transfers.add(tag);
      }

      root.put("Pending", transfers);
      return root;
   }

   public static record Entry(UUID dragon, UUID owner, String type, String name, boolean male, int ageTicks, int knowledge, int knowledgeLevel, boolean humanoid, boolean injured, RecallLedger.State state, String dimension, BlockPos pos, UUID holder, long generation, UUID token, CompoundTag snapshot) {
   }

   public static enum State {
      WORLD,
      HORN,
      VOID,
      STONE,
      DEAD;

      private State() {
      }
   }

   public static record Transfer(UUID id, RecallLedger.Entry before, RecallLedger.Entry after) {
   }
}
