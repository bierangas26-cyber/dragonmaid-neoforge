package com.example.dragonmaid.menu;

import com.example.dragonmaid.recall.RecallContent;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
   public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "dragonmaid");
   public static final RegistryObject<MenuType<KnowledgeMenu>> KNOWLEDGE = MENUS.register("knowledge", () -> IForgeMenuType.create(KnowledgeMenu::new));
   public static final RegistryObject<MenuType<AccessoryMenu>> ACCESSORIES = MENUS.register("accessories", () -> IForgeMenuType.create(AccessoryMenu::new));
   public static final RegistryObject<MenuType<?>> RECALL = RecallContent.menu();
   public static final RegistryObject<MenuType<RelationshipMenu>> RELATIONSHIP = MENUS.register("relationship", () -> IForgeMenuType.create(RelationshipMenu::new));

   private ModMenus() {
   }
}
