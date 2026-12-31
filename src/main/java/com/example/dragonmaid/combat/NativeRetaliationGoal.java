package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;

public final class NativeRetaliationGoal extends HurtByTargetGoal {
   private final EntityDragonBase dragon;

   public NativeRetaliationGoal(EntityDragonBase dragon) {
      super(dragon, new Class[0]);
      this.dragon = dragon;
   }

   public boolean canUse() {
      return !this.dragon.isTame() || this.available() && DragonRetaliation.isAttacker(this.dragon, this.dragon.getLastHurtByMob()) ? super.canUse() : false;
   }

   public boolean canContinueToUse() {
      return !this.dragon.isTame() || this.available() && DragonRetaliation.isAttacker(this.dragon, this.dragon.getTarget()) ? super.canContinueToUse() : false;
   }

   protected double getFollowDistance() {
      return this.dragon.isTame() ? 48.0 : super.getFollowDistance();
   }

   private boolean available() {
      return !DragonForms.isHumanoid(this.dragon)
         && DragonRetaliation.canRespond(this.dragon)
         && this.dragon.getCommand() != 1
         && !this.dragon.isOrderedToSit()
         && !this.dragon.isSleeping()
         && !DragonForms.state(this.dragon).dragonmaid$isReturningToRest();
   }
}
