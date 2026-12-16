package net.cubeonclient.hud.performance;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class ExperimentalMixinPlugin implements IMixinConfigPlugin {
   private static final List<String> EXTRA = List.of(
      "guiTraversal",
      "villagerTextures",
      "featureLists",
      "bufferGrowth",
      "listenerUpdates",
      "mapColors",
      "rendererLookup",
      "asciiBidi",
      "gpuSlices",
      "textureBindings",
      "projectionUploads",
      "emptyPhases",
      "frameOffsets",
      "textBounds",
      "guiBaking"
   );
   private static final List<String> LOBBY = List.of("nameComponents", "entityStates", "blockEntityChecks");
   private static final List<String> PREVIOUS = List.of("textBaking", "nameWidths", "cullBounds", "modelReset", "frustumBoolean", "particleBatch");
   private static final List<String> EXTENDED = List.of("particleLightRead", "particleAir", "particleOverlap", "vulkanBindings", "guiTextRuns");
   private static final List<String> VULKAN = List.of(
      "vulkanMapping", "vulkanSemaphore", "vulkanTexelViews", "vulkanPipelineCache", "vulkanPassState", "vulkanCleanup", "vulkanLazyTransfers"
   );

   private static boolean pinnedParticleCore() {
      return FabricLoader.getInstance()
         .getModContainer("particle_core")
         .map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.3.3+fix1+26.2"))
         .orElse(false);
   }

   private static boolean overlapEnabled() {
      FabricLoader loader = FabricLoader.getInstance();
      return Boolean.getBoolean("cubeonclient.experimental.particleOverlap")
         && pinnedParticleCore()
         && ExperimentalParticleCoreCompatibility.mixinEnabled("ParticleEngineAsyncMixin")
         && !loader.isModLoaded("lambdynlights")
         && !loader.isModLoaded("asyncparticles")
         && !loader.isModLoaded("eg_particle_interactions")
         && !loader.isModLoaded("particular")
         && !loader.isModLoaded("ripple")
         && !loader.isModLoaded("smart_particles");
   }

   public void onLoad(String mixinPackage) {
      String preset = System.getProperty("cubeonclient.experimental.lobbyPreset", "all");
      if (!List.of("custom", "baseline", "previous", "extended", "new", "vulkan", "lobby", "extra", "all").contains(preset)) {
         throw new IllegalArgumentException("Unknown FastPulse lobbyPreset: " + preset);
      }

      if (!preset.equals("custom")) {
         for (String flag : EXTRA) {
            System.setProperty("cubeonclient.experimental." + flag, Boolean.toString(preset.equals("extra") || preset.equals("all")));
         }

         for (String flag : LOBBY) {
            System.setProperty("cubeonclient.experimental." + flag, Boolean.toString(preset.equals("lobby") || preset.equals("all")));
         }

         for (String flag : PREVIOUS) {
            System.setProperty(
               "cubeonclient.experimental." + flag, Boolean.toString(preset.equals("previous") || preset.equals("extended") || preset.equals("all"))
            );
         }

         for (String flag : EXTENDED) {
            System.setProperty(
               "cubeonclient.experimental." + flag,
               Boolean.toString(
                  preset.equals("extended") || preset.equals("new") || preset.equals("all") || preset.equals("vulkan") && flag.equals("vulkanBindings")
               )
            );
         }

         for (String flag : VULKAN) {
            System.setProperty("cubeonclient.experimental." + flag, Boolean.toString(preset.equals("vulkan") || preset.equals("all")));
         }

         for (String flag : List.of("worldTextRuns", "particlePoint", "poseBatch", "keepDefaultOrder")) {
            System.setProperty("cubeonclient.experimental." + flag, "false");
         }
      }

      LoggerFactory.getLogger("cubeonclient/experimental")
         .info("26.3 lobby preset={}, particleOverlapEligible={} (experimental; awaiting Adrian runtime acceptance)", preset, overlapEnabled());
      if (Boolean.getBoolean("cubeonclient.experimental.textBaking")) {
         LoggerFactory.getLogger("cubeonclient/experimental")
            .info("World bitmap merging remains disabled; fog-safe geometry requires explicit worldTextGeometry opt-in");
      }
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.endsWith(".PlayerTabPingMixin")) {
         FabricLoader loader = FabricLoader.getInstance();
         return !loader.isModLoaded("pingview") && !loader.isModLoaded("pingdisplay");
      }

      if (mixinClassName.contains("ExperimentalExtra")) {
         String flag = switch (mixinClassName.substring(mixinClassName.lastIndexOf(46) + 1)) {
            case "ExperimentalExtraGuiIntersectionMixin" -> "guiTraversal";
            case "ExperimentalExtraVillagerTexturesMixin" -> "villagerTextures";
            case "ExperimentalExtraFeaturesMixin" -> "featureLists";
            case "ExperimentalExtraBufferGrowthMixin" -> "bufferGrowth";
            case "ExperimentalExtraListenerMixin" -> "listenerUpdates";
            case "ExperimentalExtraMapColorsMixin" -> "mapColors";
            case "ExperimentalExtraEntityLookupMixin", "ExperimentalExtraBlockLookupMixin" -> "rendererLookup";
            case "ExperimentalExtraAsciiBidiMixin" -> "asciiBidi";
            case "ExperimentalExtraSliceMixin", "ExperimentalExtraSliceOwnerMixin" -> "gpuSlices";
            case "ExperimentalExtraTextureBindingMixin" -> "textureBindings";
            case "ExperimentalExtraProjectionMixin" -> "projectionUploads";
            case "ExperimentalExtraEmptyPhaseMixin" -> "emptyPhases";
            case "ExperimentalExtraFrameOffsetMixin" -> "frameOffsets";
            default -> throw new IllegalStateException("Unregistered extra mixin: " + mixinClassName);
         };
         return Boolean.getBoolean("cubeonclient.experimental." + flag)
            && !FabricLoader.getInstance().isModLoaded("polydium")
            && (!flag.equals("mapColors") || !FabricLoader.getInstance().isModLoaded("polytone"))
            && (
               !flag.equals("asciiBidi")
                  || !FabricLoader.getInstance().isModLoaded("modernui")
                     && !FabricLoader.getInstance().isModLoaded("caxton")
                     && !FabricLoader.getInstance().isModLoaded("tekst")
            )
            && (
               !List.of("gpuSlices", "textureBindings", "projectionUploads").contains(flag)
                  || !FabricLoader.getInstance().isModLoaded("iris") && !FabricLoader.getInstance().isModLoaded("vulkanmod")
            );
      } else {
         if (mixinClassName.contains("ExperimentalNameComponents")) {
            return Boolean.getBoolean("cubeonclient.experimental.nameComponents");
         }

         if (mixinClassName.contains("ExperimentalEntityStates")) {
            FabricLoader loader = FabricLoader.getInstance();
            return Boolean.getBoolean("cubeonclient.experimental.entityStates")
               && !loader.isModLoaded("polydium")
               && !loader.isModLoaded("entity_texture_features")
               && !loader.isModLoaded("entity_model_features")
               && !loader.isModLoaded("iris")
               && !loader.isModLoaded("immersive_portals");
         }

         if (mixinClassName.contains("ExperimentalBlockEntity")) {
            if (!Boolean.getBoolean("cubeonclient.experimental.blockEntityChecks")) {
               return false;
            } else {
               return mixinClassName.endsWith("ExperimentalBlockEntityDistanceMixin")
                  ? true
                  : FabricLoader.getInstance()
                        .getModContainer("entityculling")
                        .map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.12.2"))
                        .orElse(false)
                     && !FabricLoader.getInstance().isModLoaded("polydium");
            }
         } else if (mixinClassName.contains("ExperimentalVulkan")) {
            FabricLoader loader = FabricLoader.getInstance();
            if (!loader.isModLoaded("iris") && !loader.isModLoaded("vulkanmod") && !loader.isModLoaded("polydium")) {
               String flag = switch (mixinClassName.substring(mixinClassName.lastIndexOf(46) + 1)) {
                  case "ExperimentalVulkanMappingMixin", "ExperimentalVulkanUnmapMixin" -> "vulkanMapping";
                  case "ExperimentalVulkanSemaphoreMixin" -> "vulkanSemaphore";
                  case "ExperimentalVulkanViewOwnerMixin", "ExperimentalVulkanTexelViewsMixin" -> "vulkanTexelViews";
                  case "ExperimentalVulkanPipelineOwnerMixin", "ExperimentalVulkanPipelineUseMixin" -> "vulkanPipelineCache";
                  case "ExperimentalVulkanPassStateMixin" -> "vulkanPassState";
                  case "ExperimentalVulkanDestroyMixin" -> "vulkanCleanup";
                  case "ExperimentalVulkanTransferStageAccessor", "ExperimentalVulkanTransferEncoderAccessor", "ExperimentalVulkanTransferOrderMixin", "ExperimentalVulkanLazyTransferMixin" -> "vulkanLazyTransfers";
                  case "ExperimentalVulkanBindingsMixin" -> "vulkanBindings";
                  default -> throw new IllegalStateException("Unregistered experimental Vulkan mixin: " + mixinClassName);
               };
               return Boolean.getBoolean("cubeonclient.experimental." + flag);
            } else {
               return false;
            }
         } else if (mixinClassName.contains("ExperimentalParticleOverlap")) {
            return overlapEnabled();
         } else if (mixinClassName.endsWith("ExperimentalParticleLightReadMixin")) {
            return pinnedParticleCore()
               && Boolean.getBoolean("cubeonclient.experimental.particleLightRead")
               && ExperimentalParticleCoreCompatibility.mixinEnabled("ParticleBrightnessCacheMixin");
         } else if (mixinClassName.endsWith("ExperimentalParticleAirMixin")) {
            return Boolean.getBoolean("cubeonclient.experimental.particleAir");
         } else {
            return !mixinClassName.endsWith("ExperimentalGuiTextRunsMixin")
               ? true
               : Boolean.getBoolean("cubeonclient.experimental.guiTextRuns") || Boolean.getBoolean("cubeonclient.experimental.guiBaking");
         }
      }
   }

   public void acceptTargets(Set<String> mine, Set<String> others) {
   }

   public List<String> getMixins() {
      return null;
   }

   public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
   }

   public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
      if (mixin.endsWith("ExperimentalParticleOverlapMixin")) {
         MethodNode tick = null;

         for (MethodNode method : node.methods) {
            if (method.name.endsWith("asyncParticleTicking") && method.desc.startsWith("(Ljava/util/Map;Ljava/util/function/BiConsumer;")) {
               if (tick != null) {
                  throw new IllegalStateException("FastPulse: ambiguous ParticleCore async tick");
               }

               tick = method;
            }
         }

         if (tick == null) {
            throw new IllegalStateException("FastPulse: expected ParticleCore async tick missing");
         }

         MethodInsnNode join = null;
         MethodInsnNode iterator = null;
         int joins = 0;
         int iterators = 0;

         for (AbstractInsnNode instruction : tick.instructions) {
            if (instruction instanceof MethodInsnNode call) {
               if (call.getOpcode() == 184
                  && call.owner.equals("java/util/concurrent/CompletableFuture")
                  && call.name.equals("allOf")
                  && call.desc.equals("([Ljava/util/concurrent/CompletableFuture;)Ljava/util/concurrent/CompletableFuture;")) {
                  join = call;
                  joins++;
               }

               if (call.getOpcode() == 185 && call.owner.equals("java/util/List") && call.name.equals("iterator") && call.desc.equals("()Ljava/util/Iterator;")
                  )
                {
                  iterator = call;
                  iterators++;
               }
            }
         }

         if (joins == 1 && iterators == 1) {
            String bridge = "net/cubeonclient/hud/performance/ExperimentalParticleOverlap";
            tick.instructions.insertBefore(join, new VarInsnNode(25, 0));
            tick.instructions
               .set(
                  join,
                  new MethodInsnNode(
                     184, bridge, "joinLater", "([Ljava/util/concurrent/CompletableFuture;Ljava/lang/Object;)Ljava/util/concurrent/CompletableFuture;", false
                  )
               );
            tick.instructions.insertBefore(iterator, new VarInsnNode(25, 0));
            tick.instructions.set(iterator, new MethodInsnNode(184, bridge, "finishLater", "(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Iterator;", false));
            tick.maxStack++;
         } else {
            throw new IllegalStateException("FastPulse: unsupported ParticleCore tick bytecode");
         }
      }
   }
}
