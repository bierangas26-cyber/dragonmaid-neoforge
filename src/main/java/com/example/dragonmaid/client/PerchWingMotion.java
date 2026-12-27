package com.example.dragonmaid.client;

import com.example.dragonmaid.movement.PerchFlight;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class PerchWingMotion {
   private static final String[] WINGS = new String[]{"armL1", "armL2", "ClawL", "fingerL1.1", "fingerL2.1", "fingerL3.1", "fingerL4.1", "membraneL3", "membraneL4", "membraneL5", "membraneL6", "armR1", "armR2", "ClawR", "fingerR1.1", "fingerR2.1", "fingerR3.1", "fingerR4.1", "membraneR3", "membraneR4", "membraneR5", "membraneR6"};
   private static final Map<EntityDragonBase, PerchWingMotion.Blend> BLENDS = new WeakHashMap();

   private PerchWingMotion() {
   }

   public static void apply(TabulaModel model, TabulaModel[] flight, EntityDragonBase dragon, float age) {
      Entity active = dragon.getVehicle();
      if (active instanceof Player carrier) {
         if (PerchFlight.isCarrierDragon(carrier, dragon) && flight != null && flight.length == 6) {
            boolean activeR604 = !carrier.onGround() && PerchFlight.supportsAirMovement(carrier);
            PerchWingMotion.Blend blend = (PerchWingMotion.Blend)BLENDS.get(dragon);
            if (blend == null) {
               if (!activeR604) {
                  return;
               }

               blend = new PerchWingMotion.Blend(age - 1.0F);
               BLENDS.put(dragon, blend);
            }

            float step = Mth.clamp((age - blend.age) / 4.0F, 0.0F, 1.0F);
            blend.age = age;
            blend.weight = Mth.clamp(blend.weight + (activeR604 ? step : -step), 0.0F, 1.0F);
            if (blend.weight == 0.0F) {
               BLENDS.remove(dragon);
               return;
            }

            float phase = (age % 30.0F + (float)Math.floorMod(dragon.getId(), 30)) % 30.0F / 5.0F;
            int index = (int)phase;
            float t = phase - (float)index;
            TabulaModel from = flight[(index + 5) % 6];
            TabulaModel to = flight[index];
            if (from != null && to != null) {
               for(String bone : WINGS) {
                  AdvancedModelBox live = model.getCube(bone);
                  AdvancedModelBox a = from.getCube(bone);
                  AdvancedModelBox b = to.getCube(bone);
                  if (live != null && a != null && b != null) {
                     live.rotateAngleX = angle(live.rotateAngleX, a.rotateAngleX, b.rotateAngleX, t, blend.weight);
                     live.rotateAngleY = angle(live.rotateAngleY, a.rotateAngleY, b.rotateAngleY, t, blend.weight);
                     live.rotateAngleZ = angle(live.rotateAngleZ, a.rotateAngleZ, b.rotateAngleZ, t, blend.weight);
                  }
               }

               return;
            }

            return;
         }
      }

   }

   private static float angle(float base, float a, float b, float t, float weight) {
      float flightAngle = a + t * Mth.wrapDegrees((b - a) * (180F / (float)Math.PI)) * ((float)Math.PI / 180F);
      return weight == 1.0F ? flightAngle : base + weight * Mth.wrapDegrees((flightAngle - base) * (180F / (float)Math.PI)) * ((float)Math.PI / 180F);
   }

   private static final class Blend {
      float age;
      float weight;

      Blend(float age) {
         this.age = age;
      }
   }
}
