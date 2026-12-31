package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.iafenvoy.iceandfire.render.model.ModelTideTrident;
import com.iafenvoy.iceandfire.render.entity.RenderTideTrident;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtils;

final class IceFemaleEquipmentLayer extends GeoRenderLayer<IceFemaleAnimatable> {
   private final IceFemaleRenderer parent;
   private final ItemInHandRenderer items;
   private final ItemRenderer itemModels;
   private final PoseStack katanaTransform = new PoseStack();
   private final Vector3f katanaGrip = new Vector3f();
   private final TridentModel trident;
   private final ModelTideTrident tideTrident = new ModelTideTrident();
   private final Map<String, IceFemaleEquipmentLayer.Piece> armor = new HashMap();
   private final Map<String, ArticulatedArmorMesh> legArmor = LegArmorMesh.vanilla();
   private final Map<NativeMetalArmor, NativeMetalEquipment> nativeArmor = new EnumMap(NativeMetalArmor.class);

   IceFemaleEquipmentLayer(IceFemaleRenderer parent, EntityRendererProvider.Context context) {
      super(parent);
      this.parent = parent;
      this.items = context.getItemInHandRenderer();
      this.itemModels = context.getItemRenderer();
      this.trident = new TridentModel(context.bakeLayer(ModelLayers.TRIDENT));
      this.piece("Head", 1, 0, 0, -4.0F, -8.0F, -4.0F, 8, 8, 8);
      this.piece("Body", 3, 16, 16, -4.0F, 0.0F, -2.0F, 8, 12, 4);
      this.piece("Right Arm", 2, 40, 16, -2.0F, -2.0F, -2.0F, 3, 6, 4);
      this.piece("Left Arm", 2, 40, 16, -1.0F, -2.0F, -2.0F, 3, 6, 4);

      for(String side : new String[]{"right", "left"}) {
         this.piece("arm_lower_" + side, 2, 40, 22, -1.5F, 0.0F, -2.0F, 3, 4, 4);
         this.piece("hand_" + side, 2, 40, 26, -1.5F, 0.0F, -2.0F, 3, 2, 4);
      }

      this.legArmor.keySet().forEach((bone) -> this.armor.put(bone, new IceFemaleEquipmentLayer.Piece(4, (ModelPart)null)));
   }

   private void piece(String bone, int slot, int u, int v, float x, float y, float z, int w, int h, int d) {
      MeshDefinition mesh = new MeshDefinition();
      mesh.getRoot().addOrReplaceChild("piece", CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, (float)w, (float)h, (float)d, new CubeDeformation(0.6F)), PartPose.ZERO);
      this.armor.put(bone, new IceFemaleEquipmentLayer.Piece(slot, LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("piece")));
   }

   private void renderTrident(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, float slide) {
      boolean vanilla = stack.is(Items.TRIDENT);
      pose.translate(0.0D, -0.09375D, (double)(slide - (float)(vanilla ? 12 : 15)) / 16.0D);
      pose.mulPose(Axis.XP.rotationDegrees(90.0F));
      RenderType type = vanilla ? this.trident.renderType(TridentModel.TEXTURE) : RenderType.entityCutoutNoCull(RenderTideTrident.TRIDENT);
      VertexConsumer foil = ItemRenderer.getFoilBufferDirect(buffers, type, false, stack.hasFoil());
      if (vanilla) {
         this.trident.renderToBuffer(pose, foil, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      } else {
         this.tideTrident.renderToBuffer(pose, foil, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      }

   }

   private void renderKatana(EntityDragonBase dragon, ItemStack held, boolean left, PoseStack pose, MultiBufferSource buffers, int light) {
      ItemDisplayContext display = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
      BakedModel model = this.itemModels.getModel(held, com.example.dragonmaid.util.DragonLevels.of(dragon), dragon, dragon.getId() + display.ordinal());
      float offset = KatanaSheathLayer.gripOffset(held);
      this.katanaTransform.setIdentity();
      model.getTransforms().getTransform(display).apply(left, this.katanaTransform);
      this.katanaTransform.last().pose().transformPosition(this.katanaGrip.set(-offset, -offset, 0.0F));
      pose.translate(-this.katanaGrip.x, -this.katanaGrip.y, -this.katanaGrip.z);
      this.itemModels.render(held, display, left, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
   }

   public void renderForBone(PoseStack pose, IceFemaleAnimatable animatable, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
      EntityDragonBase dragon = (EntityDragonBase)this.parent.getCurrentEntity();
      if (!dragon.isInvisible()) {
         IceFemaleModel model = (IceFemaleModel)this.getGeoModel();
         if (!bone.isHidden() && bone.getName().equals("Left Leg")) {
            ItemStack blade = DragonHands.availableMainHand(dragon);
            if (SpecialWeapons.isDragonKatana(blade)) {
               pose.pushPose();

               try {
                  RenderUtils.translateToPivotPoint(pose, bone);
                  KatanaSheathLayer.renderMounted(pose, buffers, light, overlay, -3.3D, KatanaSheathLayer.style(blade));
               } finally {
                  pose.popPose();
                  buffers.getBuffer(renderType);
               }
            }
         }

         if (!bone.isHidden() && (bone.getName().equals("hand_right") || bone.getName().equals("hand_left")) && !model.heldItemsStowed()) {
            boolean left = bone.getName().equals("hand_left");
            ItemStack held = left ? (model.tridentPose() ? ItemStack.EMPTY : DragonHands.offHand(dragon)) : DragonHands.availableMainHand(dragon);
            if (!left && model.airTridentReleased() && SpecialWeapons.isTrident(held)) {
               held = ItemStack.EMPTY;
            }

            if (!held.isEmpty()) {
               pose.pushPose();

               try {
                  RenderUtils.translateToPivotPoint(pose, bone);
                  if (left || !held.is(Items.TRIDENT) && !held.is((Item)IafItems.TIDE_TRIDENT.get())) {
                     double slide = !left && model.tridentPose() && SpecialWeapons.isTrident(held) ? (double)(model.tridentGripZ() / 16.0F) : 0.0D;
                     pose.translate(0.0D, -0.09375D, slide);
                     pose.mulPose(Axis.XP.rotationDegrees(left ? -90.0F : -80.0F));
                     if (SpecialWeapons.isDragonKatana(held)) {
                        this.renderKatana(dragon, held, left, pose, buffers, light);
                     } else {
                        this.items.renderItem(dragon, held, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, light);
                     }
                  } else {
                     this.renderTrident(pose, buffers, light, held, model.airTridentPose() ? model.tridentGripZ() : 0.0F);
                  }
               } finally {
                  pose.popPose();
                  buffers.getBuffer(renderType);
               }
            }
         }

         IceFemaleEquipmentLayer.Piece piece = (IceFemaleEquipmentLayer.Piece)this.armor.get(bone.getName());
         if (piece != null && dragon.dragonInventory != null) {
            ItemStack stack = dragon.dragonInventory.getItem(piece.slot());
            if (!stack.isEmpty()) {
               if (piece.slot() == 1 && !dragon.isMale() && !bone.isHidden() && ServiceDragonArmorItem.styleOf(stack) == ServiceDragonArmorItem.Style.XIA) {
                  this.parent.queueVeil(pose, bone);
               }

               if (!this.parent.queueArmor(pose, bone, false)) {
                  try {
                     this.drawArmor(pose, bone, buffers, light);
                  } finally {
                     buffers.getBuffer(renderType);
                  }
               }
            }
         }

         if (bone.getName().equals("Body") && dragon.getOffhandItem().getItem() instanceof BannerItem) {
            pose.pushPose();

            try {
               RenderUtils.translateToPivotPoint(pose, bone);
               pose.scale(-1.0F, -1.0F, 1.0F);
               CustomHeadLayer.translateToHead(pose, false);
               this.items.renderItem(dragon, dragon.getOffhandItem(), ItemDisplayContext.HEAD, false, pose, buffers, light);
            } finally {
               pose.popPose();
               buffers.getBuffer(renderType);
            }
         }

      }
   }

   void drawArmor(PoseStack pose, GeoBone bone, MultiBufferSource buffers, int light) {
      EntityDragonBase dragon = (EntityDragonBase)this.parent.getCurrentEntity();
      IceFemaleEquipmentLayer.Piece piece = (IceFemaleEquipmentLayer.Piece)this.armor.get(bone.getName());
      ItemStack stack = dragon.dragonInventory.getItem(piece.slot());
      pose.pushPose();

      try {
         ServiceDragonArmorItem.Style style = ServiceDragonArmorItem.styleOf(stack);
         if (style == null) {
            FemaleChestplateMaterial material = piece.slot() == 3 ? FemaleChestplateMaterial.of(stack) : null;
            FemaleChestplateMesh shell = FemaleChestplateResources.INSTANCE.forEquipment(dragon.isMale(), piece.slot(), bone.getName(), material);
            if (shell != null) {
               shell.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(material.texture)), light, material);
            }

            RenderUtils.translateToPivotPoint(pose, bone);
            pose.scale(-1.0F, -1.0F, 1.0F);
            if (!stack.isEmpty()) {
               NativeMetalArmor metal = NativeMetalArmor.of(stack);
               if (metal != null) {
                  ((NativeMetalEquipment)this.nativeArmor.computeIfAbsent(metal, NativeMetalEquipment::new)).render(bone.getName(), pose, buffers.getBuffer(RenderType.armorCutoutNoCull(metal.texture(piece.slot(), bone.getName()))), light);
                  return;
               } else if (!dragon.isMale() && piece.slot() == 3 && FemaleChestplateMaterial.of(stack) != null) {
                  VertexConsumer armorBuffer = buffers.getBuffer(RenderType.armorCutoutNoCull(material.texture));
                  piece.model().render(pose, armorBuffer, light, OverlayTexture.NO_OVERLAY, material.red, material.green, material.blue, 1.0F);
                  return;
               } else {
                  ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
                  String name = key == null ? "" : key.getPath();
                  String legacyMaterial = name.contains("gold") ? "gold" : (name.contains("diamond") ? "diamond" : (name.contains("dragonsteel") ? "netherite" : "iron"));
                  float red = 1.0F;
                  float green = 1.0F;
                  float blue = 1.0F;
                  if (name.contains("fire")) {
                     green = 0.55F;
                     blue = 0.4F;
                  } else if (name.contains("ice")) {
                     red = 0.55F;
                     green = 0.8F;
                  } else if (name.contains("lightning")) {
                     green = 0.6F;
                  }

                  int textureLayer = piece.slot() == 4 ? LegArmorMesh.textureLayer(bone.getName()) : 1;
                  VertexConsumer armorBuffer = buffers.getBuffer(RenderType.armorCutoutNoCull(new ResourceLocation("minecraft", "textures/models/armor/" + legacyMaterial + "_layer_" + textureLayer + ".png")));
                  if (piece.slot() == 4) {
                     ((ArticulatedArmorMesh)this.legArmor.get(bone.getName())).render(pose, armorBuffer, light, red, green, blue);
                  } else {
                     piece.model().render(pose, armorBuffer, light, OverlayTexture.NO_OVERLAY, red, green, blue, 1.0F);
                  }

                  return;
               }
            }

            return;
         }

         if (!bone.isHidden()) {
            ServiceArmorResources resources = ServiceArmorResources.of(style);
            if (resources.slotForBone(bone.getName()) != piece.slot()) {
               throw new IllegalStateException("Dragon attire slot mismatch: " + bone.getName());
            }

            ResourceLocation texture = ServiceDragonArmorTextures.dyedTexture(resources.humanTexture(dragon.isMale()), stack);
            VertexConsumer armorBuffer = buffers.getBuffer(RenderType.armorCutoutNoCull(texture));
            this.drawAttire(pose, resources.forBone(dragon.isMale(), bone.getName()), armorBuffer, light);
            return;
         }
      } finally {
         pose.popPose();
      }

   }

   void drawVeil(PoseStack pose, MultiBufferSource buffers, int light) {
      ServiceArmorResources resources = ServiceArmorResources.of(ServiceDragonArmorItem.Style.XIA);
      List<GeoCube> veil = resources.veil();
      if (!veil.isEmpty()) {
         this.drawAttire(pose, veil, buffers.getBuffer(RenderType.entityTranslucent(resources.humanTexture(false))), light);
      }

   }

   private void drawAttire(PoseStack pose, List<GeoCube> cubes, VertexConsumer vertices, int light) {
      for(GeoCube cube : cubes) {
         pose.pushPose();

         try {
            this.parent.renderCube(pose, cube, vertices, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         } finally {
            pose.popPose();
         }
      }

   }

   private static record Piece(int slot, ModelPart model) {
   }
}
