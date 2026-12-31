package com.example.dragonmaid.item;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import vazkii.patchouli.api.PatchouliAPI;

public final class DragonMaidGuideItem extends Item {
    public static final Identifier BOOK_ID = Identifier.fromNamespaceAndPath("dragonmaid", "dragon_maid_guide");

    public DragonMaidGuideItem(Properties properties) {
        super(properties);
    }

    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverplayer) {
            PatchouliAPI.get().openBookGUI(serverplayer, BOOK_ID);
        }

        return InteractionResult.SUCCESS;
    }
}
