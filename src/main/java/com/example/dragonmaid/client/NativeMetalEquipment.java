package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;

final class NativeMetalEquipment {
   private final Map<String, ArticulatedArmorMesh> pieces = new HashMap();

   NativeMetalEquipment(NativeMetalArmor material) {
      HumanoidModel<EntityDragonBase> inner = material.model(true);
      HumanoidModel<EntityDragonBase> outer = material.model(false);
      ArrayList<ArticulatedArmorMesh.Vertex> head = new ArrayList(ArticulatedArmorMesh.capture(inner.head));
      head.addAll(ArticulatedArmorMesh.capture(inner.hat));
      this.pieces.put("Head", ArticulatedArmorMesh.slice(head, -100.0F, 100.0F, 0.0F));
      this.pieces.put("Body", ArticulatedArmorMesh.slice(ArticulatedArmorMesh.capture(outer.body), -100.0F, 100.0F, 0.0F));

      for(String side : new String[]{"right", "left"}) {
         boolean right = side.equals("right");
         List<ArticulatedArmorMesh.Vertex> arm = ArticulatedArmorMesh.capture(right ? outer.rightArm : outer.leftArm);
         this.pieces.put(right ? "Right Arm" : "Left Arm", ArticulatedArmorMesh.slice(arm, -100.0F, 4.0F, 0.0F));
         this.pieces.put("arm_lower_" + side, ArticulatedArmorMesh.slice(arm, 4.0F, 8.0F, 4.0F));
         this.pieces.put("hand_" + side, ArticulatedArmorMesh.slice(arm, 8.0F, 100.0F, 8.0F));
      }

      this.pieces.putAll(LegArmorMesh.pieces(inner, outer));
   }

   void render(String bone, PoseStack pose, VertexConsumer buffer, int light) {
      ArticulatedArmorMesh mesh = (ArticulatedArmorMesh)this.pieces.get(bone);
      if (mesh != null) {
         pose.pushPose();
         boolean upper = bone.equals("Right Arm") || bone.equals("Left Arm");
         boolean lower = bone.startsWith("arm_lower_") || bone.startsWith("hand_");
         if (upper || lower) {
            boolean right = bone.equals("Right Arm") || bone.endsWith("right");
            pose.translate((double)(right ? 1 : -1) * (upper ? 0.25D : 0.75D) / 16.0D, 0.0D, 0.0D);
            pose.scale(0.75F, 1.0F, 1.0F);
         }

         mesh.render(pose, buffer, light);
         pose.popPose();
      }
   }
}
