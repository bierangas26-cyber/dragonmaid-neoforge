package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityStoneStatue;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class HumanoidStatueRenderer {
   private static final ResourceLocation STONE = new ResourceLocation("minecraft", "textures/block/stone.png");
   private static final ResourceLocation[] CRACKS = new ResourceLocation[10];
   private static final Map<EntityStoneStatue, HumanoidStatueRenderer.Cached> CACHE = new WeakHashMap();

   private HumanoidStatueRenderer() {
   }

   public static void clear() {
      CACHE.clear();
      HumanoidStatueMaterials.clear();
   }

   public static boolean render(EntityStoneStatue statue, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      CompoundTag source = statue.getTrappedTag();
      if (source.getCompound("DragonMaid").getBoolean("Humanoid") && (statue.getTrappedEntityType() == IafEntities.FIRE_DRAGON.get() || statue.getTrappedEntityType() == IafEntities.ICE_DRAGON.get() || statue.getTrappedEntityType() == IafEntities.LIGHTNING_DRAGON.get())) {
         if (ClientRegistration.dragonRenderers.isEmpty()) {
            return true;
         } else {
            HumanoidStatueRenderer.Cached cached = (HumanoidStatueRenderer.Cached)CACHE.get(statue);
            if (cached == null || cached.source() != source) {
               EntityDragonBase dragon = null;

               try {
                  dragon = (EntityDragonBase)statue.getTrappedEntityType().create(statue.level());
                  if (dragon != null) {
                     dragon.load(source.copy());
                     dragon.setInvisible(false);
                     dragon.setNoAi(true);
                     dragon.setNoGravity(true);
                  }
               } catch (RuntimeException var13) {
                  LogUtils.getLogger().warn("Could not read humanoid statue {}", statue.getUUID(), var13);
                  dragon = null;
               }

               cached = new HumanoidStatueRenderer.Cached(source, dragon);
               CACHE.put(statue, cached);
            }

            if (cached.dragon() == null) {
               return true;
            } else {
               EntityDragonBase dragon = cached.dragon();
               dragon.setPos(statue.position());
               IceFemaleRenderer renderer = ((IceFemaleRenderer[])ClientRegistration.dragonRenderers.get(FemaleDragonAssets.of(dragon)))[FemaleDragonAssets.stageIndex(MiniatureForm.humanoidModelStage(dragon))];
               float bodyYaw = Mth.rotLerp(partial, statue.yRotO, statue.getYRot());

               try {
                  renderer.renderStatue(dragon, bodyYaw, pose, buffers, light, STONE);
                  if (statue.getCrackAmount() > 0) {
                     int crack = Mth.clamp(statue.getCrackAmount() - 1, 0, 9);
                     if (CRACKS[crack] == null) {
                        CRACKS[crack] = new ResourceLocation("minecraft", "textures/block/destroy_stage_" + crack + ".png");
                     }

                     renderer.renderStatue(dragon, bodyYaw, pose, buffers, light, CRACKS[crack]);
                  }
               } catch (RuntimeException var12) {
                  CACHE.put(statue, new HumanoidStatueRenderer.Cached(source, (EntityDragonBase)null));
                  LogUtils.getLogger().warn("Could not draw humanoid statue {}", statue.getUUID(), var12);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static record Cached(CompoundTag source, EntityDragonBase dragon) {
   }
}
