package com.example.dragonmaid.client;

import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

final class SleepPoseGrounding {
   private static final Set<String> SUPPORT = Set.of("Head", "Body", "Chest", "Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left", "Right Leg", "Left Leg", "leg_lower_right", "leg_lower_left", "foot_right", "foot_left");
   private static final float CONTACT_Y = -0.005F;

   private SleepPoseGrounding() {
   }

   static void align(GeoBone root) {
      float lowest = lowestSupportPoint(root);
      if (Float.isFinite(lowest)) {
         root.setPosY(root.getPosY() + (-0.005F - lowest) * 16.0F);
      }

      root.resetStateChanges();
   }

   static float lowestSupportPoint(GeoBone root) {
      return lowest(root, new Matrix4f(), new Vector3f());
   }

   private static float lowest(GeoBone bone, Matrix4f parent, Vector3f vertex) {
      String name = bone.getName();
      if (!name.equals("Root") && !name.equals("Waist") && !SUPPORT.contains(name)) {
         return Float.POSITIVE_INFINITY;
      } else {
         Matrix4f matrix = (new Matrix4f(parent)).translate(-bone.getPosX() / 16.0F, bone.getPosY() / 16.0F, bone.getPosZ() / 16.0F).translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F).rotateZ(bone.getRotZ()).rotateY(bone.getRotY()).rotateX(bone.getRotX()).scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ()).translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
         float result = Float.POSITIVE_INFINITY;
         if (SUPPORT.contains(name) && !bone.isHidden()) {
            for(GeoCube cube : bone.getCubes()) {
               Vec3 pivot = cube.pivot();
               Vec3 rotation = cube.rotation();
               Matrix4f cubeMatrix = (new Matrix4f(matrix)).translate((float)pivot.x / 16.0F, (float)pivot.y / 16.0F, (float)pivot.z / 16.0F).rotateZ((float)rotation.z).rotateY((float)rotation.y).rotateX((float)rotation.x).translate((float)(-pivot.x) / 16.0F, (float)(-pivot.y) / 16.0F, (float)(-pivot.z) / 16.0F);

               for(GeoQuad quad : cube.quads()) {
                  if (quad != null) {
                     for(GeoVertex point : quad.vertices()) {
                        cubeMatrix.transformPosition(point.position(), vertex);
                        result = Math.min(result, vertex.y);
                     }
                  }
               }
            }
         }

         if (!bone.isHidingChildren()) {
            for(GeoBone child : bone.getChildBones()) {
               result = Math.min(result, lowest(child, matrix, vertex));
            }
         }

         return result;
      }
   }
}
