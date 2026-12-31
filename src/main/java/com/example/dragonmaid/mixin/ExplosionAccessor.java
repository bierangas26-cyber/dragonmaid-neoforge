package com.example.dragonmaid.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** NeoForge's detonation event exposes the explosion but keeps its exact damage source private. */
@Mixin(Explosion.class)
public interface ExplosionAccessor {
    @Accessor("damageSource")
    DamageSource dragonmaid$damageSource();
}
