package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.CombatLists;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.tags.ITagManager;

final class CombatCatalog {
   private static Language loadedLanguage;
   private static List<CombatCatalog.Entry> index;
   private final List<CombatCatalog.Entry> entries;
   final List<String> mods;

   CombatCatalog(CombatLists lists) {
      if (loadedLanguage != Language.getInstance()) {
         ResourceManager resources = Minecraft.getInstance().getResourceManager();
         String lang = Minecraft.getInstance().getLanguageManager().getSelected();
         Language en = (Language)(lang.equals("en_us") ? Language.getInstance() : ClientLanguage.loadFrom(resources, List.of("en_us"), false));
         Language zh = (Language)(lang.equals("zh_cn") ? Language.getInstance() : ClientLanguage.loadFrom(resources, List.of("zh_cn"), false));
         List<CombatCatalog.Entry> all = new ArrayList<>();

         for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES) {
            if (CombatLists.selectable(type)) {
               ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
               if (id != null) {
                  String key = type.getDescriptionId();
                  String name = type.getDescription().getString();
                  String mod = modName(id.getNamespace());
                  String keys = String.join("\n", name, en.getOrDefault(key, ""), zh.getOrDefault(key, ""), id.toString(), mod);
                  all.add(new CombatCatalog.Entry(id, name, mod, group(type), keys.toLowerCase(Locale.ROOT)));
               }
            }
         }

         all.sort(Comparator.comparing(e -> e.id().toString()));
         index = List.copyOf(all);
         loadedLanguage = Language.getInstance();
      }

      this.entries = new ArrayList<>(index);
      this.mods = index.stream()
         .map(e -> e.id.getNamespace())
         .distinct()
         .sorted(Comparator.comparing(CombatCatalog::modName, String.CASE_INSENSITIVE_ORDER))
         .toList();

      for (ResourceLocation id : lists.entries().keySet()) {
         if (!ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
            this.entries.add(new CombatCatalog.Entry(id, id.getPath(), id.getNamespace(), CombatCatalog.Group.OTHER, id.toString()));
         }
      }
   }

   static String modName(String namespace) {
      return ModList.get().getModContainerById(namespace).map(c -> c.getModInfo().getDisplayName()).orElse(namespace);
   }

   private static CombatCatalog.Group group(EntityType<?> type) {
      if (type != EntityType.VILLAGER
         && type != EntityType.WANDERING_TRADER
         && (type.getCategory() == MobCategory.MONSTER || !type.getDescriptionId().contains("villager") && !type.getDescriptionId().endsWith(".npc"))) {
         return switch (type.getCategory()) {
            case MONSTER -> CombatCatalog.Group.MONSTERS;
            case CREATURE, AMBIENT -> CombatCatalog.Group.ANIMALS;
            case WATER_CREATURE, WATER_AMBIENT, UNDERGROUND_WATER_CREATURE, AXOLOTLS -> CombatCatalog.Group.WATER;
            default -> CombatCatalog.Group.OTHER;
         };
      } else {
         return CombatCatalog.Group.NPC;
      }
   }

   List<CombatCatalog.Entry> search(String value, CombatCatalog.Group group, String mod, CombatLists lists, CombatLists.Rule tab, boolean adding) {
      String query = value.strip().toLowerCase(Locale.ROOT);
      boolean hash = query.startsWith("#");
      String key = hash ? query.substring(1).strip() : query;
      ResourceLocation id = ResourceLocation.tryParse(key);
      Set<ResourceLocation> members = new HashSet<>();
      if (hash && id != null) {
         IForgeRegistry<EntityType<?>> registry = ForgeRegistries.ENTITY_TYPES;
         TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, id);
         ITagManager<EntityType<?>> tags = registry.tags();
         if (tags != null && tags.isKnownTagName(tag)) {
            for (EntityType<?> type : tags.getTag(tag)) {
               members.add(registry.getKey(type));
            }
         }
      }

      boolean exact = id != null && key.contains(":") && ForgeRegistries.ENTITY_TYPES.containsKey(id);
      Map<ResourceLocation, CombatLists.Rule> rules = lists.entries();
      return this.entries
         .stream()
         .filter(
            e -> {
               if (adding) {
                  if (!ForgeRegistries.ENTITY_TYPES.containsKey(e.id)
                     || group != CombatCatalog.Group.ALL && group != e.group
                     || mod != null && !e.id.getNamespace().equals(mod)) {
                     return false;
                  }
               } else if (rules.get(e.id) != tab) {
                  return false;
               }

               return !exact && members.isEmpty() ? e.keys.contains(key) : e.id.equals(id) || members.contains(e.id);
            }
         )
         .toList();
   }

   static record Entry(ResourceLocation id, String name, String mod, CombatCatalog.Group group, String keys) {
   }

   static enum Group {
      ALL,
      MONSTERS,
      ANIMALS,
      WATER,
      NPC,
      OTHER;

      private Group() {
      }
   }
}
