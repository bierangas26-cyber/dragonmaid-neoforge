package com.example.dragonmaid.compat;

import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.mixin.DragonForgeInputAccessor;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForge;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForgeInput;
import com.iafenvoy.iceandfire.entity.block.BlockEntitySync;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class ForgeCooperation {
   private static final Map<BlockEntityDragonForge, ForgeCooperation.Batch> PENDING = new WeakHashMap();

   private ForgeCooperation() {
   }

   public static void fuelNative(BlockEntityDragonForgeInput input, EntityDragonBase dragon) {
      input.onHitWithFlame();
      Level coreLevel = input.getLevel();
      if (coreLevel instanceof ServerLevel level) {
         if (dragon.level() == level) {
            BlockEntityDragonForge core = ((DragonForgeInputAccessor)input).dragonmaid$getForgeCore();
            if (core != null) {
               record(core, input, dragon);
            }

            return;
         }
      }

   }

   public static void fuelHuman(BlockEntityDragonForge core, EntityDragonBase dragon) {
      core.transferPower(1);
      Level inputLevel = core.getLevel();
      if (inputLevel instanceof ServerLevel level) {
         if (dragon.level() == level && dragon.burningTarget != null && level.hasChunkAt(dragon.burningTarget)) {
            BlockEntity var4 = level.getBlockEntity(dragon.burningTarget);
            if (var4 instanceof BlockEntityDragonForgeInput) {
               BlockEntityDragonForgeInput input = (BlockEntityDragonForgeInput)var4;
               record(core, input, dragon);
            }

            return;
         }
      }

   }

   private static void record(BlockEntityDragonForge core, BlockEntityDragonForgeInput input, EntityDragonBase dragon) {
      Level nowLevel = core.getLevel();
      if (nowLevel instanceof ServerLevel level) {
         if (input.getLevel() == level && dragon.level() == level) {
            long now = level.getGameTime();
            ForgeCooperation.Batch batch = (ForgeCooperation.Batch)PENDING.get(core);
            if (batch != null && batch.tick == now && batch.dragons.contains(dragon.getUUID())) {
               return;
            }

            if (level.hasChunkAt(core.getBlockPos()) && level.getBlockEntity(core.getBlockPos()) == core && level.hasChunkAt(input.getBlockPos()) && level.getBlockEntity(input.getBlockPos()) == input && !dragon.isRemoved() && dragon.isAlive() && !dragon.isModelDead() && !dragon.isBaby() && (!DragonForms.isHumanoid(dragon) || dragon.getDragonStage() >= 3) && dragon.burningTarget != null && dragon.burningTarget.equals(input.getBlockPos()) && core.assembled() && core.canSmelt()) {
               boolean tameOrPhysicallyChained = dragon.isTame() || GuardEscort.hasChain(dragon);
               if (tameOrPhysicallyChained && (!DragonForms.isHumanoid(dragon) || dragon.isTame())) {
                  Block block = level.getBlockState(input.getBlockPos()).getBlock();
                  int type = block == IafBlocks.DRAGONFORGE_FIRE_INPUT.get() ? 0 : (block == IafBlocks.DRAGONFORGE_ICE_INPUT.get() ? 1 : (block == IafBlocks.DRAGONFORGE_LIGHTNING_INPUT.get() ? 2 : -1));
                  if (type >= 0 && type == dragon.dragonType.getIntFromType() && type == core.getFireType(core.getBlockState().getBlock())) {
                     Vec3 target = Vec3.atCenterOf(input.getBlockPos());
                     Vec3 source = dragon.getEyePosition();
                     BlockHitResult hit = level.clip(new ClipContext(source, target, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, dragon));
                     if (hit.getType() != Type.MISS && !hit.getBlockPos().equals(input.getBlockPos())) {
                        return;
                     }

                     if (batch == null || batch.tick != now) {
                        batch = new ForgeCooperation.Batch(now, core);
                        PENDING.put(core, batch);
                     }

                     batch.dragons.add(dragon.getUUID());
                     return;
                  }

                  return;
               }

               return;
            }

            return;
         }
      }

   }

   private static boolean sameStack(ItemStack a, ItemStack b) {
      return a.getCount() == b.getCount() && ItemStack.isSameItemSameTags(a, b);
   }

   @SubscribeEvent
   public static void afterWorldTick(TickEvent.LevelTickEvent event) {
      if (event.phase == Phase.END) {
         Level iterator = event.level;
         if (iterator instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)iterator;
            Iterator var8 = PENDING.entrySet().iterator();

            while(var8.hasNext()) {
               Map.Entry<BlockEntityDragonForge, ForgeCooperation.Batch> entry = (Map.Entry)var8.next();
               BlockEntityDragonForge core = (BlockEntityDragonForge)entry.getKey();
               ForgeCooperation.Batch batch = (ForgeCooperation.Batch)entry.getValue();
               if (core != null && core.getLevel() != null && !core.isRemoved()) {
                  if (core.getLevel() == level) {
                     var8.remove();
                     if (batch.tick == level.getGameTime() && batch.dragons.size() >= 2 && level.hasChunkAt(core.getBlockPos()) && level.getBlockEntity(core.getBlockPos()) == core && core.assembled() && core.canSmelt() && core.getPropertyDelegate().cookTime > 0 && core.getPropertyDelegate().cookTime >= batch.startCookTime && sameStack(batch.input, core.getItem(0)) && sameStack(batch.blood, core.getItem(1)) && sameStack(batch.output, core.getItem(2))) {
                        int limit = core.getMaxCookTime() - 1;
                        if (limit > core.getPropertyDelegate().cookTime) {
                           int extra = batch.dragons.size() - 1;
                           core.getPropertyDelegate().cookTime += Math.min(extra, limit - core.getPropertyDelegate().cookTime);
                           core.setChanged();
                           // IAF-CE: MessageUpdateDragonforge packet removed in CE; block entity sync via BlockEntitySync
                            core.setChanged();
                        }
                     }
                  }
               } else {
                  var8.remove();
               }
            }

            return;
         }
      }

   }

   private static final class Batch {
      final long tick;
      final int startCookTime;
      final ItemStack input;
      final ItemStack blood;
      final ItemStack output;
      final Set<UUID> dragons = new HashSet();

      Batch(long tick, BlockEntityDragonForge core) {
         this.tick = tick;
         this.startCookTime = core.getPropertyDelegate().cookTime;
         this.input = core.getItem(0).copy();
         this.blood = core.getItem(1).copy();
         this.output = core.getItem(2).copy();
      }
   }
}
