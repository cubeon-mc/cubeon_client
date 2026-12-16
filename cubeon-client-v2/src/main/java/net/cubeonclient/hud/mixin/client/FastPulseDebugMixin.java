package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.cubeonclient.hud.performance.FastPulseDebugLines;
import net.cubeonclient.hud.performance.FastPulseDebugRecording;
import net.cubeonclient.hud.performance.FastPulseSnapshot;
import net.cubeonclient.hud.performance.FastPulseTextWidths;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugEntryChunkRenderStats;
import net.minecraft.client.gui.components.debug.DebugEntryChunkSourceStats;
import net.minecraft.client.gui.components.debug.DebugEntryEntityRenderStats;
import net.minecraft.client.gui.components.debug.DebugEntryMemory;
import net.minecraft.client.gui.components.debug.DebugEntryParticleRenderStats;
import net.minecraft.client.gui.components.debug.DebugEntrySpawnCounts;
import net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
public class FastPulseDebugMixin {
   @Unique
   private static final boolean cubeonclient$debugEnabled = !Boolean.getBoolean("cubeonclient.fastpulse.disableDebugCache");
   @Unique
   private final Map<DebugScreenEntry, FastPulseSnapshot<List<FastPulseDebugLines.Line<Identifier>>>> cubeonclient$debug = new IdentityHashMap<>();

   @WrapOperation(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntry;display(Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/chunk/LevelChunk;)V"
      )
   )
   private void cubeonclient$sampleDiagnostics(
      DebugScreenEntry entry, DebugScreenDisplayer destination, Level level, LevelChunk clientChunk, LevelChunk serverChunk, Operation<Void> original
   ) {
      if (cubeonclient$debugEnabled && cubeonclient$canSample(entry)) {
         FastPulseSnapshot<List<FastPulseDebugLines.Line<Identifier>>> cache = this.cubeonclient$debug.get(entry);
         if (cache == null) {
            if (this.cubeonclient$debug.size() >= 8) {
               this.cubeonclient$debug.clear();
            }

            cache = new FastPulseSnapshot<>(100000000L);
            this.cubeonclient$debug.put(entry, cache);
         }

         long now = System.nanoTime();
         long generation = FastPulseTextWidths.generation();
         List<FastPulseDebugLines.Line<Identifier>> cached = cache.get(level, clientChunk, serverChunk, generation, now);
         if (cached != null) {
            for (FastPulseDebugLines.Line<Identifier> line : cached) {
               switch (line.kind()) {
                  case 0:
                     destination.addPriorityLine(line.text().getFirst());
                     break;
                  case 1:
                     destination.addLine(line.text().getFirst());
                     break;
                  case 2:
                     destination.addToGroup(line.group(), line.text());
                     break;
                  default:
                     throw new IllegalStateException("Unknown debug line");
               }
            }
         } else {
            FastPulseDebugRecording recording = new FastPulseDebugRecording(destination);
            original.call(new Object[]{entry, recording, level, clientChunk, serverChunk});
            cache.put(level, clientChunk, serverChunk, generation, now, recording.snapshot());
         }
      } else {
         original.call(new Object[]{entry, destination, level, clientChunk, serverChunk});
      }
   }

   @Unique
   private static boolean cubeonclient$canSample(DebugScreenEntry entry) {
      Class<?> type = entry.getClass();
      return type == DebugEntryMemory.class
         || type == DebugEntrySystemSpecs.class
         || type == DebugEntryChunkSourceStats.class
         || type == DebugEntryChunkRenderStats.class
         || type == DebugEntryParticleRenderStats.class
         || type == DebugEntryEntityRenderStats.class
         || type == DebugEntrySpawnCounts.class;
   }

   @Inject(method = {"clearChunkCache", "reset"}, at = @At("HEAD"))
   private void cubeonclient$clearDiagnostics(CallbackInfo ci) {
      this.cubeonclient$debug.clear();
   }
}
