package com.example.dragonmaid.client;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Sleep has a separate per-entity clock so the menu and a second dragon never advance an active clip. */
final class IceFemaleAnimatable {
    private final FemaleDragonAssets assets;
    private final Map<DragonBaseEntity, Sleep> sleeping = new WeakHashMap<>();
    private Level level;

    IceFemaleAnimatable(FemaleDragonAssets assets) { this.assets = assets; }

    void prepare(DragonBaseEntity dragon) {
        if (dragon.level() != level) {
            clearWorldState();
            level = dragon.level();
        }
    }

    boolean clearWorldState() {
        boolean active = level != null;
        sleeping.clear();
        level = null;
        return active;
    }

    private static final class Sleep {
        int generation = Integer.MIN_VALUE;
        int lastTick;
        boolean wasSleeping, seated, exited;
        double start;
        String[] clips;
    }

    void rememberSeatedPose(DragonBaseEntity dragon, boolean seated, int generation) {
        Sleep state = sleeping.get(dragon);
        if (state != null && generation == state.generation) state.seated = seated;
    }

    record Frame(DragonBaseEntity entity, float getPartialTick, MotionClip clip, double tick,
                 boolean resumeSeated, float headPitch, float netHeadYaw) {
        float getLimbSwing() { return entity.walkAnimation.position(getPartialTick); }
        float getLimbSwingAmount() { return entity.walkAnimation.speed(getPartialTick); }
    }

    Frame frame(DragonBaseEntity dragon, float partial, IceFemaleModel model) {
        var motion = HumanoidMotion.get(dragon);
        Sleep state = sleeping.computeIfAbsent(dragon, ignored -> new Sleep());
        double now = dragon.tickCount + (double) partial;
        boolean asleep = !dragon.isModelDead() && dragon.isSleeping();
        boolean stale = state.generation != motion.generation() || dragon.tickCount < state.lastTick
            || dragon.tickCount - state.lastTick > 5;
        if (stale) {
            state.generation = motion.generation();
            state.wasSleeping = state.seated = false;
            state.clips = null;
        }
        if (state.wasSleeping != asleep) {
            state.start = now;
            state.wasSleeping = asleep;
            String loop = assets.sleepPrefix + ".sleep";
            if (asleep) {
                String enter = assets.sleepPrefix + ".sleep_enter";
                if (stale && dragon.sleepProgress >= 20) state.clips = new String[]{loop};
                else if (state.seated) state.clips = new String[]{assets.seatedSleepEnter(), loop};
                else if (assets.kneelingSleep()) state.clips = new String[]{assets.sitPrefix + ".sit_enter", enter, loop};
                else state.clips = new String[]{enter, loop};
            } else {
                state.seated = DragonForms.isSeated(dragon);
                String exit = assets.sleepPrefix + ".sleep_exit";
                if (state.seated) state.clips = new String[]{assets.seatedSleepExit()};
                else if (assets.kneelingSleep()) state.clips = new String[]{exit, assets.sitPrefix + ".sit_exit"};
                else state.clips = new String[]{exit};
            }
        }
        state.lastTick = dragon.tickCount;
        if (dragon.isModelDead() || !asleep && (dragon.hurtTime > 0 || motion.weight(1) > 0.1F
                || DragonForms.state(dragon).dragonmaid$getAction() != 0 || state.seated != DragonForms.isSeated(dragon))) {
            state.clips = null;
        }
        MotionClip clip = null;
        double tick = Math.max(0, now - state.start);
        boolean resume = false;
        if (state.clips != null) {
            for (int i = 0; i < state.clips.length; i++) {
                MotionClip candidate = model.getAnimation(this, state.clips[i]);
                if (candidate == null) continue;
                if (tick < candidate.length() || asleep && i + 1 == state.clips.length) {
                    clip = candidate;
                    break;
                }
                tick -= candidate.length();
            }
            if (clip == null) {
                resume = state.seated;
                state.clips = null;
            }
        }
        float head = Mth.rotLerp(partial, dragon.yHeadRotO, dragon.yHeadRot);
        float body = Mth.rotLerp(partial, dragon.yBodyRotO, dragon.yBodyRot);
        return new Frame(dragon, partial, clip, tick, resume, -dragon.getViewXRot(partial), -Mth.wrapDegrees(head - body));
    }
}
