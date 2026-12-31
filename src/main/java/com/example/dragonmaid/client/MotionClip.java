package com.example.dragonmaid.client;

import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import net.minecraft.resources.Identifier;

/** Existing motion timelines, including menus and fitted wings, are expressed in game ticks. */
record MotionClip(Animation source) {
    String name() { return source.name(); }
    double length() { return source.length() * 20D; }
    BoneAnimation[] boneAnimations() { return source.boneAnimations(); }

    static BakedAnimations set(Identifier resource) {
        return GeckoLibResources.getBakedAnimations().cache().get(PoseGeometry.key(resource));
    }

    static MotionClip find(BakedAnimations set, String key) {
        Animation clip = set == null ? null : set.getAnimation(key);
        return clip == null ? null : new MotionClip(clip);
    }
}
