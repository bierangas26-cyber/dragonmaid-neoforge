package com.example.dragonmaid.item;

import com.example.dragonmaid.combat.WeaponRules;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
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
   public static final RegistryObject<Enchantment> QUICK_DRAW = ENCHANTMENTS.register("quick_draw", () -> new BladeEnchantments.BladeEnchantment(KATANA));

   private BladeEnchantments() {
   }

   public static void register(IEventBus bus) {
      ENCHANTMENTS.register(bus);
   }

   public static float chargeMovement(ItemStack katana) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)WINDSTEP.get(), katana);
      return WeaponRules.chargeMovement(level);
   }

   public static boolean hasWindstep(ItemStack katana) {
      return EnchantmentHelper.getItemEnchantmentLevel((Enchantment)WINDSTEP.get(), katana) > 0;
   }

   public static int chargeStageTicks(ItemStack katana) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)QUICK_DRAW.get(), katana);
      return WeaponRules.chargeStageTicks(level);
   }

   public static float counterChance(ItemStack longsword) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)SECOND_CHANCE.get(), longsword);
      return WeaponRules.counterChance(level);
   }

   public static int parryBonusTicks(ItemStack longsword) {
      return WeaponRules.parryBonusTicks(EnchantmentHelper.getItemEnchantmentLevel((Enchantment)STEADY_GUARD.get(), longsword));
   }

   public static float deflectionChance(ItemStack longsword) {
      int level = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)DEFLECTION.get(), longsword);
      return WeaponRules.deflectionChance(level);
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
                  ComponentContents patt4259$temp = line.getContents();
                  if (patt4259$temp instanceof TranslatableContents translatable) {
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
