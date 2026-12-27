package com.example.dragonmaid.client;

final class SwimPose {
   private SwimPose() {
   }

   static void root(SharedAnimationPose rig, float[] pose, float pitchDegrees) {
      float angle = (float)Math.toRadians((double)(-90.0F - Math.max(-90.0F, Math.min(90.0F, pitchDegrees))));
      rig.set(pose, "Root", 0, angle);
      rig.set(pose, "Root", 4, (float)(-Math.cos((double)angle) - 0.3D * Math.sin((double)angle)) * 16.0F);
      rig.set(pose, "Root", 5, (float)(-Math.sin((double)angle) + 0.3D * Math.cos((double)angle)) * 16.0F);
   }
}
