package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.data.DragonForms;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.LoggerFactory;

final class IceFemaleRenderer {
    private final IceFemaleModel model;
    private final IceFemaleAnimatable animatable;
    private DragonBaseEntity currentEntity;
    IceFemaleModel getGeoModel() { return model; }
    IceFemaleAnimatable getAnimatable() { return animatable; }
    DragonBaseEntity getCurrentEntity() { return currentEntity; }

    private final FemaleDragonAssets assets;
    private final int stage;
    private Matrix4f mouthRenderInverse;
    private PoseGeometry wingBakedModel;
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
    private final ArrayList<IceFemaleRenderer.ArmorDraw> armorDraws = new ArrayList<>();
    private final PoseStack veilPose = new PoseStack();
    private boolean collectingVeil;
    private boolean veilQueued;
    private boolean worldRender;
    private boolean previewRender;
    private boolean collectingArmor;
    private final RescueTailLayer rescueTail = new RescueTailLayer();
    private BufferBuilder bodyBatch;
    private int armorDrawCount;

    IceFemaleRenderer(Context context, FemaleDragonAssets assets, int stage) {
        this.model = new IceFemaleModel(context, assets, stage);
        this.animatable = new IceFemaleAnimatable(assets);
        this.assets = assets;
        this.stage = stage;
        this.equipment = new IceFemaleEquipmentLayer(this, context);
        this.tailArmor = new TailArmorLayer(this);
    }

    public Identifier getTextureLocation(IceFemaleAnimatable animatable) {
        return this.getTextureLocation((DragonBaseEntity)this.getCurrentEntity());
    }

    /**
     * 1.2: 冰龙处于「霜尾」状态时改用 frosty_ 贴图（CE 2.0 的 variant 是颜色名，
     * 由 {@link FemaleDragonAssets#frostyTexture(int, DragonBaseEntity)} 解析）。
     */
    public Identifier getTextureLocation(DragonBaseEntity dragon) {
        WardrobeTextures.Skin skin = this.skin(dragon);
        return skin == null ? this.originalTexture(dragon) : skin.texture;
    }

    private WardrobeTextures.Skin skin(DragonBaseEntity dragon) {
        if (dragon == null) {
            return null;
        } else {
            Appearance look = this.previewLook == null ? Appearance.of(dragon) : this.previewLook;
            return WardrobeTextures.INSTANCE.resolve(this.assets, this.stage, Appearance.color(dragon), look, this.originalTexture(dragon));
        }
    }

    private Identifier originalTexture(DragonBaseEntity dragon) {
        if (dragon == null) {
            return this.assets.texture(this.stage, 0);
        }

        return this.assets.species.equals("ice") && DragonForms.state(dragon).dragonmaid$hasFrostyTail()
            ? this.assets.frostyTexture(this.stage, dragon)
            : this.assets.texture(this.stage, dragon);
    }

    public void render(DragonBaseEntity dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        ((IceFemaleAnimatable)this.animatable).prepare(dragon);
        this.mouthRenderInverse = ClientMouthEffects.begin(dragon, pose);
        this.previewRender = ClientMouthEffects.isGuiPreview();
        this.worldRender = !this.previewRender && dragon.level() == Minecraft.getInstance().level;

        try {
            currentEntity = dragon;
            PoseGeometry geometry = model.getBakedModel(model.getModelResource(animatable));
            model.setCustomAnimations(animatable, dragon.getId(), animatable.frame(dragon, partial, model));
            float scale = DragonForms.modelScale(dragon);
            pose.pushPose();
            try {
                pose.scale(scale, scale, scale);
                pose.mulPose(Axis.YP.rotationDegrees(180 - ClientTailSweepAnimations.bodyYaw(dragon, partial, yaw)));
                pose.translate(0, 0.01F, 0);
                RenderType body = HumanoidStatueMaterials.body(getTextureLocation(dragon));
                VertexConsumer vertices = buffers.getBuffer(body);
                int overlay = OverlayTexture.pack(0, OverlayTexture.v(dragon.hurtTime > 0));
                for (PoseBone root : geometry.topLevelBones()) {
                    renderRecursively(pose, animatable, root, body, buffers, vertices, false, partial, light, overlay, -1);
                }
            } finally {
                pose.popPose();
            }
        } finally {
            this.mouthRenderInverse = null;
            this.currentEntity = null;
            this.worldRender = this.previewRender = false;
        }
    }

    void renderFitting(DragonBaseEntity dragon, Appearance look, float yaw, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        Appearance previous = this.previewLook;
        this.previewLook = look;

        try {
            this.renderMenuPreview(dragon, yaw, pose, buffers, light, partial);
        } finally {
            this.previewLook = previous;
        }
    }

    /** 1.2.7: deferred equipment/tail-armor queue; returns false when immediate drawing is required. */
    boolean queueArmor(PoseStack pose, PoseBone bone, boolean tail) {
        if (!this.collectingArmor) {
            return false;
        }

        if (this.armorDrawCount == this.armorDraws.size()) {
            this.armorDraws.add(new IceFemaleRenderer.ArmorDraw());
        }

        IceFemaleRenderer.ArmorDraw draw = this.armorDraws.get(this.armorDrawCount++);
        draw.pose.last().pose().set(pose.last().pose());
        draw.pose.last().normal().set(pose.last().normal());
        draw.bone = bone;
        draw.tail = tail;
        return true;
    }

    /** 1.2.7: remembers the Head-bone matrix so the translucent veil can be drawn after the body. */
    void queueVeil(PoseStack pose, PoseBone bone) {
        if (this.collectingVeil && bone.getName().equals("Head")) {
            this.veilPose.last().pose().set(pose.last().pose());
            this.veilPose.last().normal().set(pose.last().normal());
            this.veilQueued = true;
        }
    }

    /** 1.2.7: menu/starter-screen 3D preview with an isolated idle sample. */
    void renderMenuPreview(DragonBaseEntity dragon, float yaw, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        PoseGeometry baked = this.model.getBakedModel(this.model.getModelResource((IceFemaleAnimatable)this.animatable));
        Collection<PoseBone> bones = this.model.geometry.bones();
        if (this.menuRig == null || !this.menuRig.matches(bones)) {
            this.menuRig = new SharedAnimationPose(bones);
            this.menuSaved = this.menuRig.buffer();
            this.menuPose = this.menuRig.buffer();
        }

        this.menuRig.capture(this.menuSaved);
        DragonBaseEntity previous = (DragonBaseEntity)this.currentEntity;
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
            this.menuRig.sample(
                this.model.getAnimation((IceFemaleAnimatable)this.animatable, "animation.dragon_shared.idle"),
                (double)((float)dragon.tickCount + partial),
                this.menuPose
            );
            this.menuRig.apply(this.menuPose);
            float scale = DragonForms.modelScale(dragon);
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            pose.translate(0.0F, 0.01F, 0.0F);
            RenderType body = HumanoidStatueMaterials.body(this.getTextureLocation(dragon));
            VertexConsumer vertices = buffers.getBuffer(body);

            for (PoseBone bone : baked.topLevelBones()) {
                this.renderRecursively(
                    pose,
                    (IceFemaleAnimatable)this.animatable,
                    bone,
                    body,
                    buffers,
                    vertices,
                    false,
                    partial,
                    light,
                    OverlayTexture.NO_OVERLAY,
                    -1
                );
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
        this.bodyBatch = null;
        this.armorDrawCount = 0;
        this.collectingArmor = false;
        this.collectingVeil = this.veilQueued = false;
        boolean flag = ((IceFemaleAnimatable)this.animatable).clearWorldState();
        ((IceFemaleModel)this.model).clearWorldState();
        return flag;
    }

    void renderStatue(DragonBaseEntity dragon, float yaw, PoseStack pose, MultiBufferSource buffers, int light, Identifier material) {
        PoseGeometry bakedgeomodel = this.model.getBakedModel(this.model.getModelResource((IceFemaleAnimatable)this.animatable));
        List<PoseBone> list = this.model.geometry.bones().stream().map(bonex -> (PoseBone)bonex).toList();
        SharedAnimationPose sharedanimationpose = new SharedAnimationPose(list);
        float[] afloat = sharedanimationpose.buffer();
        float[] afloat1 = sharedanimationpose.buffer();
        sharedanimationpose.capture(afloat);
        ArrayList<boolean[]> arraylist = new ArrayList<>(list.size());

        for (PoseBone geobone : list) {
            arraylist.add(new boolean[]{geobone.isHidden(), geobone.isHidingChildren()});
        }

        DragonBaseEntity entitydragonbase = (DragonBaseEntity)this.currentEntity;
        Matrix4f matrix4f = this.mouthRenderInverse;
        // 1.2: 坐/睡/死亡姿势下要把手里的物品收起来（手部挂点不渲染手持物）
        IceFemaleModel humanoidModel = (IceFemaleModel)this.model;
        boolean previousStowed = humanoidModel.heldItemsStowed();
        this.currentEntity = dragon;
        this.mouthRenderInverse = null;
        PoseStack posestack = new PoseStack();
        posestack.last().pose().set(pose.last().pose());
        posestack.last().normal().set(pose.last().normal());
        posestack.pushPose();

        try {
            boolean flag = dragon.isSleeping() || DragonForms.isSeated(dragon) || dragon.isModelDead();
            humanoidModel.setHeldItemsStowed(dragon.isSleeping() || DragonForms.isSeated(dragon));
            String s = dragon.isModelDead()
                ? this.assets.sitPrefix + ".injury_breath"
                : (
                    dragon.isSleeping()
                        ? this.assets.sleepPrefix + ".sleep"
                        : (DragonForms.isSeated(dragon) ? this.assets.sitPrefix + ".sit" : "animation.dragon_shared.idle")
                );
            sharedanimationpose.sample(this.model.getAnimation((IceFemaleAnimatable)this.animatable, s), 0.0, afloat1);
            sharedanimationpose.apply(afloat1);
            this.model.getBone("sleep_eyelids").ifPresent(bonex -> bonex.setHidden(!flag));
            float f = DragonForms.modelScale(dragon);
            posestack.scale(f, f, f);
            posestack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            posestack.translate(0.0F, 0.01F, 0.0F);
            MultiBufferSource multibuffersource = HumanoidStatueMaterials.wrap(buffers, material);
            MultiBufferSource multibuffersource1 = type -> untinted(multibuffersource.getBuffer(type));
            RenderType rendertype = HumanoidStatueMaterials.body(this.getTextureLocation(dragon));
            VertexConsumer vertexconsumer = multibuffersource1.getBuffer(rendertype);

            for (PoseBone geobone1 : bakedgeomodel.topLevelBones()) {
                this.renderRecursively(
                    posestack,
                    (IceFemaleAnimatable)this.animatable,
                    geobone1,
                    rendertype,
                    multibuffersource1,
                    vertexconsumer,
                    false,
                    0.0F,
                    light,
                    OverlayTexture.NO_OVERLAY,
                    -1
                );
            }

        } finally {
            humanoidModel.setHeldItemsStowed(previousStowed);
            posestack.popPose();
            this.currentEntity = entitydragonbase;
            this.mouthRenderInverse = matrix4f;
            sharedanimationpose.apply(afloat);
            int j = 0;
            for (PoseBone part : list) {
                boolean[] visibility = arraylist.get(j++);
                part.setHidden(visibility[0]);
                part.setChildrenHidden(visibility[1]);
            }
        }
    }

    private static VertexConsumer untinted(final VertexConsumer sink) {
        return new VertexConsumer() {
            public VertexConsumer setColor(int color) { sink.setColor(-1); return this; }
            public VertexConsumer setLineWidth(float width) { sink.setLineWidth(width); return this; }
            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                sink.addVertex(x, y, z);
                return this;
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                sink.setColor(255, 255, 255, 255);
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                sink.setUv(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                sink.setUv1(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                sink.setUv2(u, v);
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                sink.setNormal(x, y, z);
                return this;
            }
        };
    }

    public void renderRecursively(
        PoseStack pose,
        IceFemaleAnimatable animatable,
        PoseBone bone,
        RenderType type,
        MultiBufferSource buffers,
        VertexConsumer vertices,
        boolean reRender,
        float partial,
        int light,
        int overlay,
        int colour
    ) {
        if (this.replacement != null && (bone.getName().equals("wing_right") || bone.getName().equals("wing_left"))) {
            return;
        }
        boolean root = this.wingDepth++ == 0;

        try {
            if (root) {
                    this.collectingArmor = (this.worldRender || this.previewRender) && !reRender && type != null && !type.isOutline();
                this.collectingVeil = !reRender && type != null && !type.isOutline();
                DragonBaseEntity dragon = (DragonBaseEntity)this.getCurrentEntity();
                    this.activeSkin = this.skin(dragon);
                if (this.collectingArmor
                    && dragon.getOffhandItem().isEmpty()
                    && DragonHands.availableMainHand(dragon).isEmpty()
                    && DragonHands.offHand(dragon).isEmpty()) {
                    this.bodyBatch = DragonVertexBatch.target(vertices);
                }

                Identifier location = this.model.getModelResource(animatable);
                ContinuousWingMesh profile = ContinuousWingResources.INSTANCE.get(location);
                PoseGeometry baked = this.model.getBakedModel(location);
                    if (dragon != null && type != null && type.mode() == Mode.QUADS) {
                        Appearance look = this.previewLook == null ? Appearance.of(dragon) : this.previewLook;
                        String id = look.id(Appearance.Slot.WING);
                        if (!id.isEmpty()) {
                            this.wingPart = Appearance.variant(id, Appearance.key(Appearance.species(dragon), this.assets.male, this.stage, Appearance.color(dragon)));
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
                        } catch (IllegalArgumentException illegalargumentexception) {
                            LoggerFactory.getLogger("DragonMaidWings")
                                .warn("Keeping original {} wings: {}", profile.id, illegalargumentexception.getMessage());
                        }
                    }
                }

                this.activeWing = this.replacement == null && type != null
                        && type.mode() == Mode.QUADS
                        && this.wingBinding != null
                        && this.wingBinding.update()
                    ? this.wingBinding
                    : null;
            }

            if (this.worldRender && this.collectingArmor && "tail_1".equals(bone.getName())) {
                this.rescueTail.capture(pose, bone, (DragonBaseEntity)this.getCurrentEntity(), partial);
            }
            pose.pushPose();
            try {
                bone.transform(pose);
                renderCubesOfBone(pose, bone, vertices, light, overlay, colour);
                if (!reRender) applyRenderLayersForBone(pose, animatable, bone, type, buffers, vertices, partial, light, overlay);
                if (!bone.isHidingChildren()) {
                    for (PoseBone child : bone.getChildBones()) {
                        renderRecursively(pose, animatable, child, type, buffers, vertices, reRender, partial, light, overlay, colour);
                    }
                }
            } finally {
                pose.popPose();
            }
            if (root && this.bodyBatch != null) {
                DragonVertexBatch.flush(this.bodyBatch);
                this.bodyBatch = null;
            }

            if (root && this.replacement != null) {
                Identifier texture = WardrobeTextures.INSTANCE.wingTexture(this.wingPart);
                RenderType layer = type.isOutline() ? RenderTypes.outline(texture)
                    : (colourAlpha(colour) < 1.0F ? HumanoidStatueMaterials.veil(texture) : HumanoidStatueMaterials.body(texture));
                this.activeWing = this.replacement.bound;
                this.drawPart(pose, this.replacement.root, buffers.getBuffer(layer), light, overlay, colour);
                this.drawMembrane(pose, buffers, layer, light, overlay, colour);
            } else if (root && this.activeWing != null) {
                this.drawMembrane(pose, buffers, type, light, overlay, colour);
            }

            if (root && this.collectingArmor) {
                this.collectingArmor = false;

                for (int i = 0; i < this.armorDrawCount; i++) {
                    IceFemaleRenderer.ArmorDraw draw = this.armorDraws.get(i);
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
                this.rescueTail.draw(buffers, colourAlpha(colour));
            }
        } finally {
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

                for (int i = 0; i < this.armorDrawCount; i++) {
                    this.armorDraws.get(i).bone = null;
                }

                this.armorDrawCount = 0;
            }
        }
    }

    private void drawMembrane(PoseStack pose, MultiBufferSource buffers, RenderType type, int light, int overlay, int colour) {
        int winding = this.previewRender && pose.last().pose().determinant3x3() < 0 ? -1 : 0;
        this.activeWing.draw(pose, buffers.getBuffer(HumanoidStatueMaterials.culled(type)), light, overlay,
            colourRed(colour), colourGreen(colour), colourBlue(colour), colourAlpha(colour), winding);
    }

    private void drawPart(PoseStack pose, PoseBone bone, VertexConsumer vertices, int light, int overlay, int colour) {
        pose.pushPose();
        try {
            bone.transform(pose);
            renderCubesOfBone(pose, bone, vertices, light, overlay, colour);
            for (PoseBone child : bone.getChildBones()) {
                drawPart(pose, child, vertices, light, overlay, colour);
            }
        } finally {
            pose.popPose();
        }
    }

    public void renderCubesOfBone(PoseStack pose, PoseBone bone, VertexConsumer vertices, int light, int overlay, int colour) {
        if (!bone.isHidden() && !bone.getCubes().isEmpty()) {
            BufferBuilder batch = this.bodyBatch != null ? this.bodyBatch : DragonVertexBatch.target(vertices);
            float red = colourRed(colour);
            float green = colourGreen(colour);
            float blue = colourBlue(colour);
            float alpha = colourAlpha(colour);
            int packedColor = DragonVertexBatch.color(red, green, blue, alpha);

            for (GeoCube cube : this.activeSkin == null ? bone.getCubes() : this.activeSkin.cubes(bone)) {
                if (this.activeWing == null || !this.activeWing.hiddenCubes.contains(cube)) {
                    if (cube.rotation().lengthSqr() == 0.0D) {
                        this.drawCube(pose.last(), cube, vertices, batch, packedColor, light, overlay, red, green, blue, alpha);
                    } else {
                        pose.pushPose();

                        try {
                            rotateCube(pose, cube);
                            this.drawCube(pose.last(), cube, vertices, batch, packedColor, light, overlay, red, green, blue, alpha);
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

    public void renderCube(PoseStack pose, GeoCube cube, VertexConsumer vertices, int light, int overlay, int colour) {
        if (cube.rotation().lengthSqr() != 0.0D) {
            rotateCube(pose, cube);
        }

        BufferBuilder batch = DragonVertexBatch.target(vertices);
        float red = colourRed(colour);
        float green = colourGreen(colour);
        float blue = colourBlue(colour);
        float alpha = colourAlpha(colour);
        this.drawCube(
            pose.last(),
            cube,
            vertices,
            batch,
            DragonVertexBatch.color(red, green, blue, alpha),
            light,
            overlay,
            red,
            green,
            blue,
            alpha
        );
        if (batch != null) {
            DragonVertexBatch.flush(batch);
        }
    }

    private static void rotateCube(PoseStack pose, GeoCube cube) {
        cube.translateToPivotPoint(pose);
        cube.rotate(pose);
        cube.translateAwayFromPivotPoint(pose);
    }

    private void drawCube(
        PoseStack.Pose pose,
        GeoCube cube,
        VertexConsumer out,
        BufferBuilder batch,
        int color,
        int light,
        int overlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        for (GeoQuad quad : cube.quads()) {
            if (quad != null) {
                pose.normal().transform(this.cubeNormal.set(quad.normalVec()));
                this.cubeNormal.normalize();
                float nx = this.cubeNormal.x;
                float ny = this.cubeNormal.y;
                float nz = this.cubeNormal.z;
                int normal = batch == null ? 0 : DragonVertexBatch.normal(nx, ny, nz);

                for (GeoVertex vertex : quad.vertices()) {
                    Vector3f point = PoseGeometry.position(vertex);
                    pose.pose().transform(this.cubeVertex.set(point.x(), point.y(), point.z(), 1.0F));
                    if (batch != null) {
                        DragonVertexBatch.vertex(
                            batch,
                            this.cubeVertex.x,
                            this.cubeVertex.y,
                            this.cubeVertex.z,
                            vertex.texU(),
                            vertex.texV(),
                            color,
                            overlay,
                            light,
                            normal
                        );
                    } else {
                        out.addVertex(this.cubeVertex.x, this.cubeVertex.y, this.cubeVertex.z)
                            .setColor(red, green, blue, alpha)
                            .setUv(vertex.texU(), vertex.texV())
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(nx, ny, nz);
                    }
                }
            }
        }
    }

    private static float colourAlpha(int colour) {
        return (float)(colour >> 24 & 255) / 255.0F;
    }

    private static float colourRed(int colour) {
        return (float)(colour >> 16 & 255) / 255.0F;
    }

    private static float colourGreen(int colour) {
        return (float)(colour >> 8 & 255) / 255.0F;
    }

    private static float colourBlue(int colour) {
        return (float)(colour & 255) / 255.0F;
    }

    public void applyRenderLayersForBone(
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
        if (this.mouthRenderInverse != null && bone.getName().equals("Head")) {
            pose.pushPose();
            bone.toPivot(pose);
            ClientMouthEffects.capture((DragonBaseEntity)this.getCurrentEntity(), this.mouthRenderInverse, pose, 0.0F, 0.09375F, -0.253125F, partial);
            pose.popPose();
            this.mouthRenderInverse = null;
        }

        equipment.renderForBone(pose, animatable, bone, renderType, buffers, vertices, partial, light, overlay);
        tailArmor.renderForBone(pose, animatable, bone, renderType, buffers, vertices, partial, light, overlay);
    }

    private static final class ArmorDraw {
        final PoseStack pose = new PoseStack();
        PoseBone bone;
        boolean tail;

        private ArmorDraw() {
        }
    }
}
