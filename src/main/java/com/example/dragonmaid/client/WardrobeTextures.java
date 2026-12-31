package com.example.dragonmaid.client;

import com.example.dragonmaid.appearance.Appearance;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

final class WardrobeTextures implements ResourceManagerReloadListener {
   static final WardrobeTextures INSTANCE = new WardrobeTextures();
   private static final Logger LOG = LoggerFactory.getLogger("DragonMaidWardrobe");
   private final Map<WardrobeTextures.Key, WardrobeTextures.Skin> skins = new LinkedHashMap<>(32, 0.75F, true);
   private WardrobeTextures.Key lastKey;
   private WardrobeTextures.Skin lastSkin;
   private final Map<Appearance.Variant, ResourceLocation> wingTextures = new HashMap<>();
   private static final int TAIL_ROW = 112;

   WardrobeTextures() {
   }

   private static List<GeoCube> separateScales(GeoBone bone) {
      int row = bone.getName().startsWith("tail_") ? 112 : 0;
      return bone.getCubes().stream().map(cube -> {
         GeoQuad[] faces = (GeoQuad[])cube.quads().clone();
         boolean changed = false;

         for (int i = 0; i < faces.length; i++) {
            GeoQuad face = faces[i];
            if (face != null) {
               GeoVertex[] vertices = (GeoVertex[])face.vertices().clone();
               boolean shared = true;

               for (GeoVertex v : vertices) {
                  if (v.texU() < 0.5F || v.texU() > 0.5625F || v.texV() > 0.0625F) {
                     shared = false;
                  }
               }

               if (shared) {
                  for (int j = 0; j < vertices.length; j++) {
                     GeoVertex vx = vertices[j];
                     vertices[j] = new GeoVertex(vx.position(), vx.texU() - 0.5F, vx.texV() + (float)row / 128.0F);
                  }

                  faces[i] = new GeoQuad(vertices, face.normal(), face.direction());
                  changed = true;
               }
            }
         }

         return changed ? new GeoCube(faces, cube.pivot(), cube.rotation(), cube.size(), cube.inflate(), cube.mirror()) : cube;
      }).toList();
   }

   public void onResourceManagerReload(ResourceManager manager) {
      this.lastKey = null;
      this.lastSkin = null;
      this.skins.forEach(WardrobeTextures::release);
      this.skins.clear();
      this.wingTextures.forEach((part, id) -> {
         if (part.pattern() != null && !id.toString().equals(part.texture())) {
            Minecraft.getInstance().getTextureManager().release(id);
         }
      });
      this.wingTextures.clear();
   }

   ResourceLocation wingTexture(Appearance.Variant part) {
      return this.wingTextures.computeIfAbsent(part, v -> {
         ResourceLocation original = ResourceLocation.parse(v.texture());
         if (v.pattern() == null) {
            return original;
         } else {
            NativeImage image = null;

            ResourceLocation id;
            try {
               NativeImage pattern = read(v.pattern());

               ResourceLocation var18;
               try {
                  image = read(v.texture());

                  for (int y = 0; y < 128; y++) {
                     for (int x = 0; x < 128; x++) {
                        int color = pattern.getPixelRGBA(x, y);
                        if (color >>> 24 != 0 && image.getPixelRGBA(x, y) >>> 24 != 0) {
                           image.setPixelRGBA(x, y, color);
                        }
                     }
                  }

                  id = Minecraft.getInstance().getTextureManager().register("dragonmaid_wing", new DynamicTexture(image));
                  image = null;
                  var18 = id;
               } catch (Throwable var13) {
                  if (pattern != null) {
                     try {
                        pattern.close();
                     } catch (Throwable var12) {
                        var13.addSuppressed(var12);
                     }
                  }

                  throw var13;
               }

               if (pattern != null) {
                  pattern.close();
               }

               return var18;
            } catch (RuntimeException | IOException var14) {
               LOG.warn("Cannot apply wing pattern {}: {}", v.pattern(), var14.toString());
               id = original;
            } finally {
               if (image != null) {
                  image.close();
               }
            }

            return id;
         }
      });
   }

   private static void release(WardrobeTextures.Key key, WardrobeTextures.Skin skin) {
      if (!key.worn.equals(skin.texture)) {
         Minecraft.getInstance().getTextureManager().release(skin.texture);
      }
   }

   WardrobeTextures.Skin resolve(FemaleDragonAssets assets, int stage, int color, Appearance look, ResourceLocation worn) {
      if (look.parts().isEmpty()) {
         return null;
      } else {
         ResourceLocation original = assets.texture(stage, color);
         if (this.lastKey != null && this.lastKey.look == look && this.lastKey.original == original && this.lastKey.worn == worn) {
            return this.lastSkin;
         } else {
            String speciesId = assets.species;

            int species = switch (speciesId) {
               case "fire" -> 0;
               case "ice" -> 1;
               default -> 2;
            };
            WardrobeTextures.Key key = new WardrobeTextures.Key(Appearance.key(species, assets.male, stage, color), look, original, worn);
            WardrobeTextures.Skin skin = this.skins.get(key);
            if (skin == null) {
               skin = build(key);
               if (this.skins.size() >= 128) {
                  WardrobeTextures.Key oldest = this.skins.keySet().iterator().next();
                  release(oldest, this.skins.remove(oldest));
               }

               this.skins.put(key, skin);
            }

            this.lastKey = key;
            this.lastSkin = skin;
            return skin;
         }
      }
   }

   private static NativeImage read(String file) throws IOException {
      NativeImage var3;
      try (InputStream stream = Minecraft.getInstance().getResourceManager().open(ResourceLocation.parse(file))) {
         NativeImage image = NativeImage.read(Format.RGBA, stream);
         if (image.getWidth() != 128 || image.getHeight() != 128) {
            image.close();
            throw new IOException("Expected 128x128: " + file);
         }

         var3 = image;
      }

      return var3;
   }

   private static void overlay(NativeImage dst, String path, String mask) throws IOException {
      NativeImage layer = read(path);

      try {
         NativeImage clear = mask == null ? null : read(mask);

         try {
            for (int y = 0; y < 128; y++) {
               for (int x = 0; x < 128; x++) {
                  int p = layer.getPixelRGBA(x, y);
                  if (p >>> 24 != 0) {
                     dst.setPixelRGBA(x, y, p);
                  } else if (clear != null && (clear.getPixelRGBA(x, y) & 16777215) == 16777215) {
                     dst.setPixelRGBA(x, y, 0);
                  }
               }
            }
         } catch (Throwable var10) {
            if (clear != null) {
               try {
                  clear.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (clear != null) {
            clear.close();
         }
      } catch (Throwable var11) {
         if (layer != null) {
            try {
               layer.close();
            } catch (Throwable var8) {
               var11.addSuppressed(var8);
            }
         }

         throw var11;
      }

      if (layer != null) {
         layer.close();
      }
   }

   private static BakedGeoModel model(String path, String... required) {
      if (path == null) {
         return null;
      } else {
         BakedGeoModel geo = (BakedGeoModel)GeckoLibCache.getBakedModels().get(ResourceLocation.parse(path));
         if (geo == null) {
            return null;
         } else {
            for (String bone : required) {
               if (geo.getBone(bone).filter(b -> !b.getCubes().isEmpty()).isEmpty()) {
                  return null;
               }
            }

            return geo;
         }
      }
   }

   private static boolean isolate(Appearance.Variant part) {
      return part != null && part.isolate();
   }

   private static boolean sheet(Appearance.Variant part) {
      return part != null && part.sheetLabel() != null;
   }

   private static void applySheet(NativeImage dst, Appearance.Variant part, Appearance.Slot slot, boolean scarfUV, boolean wholeHead) throws IOException {
      NativeImage src = read(part.texture());

      try {
         for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 64; x++) {
               boolean face = x >= 8 && x < 16 && y >= 10;
               if (scarfUV && (x >= 48 && x < 56 && y < 8 || x >= 32 && y >= 13)) {
                  face = true;
               }

               if (wholeHead || face == (slot == Appearance.Slot.FACE)) {
                  dst.setPixelRGBA(x, y, src.getPixelRGBA(x, y));
               }
            }
         }

         if (slot == Appearance.Slot.FACE) {
            for (int y = 96; y < 100; y++) {
               for (int x = 64; x < 72; x++) {
                  dst.setPixelRGBA(x, y, src.getPixelRGBA(x, y));
               }
            }
         }
      } catch (Throwable var10) {
         if (src != null) {
            try {
               src.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (src != null) {
         src.close();
      }
   }

   private static WardrobeTextures.Skin build(WardrobeTextures.Key k) {
      Appearance.Target target = Appearance.target(k.target);
      Appearance look = k.look.resolved(k.target);
      if (target != null && !look.parts().isEmpty()) {
         Appearance.Variant wing = Appearance.variant(look.id(Appearance.Slot.WING), k.target);
         if (wing != null && wing.membrane() != null && look.parts().size() == 1) {
            return new WardrobeTextures.Skin(k.worn, null, null, null);
         } else {
            for (int retry = 0; retry <= Appearance.Slot.values().length; retry++) {
               EnumMap<Appearance.Slot, Appearance.Variant> layers = new EnumMap<>(Appearance.Slot.class);

               for (Entry<Appearance.Slot, String> part : look.parts().entrySet()) {
                  layers.put(part.getKey(), Appearance.variant(part.getValue(), k.target));
               }

               Appearance.Style hair = Appearance.style(look.id(Appearance.Slot.HAIR));
               Appearance.Variant ear = hair == null ? null : Appearance.variant(hair.ear(), k.target);
               Appearance.Variant horn = hair == null ? null : Appearance.variant(hair.horn(), k.target);
               Appearance.Variant face = layers.get(Appearance.Slot.FACE);
               Appearance.Variant tail = layers.get(Appearance.Slot.TAIL);
               boolean separate = horn != null || isolate(tail);
               Appearance.Slot loading = null;
               NativeImage result = null;
               ScaledWingPattern scaledWing = null;

               try {
                  NativeImage original = read(k.original.toString());

                  WardrobeTextures.Skin var69;
                  try {
                     boolean nativeParts = layers.values().stream().allMatch(v -> sheet(v) || v.membrane() != null);
                     if (nativeParts) {
                        result = new NativeImage(128, 128, false);
                        result.copyFrom(original);
                     } else {
                        result = read(target.base());
                     }

                     Appearance.Variant outfit = layers.get(Appearance.Slot.OUTFIT);
                     Appearance.Variant chest = layers.get(Appearance.Slot.CHEST);
                     BakedGeoModel shape = null;
                     if (chest != null) {
                        loading = Appearance.Slot.CHEST;
                        shape = k.target.startsWith("ice_female_5_") ? model(chest.model(), "Chest", "Chest2") : model(chest.model(), "Chest");
                        if (shape == null) {
                           throw new IOException("Missing chest geometry");
                        }

                        if (outfit == null) {
                           overlay(result, chest.texture(), null);
                        }
                     }

                     for (Appearance.Slot slot : List.of(Appearance.Slot.OUTFIT, Appearance.Slot.LEGS)) {
                        Appearance.Variant part = layers.get(slot);
                        loading = part == null ? null : slot;
                        if (part != null) {
                           overlay(result, part.texture(), part.mask());
                        } else if (!nativeParts) {
                           String fallback = slot == Appearance.Slot.OUTFIT ? target.outfit() : target.legs();
                           if (fallback != null) {
                              overlay(result, fallback, null);
                           }
                        }
                     }

                     boolean scarfUV = k.target.startsWith("fire_male_");
                     Appearance.Variant hairSheet = layers.get(Appearance.Slot.HAIR);
                     boolean wholeHead = nativeParts && sheet(hairSheet) && sheet(face) && hairSheet.texture().equals(face.texture());

                     for (Appearance.Slot slotx : List.of(Appearance.Slot.HAIR, Appearance.Slot.WING, Appearance.Slot.TAIL)) {
                        loading = slotx;
                        Appearance.Variant piece = layers.get(slotx);
                        if (slotx != Appearance.Slot.HAIR || !wholeHead) {
                           if (sheet(piece)) {
                              applySheet(result, piece, slotx, scarfUV, false);
                           } else if (slotx == Appearance.Slot.WING && piece != null && Appearance.style(look.id(slotx)).inherited(k.target)) {
                              NativeImage source = read(piece.texture());

                              try {
                                 boolean hands = look.id(slotx).equals("dragonmaid:wing_trial") && k.target.startsWith("fire_") && !k.target.endsWith("_red");
                                 scaledWing = ScaledWingPattern.apply(result, source, k.target, hands);
                              } catch (Throwable var42) {
                                 if (source != null) {
                                    try {
                                       source.close();
                                    } catch (Throwable var41) {
                                       var42.addSuppressed(var41);
                                    }
                                 }

                                 throw var42;
                              }

                              if (source != null) {
                                 source.close();
                              }
                           } else if (piece != null && piece.membrane() == null) {
                              overlay(result, piece.texture(), piece.mask());
                           }
                        }
                     }

                     loading = Appearance.Slot.HAIR;
                     if (ear != null) {
                        overlay(result, ear.texture(), null);
                     }

                     BakedGeoModel horns = null;
                     BakedGeoModel eyes = null;
                     boolean useLocalScales = separate && !k.target.contains("_5_");
                     if (useLocalScales) {
                        for (int y = 0; y < 8; y++) {
                           for (int x = 0; x < 8; x++) {
                              result.setPixelRGBA(x, 112 + y, result.getPixelRGBA(64 + x, y));
                              int base = original.getPixelRGBA(64 + x, y);
                              result.setPixelRGBA(64 + x, y, base);
                              result.setPixelRGBA(x, y, base);
                           }
                        }

                        if (horn != null) {
                           overlay(result, horn.texture(), null);
                        }
                     } else if (separate) {
                        loading = horn != null ? Appearance.Slot.HAIR : Appearance.Slot.TAIL;
                        horns = model(target.hornModel(), "horn_left", "horn_right");
                        if (horns == null) {
                           throw new IOException("Missing isolated horn bones");
                        }

                        overlay(result, horn == null ? target.horn() : horn.texture(), null);
                     }

                     if (sheet(face)) {
                        loading = Appearance.Slot.FACE;
                        applySheet(result, face, Appearance.Slot.FACE, scarfUV, wholeHead);
                     } else if (face != null) {
                        loading = Appearance.Slot.FACE;
                        eyes = model(face.model(), "appearance_face_front", "sleep_eyelids");
                        if (eyes == null) {
                           throw new IOException("Missing face or eyelid bones");
                        }

                        int[][] corners = new int[2][face.caps()];

                        for (int x = 0; x < 2; x++) {
                           for (int y = 0; y < face.caps(); y++) {
                              corners[x][y] = result.getPixelRGBA(8 + 7 * x, 13 + y);
                           }
                        }

                        overlay(result, face.texture(), null);

                        for (int x = 0; x < 2; x++) {
                           for (int y = 0; y < face.caps(); y++) {
                              result.setPixelRGBA(72 + x, 96 + y, corners[x][y]);
                           }

                           int u = 10 + 3 * x;

                           for (int v = 12; v <= 14; v++) {
                              result.setPixelRGBA(u, v, original.getPixelRGBA(u, Math.min(v, 13)));
                           }
                        }
                     }

                     loading = null;
                     if (!k.original.equals(k.worn)) {
                        NativeImage equipped = read(k.worn.toString());

                        try {
                           for (int y = 0; y < 128; y++) {
                              for (int x = 0; x < 128; x++) {
                                 int pixel = equipped.getPixelRGBA(x, y);
                                 if (pixel != original.getPixelRGBA(x, y)) {
                                    result.setPixelRGBA(x, y, pixel);
                                 }
                              }
                           }
                        } catch (Throwable var43) {
                           if (equipped != null) {
                              try {
                                 equipped.close();
                              } catch (Throwable var40) {
                                 var43.addSuppressed(var40);
                              }
                           }

                           throw var43;
                        }

                        if (equipped != null) {
                           equipped.close();
                        }
                     }

                     ResourceLocation id = Minecraft.getInstance().getTextureManager().register("dragonmaid_wardrobe", new DynamicTexture(result));
                     result = null;
                     WardrobeTextures.Skin skin = new WardrobeTextures.Skin(id, eyes, horns, shape);
                     skin.scaledWing = scaledWing;
                     if (useLocalScales) {
                        skin.localScales = new IdentityHashMap<>();
                     }

                     var69 = skin;
                  } catch (Throwable var44) {
                     if (original != null) {
                        try {
                           original.close();
                        } catch (Throwable var39) {
                           var44.addSuppressed(var39);
                        }
                     }

                     throw var44;
                  }

                  if (original != null) {
                     original.close();
                  }

                  return var69;
               } catch (RuntimeException | IOException var45) {
                  LOG.warn("Cannot compose {} slot {}: {}", new Object[]{k.target, loading, var45.toString()});
                  if (loading == null || look.id(loading).isEmpty()) {
                     break;
                  }

                  look = look.with(loading, "");
               } finally {
                  if (result != null) {
                     result.close();
                  }
               }
            }

            return new WardrobeTextures.Skin(k.worn, null, null, null);
         }
      } else {
         return new WardrobeTextures.Skin(k.worn, null, null, null);
      }
   }

   private static record Key(String target, Appearance look, ResourceLocation original, ResourceLocation worn) {
   }

   static final class Skin {
      final ResourceLocation texture;
      final BakedGeoModel face;
      final BakedGeoModel horns;
      final BakedGeoModel chest;
      private GeoCube headSource;
      private List<GeoCube> head;
      private ScaledWingPattern scaledWing;
      private Map<GeoBone, List<GeoCube>> localScales;

      Skin(ResourceLocation texture, BakedGeoModel face, BakedGeoModel horns, BakedGeoModel chest) {
         this.texture = texture;
         this.face = face;
         this.horns = horns;
         this.chest = chest;
      }

      List<GeoCube> cubes(GeoBone bone) {
         String name = bone.getName();
         if (this.localScales == null || !name.startsWith("horn_") && !name.startsWith("tail_")) {
            if (this.scaledWing != null && name.startsWith("wing_")) {
               return this.scaledWing.cubes(bone);
            } else if (this.chest == null || !name.equals("Chest") && !name.equals("Chest2")) {
               if (this.horns == null || !name.equals("horn_left") && !name.equals("horn_right")) {
                  if (this.face != null) {
                     if (name.equals("sleep_eyelids")) {
                        return ((GeoBone)this.face.getBone(name).orElseThrow()).getCubes();
                     }

                     if (name.equals("Head") && !bone.getCubes().isEmpty()) {
                        GeoCube original = (GeoCube)bone.getCubes().get(0);
                        if (original != this.headSource) {
                           GeoQuad[] quads = (GeoQuad[])original.quads().clone();

                           for (int i = 0; i < quads.length; i++) {
                              if (quads[i] != null && quads[i].direction() == Direction.NORTH) {
                                 quads[i] = null;
                              }
                           }

                           ArrayList<GeoCube> parts = new ArrayList<>(bone.getCubes());
                           parts.set(0, new GeoCube(quads, original.pivot(), original.rotation(), original.size(), original.inflate(), original.mirror()));
                           parts.addAll(((GeoBone)this.face.getBone("appearance_face_front").orElseThrow()).getCubes());
                           this.head = parts;
                           this.headSource = original;
                        }

                        return this.head;
                     }
                  }

                  return bone.getCubes();
               } else {
                  return ((GeoBone)this.horns.getBone(name).orElseThrow()).getCubes();
               }
            } else {
               return this.chest.getBone(name).<List<GeoCube>>map(GeoBone::getCubes).orElse(bone.getCubes());
            }
         } else {
            return this.localScales.computeIfAbsent(bone, WardrobeTextures::separateScales);
         }
      }
   }
}
