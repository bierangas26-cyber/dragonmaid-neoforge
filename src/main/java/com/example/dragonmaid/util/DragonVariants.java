package com.example.dragonmaid.util;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Locale;
import net.minecraft.world.item.Item;

/** CE 1.3.1 的 EntityDragonBase.getVariant() 返回 String（javap 实证），这里补回原版以 int 索引的用法。 */
public final class DragonVariants {
   private DragonVariants() {
   }

   /** 用 getVariantName(i) 反查变体下标；查不到回 0。 */
   public static int index(EntityDragonBase dragon) {
      String variant = dragon.getVariant();
      for(int i = 0; i < 16; ++i) {
         try {
            if (variant != null && variant.equals(dragon.getVariantName(i))) {
               return i;
            }
         } catch (RuntimeException var4) {
         }
      }
      return 0;
   }

   /** 原版 getVariantScale(variant) 的替代：按变体名映射到 CE 的龙鳞物品。 */
   public static Item scaleItem(EntityDragonBase dragon) {
      String v = String.valueOf(dragon.getVariant()).toLowerCase(Locale.ROOT);
      RegistrySupplier<Item> supplier = switch (v) {
         case "red" -> IafItems.DRAGONSCALES_RED;
         case "green" -> IafItems.DRAGONSCALES_GREEN;
         case "bronze" -> IafItems.DRAGONSCALES_BRONZE;
         case "gray", "grey" -> IafItems.DRAGONSCALES_GRAY;
         case "blue" -> IafItems.DRAGONSCALES_BLUE;
         case "white" -> IafItems.DRAGONSCALES_WHITE;
         case "sapphire" -> IafItems.DRAGONSCALES_SAPPHIRE;
         case "silver" -> IafItems.DRAGONSCALES_SILVER;
         case "electric" -> IafItems.DRAGONSCALES_ELECTRIC;
         case "amethyst" -> IafItems.DRAGONSCALES_AMETHYST;
         case "copper" -> IafItems.DRAGONSCALES_COPPER;
         case "black" -> IafItems.DRAGONSCALES_BLACK;
         default -> IafItems.DRAGONSCALES_GRAY;
      };
      return (Item)supplier.get();
   }
}
