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

   private SpecialWeapons() {
   }

   public static boolean trained(EntityDragonBase dragon) {
      return dragon.isTame() && DragonForms.isHumanoid(dragon) && DragonHands.unlocked(DragonForms.state(dragon).dragonmaid$getKnowledgeLevel());
   }

   public static boolean isAxe(ItemStack stack) {
      return stack.getItem() instanceof AxeItem || stack.is(ItemTags.AXES);
   }

   public static boolean isTrident(ItemStack stack) {
      return stack.getItem() instanceof TridentItem || stack.is(TRIDENTS);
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
      return DragonHands.accepts(0, stack) && !isAxe(stack) && !isTrident(stack) && !isLongsword(stack) && !isKatana(stack);
   }

   static boolean wingGuard(EntityDragonBase dragon) {
      return dragon instanceof EntityLightningDragon && dragon.isTame() && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.WING_GUARD);
   }

   public static boolean fireAxe(EntityDragonBase dragon, ItemStack stack) {
      return dragon instanceof EntityFireDragon && trained(dragon) && isAxe(stack);
   }

   static double fireAxeDamageMultiplier(float maxHealth) {
      if (maxHealth < 40.0F) {
         return 1.0D;
      } else {
         double progress = ((double)Math.min(maxHealth, 400.0F) - 40.0D) / 360.0D;
         return 1.1D + 0.3D * progress;
      }
   }

   public static boolean throwableIceTrident(EntityDragonBase dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && EnchantmentHelper.getRiptide(stack) == 0;
   }

   public static boolean riptideIceTrident(EntityDragonBase dragon, ItemStack stack) {
      return isIceTrident(dragon, stack) && trained(dragon) && EnchantmentHelper.getRiptide(stack) > 0;
   }

   public static double longswordExtraReach(EntityDragonBase dragon) {
      return dragon instanceof EntityLightningDragon && trained(dragon) && isLongsword(DragonHands.availableMainHand(dragon)) ? 1.0D : 0.0D;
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
}
