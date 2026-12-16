package net.cubeonclient.hud.mixin.client;

import java.util.Map;
import java.util.UUID;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.layout.DefaultHudLayout;
import net.cubeonclient.hud.modules.impl.render.NoBossBar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
public class BossBarMixin {
   @Shadow
   @Final
   private Map<UUID, LerpingBossEvent> events;

   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void onRender(GuiGraphicsExtractor graphics, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      DefaultHudLayout.setBossRows(this.events.size());
      if (mm != null) {
         NoBossBar noBossBar = mm.getModule(NoBossBar.class);
         if (noBossBar != null && noBossBar.isEnabled()) {
            ci.cancel();
            DefaultHudLayout.setBossRows(0);
         }
      }
   }
}
