package com.example.dragonmaid.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;

public final class DragonsteelBladeItem extends ElementalBladeItem {
   private volatile DragonsteelBladeItem.DamageModifiers cachedModifiers;

   DragonsteelBladeItem(boolean longsword, SwordItem originalSword) {
      super(originalSword.getTier(), longsword, longsword ? 0.8F : 0.0F, () -> originalSword);
   }

   private double configuredDamage() {
      // CE sets the attack modifier on each elemental sword.
      return ((SwordItem)this.originalSword()).getDamage() - (this.isLongsword() ? 0.0 : 2.0);
   }

   public float getDamage() {
      return (float)this.configuredDamage();
   }

   public int getMaxDamage(ItemStack stack) {
      return this.originalSword().getMaxDamage(stack);
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> defaults = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return defaults;
      } else {
         double damage = this.configuredDamage();
         DragonsteelBladeItem.DamageModifiers cached = this.cachedModifiers;
         if (cached == null || cached.damage() != damage) {
            ImmutableMultimap<Attribute, AttributeModifier> values = ImmutableMultimap.<Attribute, AttributeModifier>builder()
               .put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", damage, Operation.ADDITION))
               .putAll(Attributes.ATTACK_SPEED, defaults.get(Attributes.ATTACK_SPEED))
               .build();
            cached = new DragonsteelBladeItem.DamageModifiers(damage, values);
            this.cachedModifiers = cached;
         }

         return cached.values();
      }
   }

   private static record DamageModifiers(double damage, Multimap<Attribute, AttributeModifier> values) {
   }
}
