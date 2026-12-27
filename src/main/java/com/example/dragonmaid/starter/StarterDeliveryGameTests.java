package com.example.dragonmaid.starter;

import com.example.dragonmaid.advancement.DragonAdvancements;
import com.example.dragonmaid.compat.StackNbt;
import com.example.dragonmaid.item.ModItems;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.gametest.GameTestSupport;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("dragonmaid")
@PrefixGameTestTemplate(false)
public final class StarterDeliveryGameTests {
    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void guideGrantedOnlyOnFirstLogin(GameTestHelper helper) {
        var player = GameTestSupport.mockPlayer(helper);
        try {
            var guide = ModItems.DRAGON_MAID_GUIDE.get();
            var welcome = player.server.getAdvancements().get(DragonAdvancements.WELCOME);
            helper.assertTrue(welcome != null, "missing welcome advancement");
            // A mock login can already have been dispatched by the game test server.
            player.getAdvancements().revoke(welcome, "completed");
            player.getInventory().clearContent();
            DragonAdvancements.login(new PlayerLoggedInEvent(player));
            helper.assertTrue(player.getInventory().countItem(guide) == 1, "missing first login guide");
            helper.assertTrue(player.getAdvancements().getOrStartProgress(welcome).isDone(), "welcome not awarded");
            player.getInventory().clearContent();
            DragonAdvancements.login(new PlayerLoggedInEvent(player));
            helper.assertTrue(player.getInventory().countItem(guide) == 0, "guide duplicated on later login");
            helper.succeed();
        } finally {
            GameTestSupport.releasePlayer(helper, player);
        }
    }

    @GameTest(template = GameTestSupport.TEMPLATE)
    public static void starterHornReleasesOnceForOwner(GameTestHelper helper) {
        var owner = GameTestSupport.mockPlayer(helper);
        var stranger = GameTestSupport.mockPlayer(helper);
        DragonBaseEntity restored = null;
        try {
            var settings = new StarterSettings();
            settings.enabled = true;
            settings.horn = true;
            var data = new StarterWorldData(settings, owner.getUUID());
            var horn = IafItems.DRAGON_HORN.get();
            data.deliverIfEligible(stranger);
            helper.assertTrue(stranger.getInventory().countItem(horn) == 0, "companion went to wrong player");
            data.deliverIfEligible(owner);
            helper.assertTrue(owner.getInventory().countItem(horn) == 1, "owner missing horn");
            var inventory = owner.getInventory();
            inventory.selected = inventory.findSlotMatchingItem(inventory.items.stream()
                .filter(stack -> stack.is(horn)).findFirst().orElseThrow());
            var held = owner.getMainHandItem();
            var tag = StackNbt.getTag(held);
            var id = tag.getCompound("EntityTag").getUUID("UUID");
            helper.assertTrue(id.equals(tag.getCompound("DragonMaidRecall").getUUID("Dragon")), "receipt missing");
            var pos = helper.absolutePos(GameTestSupport.CENTRE.below());
            helper.setBlock(GameTestSupport.CENTRE.below(), Blocks.STONE);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.above()), Direction.UP, pos, false);
            var result = horn.useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND, hit));
            restored = (DragonBaseEntity) helper.getLevel().getEntity(id);
            helper.assertTrue(result.consumesAction() && restored != null && restored.isOwnedBy(owner),
                "starter failed to leave horn");
            helper.assertTrue(DragonForms.isHumanoid(restored), "starter lost form");
            helper.assertTrue(!StackNbt.getTag(held).contains("EntityTag"), "horn still contains released dragon");
            data.deliverIfEligible(owner);
            helper.assertTrue(inventory.countItem(horn) == 1, "second login duplicated the gift");
            helper.succeed();
        } finally {
            GameTestSupport.discard(restored);
            GameTestSupport.releasePlayer(helper, stranger);
            GameTestSupport.releasePlayer(helper, owner);
        }
    }
}
