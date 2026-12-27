package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.network.FeedingEffectMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class ClientMouthEffects {
   private static final Map<EntityDragonBase, ArrayDeque<ClientMouthEffects.Meal>> MEALS = new WeakHashMap();
   private static final Map<EntityDragonBase, Vec3> LIGHTNING = new WeakHashMap();
   private static final Map<EntityDragonBase, ClientMouthEffects.Mouth> WATER_MOUTHS = new WeakHashMap();
   private static final Map<EntityDragonBase, Long> FORGE_BRIDGES = new WeakHashMap();

   private ClientMouthEffects() {
   }

   public static boolean isGuiPreview() {
      return RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z;
   }

   public static void receive(FeedingEffectMessage message) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && level.dimension().location().equals(message.dimension())) {
         Entity item = level.getEntity(message.entityId());
         if (item instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)item;
            if (dragon.getUUID().equals(message.uuid()) && DragonForms.isHumanoid(dragon)) {
               Item itemR685 = Item.byId(message.itemId());
               if (itemR685 == Items.AIR) {
                  return;
               }

               ArrayDeque<ClientMouthEffects.Meal> meals = (ArrayDeque)MEALS.computeIfAbsent(dragon, (key) -> new ArrayDeque());

               while(meals.size() >= 8) {
                  meals.removeFirst();
               }

               meals.addLast(new ClientMouthEffects.Meal(itemR685, level.getGameTime() + 10L));
               return;
            }
         }
      }

   }

   static Matrix4f begin(EntityDragonBase dragon, PoseStack pose) {
      if (isGuiPreview()) {
         return null;
      } else {
         LIGHTNING.remove(dragon);
         WATER_MOUTHS.remove(dragon);
         ArrayDeque<ClientMouthEffects.Meal> meals = (ArrayDeque)MEALS.get(dragon);
         if (meals != null) {
            meals.removeIf((meal) -> meal.expires < com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime());
            if (meals.isEmpty()) {
               MEALS.remove(dragon);
            }
         }

         if (!MEALS.containsKey(dragon)) {
            if (dragon instanceof EntityLightningDragon) {
               EntityLightningDragon lightning = (EntityLightningDragon)dragon;
               if (lightning.hasLightningTarget()) {
                  return (new Matrix4f(pose.last().pose())).invert();
               }
            }

            if (!waterBreath(dragon)) {
               return null;
            }
         }

         return (new Matrix4f(pose.last().pose())).invert();
      }
   }

   private static boolean waterBreath(EntityDragonBase dragon) {
      int action = DragonForms.state(dragon).dragonmaid$getAction();
      return Minecraft.getInstance().screen == null && dragon.level() == Minecraft.getInstance().level && !dragon.isInvisible() && dragon instanceof EntityIceDragon && DragonForms.isHumanoid(dragon) && HumanoidWater.submerged(dragon) && !dragon.onGround() && (action == 2 || action == 3 || action == 4);
   }

   static Vec3 waterMouth(EntityDragonBase dragon) {
      ClientMouthEffects.Mouth mouth = (ClientMouthEffects.Mouth)WATER_MOUTHS.get(dragon);
      long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
      return waterBreath(dragon) && mouth != null && now >= mouth.tick() && now - mouth.tick() <= 2L ? mouth.position() : null;
   }

   static Vec3 offset(Matrix4fc inverse, Matrix4fc headPose, float x, float y, float z) {
      Vector3f point = (new Matrix4f(inverse)).mul(headPose).transformPosition(new Vector3f(x, y, z));
      return new Vec3((double)point.x, (double)point.y, (double)point.z);
   }

   static void capture(EntityDragonBase dragon, Matrix4fc inverse, PoseStack headPose, float x, float y, float z, float partial) {
      Vec3 offset = offset(inverse, headPose.last().pose(), x, y, z);
      if (waterBreath(dragon)) {
         Vec3 mouth = dragon.getPosition(partial).add(offset);
         long tick = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         WATER_MOUTHS.put(dragon, new ClientMouthEffects.Mouth(mouth, tick));
         if (DragonForms.state(dragon).dragonmaid$getAction() == 4 && !Long.valueOf(tick).equals(FORGE_BRIDGES.get(dragon))) {
            FORGE_BRIDGES.put(dragon, tick);
            ClientBreathWaves.bridge((ClientLevel)dragon.level(), mouth, HumanoidWater.breathOrigin(dragon));
         }
      }

      if (dragon instanceof EntityLightningDragon lightning) {
         if (lightning.hasLightningTarget()) {
            LIGHTNING.put(dragon, dragon.position().add(offset));
         }
      }

      ArrayDeque<ClientMouthEffects.Meal> meals = (ArrayDeque)MEALS.remove(dragon);
      if (meals != null) {
         Vec3 mouth = dragon.getPosition(partial).add(offset);
         RandomSource random = dragon.getRandom();

         for(ClientMouthEffects.Meal meal : meals) {
            if (meal.expires >= com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime()) {
               ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(meal.item));

               for(int i = 0; i < 15; ++i) {
                  com.example.dragonmaid.util.DragonLevels.of(dragon).addParticle(particle, mouth.x, mouth.y, mouth.z, random.nextGaussian() * 0.07D, random.nextGaussian() * 0.07D, random.nextGaussian() * 0.07D);
               }
            }
         }

      }
   }

   public static Vec3 lightningStart(EntityLightningDragon dragon) {
      Vec3 mouth = (Vec3)LIGHTNING.remove(dragon);
      if (!DragonForms.isHumanoid(dragon)) {
         return dragon.getHeadPosition();
      } else {
         return mouth != null ? mouth : dragon.getEyePosition().add(dragon.getLookAngle().scale(0.25D * (double)DragonForms.modelScale(dragon)));
      }
   }

   private static record Meal(Item item, long expires) {
   }

   private static record Mouth(Vec3 position, long tick) {
   }
}
