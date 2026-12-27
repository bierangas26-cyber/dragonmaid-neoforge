package com.example.dragonmaid.starter;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.recall.RecallHorn;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class StarterWorldData extends SavedData {
   public static final String ID = "dragonmaid_starting_companion";
   private static final String EGG_CLAIM = "DragonMaidStarterEgg";
   private StarterSettings settings;
   private UUID owner;
   private UUID dragon;
   private boolean delivered;

   public StarterWorldData(StarterSettings settings, UUID owner) {
      this.settings = settings.copy();
      this.owner = owner;
      this.dragon = UUID.randomUUID();
      this.setDirty();
   }

   private static StarterWorldData load(CompoundTag n) {
      StarterWorldData data = new StarterWorldData(StarterSettings.load(n.getCompound("Settings")), n.getUUID("Owner"));
      data.dragon = n.getUUID("Dragon");
      data.delivered = n.getBoolean("Delivered");
      return data;
   }

   public CompoundTag save(CompoundTag n) {
      n.put("Settings", this.settings.save());
      n.putUUID("Owner", this.owner);
      n.putUUID("Dragon", this.dragon);
      n.putBoolean("Delivered", this.delivered);
      return n;
   }

   public static void writeNewWorld(Path root, StarterSettings settings, UUID owner) throws IOException {
      if (settings.enabled) {
         Path folder = root.resolve("data");
         Files.createDirectories(folder);
         Path path = folder.resolve("dragonmaid_starting_companion.dat");
         if (Files.exists(path, new LinkOption[0])) {
            throw new IOException("Starting companion settings already exist");
         } else {
            CompoundTag envelope = new CompoundTag();
            envelope.put("data", (new StarterWorldData(settings, owner)).save(new CompoundTag()));
            NbtIo.writeCompressed(envelope, path.toFile());
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerEvent.PlayerLoggedInEvent event) {
      Player world = event.getEntity();
      if (world instanceof ServerPlayer player) {
         ServerLevel worldR987 = player.server.overworld();
         StarterWorldData data = (StarterWorldData)worldR987.getDataStorage().get(StarterWorldData::load, "dragonmaid_starting_companion");
         if (data != null && !data.delivered && data.settings.enabled && player.getUUID().equals(data.owner)) {
            try {
               data.deliver(player);
            } catch (RuntimeException var5) {
               LoggerFactory.getLogger("DragonMaidStarter").error("Starting companion remains pending", var5);
            }

         }
      }
   }

   private void deliver(ServerPlayer player) {
      this.settings.normalize(StarterConfig.limits(false));
      this.settings.resolveRandomAppearance(this.dragon);
      if (this.settings.isEgg()) {
         this.deliverEgg(player);
      } else {
         for(ServerLevel level : player.server.getAllLevels()) {
            if (level.getEntity(this.dragon) != null) {
               this.complete();
               return;
            }
         }

         for(ItemStack stack : player.getInventory().items) {
            if (stack.hasTag()) {
               CompoundTag snapshot = stack.getTag().getCompound("EntityTag");
               if (snapshot.hasUUID("UUID") && this.dragon.equals(snapshot.getUUID("UUID"))) {
                  this.complete();
                  return;
               }
            }
         }

         ServerLevel level = player.serverLevel();
         EntityDragonBase companion = this.settings.create(level, this.owner);
         companion.setUUID(this.dragon);
         boolean useHorn = this.settings.horn;
         if (!useHorn) {
            boolean found = false;
            BlockPos origin = player.blockPosition();

            label95:
            for(int radius = 3; radius <= 9; radius += 2) {
               for(int side = 0; side < 8; ++side) {
                  for(int dy = 2; dy >= -3; --dy) {
                     double angle = (double)side * Math.PI / 4.0D;
                     BlockPos p = origin.offset((int)Math.round(Math.sin(angle) * (double)radius), dy, (int)Math.round(Math.cos(angle) * (double)radius));
                     if (level.hasChunkAt(p) && level.getBlockState(p.below()).isCollisionShapeFullBlock(level, p.below())) {
                        companion.setPos((double)p.getX() + 0.5D, (double)p.getY(), (double)p.getZ() + 0.5D);
                        if (DragonForms.containedInLoadedWorld(companion, companion.getBoundingBox()) && level.noCollision(companion) && !level.containsAnyLiquid(companion.getBoundingBox())) {
                           found = true;
                           break label95;
                        }
                     }
                  }
               }
            }

            useHorn = !found;
         }

         if (useHorn) {
            if (player.getInventory().getFreeSlot() < 0) {
               player.sendSystemMessage(Component.translatable("starter.dragonmaid.inventory_full"));
               return;
            }

            CompoundTag snapshot = new CompoundTag();
            if (!companion.save(snapshot)) {
               throw new IllegalStateException("Starting companion snapshot failed");
            }

            ItemStack horn = new ItemStack((ItemLike)IafItems.DRAGON_HORN.get());
            horn.getOrCreateTag().put("EntityTag", snapshot);
            horn.getOrCreateTag().putString("DragonHornEntityID", ForgeRegistries.ENTITY_TYPES.getKey(companion.getType()).toString());
            if (RecallHorn.observe(horn, level, player.blockPosition()) == null) {
               throw new IllegalStateException("Starting companion horn could not be registered");
            }

            if (!player.getInventory().add(horn)) {
               throw new IllegalStateException("Starting companion inventory changed");
            }

            player.inventoryMenu.broadcastChanges();
            if (!this.settings.horn) {
               player.sendSystemMessage(Component.translatable("starter.dragonmaid.safe_horn"));
            }
         } else {
            companion.setYRot(player.getYRot());
            companion.yBodyRot = companion.yHeadRot = player.getYRot();
            if (!level.addFreshEntity(companion)) {
               throw new IllegalStateException("Starting companion spawn cancelled");
            }
         }

         this.complete();
         player.sendSystemMessage(Component.translatable("starter.dragonmaid.arrived"));
      }
   }

   private void deliverEgg(ServerPlayer player) {
      CompoundTag claims = player.getPersistentData();
      if (claims.hasUUID("DragonMaidStarterEgg") && this.dragon.equals(claims.getUUID("DragonMaidStarterEgg"))) {
         this.complete();
      } else if (player.getInventory().getFreeSlot() >= 0 && player.getInventory().add(this.settings.createEgg())) {
         claims.putUUID("DragonMaidStarterEgg", this.dragon);
         this.complete();
         player.inventoryMenu.broadcastChanges();
         player.sendSystemMessage(Component.translatable("starter.dragonmaid.egg_arrived"));
      } else {
         player.sendSystemMessage(Component.translatable("starter.dragonmaid.inventory_full"));
      }
   }

   private void complete() {
      this.delivered = true;
      this.setDirty();
   }
}
