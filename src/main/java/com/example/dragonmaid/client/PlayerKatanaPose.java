package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.BoneAnimation;
import software.bernie.geckolib.loading.object.BakedAnimations;

public final class PlayerKatanaPose {
   private static final float WINDUP_TICKS = 7.0F;
   private static final float DRAW_BLEND_TICKS = 3.0F;
   private static final float RECOVERY_BLEND_TICKS = 6.0F;
   static final ResourceLocation DRAGON_KATANA = new ResourceLocation("dragonmaid", "animations/combat/lightning/dragon_katana.animation.json");
   private static final Map<AbstractClientPlayer, PlayerKatanaPose.Draw> DRAWS = new WeakHashMap();
   private static BakedAnimations source;
   private static PlayerKatanaPose.DrawClip release;
   private static PlayerKatanaPose.DrawClip recover;

   private PlayerKatanaPose() {
   }

   public static void startDraw(int entityId, UUID uuid) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         Entity var4 = level.getEntity(entityId);
         if (var4 instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer)var4;
            if (player.getUUID().equals(uuid) && SpecialWeapons.isKatana(player.getMainHandItem())) {
               DRAWS.put(player, new PlayerKatanaPose.Draw(player.tickCount, player.getMainHandItem().getItem(), player.getInventory().selected));
            }
         }
      }

   }

   public static void apply(PlayerModel<?> model, AbstractClientPlayer player, float ageInTicks, float headPitch) {
      PlayerKatanaGrip.clear();
      ItemStack stack = player.getMainHandItem();
      if (player.isAlive() && !player.isSpectator() && SpecialWeapons.isKatana(stack)) {
         boolean charging = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND && SpecialWeapons.isKatana(player.getUseItem());
         boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
         float mirror = rightHanded ? 1.0F : -1.0F;
         ModelPart mainArm = rightHanded ? model.rightArm : model.leftArm;
         ModelPart supportArm = rightHanded ? model.leftArm : model.rightArm;
         PlayerKatanaPose.Draw draw = (PlayerKatanaPose.Draw)DRAWS.get(player);
         if (draw != null) {
            float elapsed = Math.max(0.0F, ageInTicks - (float)draw.startTick);
            if (stack.is(draw.item) && player.getInventory().selected == draw.slot && (!charging || !(elapsed >= 18.0F)) && draw(model, player, mainArm, supportArm, mirror, elapsed, headPitch)) {
               copyOverlays(model);
               return;
            }

            DRAWS.remove(player);
         }

         if (!charging) {
            PlayerKatanaGrip.hold(model, player, mainArm, supportArm);
            copyOverlays(model);
         } else {
            float ticks = (float)player.getTicksUsingItem() + Mth.clamp(ageInTicks - (float)player.tickCount, 0.0F, 1.0F);
            float weight = ease(ticks / 7.0F);
            ready(model, mirror, weight);
            PlayerKatanaGrip.charge(model, player, mainArm, supportArm, weight);
            copyOverlays(model);
         }
      } else {
         DRAWS.remove(player);
      }
   }

   private static boolean draw(PlayerModel<?> model, AbstractClientPlayer player, ModelPart mainArm, ModelPart supportArm, float mirror, float elapsed, float headPitch) {
      BakedAnimations animations = (BakedAnimations)GeckoLibCache.getBakedAnimations().get(DRAGON_KATANA);
      if (source != animations) {
         source = animations;
         release = PlayerKatanaPose.DrawClip.from(animations, "katana_release");
         recover = PlayerKatanaPose.DrawClip.from(animations, "katana_recover");
      }

      if (release == null) {
         return false;
      } else {
         double cutEnd = release.length;
         double finish = cutEnd + (recover == null ? 0.0D : recover.length);
         if ((double)elapsed >= finish) {
            return false;
         } else {
            if (elapsed < 3.0F) {
               ready(model, mirror, 1.0F);
            }

            float weight = ease(elapsed / 3.0F) * ease((float)(finish - (double)elapsed) / 6.0F);
            float aim = aimPitch(headPitch);
            if ((double)elapsed < cutEnd) {
               release.apply(model, mainArm, supportArm, mirror, (double)elapsed, weight, aim);
            } else {
               recover.apply(model, mainArm, supportArm, mirror, (double)elapsed - cutEnd, weight, aim);
            }

            PlayerKatanaGrip.draw(model, player, mainArm, supportArm, elapsed, (float)cutEnd, (float)finish, aim);
            return true;
         }
      }
   }

   private static void ready(PlayerModel<?> model, float mirror, float weight) {
      model.body.yRot -= mirror * 0.5F * weight;
   }

   private static float aimPitch(float degrees) {
      return Mth.clamp(degrees * ((float)Math.PI / 180F), -0.9F, 0.9F);
   }

   static float ease(float time) {
      float t = Mth.clamp(time, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static void copyOverlays(PlayerModel<?> model) {
      model.rightSleeve.copyFrom(model.rightArm);
      model.leftSleeve.copyFrom(model.leftArm);
      model.jacket.copyFrom(model.body);
   }

   private static record ArmTrack(BoneAnimation upper, BoneAnimation lower, BoneAnimation hand) {
   }

   private static record Draw(int startTick, Item item, int slot) {
   }

   private static final class DrawClip {
      private final BoneAnimation root;
      private final BoneAnimation waist;
      private final BoneAnimation body;
      private final PlayerKatanaPose.ArmTrack right;
      private final PlayerKatanaPose.ArmTrack left;
      private final double length;
      private final Quaternionf torso = new Quaternionf();
      private final Quaternionf sample = new Quaternionf();
      private final Quaternionf blended = new Quaternionf();
      private final Quaternionf arm = new Quaternionf();
      private final Vector3f hand = new Vector3f();
      private final Vector3f forearm = new Vector3f();
      private final float[] angles = new float[3];

      private DrawClip(Animation clip, Map<String, BoneAnimation> bones) {
         this.length = clip.length();
         this.root = (BoneAnimation)bones.get("Root");
         this.waist = (BoneAnimation)bones.get("Waist");
         this.body = (BoneAnimation)bones.get("Body");
         this.right = new PlayerKatanaPose.ArmTrack((BoneAnimation)bones.get("Right Arm"), (BoneAnimation)bones.get("arm_lower_right"), (BoneAnimation)bones.get("hand_right"));
         this.left = new PlayerKatanaPose.ArmTrack((BoneAnimation)bones.get("Left Arm"), (BoneAnimation)bones.get("arm_lower_left"), (BoneAnimation)bones.get("hand_left"));
      }

      static PlayerKatanaPose.DrawClip from(BakedAnimations animations, String clipName) {
         if (animations == null) {
            return null;
         } else {
            Animation clip = animations.getAnimation("animation.dragon_special." + clipName);
            if (clip != null && !(clip.length() <= 0.0D)) {
               HashMap<String, BoneAnimation> bones = new HashMap();

               for(BoneAnimation bone : clip.boneAnimations()) {
                  bones.put(bone.boneName(), bone);
               }

               return new PlayerKatanaPose.DrawClip(clip, bones);
            } else {
               return null;
            }
         }
      }

      void apply(PlayerModel<?> model, ModelPart mainArm, ModelPart supportArm, float mirror, double ticks, float weight, float aim) {
         this.torso.set(this.rotation(this.root, ticks)).mul(this.rotation(this.waist, ticks));
         this.arm.set(this.torso).mul(this.rotation(this.body, ticks));
         this.blendRotation(model.body, this.arm, mirror, weight);
         model.body.xRot = this.angles[0];
         model.body.yRot = this.angles[1];
         this.applyArm(mainArm, this.right, mirror, ticks, weight, aim);
         this.applyArm(supportArm, this.left, mirror, ticks, weight, aim * 0.3F);
      }

      private void applyArm(ModelPart part, PlayerKatanaPose.ArmTrack track, float mirror, double ticks, float weight, float aim) {
         this.arm.set(this.torso).mul(this.rotation(track.upper, ticks));
         this.arm.transform(this.hand.set(0.0F, 4.0F, 0.0F));
         this.arm.mul(this.rotation(track.lower, ticks)).transform(this.forearm.set(0.0F, 6.0F, 0.0F));
         this.arm.mul(this.rotation(track.hand, ticks));
         this.hand.add(this.forearm);
         this.arm.transform(this.forearm.set(0.0F, 1.0F, 0.0F));
         this.sample.rotationTo(this.forearm, this.hand).mul(this.arm).rotateLocalX(aim);
         this.blendRotation(part, this.sample, mirror, weight);
         part.xRot = this.angles[0];
         part.yRot = this.angles[1];
         part.zRot = this.angles[2];
      }

      private Quaternionf rotation(BoneAnimation track, double ticks) {
         return track == null ? this.sample.identity() : SharedAnimationPose.vanillaRotation(track, ticks, this.sample);
      }

      private void blendRotation(ModelPart part, Quaternionf target, float mirror, float weight) {
         target.y *= mirror;
         target.z *= mirror;
         this.blended.rotationZYX(part.zRot, part.yRot, part.xRot).slerp(target, weight);
         SharedAnimationPose.writeRotation(this.blended, this.angles, 0);
      }
   }
}
