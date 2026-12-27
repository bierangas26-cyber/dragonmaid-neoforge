package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;

public final class BladeMotion {
   private static final int TIME_MASK = 2097151;
   public static final int LONG_GUARD = 7;
   public static final int LONG_IMPACT = 8;
   public static final int LONG_RIPOSTE = 9;
   public static final int LONG_EXIT = 10;
   private static final int LONGSWORD_ENTER_TICKS = 5;
   public static final int RIPOSTE_TICKS = 11;
   public static final int KATANA_CHARGE = 11;
   public static final int KATANA_RELEASE = 12;
   public static final int KATANA_CANCEL = 13;
   static final int KATANA_WINDUP = 5;
   static final int KATANA_HIT = 5;
   static final int KATANA_RELEASE_TICKS = 18;
   static final int KATANA_FINISH = 31;

   private BladeMotion() {
   }

   public static void begin(EntityDragonBase dragon, int action) {
      DragonForms.state(dragon).dragonmaid$setBladeMotion(action, (int)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() & 2097151);
   }

   public static boolean isGuard(EntityDragonBase dragon) {
      int action = DragonForms.state(dragon).dragonmaid$getAction();
      return action >= 7 && action <= 9;
   }

   public static BladeMotion.Frame frame(EntityDragonBase dragon, float partialTick) {
      DragonState state = DragonForms.state(dragon);
      int action = state.dragonmaid$getAction();
      if (action >= 7 && action <= 13) {
         double t = (double)((float)age(dragon) + partialTick);
         BladeMotion.Frame var10000;
         switch (action) {
            case 7:
               var10000 = t < 5.0D ? once("longsword_enter", t) : loop("longsword_hold", t - 5.0D);
               break;
            case 8:
               var10000 = t < 6.0D ? once("longsword_impact", t) : loop("longsword_hold", t - 6.0D);
               break;
            case 9:
               var10000 = t < 11.0D ? once("longsword_riposte", t) : loop("longsword_hold", t - 11.0D);
               break;
            case 10:
               var10000 = t < 7.0D ? once("longsword_exit", t) : null;
               break;
            case 11:
               var10000 = t < 5.0D ? once("katana_charge", 55.0D + t) : loop("katana_ready", t - 5.0D);
               break;
            case 12:
               var10000 = t < 18.0D ? once("katana_release", t) : (t < 31.0D ? once("katana_recover", t - 18.0D) : null);
               break;
            case 13:
               var10000 = t < 9.0D ? once("katana_cancel", t) : null;
               break;
            default:
               var10000 = null;
         }

         return var10000;
      } else {
         return null;
      }
   }

   public static int age(EntityDragonBase dragon) {
      DragonState state = DragonForms.state(dragon);
      int elapsed = (int)com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - state.dragonmaid$getMeleeMotion() & 2097151;
      return elapsed > 1048575 ? 0 : elapsed;
   }

   private static BladeMotion.Frame once(String clip, double t) {
      return new BladeMotion.Frame("animation.dragon_special." + clip, t, false);
   }

   private static BladeMotion.Frame loop(String clip, double t) {
      return new BladeMotion.Frame("animation.dragon_special." + clip, t, true);
   }

   public static record Frame(String clip, double ticks, boolean loop) {
   }
}
