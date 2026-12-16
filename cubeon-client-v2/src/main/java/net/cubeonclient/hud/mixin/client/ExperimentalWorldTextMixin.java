package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.cubeonclient.hud.performance.ExperimentalWorldText;
import net.cubeonclient.hud.performance.FastPulsePreparedGeometry;
import net.cubeonclient.hud.performance.FastPulseTextBaking;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TextFeatureRenderer.class)
public class ExperimentalWorldTextMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.worldTextRuns");

   @WrapOperation(
      method = "renderText",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font$PreparedText;visit(Lnet/minecraft/client/gui/Font$GlyphVisitor;)V"),
      require = 3
   )
   private static void cubeonclient$worldRuns(PreparedText text, GlyphVisitor visitor, Operation<Void> original) {
      if ((cubeonclient$enabled || FastPulseTextBaking.ENABLED)
         && RenderSystem.isOnRenderThread()
         && text instanceof FastPulsePreparedGeometry.WorldPrepared prepared) {
         if (ExperimentalWorldText.DIAGNOSTICS) {
            ExperimentalWorldText.visits++;
         }

         if (FastPulseTextBaking.ENABLED) {
            if (visitor instanceof FastPulseWorldTextModeAccessor mode && mode.cubeonclient$displayMode() != DisplayMode.SEE_THROUGH) {
               prepared.visitBaked(visitor);
            } else {
               original.call(new Object[]{text, visitor});
            }
         } else {
            prepared.visitWorld(visitor);
         }
      } else {
         original.call(new Object[]{text, visitor});
      }
   }
}
