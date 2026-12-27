package com.example.dragonmaid.compat.jade;

import com.example.dragonmaid.egg.LightningEggHatching;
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
public final class LightningEggJadePlugin implements IWailaPlugin {
   public LightningEggJadePlugin() {
   }

   public void registerClient(IWailaClientRegistration registration) {
      registration.registerEntityComponent(LightningEggJadePlugin.Provider.INSTANCE, EntityDragonEgg.class);
   }

   public static enum Provider implements IEntityComponentProvider {
      INSTANCE;

      private static final ResourceLocation ID = new ResourceLocation("dragonmaid", "lightning_egg_gender");

      private Provider() {
      }

      public ResourceLocation getUid() {
         return ID;
      }

      public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
         Entity signal = accessor.getEntity();
         if (signal instanceof EntityDragonEgg egg) {
            if (egg.getEggType().dragonType() == DragonType.LIGHTNING) {
               int signalR802 = LightningEggHatching.signal(egg.level(), egg.blockPosition());
               String key = signalR802 == 0 ? "jade.dragonmaid.lightning_egg.random" : (signalR802 < 8 ? "jade.dragonmaid.lightning_egg.male" : "jade.dragonmaid.lightning_egg.female");
               tooltip.add(Component.translatable("jade.dragonmaid.lightning_egg.expected", new Object[]{Component.translatable(key)}));
               return;
            }
         }

      }
   }
}
