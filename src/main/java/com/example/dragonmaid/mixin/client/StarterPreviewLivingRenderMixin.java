package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.StarterCompanionScreen;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LivingEntityRenderer.class})
public abstract class StarterPreviewLivingRenderMixin {
   @Unique
   private static MethodHandle dragonmaid$optifineEventPost;

   public StarterPreviewLivingRenderMixin() {
   }

   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/minecraftforge/eventbus/api/IEventBus;post(Lnet/minecraftforge/eventbus/api/Event;)Z"
),
      require = 0
   )
   private boolean dragonmaid$skipPreviewLivingEvents(IEventBus bus, Event event) {
      if (event instanceof RenderLivingEvent<?, ?> renderEvent) {
         if (StarterCompanionScreen.isPreview(renderEvent.getEntity())) {
            return false;
         }
      }

      return bus.post(event);
   }

   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/optifine/reflect/Reflector;postForgeBusEvent(Lnet/optifine/reflect/ReflectorConstructor;[Ljava/lang/Object;)Z"
),
      require = 0
   )
   private boolean dragonmaid$skipOptifinePreviewLivingEvents(@Coerce Object constructor, Object[] args) {
      if (args.length > 0) {
         Object reflector = args[0];
         if (reflector instanceof LivingEntity) {
            LivingEntity entity = (LivingEntity)reflector;
            if (StarterCompanionScreen.isPreview(entity)) {
               return false;
            }
         }
      }

      try {
         if (dragonmaid$optifineEventPost == null) {
            Class<?> constructorType = constructor.getClass();
            Class<?> reflector = Class.forName("net.optifine.reflect.Reflector", false, constructorType.getClassLoader());
            dragonmaid$optifineEventPost = MethodHandles.publicLookup().findStatic(reflector, "postForgeBusEvent", MethodType.methodType(Boolean.TYPE, constructorType, Object[].class)).asFixedArity().asType(MethodType.methodType(Boolean.TYPE, Object.class, Object[].class));
         }

         return (boolean)dragonmaid$optifineEventPost.invokeExact(constructor, args);
      } catch (Error | RuntimeException var5) {
         throw var5;
      } catch (Throwable var6) {
         throw new IllegalStateException("Unable to forward OptiFine's living render event", var6);
      }
   }
}
