package com.example.dragonmaid.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.recall.RecallConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class GlobalBalanceConfig {
   private static final GlobalBalanceConfig.Scope GAMEPLAY_SCOPE = mirror(DragonMaidConfig.SPEC);
   private static final GlobalBalanceConfig.Scope RECALL_SCOPE = mirror(RecallConfig.SPEC);
   public static final ForgeConfigSpec GAMEPLAY = GAMEPLAY_SCOPE.global();
   public static final ForgeConfigSpec RECALL = RECALL_SCOPE == null ? null : RECALL_SCOPE.global();
   public static final ForgeConfigSpec WORLD_GAMEPLAY = GAMEPLAY_SCOPE.world();
   public static final ForgeConfigSpec WORLD_RECALL = RECALL_SCOPE == null ? null : RECALL_SCOPE.world();

   private GlobalBalanceConfig() {
   }

   public static void register() {
      ModLoadingContext context = ModLoadingContext.get();
      context.registerConfig(Type.COMMON, GAMEPLAY, "dragonmaid-common.toml");
      context.registerConfig(Type.SERVER, WORLD_GAMEPLAY, "dragonmaid-world-server.toml");
      if (RECALL_SCOPE != null) {
         context.registerConfig(Type.COMMON, RECALL, "dragonmaid-recall-common.toml");
         context.registerConfig(Type.SERVER, WORLD_RECALL, "dragonmaid-recall-world-server.toml");
      }

   }

   public static boolean transport(ModConfig config) {
      return "dragonmaid".equals(config.getModId()) && config.getType() == Type.SERVER && !worldOverride(config);
   }

   public static boolean worldOverride(ModConfig config) {
      return worldScope(config) != null;
   }

   public static boolean internalEntry(Object key) {
      return key == GAMEPLAY_SCOPE.initialized() || RECALL_SCOPE != null && key == RECALL_SCOPE.initialized();
   }

   private static GlobalBalanceConfig.Scope worldScope(ModConfig config) {
      if (config.getSpec() == WORLD_GAMEPLAY) {
         return GAMEPLAY_SCOPE;
      } else {
         return RECALL_SCOPE != null && config.getSpec() == WORLD_RECALL ? RECALL_SCOPE : null;
      }
   }

   private static GlobalBalanceConfig.Scope mirror(ForgeConfigSpec session) {
      ForgeConfigSpec.Builder global = new ForgeConfigSpec.Builder();
      ForgeConfigSpec.Builder world = new ForgeConfigSpec.Builder();
      ForgeConfigSpec.BooleanValue enabled = world.comment("Use the settings in this file for this local world, including when sharing it over LAN.").translation("config.dragonmaid.useWorldSettings").worldRestart().define("useWorldSettings", false);
      ForgeConfigSpec.BooleanValue initialized = world.comment("Tracks the initial copy of global values. Managed by Dragon Maid.").define("initialized", false);
      ArrayList<GlobalBalanceConfig.Binding> bindings = new ArrayList();
      copyDefinitions(global, world, session, session.getValues(), List.of(), bindings);
      return new GlobalBalanceConfig.Scope(global.build(), world.build(), enabled, initialized, List.copyOf(bindings));
   }

   private static void copyDefinitions(ForgeConfigSpec.Builder global, ForgeConfigSpec.Builder world, ForgeConfigSpec session, UnmodifiableConfig values, List<String> parent, List<GlobalBalanceConfig.Binding> bindings) {
      values.valueMap().forEach((key, value) -> {
         ArrayList<String> path = new ArrayList(parent);
         path.add(key);
         if (value instanceof UnmodifiableConfig children) {
            copyDefinitions(global, world, session, children, path, bindings);
         } else if (value instanceof ForgeConfigSpec.ConfigValue<?> field) {
            ForgeConfigSpec.ValueSpec definition = (ForgeConfigSpec.ValueSpec)session.getSpec().get(path);
            ForgeConfigSpec.ConfigValue<?> worldField = ((String)path.get(0)).equals("starterCompanion") ? null : define(world, path, definition);
            bindings.add(new GlobalBalanceConfig.Binding(define(global, path, definition), worldField, field));
         }

      });
   }

   private static ForgeConfigSpec.ConfigValue<?> define(ForgeConfigSpec.Builder builder, List<String> path, ForgeConfigSpec.ValueSpec definition) {
      Object var4 = definition.getDefault();
      if (var4 instanceof Enum choice) {
         return builder.comment(definition.getComment()).translation(definition.getTranslationKey()).worldRestart().defineEnum(path, choice);
      } else {
         return builder.define(path, definition, definition::getDefault);
      }
   }

   public static void initializeWorld(ModConfig config) {
      GlobalBalanceConfig.Scope scope = worldScope(config);
      if (scope != null && config.getConfigData() instanceof CommentedFileConfig && scope.global().isLoaded() && !scope.initialized().get()) {
         if (!scope.enabled().get()) {
            for(GlobalBalanceConfig.Binding binding : scope.bindings()) {
               if (binding.world() != null) {
                  copy(binding.global(), binding.world());
               }
            }
         }

         scope.initialized().set(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void starting(ServerAboutToStartEvent event) {
      applyForNextSession(!event.getServer().isDedicatedServer());
   }

   public static void applyForNextSession() {
      applyForNextSession(false);
   }

   private static void applyForNextSession(boolean local) {
      apply(GAMEPLAY_SCOPE, local);
      if (RECALL_SCOPE != null) {
         apply(RECALL_SCOPE, local);
      }

      CompanionBalanceConfig.capture();
   }

   private static void apply(GlobalBalanceConfig.Scope scope, boolean local) {
      boolean override = local && scope.enabled().get();

      for(GlobalBalanceConfig.Binding binding : scope.bindings()) {
         copy(override && binding.world() != null ? binding.world() : binding.global(), binding.session());
      }

   }

   private static void copy(ForgeConfigSpec.ConfigValue<?> source, ForgeConfigSpec.ConfigValue target) {
      target.set(source.get());
   }

   private static record Binding(ForgeConfigSpec.ConfigValue<?> global, ForgeConfigSpec.ConfigValue<?> world, ForgeConfigSpec.ConfigValue<?> session) {
   }

   private static record Scope(ForgeConfigSpec global, ForgeConfigSpec world, ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.BooleanValue initialized, List<GlobalBalanceConfig.Binding> bindings) {
   }

   @EventBusSubscriber(
      modid = "dragonmaid",
      bus = Bus.MOD
   )
   public static final class WorldConfigLoading {
      public WorldConfigLoading() {
      }

      @SubscribeEvent
      public static void loading(ModConfigEvent.Loading event) {
         GlobalBalanceConfig.initializeWorld(event.getConfig());
      }
   }
}
