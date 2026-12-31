package com.example.dragonmaid.item;

import com.example.dragonmaid.combat.WildDragonCombat;
import com.example.dragonmaid.entity.BuckthornBait;
import com.example.dragonmaid.entity.ModEntities;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.loading.FMLEnvironment;

public final class BuckthornDragonMealItem extends Item {
   private static final int GROWTH_DAYS = 25;
   private static final String TOOLTIP = "tooltip.dragonmaid.wild_dragon_trial_bait.";
   private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFAD2E, 1.5F);

   public BuckthornDragonMealItem() {
      super(new Properties());
   }

   public static boolean isBeingUsed(Player player, InteractionHand hand) {
      ItemStack main = player.getMainHandItem();
      return (main == ItemStack.EMPTY ? player.getItemInHand(hand) : main).is((Item)ModItems.BUCKTHORN_DRAGON_MEAL.get());
   }

   public static boolean canFeed(Player player, DragonBaseEntity dragon) {
      return !player.isSpectator() && player.level() == dragon.level() && WildDragonCombat.isLivingWildDragon(dragon) && dragon.getDragonStage() < 5;
   }

   public InteractionResult useOn(UseOnContext context) {
      Player player = context.getPlayer();
      if (player != null && !player.isSpectator() && player.isShiftKeyDown() && context.getClickedFace() == Direction.UP) {
         Level level = context.getLevel();
         BlockPos support = context.getClickedPos();
         BlockPos pos = support.above();
         AABB bounds = ((EntityType)ModEntities.BUCKTHORN_BAIT.get())
            .getDimensions()
            .makeBoundingBox((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5);
         if (player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())
            && level.mayInteract(player, pos)
            && level.getFluidState(pos).isEmpty()
            && level.getBlockState(support).isFaceSturdy(level, support, Direction.UP)
            && level.getEntitiesOfClass(BuckthornBait.class, bounds).isEmpty()) {
            if (level instanceof ServerLevel server) {
               BuckthornBait bait = (BuckthornBait)ModEntities.BUCKTHORN_BAIT.get().create(server, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
               if (bait == null) {
                  return InteractionResult.FAIL;
               }

               bait.place(pos, player);
               if (!server.noCollision(bait) || !server.addFreshEntity(bait)) {
                  return InteractionResult.FAIL;
               }

               if (!player.getAbilities().instabuild) {
                  context.getItemInHand().shrink(1);
               }
            }

            return InteractionResult.SUCCESS;
         } else {
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   public static void grow(DragonBaseEntity dragon, Player player) {
      dragon.setAgeInTicks(dragon.getAgeInTicks() + 600000);
      dragon.refreshDirtyAttributes();
      dragon.refreshDimensions();
      if (dragon.isSleeping()) {
         dragon.setInSittingPose(false);
      }

      if (dragon.level() instanceof ServerLevel level) {
         for (var effect : Consumables.ENCHANTED_GOLDEN_APPLE.onConsumeEffects()) {
            effect.apply(level, new ItemStack(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE), dragon);
         }

         celebrateGrowth(level, dragon);
      }
   }

   private static void celebrateGrowth(ServerLevel level, DragonBaseEntity dragon) {
      double x = dragon.getX();
      double y = dragon.getY();
      double z = dragon.getZ();
      double radius = Math.max(1.0, (double)dragon.getBbWidth() * 0.65);
      double height = (double)dragon.getBbHeight();
      level.playSound(null, x, y, z, SoundEvents.TOTEM_USE, SoundSource.HOSTILE, 1.15F, 1.2F);
      level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.4F, 0.85F);
      level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + height * 0.65, z, 42, radius * 0.45, height * 0.3, radius * 0.45, 0.28);
      level.sendParticles(ParticleTypes.END_ROD, x, y + height * 0.55, z, 24, radius * 0.4, height * 0.2, radius * 0.4, 0.15);

      for (int i = 0; i < 16; i++) {
         double angle = (double)i * Math.PI / 4.0;
         level.sendParticles(GOLD, x + radius * Math.cos(angle), y + height * (double)i / 16.0, z + radius * Math.sin(angle), 3, 0.18, 0.15, 0.18, 0.0);
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
      tooltip.accept(
         Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.quote").withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC})
      );
      tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.speaker").withStyle(ChatFormatting.DARK_GRAY));
      if (FMLEnvironment.getDist().isClient() && BuckthornDragonMealItem.ClientTooltip.shiftDown()) {
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.growth", new Object[]{25}).withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.effects").withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.wild").withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.place", new Object[]{64}).withStyle(ChatFormatting.GRAY));
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.retrieve").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.accept(Component.translatable("tooltip.dragonmaid.wild_dragon_trial_bait.details").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   private static final class ClientTooltip {
      private ClientTooltip() {
      }

      private static boolean shiftDown() {
         return Minecraft.getInstance().hasShiftDown();
      }
   }
}
