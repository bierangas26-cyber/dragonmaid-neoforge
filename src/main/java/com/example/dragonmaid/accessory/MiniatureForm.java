package com.example.dragonmaid.accessory;

import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.network.DragonNetwork;
import com.example.dragonmaid.network.MiniatureSizeMessage;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class MiniatureForm {
   private static final UUID MOVEMENT_MODIFIER = UUID.fromString("949d0f31-a92f-4a21-ae1d-388f117ddf32");

   public static boolean hasDragonEffect(EntityDragonBase dragon) {
      return isSmall(dragon) && ((MiniatureForm.Holder)dragon).dragonmaid$miniWorn() && !DragonForms.isHumanoid(dragon);
   }

   public static double movementLimit(EntityDragonBase dragon) {
      CompanionBalanceConfig.Values config = CompanionBalanceConfig.values();
      return (dragon.minimumSpeed + (dragon.maximumSpeed - dragon.minimumSpeed) * (double)config.movementAge() / 125.0D) * config.movementMultiplier();
   }

   public static void refreshMovement(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         AttributeInstance speed = dragon.getAttribute(Attributes.MOVEMENT_SPEED);
         if (speed != null) {
            double offset = hasDragonEffect(dragon) ? Math.min(0.0D, movementLimit(dragon) - speed.getBaseValue()) : 0.0D;
            AttributeModifier previous = speed.getModifier(MOVEMENT_MODIFIER);
            if (previous == null || previous.getAmount() != offset) {
               speed.removeModifier(MOVEMENT_MODIFIER);
               if (offset != 0.0D) {
                  speed.addTransientModifier(new AttributeModifier(MOVEMENT_MODIFIER, "Miniature dragon movement", offset, Operation.ADDITION));
               }

            }
         }
      }
   }

   private MiniatureForm() {
   }

   public static boolean isSmall(EntityDragonBase dragon) {
      return ((MiniatureForm.Holder)dragon).dragonmaid$small();
   }

   public static boolean isShoulderMini(EntityDragonBase dragon) {
      return isSmall(dragon) && ((MiniatureForm.Holder)dragon).dragonmaid$miniWorn() && !DragonForms.isHumanoid(dragon) && dragon.isTame() && dragon.getOwnerUUID() != null && dragon.isAlive() && !dragon.isModelDead();
   }

   public static boolean isMatureMini(EntityDragonBase dragon) {
      return isShoulderMini(dragon) && dragon.getDragonStage() >= 3;
   }

   public static float visualSize(EntityDragonBase dragon) {
      float real = dragon.getRenderSize();
      int visualDays = CompanionBalanceConfig.values().visualAge();
      if (isSmall(dragon) && dragon.getAgeInDays() > visualDays) {
         float[] first = dragon.growth_stages[0];
         return Math.min(real, first[0] + (first[1] - first[0]) / 25.0F * (float)visualDays);
      } else {
         return real;
      }
   }

   public static int humanoidModelStage(EntityDragonBase dragon) {
      return isSmall(dragon) ? 3 : dragon.getDragonStage();
   }

   public static void equipmentChanged(EntityDragonBase dragon, boolean effect) {
      MiniatureForm.Holder holder = (MiniatureForm.Holder)dragon;
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && !holder.dragonmaid$readingSize()) {
         boolean worn = effect && dragon.isTame() && dragon.getOwnerUUID() != null;
         boolean previous = holder.dragonmaid$miniWorn();
         if (previous == worn && isSmall(dragon) == worn) {
            refreshMovement(dragon);
         } else {
            apply(dragon, worn);
            if (previous && !worn && isSmall(dragon)) {
               LivingEntity var6 = dragon.getOwner();
               if (var6 instanceof ServerPlayer) {
                  ServerPlayer owner = (ServerPlayer)var6;
                  owner.displayClientMessage(Component.translatable("message.dragonmaid.miniature_waiting"), true);
               }
            }

         }
      }
   }

   public static void retry(EntityDragonBase dragon) {
      MiniatureForm.Holder holder = (MiniatureForm.Holder)dragon;
      if (holder.dragonmaid$small() != holder.dragonmaid$miniWorn() && (dragon.tickCount + dragon.getId()) % 20 == 0) {
         apply(dragon, holder.dragonmaid$miniWorn());
      }

   }

   private static void apply(EntityDragonBase dragon, boolean worn) {
      MiniatureForm.Holder holder = (MiniatureForm.Holder)dragon;
      boolean small = holder.dragonmaid$small();
      boolean requested = worn;
      if (worn && !small && dragon.getPassengers().stream().anyMatch(Player.class::isInstance)) {
         requested = false;
      }

      if (!worn && small && !canGrowHere(dragon)) {
         requested = true;
      }

      if (small != requested || holder.dragonmaid$miniWorn() != worn) {
         setState(dragon, requested, worn);
         if (dragon.isAddedToWorld()) {
            DragonNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), MiniatureSizeMessage.of(dragon));
         }

      }
   }

   public static void setState(EntityDragonBase dragon, boolean small, boolean worn) {
      boolean changed = isSmall(dragon) != small;
      ((MiniatureForm.Holder)dragon).dragonmaid$sizeState(small, worn);
      refreshMovement(dragon);
      if (changed) {
         dragon.refreshDimensions();
      }

   }

   private static boolean canGrowHere(EntityDragonBase dragon) {
      if (!dragon.isAddedToWorld()) {
         return false;
      } else {
         EntityDimensions full = DragonForms.isHumanoid(dragon) ? DragonForms.humanoidDimensions(dragon, dragon.getPose(), false) : dragon.getType().getDimensions().scale(Math.min(dragon.getRenderSize() * 0.35F, 7.0F));
         if (dragon.isPassenger()) {
            Entity var3 = dragon.getVehicle();
            if (!(var3 instanceof Player)) {
               return false;
            }

            Player rider = (Player)var3;
            if (dragon.getDragonStage() > 1) {
               return landFromShoulder(dragon, rider, full);
            }
         }

         return full.width <= dragon.getBbWidth() && full.height <= dragon.getBbHeight() ? true : clear(dragon, full.makeBoundingBox(dragon.position()));
      }
   }

   private static boolean landFromShoulder(EntityDragonBase dragon, Player rider, EntityDimensions full) {
      if (!rider.onGround()) {
         return false;
      } else {
         double offset = (double)(full.width + rider.getBbWidth()) * 0.5D + 0.25D;

         for(Direction direction : Plane.HORIZONTAL) {
            Vec3 landing = rider.position().add((double)direction.getStepX() * offset, 0.0D, (double)direction.getStepZ() * offset);
            AABB bounds = full.makeBoundingBox(landing);
            AABB path = dragon.getBoundingBox().expandTowards(landing.subtract(dragon.position()));
            if (clear(dragon, bounds) && clear(dragon, path)) {
               BlockPos floor = BlockPos.containing(landing.x, landing.y - 0.01D, landing.z);
               if (com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockState(floor).isFaceSturdy(com.example.dragonmaid.util.DragonLevels.of(dragon), floor, Direction.UP)) {
                  dragon.stopRiding();
                  if (dragon.isPassenger()) {
                     return false;
                  }

                  dragon.moveTo(landing.x, landing.y, landing.z, dragon.getYRot(), dragon.getXRot());
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static boolean clear(EntityDragonBase dragon, AABB box) {
      AABB bounds = box.deflate(1.0E-4D);
      return DragonForms.containedInLoadedWorld(dragon, bounds) && !com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockCollisions(dragon, bounds).iterator().hasNext() && dragon.level().getEntities(dragon, bounds, (other) -> !dragon.isPart(other) && dragon.canCollideWith(other)).isEmpty();
   }

   @SubscribeEvent
   public static void track(PlayerEvent.StartTracking event) {
      Player var3 = event.getEntity();
      if (var3 instanceof ServerPlayer player) {
         Entity var4 = event.getTarget();
         if (var4 instanceof EntityDragonBase dragon) {
            if (isSmall(dragon) || ((MiniatureForm.Holder)dragon).dragonmaid$miniWorn()) {
               DragonNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), MiniatureSizeMessage.of(dragon));
            }
         }
      }

   }

   public interface Holder {
      boolean dragonmaid$small();

      boolean dragonmaid$miniWorn();

      boolean dragonmaid$readingSize();

      void dragonmaid$sizeState(boolean var1, boolean var2);
   }
}
