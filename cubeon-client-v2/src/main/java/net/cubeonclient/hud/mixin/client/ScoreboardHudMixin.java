package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.ScoreboardMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class ScoreboardHudMixin {
   @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
   private void onRenderScoreboardSidebar(GuiGraphicsExtractor graphics, Objective objective, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         ScoreboardMod scoreboard = mm.getModule(ScoreboardMod.class);
         if (scoreboard != null) {
            scoreboard.noteSidebarReach(objective);
         }

         if (scoreboard != null && scoreboard.isEnabled()) {
            scoreboard.renderScoreboard(graphics, objective);
            ci.cancel();
         }
      }
   }
}
