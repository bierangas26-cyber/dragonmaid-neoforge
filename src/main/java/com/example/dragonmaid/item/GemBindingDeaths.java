package com.example.dragonmaid.item;

import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class GemBindingDeaths extends SavedData {
   private final Set<UUID> dead = new HashSet();

   public GemBindingDeaths() {
   }

   public static GemBindingDeaths get(ServerLevel level) {
      return (GemBindingDeaths)level.getServer().overworld().getDataStorage().computeIfAbsent(GemBindingDeaths::load, GemBindingDeaths::new, "dragonmaid_gem_deaths");
   }

   private static GemBindingDeaths load(CompoundTag tag) {
      GemBindingDeaths data = new GemBindingDeaths();

      for(Tag entry : tag.getList("Dead", 10)) {
         CompoundTag value = (CompoundTag)entry;
         if (value.hasUUID("Id")) {
            data.dead.add(value.getUUID("Id"));
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for(UUID id : this.dead) {
         CompoundTag entry = new CompoundTag();
         entry.putUUID("Id", id);
         list.add(entry);
      }

      tag.put("Dead", list);
      return tag;
   }

   public boolean contains(UUID id) {
      return this.dead.contains(id);
   }

   public static void markDead(EntityDragonBase dragon) {
      Level data = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (data instanceof ServerLevel level) {
         if (dragon.isTame()) {
            GemBindingDeaths dataR556 = get(level);
            if (!dataR556.dead.add(dragon.getUUID())) {
               return;
            }

            dataR556.setDirty();

            for(ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
               for(int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                  ItemStack stack = player.getInventory().getItem(i);
                  if (stack.getItem() instanceof TrinityDragonGemItem) {
                     TrinityDragonGemItem.clearDeadBinding(stack, level);
                  }
               }

               player.containerMenu.broadcastChanges();
            }

            return;
         }
      }

   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void died(LivingDeathEvent event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof EntityDragonBase dragon) {
         if (!event.isCanceled() && !HumanoidLife.isInjured(dragon)) {
            markDead(dragon);
         }
      }

   }
}
