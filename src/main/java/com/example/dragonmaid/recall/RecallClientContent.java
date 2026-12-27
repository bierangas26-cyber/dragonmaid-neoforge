package com.example.dragonmaid.recall;

import com.example.dragonmaid.client.RecallScreen;
import com.example.dragonmaid.menu.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;

public final class RecallClientContent {
   private RecallClientContent() {
   }

   public static void setup() {
      MenuScreens.register((MenuType)ModMenus.RECALL.get(), RecallScreen::new);
   }
}
