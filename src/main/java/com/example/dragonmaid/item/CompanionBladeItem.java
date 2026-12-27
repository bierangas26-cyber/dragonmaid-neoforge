package com.example.dragonmaid.item;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.client.PlayerBladeAnimation;
import com.example.dragonmaid.combat.BladeCombat;
import com.example.dragonmaid.combat.LongswordParry;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class CompanionBladeItem extends SwordItem {
   private static final TagKey<Item> SILVER_INGOTS = ItemTags.create(new ResourceLocation("forge", "ingots/silver"));
   private final boolean longsword;
   private final boolean silver;
   private final float guardReduction;

   public CompanionBladeItem(Tier tier, boolean longsword, float guardReduction, boolean silver) {
      super(tier, longsword ? 3 : 1, longsword ? -2.8F : -1.6F, tier == Tiers.NETHERITE ? (new Item.Properties()).fireResistant() : new Item.Properties());
      this.longsword = longsword;
      this.silver = silver;
      this.guardReduction = guardReduction;
   }

   public float guardReduction() {
      return this.guardReduction;
   }

   public boolean isLongsword() {
      return this.longsword;
   }

   public static float undeadBonus(ItemStack stack, LivingEntity target) {
      Item var3 = stack.getItem();
      if (var3 instanceof CompanionBladeItem blade) {
         if (blade.silver && target.getMobType() == MobType.UNDEAD) {
            return 2.0F;
         }
      }

      return 0.0F;
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flags) {
      super.appendHoverText(stack, level, tooltip, flags);
      if (this.silver) {
         tooltip.add(Component.translatable("silvertools.hurt").withStyle(ChatFormatting.GREEN));
      }

   }

   public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
      return this.silver ? material.is(SILVER_INGOTS) : super.isValidRepairItem(stack, material);
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return this.longsword ? UseAnim.BLOCK : UseAnim.NONE;
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(stack);
      } else {
         ItemStack offhand = player.getOffhandItem();
         if (!this.longsword || !LongswordParry.recovering(player) && (!DragonHands.accepts(1, offhand) || player.getCooldowns().isOnCooldown(offhand.getItem()))) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
         } else {
            return InteractionResultHolder.pass(stack);
         }
      }
   }

   public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
      if (!this.longsword && !level.isClientSide && user instanceof Player player) {
         BladeCombat.chargeParticles(player, (long)(this.getUseDuration(stack) - remaining));
      }

   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
      if (!this.longsword && user instanceof Player player) {
         if (player.isAlive() && !player.isSpectator() && player.getMainHandItem() == stack) {
            int ticks = this.getUseDuration(stack) - remaining;
            if (level.isClientSide) {
               player.getCooldowns().addCooldown(this, 18);
               DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PlayerBladeAnimation.release(player, stack, ticks));
            } else {
               BladeCombat.playerDraw(player, stack, ticks);
            }

            return;
         }
      }

   }
}
