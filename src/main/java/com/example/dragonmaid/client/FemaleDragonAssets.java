package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.registry.IafEntities;
import java.util.Arrays;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

enum FemaleDragonAssets {
   ICE("geo/dragon_female.sleep.geo.json", "ice", new String[]{"ice_dragon_female_blue_3_128.png", "ice_dragon_female_white_3_128.png", "ice_dragon_female_sapphire_3_128.png", "ice_dragon_female_siliver_3_128.png"}),
   FIRE("geo/dragon_fire_female.geo.json", "fire", new String[]{"fire_dragon_female_red_3_128.png", "fire_dragon_female_green_3_128.layers.png", "fire_dragon_female_bronze_3_128.layers.png", "fire_dragon_female_gray_3_128.layers.png"}),
   LIGHTNING("geo/dragon_lightning_female.geo.json", "lightning", new String[]{"lightning_dragon_female_electric_3_128.layers.png", "lightning_dragon_female_amethyst_3_128.png", "lightning_dragon_female_copper_3_128.layers.png", "lightning_dragon_female_black_3_128.layers.png"}),
   ICE_MALE("ice", new String[]{"blue", "white", "sapphire", "siliver"}),
   FIRE_MALE("fire", new String[]{"red", "green", "bronze", "gray"}),
   LIGHTNING_MALE("lightning", new String[]{"electric", "amethyst", "copper", "black"});

   final ResourceLocation model;
   final ResourceLocation sitResource;
   final ResourceLocation sleepResource;
   final ResourceLocation lifeResource;
   final ResourceLocation breathResource;
   final String sitPrefix;
   final String sleepPrefix;
   final String breathPrefix;
   final String species;
   final boolean male;
   private final ResourceLocation[][] textures;
   private final ResourceLocation[][] frostyTextures;
   private final ResourceLocation[] models;

   private FemaleDragonAssets(String model, String species, String[] textures) {
      this(model, species, textures, false);
   }

   private FemaleDragonAssets(String species, String[] colors) {
      this("geo/dragon_" + species + "_male.geo.json", species, (String[])Arrays.stream(colors).map((color) -> species + "_dragon_male_" + color + "_3_128.png").toArray((x$0) -> new String[x$0]), true);
   }

   private FemaleDragonAssets(String model, String species, String[] textures, boolean male) {
      this.male = male;
      this.species = species;
      String sex = male ? "male" : "female";
      this.model = asset(model);
      this.models = new ResourceLocation[]{this.model, asset("geo/dragon_" + species + "_" + sex + "_stage4.geo.json"), asset("geo/dragon_" + species + "_" + sex + "_stage5.geo.json")};
      this.sitPrefix = "animation.dragon_" + species + "_" + sex;
      this.sitResource = asset("animations/sit/" + species + "/" + sex + "/dragon_" + species + "_" + sex + ".sit.animation.json");
      this.lifeResource = asset("animations/life/" + species + "/" + sex + "/dragon_" + species + "_" + sex + ".life.animation.json");
      this.breathPrefix = "animation.dragon_lightning_female";
      this.breathResource = species.equals("lightning") ? asset("animations/breath/lightning/female/dragon_lightning_female.breath.animation.json") : null;
      String sleepSpecies = !male && !species.equals("lightning") ? "fire_ice" : species;
      this.sleepPrefix = "animation.dragon_" + sleepSpecies + "_" + sex;
      this.sleepResource = asset("animations/sleep/" + sleepSpecies + "/" + sex + "/dragon_" + sleepSpecies + "_" + sex + ".sleep.animation.json");
      this.textures = stagePalettes(textures, "");
      this.frostyTextures = stagePalettes(textures, "frosty_");
   }

   private static ResourceLocation[][] stagePalettes(String[] names, String prefix) {
      ResourceLocation[][] palettes = new ResourceLocation[3][names.length];

      for(int stage = 3; stage <= 5; ++stage) {
         String stageSuffix = "_" + stage + "_128";
         ResourceLocation[] palette = palettes[stageIndex(stage)];

         for(int variant = 0; variant < names.length; ++variant) {
            palette[variant] = asset("textures/entity/" + prefix + names[variant].replace("_3_128", stageSuffix));
         }
      }

      return palettes;
   }

   static int stageIndex(int stage) {
      return Math.max(0, Math.min(2, stage - 3));
   }

   ResourceLocation model(int stage) {
      return this.models[stageIndex(stage)];
   }

   ResourceLocation texture(int stage, int variant) {
      ResourceLocation[] palette = this.textures[stageIndex(stage)];
      return palette[variant >= 0 && variant < palette.length ? variant : 0];
   }

   ResourceLocation frostyTexture(int stage, int variant) {
      ResourceLocation[] palette = this.frostyTextures[stageIndex(stage)];
      return palette[variant >= 0 && variant < palette.length ? variant : 0];
   }

   ResourceLocation texture(int variant) {
      return this.texture(3, variant);
   }

   boolean kneelingSleep() {
      return this == LIGHTNING;
   }

   String seatedSleepEnter() {
      return this.kneelingSleep() ? this.sleepPrefix + ".sleep_enter" : this.sitPrefix + ".sit_sleep_enter";
   }

   String seatedSleepExit() {
      return this.kneelingSleep() ? this.sleepPrefix + ".sleep_exit" : this.sitPrefix + ".sleep_sit_exit";
   }

   EntityType<?> entityType() {
      EntityType var10000;
      switch (this.species) {
         case "ice":
            var10000 = (EntityType)IafEntities.ICE_DRAGON.get();
            break;
         case "fire":
            var10000 = (EntityType)IafEntities.FIRE_DRAGON.get();
            break;
         default:
            var10000 = (EntityType)IafEntities.LIGHTNING_DRAGON.get();
      }

      return var10000;
   }

   static FemaleDragonAssets of(EntityDragonBase dragon) {
      if (dragon instanceof EntityIceDragon) {
         return dragon.isMale() ? ICE_MALE : ICE;
      } else if (dragon instanceof EntityFireDragon) {
         return dragon.isMale() ? FIRE_MALE : FIRE;
      } else {
         return dragon.isMale() ? LIGHTNING_MALE : LIGHTNING;
      }
   }

   private static ResourceLocation asset(String path) {
      return new ResourceLocation("dragonmaid", path);
   }
}
