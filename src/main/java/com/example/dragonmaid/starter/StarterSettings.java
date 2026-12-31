package com.example.dragonmaid.starter;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryInventory;
import com.example.dragonmaid.appearance.Appearance;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.DragonState;
import com.example.dragonmaid.data.GrowthRules;
import com.example.dragonmaid.item.DragonAccessoryItem;
import com.example.dragonmaid.item.OldWorldEnderSealItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class StarterSettings {
   public static final int RANDOM = -1;
   public static final int SPECIES_COUNT = 3;
   public static final int COLOR_COUNT = 4;
   public boolean enabled;
   public boolean horn;
   public boolean male;
   public StarterSettings.Form form = StarterSettings.Form.HUMANOID;
   public int days = 75;
   public int knowledge = 1;
   public int species = 1;
   public int color;
   public String name = "";
   public Appearance appearance = Appearance.DEFAULT;
   public final List<ItemStack> accessories = new ArrayList(Collections.nCopies(5, ItemStack.EMPTY));

   public StarterSettings() {
   }

   public static int stage(int days) {
      return GrowthRules.stage(days);
   }

   public boolean canBeHuman() {
      return GrowthRules.canStartHumanoid(this.days, this.knowledge);
   }

   public boolean isEgg() {
      return this.form == StarterSettings.Form.EGG;
   }

   public int slots() {
      return this.isEgg() ? 0 : DragonAccessories.unlockedSlots(stage(this.days), this.knowledge);
   }

   public static boolean isStarterAccessory(Item item) {
      return item instanceof DragonAccessoryItem && !(item instanceof OldWorldEnderSealItem);
   }

   public void normalize(StarterConfig.Limits limits) {
      this.days = limits.days(this.days);
      this.knowledge = limits.knowledge(this.knowledge);
      if (this.species != -1) {
         this.species = Math.floorMod(this.species, 3);
      }

      if (this.color != -1) {
         this.color = Math.floorMod(this.color, 4);
      }

      if (this.form == StarterSettings.Form.HUMANOID && !this.canBeHuman()) {
         this.form = StarterSettings.Form.DRAGON;
      }

      this.name = this.name == null ? "" : this.name.strip();
      if (this.name.length() > 48) {
         this.name = this.name.substring(0, 48);
      }

      int unlocked = DragonAccessories.unlockedSlots(stage(this.days), this.knowledge);

      for(int i = unlocked; i < this.accessories.size(); ++i) {
         this.accessories.set(i, ItemStack.EMPTY);
      }

   }

   void resolveRandomAppearance(UUID companionId) {
      if (this.species == -1 || this.color == -1) {
         RandomSource random = RandomSource.create(companionId.getMostSignificantBits() ^ companionId.getLeastSignificantBits());
         if (this.species == -1) {
            this.species = random.nextInt(3);
         }

         if (this.color == -1) {
            this.color = random.nextInt(4);
         }

      }
   }

   public StarterSettings copy() {
      return load(this.save());
   }

   public CompoundTag save() {
      CompoundTag n = new CompoundTag();
      n.putBoolean("Enabled", this.enabled);
      n.putBoolean("Horn", this.horn);
      n.putBoolean("Male", this.male);
      n.putString("Form", this.form.key());
      n.putInt("Days", this.days);
      n.putInt("Knowledge", this.knowledge);
      n.putInt("Species", this.species);
      n.putInt("Color", this.color);
      n.putString("Name", this.name);
      this.appearance.save(n);
      ListTag list = new ListTag();

      for(int i = 0; i < this.accessories.size(); ++i) {
         if (!((ItemStack)this.accessories.get(i)).isEmpty()) {
            CompoundTag item = ((ItemStack)this.accessories.get(i)).save(new CompoundTag());
            item.putInt("Slot", i);
            list.add(item);
         }
      }

      n.put("Accessories", list);
      return n;
   }

   public static StarterSettings load(CompoundTag n) {
      StarterSettings s = new StarterSettings();
      s.enabled = n.getBoolean("Enabled");
      s.horn = n.getBoolean("Horn");
      s.male = n.getBoolean("Male");
      s.appearance = Appearance.load(n);
      StarterSettings.Form var10001;
      switch (n.getString("Form")) {
         case "human":
            var10001 = StarterSettings.Form.HUMANOID;
            break;
         case "egg":
            var10001 = StarterSettings.Form.EGG;
            break;
         case "dragon":
            var10001 = StarterSettings.Form.DRAGON;
            break;
         default:
            var10001 = n.getBoolean("Humanoid") ? StarterSettings.Form.HUMANOID : StarterSettings.Form.DRAGON;
      }

      s.form = var10001;
      s.days = n.getInt("Days");
      s.knowledge = n.getInt("Knowledge");
      s.species = n.getInt("Species");
      s.color = n.getInt("Color");
      s.name = n.getString("Name");

      for(Tag tag : n.getList("Accessories", 10)) {
         CompoundTag item = (CompoundTag)tag;
         int slot = item.getInt("Slot");
         if (slot >= 0 && slot < s.accessories.size()) {
            s.accessories.set(slot, ItemStack.of(item));
         }
      }

      return s;
   }

   public ItemStack createEgg() {
      Item var10002;
      switch (this.species * 4 + this.color) {
         case 0:
            var10002 = (Item)IafItems.DRAGONEGG_RED.get();
            break;
         case 1:
            var10002 = (Item)IafItems.DRAGONEGG_GREEN.get();
            break;
         case 2:
            var10002 = (Item)IafItems.DRAGONEGG_BRONZE.get();
            break;
         case 3:
            var10002 = (Item)IafItems.DRAGONEGG_GRAY.get();
            break;
         case 4:
            var10002 = (Item)IafItems.DRAGONEGG_BLUE.get();
            break;
         case 5:
            var10002 = (Item)IafItems.DRAGONEGG_WHITE.get();
            break;
         case 6:
            var10002 = (Item)IafItems.DRAGONEGG_SAPPHIRE.get();
            break;
         case 7:
            var10002 = (Item)IafItems.DRAGONEGG_SILVER.get();
            break;
         case 8:
            var10002 = (Item)IafItems.DRAGONEGG_ELECTRIC.get();
            break;
         case 9:
            var10002 = (Item)IafItems.DRAGONEGG_AMETHYST.get();
            break;
         case 10:
            var10002 = (Item)IafItems.DRAGONEGG_COPPER.get();
            break;
         case 11:
            var10002 = (Item)IafItems.DRAGONEGG_BLACK.get();
            break;
         default:
            throw new IllegalStateException("Invalid starting dragon egg variant");
      }

      return new ItemStack(var10002);
   }

   public EntityDragonBase create(Level level, UUID owner) {
      if (this.isEgg()) {
         throw new IllegalStateException("A starting dragon egg must be delivered as an item");
      } else {
         Object var10000;
         switch (this.species) {
            case 0:
               var10000 = (EntityFireDragon)((EntityType)IafEntities.FIRE_DRAGON.get()).create(level);
               break;
            case 1:
               var10000 = (EntityIceDragon)((EntityType)IafEntities.ICE_DRAGON.get()).create(level);
               break;
            default:
               var10000 = (EntityLightningDragon)((EntityType)IafEntities.LIGHTNING_DRAGON.get()).create(level);
         }

         EntityDragonBase d = (EntityDragonBase)var10000;
         if (d == null) {
            throw new IllegalStateException("Starting dragon type unavailable");
         } else {
            d.setTame(true);
            d.setOwnerUUID(owner);
            d.setCustomName(this.name.isBlank() ? Component.translatable("starter.dragonmaid.default_name") : Component.literal(this.name));
            d.setGender(this.male);
            d.setVariant(d.getVariantName(this.color));
            d.setAgeInDays(this.days);
            d.growDragon(0);
            d.setHunger(100);
            Appearance.set(d, this.appearance.mergeWings(Appearance.key(d)));
            DragonState state = DragonForms.state(d);
            short var10001;
            switch (this.knowledge) {
               case 1:
                  var10001 = 300;
                  break;
               case 2:
                  var10001 = 1000;
                  break;
               case 3:
                  var10001 = 2500;
                  break;
               default:
                  var10001 = 0;
            }

            state.dragonmaid$setKnowledge(var10001);
            state.dragonmaid$setKnowledgeLevel(this.knowledge);
            state.dragonmaid$setHumanoid(this.form == StarterSettings.Form.HUMANOID && this.canBeHuman());
            d.setCommand(2);
            d.setOrderedToSit(false);
            d.setInSittingPose(false);
            DragonAccessoryInventory inventory = state.dragonmaid$getAccessories();

            for(int i = 0; i < this.accessories.size(); ++i) {
               ItemStack item = (ItemStack)this.accessories.get(i);
               boolean valid = i < this.slots() && isStarterAccessory(item.getItem()) && DragonAccessories.accepts(item, d, i);
               if (valid) {
                  ItemStack one = item.copy();
                  one.setCount(1);
                  inventory.setItem(i, one);
               } else {
                  this.accessories.set(i, ItemStack.EMPTY);
               }
            }

            DragonAccessories.refresh(d);
            d.setHealth(d.getMaxHealth());
            d.refreshDimensions();
            return d;
         }
      }
   }

   public static enum Form {
      HUMANOID("human"),
      DRAGON("dragon"),
      EGG("egg");

      private final String key;

      private Form(String key) {
         this.key = key;
      }

      public String key() {
         return this.key;
      }
   }
}
