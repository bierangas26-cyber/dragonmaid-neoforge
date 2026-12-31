package com.example.dragonmaid.accessory;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.entity.DragonTridentFlight;
import com.example.dragonmaid.network.DragonHandsMessage;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.recall.RecallTracking;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonHands extends SimpleContainer {
   public static final int MAIN = 0;
   public static final int OFF = 1;
   private static final TagKey<Item> WEAPONS = ItemTags.create(new ResourceLocation("dragonmaid", "hand_weapons"));
   private static final TagKey<Item> SHIELDS = ItemTags.create(new ResourceLocation("dragonmaid", "hand_shields"));
   private final EntityDragonBase dragon;
   private boolean loading;
   private ItemStack lastMain = ItemStack.EMPTY;
   private ItemStack lastOff = ItemStack.EMPTY;
   private DragonTridentFlight flight;
   private boolean clientTridentAway;
   private boolean lastTridentAway;

   public DragonHands(EntityDragonBase dragon) {
      super(2);
      this.dragon = dragon;
   }

   public static boolean unlocked(int knowledgeLevel) {
      return knowledgeLevel >= 2;
   }

   public static DragonHands inventory(EntityDragonBase dragon) {
      return ((DragonHands.Holder)dragon).dragonmaid$getHands();
   }

   public static ItemStack mainHand(EntityDragonBase dragon) {
      ItemStack held = inventory(dragon).getItem(0);
      return isMeleeWeapon(held) ? held : ItemStack.EMPTY;
   }

   public static ItemStack offHand(EntityDragonBase dragon) {
      return inventory(dragon).getItem(1);
   }

   public static ItemStack availableMainHand(EntityDragonBase dragon) {
      return inventory(dragon).tridentAway() ? ItemStack.EMPTY : mainHand(dragon);
   }

   public boolean tridentAway() {
      return com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide ? this.clientTridentAway : this.flight != null;
   }

   public void applyFlightView(boolean away) {
      this.clientTridentAway = away;
   }

   public boolean ownsFlight(DragonTridentFlight candidate) {
      return this.flight == candidate;
   }

   public boolean trackFlight(DragonTridentFlight candidate) {
      if (!com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide && this.flight == null && !candidate.isRemoved() && candidate.validFor(this.dragon)) {
         this.flight = candidate;
         this.setChanged();
         return this.flight == candidate;
      } else {
         return false;
      }
   }

   public void tickFlight() {
      if (this.flight != null && !this.flight.validFor(this.dragon)) {
         this.setChanged();
      }

   }

   public void finishFlight(DragonTridentFlight candidate) {
      if (this.flight == candidate) {
         this.clearFlight();
         this.setChanged();
      }
   }

   private void clearFlight() {
      DragonTridentFlight previous = this.flight;
      this.flight = null;
      if (previous != null && !previous.isRemoved()) {
         previous.discard();
      }

   }

   public static boolean accepts(int hand, ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (hand == 1) {
         return stack.canPerformAction(ToolActions.SHIELD_BLOCK) || stack.is(SHIELDS) || stack.getItem() instanceof ShieldItem;
      } else {
         return hand == 0 && isMeleeWeapon(stack);
      }
   }

   private static boolean isMeleeWeapon(ItemStack stack) {
      if (!stack.isEmpty() && !(stack.getItem() instanceof ProjectileWeaponItem)) {
         UseAnim animation = stack.getUseAnimation();
         if (animation != UseAnim.BOW && animation != UseAnim.CROSSBOW) {
            return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem || stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || SpecialWeapons.companionKind(stack) != SpecialWeapons.Kind.GENERIC || stack.is(WEAPONS) || stack.canPerformAction(ToolActions.SWORD_SWEEP);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void stowOldWeapon(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonHands hands = inventory(dragon);
         ItemStack old = hands.getItem(0);
         if (!old.isEmpty() && !isMeleeWeapon(old)) {
            ItemStack excess = DragonStorage.insert(dragon, old);
            if (excess.getCount() != old.getCount()) {
               hands.setItem(0, excess);
            }

         }
      }
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide) {
         Entity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            stowOldWeapon(dragon);
         }
      }

   }

   public int getMaxStackSize() {
      return 1;
   }

   public void setChanged() {
      if (this.flight != null && !this.flight.validFor(this.dragon)) {
         this.clearFlight();
      }

      super.setChanged();
      if (!this.loading && !com.example.dragonmaid.util.DragonLevels.of(this.dragon).isClientSide) {
         boolean away = this.tridentAway();
         boolean equipmentChanged = !ItemStack.matches(this.lastMain, this.getItem(0)) || !ItemStack.matches(this.lastOff, this.getItem(1));
         if (equipmentChanged || this.lastTridentAway != away) {
            this.lastMain = this.getItem(0).copy();
            this.lastOff = this.getItem(1).copy();
            this.lastTridentAway = away;
            if (this.dragon.isAddedToWorld()) {
               DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this.dragon), DragonHandsMessage.of(this.dragon));
               if (equipmentChanged) {
                  RecallTracking.changed(this.dragon);
               }

            }
         }
      }
   }

   public CompoundTag saveHands() {
      CompoundTag handItems = new CompoundTag();
      if (!this.getItem(0).isEmpty()) {
         handItems.put("Main", this.getItem(0).save(new CompoundTag()));
      }

      if (!this.getItem(1).isEmpty()) {
         handItems.put("Off", this.getItem(1).save(new CompoundTag()));
      }

      return handItems;
   }

   public void loadHands(CompoundTag handItems) {
      this.clearFlight();
      this.loading = true;

      try {
         this.setItem(0, handItems.contains("Main") ? ItemStack.of(handItems.getCompound("Main")) : ItemStack.EMPTY);
         this.setItem(1, handItems.contains("Off") ? ItemStack.of(handItems.getCompound("Off")) : ItemStack.EMPTY);
      } finally {
         this.loading = false;
      }

      if (this.dragon.isAddedToWorld()) {
         this.setChanged();
      } else {
         this.lastMain = this.getItem(0).copy();
         this.lastOff = this.getItem(1).copy();
      }

   }

   public static void dropAll(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonHands hands = inventory(dragon);
         hands.clearFlight();
         if (!hands.isEmpty()) {
            for(int i = 0; i < hands.getContainerSize(); ++i) {
               ItemStack stack = hands.removeItemNoUpdate(i);
               if (!stack.isEmpty()) {
                  dragon.spawnAtLocation(stack);
               }
            }

            hands.setChanged();
         }
      }
   }

   @SubscribeEvent
   public static void leave(EntityLeaveLevelEvent event) {
      if (!event.getLevel().isClientSide) {
         Entity var2 = event.getEntity();
         if (var2 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var2;
            inventory(dragon).clearFlight();
         }
      }

   }

   @SubscribeEvent
   public static void startTracking(PlayerEvent.StartTracking event) {
      Player var3 = event.getEntity();
      if (var3 instanceof ServerPlayer player) {
         Entity var4 = event.getTarget();
         if (var4 instanceof EntityDragonBase dragon) {
            if (!inventory(dragon).isEmpty()) {
               DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), DragonHandsMessage.of(dragon));
            }
         }
      }

   }

   public interface Holder {
      DragonHands dragonmaid$getHands();
   }
}
