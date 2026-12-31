package com.example.dragonmaid.data;

import com.example.dragonmaid.compat.WorldData;

import net.minecraft.nbt.CompoundTag;

public final class LifeStateMigration {
    public static final int SAVE_VERSION = 6;

    private LifeStateMigration() {
    }

    public static boolean trackedOnLoad(CompoundTag state, int deathStage) {
        return state.contains("LifeTracked")
            ? state.getBooleanOr("LifeTracked", false)
            : state.contains("Executed") && state.getBooleanOr("Humanoid", false) && (state.getBooleanOr("Executed", false) || deathStage == 0);
    }

    public static boolean restoreLegacyInjuryAi(net.minecraft.world.level.storage.ValueInput input, boolean tamed, boolean hasOwner, int deathStage) {
        var entity = new CompoundTag();
        input.read("DragonMaid", CompoundTag.CODEC).ifPresent(state -> entity.put("DragonMaid", state));
        entity.putBoolean("NoAI", input.getBooleanOr("NoAI", false));
        return restoreLegacyInjuryAi(entity, tamed, hasOwner, deathStage);
    }

    public static boolean restoreLegacyInjuryAi(CompoundTag entity, boolean tamed, boolean hasOwner, int deathStage) {
        if (tamed && hasOwner && deathStage == 0 && WorldData.contains(entity, "DragonMaid", 10) && WorldData.contains(entity, "NoAI", 1) && entity.getBooleanOr("NoAI", false)) {
            CompoundTag compoundtag = entity.getCompoundOrEmpty("DragonMaid");
            if (!WorldData.contains(compoundtag, "Version", 3)) {
                return false;
            } else {
                int i = compoundtag.getIntOr("Version", 0);
                return i >= 1
                    && i <= 5
                    && WorldData.contains(compoundtag, "LifeTracked", 1)
                    && compoundtag.getBooleanOr("LifeTracked", false)
                    && WorldData.contains(compoundtag, "Executed", 1)
                    && !compoundtag.getBooleanOr("Executed", false);
            }
        } else {
            return false;
        }
    }
}
