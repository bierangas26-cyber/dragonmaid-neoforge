package com.example.dragonmaid.item;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class CombatAccessoryItem extends DragonAccessoryItem {
   private final CombatAccessoryItem.Kind kind;

   public CombatAccessoryItem(CombatAccessoryItem.Kind kind) {
      this.kind = kind;
   }

   public boolean canEquip(ItemStack stack, EntityDragonBase dragon) {
      boolean var10000;
      switch (this.kind) {
         case VENOMFANG:
            var10000 = dragon instanceof EntityFireDragon;
            break;
         case FROSTY_TAIL:
            var10000 = dragon instanceof EntityIceDragon;
            break;
         case WING_GUARD:
            var10000 = dragon instanceof EntityLightningDragon;
            break;
         default:
            var10000 = true;
      }

      return var10000;
   }

   public double armorBonus(ItemStack stack, EntityDragonBase dragon) {
      return this.kind == CombatAccessoryItem.Kind.GUARDIAN_THORNFEATHER ? (double)SustainingAccessoryItem.wardingArmorBonus(dragon) : 0.0D;
   }

   public double armorToughnessBonus(ItemStack stack, EntityDragonBase dragon) {
      return this.kind == CombatAccessoryItem.Kind.GUARDIAN_THORNFEATHER ? (double)SustainingAccessoryItem.wardingToughnessBonus(dragon) : 0.0D;
   }

   public Set<ResourceLocation> activeEffects(ItemStack stack, EntityDragonBase dragon) {
      if (!this.canEquip(stack, dragon)) {
         return Set.of();
      } else {
         Set var10000;
         switch (this.kind) {
            case VENOMFANG:
               var10000 = Set.of(FIRE_FANG);
               break;
            case FROSTY_TAIL:
               var10000 = Set.of(ICE_TAIL);
               break;
            case WING_GUARD:
               var10000 = Set.of(WING_GUARD);
               break;
            case MAJESTY:
               var10000 = Set.of(ROAR_MAJESTY);
               break;
            case THORNFEATHER:
               var10000 = Set.of(THORNS);
               break;
            case MINI:
               var10000 = Set.of(MINIATURE);
               break;
            case WILD:
               var10000 = Set.of(MELEE_DAMAGE, WILD_RHYTHM);
               break;
            case RENDING:
               var10000 = Set.of(MELEE_DAMAGE, CLAW_SWEEP);
               break;
            case GUARDIAN_THORNFEATHER:
               var10000 = Set.of(ARMOR, THORNS);
               break;
            case HUNTER_KING:
               var10000 = Set.of(MELEE_DAMAGE, WILD_RHYTHM, CLAW_SWEEP);
               break;
            default:
               throw new IncompatibleClassChangeError();
         }

         return var10000;
      }
   }

   public Set<ResourceLocation> exclusiveEffects(ItemStack stack, EntityDragonBase dragon) {
      Set<ResourceLocation> keys = new HashSet(this.activeEffects(stack, dragon));
      if (this.kind == CombatAccessoryItem.Kind.VENOMFANG) {
         keys.add(REGENERATION);
      }

      return keys;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      String key = "tooltip.dragonmaid." + this.kind.id;
      tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable(key + ".2").withStyle(ChatFormatting.GRAY));
      if (this.kind == CombatAccessoryItem.Kind.GUARDIAN_THORNFEATHER || this.kind == CombatAccessoryItem.Kind.WILD || this.kind == CombatAccessoryItem.Kind.HUNTER_KING || this.kind == CombatAccessoryItem.Kind.WING_GUARD) {
         tooltip.add(Component.translatable(key + ".3").withStyle(ChatFormatting.GRAY));
      }

   }

   public static enum Kind {
      MAJESTY("majesty_eye_pendant"),
      THORNFEATHER("thornfeather_charm"),
      VENOMFANG("venomfang_pendant"),
      FROSTY_TAIL("frosty_tail_fin"),
      WILD("wild_pendant"),
      RENDING("rending_claw"),
      MINI("miniaturization_charm"),
      GUARDIAN_THORNFEATHER("guardian_thornfeather_emblem"),
      HUNTER_KING("hunter_king_pendant"),
      WING_GUARD("wing_guard_legend");

      private final String id;

      private Kind(String id) {
         this.id = id;
      }
   }
}
