package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class SpecialWeapons {
   public static final float FIRE_AXE_ARMOR_IGNORED = 0.4F;
   private static final double LONGSWORD_REACH = 1.0D;
   private static final UUID LONGSWORD_REACH_ID = UUID.fromString("16800d2a-f0cc-416f-bcda-0e9add020044");
   public static final TagKey<Item> TRIDENTS = tag("tridents");
   public static final TagKey<Item> LONGSWORDS = tag("longswords");
   public static final TagKey<Item> KATANAS = tag("katanas");
   private static final TagKey<Item> DRAGON_AXES = tag("companion_weapons/axes");
   private static final TagKey<Item> DRAGON_BLUNT = tag("companion_weapons/blunt");
   private static final TagKey<Item> DRAGON_JAVELINS = tag("companion_weapons/javelins");
   private static final TagKey<Item> DRAGON_LONGSWORDS = tag("companion_weapons/longswords");
   private static final TagKey<Item> DRAGON_KATANAS = tag("companion_weapons/katanas");
   private static final TagKey<Item> GUARD_25 = tag("companion_weapons/guard_25");
   private static final TagKey<Item> GUARD_30 = tag("companion_weapons/guard_30");
   private static final TagKey<Item> GUARD_40 = tag("companion_weapons/guard_40");
   private static final TagKey<Item> GUARD_50 = tag("companion_weapons/guard_50");
   private static final TagKey<Item> GUARD_60 = tag("companion_weapons/guard_60");
   private static final TagKey<Item> SPARTAN_LONGSWORDS = ItemTags.create(new ResourceLocation("spartanweaponry", "longswords"));

   private SpecialWeapons() {
   }

   public static boolean trained(EntityDragonBase dragon) {
      return dragon.isTame() && DragonForms.isHumanoid(dragon) && DragonHands.unlocked(DragonForms.state(dragon).dragonmaid$getKnowledgeLevel());
   }

   public static SpecialWeapons.Kind companionKind(ItemStack stack) {
      if (stack.isEmpty()) {
         return SpecialWeapons.Kind.GENERIC;
      } else if (stack.is(DRAGON_JAVELINS)) {
         return SpecialWeapons.Kind.TRIDENT;
      } else if (stack.is(DRAGON_KATANAS)) {
         return SpecialWeapons.Kind.KATANA;
      } else if (stack.is(DRAGON_LONGSWORDS)) {
         return SpecialWeapons.Kind.LONGSWORD;
      } else if (stack.is(DRAGON_AXES)) {
         return SpecialWeapons.Kind.AXE;
      } else if (stack.is(DRAGON_BLUNT)) {
         return SpecialWeapons.Kind.BLUNT;
      } else if (!(stack.getItem() instanceof TridentItem) && !stack.is(TRIDENTS)) {
         if (isKatana(stack)) {
            return SpecialWeapons.Kind.KATANA;
         } else if (isLongsword(stack)) {
            return SpecialWeapons.Kind.LONGSWORD;
         } else {
            return !(stack.getItem() instanceof AxeItem) && !stack.is(ItemTags.AXES) ? SpecialWeapons.Kind.GENERIC : SpecialWeapons.Kind.AXE;
         }
      } else {
         return SpecialWeapons.Kind.TRIDENT;
      }
   }

   public static boolean isAxe(ItemStack stack) {
      return companionKind(stack) == SpecialWeapons.Kind.AXE;
   }

   public static boolean isTrident(ItemStack stack) {
      return companionKind(stack) == SpecialWeapons.Kind.TRIDENT;
   }

   public static boolean isDragonKatana(ItemStack stack) {
      return companionKind(stack) == SpecialWeapons.Kind.KATANA;
   }

   public static boolean isDragonLongsword(ItemStack stack) {
      return companionKind(stack) == SpecialWeapons.Kind.LONGSWORD;
   }

   static float externalGuardReduction(ItemStack blade) {
      if (blade.is(GUARD_60)) {
         return 0.6F;
      } else if (blade.is(GUARD_50)) {
         return 0.5F;
      } else if (blade.is(GUARD_40)) {
         return 0.4F;
      } else if (blade.is(GUARD_30)) {
         return 0.3F;
      } else if (blade.is(GUARD_25)) {
         return 0.25F;
      } else if (!blade.is(SPARTAN_LONGSWORDS) && blade.getItem() instanceof TieredItem tool) {
         return switch (Math.max(0, tool.getTier().getLevel())) {
            case 0 -> 0.25F;
            case 1 -> 0.3F;
            case 2 -> 0.4F;
            case 3 -> 0.5F;
            default -> 0.6F;
         };
      } else {
         return 0.4F;
      }
   }

   static boolean isIceTrident(EntityDragonBase dragon, ItemStack stack) {
      return dragon instanceof EntityIceDragon && isTrident(stack);
   }

   public static boolean isLongsword(ItemStack stack) {
      return ownWeapon(stack, LONGSWORDS);
   }

   public static boolean isKatana(ItemStack stack) {
      return ownWeapon(stack, KATANAS);
   }

   public static boolean eligibleForFirstThrust(ItemStack stack) {
      SpecialWeapons.Kind kind = companionKind(stack);
      return (kind == SpecialWeapons.Kind.GENERIC || kind == SpecialWeapons.Kind.BLUNT) && DragonHands.accepts(0, stack);
   }

   static boolean wingGuard(EntityDragonBase dragon) {
      return dragon instanceof EntityLightningDragon && dragon.isTame() && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.WING_GUARD);
   }

   public static boolean fireAxe(EntityDragonBase dragon, ItemStack stack) {
      if (dragon instanceof EntityFireDragon && trained(dragon)) {
         SpecialWeapons.Kind kind = companionKind(stack);
         return kind == SpecialWeapons.Kind.AXE || kind == SpecialWeapons.Kind.BLUNT;
      } else {
         return false;
      }
   }

   static double fireAxeDamageMultiplier(float maxHealth) {
      return WeaponRules.fireAxeDamageMultiplier(maxHealth);
   }

   public static boolean throwableIceTrident(EntityDragonBase dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && EnchantmentHelper.getRiptide(stack) == 0;
   }

   public static boolean riptideIceTrident(EntityDragonBase dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && EnchantmentHelper.getRiptide(stack) > 0;
   }

   public static double longswordExtraReach(EntityDragonBase dragon) {
      return dragon instanceof EntityLightningDragon && trained(dragon) && isDragonLongsword(DragonHands.availableMainHand(dragon)) ? 1.0D : 0.0D;
   }

   public static boolean canFallbackToLongsword(EntityDragonBase dragon, boolean shieldAvailable) {
      return !shieldAvailable && longswordExtraReach(dragon) > 0.0D;
   }

   @SubscribeEvent
   public static void playerReach(ItemAttributeModifierEvent event) {
      if (event.getSlotType() == EquipmentSlot.MAINHAND && isLongsword(event.getItemStack())) {
         event.addModifier((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(LONGSWORD_REACH_ID, "Longsword reach", 1.0D, Operation.ADDITION));
      }

   }

   private static boolean ownWeapon(ItemStack stack, TagKey<Item> kind) {
      if (!stack.is(kind)) {
         return false;
      } else {
         ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
         return id != null && "dragonmaid".equals(id.getNamespace());
      }
   }

   private static TagKey<Item> tag(String name) {
      return ItemTags.create(new ResourceLocation("dragonmaid", name));
   }

   public static enum Kind {
      GENERIC,
      AXE,
      BLUNT,
      TRIDENT,
      LONGSWORD,
      KATANA;

      private Kind() {
      }
   }
}
