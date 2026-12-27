package com.example.dragonmaid.item;

import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class BladeEnchantments {
   private static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, "dragonmaid");
   private static final EnchantmentCategory KATANA = EnchantmentCategory.create("dragonmaid_katana", (item) -> {
      if (item instanceof CompanionBladeItem blade) {
         if (!blade.isLongsword()) {
            return true;
         }
      }

      return false;
   });
   private static final EnchantmentCategory LONGSWORD = EnchantmentCategory.create("dragonmaid_longsword", (item) -> {
      if (item instanceof CompanionBladeItem blade) {
         if (blade.isLongsword()) {
            return true;
         }
      }

      return false;
   });
   public static final RegistryObject<Enchantment> WINDSTEP = ENCHANTMENTS.register("windstep", () -> new BladeEnchantments.BladeEnchantment(KATANA));
   public static final RegistryObject<Enchantment> SECOND_CHANCE = ENCHANTMENTS.register("second_chance", () -> new BladeEnchantments.BladeEnchantment(LONGSWORD));
   public static final RegistryObject<Enchantment> STEADY_GUARD = ENCHANTMENTS.register("steady_guard", () -> new BladeEnchantments.BladeEnchantment(LONGSWORD));
   public static final RegistryObject<Enchantment> DEFLECTION = ENCHANTMENTS.register("deflection", () -> new BladeEnchantments.BladeEnchantment(LONGSWORD));
   private static final float[] WINDSTEP_SPEED = new float[]{0.4F, 0.6F, 0.9F, 1.2F};
   private static final float[] SECOND_CHANCE_PROBABILITY = new float[]{0.0F, 0.125F, 0.25F, 0.35F};
   private static final float[] DEFLECTION_PROBABILITY = new float[]{0.0F, 0.15F, 0.3F, 0.5F};

   private BladeEnchantments() {
   }

   public static void register(IEventBus bus) {
      ENCHANTMENTS.register(bus);
   }

   public static float chargeMovement(ItemStack katana) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)WINDSTEP.get(), katana);
      return WINDSTEP_SPEED[Mth.clamp(level, 0, WINDSTEP_SPEED.length - 1)];
   }

   public static boolean hasWindstep(ItemStack katana) {
      return EnchantmentHelper.getItemEnchantmentLevel((Enchantment)WINDSTEP.get(), katana) > 0;
   }

   public static float counterChance(ItemStack longsword) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)SECOND_CHANCE.get(), longsword);
      return SECOND_CHANCE_PROBABILITY[Mth.clamp(level, 0, SECOND_CHANCE_PROBABILITY.length - 1)];
   }

   public static int parryBonusTicks(ItemStack longsword) {
      return 5 * Mth.clamp(EnchantmentHelper.getItemEnchantmentLevel((Enchantment)STEADY_GUARD.get(), longsword), 0, 3);
   }

   public static float deflectionChance(ItemStack longsword) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)DEFLECTION.get(), longsword);
      return DEFLECTION_PROBABILITY[Mth.clamp(level, 0, DEFLECTION_PROBABILITY.length - 1)];
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void describeBooks(ItemTooltipEvent event) {
      if (event.getItemStack().is(Items.ENCHANTED_BOOK)) {
         Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(event.getItemStack());

         for(Enchantment enchantment : enchantments.keySet()) {
            if (enchantment instanceof BladeEnchantments.BladeEnchantment) {
               String key = enchantment.getDescriptionId() + ".desc";
               if (event.getToolTip().stream().noneMatch((line) -> {
                  ComponentContents patt4324$temp = line.getContents();
                  if (patt4324$temp instanceof TranslatableContents translatable) {
                     if (key.equals(translatable.getKey())) {
                        return true;
                     }
                  }

                  return false;
               })) {
                  event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
               }
            }
         }

      }
   }

   private static final class BladeEnchantment extends Enchantment {
      private BladeEnchantment(EnchantmentCategory category) {
         super(Rarity.RARE, category, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
      }

      public int getMaxLevel() {
         return 3;
      }

      public int getMinCost(int level) {
         return 10 + 8 * (level - 1);
      }

      public int getMaxCost(int level) {
         return this.getMinCost(level) + 20;
      }
   }
}
