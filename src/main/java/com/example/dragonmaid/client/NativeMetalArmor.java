package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.render.model.armor.ModelCopperArmor;
import com.iafenvoy.iceandfire.render.model.armor.ModelSilverArmor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;

enum NativeMetalArmor {
   SILVER("silver"),
   COPPER("copper");

   private final ResourceLocation outerTexture;
   private final ResourceLocation innerTexture;

   private NativeMetalArmor(String material) {
      this.outerTexture = new ResourceLocation("iceandfire", "textures/models/armor/armor_" + material + "_metal_layer_1.png");
      this.innerTexture = new ResourceLocation("iceandfire", "textures/models/armor/armor_" + material + "_metal_layer_2.png");
   }

   static NativeMetalArmor of(ItemStack stack) {
      Item var2 = stack.getItem();
      if (var2 instanceof ItemDragonArmor) {
         ItemDragonArmor armor = (ItemDragonArmor)var2;
         if (armor.type == DragonArmorMaterial.SILVER) {
            return SILVER;
         } else if (armor.type == DragonArmorMaterial.COPPER) {
            return COPPER;
         }

         return null;
      } else {
         return null;
      }
   }

   ResourceLocation texture(int slot) {
      return slot == 4 ? this.innerTexture : this.outerTexture;
   }

   ResourceLocation texture(int slot, String bone) {
      return slot == 4 && LegArmorMesh.textureLayer(bone) == 1 ? this.outerTexture : this.texture(slot);
   }

   HumanoidModel<EntityDragonBase> model(boolean inner) {
      CubeDeformation deformation = new CubeDeformation(inner ? 0.38F : 0.45F);
      MeshDefinition mesh = this == SILVER ? ModelSilverArmor.createMesh(deformation, 0.0F) : ModelCopperArmor.createMesh(deformation, 0.0F);
      return new HumanoidModel(LayerDefinition.create(mesh, 64, 64).bakeRoot());
   }
}
