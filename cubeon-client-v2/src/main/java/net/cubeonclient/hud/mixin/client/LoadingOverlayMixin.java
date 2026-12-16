package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.IntSupplier;
import net.cubeonclient.hud.boot.LoadingFade;
import net.cubeonclient.hud.input.LoadingProgress;
import net.cubeonclient.hud.layout.LoadingBar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {
   @Shadow
   @Final
   @Mutable
   private static IntSupplier BRAND_BACKGROUND;
   @Shadow
   @Final
   private ReloadInstance reload;
   @Shadow
   private long fadeOutStart;
   @Unique
   private static final Identifier CUBEON_LOGO = Identifier.fromNamespaceAndPath("cubeon-client", "loading-logo");
   @Unique
   private final LoadingProgress cubeonclient$progress = new LoadingProgress();
   @Unique
   private float cubeonclient$shown;
   @Unique
   private boolean cubeonclient$finishing;
   @Unique
   private long cubeonclient$finishStart;
   @Unique
   private float cubeonclient$finishFrom;
   @Unique
   private float cubeonclient$logoFade = 1.0F;

   @Inject(method = "<clinit>", at = @At("TAIL"))
   private static void cubeonclient$black(CallbackInfo ci) {
      BRAND_BACKGROUND = () -> 0xFF0A0D0B;
   }

   @Inject(method = "registerTextures", at = @At("TAIL"))
   private static void cubeonclient$loadLogo(TextureManager textures, CallbackInfo ci) {
      try (InputStream stream = LoadingOverlayMixin.class.getResourceAsStream("/assets/cubeon-client/textures/gui/fx/cubeon-mark.png")) {
         if (stream == null) {
            throw new IOException("Missing Cubeon loading logo");
         }

         textures.register(CUBEON_LOGO, new DynamicTexture(() -> "Cubeon loading logo", NativeImage.read(stream)));
      } catch (IOException exception) {
         throw new UncheckedIOException(exception);
      }
   }

   @ModifyExpressionValue(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Util;getMillis()J", ordinal = 0),
      require = 0
   )
   private long cubeonclient$quickerGoodbye(long now) {
      return LoadingFade.told(now, this.fadeOutStart);
   }

   @WrapOperation(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"
      ),
      require = 0
   )
   private void cubeonclient$omitVanillaLogo(
      GuiGraphicsExtractor graphics,
      RenderPipeline pipeline,
      Identifier texture,
      int x,
      int y,
      float u,
      float v,
      int width,
      int height,
      int regionWidth,
      int regionHeight,
      int textureWidth,
      int textureHeight,
      int color,
      Operation<Void> original
   ) {
      this.cubeonclient$logoFade = (color >>> 24) / 255.0F;
   }

   @Inject(method = "extractProgressBar", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$draw(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, float alpha, CallbackInfo ci) {
      int barWidth = Math.max(30, Math.min(graphics.guiWidth() / 7, graphics.guiHeight() / 3));
      int barX = (graphics.guiWidth() - barWidth) / 2;
      int logoAreaY = graphics.guiHeight() / 2 - barWidth * 3 / 4;
      int logoSize = barWidth * 4 / 5;
      int logoX = (graphics.guiWidth() - logoSize) / 2;
      int logoY = logoAreaY + (barWidth - logoSize) / 2;
      int opacity = Math.max(0, Math.min(255, Math.round(alpha * this.cubeonclient$logoFade * 255.0F))) << 24;
      graphics.blit(RenderPipelines.GUI_TEXTURED, CUBEON_LOGO, logoX, logoY, 0.0F, 0.0F, logoSize, logoSize, 128, 128, 128, 128, opacity | 16777215);
      int barY = logoAreaY + barWidth + Math.max(8, barWidth / 9);
      int barHeight = Math.max(2, barWidth / 42);
      long now = System.nanoTime();
      float progress;
      if (!this.reload.isDone()) {
         progress = this.cubeonclient$progress.update(this.reload.getActualProgress(), false, now);
         this.cubeonclient$shown = progress;
      } else {
         if (!this.cubeonclient$finishing) {
            this.cubeonclient$finishing = true;
            this.cubeonclient$finishStart = now;
            this.cubeonclient$finishFrom = this.cubeonclient$shown;
         }

         float rest = 1.0F - Math.max(0.0F, Math.min(1.0F, (float)(now - this.cubeonclient$finishStart) / 1.2E8F));
         progress = this.cubeonclient$finishFrom + (1.0F - this.cubeonclient$finishFrom) * (1.0F - rest * rest * rest);
      }

      LoadingBar.drawSpans((px, py, run, color) -> graphics.fill(px, py, px + run, py + 1, color), barX, barY, barWidth, barHeight, progress, opacity >>> 24);
      ci.cancel();
   }
}
