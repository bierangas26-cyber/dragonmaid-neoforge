package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.entity.ModEntities;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class CombatLists {
   private final Map<ResourceLocation, CombatLists.Rule> entries = new HashMap<>();
   private boolean exclusive;

   public CombatLists() {
   }

   public static CombatLists of(DragonBaseEntity dragon) {
      return ((CombatLists.Holder)dragon).dragonmaid$combatLists();
   }

   public static boolean selectable(EntityType<?> type) {
      return type != null
         && type != EntityType.PLAYER
         && type != EntityType.ARMOR_STAND
         && type != ModEntities.BUCKTHORN_BAIT.get()
         && DefaultAttributes.hasSupplier(type);
   }

   public Map<ResourceLocation, CombatLists.Rule> entries() {
      return Collections.unmodifiableMap(this.entries);
   }

   public boolean exclusive() {
      return this.exclusive;
   }

   public void exclusive(boolean value) {
      this.exclusive = value;
   }

   public void set(ResourceLocation id, CombatLists.Rule rule) {
      if (rule == CombatLists.Rule.DEFAULT) {
         this.entries.remove(id);
      } else {
         this.entries.put(id, rule);
      }
   }

   public CombatLists.Rule rule(LivingEntity target) {
      return this.entries.isEmpty()
         ? CombatLists.Rule.DEFAULT
         : this.entries.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()), CombatLists.Rule.DEFAULT);
   }

   public void save(CompoundTag state) {
      if (this.exclusive) {
         state.putBoolean("OnlyListed", true);
      }

      if (!this.entries.isEmpty()) {
         CompoundTag data = new CompoundTag();
         this.entries.forEach((id, rule) -> data.putString(id.toString(), rule.name()));
         state.put("CombatLists", data);
      }
   }

   public void load(CompoundTag state) {
      this.entries.clear();
      this.exclusive = state.getBoolean("OnlyListed");
      CompoundTag data = state.getCompound("CombatLists");

      for (String key : data.getAllKeys()) {
         ResourceLocation id = ResourceLocation.tryParse(key);
         if (id != null) {
            for (CombatLists.Rule rule : CombatLists.Rule.values()) {
               if (rule.name().equals(data.getString(key))) {
                  this.set(id, rule);
               }
            }
         }
      }
   }

   public static boolean rejects(DragonBaseEntity dragon, LivingEntity target) {
      if (target != null && dragon.isTame() && !dragon.level().isClientSide) {
         CombatLists list = of(dragon);
         return (list.exclusive || list.rule(target) != CombatLists.Rule.DEFAULT) && !HumanoidTargetGoal.isEnemy(dragon, target);
      } else {
         return false;
      }
   }

   public static boolean protectedFrom(DragonBaseEntity dragon, LivingEntity target) {
      return dragon.isTame() && (of(dragon).rule(target) == CombatLists.Rule.NEVER || CompanionRelations.isAlly(dragon, target));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void protect(LivingIncomingDamageEvent event) {
      if (!event.getEntity().level().isClientSide) {
         DragonBaseEntity dragon = CompanionDamage.creditedDragon(event.getSource());
         if (dragon != null && event.getEntity() != dragon && protectedFrom(dragon, event.getEntity())) {
            event.setCanceled(true);
         }
      }
   }

   public interface Holder {
      CombatLists dragonmaid$combatLists();
   }

   public static enum Rule {
      DEFAULT,
      ATTACK,
      COUNTER,
      NEVER;

      private Rule() {
      }
   }
}
