package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.MultipartPartEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(remap = false, value = {MultipartPartEntity.class})
public abstract class DragonPartInjuryMixin extends Entity {
    protected DragonPartInjuryMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    public boolean canBeHitByProjectile() {
        Entity entity = (Object) this instanceof PartEntity<?> part ? part.getParent() : null;

        if (entity instanceof DragonBaseEntity dragon
            && HumanoidLife.isInjured(dragon)
            && dragon.getHealth() <= 0.0F) {
            return false;
        }

        return super.canBeHitByProjectile();
    }
}
