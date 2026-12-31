package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityMultipartPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

// CE forwards multipart interaction directly on the server, without a second client packet.
@Mixin({EntityMultipartPart.class})
public abstract class DragonPartInjuryMixin extends Entity {
   protected DragonPartInjuryMixin(EntityType<?> type, Level level) {
      super(type, level);
   }

   public boolean canBeHitByProjectile() {
      Entity parent = DragonForms.multipartParent((EntityMultipartPart)(Object)this);
      if (parent instanceof EntityDragonBase dragon) {
         if (HumanoidLife.isInjured(dragon) && dragon.getHealth() <= 0.0F) {
            return false;
         }
      }

      return super.canBeHitByProjectile();
   }
}
