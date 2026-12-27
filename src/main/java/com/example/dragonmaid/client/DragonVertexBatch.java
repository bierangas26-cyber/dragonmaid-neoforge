package com.example.dragonmaid.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferVertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.DefaultedVertexConsumer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * [PORT-DEGRADE] 1.2.7 的 Sodium/Iris 快速路径已移除：Forge 1.20.1 没有
 * net.caffeinemc.mods.sodium / net.irisshaders.iris 的编译期 API。
 * 这里只保留原版 BufferBuilder 批量写入（NEW_ENTITY / 36 字节 stride / QUADS），
 * 对外方法签名不变，供 ContinuousWingMesh 与 IceFemaleRenderer 继续调用。
 */
final class DragonVertexBatch {
   private static final int STRIDE = 36;
   private static final DragonVertexBatch.BufferFields FIELDS = hasOptiFine() ? null : findBufferFields();
   private static final ByteBuffer DATA = ByteBuffer.allocateDirect(36864).order(ByteOrder.nativeOrder());

   private DragonVertexBatch() {
   }

   private static boolean hasOptiFine() {
      try {
         Class.forName("net.optifine.Config", false, BufferBuilder.class.getClassLoader());
         return true;
      } catch (ClassNotFoundException var1) {
         return false;
      } catch (LinkageError var2) {
         return true;
      }
   }

   private static DragonVertexBatch.BufferFields findBufferFields() {
      try {
         MethodHandles.Lookup lookup = MethodHandles.lookup();
         // [PORT-FIX] ObfuscationReflectionHelper 需要 SRG 字段名（1.20.1 Forge 生产包）。
         Field format = ObfuscationReflectionHelper.findField(BufferBuilder.class, "f_85658_");
         Field mode = ObfuscationReflectionHelper.findField(BufferBuilder.class, "f_85657_");
         Field vertices = ObfuscationReflectionHelper.findField(BufferBuilder.class, "f_85654_");
         Field defaultColor = ObfuscationReflectionHelper.findField(DefaultedVertexConsumer.class, "f_85824_");
         MethodHandles.Lookup builderLookup = MethodHandles.privateLookupIn(BufferBuilder.class, lookup);
         MethodHandles.Lookup colorLookup = MethodHandles.privateLookupIn(DefaultedVertexConsumer.class, lookup);
         return new DragonVertexBatch.BufferFields(builderLookup.unreflectVarHandle(format), builderLookup.unreflectVarHandle(mode), builderLookup.unreflectVarHandle(vertices), colorLookup.unreflectVarHandle(defaultColor));
      } catch (RuntimeException | ReflectiveOperationException var7) {
         LogUtils.getLogger().debug("Dragon vertex batching is unavailable", var7);
         return null;
      }
   }

   static BufferBuilder target(VertexConsumer consumer) {
      if (FIELDS != null && consumer.getClass() == BufferBuilder.class) {
         BufferBuilder builder = (BufferBuilder)consumer;
         if (builder.building() && FIELDS.mode().get(builder) == Mode.QUADS) {
            Object unavailable = FIELDS.format().get(builder);
            if (unavailable instanceof VertexFormat) {
               VertexFormat format = (VertexFormat)unavailable;
               if (((Integer)FIELDS.vertices().get(builder) & 3) == 0 && !((Boolean)FIELDS.defaultColorSet().get(builder)) && builder.currentElement() == format.getElements().get(0)) {
                  return format == DefaultVertexFormat.NEW_ENTITY && format.getVertexSize() == 36 ? builder : null;
               }
            }
         }
      }

      return null;
   }

   static int color(float red, float green, float blue, float alpha) {
      return (int)(red * 255.0F) & 255 | ((int)(green * 255.0F) & 255) << 8 | ((int)(blue * 255.0F) & 255) << 16 | ((int)(alpha * 255.0F) & 255) << 24;
   }

   static int normal(float x, float y, float z) {
      return BufferVertexConsumer.normalIntValue(x) & 255 | (BufferVertexConsumer.normalIntValue(y) & 255) << 8 | (BufferVertexConsumer.normalIntValue(z) & 255) << 16;
   }

   static void vertex(BufferBuilder builder, float x, float y, float z, float u, float v, int color, int overlay, int light, int normal) {
      if (!DATA.hasRemaining()) {
         flush(builder);
      }

      DATA.putFloat(x).putFloat(y).putFloat(z).putInt(color).putFloat(u).putFloat(v).putInt(overlay).putInt(light).putInt(normal);
   }

   static void flush(BufferBuilder builder) {
      if (DATA.position() != 0) {
         builder.putBulkData(DATA.flip());
         DATA.clear();
      }
   }

   private static record BufferFields(VarHandle format, VarHandle mode, VarHandle vertices, VarHandle defaultColorSet) {
   }
}
