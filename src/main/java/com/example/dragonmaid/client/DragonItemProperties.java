package com.example.dragonmaid.client;

import com.example.dragonmaid.accessory.BoneSealBonuses;
import com.example.dragonmaid.accessory.LivingSealImprint;
import com.iafenvoy.iceandfire.item.DragonHornItem;
import com.iafenvoy.iceandfire.item.SummoningCrystalItem;
import com.mojang.serialization.MapCodec;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

@EventBusSubscriber(modid = "dragonmaid", value = Dist.CLIENT)
public enum DragonItemProperties implements RangeSelectItemModelProperty {
    HORN("iceorfire", stack -> DragonHornItem.getDragonType(stack) / 4.0),
    GEM("has_dragon", stack -> SummoningCrystalItem.hasDragon(stack) ? 1.0 : 0.0),
    BONE_SEAL("bone_seal_stage", stack -> (BoneSealBonuses.appearanceStage(stack) - 1) / 2.0),
    LIVING_SEAL("seal_stage", stack -> (LivingSealImprint.appearanceStage(stack) - 1) / 2.0);

    private final Identifier id;
    private final ToDoubleFunction<ItemStack> property;
    private final MapCodec<DragonItemProperties> codec = MapCodec.unit(() -> this);

    DragonItemProperties(String name, ToDoubleFunction<ItemStack> property) {
        this.id = Identifier.fromNamespaceAndPath("dragonmaid", name);
        this.property = property;
    }

    @Override
    public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        return (float) property.applyAsDouble(stack);
    }

    @Override
    public MapCodec<DragonItemProperties> type() {
        return codec;
    }

    @SubscribeEvent
    public static void register(RegisterRangeSelectItemModelPropertyEvent event) {
        for (var property : values()) {
            event.register(property.id, property.codec);
        }
    }
}
