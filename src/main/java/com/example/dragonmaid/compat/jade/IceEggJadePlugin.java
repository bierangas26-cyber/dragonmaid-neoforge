package com.example.dragonmaid.compat.jade;

import com.example.dragonmaid.egg.IceEggHatching;
import com.iafenvoy.iceandfire.item.block.BlockEggInIce;
import com.iafenvoy.iceandfire.entity.block.BlockEntityEggInIce;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class IceEggJadePlugin implements IWailaPlugin {
   public IceEggJadePlugin() {
   }

   public void registerClient(IWailaClientRegistration registration) {
      registration.registerBlockComponent(IceEggJadePlugin.Provider.INSTANCE, BlockEggInIce.class);
   }

   public static enum Provider implements IBlockComponentProvider {
      INSTANCE;

      private static final ResourceLocation ID = new ResourceLocation("dragonmaid", "ice_egg_gender");

      private Provider() {
      }

      public ResourceLocation getUid() {
         return ID;
      }

      public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
         if (accessor.getBlockEntity() instanceof BlockEntityEggInIce) {
            String var10000;
            switch (IceEggHatching.expected(accessor.getLevel(), accessor.getPosition())) {
               case MALE:
                  var10000 = "jade.dragonmaid.ice_egg.male";
                  break;
               case FEMALE:
                  var10000 = "jade.dragonmaid.ice_egg.female";
                  break;
               case RANDOM:
                  var10000 = "jade.dragonmaid.ice_egg.random";
                  break;
               default:
                  throw new IncompatibleClassChangeError();
            }

            String key = var10000;
            tooltip.add(Component.translatable("jade.dragonmaid.ice_egg.expected", new Object[]{Component.translatable(key)}));
         }
      }
   }
}
