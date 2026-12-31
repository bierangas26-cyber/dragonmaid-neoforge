package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.DragonsteelBladeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PlayerKatanaGrip {
   private static final float SHEATH_TILT = 23.0F;
   private static final float HAND_HEIGHT = 0.65625F;
   private static final float SUPPORT_GRIP_SPACING = 0.1625F;
   private static final float GRIP_TO_MOUTH = 0.15F;
   private static final float READY_SHOULDER_ADVANCE = 3.0F;
   private static final float SHEATH_INSERTION = 0.0078125F;
   private static final float DRAGONSTEEL_SHEATH_INSERTION = 0.021875F;
   private static final float SHEATHED_WIDTH = 0.72F;
   private static final float SHEATHED_THICKNESS = 0.3F;
   private static final float SHEATHED_LENGTH = 0.8F;
   private static final float DRAGONSTEEL_GRIP_TO_MOUTH = 6.25F * Mth.SQRT_OF_TWO / 32.0F * 1.0625F;
   private static final Quaternionf KATANA_EDGE_FLIP = new Quaternionf().rotationAxis((float) Math.PI, Mth.SQRT_OF_TWO / 2.0F, Mth.SQRT_OF_TWO / 2.0F, 0.0F);
   private static final SwordTransforms SWORD_TRANSFORMS = new SwordTransforms();
   private static final PoseStack MODEL_SPACE = new PoseStack();
   private static final float[] ARM_ROTATION = new float[3];
   private static UUID wearer;
   private static PlayerModel wearerModel;
   private static PlayerKatanaGrip.Blade blade;
   private static float sheathTilt;

   private PlayerKatanaGrip() {
   }

   static void clear() {
      wearer = null;
      wearerModel = null;
      blade = null;
   }

   static float sheathTilt(PlayerModel model, AbstractClientPlayer player) {
      return wearerModel == model && player.getUUID().equals(wearer) ? sheathTilt : 0.0F;
   }

   static void hold(PlayerModel model, AbstractClientPlayer player, AvatarRenderState state, ModelPart main, ModelPart support) {
      use(model, player, restingGrip(model, player, state, main, support, 1.0F), 0.0F);
   }

   static void charge(PlayerModel model, AbstractClientPlayer player, AvatarRenderState state, ModelPart main, ModelPart support, float weight) {
      float tilt = 23.0F * weight;
      PlayerKatanaGrip.Mount mount = mount(model, player, tilt);
      PlayerKatanaGrip.Blade sheathed = mount.blade(0.0F);
      PlayerKatanaGrip.Blade grip = weight < 1.0F ? restingGrip(model, player, state, main, support, 1.0F - weight).blend(sheathed, weight) : sheathed;
      reachSheath(main, support, sheathed.grip, mount.mouth, weight);
      use(model, player, grip, tilt);
   }

   static void draw(PlayerModel model, AbstractClientPlayer player, AvatarRenderState state, ModelPart main, ModelPart support, float tick, float cutEnd, float finish, float pitch) {
      float leavingSheath = PlayerKatanaPose.ease((tick - 2.5F) / 5.0F);
      float tilt = 23.0F * (1.0F - leavingSheath);
      PlayerKatanaGrip.Mount mount = mount(model, player, tilt);
      PlayerKatanaGrip.Blade withdrawn = mount.blade(0.18F * PlayerKatanaPose.ease(tick / 3.5F));
      float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
      float sweep = PlayerKatanaPose.ease((tick - 3.5F) / 6.0F);
      float angle = Mth.lerp(sweep, 0.35F, 2.7F);
      Vector3f tip = new Vector3f(side * Mth.cos(angle), -0.1F, -Mth.sin(angle)).rotateX(pitch);
      Vector3f edge = new Vector3f(-side * Mth.sin(angle), 0.0F, -Mth.cos(angle)).rotateX(pitch);
      PlayerKatanaGrip.Blade cutting = new PlayerKatanaGrip.Blade(palm(main), orientation(tip, edge), 1.0F, 0.0F);
      PlayerKatanaGrip.Blade grip = leavingSheath < 1.0F ? withdrawn.blend(cutting, leavingSheath) : cutting;
      if (leavingSheath < 1.0F) {
         reachSheath(main, support, grip.grip, mount.mouth, 1.0F - leavingSheath);
      }

      if (tick >= cutEnd) {
         float settle = PlayerKatanaPose.ease((tick - cutEnd) / (finish - cutEnd));
         grip = grip.blend(restingGrip(model, player, state, main, support, settle), settle);
      }

      use(model, player, grip, tilt);
   }

   private static void use(PlayerModel model, AbstractClientPlayer player, PlayerKatanaGrip.Blade grip, float tilt) {
      wearer = player.getUUID();
      wearerModel = model;
      blade = grip;
      sheathTilt = tilt;
   }

   private static PlayerKatanaGrip.Mount mount(PlayerModel model, AbstractClientPlayer player, float tilt) {
      MODEL_SPACE.setIdentity();
      KatanaSheathLayer.mountOnPlayer(MODEL_SPACE, model, player.getMainArm() == HumanoidArm.LEFT, tilt);
      Matrix4f matrix = MODEL_SPACE.last().pose();
      boolean dragonsteel = player.getMainHandItem().getItem() instanceof DragonsteelBladeItem;
      return new PlayerKatanaGrip.Mount(
         matrix.getTranslation(new Vector3f()),
         matrix.transformDirection(new Vector3f(0.0F, -1.0F, 0.0F)).normalize(),
         matrix.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize(),
         dragonsteel ? DRAGONSTEEL_GRIP_TO_MOUTH - 0.021875F : 0.112187505F,
         dragonsteel ? 1.0F : 0.8F
      );
   }

   private static PlayerKatanaGrip.Blade restingGrip(PlayerModel model, AbstractClientPlayer player, AvatarRenderState state, ModelPart main, ModelPart support, float weight) {
      HumanoidArm arm = player.getMainArm();
      Quaternionf rotation = vanillaSwordRotation(model, state, arm);
      if (!(state.attackTime > 0.0F) && player.getOffhandItem().isEmpty()) {
         Vector3f supportOffset = lowerGripOffset(rotation);
         Vector3f shoulder = new Vector3f(main.x / 16.0F, main.y / 16.0F, main.z / 16.0F);
         Vector3f span = new Vector3f(support.x / 16.0F, support.y / 16.0F, support.z / 16.0F).sub(supportOffset).sub(shoulder);
         float halfSpan = span.length() / 2.0F;
         Vector3f grip = shoulder.fma(0.5F, span);
         span.normalize();
         Vector3f reach = new Vector3f(0.0F, 1.0F, -0.58F);
         reach.fma(-reach.dot(span), span).normalize();
         grip.fma(Mth.sqrt(Math.max(0.0F, 0.43066406F - halfSpan * halfSpan)), reach);
         pointArm(main, grip, weight);
         rotation = vanillaSwordRotation(model, state, arm);
         pointArm(support, new Vector3f(grip).add(lowerGripOffset(rotation)), weight);
         return new PlayerKatanaGrip.Blade(grip, rotation.mul(KATANA_EDGE_FLIP), 1.0F, 0.0F);
      } else {
         return new PlayerKatanaGrip.Blade(palm(main), rotation.mul(KATANA_EDGE_FLIP), 1.0F, 0.0F);
      }
   }

   private static Vector3f lowerGripOffset(Quaternionf rotation) {
      return rotation.transform(new Vector3f(-Mth.SQRT_OF_TWO / 2.0F, -Mth.SQRT_OF_TWO / 2.0F, 0.0F)).mul(0.1625F);
   }

   private static Quaternionf vanillaSwordRotation(PlayerModel model, AvatarRenderState state, HumanoidArm arm) {
      MODEL_SPACE.setIdentity();
      model.translateToHand(state, arm, MODEL_SPACE);
      MODEL_SPACE.mulPose(Axis.XP.rotationDegrees(-90.0F));
      MODEL_SPACE.mulPose(Axis.YP.rotationDegrees(180.0F));
      boolean left = arm == HumanoidArm.LEFT;
      ItemDisplayContext display = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
      SWORD_TRANSFORMS.forHand(display).apply(left, MODEL_SPACE.last());
      return MODEL_SPACE.last().pose().getUnnormalizedRotation(new Quaternionf()).normalize();
   }

   // Read the item model’s first-layer hand transform. The model identity changes on resource reload.
   private static final class SwordTransforms extends ItemStackRenderState {
      private static final Identifier SWORD = Identifier.withDefaultNamespace("iron_sword");
      private ItemModel source;
      private ItemTransform left;
      private ItemTransform right;
      private ItemTransform captured;

      ItemTransform forHand(ItemDisplayContext display) {
         Minecraft mc = Minecraft.getInstance();
         ItemModel model = mc.getModelManager().getItemModel(SWORD);
         if (model != this.source) {
            this.source = model;
            this.left = this.right = null;
         }
         ItemTransform cached = display.leftHand() ? this.left : this.right;
         if (cached == null) {
            this.captured = null;
            mc.getItemModelResolver().updateForTopItem(this, Items.IRON_SWORD.getDefaultInstance(), display, mc.level, null, 0);
            cached = this.captured == null ? ItemTransform.NO_TRANSFORM : this.captured;
            if (display.leftHand()) {
               this.left = cached;
            } else {
               this.right = cached;
            }
         }
         return cached;
      }

      @Override
      public LayerRenderState newLayer() {
         return new LayerRenderState() {
            @Override
            public void setItemTransform(ItemTransform transform) {
               if (captured == null) {
                  captured = transform;
               }
            }
         };
      }
   }

   private static Vector3f palm(ModelPart arm) {
      MODEL_SPACE.setIdentity();
      arm.translateAndRotate(MODEL_SPACE);
      return MODEL_SPACE.last().pose().transformPosition(new Vector3f(0.0F, 0.65625F, -0.04F));
   }

   private static void reachSheath(ModelPart main, ModelPart support, Vector3f grip, Vector3f mouth, float weight) {
      main.z -= 3.0F * weight;
      pointArm(main, grip, weight);
      pointArm(support, mouth, weight);
   }

   private static void pointArm(ModelPart arm, Vector3f target, float weight) {
      Vector3f direction = new Vector3f(target).sub(arm.x / 16.0F, arm.y / 16.0F, arm.z / 16.0F).normalize();
      Quaternionf desired = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, direction.x, direction.y, direction.z);
      Quaternionf current = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(desired, weight);
      SharedAnimationPose.writeRotation(current, ARM_ROTATION, 0);
      arm.xRot = ARM_ROTATION[0];
      arm.yRot = ARM_ROTATION[1];
      arm.zRot = ARM_ROTATION[2];
   }

   private static Quaternionf orientation(Vector3f tip, Vector3f edge) {
      Vector3f along = new Vector3f(tip).normalize();
      Vector3f normal = new Vector3f(edge).cross(along).normalize();
      Vector3f across = new Vector3f(along).cross(normal);
      return new Quaternionf().setFromNormalized(new Matrix3f().setColumn(0, across).setColumn(1, along).setColumn(2, normal)).rotateZ((float) (Math.PI / 4));
   }

   public static boolean render(
      PlayerModel model, AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light
   ) {
      if (wearerModel == model && blade != null && player.getUUID().equals(wearer) && arm == player.getMainArm() && SpecialWeapons.isKatana(stack)) {
         pose.pushPose();

         try {
            pose.translate(blade.grip.x, blade.grip.y, blade.grip.z);
            pose.mulPose(blade.rotation);
            if (blade.length != 1.0F || blade.seated > 0.0F) {
               pose.mulPose(Axis.ZP.rotationDegrees(-45.0F));
               pose.scale(Mth.lerp(blade.seated, 1.0F, 0.72F), blade.length, Mth.lerp(blade.seated, 1.0F, 0.3F));
               pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            }

            float scale = 1.0625F;
            pose.scale(scale, scale, scale);
            float offset = KatanaSheathLayer.gripOffset(stack);
            pose.translate(offset, offset, 0.0F);
            try (DragonGeometry buffers = new DragonGeometry(collector)) {
               DragonGeometry.item(player, stack, ItemDisplayContext.NONE, false, pose, buffers, light);
            }
         } finally {
            pose.popPose();
         }

         return true;
      } else {
         return false;
      }
   }

   private static record Blade(Vector3f grip, Quaternionf rotation, float length, float seated) {
      PlayerKatanaGrip.Blade blend(PlayerKatanaGrip.Blade next, float weight) {
         return new PlayerKatanaGrip.Blade(
            new Vector3f(this.grip).lerp(next.grip, weight),
            new Quaternionf(this.rotation).slerp(next.rotation, weight),
            Mth.lerp(weight, this.length, next.length),
            Mth.lerp(weight, this.seated, next.seated)
         );
      }
   }

   private static record Mount(Vector3f mouth, Vector3f tip, Vector3f edge, float gripToMouth, float bladeLength) {
      PlayerKatanaGrip.Blade blade(float pull) {
         return new PlayerKatanaGrip.Blade(
            new Vector3f(this.tip).mul(-(this.gripToMouth + pull)).add(this.mouth), PlayerKatanaGrip.orientation(this.tip, this.edge), this.bladeLength, 1.0F
         );
      }
   }
}
