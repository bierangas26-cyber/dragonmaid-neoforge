package com.example.dragonmaid.client;

import com.example.dragonmaid.appearance.Appearance;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.loading.object.BakedAnimations;

final class WardrobeWings {
   private final Map<String, WardrobeWings.Pair> pairs = new HashMap<>();
   private final Set<ContinuousWingMesh> invalid = new HashSet<>();
   private BakedGeoModel host;

   WardrobeWings() {
   }

   void clear() {
      this.pairs.clear();
      this.invalid.clear();
      this.host = null;
   }

   WardrobeWings.Pair prepare(Appearance.Variant v, BakedGeoModel body, WardrobeWings.Rest rest) {
      if (v != null && v.membrane() != null) {
         if (body != this.host) {
            this.clear();
            this.host = body;
         }

         ContinuousWingMesh profile = ContinuousWingResources.INSTANCE.get(ResourceLocation.parse(v.membrane()));
         if (profile != null && !this.invalid.contains(profile) && profile.model.toString().equals(v.model())) {
            BakedGeoModel source = (BakedGeoModel)GeckoLibCache.getBakedModels().get(profile.model);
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
      final GeoBone root;
      final ContinuousWingMesh.Bound bound;
      final ContinuousWingMesh profile;
      final BakedGeoModel source;
      private final List<GeoBone> bones = new ArrayList<>();
      private final GeoBone[] drivers;
      private final SharedAnimationPose rig;
      private final float[] frame;
      private final Animation enter;
      private final Animation hold;
      private final Animation exit;
      private final Animation settle;
      private final Animation sleep;
      private final Animation lift;

      Pair(BakedGeoModel host, BakedGeoModel source, ContinuousWingMesh profile, Appearance.Variant v) {
         this.profile = profile;
         this.source = source;
         this.root = this.copy((GeoBone)source.topLevelBones().get(0), null);
         this.bound = profile.bind(new BakedGeoModel(List.of(this.root), source.properties()));
         this.rig = new SharedAnimationPose(this.bones);
         this.frame = this.rig.buffer();
         this.drivers = new GeoBone[this.bones.size()];

         for (int i = 0; i < this.bones.size(); i++) {
            String name = this.bones.get(i).getName();
            this.drivers[i] = (GeoBone)host.getBone(name).orElse(null);
            ContinuousWingMesh.require(this.drivers[i] != null || name.startsWith("wing_distal_"), "host bone " + name);
         }

         BakedAnimations clips = (BakedAnimations)GeckoLibCache.getBakedAnimations().get(ResourceLocation.parse(v.rest()));
         ContinuousWingMesh.require(clips != null, "rest animation file");
         String prefix = v.prefix() + "_";
         this.enter = clips.getAnimation(prefix + "enter");
         this.hold = clips.getAnimation(prefix + "hold");
         this.exit = clips.getAnimation(prefix + "exit");
         boolean regular = v.sleep().equals("regular");
         String lying = prefix + v.sleep() + "_";
         this.settle = regular ? null : clips.getAnimation(lying + "settle");
         this.sleep = regular ? this.hold : clips.getAnimation(lying + "hold");
         this.lift = regular ? null : clips.getAnimation(lying + "lift");
         ContinuousWingMesh.require(
            this.enter != null && this.hold != null && this.exit != null && this.sleep != null && (regular || this.settle != null && this.lift != null),
            "rest animation clips"
         );
      }

      private GeoBone copy(GeoBone from, GeoBone parent) {
         GeoBone b = new GeoBone(parent, from.getName(), from.getMirror(), from.getInflate(), from.shouldNeverRender(), from.getReset());
         b.setPivotX(from.getPivotX());
         b.setPivotY(from.getPivotY());
         b.setPivotZ(from.getPivotZ());
         b.updateRotation(from.getRotX(), from.getRotY(), from.getRotZ());
         b.updatePosition(from.getPosX(), from.getPosY(), from.getPosZ());
         b.updateScale(from.getScaleX(), from.getScaleY(), from.getScaleZ());
         b.getCubes().addAll(from.getCubes());
         b.saveInitialSnapshot();
         this.bones.add(b);

         for (GeoBone child : from.getChildBones()) {
            b.getChildBones().add(this.copy(child, b));
         }

         return b;
      }

      private void sequence(WardrobeWings.Rest rest, Animation first, Animation second) {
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
            GeoBone from = this.drivers[i];
            GeoBone to = this.bones.get(i);
            if (rest == null || !to.getName().startsWith("wing_")) {
               if (from == null) {
                  BoneSnapshot bind = to.getInitialSnapshot();
                  to.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
                  to.updatePosition(bind.getOffsetX(), bind.getOffsetY(), bind.getOffsetZ());
                  to.updateScale(bind.getScaleX(), bind.getScaleY(), bind.getScaleZ());
               } else {
                  BoneSnapshot a = from.getInitialSnapshot();
                  BoneSnapshot b = to.getInitialSnapshot();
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
      static WardrobeWings.Rest of(Animation clip, double tick) {
         String name = clip.name();
         return new WardrobeWings.Rest(name.substring(name.lastIndexOf(46) + 1), tick, clip.length());
      }
   }
}
