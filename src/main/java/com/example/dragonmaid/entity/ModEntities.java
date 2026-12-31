package com.example.dragonmaid.entity;

import com.example.dragonmaid.combat.MiniatureLightningCharge;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
   private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "dragonmaid");
   public static final RegistryObject<EntityType<MiniatureLightningCharge>> MINI_LIGHTNING = TYPES.register("mini_lightning_charge", () -> Builder.of(MiniatureLightningCharge::new, MobCategory.MISC).sized(0.28F, 0.28F).fireImmune().clientTrackingRange(8).updateInterval(1).build("dragonmaid:mini_lightning_charge"));
   public static final RegistryObject<EntityType<ReinforcedHornItemEntity>> REINFORCED_HORN = TYPES.register("reinforced_dragon_horn", () -> Builder.of(ReinforcedHornItemEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).fireImmune().clientTrackingRange(6).updateInterval(20).build("dragonmaid:reinforced_dragon_horn"));
   public static final RegistryObject<EntityType<DragonTridentFlight>> DRAGON_TRIDENT = TYPES.register("dragon_trident_flight", () -> Builder.of(DragonTridentFlight::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().clientTrackingRange(8).updateInterval(1).build("dragonmaid:dragon_trident_flight"));
   public static final RegistryObject<EntityType<BuckthornBait>> BUCKTHORN_BAIT = TYPES.register("buckthorn_bait", () -> Builder.of(BuckthornBait::new, MobCategory.MISC).sized(EntityType.SHEEP.getWidth() * 1.1818181F, EntityType.SHEEP.getHeight() * 1.1818181F).fireImmune().clientTrackingRange(8).build("dragonmaid:buckthorn_bait"));

   private ModEntities() {
   }

   public static void register(IEventBus bus) {
      TYPES.register(bus);
      bus.addListener(ModEntities::registerAttributes);
   }

   private static void registerAttributes(EntityAttributeCreationEvent event) {
      event.put((EntityType)BUCKTHORN_BAIT.get(), BuckthornBait.createMobAttributes().build());
   }
}
