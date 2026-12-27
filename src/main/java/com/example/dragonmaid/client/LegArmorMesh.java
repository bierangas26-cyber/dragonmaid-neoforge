package com.example.dragonmaid.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.LivingEntity;

final class LegArmorMesh {
   private LegArmorMesh() {
   }

   static int textureLayer(String bone) {
      return !bone.equals("Right Leg") && !bone.equals("Left Leg") ? 1 : 2;
   }

   static Map<String, ArticulatedArmorMesh> vanilla() {
      ModelPart root = LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.6F), 0.0F), 64, 32).bakeRoot();
      HumanoidModel<LivingEntity> model = new HumanoidModel(root);
      return pieces(model, model);
   }

   static Map<String, ArticulatedArmorMesh> pieces(HumanoidModel<?> leggings, HumanoidModel<?> boots) {
      HashMap<String, ArticulatedArmorMesh> result = new HashMap();

      for(String side : new String[]{"right", "left"}) {
         boolean right = side.equals("right");
         List<ArticulatedArmorMesh.Vertex> upper = ArticulatedArmorMesh.capture(right ? leggings.rightLeg : leggings.leftLeg);
         List<ArticulatedArmorMesh.Vertex> lower = ArticulatedArmorMesh.capture(right ? boots.rightLeg : boots.leftLeg);
         result.put(right ? "Right Leg" : "Left Leg", ArticulatedArmorMesh.slice(upper, -100.0F, 6.0F, 0.0F));
         result.put("leg_lower_" + side, ArticulatedArmorMesh.slice(lower, 6.0F, 10.0F, 6.0F));
         result.put("foot_" + side, ArticulatedArmorMesh.slice(lower, 10.0F, 100.0F, 10.0F));
      }

      return result;
   }
}
