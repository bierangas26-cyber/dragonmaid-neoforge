package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.item.ModItems;
import com.example.dragonmaid.menu.DragonDetailsMenu;
import com.example.dragonmaid.mixin.client.RendererAccessor;
import com.example.dragonmaid.network.AccessoryMenuAction;
import com.example.dragonmaid.network.DragonNetwork;
import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.screen.gui.DragonScreen;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.screen.handler.DragonScreenHandler;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class ClientEvents {
   public ClientEvents() {
   }

   @SubscribeEvent
   public static void motion(TickEvent.ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         HumanoidMotion.endTick(minecraft.level);
         ClientBreathAnimations.tick();
         ClientTailSweepAnimations.tick();
         ServiceDragonArmorTextures.tick();
         Screen var3 = minecraft.screen;
         if (var3 instanceof DragonScreen) {
            DragonScreen screen = (DragonScreen)var3;

            for(GuiEventListener child : screen.children()) {
               if (child instanceof ClientEvents.DragonButton) {
                  ClientEvents.DragonButton button = (ClientEvents.DragonButton)child;
                  button.update();
               }
            }
         }
      }

   }

   @SubscribeEvent
   public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
      clearWorldState();
   }

   @SubscribeEvent
   public static void unload(LevelEvent.Unload event) {
      if (event.getLevel().isClientSide()) {
         clearWorldState();
      }

   }

   private static void clearWorldState() {
      Minecraft minecraft = Minecraft.getInstance();
      if (!minecraft.isSameThread()) {
         minecraft.execute(ClientEvents::clearWorldState);
      } else {
         ClientTailSweepAnimations.clear();
         ClientRegistration.clearWorldState();
         ServiceDragonArmorTextures.clearCache();
      }
   }

   @SubscribeEvent
   public static void renderTick(TickEvent.RenderTickEvent event) {
      if (event.phase == Phase.START) {
         ServiceDragonArmorTextures.beginFrame();
         HumanoidStatueMaterials.beginFrame();
      } else {
         ServiceDragonArmorTextures.endFrame();
         HumanoidStatueMaterials.endFrame();
      }

   }

   private static EntityDragonBase referencedClientDragon(DragonScreen screen) {
      ClientLevel level = Minecraft.getInstance().level;
      DragonScreenHandler handler = screen.getMenu();
      if (level != null && handler != null) {
         Entity entity = level.getEntity(handler.getDragonId());
         if (entity instanceof EntityDragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void screen(ScreenEvent.Init.Post event) {
      Screen left = event.getScreen();
      if (left instanceof DragonScreen screen) {
         int var5 = (screen.width - 176) / 2;
         int top = (screen.height - 214) / 2;
         int tabsX = DragonScreenTabs.x(var5, 176);
         event.addListener(DragonScreenTabs.currentPage(tabsX, top + 8, "button.dragonmaid.equipment"));
         event.addListener(new ClientEvents.DragonButton(screen, tabsX, top + 32, ClientEvents.DragonPage.KNOWLEDGE));
         event.addListener(new ClientEvents.DragonButton(screen, tabsX, top + 56, ClientEvents.DragonPage.ACCESSORIES));
         event.addListener(new ClientEvents.DragonButton(screen, tabsX, top + 104, ClientEvents.DragonPage.RELATIONSHIP));
         event.addListener(new ClientEvents.DragonButton(screen, tabsX, top + 80, ClientEvents.DragonPage.TRANSFORM));
         event.addListener(DragonScreenTabs.battle(tabsX, top + 128, () -> referencedClientDragon(screen)));
      }
   }

   @SubscribeEvent
   public static void hideCombatSettingsParent(ScreenEvent.Render.Pre event) {
      Screen var2 = Minecraft.getInstance().screen;
      if (var2 instanceof CombatSettingsScreen battle) {
         if (battle.parent == event.getScreen()) {
            event.setCanceled(true);
         }
      }

   }

   public static void renderDetailsSlots(GuiGraphics graphics, DragonScreen screen, int left, int top) {
      AbstractContainerMenu slot = screen.getMenu();
      if (slot instanceof DragonDetailsMenu details) {
         for(int var8 = 0; var8 < 5; ++var8) {
            int x = left + DragonDetailsMenu.accessoryX(var8);
            int y = top + DragonDetailsMenu.accessoryY(var8);
            if (var8 < details.dragonmaid$unlockedSlots()) {
               DragonPanel.slot(graphics, x, y);
            } else {
               DragonPanel.lockedSlot(graphics, x, y);
            }
         }

      }
   }

   @SubscribeEvent
   public static void detailsTooltip(ScreenEvent.Render.Post event) {
      Screen left = event.getScreen();
      if (left instanceof DragonScreen screen) {
         AbstractContainerMenu var6 = screen.getMenu();
         if (var6 instanceof DragonDetailsMenu details) {
            int var7 = (screen.width - 176) / 2;
            int top = (screen.height - 214) / 2;

            for(int slot = details.dragonmaid$unlockedSlots(); slot < 5; ++slot) {
               if (DragonPanel.hovering(event.getMouseX(), event.getMouseY(), var7 + DragonDetailsMenu.accessoryX(slot), top + DragonDetailsMenu.accessoryY(slot))) {
                  event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, Component.translatable("label.dragonmaid.accessory_locked"), event.getMouseX(), event.getMouseY());
               }
            }

            return;
         }
      }

   }

   @SubscribeEvent
   public static void render(RenderLivingEvent.Pre<?, ?> event) {
      LivingEntity stage = event.getEntity();
      if (stage instanceof EntityDragonBase dragon) {
         if (DragonForms.isHumanoid(dragon) && !(event.getRenderer() instanceof HumanoidDragonRenderer) && !ClientRegistration.dragonRenderers.isEmpty()) {
            event.setCanceled(true);
            ((RendererAccessor)event.getRenderer()).dragonmaid$setShadowRadius(0.4F);
            int stageR444 = FemaleDragonAssets.stageIndex(MiniatureForm.humanoidModelStage(dragon));
            IceFemaleRenderer renderer = ((IceFemaleRenderer[])ClientRegistration.dragonRenderers.get(FemaleDragonAssets.of(dragon)))[stageR444];
            renderer.render(dragon, dragon.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            return;
         }
      }

   }

   private static final class DragonButton extends DragonScreenTabs.PageButton {
      private final DragonScreen screen;
      private final ClientEvents.DragonPage target;

      private DragonButton(DragonScreen screen, int x, int y, ClientEvents.DragonPage target) {
         super(x, y, Component.empty(), (button) -> {
            EntityDragonBase dragon = ClientEvents.referencedClientDragon(screen);
            if (dragon != null) {
               if (target != ClientEvents.DragonPage.ACCESSORIES && target != ClientEvents.DragonPage.RELATIONSHIP) {
                  DragonNetwork.CHANNEL.sendToServer(new DragonNetwork.Action(((DragonScreenHandler)screen.getMenu()).containerId, dragon.getId(), dragon.getUUID(), target == ClientEvents.DragonPage.KNOWLEDGE));
               } else {
                  DragonNetwork.CHANNEL.sendToServer(new AccessoryMenuAction(((DragonScreenHandler)screen.getMenu()).containerId, dragon.getId(), dragon.getUUID(), target == ClientEvents.DragonPage.RELATIONSHIP));
               }
            }

         });
         this.screen = screen;
         this.target = target;
         Object var10001;
         switch (target) {
            case KNOWLEDGE:
               var10001 = (Item)ModItems.DRAGON_MAID_GUIDE.get();
               break;
            case ACCESSORIES:
               var10001 = (ItemDragonArmor)IafItems.DRAGONARMOR_IRON_BODY.get();
               break;
            case RELATIONSHIP:
               var10001 = (Item)IafItems.DRAGON_MEAL.get();
               break;
            case TRANSFORM:
               var10001 = (Item)IafItems.DRAGON_HORN.get();
               break;
            default:
               throw new IncompatibleClassChangeError();
         }

         this.icon((ItemLike)var10001);
         this.update();
      }

      private void update() {
         EntityDragonBase dragon = ClientEvents.referencedClientDragon(this.screen);
         String var10000;
         switch (this.target) {
            case KNOWLEDGE:
               var10000 = "button.dragonmaid.knowledge";
               break;
            case ACCESSORIES:
               var10000 = "button.dragonmaid.accessories";
               break;
            case RELATIONSHIP:
               var10000 = "menu.dragonmaid.relationship";
               break;
            case TRANSFORM:
               var10000 = null;
               break;
            default:
               throw new IncompatibleClassChangeError();
         }

         String fixedLabel = var10000;
         if (dragon != null && Minecraft.getInstance().player != null) {
            boolean human = DragonForms.isHumanoid(dragon);
            this.setMessage(Component.translatable(fixedLabel != null ? fixedLabel : (human ? "button.dragonmaid.to_dragon" : "button.dragonmaid.to_human")));
            boolean canManage = this.target == ClientEvents.DragonPage.ACCESSORIES ? DragonAccessories.canManage(dragon, Minecraft.getInstance().player) : DragonForms.canManage(dragon, Minecraft.getInstance().player);
            this.active = canManage && (this.target != ClientEvents.DragonPage.TRANSFORM || human || DragonForms.unlocked(dragon));
            this.setTooltip(!canManage ? Tooltip.create(Component.translatable("message.dragonmaid.cannot_manage")) : (this.target == ClientEvents.DragonPage.TRANSFORM && !human && !DragonForms.unlocked(dragon) ? Tooltip.create(Component.translatable("message.dragonmaid.locked")) : null));
         } else {
            this.active = false;
            this.setMessage(Component.translatable(fixedLabel == null ? "button.dragonmaid.to_human" : fixedLabel));
            this.setTooltip(Tooltip.create(Component.translatable("message.dragonmaid.wait_for_dragon")));
         }
      }
   }

   private static enum DragonPage {
      KNOWLEDGE,
      ACCESSORIES,
      RELATIONSHIP,
      TRANSFORM;

      private DragonPage() {
      }
   }
}
