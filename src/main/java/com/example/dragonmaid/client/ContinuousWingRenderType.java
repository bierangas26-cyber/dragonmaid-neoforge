package com.example.dragonmaid.client;

import com.example.dragonmaid.mixin.client.WingRenderTypeAccessor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.RenderType;

final class ContinuousWingRenderType extends RenderType {
   private static final Map<RenderType, RenderType> CACHE = new LinkedHashMap(16, 0.75F, true);
   final RenderType original;

   private ContinuousWingRenderType(RenderType original) {
      super("dragonmaid_continuous_wing", original.format(), original.mode(), original.bufferSize(), original.affectsCrumbling(), ((WingRenderTypeAccessor)original).dragonmaid$wingSortOnUpload(), () -> {
         original.setupRenderState();
         RenderSystem.enableCull();
      }, original::clearRenderState);
      this.original = original;
   }

   static RenderType of(RenderType type) {
      if (type instanceof ContinuousWingRenderType) {
         return type;
      } else {
         RenderType found = (RenderType)CACHE.get(type);
         if (found != null) {
            return found;
         } else {
            found = new ContinuousWingRenderType(type);
            CACHE.put(type, found);
            if (CACHE.size() > 96) {
               Iterator<RenderType> oldest = CACHE.keySet().iterator();
               oldest.next();
               oldest.remove();
            }

            return found;
         }
      }
   }

   static void clear() {
      CACHE.clear();
   }

   public Optional<RenderType> outline() {
      return this.original.outline().map(ContinuousWingRenderType::of);
   }

   public boolean isOutline() {
      return this.original.isOutline();
   }
}
