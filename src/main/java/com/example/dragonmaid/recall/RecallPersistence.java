package com.example.dragonmaid.recall;

import com.example.dragonmaid.mixin.RecallEntityManagerAccessor;
import com.example.dragonmaid.mixin.RecallEntityStorageAccessor;
import com.example.dragonmaid.mixin.RecallServerLevelAccessor;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

public final class RecallPersistence {
   private RecallPersistence() {
   }

   public static void saveEntityChunk(ServerLevel level, ChunkPos chunk) {
      RecallEntityManagerAccessor manager = (RecallEntityManagerAccessor)((RecallServerLevelAccessor)level).dragonmaid$entityManager();
      if (!manager.dragonmaid$storeChunk(chunk.toLong(), (ignored) -> {
      })) {
         throw new IllegalStateException("Recall destination entities are not loaded yet");
      } else {
         manager.dragonmaid$permanentStorage().flush(true);
      }
   }

   static void checkpoint(ServerLevel storageLevel, RecallLedger.Entry entry) {
      ServerLevel target = storageLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(entry.dimension())));
      if (target == null) {
         throw new IllegalStateException("Recall destination dimension is missing");
      } else {
         Entity entity = target.getEntity(entry.holder());
         if (entity != null && RecallTracking.matches(entity, entry)) {
            saveEntityChunk(target, entity.chunkPosition());
            RecallEntityManagerAccessor manager = (RecallEntityManagerAccessor)((RecallServerLevelAccessor)target).dragonmaid$entityManager();
            RecallEntityStorageAccessor storage = (RecallEntityStorageAccessor)manager.dragonmaid$permanentStorage();
            CompoundTag saved = (CompoundTag)((Optional<CompoundTag>)storage.dragonmaid$entityWorker().loadAsync(entity.chunkPosition()).join()).orElseThrow(() -> new IllegalStateException("Recall destination entity chunk was not saved"));

            for(Tag value : saved.getList("Entities", 10)) {
               CompoundTag tag = (CompoundTag)value;
               if (tag.hasUUID("UUID") && tag.getUUID("UUID").equals(entry.holder()) && RecallTracking.matches(tag, entry)) {
                  return;
               }
            }

            throw new IllegalStateException("Recall destination generation was not saved");
         } else {
            throw new IllegalStateException("Recall destination entity is not authoritative");
         }
      }
   }
}
