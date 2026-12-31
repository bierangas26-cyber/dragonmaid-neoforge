package com.example.dragonmaid.combat;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.core.component.DataComponents;
import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import java.util.UUID;
import net.minecraft.resources.Identifier;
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
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.core.registries.BuiltInRegistries;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class SpecialWeapons {
   public static final float FIRE_AXE_ARMOR_IGNORED = 0.4F;
   private static final double LONGSWORD_REACH = 1.0;
   private static final Identifier LONGSWORD_REACH_ID = Identifier.fromNamespaceAndPath("dragonmaid", "longsword_reach");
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
   private static final TagKey<Item> SPARTAN_LONGSWORDS = ItemTags.create(Identifier.fromNamespaceAndPath("spartanweaponry", "longswords"));

   private SpecialWeapons() {
   }

   public static boolean trained(DragonBaseEntity dragon) {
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
      } else if (stack.getItem() instanceof TridentItem || stack.is(TRIDENTS)) {
         return SpecialWeapons.Kind.TRIDENT;
      } else if (isKatana(stack)) {
         return SpecialWeapons.Kind.KATANA;
      } else if (isLongsword(stack)) {
         return SpecialWeapons.Kind.LONGSWORD;
      } else {
         return !(stack.getItem() instanceof AxeItem) && !stack.is(ItemTags.AXES) ? SpecialWeapons.Kind.GENERIC : SpecialWeapons.Kind.AXE;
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
      } else if (!blade.is(SPARTAN_LONGSWORDS) && blade.has(DataComponents.REPAIRABLE)) {
         var tier = blade.get(DataComponents.REPAIRABLE).items().unwrapKey().orElse(null);
         if (tier == null) return 0.4F;
         if (tier.equals(ItemTags.WOODEN_TOOL_MATERIALS) || tier.equals(ItemTags.GOLD_TOOL_MATERIALS)) return 0.25F;
         if (tier.equals(ItemTags.STONE_TOOL_MATERIALS) || tier.equals(ItemTags.COPPER_TOOL_MATERIALS)) return 0.30F;
         if (tier.equals(ItemTags.IRON_TOOL_MATERIALS)) return 0.40F;
         if (tier.equals(ItemTags.DIAMOND_TOOL_MATERIALS)) return 0.50F;
         return 0.60F;
      } else {
         return 0.4F;
      }
   }

   static boolean isIceTrident(DragonBaseEntity dragon, ItemStack stack) {
      return dragon instanceof IceDragonEntity && isTrident(stack);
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

   static boolean wingGuard(DragonBaseEntity dragon) {
      return dragon instanceof LightningDragonEntity && dragon.isTame() && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.WING_GUARD);
   }

   public static boolean fireAxe(DragonBaseEntity dragon, ItemStack stack) {
      if (dragon instanceof FireDragonEntity && trained(dragon)) {
         SpecialWeapons.Kind kind = companionKind(stack);
         return kind == SpecialWeapons.Kind.AXE || kind == SpecialWeapons.Kind.BLUNT;
      } else {
         return false;
      }
   }

   static double fireAxeDamageMultiplier(float maxHealth) {
      return WeaponRules.fireAxeDamageMultiplier(maxHealth);
   }

   public static boolean throwableIceTrident(DragonBaseEntity dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && BladeCompat.riptide(stack) == 0;
   }

   public static boolean riptideIceTrident(DragonBaseEntity dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && BladeCompat.riptide(stack) > 0;
   }

   public static double longswordExtraReach(DragonBaseEntity dragon) {
      return dragon instanceof LightningDragonEntity && trained(dragon) && isDragonLongsword(DragonHands.availableMainHand(dragon)) ? 1.0 : 0.0;
   }

   public static boolean canFallbackToLongsword(DragonBaseEntity dragon, boolean shieldAvailable) {
      return !shieldAvailable && longswordExtraReach(dragon) > 0.0;
   }

   @SubscribeEvent
   public static void playerReach(ItemAttributeModifierEvent event) {
      // 1.21.1：ForgeMod.ENTITY_REACH 已并入原版 Attributes.ENTITY_INTERACTION_RANGE；
      // ItemAttributeModifierEvent 不再有 getSlotType()，改由 addModifier 传入 EquipmentSlotGroup。
      if (isLongsword(event.getItemStack())) {
         event.addModifier(
            Attributes.ENTITY_INTERACTION_RANGE,
            new AttributeModifier(LONGSWORD_REACH_ID, 1.0, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND
         );
      }
   }

   private static boolean ownWeapon(ItemStack stack, TagKey<Item> kind) {
      if (!stack.is(kind)) {
         return false;
      } else {
         Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
         return id != null && "dragonmaid".equals(id.getNamespace());
      }
   }

   private static TagKey<Item> tag(String name) {
      return ItemTags.create(Identifier.fromNamespaceAndPath("dragonmaid", name));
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
