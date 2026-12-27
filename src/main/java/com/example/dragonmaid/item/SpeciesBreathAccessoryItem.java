package com.example.dragonmaid.item;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class SpeciesBreathAccessoryItem extends DragonAccessoryItem {
   private final SpeciesBreathAccessoryItem.Species species;
   private final String id;

   public SpeciesBreathAccessoryItem(SpeciesBreathAccessoryItem.Species species, String id) {
      this.species = species;
      this.id = id;
   }

   public boolean canEquip(ItemStack stack, EntityDragonBase dragon) {
      boolean var10000;
      switch (this.species) {
         case FIRE:
            var10000 = dragon instanceof EntityFireDragon;
            break;
         case ICE:
            var10000 = dragon instanceof EntityIceDragon;
            break;
         case LIGHTNING:
            var10000 = dragon instanceof EntityLightningDragon;
            break;
         default:
            throw new IncompatibleClassChangeError();
      }

      return var10000;
   }

   public double breathDamageBonus(ItemStack stack, EntityDragonBase dragon) {
      return this.canEquip(stack, dragon) ? speciesDamageBonus(dragon) : 0.0D;
   }

   static double speciesDamageBonus(EntityDragonBase dragon) {
      if (dragon instanceof EntityLightningDragon) {
         return 0.3D;
      } else {
         return !(dragon instanceof EntityFireDragon) && !(dragon instanceof EntityIceDragon) ? 0.0D : 0.5D;
      }
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("tooltip.dragonmaid." + this.id + ".damage").withStyle(ChatFormatting.GRAY));
   }

   public static enum Species {
      FIRE,
      ICE,
      LIGHTNING;

      private Species() {
      }
   }
}
