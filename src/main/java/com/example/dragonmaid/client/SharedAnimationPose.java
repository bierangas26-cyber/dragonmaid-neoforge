package com.example.dragonmaid.client;

import com.eliotlash.mclib.math.Constant;
import com.eliotlash.mclib.math.IValue;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Quaternionf;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.AnimationPoint;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import software.bernie.geckolib.core.state.BoneSnapshot;

final class SharedAnimationPose {
   private static final int CHANNELS = 9;
   private final CoreGeoBone[] bones;
   private final Map<String, Integer> offsets = new HashMap();
   private final float[] bind;
   private final Quaternionf aimedRotation = new Quaternionf();

   SharedAnimationPose(Collection<? extends CoreGeoBone> registered) {
      this.bones = (CoreGeoBone[])registered.toArray((x$0) -> new CoreGeoBone[x$0]);
      this.bind = new float[this.bones.length * 9];

      for(int i = 0; i < this.bones.length; ++i) {
         int o = i * 9;
         this.offsets.put(this.bones[i].getName(), o);
         BoneSnapshot b = this.bones[i].getInitialSnapshot();
         this.bind[o] = b.getRotX();
         this.bind[o + 1] = b.getRotY();
         this.bind[o + 2] = b.getRotZ();
         this.bind[o + 3] = b.getOffsetX();
         this.bind[o + 4] = b.getOffsetY();
         this.bind[o + 5] = b.getOffsetZ();
         this.bind[o + 6] = b.getScaleX();
         this.bind[o + 7] = b.getScaleY();
         this.bind[o + 8] = b.getScaleZ();
      }

   }

   boolean matches(Collection<? extends CoreGeoBone> registered) {
      return registered.size() == this.bones.length && !registered.isEmpty() && registered.iterator().next() == this.bones[0];
   }

   float[] buffer() {
      return (float[])this.bind.clone();
   }

   void reset(float[] pose) {
      System.arraycopy(this.bind, 0, pose, 0, this.bind.length);
   }

   void resetBone(float[] pose, String name) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         System.arraycopy(this.bind, o, pose, o, 9);
      }

   }

   void mixBone(String name, float[] source, float weight, float[] target) {
      Integer offset = (Integer)this.offsets.get(name);
      if (offset != null) {
         for(int i = offset; i < offset + 9; ++i) {
            target[i] += (source[i] - target[i]) * weight;
         }

      }
   }

   void positionScale(String name, float[] layer, float[] target) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         System.arraycopy(layer, o + 3, target, o + 3, 6);
      }

   }

   void eyelids(float[] layer, float weight, float[] target) {
      this.positionScale("sleep_eyelids", layer, target);
      Integer o = (Integer)this.offsets.get("sleep_eyelids");
      if (o != null) {
         int var10001 = o + 7;
         target[var10001] *= Math.max(0.0F, Math.min(1.0F, weight));
      }

   }

   void set(float[] pose, String name, int channel, float value) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         pose[o + channel] = value;
      }

   }

   void add(float[] pose, String name, int channel, float value) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         int var10001 = o + channel;
         pose[var10001] += value;
      }

   }

   void rotateParentX(float[] pose, String bone, float pitch) {
      Integer o = (Integer)this.offsets.get(bone);
      if (o != null && pitch != 0.0F) {
         this.aimedRotation.rotationZYX(pose[o + 2], pose[o + 1], pose[o]).rotateLocalX(pitch);
         writeRotation(this.aimedRotation, pose, o);
      }
   }

   void blendChannel(String name, int channel, float[] source, float weight, float[] target) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         int var10001 = o + channel;
         target[var10001] += (source[o + channel] - target[o + channel]) * weight;
      }

   }

   void capture(float[] pose) {
      for(int i = 0; i < this.bones.length; ++i) {
         int o = i * 9;
         CoreGeoBone b = this.bones[i];
         pose[o] = b.getRotX();
         pose[o + 1] = b.getRotY();
         pose[o + 2] = b.getRotZ();
         pose[o + 3] = b.getPosX();
         pose[o + 4] = b.getPosY();
         pose[o + 5] = b.getPosZ();
         pose[o + 6] = b.getScaleX();
         pose[o + 7] = b.getScaleY();
         pose[o + 8] = b.getScaleZ();
      }

   }

   void apply(float[] pose) {
      for(int i = 0; i < this.bones.length; ++i) {
         int o = i * 9;
         CoreGeoBone b = this.bones[i];
         b.updateRotation(pose[o], pose[o + 1], pose[o + 2]);
         b.updatePosition(pose[o + 3], pose[o + 4], pose[o + 5]);
         b.updateScale(pose[o + 6], pose[o + 7], pose[o + 8]);
         b.resetStateChanges();
      }

   }

   void sample(Animation animation, double time, float[] pose) {
      this.sample(animation, time, pose, true);
   }

   void sampleOnce(Animation animation, double time, float[] pose) {
      this.sample(animation, time, pose, false);
   }

   private void sample(Animation animation, double time, float[] pose, boolean loop) {
      this.reset(pose);
      if (animation != null) {
         double tick = tick(animation, time, loop);

         for(BoneAnimation b : animation.boneAnimations()) {
            Integer o = (Integer)this.offsets.get(b.boneName());
            if (o != null) {
               this.sampleTrack(b, tick, o, pose);
            }
         }

      }
   }

   void sampleBone(Animation animation, double time, String name, float[] pose) {
      Integer o = (Integer)this.offsets.get(name);
      if (o != null) {
         System.arraycopy(this.bind, o, pose, o, 9);
         if (animation != null) {
            double tick = tick(animation, time, true);

            for(BoneAnimation bone : animation.boneAnimations()) {
               if (name.equals(bone.boneName())) {
                  this.sampleTrack(bone, tick, o, pose);
                  return;
               }
            }

         }
      }
   }

   private static double tick(Animation animation, double time, boolean loop) {
      return animation.length() <= 0.0D ? 0.0D : (loop ? (time % animation.length() + animation.length()) % animation.length() : Math.max(0.0D, Math.min(time, animation.length())));
   }

   private void sampleTrack(BoneAnimation bone, double tick, int o, float[] pose) {
      KeyframeStack<Keyframe<IValue>> r = bone.rotationKeyFrames();
      KeyframeStack<Keyframe<IValue>> p = bone.positionKeyFrames();
      KeyframeStack<Keyframe<IValue>> s = bone.scaleKeyFrames();
      pose[o] += value(r.xKeyframes(), tick, true, -1, 0.0F);
      pose[o + 1] += value(r.yKeyframes(), tick, true, -1, 0.0F);
      pose[o + 2] += value(r.zKeyframes(), tick, true, 1, 0.0F);
      pose[o + 3] = value(p.xKeyframes(), tick, false, 1, this.bind[o + 3]);
      pose[o + 4] = value(p.yKeyframes(), tick, false, 1, this.bind[o + 4]);
      pose[o + 5] = value(p.zKeyframes(), tick, false, 1, this.bind[o + 5]);
      pose[o + 6] = value(s.xKeyframes(), tick, false, 1, this.bind[o + 6]);
      pose[o + 7] = value(s.yKeyframes(), tick, false, 1, this.bind[o + 7]);
      pose[o + 8] = value(s.zKeyframes(), tick, false, 1, this.bind[o + 8]);
   }

   void rotations(Animation animation, float[] layer, float weight, boolean additive, float[] target) {
      if (animation != null && !(weight <= 0.0F)) {
         for(BoneAnimation bone : animation.boneAnimations()) {
            Integer o = (Integer)this.offsets.get(bone.boneName());
            if (o != null) {
               KeyframeStack<Keyframe<IValue>> keys = bone.rotationKeyFrames();
               if (!keys.xKeyframes().isEmpty()) {
                  this.rotation(o, layer, weight, additive, target);
               }

               if (!keys.yKeyframes().isEmpty()) {
                  this.rotation(o + 1, layer, weight, additive, target);
               }

               if (!keys.zKeyframes().isEmpty()) {
                  this.rotation(o + 2, layer, weight, additive, target);
               }
            }
         }

      }
   }

   void addRotationFrom(String sourceBone, String targetBone, float[] layer, float weight, float[] target) {
      Integer from = (Integer)this.offsets.get(sourceBone);
      Integer to = (Integer)this.offsets.get(targetBone);
      if (from != null && to != null) {
         for(int axis = 0; axis < 3; ++axis) {
            int var10001 = to + axis;
            target[var10001] += (layer[from + axis] - this.bind[from + axis]) * weight;
         }

      }
   }

   private void rotation(int offset, float[] layer, float weight, boolean additive, float[] target) {
      target[offset] += (layer[offset] - (additive ? this.bind[offset] : target[offset])) * weight;
   }

   private static float value(List<Keyframe<IValue>> keys, double tick, boolean rotation, int sign, float fallback) {
      if (keys.isEmpty()) {
         return fallback;
      } else {
         double start = 0.0D;

         for(Keyframe<IValue> key : keys) {
            double end = start + key.length();
            if (end > tick) {
               double from = numeric(key.startValue(), rotation, sign);
               double to = numeric(key.endValue(), rotation, sign);
               return (float)EasingType.lerpWithOverride(new AnimationPoint(key, tick - start, key.length(), from, to), (EasingType)null);
            }

            start = end;
         }

         return (float)numeric(((Keyframe)keys.get(keys.size() - 1)).endValue(), rotation, sign);
      }
   }

   private static double numeric(IValue value, boolean rotation, int sign) {
      return rotation && !(value instanceof Constant) ? Math.toRadians(value.get()) * (double)sign : value.get();
   }

   static void mix(float[] from, float[] to, float weight, float[] output) {
      float t = Math.max(0.0F, Math.min(1.0F, weight));

      for(int i = 0; i < output.length; ++i) {
         float delta = to[i] - from[i];
         if (i % 9 < 3) {
            float circle = ((float)Math.PI * 2F);
            delta %= circle;
            if ((double)delta > Math.PI) {
               delta -= circle;
            }

            if ((double)delta < -Math.PI) {
               delta += circle;
            }
         }

         output[i] = from[i] + delta * t;
      }

   }

   static void mixLife(float[] from, float[] target, float weight) {
      Quaternionf a = new Quaternionf();
      Quaternionf b = new Quaternionf();

      for(int o = 0; o < target.length; o += 9) {
         a.rotationZYX(from[o + 2], from[o + 1], from[o]);
         b.rotationZYX(target[o + 2], target[o + 1], target[o]);
         a.slerp(b, weight).normalize();
         writeRotation(a, target, o);

         for(int i = o + 3; i < o + 9; ++i) {
            target[i] = from[i] + (target[i] - from[i]) * weight;
         }
      }

   }

   static Quaternionf vanillaRotation(BoneAnimation bone, double tick, Quaternionf target) {
      KeyframeStack<Keyframe<IValue>> keys = bone.rotationKeyFrames();
      return target.rotationZYX(value(keys.zKeyframes(), tick, true, 1, 0.0F), -value(keys.yKeyframes(), tick, true, -1, 0.0F), -value(keys.xKeyframes(), tick, true, -1, 0.0F));
   }

   static void writeRotation(Quaternionf rotation, float[] target, int o) {
      double x = (double)rotation.x;
      double y = (double)rotation.y;
      double z = (double)rotation.z;
      double w = (double)rotation.w;
      double sinPitch = Math.max(-1.0D, Math.min(1.0D, 2.0D * (w * y - z * x)));
      if (Math.abs(sinPitch) > 0.999999D) {
         target[o] = 0.0F;
         target[o + 1] = (float)Math.copySign((Math.PI / 2D), sinPitch);
         target[o + 2] = (float)Math.atan2(2.0D * (w * z - x * y), 1.0D - 2.0D * (x * x + z * z));
      } else {
         target[o] = (float)Math.atan2(2.0D * (w * x + y * z), 1.0D - 2.0D * (x * x + y * y));
         target[o + 1] = (float)Math.asin(sinPitch);
         target[o + 2] = (float)Math.atan2(2.0D * (w * z + x * y), 1.0D - 2.0D * (y * y + z * z));
      }

   }

   static final class Transition {
      private final float[] previous;
      private final float[] source;
      private double lastTime = Double.NaN;
      private double start;
      private int mode;
      private int generation;
      private boolean quaternionBlend;

      Transition(int size) {
         this.previous = new float[size];
         this.source = new float[size];
      }

      int mode() {
         return this.mode;
      }

      void apply(float[] target, int nextMode, double time, int nextGeneration) {
         this.apply(target, nextMode, time, nextGeneration, false);
      }

      void apply(float[] target, int nextMode, double time, int nextGeneration, boolean quaternionLife) {
         this.apply(target, nextMode, time, nextGeneration, quaternionLife, 0.0D);
      }

      void apply(float[] target, int nextMode, double time, int nextGeneration, boolean quaternionLife, double actionAge) {
         if (Double.isFinite(this.lastTime) && !(time < this.lastTime) && !(time - this.lastTime > 5.0D) && this.generation == nextGeneration) {
            if (this.mode != nextMode) {
               System.arraycopy(this.previous, 0, this.source, 0, target.length);
               this.quaternionBlend = quaternionLife && (this.mode < 0 || nextMode < 0);
               this.mode = nextMode;
               this.start = time - Math.max(0.0D, actionAge);
            }

            float t = (float)Math.min(1.0D, Math.max(0.0D, (time - this.start) / 4.0D));
            if (t < 1.0F) {
               float weight = t * t * (3.0F - 2.0F * t);
               if (this.quaternionBlend) {
                  SharedAnimationPose.mixLife(this.source, target, weight);
               } else {
                  SharedAnimationPose.mix(this.source, target, weight, target);
               }
            }
         } else {
            this.mode = nextMode;
            this.generation = nextGeneration;
            this.start = time - 4.0D;
         }

         System.arraycopy(target, 0, this.previous, 0, target.length);
         this.lastTime = time;
      }
   }
}
