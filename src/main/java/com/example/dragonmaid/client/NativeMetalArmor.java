package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import com.iafenvoy.iceandfire.item.DragonArmorItem;
import com.iafenvoy.iceandfire.render.model.armor.SilverArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * IAF CE 2.0 port.
 *
 * <p>The old armor models were NOT deleted - they moved packages and lost the
 * "Model" prefix:</p>
 * <pre>
 *   com.github.alexthe666.iceandfire.client.model.armor.ModelCopperArmor
 *     -> com.iafenvoy.iceandfire.render.model.armor.CopperArmorModel
 *   ...ModelSilverArmor -> ...SilverArmorModel
 * </pre>
 * <p>{@code createMesh(CubeDeformation, float)} keeps the exact same signature, so this is
 * an import/class-name swap only. (Verified with javap against iceandfire-2.0.jar.)</p>
 *
 * <p>Second change: {@code DragonArmorItem#type} is now a
 * {@link DragonArmorMaterial} record instead of an enum, so the old
 * {@code switch} became identity comparisons.</p>
 */
enum NativeMetalArmor {
    SILVER("silver"),
    COPPER("copper");

    private final Identifier outerTexture;
    private final Identifier innerTexture;

    private NativeMetalArmor(String material) {
        // Copper uses the vanilla 64x32 sheet. CE keeps its own 64x64 silver UVs.
        String namespace = material.equals("silver") ? "iceandfire" : "minecraft";
        this.outerTexture = Identifier.fromNamespaceAndPath(namespace, "textures/entity/equipment/humanoid/" + material + ".png");
        this.innerTexture = Identifier.fromNamespaceAndPath(namespace, "textures/entity/equipment/humanoid_leggings/" + material + ".png");
    }

    static NativeMetalArmor of(ItemStack stack) {
        if (stack.getItem() instanceof DragonArmorItem item) {
            if (item.type == DragonArmorMaterial.SILVER) {
                return SILVER;
            }
            if (item.type == DragonArmorMaterial.COPPER) {
                return COPPER;
            }
        }
        return null;
    }

    Identifier texture(int slot) {
        return slot == 4 ? this.innerTexture : this.outerTexture;
    }

    Identifier texture(int slot, String bone) {
        return slot == 4 && LegArmorMesh.textureLayer(bone) == 1 ? this.outerTexture : this.texture(slot);
    }

    HumanoidModel<net.minecraft.client.renderer.entity.state.HumanoidRenderState> model(boolean inner) {
        CubeDeformation cubedeformation = new CubeDeformation(inner ? 0.38F : 0.45F);
        MeshDefinition meshdefinition = this == SILVER
            ? SilverArmorModel.createMesh(cubedeformation, 0.0F)
            : HumanoidModel.createMesh(cubedeformation, 0.0F);
        return new HumanoidModel(LayerDefinition.create(meshdefinition, 64, this == SILVER ? 64 : 32).bakeRoot());
    }
}
