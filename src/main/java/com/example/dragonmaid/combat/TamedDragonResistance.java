package com.example.dragonmaid.combat;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.compat.CompanionRelations;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class TamedDragonResistance {
   private static final UUID NIL_UUID = new UUID(0L, 0L);

   private TamedDragonResistance() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void hurt(LivingHurtEvent event) {
      LivingEntity multiplier = event.getEntity();
      if (multiplier instanceof EntityDragonBase dragon) {
         if (dragon.level() instanceof ServerLevel && !(event.getAmount() <= 0.0F) && Float.isFinite(event.getAmount())) {
            double multiplierR123 = multiplier(dragon, event.getSource());
            if (multiplierR123 < 1.0D) {
               event.setAmount((float)((double)event.getAmount() * multiplierR123));
            }

            return;
         }
      }

   }

   public static double multiplier(EntityDragonBase defender, DamageSource source) {
      UUID owner = defender.getOwnerUUID();
      if (defender.isTame() && owner != null && !NIL_UUID.equals(owner)) {
         Entity var4 = source.getEntity();
         if (var4 instanceof EntityDragonBase) {
            EntityDragonBase attacker = (EntityDragonBase)var4;
            if (!attacker.isTame() && attacker.getOwnerUUID() == null && attacker.level() == defender.level() && !CompanionRelations.isAlly(defender, attacker)) {
               if (!source.is(IafDamageTypes.DRAGON_FIRE_TYPE) && !source.is(IafDamageTypes.DRAGON_ICE_TYPE) && !source.is(IafDamageTypes.DRAGON_LIGHTNING_TYPE)) {
                  return source.is(DamageTypes.MOB_ATTACK) ? DragonMaidConfig.WILD_DRAGON_MELEE_DAMAGE_MULTIPLIER.get() : 1.0D;
               }

               return DragonMaidConfig.WILD_DRAGON_BREATH_DAMAGE_MULTIPLIER.get();
            }
         }
      }

      return 1.0D;
   }
}
