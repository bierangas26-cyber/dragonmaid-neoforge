package com.example.dragonmaid.petrification;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

public final class PetrificationLedger extends SavedData {
   public static final String ID = "dragonmaid_petrification";
   private final Map<UUID, PetrificationLedger.Entry> entries = new HashMap();
   private final Set<UUID> reserved = new HashSet();
   private ServerLevel storageLevel;

   public PetrificationLedger() {
   }

   public static PetrificationLedger get(ServerLevel level) {
      PetrificationLedger ledger = (PetrificationLedger)level.getServer().overworld().getDataStorage().computeIfAbsent(PetrificationLedger::load, PetrificationLedger::new, "dragonmaid_petrification");
      ledger.storageLevel = level.getServer().overworld();
      return ledger;
   }

   public static PetrificationLedger load(CompoundTag root) {
      PetrificationLedger ledger = new PetrificationLedger();

      for(Tag value : root.getList("Dragons", 10)) {
         CompoundTag tag = (CompoundTag)value;
         if (tag.hasUUID("Dragon") && tag.hasUUID("Token")) {
            UUID dragon = tag.getUUID("Dragon");
            ledger.entries.put(dragon, new PetrificationLedger.Entry(dragon, tag.getUUID("Token"), tag.getString("Type"), tag.getCompound("Snapshot").copy(), tag.getBoolean("Active")));
         }
      }

      return ledger;
   }

   public CompoundTag save(CompoundTag root) {
      ListTag list = new ListTag();

      for(PetrificationLedger.Entry entry : this.entries.values()) {
         CompoundTag tag = new CompoundTag();
         tag.putUUID("Dragon", entry.dragon());
         tag.putUUID("Token", entry.token());
         tag.putString("Type", entry.type());
         tag.putBoolean("Active", entry.active());
         if (entry.active()) {
            tag.put("Snapshot", entry.snapshot().copy());
         }

         list.add(tag);
      }

      root.put("Dragons", list);
      return root;
   }

   public PetrificationLedger.Entry entry(UUID dragon) {
      return (PetrificationLedger.Entry)this.entries.get(dragon);
   }

   public boolean active(UUID dragon) {
      PetrificationLedger.Entry entry = (PetrificationLedger.Entry)this.entries.get(dragon);
      return entry != null && entry.active();
   }

   public boolean reserve(UUID dragon) {
      return this.reserved.add(dragon);
   }

   public void release(UUID dragon) {
      this.reserved.remove(dragon);
   }

   public void capture(PetrificationLedger.Entry entry) {
      this.entries.put(entry.dragon(), entry);
      this.setDirty();
   }

   public void complete(PetrificationLedger.Entry entry) {
      this.entries.put(entry.dragon(), new PetrificationLedger.Entry(entry.dragon(), entry.token(), entry.type(), new CompoundTag(), false));
      this.setDirty();
   }

   public void rollbackCapture(UUID dragon, PetrificationLedger.Entry previous) {
      if (previous == null) {
         this.entries.remove(dragon);
      } else {
         this.entries.put(dragon, previous);
      }

      this.setDirty();
   }

   public void flush() {
      if (this.storageLevel != null) {
         Path folder = this.storageLevel.getServer().getWorldPath(LevelResource.ROOT).resolve("data");
         Path temporary = null;

         try {
            Files.createDirectories(folder);
            temporary = Files.createTempFile(folder, "dragonmaid_petrification-", ".tmp");
            CompoundTag root = new CompoundTag();
            root.put("data", this.save(new CompoundTag()));
            root.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            NbtIo.writeCompressed(root, temporary.toFile());

            try {
               Files.move(temporary, folder.resolve("dragonmaid_petrification.dat"), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var13) {
               Files.move(temporary, folder.resolve("dragonmaid_petrification.dat"), StandardCopyOption.REPLACE_EXISTING);
            }

            this.setDirty(false);
         } catch (IOException var14) {
            throw new IllegalStateException("Cannot save petrification identity", var14);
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

   public static record Entry(UUID dragon, UUID token, String type, CompoundTag snapshot, boolean active) {
   }
}
