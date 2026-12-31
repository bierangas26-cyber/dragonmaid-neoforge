package com.example.dragonmaid.appearance;

import com.iafenvoy.iceandfire.data.DragonColor;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.slf4j.LoggerFactory;

public record Appearance(Map<Appearance.Slot, String> parts) {
   public static final Appearance DEFAULT = new Appearance(Map.of());
   private static final Appearance.Catalog CATALOG = loadCatalog();

   public Appearance(Map<Appearance.Slot, String> parts) {
      parts = Map.copyOf(parts);
      this.parts = parts;
   }

   private static Appearance.Catalog loadCatalog() {
      try {
         Appearance.Catalog var11;
         try (InputStream stream = Appearance.class.getResourceAsStream("/data/dragonmaid/wardrobe/catalog.json")) {
            if (stream == null) {
               throw new IllegalStateException("Missing wardrobe catalog");
            }

            Appearance.Catalog data = (Appearance.Catalog)new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), Appearance.Catalog.class);
            data.styles.forEach((id, style) -> {
               if (validId(id) && data.targets.keySet().containsAll(style.variants.keySet())) {
                  style.fillStages(data.targets.keySet());
               } else {
                  throw new IllegalArgumentException("Invalid wardrobe entry " + id);
               }
            });

            try (InputStream parts = Appearance.class.getResourceAsStream("/data/dragonmaid/wardrobe/parts.json")) {
               if (parts == null) {
                  throw new IllegalStateException("Missing wardrobe parts");
               }

               Appearance.Catalog shapes = (Appearance.Catalog)new Gson()
                  .fromJson(new InputStreamReader(parts, StandardCharsets.UTF_8), Appearance.Catalog.class);
               shapes.styles.forEach((id, style) -> {
                  if (validId(id) && !data.styles.containsKey(id) && Set.of("wing", "chest").contains(style.slot)) {
                     for (String key : style.variants.keySet()) {
                        String palette = style.slot.equals("wing") ? key.replace("_male_", "_female_") : key;
                        if (!data.targets.containsKey(palette)) {
                           throw new IllegalArgumentException(key);
                        }
                     }
                  } else {
                     throw new IllegalArgumentException("Invalid wardrobe part " + id);
                  }
               });
               data.styles.putAll(shapes.styles);
            } catch (Exception var8) {
               LoggerFactory.getLogger("DragonMaid").error("Cannot load additional wardrobe parts", var8);
            }

            var11 = data;
         }

         return var11;
      } catch (Exception var10) {
         LoggerFactory.getLogger("DragonMaid").error("Using default appearances", var10);
         return new Appearance.Catalog(Map.of(), Map.of());
      }
   }

   public static Appearance.Target target(String key) {
      return CATALOG.targets.get(key);
   }

   public static Appearance.Style style(String id) {
      return id == null ? null : CATALOG.styles.get(id);
   }

   public static Appearance.Variant variant(String id, String key) {
      Appearance.Style style = style(id);
      if (style != null && style.slot.equals("wing")) {
         style = style(WardrobeRules.wingId(id, key));
      }

      return style == null ? null : style.variants.get(key);
   }

   public static int species(DragonBaseEntity dragon) {
      return dragon instanceof FireDragonEntity ? 0 : (dragon instanceof IceDragonEntity ? 1 : 2);
   }

   /** CE stores dragon colours by name. The wardrobe catalogue uses the original per-species index. */
   public static int color(DragonBaseEntity dragon) {
      String id = dragon.getVariant();
      DragonColor color = id == null ? null : DragonColor.getById(id);
      String name = color == null ? id : color.getName();
      if (name == null) return 0;
      return switch (name) {
         case "green", "white", "amethyst" -> 1;
         case "bronze", "sapphire", "copper" -> 2;
         case "gray", "grey", "silver", "black" -> 3;
         default -> 0;
      };
   }

   public static String key(DragonBaseEntity d) {
      return key(species(d), d.isMale(), d.getDragonStage(), color(d));
   }

   public static String key(int species, boolean male, int stage, int color) {
      return WardrobeRules.key(species, male, stage, color);
   }

   public static List<String> options(Appearance.Slot slot, String key) {
      List<String> result = new ArrayList<>();
      result.add("");
      CATALOG.styles.forEach((id, style) -> {
         if (style.slot.equals(slot.key()) && style.variants.containsKey(key) && (slot != Appearance.Slot.WING || id.equals(WardrobeRules.wingId(id, key)))) {
            result.add(id);
         }
      });
      return result;
   }

   public static Appearance of(DragonBaseEntity dragon) {
      return DragonForms.state(dragon).dragonmaid$getAppearance();
   }

   public static void set(DragonBaseEntity dragon, Appearance look) {
      DragonForms.state(dragon).dragonmaid$setAppearance(look);
   }

   public static void hatch(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide()) {
         set(dragon, random(key(dragon), dragon.getRandom()));
      }
   }

   public static Appearance random(String key, RandomSource rng) {
      Appearance result = DEFAULT;

      for (Appearance.Slot slot : Appearance.Slot.values()) {
         List<String> options = options(slot, key);
         if (options.size() > 1) {
            result = result.with(slot, options.get(rng.nextInt(options.size())));
         }
      }

      return result;
   }

   public String id(Appearance.Slot slot) {
      return this.parts.getOrDefault(slot, "");
   }

   public Appearance with(Appearance.Slot slot, String id) {
      EnumMap<Appearance.Slot, String> updated = new EnumMap<>(Appearance.Slot.class);
      updated.putAll(this.parts);
      if (id.isEmpty()) {
         updated.remove(slot);
      } else {
         updated.put(slot, id);
      }

      return new Appearance(updated);
   }

   public Appearance mergeWings(String key) {
      String id = this.id(Appearance.Slot.WING);
      String canonical = WardrobeRules.wingId(id, key);
      return id.equals(canonical) ? this : this.with(Appearance.Slot.WING, canonical);
   }

   public Appearance resolved(String key) {
      Appearance result = this.mergeWings(key);

      for (Entry<Appearance.Slot, String> part : result.parts.entrySet()) {
         Appearance.Style s = style(part.getValue());
         if (s == null || !s.slot.equals(part.getKey().key()) || !s.variants.containsKey(key)) {
            result = result.with(part.getKey(), "");
         }
      }

      return result;
   }

   public boolean permittedChange(Appearance old, String key) {
      if (this.resolved(key).equals(old.resolved(key))) {
         return false;
      } else {
         for (Entry<Appearance.Slot, String> part : this.parts.entrySet()) {
            if (!part.getValue().equals(old.id(part.getKey())) && !options(part.getKey(), key).contains(part.getValue())) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean validId(String id) {
      return !id.isEmpty() && id.length() <= 100 && Identifier.tryParse(id) != null;
   }

   public void save(CompoundTag root) {
      if (this.parts.isEmpty()) {
         root.remove("Appearance");
      } else {
         CompoundTag tag = new CompoundTag();
         tag.putInt("WardrobeVersion", 2);
         this.parts.forEach((slot, id) -> tag.putString(slot.key(), id));
         root.put("Appearance", tag);
      }
   }

   public static Appearance load(CompoundTag root) {
      CompoundTag tag = root.getCompoundOrEmpty("Appearance");
      Appearance result = DEFAULT;

      for (Appearance.Slot slot : Appearance.Slot.values()) {
         String id = tag.getStringOr(slot.key(), "");
         if (validId(id)) {
            result = result.with(slot, id);
         }
      }

      if (!tag.contains("WardrobeVersion") && !tag.contains(Appearance.Slot.LEGS.key())) {
         String legs = WardrobeRules.legacyLegs(result.id(Appearance.Slot.OUTFIT));
         if (!legs.isEmpty()) {
            result = result.with(Appearance.Slot.LEGS, legs);
         }
      }

      return result;
   }

   public void write(FriendlyByteBuf b) {
      for (Appearance.Slot slot : Appearance.Slot.values()) {
         b.writeUtf(this.id(slot), 100);
      }
   }

   public static Appearance read(FriendlyByteBuf b) {
      Appearance result = DEFAULT;

      for (Appearance.Slot slot : Appearance.Slot.values()) {
         String id = b.readUtf(100);
         if (!id.isEmpty()) {
            result = result.with(slot, id);
         }
      }

      return result;
   }

   private static record Catalog(Map<String, Appearance.Target> targets, Map<String, Appearance.Style> styles) {
   }

   public static enum Slot {
      HAIR,
      FACE,
      OUTFIT,
      WING,
      CHEST,
      LEGS,
      TAIL;

      private Slot() {
      }

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public static record Style(
      String slot, String author, Map<String, Appearance.Variant> variants, String ear, String horn, Set<String> sameAsDefault, String label
   ) {
      private void fillStages(Set<String> targets) {
         for (String key : targets) {
            if (!this.variants.containsKey(key) && (this.sameAsDefault == null || !this.sameAsDefault.contains(key))) {
               Appearance.Variant adult = this.variants.get(adultKey(key));
               if (adult != null) {
                  this.variants.put(key, adult);
               }
            }
         }
      }

      private static String adultKey(String key) {
         return key.replace("_3_", "_5_").replace("_4_", "_5_");
      }

      public boolean inherited(String key) {
         String adult = adultKey(key);
         return !adult.equals(key) && this.variants.get(key) != null && this.variants.get(key) == this.variants.get(adult);
      }
   }

   public static record Target(String base, String outfit, String legs, String hornModel, String horn) {
   }

   public static record Variant(
      String texture,
      String mask,
      String model,
      int caps,
      boolean isolate,
      String membrane,
      String rest,
      String prefix,
      String sleep,
      String pattern,
      String sheetLabel
   ) {
   }
}
