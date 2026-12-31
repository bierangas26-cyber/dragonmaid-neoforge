package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.render.entity.TideTridentEntityRenderer;
import com.iafenvoy.iceandfire.render.model.TideTridentModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

final class IceFemaleEquipmentLayer {
    private final IceFemaleRenderer parent;
    private final PoseStack katanaTransform = new PoseStack();
    private final Vector3f katanaGrip = new Vector3f();
    private final TridentModel trident;
    private final TideTridentModel tideTrident = new TideTridentModel();
    private final Map<String, IceFemaleEquipmentLayer.Piece> armor = new HashMap<>();
    private final Map<String, ArticulatedArmorMesh> legArmor = LegArmorMesh.vanilla();
    private final Map<NativeMetalArmor, NativeMetalEquipment> nativeArmor = new EnumMap<>(NativeMetalArmor.class);

    IceFemaleEquipmentLayer(IceFemaleRenderer parent, Context context) {
        this.parent = parent;
        this.trident = new TridentModel(context.bakeLayer(ModelLayers.TRIDENT));
        this.piece("Head", 1, 0, 0, -4.0F, -8.0F, -4.0F, 8, 8, 8);
        this.piece("Body", 3, 16, 16, -4.0F, 0.0F, -2.0F, 8, 12, 4);
        this.piece("Right Arm", 2, 40, 16, -2.0F, -2.0F, -2.0F, 3, 6, 4);
        this.piece("Left Arm", 2, 40, 16, -1.0F, -2.0F, -2.0F, 3, 6, 4);

        for (String s : new String[]{"right", "left"}) {
            this.piece("arm_lower_" + s, 2, 40, 22, -1.5F, 0.0F, -2.0F, 3, 4, 4);
            this.piece("hand_" + s, 2, 40, 26, -1.5F, 0.0F, -2.0F, 3, 2, 4);
        }

        this.legArmor.keySet().forEach(bone -> this.armor.put(bone, new IceFemaleEquipmentLayer.Piece(4, null)));
    }

    private void piece(String bone, int slot, int u, int v, float x, float y, float z, int w, int h, int d) {
        MeshDefinition meshdefinition = new MeshDefinition();
        meshdefinition.getRoot()
            .addOrReplaceChild(
                "piece",
                CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, (float)w, (float)h, (float)d, new CubeDeformation(0.6F)),
                PartPose.ZERO
            );
        this.armor.put(bone, new IceFemaleEquipmentLayer.Piece(slot, LayerDefinition.create(meshdefinition, 64, 32).bakeRoot().getChild("piece")));
    }

    private void renderTrident(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, float slide) {
        boolean vanilla = stack.is(Items.TRIDENT);
        pose.translate(0.0D, -0.09375D, (double)(slide - (float)(vanilla ? 12 : 15)) / 16.0D);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        RenderType type = vanilla
            ? this.trident.renderType(TridentModel.TEXTURE)
            : HumanoidStatueMaterials.body(TideTridentEntityRenderer.TRIDENT);
        VertexConsumer foil = buffers.getBuffer(type);
        if (vanilla) {
            // 1.21.1: Model#renderToBuffer takes one packed colour int.
            this.trident.renderToBuffer(pose, foil, light, OverlayTexture.NO_OVERLAY, -1);
        } else {
            this.tideTrident.renderToBuffer(pose, foil, light, OverlayTexture.NO_OVERLAY, -1);
        }
    }

    private void renderKatana(DragonBaseEntity dragon, ItemStack held, boolean left, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemDisplayContext display = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        float offset = KatanaSheathLayer.gripOffset(held);
        pose.translate(left ? -offset : offset, offset, 0);
        DragonGeometry.item(dragon, held, display, left, pose, buffers, light);
    }

    public void renderForBone(
        PoseStack pose,
        IceFemaleAnimatable animatable,
        PoseBone bone,
        RenderType renderType,
        MultiBufferSource buffers,
        VertexConsumer vertices,
        float partial,
        int light,
        int overlay
    ) {
        DragonBaseEntity dragon = (DragonBaseEntity)this.parent.getCurrentEntity();
        if (!dragon.isInvisible()) {
            IceFemaleModel model = (IceFemaleModel)this.parent.getGeoModel();
            // 1.2.7: the player-style katana sheath hangs from the dragon's Left Leg bone.
            if (!bone.isHidden() && bone.getName().equals("Left Leg")) {
                ItemStack blade = DragonHands.availableMainHand(dragon);
                if (SpecialWeapons.isDragonKatana(blade)) {
                    pose.pushPose();

                    try {
                        bone.toPivot(pose);
                        KatanaSheathLayer.renderMounted(pose, buffers, light, overlay, -3.3D, KatanaSheathLayer.style(blade));
                    } finally {
                        pose.popPose();
                        buffers.getBuffer(renderType);
                    }
                }
            }

            // 1.2: the humanoid dragon's main/off-hand items are drawn on hand_right/hand_left
            // (stowed while sitting/sleeping by the model layer).
            if (!bone.isHidden()
                && (bone.getName().equals("hand_right") || bone.getName().equals("hand_left"))
                && !model.heldItemsStowed()) {
                boolean left = bone.getName().equals("hand_left");
                ItemStack held = left
                    ? (model.tridentPose() ? ItemStack.EMPTY : DragonHands.offHand(dragon))
                    : DragonHands.availableMainHand(dragon);
                if (!left && model.airTridentReleased() && SpecialWeapons.isTrident(held)) {
                    held = ItemStack.EMPTY;
                }

                if (!held.isEmpty()) {
                    pose.pushPose();

                    try {
                        bone.toPivot(pose);
                        if (left || !held.is(Items.TRIDENT) && !held.is(IafItems.TIDE_TRIDENT.get())) {
                            double slide = !left && model.tridentPose() && SpecialWeapons.isTrident(held)
                                ? (double)(model.tridentGripZ() / 16.0F)
                                : 0.0D;
                            pose.translate(0.0D, -0.09375D, slide);
                            pose.mulPose(Axis.XP.rotationDegrees(left ? -90.0F : -80.0F));
                            if (SpecialWeapons.isDragonKatana(held)) {
                                this.renderKatana(dragon, held, left, pose, buffers, light);
                            } else {
                                DragonGeometry.item(
                                    dragon,
                                    held,
                                    left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                                    left,
                                    pose,
                                    buffers,
                                    light
                                );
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

            IceFemaleEquipmentLayer.Piece piece = this.armor.get(bone.getName());
            if (piece != null && dragon.dragonInventory != null) {
                ItemStack stack = dragon.dragonInventory.getItem(piece.slot());
                if (!stack.isEmpty()) {
                    if (piece.slot() == 1
                        && !dragon.isMale()
                        && !bone.isHidden()
                        && ServiceDragonArmorItem.styleOf(stack) == ServiceDragonArmorItem.Style.XIA) {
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
                    bone.toPivot(pose);
                    pose.scale(-1.0F, -1.0F, 1.0F);
                    CustomHeadLayer.translateToHead(pose, CustomHeadLayer.Transforms.DEFAULT);
                    DragonGeometry.item(dragon, dragon.getOffhandItem(), ItemDisplayContext.HEAD, false, pose, buffers, light);
                } finally {
                    pose.popPose();
                    buffers.getBuffer(renderType);
                }
            }
        }
    }

    void drawArmor(PoseStack pose, PoseBone bone, MultiBufferSource buffers, int light) {
        DragonBaseEntity dragon = (DragonBaseEntity)this.parent.getCurrentEntity();
        IceFemaleEquipmentLayer.Piece piece = this.armor.get(bone.getName());
        ItemStack stack = dragon.dragonInventory.getItem(piece.slot());
        pose.pushPose();

        try {
            ServiceDragonArmorItem.Style style = ServiceDragonArmorItem.styleOf(stack);
            if (style == null) {
                FemaleChestplateMaterial material = piece.slot() == 3 ? FemaleChestplateMaterial.of(stack) : null;
                FemaleChestplateMesh shell = FemaleChestplateResources.INSTANCE.forEquipment(dragon.isMale(), piece.slot(), bone.getName(), material);
                if (shell != null) {
                    shell.render(pose, buffers.getBuffer(HumanoidStatueMaterials.armor(material.texture)), light, material);
                }

                bone.toPivot(pose);
                pose.scale(-1.0F, -1.0F, 1.0F);
                if (!stack.isEmpty()) {
                    NativeMetalArmor metal = NativeMetalArmor.of(stack);
                    if (metal != null) {
                        this.nativeArmor
                            .computeIfAbsent(metal, NativeMetalEquipment::new)
                            .render(
                                bone.getName(),
                                pose,
                                buffers.getBuffer(HumanoidStatueMaterials.armor(metal.texture(piece.slot(), bone.getName()))),
                                light
                            );
                        return;
                    } else if (!dragon.isMale() && piece.slot() == 3 && FemaleChestplateMaterial.of(stack) != null) {
                        VertexConsumer armorBuffer = buffers.getBuffer(HumanoidStatueMaterials.armor(material.texture));
                        piece.model()
                            .render(
                                pose,
                                armorBuffer,
                                light,
                                OverlayTexture.NO_OVERLAY,
                                packColor(material.red, material.green, material.blue)
                            );
                        return;
                    } else if (FemaleChestplateMaterial.of(stack) != null || stack.has(DataComponents.EQUIPPABLE)) {
                        Identifier resourcelocation = BuiltInRegistries.ITEM.getKey(stack.getItem());
                        String s = resourcelocation == null ? "" : resourcelocation.getPath();
                        String s1 = s.contains("gold")
                            ? "gold"
                            : (s.contains("diamond") ? "diamond" : (s.contains("dragonsteel") || s.contains("netherite") ? "netherite" : "iron"));
                        float f = 1.0F;
                        float f1 = 1.0F;
                        float f2 = 1.0F;
                        if (s.contains("fire")) {
                            f1 = 0.55F;
                            f2 = 0.4F;
                        } else if (s.contains("ice")) {
                            f = 0.55F;
                            f1 = 0.8F;
                        } else if (s.contains("lightning")) {
                            f1 = 0.6F;
                        }

                        int i = piece.slot() == 4 ? LegArmorMesh.textureLayer(bone.getName()) : 1;
                        VertexConsumer vertexconsumer1 = buffers.getBuffer(
                            HumanoidStatueMaterials.armor(
                                Identifier.fromNamespaceAndPath("minecraft", "textures/entity/equipment/" + (i == 2 ? "humanoid_leggings/" : "humanoid/") + s1 + ".png")
                            )
                        );
                        if (piece.slot() == 4) {
                            this.legArmor.get(bone.getName()).render(pose, vertexconsumer1, light, f, f1, f2);
                        } else {
                            piece.model().render(pose, vertexconsumer1, light, OverlayTexture.NO_OVERLAY, packColor(f, f1, f2));
                        }
                    }
                }

                return;
            }

            if (!bone.isHidden()) {
                ServiceArmorResources resources = ServiceArmorResources.of(style);
                if (resources.slotForBone(bone.getName()) != piece.slot()) {
                    throw new IllegalStateException("Dragon attire slot mismatch: " + bone.getName());
                }

                Identifier texture = ServiceDragonArmorTextures.dyedTexture(resources.humanTexture(dragon.isMale()), stack);
                VertexConsumer armorBuffer = buffers.getBuffer(HumanoidStatueMaterials.armor(texture));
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
            this.drawAttire(pose, veil, buffers.getBuffer(HumanoidStatueMaterials.veil(resources.humanTexture(false))), light);
        }
    }

    private void drawAttire(PoseStack pose, List<GeoCube> cubes, VertexConsumer vertices, int light) {
        for (GeoCube cube : cubes) {
            pose.pushPose();

            try {
                // 4.9.2: renderCube takes one packed colour int (was r,g,b,a floats).
                this.parent.renderCube(pose, cube, vertices, light, OverlayTexture.NO_OVERLAY, -1);
            } finally {
                pose.popPose();
            }
        }
    }

    private static int packColor(float red, float green, float blue) {
        return 0xFF000000 | (toByte(red) << 16) | (toByte(green) << 8) | toByte(blue);
    }

    private static int toByte(float value) {
        int i = (int) (value * 255.0F + 0.5F);
        return i < 0 ? 0 : Math.min(i, 255);
    }

    private static record Piece(int slot, ModelPart model) {
    }
}
