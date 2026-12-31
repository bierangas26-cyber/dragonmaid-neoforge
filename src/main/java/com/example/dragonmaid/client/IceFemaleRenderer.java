package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;
import software.bernie.geckolib.util.RenderUtils;

final class IceFemaleRenderer extends GeoReplacedEntityRenderer<EntityDragonBase, IceFemaleAnimatable> {
   private final FemaleDragonAssets assets;
   private final int stage;
   private Matrix4f mouthRenderInverse;
   private BakedGeoModel wingBakedModel;
   private ContinuousWingMesh wingProfile;
   private ContinuousWingMesh.Bound wingBinding;
   private ContinuousWingMesh.Bound activeWing;
   private int wingDepth;
   private Appearance previewLook;
   private WardrobeTextures.Skin activeSkin;
   private final WardrobeWings fittingWings = new WardrobeWings();
   private WardrobeWings.Pair replacement;
   private Appearance.Variant wingPart;
   private SharedAnimationPose menuRig;
   private float[] menuSaved;
   private float[] menuPose;
   private final Vector3f cubeNormal = new Vector3f();
   private final Vector4f cubeVertex = new Vector4f();
   private final IceFemaleEquipmentLayer equipment;
   private final TailArmorLayer tailArmor;
   private final ArrayList<IceFemaleRenderer.ArmorDraw> armorDraws = new ArrayList();
   private final PoseStack veilPose = new PoseStack();
   private boolean collectingVeil;
   private boolean veilQueued;
   private boolean worldRender;
   private boolean previewRender;
   private boolean collectingArmor;
   private final RescueTailLayer rescueTail = new RescueTailLayer();
   private BufferBuilder bodyBatch;
   private int armorDrawCount;

   IceFemaleRenderer(EntityRendererProvider.Context context, FemaleDragonAssets assets, int stage) {
      super(context, new IceFemaleModel(context, assets, stage), new IceFemaleAnimatable(assets));
      this.assets = assets;
      this.stage = stage;
      this.shadowRadius = 0.4F;
      this.equipment = new IceFemaleEquipmentLayer(this, context);
      this.tailArmor = new TailArmorLayer(this);
      this.addRenderLayer(this.equipment);
      this.addRenderLayer(this.tailArmor);
   }

   public ResourceLocation getTextureLocation(IceFemaleAnimatable animatable) {
      return this.getTextureLocation((EntityDragonBase)this.getCurrentEntity());
   }

   public ResourceLocation getTextureLocation(EntityDragonBase dragon) {
      WardrobeTextures.Skin skin = this.skin(dragon);
      return skin == null ? this.originalTexture(dragon) : skin.texture;
   }

   private WardrobeTextures.Skin skin(EntityDragonBase dragon) {
      if (dragon == null) {
         return null;
      } else {
         Appearance look = this.previewLook == null ? Appearance.of(dragon) : this.previewLook;
         return WardrobeTextures.INSTANCE.resolve(this.assets, this.stage, com.example.dragonmaid.util.DragonVariants.index(dragon), look, this.originalTexture(dragon));
      }
   }

   private ResourceLocation originalTexture(EntityDragonBase dragon) {
      return dragon != null && this.assets.species.equals("ice") && DragonForms.state(dragon).dragonmaid$hasFrostyTail() ? this.assets.frostyTexture(this.stage, com.example.dragonmaid.util.DragonVariants.index(dragon)) : this.assets.texture(this.stage, dragon == null ? 0 : com.example.dragonmaid.util.DragonVariants.index(dragon));
   }

   public void render(EntityDragonBase dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      ((IceFemaleAnimatable)this.animatable).prepare(dragon);
      this.mouthRenderInverse = ClientMouthEffects.begin(dragon, pose);
      this.previewRender = ClientMouthEffects.isGuiPreview();
      this.worldRender = !this.previewRender && com.example.dragonmaid.util.DragonLevels.of(dragon) == Minecraft.getInstance().level;

      try {
         super.render(dragon, yaw, partial, pose, buffers, light);
      } finally {
         this.mouthRenderInverse = null;
         this.currentEntity = null;
         this.worldRender = this.previewRender = false;
      }

   }

   boolean clearWorldState() {
      this.currentEntity = null;
      this.mouthRenderInverse = null;
      this.wingBakedModel = null;
      this.wingProfile = null;
      this.wingBinding = this.activeWing = null;
      this.wingDepth = 0;
      this.fittingWings.clear();
      this.menuRig = null;
      this.menuSaved = this.menuPose = null;
      this.armorDraws.clear();
      boolean usedWorld = ((IceFemaleAnimatable)this.animatable).clearWorldState();
      ((IceFemaleModel)this.model).clearWorldState();
      return usedWorld;
   }

   void renderFitting(EntityDragonBase dragon, Appearance look, float yaw, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
      Appearance previous = this.previewLook;
      this.previewLook = look;

      try {
         this.renderMenuPreview(dragon, yaw, pose, buffers, light, partial);
      } finally {
         this.previewLook = previous;
      }

   }

   void renderMenuPreview(EntityDragonBase dragon, float yaw, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
      BakedGeoModel baked = this.model.getBakedModel(this.model.getModelResource((IceFemaleAnimatable)this.animatable));
      Collection<CoreGeoBone> bones = this.model.getAnimationProcessor().getRegisteredBones();
      if (this.menuRig == null || !this.menuRig.matches(bones)) {
         this.menuRig = new SharedAnimationPose(bones);
         this.menuSaved = this.menuRig.buffer();
         this.menuPose = this.menuRig.buffer();
      }

      this.menuRig.capture(this.menuSaved);
      EntityDragonBase previous = (EntityDragonBase)this.currentEntity;
      Matrix4f mouth = this.mouthRenderInverse;
      IceFemaleModel human = (IceFemaleModel)this.model;
      boolean stowed = human.heldItemsStowed();
      boolean previousPreview = this.previewRender;
      this.currentEntity = dragon;
      this.mouthRenderInverse = null;
      pose.pushPose();
      this.previewRender = true;

      try {
         human.setHeldItemsStowed(false);
         this.menuRig.sample(this.model.getAnimation((IceFemaleAnimatable)this.animatable, "animation.dragon_shared.idle"), (double)((float)dragon.tickCount + partial), this.menuPose);
         this.menuRig.apply(this.menuPose);
         float scale = DragonForms.modelScale(dragon);
         pose.scale(scale, scale, scale);
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
         pose.translate(0.0F, 0.01F, 0.0F);
         RenderType body = RenderType.entityCutoutNoCull(this.getTextureLocation(dragon));
         VertexConsumer vertices = buffers.getBuffer(body);

         for(GeoBone bone : baked.topLevelBones()) {
            this.renderRecursively(pose, (IceFemaleAnimatable)this.animatable, bone, body, buffers, vertices, false, partial, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         }
      } finally {
         this.previewRender = previousPreview;
         pose.popPose();
         this.currentEntity = previous;
         this.mouthRenderInverse = mouth;
         human.setHeldItemsStowed(stowed);
         this.menuRig.apply(this.menuSaved);
      }

   }

   void renderStatue(EntityDragonBase dragon, float yaw, PoseStack pose, MultiBufferSource buffers, int light, ResourceLocation material) {
      BakedGeoModel baked = this.model.getBakedModel(this.model.getModelResource((IceFemaleAnimatable)this.animatable));
      List<GeoBone> bones = this.model.getAnimationProcessor().getRegisteredBones().stream().map((bonex) -> (GeoBone)bonex).toList();
      SharedAnimationPose rig = new SharedAnimationPose(bones);
      float[] previous = rig.buffer();
      float[] frozen = rig.buffer();
      rig.capture(previous);
      ArrayList<boolean[]> savedFlags = new ArrayList(bones.size());

      for(GeoBone bone : bones) {
         savedFlags.add(new boolean[]{bone.isHidden(), bone.isHidingChildren(), bone.isTrackingMatrices(), bone.hasRotationChanged(), bone.hasPositionChanged(), bone.hasScaleChanged()});
         bone.setTrackingMatrices(false);
      }

      EntityDragonBase previousEntity = (EntityDragonBase)this.currentEntity;
      Matrix4f previousMouth = this.mouthRenderInverse;
      IceFemaleModel humanoidModel = (IceFemaleModel)this.model;
      boolean previousStowed = humanoidModel.heldItemsStowed();
      this.currentEntity = dragon;
      this.mouthRenderInverse = null;
      PoseStack drawing = new PoseStack();
      drawing.last().pose().set(pose.last().pose());
      drawing.last().normal().set(pose.last().normal());
      drawing.pushPose();
      boolean var33 = false;

      try {
         var33 = true;
         boolean resting = dragon.isSleeping() || DragonForms.isSeated(dragon) || dragon.isModelDead();
         humanoidModel.setHeldItemsStowed(dragon.isSleeping() || DragonForms.isSeated(dragon));
         String clip = dragon.isModelDead() ? this.assets.sitPrefix + ".injury_breath" : (dragon.isSleeping() ? this.assets.sleepPrefix + ".sleep" : (DragonForms.isSeated(dragon) ? this.assets.sitPrefix + ".sit" : "animation.dragon_shared.idle"));
         rig.sample(this.model.getAnimation((IceFemaleAnimatable)this.animatable, clip), 0.0D, frozen);
         rig.apply(frozen);
         this.model.getBone("sleep_eyelids").ifPresent((bonex) -> bonex.setHidden(!resting));
         float scale = DragonForms.modelScale(dragon);
         drawing.scale(scale, scale, scale);
         drawing.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
         drawing.translate(0.0F, 0.01F, 0.0F);
         MultiBufferSource materials = HumanoidStatueMaterials.wrap(buffers, material);
         MultiBufferSource stoneBuffers = (type) -> untinted(materials.getBuffer(type));
         RenderType body = RenderType.entityCutoutNoCull(this.getTextureLocation(dragon));
         VertexConsumer output = stoneBuffers.getBuffer(body);

         for(GeoBone bone : baked.topLevelBones()) {
            this.renderRecursively(drawing, (IceFemaleAnimatable)this.animatable, bone, body, stoneBuffers, output, false, 0.0F, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         }

         var33 = false;
      } finally {
         if (var33) {
            humanoidModel.setHeldItemsStowed(previousStowed);
            drawing.popPose();
            this.currentEntity = previousEntity;
            this.mouthRenderInverse = previousMouth;
            rig.apply(previous);
            int index = 0;
            Iterator var29 = bones.iterator();

            while(true) {
               if (!var29.hasNext()) {
                  ;
               } else {
                  GeoBone bone = (GeoBone)var29.next();
                  boolean[] flags = (boolean[])savedFlags.get(index++);
                  bone.setHidden(flags[0]);
                  bone.setChildrenHidden(flags[1]);
                  bone.setTrackingMatrices(flags[2]);
                  bone.resetStateChanges();
                  if (flags[3]) {
                     bone.markRotationAsChanged();
                  }

                  if (flags[4]) {
                     bone.markPositionAsChanged();
                  }

                  if (flags[5]) {
                     bone.markScaleAsChanged();
                  }
               }
            }
         }
      }

      humanoidModel.setHeldItemsStowed(previousStowed);
      drawing.popPose();
      this.currentEntity = previousEntity;
      this.mouthRenderInverse = previousMouth;
      rig.apply(previous);
      int index = 0;

      for(GeoBone bone : bones) {
         boolean[] flags = (boolean[])savedFlags.get(index++);
         bone.setHidden(flags[0]);
         bone.setChildrenHidden(flags[1]);
         bone.setTrackingMatrices(flags[2]);
         bone.resetStateChanges();
         if (flags[3]) {
            bone.markRotationAsChanged();
         }

         if (flags[4]) {
            bone.markPositionAsChanged();
         }

         if (flags[5]) {
            bone.markScaleAsChanged();
         }
      }

   }

   private static VertexConsumer untinted(final VertexConsumer sink) {
      return new VertexConsumer() {
         public VertexConsumer vertex(double x, double y, double z) {
            sink.vertex(x, y, z);
            return this;
         }

         public VertexConsumer color(int r, int g, int b, int a) {
            sink.color(255, 255, 255, 255);
            return this;
         }

         public VertexConsumer uv(float u, float v) {
            sink.uv(u, v);
            return this;
         }

         public VertexConsumer overlayCoords(int u, int v) {
            sink.overlayCoords(OverlayTexture.NO_OVERLAY);
            return this;
         }

         public VertexConsumer uv2(int u, int v) {
            sink.uv2(u, v);
            return this;
         }

         public VertexConsumer normal(float x, float y, float z) {
            sink.normal(x, y, z);
            return this;
         }

         public void endVertex() {
            sink.endVertex();
         }

         public void defaultColor(int r, int g, int b, int a) {
            sink.defaultColor(255, 255, 255, 255);
         }

         public void unsetDefaultColor() {
            sink.unsetDefaultColor();
         }
      };
   }

   public void renderRecursively(PoseStack pose, IceFemaleAnimatable animatable, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light, int overlay, float red, float green, float blue, float alpha) {
      if (this.replacement == null || !bone.getName().equals("wing_right") && !bone.getName().equals("wing_left")) {
         boolean root = this.wingDepth++ == 0;
         boolean var26 = false;

         try {
            var26 = true;
            if (root) {
               this.collectingArmor = (this.worldRender || this.previewRender) && !reRender && type != null && !type.isOutline();
               this.collectingVeil = !reRender && type != null && !type.isOutline();
               EntityDragonBase dragon = (EntityDragonBase)(Object)this.getCurrentEntity();
               this.activeSkin = this.skin(dragon);
               if (this.collectingArmor && this.getRenderLayers().size() == 2 && dragon.getOffhandItem().isEmpty() && DragonHands.availableMainHand(dragon).isEmpty() && DragonHands.offHand(dragon).isEmpty()) {
                  this.bodyBatch = DragonVertexBatch.target(vertices);
               }

               ResourceLocation location = this.model.getModelResource(animatable);
               ContinuousWingMesh profile = ContinuousWingResources.INSTANCE.get(location);
               BakedGeoModel baked = this.model.getBakedModel(location);
               if (dragon != null && type != null && type.mode() == Mode.QUADS) {
                  Appearance look = this.previewLook == null ? Appearance.of(dragon) : this.previewLook;
                  String id = look.id(Appearance.Slot.WING);
                  if (!id.isEmpty()) {
                     this.wingPart = Appearance.variant(id, Appearance.key(Appearance.species(dragon), this.assets.male, this.stage, com.example.dragonmaid.util.DragonVariants.index(dragon)));
                     this.replacement = this.fittingWings.prepare(this.wingPart, baked, this.worldRender ? ((IceFemaleModel)this.model).wingRest : null);
                  }
               }

               if (this.wingProfile != profile || this.wingBakedModel != baked) {
                  this.wingProfile = profile;
                  this.wingBakedModel = baked;
                  this.wingBinding = null;
                  if (profile != null) {
                     try {
                        this.wingBinding = profile.bind(baked);
                     } catch (IllegalArgumentException var27) {
                        LoggerFactory.getLogger("DragonMaidWings").warn("Keeping original {} wings: {}", profile.id, var27.getMessage());
                     }
                  }
               }

               this.activeWing = this.replacement == null && type != null && type.mode() == Mode.QUADS && this.wingBinding != null && this.wingBinding.update() ? this.wingBinding : null;
            }

            if (this.worldRender && this.collectingArmor && "tail_1".equals(bone.getName())) {
               this.rescueTail.capture(pose, bone, (EntityDragonBase)(Object)this.getCurrentEntity(), partial);
            }

            super.renderRecursively(pose, animatable, bone, type, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
            if (root && this.bodyBatch != null) {
               DragonVertexBatch.flush(this.bodyBatch);
               this.bodyBatch = null;
            }

            if (root && this.replacement != null) {
               ResourceLocation texture = WardrobeTextures.INSTANCE.wingTexture(this.wingPart);
               RenderType layer = type.isOutline() ? RenderType.outline(texture) : (alpha < 1.0F ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture));
               this.activeWing = this.replacement.bound;
               this.drawPart(pose, this.replacement.root, buffers.getBuffer(layer), light, overlay, red, green, blue, alpha);
               this.drawMembrane(pose, buffers, layer, light, overlay, red, green, blue, alpha);
            } else if (root && this.activeWing != null) {
               this.drawMembrane(pose, buffers, type, light, overlay, red, green, blue, alpha);
            }

            if (root && this.collectingArmor) {
               this.collectingArmor = false;

               for(int i = 0; i < this.armorDrawCount; ++i) {
                  IceFemaleRenderer.ArmorDraw draw = (IceFemaleRenderer.ArmorDraw)this.armorDraws.get(i);
                  if (draw.tail) {
                     this.tailArmor.drawArmor(draw.pose, draw.bone, buffers, light);
                  } else {
                     this.equipment.drawArmor(draw.pose, draw.bone, buffers, light);
                  }
               }
            }

            if (root && this.veilQueued) {
               this.equipment.drawVeil(this.veilPose, buffers, light);
            }

            if (root) {
               this.rescueTail.draw(buffers, alpha);
               var26 = false;
            } else {
               var26 = false;
            }
         } finally {
            if (var26) {
               --this.wingDepth;
               if (root) {
                  this.rescueTail.clear();
                  if (this.bodyBatch != null) {
                     DragonVertexBatch.flush(this.bodyBatch);
                     this.bodyBatch = null;
                  }

                  this.activeWing = null;
                  this.activeSkin = null;
                  this.replacement = null;
                  this.wingPart = null;
                  this.collectingArmor = false;
                  this.collectingVeil = this.veilQueued = false;

                  for(int i = 0; i < this.armorDrawCount; ++i) {
                     ((IceFemaleRenderer.ArmorDraw)this.armorDraws.get(i)).bone = null;
                  }

                  this.armorDrawCount = 0;
               }

            }
         }

         --this.wingDepth;
         if (root) {
            this.rescueTail.clear();
            if (this.bodyBatch != null) {
               DragonVertexBatch.flush(this.bodyBatch);
               this.bodyBatch = null;
            }

            this.activeWing = null;
            this.activeSkin = null;
            this.replacement = null;
            this.wingPart = null;
            this.collectingArmor = false;
            this.collectingVeil = this.veilQueued = false;

            for(int i = 0; i < this.armorDrawCount; ++i) {
               ((IceFemaleRenderer.ArmorDraw)this.armorDraws.get(i)).bone = null;
            }

            this.armorDrawCount = 0;
         }

      }
   }

   private void drawMembrane(PoseStack pose, MultiBufferSource buffers, RenderType type, int light, int overlay, float red, float green, float blue, float alpha) {
      VertexConsumer out = buffers.getBuffer(ContinuousWingRenderType.of(type));
      int winding = this.previewRender && this.collectingArmor ? ContinuousWingMesh.previewWinding(RenderSystem.getProjectionMatrix(), RenderSystem.getModelViewMatrix()) : 0;
      this.activeWing.draw(pose, out, light, overlay, red, green, blue, alpha, winding);
   }

   private void drawPart(PoseStack pose, GeoBone bone, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
      pose.pushPose();

      try {
         RenderUtils.prepMatrixForBone(pose, bone);
         this.renderCubesOfBone(pose, bone, vertices, light, overlay, red, green, blue, alpha);

         for(GeoBone child : bone.getChildBones()) {
            this.drawPart(pose, child, vertices, light, overlay, red, green, blue, alpha);
         }
      } finally {
         pose.popPose();
      }

   }

   void queueVeil(PoseStack pose, GeoBone bone) {
      if (this.collectingVeil && bone.getName().equals("Head")) {
         this.veilPose.last().pose().set(pose.last().pose());
         this.veilPose.last().normal().set(pose.last().normal());
         this.veilQueued = true;
      }
   }

   boolean queueArmor(PoseStack pose, GeoBone bone, boolean tail) {
      if (!this.collectingArmor) {
         return false;
      } else {
         if (this.armorDrawCount == this.armorDraws.size()) {
            this.armorDraws.add(new IceFemaleRenderer.ArmorDraw());
         }

         IceFemaleRenderer.ArmorDraw draw = (IceFemaleRenderer.ArmorDraw)this.armorDraws.get(this.armorDrawCount++);
         draw.pose.last().pose().set(pose.last().pose());
         draw.pose.last().normal().set(pose.last().normal());
         draw.bone = bone;
         draw.tail = tail;
         return true;
      }
   }

   public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
      if (!bone.isHidden() && !bone.getCubes().isEmpty()) {
         BufferBuilder batch = this.bodyBatch != null ? this.bodyBatch : DragonVertexBatch.target(vertices);
         int color = DragonVertexBatch.color(red, green, blue, alpha);

         for(GeoCube cube : this.activeSkin == null ? bone.getCubes() : this.activeSkin.cubes(bone)) {
            if (this.activeWing == null || !this.activeWing.hiddenCubes.contains(cube)) {
               if (cube.rotation().lengthSqr() == 0.0D) {
                  this.drawCube(pose.last(), cube, vertices, batch, color, light, overlay, red, green, blue, alpha);
               } else {
                  pose.pushPose();

                  try {
                     rotateCube(pose, cube);
                     this.drawCube(pose.last(), cube, vertices, batch, color, light, overlay, red, green, blue, alpha);
                  } finally {
                     pose.popPose();
                  }
               }
            }
         }

         if (batch != null && this.bodyBatch == null) {
            DragonVertexBatch.flush(batch);
         }

      }
   }

   public void renderCube(PoseStack pose, GeoCube cube, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
      if (cube.rotation().lengthSqr() != 0.0D) {
         rotateCube(pose, cube);
      }

      BufferBuilder batch = DragonVertexBatch.target(vertices);
      this.drawCube(pose.last(), cube, vertices, batch, DragonVertexBatch.color(red, green, blue, alpha), light, overlay, red, green, blue, alpha);
      if (batch != null) {
         DragonVertexBatch.flush(batch);
      }

   }

   private static void rotateCube(PoseStack pose, GeoCube cube) {
      RenderUtils.translateToPivotPoint(pose, cube);
      RenderUtils.rotateMatrixAroundCube(pose, cube);
      RenderUtils.translateAwayFromPivotPoint(pose, cube);
   }

   private void drawCube(PoseStack.Pose pose, GeoCube cube, VertexConsumer out, BufferBuilder batch, int color, int light, int overlay, float red, float green, float blue, float alpha) {
      for(GeoQuad quad : cube.quads()) {
         if (quad != null) {
            pose.normal().transform(this.cubeNormal.set(quad.normal()));
            RenderUtils.fixInvertedFlatCube(cube, this.cubeNormal);
            float nx = this.cubeNormal.x;
            float ny = this.cubeNormal.y;
            float nz = this.cubeNormal.z;
            int normal = batch == null ? 0 : DragonVertexBatch.normal(nx, ny, nz);

            for(GeoVertex vertex : quad.vertices()) {
               Vector3f point = vertex.position();
               pose.pose().transform(this.cubeVertex.set(point.x(), point.y(), point.z(), 1.0F));
               if (batch != null) {
                  DragonVertexBatch.vertex(batch, this.cubeVertex.x, this.cubeVertex.y, this.cubeVertex.z, vertex.texU(), vertex.texV(), color, overlay, light, normal);
               } else {
                  out.vertex(this.cubeVertex.x, this.cubeVertex.y, this.cubeVertex.z, red, green, blue, alpha, vertex.texU(), vertex.texV(), overlay, light, nx, ny, nz);
               }
            }
         }
      }

   }

   public void applyRenderLayersForBone(PoseStack pose, IceFemaleAnimatable animatable, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
      if (this.mouthRenderInverse != null && bone.getName().equals("Head")) {
         pose.pushPose();
         RenderUtils.translateToPivotPoint(pose, bone);
         ClientMouthEffects.capture((EntityDragonBase)this.getCurrentEntity(), this.mouthRenderInverse, pose, 0.0F, 0.09375F, -0.253125F, partial);
         pose.popPose();
         this.mouthRenderInverse = null;
      }

      super.applyRenderLayersForBone(pose, animatable, bone, renderType, buffers, vertices, partial, light, overlay);
   }

   public void preRender(PoseStack pose, IceFemaleAnimatable animatable, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer vertices, boolean reRender, float partial, int light, int overlay, float red, float green, float blue, float alpha) {
      float scale = DragonForms.modelScale((EntityDragonBase)this.getCurrentEntity());
      this.scaleWidth = scale;
      this.scaleHeight = scale;
      super.preRender(pose, animatable, model, buffers, vertices, reRender, partial, light, overlay, red, green, blue, alpha);
   }

   protected void applyRotations(IceFemaleAnimatable animatable, PoseStack pose, float age, float yaw, float partial) {
      super.applyRotations(animatable, pose, age, ClientTailSweepAnimations.bodyYaw((EntityDragonBase)this.getCurrentEntity(), partial, yaw), partial);
   }

   protected float getDeathMaxRotation(IceFemaleAnimatable animatable) {
      return 0.0F;
   }

   private static final class ArmorDraw {
      final PoseStack pose = new PoseStack();
      GeoBone bone;
      boolean tail;

      private ArmorDraw() {
      }
   }
}
