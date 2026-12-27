package com.example.dragonmaid.compat.jade;

import com.example.dragonmaid.egg.FireEggHatching;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.EntityDragonEgg;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class FireEggJadePlugin implements IWailaPlugin {
   public FireEggJadePlugin() {
   }

   public void registerClient(IWailaClientRegistration registration) {
      registration.registerEntityComponent(FireEggJadePlugin.Provider.INSTANCE, EntityDragonEgg.class);
   }

   public static enum Provider implements IEntityComponentProvider {
      INSTANCE;

      private static final ResourceLocation ID = new ResourceLocation("dragonmaid", "fire_egg_gender");

      private Provider() {
      }

      public ResourceLocation getUid() {
         return ID;
      }

      public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
         Entity key = accessor.getEntity();
         if (key instanceof EntityDragonEgg egg) {
            if (egg.getEggType().dragonType() == DragonType.FIRE) {
               String var10000;
               switch (FireEggHatching.expected(egg)) {
                  case MALE:
                     var10000 = "jade.dragonmaid.fire_egg.male";
                     break;
                  case FEMALE:
                     var10000 = "jade.dragonmaid.fire_egg.female";
                     break;
                  case RANDOM:
                     var10000 = "jade.dragonmaid.fire_egg.random";
                     break;
                  default:
                     throw new IncompatibleClassChangeError();
               }

               String keyR845 = var10000;
               tooltip.add(Component.translatable("jade.dragonmaid.fire_egg.expected", new Object[]{Component.translatable(keyR845)}));
               return;
            }
         }

      }
   }
}
