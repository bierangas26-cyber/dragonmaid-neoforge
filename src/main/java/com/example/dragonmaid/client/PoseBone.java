package com.example.dragonmaid.client;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.joml.Quaternionf;

/** Per-renderer mutable pose. The bones and cubes in the GeckoLib 5 cache remain immutable. */
final class PoseBone {
    private final PoseBone parent;
    private final String name;
    private final List<PoseBone> children = new ArrayList<>();
    private final List<GeoCube> cubes = new ArrayList<>();
    private float pivotX, pivotY, pivotZ;
    private float rotX, rotY, rotZ;
    private float x, y, z;
    private float sx = 1, sy = 1, sz = 1;
    private boolean hidden, hideChildren;
    private BindPose bind;

    PoseBone(PoseBone parent, String name) {
        this.parent = parent;
        this.name = name;
    }

    PoseBone(PoseBone parent, GeoBone source) {
        this(parent, source.name());
        pivotX = source.pivotX();
        pivotY = source.pivotY();
        pivotZ = source.pivotZ();
        updateRotation(source.baseRotX(), source.baseRotY(), source.baseRotZ());
        saveInitialSnapshot();
        if (source instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                cubes.add(new GeoCube(cube.quads().clone(), cube.pivot(), cube.rotation(), cube.size()));
            }
        }
        for (GeoBone child : source.children()) children.add(new PoseBone(this, child));
    }

    record BindPose(float getRotX, float getRotY, float getRotZ,
                    float getOffsetX, float getOffsetY, float getOffsetZ,
                    float getScaleX, float getScaleY, float getScaleZ) { }

    BindPose getInitialSnapshot() { return bind; }
    void saveInitialSnapshot() { bind = new BindPose(rotX, rotY, rotZ, x, y, z, sx, sy, sz); }
    PoseBone getParent() { return parent; }
    List<PoseBone> getChildBones() { return children; }
    List<GeoCube> getCubes() { return cubes; }
    String getName() { return name; }
    boolean isHidden() { return hidden; }
    boolean isHidingChildren() { return hideChildren; }
    void setHidden(boolean value) { hidden = value; }
    void setChildrenHidden(boolean value) { hideChildren = value; }
    float getPivotX() { return pivotX; }
    float getPivotY() { return pivotY; }
    float getPivotZ() { return pivotZ; }
    void setPivotX(float v) { pivotX = v; }
    void setPivotY(float v) { pivotY = v; }
    void setPivotZ(float v) { pivotZ = v; }
    float getPosX() { return x; }
    float getPosY() { return y; }
    float getPosZ() { return z; }
    void setPosY(float v) { y = v; }
    float getRotX() { return rotX; }
    float getRotY() { return rotY; }
    float getRotZ() { return rotZ; }
    float getScaleX() { return sx; }
    float getScaleY() { return sy; }
    float getScaleZ() { return sz; }
    void updatePosition(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    void updateRotation(float x, float y, float z) { rotX = x; rotY = y; rotZ = z; }
    void updateScale(float x, float y, float z) { sx = x; sy = y; sz = z; }

    void toPivot(PoseStack pose) { pose.translate(pivotX / 16F, pivotY / 16F, pivotZ / 16F); }

    void transform(PoseStack pose) {
        pose.translate(-x / 16F, y / 16F, z / 16F);
        toPivot(pose);
        if (rotX != 0 || rotY != 0 || rotZ != 0) pose.mulPose(new Quaternionf().rotationZYX(rotZ, rotY, rotX));
        if (sx != 1 || sy != 1 || sz != 1) pose.scale(sx, sy, sz);
        pose.translate(-pivotX / 16F, -pivotY / 16F, -pivotZ / 16F);
    }
}
