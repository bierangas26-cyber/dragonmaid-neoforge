package com.example.dragonmaid.client;

import com.example.dragonmaid.appearance.Appearance;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;
import com.geckolib.cache.animation.BakedAnimations;

final class WardrobeWings {
   private final Map<String, WardrobeWings.Pair> pairs = new HashMap<>();
   private final Set<ContinuousWingMesh> invalid = new HashSet<>();
   private PoseGeometry host;

   WardrobeWings() {
   }

   void clear() {
      this.pairs.clear();
      this.invalid.clear();
      this.host = null;
   }

   WardrobeWings.Pair prepare(Appearance.Variant v, PoseGeometry body, WardrobeWings.Rest rest) {
      if (v != null && v.membrane() != null) {
         if (body != this.host) {
            this.clear();
            this.host = body;
         }

         ContinuousWingMesh profile = ContinuousWingResources.INSTANCE.get(Identifier.parse(v.membrane()));
         if (profile != null && !this.invalid.contains(profile) && profile.model.toString().equals(v.model())) {
            PoseGeometry source = (PoseGeometry)PoseGeometry.model(profile.model);
            if (source == null) {
               return null;
            } else {
               WardrobeWings.Pair pair = this.pairs.get(v.membrane());
               if (pair == null || pair.profile != profile || pair.source != source) {
                  try {
                     pair = new WardrobeWings.Pair(body, source, profile, v);
                     this.pairs.put(v.membrane(), pair);
                  } catch (IllegalArgumentException var8) {
                     this.invalid.add(profile);
                     LoggerFactory.getLogger("DragonMaidWings").warn("Cannot fit {}: {}", v.model(), var8.getMessage());
                     return null;
                  }
               }

               pair.pose(rest);
               return pair.bound.update() ? pair : null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static final class Pair {
      final PoseBone root;
      final ContinuousWingMesh.Bound bound;
      final ContinuousWingMesh profile;
      final PoseGeometry source;
      private final List<PoseBone> bones = new ArrayList<>();
      private final PoseBone[] drivers;
      private final SharedAnimationPose rig;
      private final float[] frame;
      private final MotionClip enter;
      private final MotionClip hold;
      private final MotionClip exit;
      private final MotionClip settle;
      private final MotionClip sleep;
      private final MotionClip lift;

      Pair(PoseGeometry host, PoseGeometry source, ContinuousWingMesh profile, Appearance.Variant v) {
         this.profile = profile;
         this.source = source;
         this.root = this.copy((PoseBone)source.topLevelBones().get(0), null);
         this.bound = profile.bind(new PoseGeometry(List.of(this.root), source.properties()));
         this.rig = new SharedAnimationPose(this.bones);
         this.frame = this.rig.buffer();
         this.drivers = new PoseBone[this.bones.size()];

         for (int i = 0; i < this.bones.size(); i++) {
            String name = this.bones.get(i).getName();
            this.drivers[i] = (PoseBone)host.getBone(name).orElse(null);
            ContinuousWingMesh.require(this.drivers[i] != null || name.startsWith("wing_distal_"), "host bone " + name);
         }

         BakedAnimations clips = (BakedAnimations)MotionClip.set(Identifier.parse(v.rest()));
         ContinuousWingMesh.require(clips != null, "rest animation file");
         String prefix = v.prefix() + "_";
         this.enter = MotionClip.find(clips, prefix + "enter");
         this.hold = MotionClip.find(clips, prefix + "hold");
         this.exit = MotionClip.find(clips, prefix + "exit");
         boolean regular = v.sleep().equals("regular");
         String lying = prefix + v.sleep() + "_";
         this.settle = regular ? null : MotionClip.find(clips, lying + "settle");
         this.sleep = regular ? this.hold : MotionClip.find(clips, lying + "hold");
         this.lift = regular ? null : MotionClip.find(clips, lying + "lift");
         ContinuousWingMesh.require(
            this.enter != null && this.hold != null && this.exit != null && this.sleep != null && (regular || this.settle != null && this.lift != null),
            "rest animation clips"
         );
      }

      private PoseBone copy(PoseBone from, PoseBone parent) {
         PoseBone b = new PoseBone(parent, from.getName());
         b.setPivotX(from.getPivotX());
         b.setPivotY(from.getPivotY());
         b.setPivotZ(from.getPivotZ());
         b.updateRotation(from.getRotX(), from.getRotY(), from.getRotZ());
         b.updatePosition(from.getPosX(), from.getPosY(), from.getPosZ());
         b.updateScale(from.getScaleX(), from.getScaleY(), from.getScaleZ());
         b.getCubes().addAll(from.getCubes());
         b.saveInitialSnapshot();
         this.bones.add(b);

         for (PoseBone child : from.getChildBones()) {
            b.getChildBones().add(this.copy(child, b));
         }

         return b;
      }

      private void sequence(WardrobeWings.Rest rest, MotionClip first, MotionClip second) {
         if (first == null) {
            first = second;
            second = null;
         }

         if (first == null) {
            this.rig.sample(this.hold, rest.tick(), this.frame);
         } else {
            double time = rest.tick() / Math.max(1.0, rest.length()) * (first.length() + (second == null ? 0.0 : second.length()));
            if (second != null && time >= first.length()) {
               this.rig.sampleOnce(second, time - first.length(), this.frame);
            } else {
               this.rig.sampleOnce(first, time, this.frame);
            }
         }
      }

      void pose(WardrobeWings.Rest rest) {
         if (rest != null) {
            String i = rest.phase();
            switch (i) {
               case "sit_enter":
                  this.sequence(rest, this.enter, null);
                  break;
               case "sit_exit":
                  this.sequence(rest, this.exit, null);
                  break;
               case "sit_sleep_enter":
                  this.sequence(rest, this.settle, null);
                  break;
               case "sleep_sit_exit":
                  this.sequence(rest, this.lift, null);
                  break;
               case "sleep_enter":
                  this.sequence(rest, this.enter, this.settle);
                  break;
               case "sleep_exit":
                  this.sequence(rest, this.lift, this.exit);
                  break;
               case "sleep":
                  this.rig.sample(this.sleep, rest.tick(), this.frame);
                  break;
               default:
                  this.rig.sample(this.hold, rest.tick(), this.frame);
            }

            this.rig.apply(this.frame);
         }

         for (int i = 0; i < this.bones.size(); i++) {
            PoseBone from = this.drivers[i];
            PoseBone to = this.bones.get(i);
            if (rest == null || !to.getName().startsWith("wing_")) {
               if (from == null) {
                  PoseBone.BindPose bind = to.getInitialSnapshot();
                  to.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
                  to.updatePosition(bind.getOffsetX(), bind.getOffsetY(), bind.getOffsetZ());
                  to.updateScale(bind.getScaleX(), bind.getScaleY(), bind.getScaleZ());
               } else {
                  PoseBone.BindPose a = from.getInitialSnapshot();
                  PoseBone.BindPose b = to.getInitialSnapshot();
                  to.updateRotation(
                     b.getRotX() + from.getRotX() - a.getRotX(), b.getRotY() + from.getRotY() - a.getRotY(), b.getRotZ() + from.getRotZ() - a.getRotZ()
                  );
                  to.updatePosition(from.getPosX(), from.getPosY(), from.getPosZ());
                  to.updateScale(from.getScaleX(), from.getScaleY(), from.getScaleZ());
               }
            }
         }
      }
   }

   static record Rest(String phase, double tick, double length) {
      static WardrobeWings.Rest of(MotionClip clip, double tick) {
         String name = clip.name();
         return new WardrobeWings.Rest(name.substring(name.lastIndexOf(46) + 1), tick, clip.length());
      }
   }
}
