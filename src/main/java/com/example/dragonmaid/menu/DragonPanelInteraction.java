package com.example.dragonmaid.menu;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.InjuryRecovery;
import com.example.dragonmaid.item.ModItems;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.item.ItemDragonHorn;
import com.iafenvoy.iceandfire.item.ItemSummoningCrystal;
import java.lang.reflect.Method;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class DragonPanelInteraction {
   public static final TagKey<Item> PRIORITY_ITEMS = ItemTags.create(new ResourceLocation("dragonmaid", "dragon_interaction_priority"));
   // [PORT-FIX] ObfuscationReflectionHelper 需要 SRG 名：Item.use=m_7203_，Item.interactLivingEntity=m_6880_。
   private static final Method USE = ObfuscationReflectionHelper.findMethod(Item.class, "m_7203_", new Class[]{Level.class, Player.class, InteractionHand.class});
   private static final Method INTERACT = ObfuscationReflectionHelper.findMethod(Item.class, "m_6880_", new Class[]{ItemStack.class, Player.class, LivingEntity.class, InteractionHand.class});
   private static final ClassValue<Boolean> CUSTOM_ACTION = new ClassValue<Boolean>() {
      protected Boolean computeValue(Class<?> type) {
         try {
            return type.getMethod(DragonPanelInteraction.USE.getName(), DragonPanelInteraction.USE.getParameterTypes()).getDeclaringClass() != Item.class || type.getMethod(DragonPanelInteraction.INTERACT.getName(), DragonPanelInteraction.INTERACT.getParameterTypes()).getDeclaringClass() != Item.class;
         } catch (SecurityException | ReflectiveOperationException var3) {
            return true;
         }
      }
   };

   private DragonPanelInteraction() {
   }

   private static boolean canCycleCommand(EntityDragonBase dragon) {
      return DragonForms.isHumanoid(dragon) && dragon.isAlive() && !dragon.isModelDead() && !HumanoidLife.isInjured(dragon);
   }

   private static boolean nativeDragonItem(ItemStack stack) {
      Item item = stack.getItem();
      return item instanceof ItemDragonHorn || item instanceof ItemSummoningCrystal || item == IafItems.DRAGON_STAFF.get() || item == IafItems.DRAGON_DEBUG_STICK.get() || item == IafItems.DRAGON_MEAL.get() || item == IafItems.CREATIVE_DRAGON_MEAL.get() || item == IafItems.SICKLY_DRAGON_MEAL.get() || item == ModItems.BUCKTHORN_DRAGON_MEAL.get() || stack.is(HumanoidLife.EXECUTION_TOOLS);
   }

   public static boolean hasPriorityAction(ItemStack stack) {
      return !stack.isEmpty() && (stack.is(PRIORITY_ITEMS) || nativeDragonItem(stack) || stack.isEdible() || CUSTOM_ACTION.get(stack.getItem().getClass()));
   }

   public static boolean deferToPlayer(EntityDragonBase dragon, Player player, InteractionHand hand) {
      if (!DragonAccessories.canManage(dragon, player)) {
         return false;
      } else if (!player.isShiftKeyDown()) {
         return canCycleCommand(dragon) && player.getMainHandItem().isEmpty() && player.getItemInHand(hand).isEmpty();
      } else if (hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty() && !player.getOffhandItem().isEmpty()) {
         return true;
      } else {
         ItemStack held = player.getItemInHand(hand);
         return HumanoidLife.isInjured(dragon) && !held.isEmpty() && !nativeDragonItem(held) && !InjuryRecovery.nativeInteraction(dragon, player, hand);
      }
   }

   public static InteractionResult afterPass(EntityDragonBase dragon, Player player, InteractionResult result) {
      if (result == InteractionResult.PASS && DragonAccessories.canManage(dragon, player) && !hasPriorityAction(player.getMainHandItem()) && !hasPriorityAction(player.getOffhandItem())) {
         if (player.isShiftKeyDown()) {
            dragon.openInventory(player);
         } else {
            if (!canCycleCommand(dragon)) {
               return result;
            }

            if (!player.level().isClientSide) {
               cycleCommand(dragon, player);
            }
         }

         return InteractionResult.sidedSuccess(player.level().isClientSide);
      } else {
         return result;
      }
   }

   private static void cycleCommand(EntityDragonBase dragon, Player player) {
      int previous = DragonForms.state(dragon).dragonmaid$isCombatInterruptedRest() ? 1 : dragon.getCommand();
      int command = Math.floorMod(previous + 1, 3);
      dragon.setCommand(command);
      String var10000;
      switch (command) {
         case 1:
            var10000 = "rest";
            break;
         case 2:
            var10000 = "escort";
            break;
         default:
            var10000 = "wander";
      }

      String mode = var10000;
      player.displayClientMessage(Component.translatable("message.dragonmaid.command." + mode), true);
   }
}
