package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.hud.FPSModule;
import net.cubeonclient.hud.modules.impl.hud.PotionHUD;
import net.cubeonclient.hud.modules.impl.render.Crosshair;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class InGameHudMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @WrapWithCondition(
      method = "extractCrosshair",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      ),
      require = 0
   )
   private boolean cubeonclient$vanillaCrosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm == null) {
         return true;
      } else {
         Crosshair crosshairModule = mm.getModule(Crosshair.class);
         if (crosshairModule != null && crosshairModule.isEnabled()) {
            crosshairModule.drawInPlace(graphics, x + width / 2, y + height / 2);
            return false;
         } else {
            return true;
         }
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"))
   private void cubeonclient$frame(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      FPSModule.onFrame();
   }

   @Inject(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Hud;extractTabList(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
      )
   )
   private void onRenderHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      if (!this.minecraft.gui.hud.isHidden()) {
         CubeOnClientMod instance = CubeOnClientMod.getInstance();
         if (instance != null && instance.getRenderManager() != null) {
            instance.getRenderManager().onRenderHudDirect(graphics, deltaTracker);
         }
      }
   }

   @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$hideVanillaEffects(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
      ModuleManager manager = ModuleManager.getInstance();
      PotionHUD potionHud = manager == null ? null : manager.getModule(PotionHUD.class);
      if (potionHud != null && potionHud.replacesVanillaIcons()) {
         ci.cancel();
      }
   }
}
