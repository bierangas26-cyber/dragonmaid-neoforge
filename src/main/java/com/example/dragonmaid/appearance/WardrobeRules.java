package com.example.dragonmaid.appearance;

public final class WardrobeRules {
   public static final int VERSION = 2;
   private static final String[] SPECIES = new String[]{"fire", "ice", "lightning"};
   private static final String[][] COLORS = new String[][]{
      {"red", "green", "bronze", "gray"}, {"blue", "white", "sapphire", "siliver"}, {"electric", "amethyst", "copper", "black"}
   };

   private WardrobeRules() {
   }

   public static String key(int species, boolean male, int stage, int color) {
      return SPECIES[species] + (male ? "_male_" : "_female_") + Math.max(3, Math.min(5, stage)) + "_" + COLORS[species][color >= 0 && color <= 3 ? color : 0];
   }

   public static String wingId(String id, String key) {
      switch (id) {
         case "dragonmaid:native_short_wings":
            return key.contains("_3_") ? "" : id;
         case "dragonmaid:native_long_wings":
            return key.contains("_3_") ? id : "";
         case "dragonmaid:native_long_wings_miya":
            return key.contains("_3_") ? id : "dragonmaid:wing_miya";
         default:
            return id;
      }
   }

   public static String legacyLegs(String outfit) {
      switch (outfit) {
         case "dragonmaid:outfit_miya":
            return "dragonmaid:legs_miya";
         case "dragonmaid:outfit_trial":
            return "dragonmaid:legs_trial";
         case "dragonmaid:outfit_tongxing":
            return "dragonmaid:legs_tongxing";
         default:
            return "";
      }
   }
}
