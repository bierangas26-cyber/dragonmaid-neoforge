package com.example.dragonmaid.recall;

import com.example.dragonmaid.DragonMaid;
import com.example.dragonmaid.block.DragonRecallAltarBlock;
import com.example.dragonmaid.block.RecallAltarBlockEntity;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.menu.ModMenus;
import com.example.dragonmaid.menu.RecallMenu;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.RecallRequestMessage;
import com.example.dragonmaid.network.RecallRosterMessage;
import com.mojang.datafixers.types.Type;
import java.util.Optional;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunk.EntityCreationType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class RecallContent {
   private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "dragonmaid");
   public static final RegistryObject<BlockEntityType<RecallAltarBlockEntity>> ALTAR_ENTITY = BLOCK_ENTITIES.register("dragon_recall_altar", () -> Builder.of(RecallAltarBlockEntity::new, new Block[]{(Block)DragonMaid.DRAGON_RECALL_ALTAR.get()}).build((Type)null));

   private RecallContent() {
   }

   public static RegistryObject<Block> block() {
      return DragonMaid.BLOCKS.register("dragon_recall_altar", DragonRecallAltarBlock::new);
   }

   public static RegistryObject<Item> item() {
      return ModItems.ITEMS.register("dragon_recall_altar", () -> new BlockItem((Block)DragonMaid.DRAGON_RECALL_ALTAR.get(), new Item.Properties()));
   }

   public static RegistryObject<MenuType<?>> menu() {
      return ModMenus.MENUS.register("recall", () -> IForgeMenuType.create(RecallMenu::new));
   }

   public static void setup(IEventBus modEventBus) {
      BLOCK_ENTITIES.register(modEventBus);
      MinecraftForge.EVENT_BUS.addListener(RecallContent::attachExistingAltars);
      RecallCommandArchive.setup();
      ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER, RecallConfig.SPEC, "dragonmaid-recall-sync-server.toml");
      MinecraftForge.EVENT_BUS.register(RecallTracking.class);
      MinecraftForge.EVENT_BUS.register(RecallService.class);
      MinecraftForge.EVENT_BUS.register(RecallHornRecovery.class);
      RecallService.setCompletionListener((player, result) -> {
         AbstractContainerMenu patt3132$temp = player.containerMenu;
         if (patt3132$temp instanceof RecallMenu menu) {
            menu.completed(result.message());
         }

      });
   }

   private static void attachExistingAltars(ChunkEvent.Load event) {
      ChunkAccess altar = event.getChunk();
      if (altar instanceof LevelChunk chunk) {
         Block var3 = (Block)DragonMaid.DRAGON_RECALL_ALTAR.get();
         chunk.findBlocks((state) -> state.is(var3), (pos, state) -> chunk.getBlockEntity(pos.immutable(), EntityCreationType.IMMEDIATE));
      }
   }

   public static void network() {
      DragonNetwork.CHANNEL.registerMessage(10, RecallRosterMessage.class, RecallRosterMessage::encode, RecallRosterMessage::decode, RecallRosterMessage::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
      DragonNetwork.CHANNEL.registerMessage(11, RecallRequestMessage.class, RecallRequestMessage::encode, RecallRequestMessage::decode, RecallRequestMessage::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }
}
