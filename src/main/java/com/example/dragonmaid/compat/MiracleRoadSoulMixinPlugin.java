package com.example.dragonmaid.compat;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;
import org.spongepowered.asm.util.Annotations;

public final class MiracleRoadSoulMixinPlugin implements IMixinConfigPlugin {
   private static final String MIRACLE_ROAD_MIXIN = "dev.lhkongyu.lhmiracleroad.mixin.LivingEntityMixin";
   private static final String DAMAGE_SOURCE = "net/minecraft/world/damagesource/DamageSource";
   private static final String ENTITY = "Lnet/minecraft/world/entity/Entity;";
   private static final String LOOT_CALLBACK = "(Lnet/minecraft/world/damagesource/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";

   public MiracleRoadSoulMixinPlugin() {
   }

   public void onLoad(String mixinPackage) {
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      // These language hooks target a third-party config screen, which is optional.
      if (targetClassName.startsWith("fuzs.forgeconfigscreens.")) {
         var loader = net.neoforged.fml.loading.FMLLoader.getCurrentOrNull();
         return loader != null && loader.getLoadingModList().getModFileById("forgeconfigscreens") != null;
      }
      return true;
   }

   public void acceptTargets(Set<String> ownTargets, Set<String> otherTargets) {
   }

   public List<String> getMixins() {
      return null;
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixin) {
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixin) {
      if (targetClassName.equals("net.minecraft.world.entity.LivingEntity")) {
         for (MethodNode method : targetClass.methods) {
            if (method.name.endsWith("$lh_miracle_road$injectAtDrop")
               && method.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) {
               AnnotationNode merged = Annotations.getVisible(method, MixinMerged.class);
               if (merged != null && "dev.lhkongyu.lhmiracleroad.mixin.LivingEntityMixin".equals(Annotations.getValue(merged, "mixin"))) {
                  MethodInsnNode lookup = null;

                  for (AbstractInsnNode instruction : method.instructions) {
                     if (instruction instanceof MethodInsnNode) {
                        MethodInsnNode call = (MethodInsnNode)instruction;
                        if (call.getOpcode() == 182
                           && call.owner.equals("net/minecraft/world/damagesource/DamageSource")
                           && call.desc.equals("()Lnet/minecraft/world/entity/Entity;")
                           && (call.name.equals("getEntity") || call.name.equals("m_7639_"))) {
                           if (lookup != null) {
                              return;
                           }

                           lookup = call;
                        }
                     }
                  }

                  if (lookup != null) {
                     method.instructions
                        .set(
                           lookup,
                           new MethodInsnNode(
                              184,
                              "com/example/dragonmaid/compat/MiracleRoadSouls",
                              "recipient",
                              "(Lnet/minecraft/world/damagesource/DamageSource;)Lnet/minecraft/world/entity/Entity;",
                              false
                           )
                        );
                  }

                  return;
               }
            }
         }
      }
   }
}
