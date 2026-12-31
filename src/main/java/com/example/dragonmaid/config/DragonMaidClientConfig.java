package com.example.dragonmaid.config;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.EnumValue;

public final class DragonMaidClientConfig {
   public static final ModConfigSpec SPEC;
   private static final List<EnumValue<DragonMaidClientConfig.Appearance>> FEMALE;
   private static final List<EnumValue<DragonMaidClientConfig.Appearance>> MALE;
   private static final EnumValue<DragonMaidClientConfig.Voice> HUMANOID_VOICE;

   private DragonMaidClientConfig() {
   }

   private static EnumValue<DragonMaidClientConfig.Appearance> define(Builder builder, String key, DragonMaidClientConfig.Appearance initial) {
      return builder.comment("Changes the riding pose displayed on this client. Stage 3 also applies to miniature humanoids.")
         .translation("config.dragonmaid.riding." + key)
         .defineEnum(key, initial);
   }

   public static DragonMaidClientConfig.Appearance appearance(DragonBaseEntity dragon) {
      int index = MiniatureForm.isSmall(dragon) ? 0 : Mth.clamp(dragon.getDragonStage() - 3, 0, 2);
      return (DragonMaidClientConfig.Appearance)(dragon.isMale() ? MALE : FEMALE).get(index).get();
   }

   public static DragonMaidClientConfig.Voice voice() {
      return SPEC.isLoaded() ? (DragonMaidClientConfig.Voice)HUMANOID_VOICE.get() : DragonMaidClientConfig.Voice.OFF;
   }

   static {
      Builder builder = new Builder();
      builder.push("humanoidRiding");
      FEMALE = List.of(
         define(builder, "femaleStage3", DragonMaidClientConfig.Appearance.PLAYER_CARRIES_DRAGON),
         define(builder, "femaleStage4", DragonMaidClientConfig.Appearance.DRAGON_CARRIES_PLAYER),
         define(builder, "femaleStage5", DragonMaidClientConfig.Appearance.DRAGON_CARRIES_PLAYER)
      );
      MALE = List.of(
         define(builder, "maleStage3", DragonMaidClientConfig.Appearance.PIGGYBACK),
         define(builder, "maleStage4", DragonMaidClientConfig.Appearance.PIGGYBACK),
         define(builder, "maleStage5", DragonMaidClientConfig.Appearance.PIGGYBACK)
      );
      builder.pop();
      builder.translation("config.dragonmaid.category.humanoidVoice").push("humanoidVoice");
      HUMANOID_VOICE = builder.comment("Choose how your humanoid dragon companions sound on this client.")
         .translation("config.dragonmaid.voice.mode")
         .defineEnum("mode", DragonMaidClientConfig.Voice.OFF);
      builder.pop();
      SPEC = builder.build();
   }

   public static enum Appearance {
      PLAYER_CARRIES_DRAGON,
      DRAGON_CARRIES_PLAYER,
      PIGGYBACK;

      private Appearance() {
      }

      public String translationKey() {
         return "config.dragonmaid.riding." + this.name().toLowerCase(Locale.ROOT);
      }
   }

   public static enum Voice {
      OFF,
      DRAGON_ROAR;

      private Voice() {
      }

      public String translationKey() {
         return "config.dragonmaid.voice." + this.name().toLowerCase(Locale.ROOT);
      }
   }
}
