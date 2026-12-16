package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulsePreparedGeometry;
import net.cubeonclient.hud.performance.FastPulseTextBaking;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.joml.Matrix3x2fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiRenderer.class)
public abstract class ExperimentalGuiTextRunsMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.guiTextRuns")
      && !FabricLoader.getInstance().isModLoaded("tekst")
      && !FabricLoader.getInstance().isModLoaded("iris");

   @WrapOperation(
      method = "lambda$prepareText$0",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font$PreparedText;visit(Lnet/minecraft/client/gui/Font$GlyphVisitor;)V")
   )
   private void cubeonclient$groupGuiText(PreparedText text, GlyphVisitor visitor, Operation<Void> original, @Local(argsOnly = true) GuiTextRenderState state) {
      Matrix3x2fc pose = state.pose;
      if (!FastPulseTextBaking.GUI_ENABLED
         || !RenderSystem.isOnRenderThread()
         || pose.m00() != 1.0F
         || pose.m11() != 1.0F
         || pose.m01() != 0.0F
         || pose.m10() != 0.0F
         || !Float.isFinite(pose.m20())
         || !Float.isFinite(pose.m21())
         || pose.m20() != Math.rint(pose.m20())
         || !(pose.m21() == Math.rint(pose.m21()) && text instanceof FastPulsePreparedGeometry.WorldPrepared baked)
         || !baked.visitGuiBaked(visitor)) {
         if (cubeonclient$enabled && RenderSystem.isOnRenderThread() && text instanceof FastPulsePreparedGeometry.WorldPrepared prepared) {
            prepared.visitWorld(visitor);
         } else {
            original.call(new Object[]{text, visitor});
         }
      }
   }
}
