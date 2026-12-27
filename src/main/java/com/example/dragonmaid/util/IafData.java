package com.example.dragonmaid.util;

import com.iafenvoy.iceandfire.data.component.IafEntityData;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;

/** CE 1.3.1 把 IAF 实体附加数据改成了 IafEntityData.get(entity)（javap 实证），这里包一层 Optional 以保持原有调用形状。 */
public final class IafData {
   private IafData() {
   }

   public static Optional<IafEntityData> of(LivingEntity entity) {
      return Optional.ofNullable(IafEntityData.get(entity));
   }
}
