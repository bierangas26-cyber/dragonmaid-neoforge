package com.example.dragonmaid.combat;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class MiniatureBreathSounds {
   private MiniatureBreathSounds() {
   }

   static void launch(EntityDragonBase dragon, Vec3 mouth) {
      Level var3 = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (var3 instanceof ServerLevel level) {
         if (!dragon.isSilent()) {
            level.playSound((Player)null, mouth.x, mouth.y, mouth.z, dragon instanceof EntityLightningDragon ? IafSounds.LIGHTNINGDRAGON_BREATH.get() : (dragon instanceof EntityIceDragon ? IafSounds.ICEDRAGON_BREATH.get() : IafSounds.FIREDRAGON_BREATH.get()), dragon.getSoundSource(), 1.5F, 1.2F);
            if (!(dragon instanceof EntityLightningDragon)) {
               level.playSound((Player)null, mouth.x, mouth.y, mouth.z, SoundEvents.BLAZE_SHOOT, dragon.getSoundSource(), 1.5F, 0.95F + dragon.getRandom().nextFloat() * 0.1F);
            }

            return;
         }
      }

   }

   static void impact(EntityDragonBase dragon, Vec3 point, float volume) {
      Level var4 = com.example.dragonmaid.util.DragonLevels.of(dragon);
      if (var4 instanceof ServerLevel level) {
         if (!dragon.isSilent()) {
            level.playSound((Player)null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, dragon.getSoundSource(), volume, 1.35F);
            return;
         }
      }

   }
}
