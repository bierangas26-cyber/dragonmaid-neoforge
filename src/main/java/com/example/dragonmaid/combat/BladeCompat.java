package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.entity.DragonTridentFlight;
import com.example.dragonmaid.entity.ModEntities;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** Shared 1.21.1 combat helpers for dragon and player weapons. */
public final class BladeCompat {
    private BladeCompat() {
    }

    /** accessory/DragonHands#availableMainHand（1.2.7：三叉戟飞出时主手视为空，由 accessory 包实现）。 */
    public static ItemStack availableMainHand(DragonBaseEntity dragon) {
        return DragonHands.availableMainHand(dragon);
    }

    public static boolean unlocked(int knowledgeLevel) {
        return DragonHands.unlocked(knowledgeLevel);
    }

    public static boolean flightAirborne(DragonBaseEntity dragon) {
        return com.example.dragonmaid.movement.HumanoidFlight.airborne(dragon);
    }

    public static boolean flightValidRider(DragonBaseEntity dragon, Entity rider) {
        return rider instanceof net.minecraft.world.entity.player.Player player
                && com.example.dragonmaid.movement.HumanoidFlight.validRider(dragon, player);
    }

    public static boolean flightEmptyHands(LivingEntity rider) {
        return rider instanceof net.minecraft.world.entity.player.Player player
                && com.example.dragonmaid.movement.HumanoidFlight.emptyHands(player);
    }

    public static boolean flightWantsGuard(DragonBaseEntity dragon) {
        return com.example.dragonmaid.movement.HumanoidFlight.of(dragon).wantsGuard();
    }

    private static int ticks(double seconds) {
        return (int) Math.round(Math.max(0.0, seconds) * 20.0);
    }

    public static int guardDelayTicks() {
        return ticks(com.example.dragonmaid.DragonMaidConfig.LONGSWORD_GUARD_DELAY.get());
    }

    public static int parryWindowTicks() {
        return ticks(com.example.dragonmaid.DragonMaidConfig.LONGSWORD_PARRY_WINDOW.get());
    }

    public static int parryCooldownTicks() {
        return ticks(com.example.dragonmaid.DragonMaidConfig.LONGSWORD_PARRY_COOLDOWN.get());
    }

    public static boolean secondChanceTriggersCooldown() {
        return com.example.dragonmaid.DragonMaidConfig.LONGSWORD_SECOND_CHANCE_COOLDOWN.get();
    }

    public static int enchantLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        int best = 0;
        for (var entry : stack.getTagEnchantments().entrySet()) {
            if (entry.getKey().is(key)) {
                best = Math.max(best, entry.getIntValue());
            }
        }
        return best;
    }

    public static int riptide(ItemStack stack) {
        return enchantLevel(stack, Enchantments.RIPTIDE);
    }

    public static int loyalty(ItemStack stack) {
        return enchantLevel(stack, Enchantments.LOYALTY);
    }

    public static int sweepingEdge(ItemStack stack) {
        return enchantLevel(stack, Enchantments.SWEEPING_EDGE);
    }

    /** Flat vanilla enchantment bonuses used by the original custom melee and trident attacks. */
    public static float damageBonus(ItemStack stack, LivingEntity target) {
        if (target == null) {
            return 0.0F;
        }
        EntityType<?> type = target.getType();
        int sharpness = enchantLevel(stack, Enchantments.SHARPNESS);
        float bonus = sharpness == 0 ? 0.0F : 0.5F * (sharpness + 1);
        if (type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_IMPALING)) {
            bonus += 2.5F * enchantLevel(stack, Enchantments.IMPALING);
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            bonus += 2.5F * (float) enchantLevel(stack, Enchantments.SMITE);
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.ARTHROPOD) || type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            bonus += 2.5F * (float) enchantLevel(stack, Enchantments.BANE_OF_ARTHROPODS);
        }
        return bonus;
    }

    /** EnchantmentHelper.doPostHurtEffects/doPostDamageEffects 的 1.21.1 等价实现。 */
    public static void postAttackEffects(LivingEntity attacker, LivingEntity victim) {
        if (attacker != null && victim != null && victim.level() instanceof ServerLevel level) {
            DamageSource source = attacker.damageSources().mobAttack(attacker);
            EnchantmentHelper.doPostAttackEffects(level, victim, source);
        }
    }

    public static boolean tridentAway(DragonBaseEntity dragon) {
        return DragonHands.inventory(dragon).tridentAway();
    }

    public static boolean trackFlight(DragonBaseEntity dragon, DragonTridentFlight flight) {
        return DragonHands.inventory(dragon).trackFlight(flight);
    }

    public static boolean ownsFlight(DragonBaseEntity dragon, DragonTridentFlight flight) {
        return DragonHands.inventory(dragon).ownsFlight(flight);
    }

    public static void finishFlight(DragonBaseEntity dragon, DragonTridentFlight flight) {
        DragonHands.inventory(dragon).finishFlight(flight);
    }

    public static SimpleParticleType bladeSweepParticle() {
        return com.example.dragonmaid.particle.ModParticles.BLADE_SWEEP.get();
    }

    public static EntityType<DragonTridentFlight> tridentFlightType() {
        return ModEntities.DRAGON_TRIDENT.get();
    }

    public static void sendRiposte(ServerPlayer player, Item item, int useSequence, int recoveryTicks) {
        if (player == null || item == null) {
            return;
        }
        com.example.dragonmaid.network.PlayerRiposteMessage.send(player, item, useSequence, recoveryTicks);
    }

    public static void sendKatanaDraw(ServerPlayer viewer, ServerPlayer wielder) {
        if (viewer == null || wielder == null) {
            return;
        }
        com.example.dragonmaid.network.PlayerKatanaDrawMessage.send(viewer, wielder);
    }
}
