package com.example.dragonmaid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Snapshot animated mesh output before returning to the submit queue. A second dragon or a
 * wardrobe preview can change every joint before the GPU batch is built.
 */
public final class DragonGeometry implements MultiBufferSource, AutoCloseable {
    final SubmitNodeCollector collector;
    private final Map<RenderType, Batch> batches = new LinkedHashMap<>();

    public DragonGeometry(SubmitNodeCollector collector) { this.collector = collector; }

    @Override public VertexConsumer getBuffer(RenderType type) {
        return batches.computeIfAbsent(type, ignored -> new Batch());
    }

    @Override public void close() {
        PoseStack identity = new PoseStack();
        batches.forEach((type, batch) -> {
            if (batch.size > 0) collector.submitCustomGeometry(identity, type, batch);
        });
        batches.clear();
    }

    static void item(LivingEntity dragon, ItemStack stack, ItemDisplayContext display, boolean left,
                     PoseStack pose, MultiBufferSource source, int light) {
        if (stack.isEmpty() || !(source instanceof DragonGeometry geometry)) return;
        var state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(state, stack, display, dragon);
        state.submit(pose, geometry.collector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    static final class Batch implements VertexConsumer, SubmitNodeCollector.CustomGeometryRenderer {
        // position, ARGB, UV, overlay, light and normal. Store bit patterns for packed attributes.
        private static final int STRIDE = 11;
        private float[] data = new float[STRIDE * 128];
        private int size;
        private int base;
        boolean isEmpty() { return size == 0; }

        public VertexConsumer addVertex(float x, float y, float z) {
            base = size;
            size += STRIDE;
            if (size > data.length) data = Arrays.copyOf(data, data.length << 1);
            data[base] = x;
            data[base + 1] = y;
            data[base + 2] = z;
            return this;
        }

        public VertexConsumer setColor(int r, int g, int b, int a) { return setColor(ARGB.color(a, r, g, b)); }
        public VertexConsumer setColor(int color) { data[base + 3] = Float.intBitsToFloat(color); return this; }
        public VertexConsumer setUv(float u, float v) { data[base + 4] = u; data[base + 5] = v; return this; }
        public VertexConsumer setUv1(int u, int v) { data[base + 6] = Float.intBitsToFloat((v << 16) | (u & 65535)); return this; }
        public VertexConsumer setUv2(int u, int v) { data[base + 7] = Float.intBitsToFloat((v << 16) | (u & 65535)); return this; }
        public VertexConsumer setNormal(float x, float y, float z) {
            data[base + 8] = x; data[base + 9] = y; data[base + 10] = z; return this;
        }
        public VertexConsumer setLineWidth(float width) { throw new UnsupportedOperationException("Mesh batches require quads"); }

        public void render(PoseStack.Pose identity, VertexConsumer sink) {
            for (int i = 0; i < size; i += STRIDE) {
                sink.addVertex(data[i], data[i + 1], data[i + 2], Float.floatToRawIntBits(data[i + 3]),
                    data[i + 4], data[i + 5], Float.floatToRawIntBits(data[i + 6]), Float.floatToRawIntBits(data[i + 7]),
                    data[i + 8], data[i + 9], data[i + 10]);
            }
        }
    }
}
