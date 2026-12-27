package com.example.dragonmaid.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * CE 1.3.1 的 EntityDragonBase 自己声明了 `public EntityGetter level()`（javap 实证），
 * 在源码里 `dragon.level()` 会被解析成这个更宽返回类型，导致 Level 的 API 全部不可见。
 * 这里用静态类型 Entity 接收参数，编译期绑定 vanilla 的 `Entity.level() -> Level`；
 * EntityDragonBase 实例可隐式向上转型，运行时仍是同一个 Level 实例。
 */
public final class DragonLevels {
   private DragonLevels() {
   }

   public static Level of(Entity entity) {
      return entity.level();
   }
}
