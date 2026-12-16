package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.PingOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabPingMixin {
   @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 13), require = 0)
   private int cubeonclient$pingColumn(int width) {
      ModuleManager mm = ModuleManager.getInstance();
      PingOverlay pingOverlay = mm == null ? null : mm.getModule(PingOverlay.class);
      return pingOverlay != null && pingOverlay.isEnabled() ? pingOverlay.columnWidth(width) : width;
   }

   @Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
   private void onRenderPingIcon(GuiGraphicsExtractor graphics, int width, int x, int y, PlayerInfo playerInfo, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         PingOverlay pingOverlay = mm.getModule(PingOverlay.class);
         if (pingOverlay != null && pingOverlay.isEnabled()) {
            ci.cancel();
            int latency = playerInfo.getLatency();
            String text = pingOverlay.formatPing(latency);
            int color = pingOverlay.getPingColor(latency);
            Minecraft mc = Minecraft.getInstance();
            int textWidth = mc.font.width(text);
            graphics.text(mc.font, text, x + width - textWidth - 1, y, color, pingOverlay.hasTextShadow());
         }
      }
   }
}
