package net.cubeonclient.hud.render;

import com.cubeon.client.hud.CubeonHud;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.FirstRunHint;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.performance.FrameStats;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RenderManager {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   private static RenderManager instance;
   private static final float POP_RISE = 6.0F;
   private static final float DEBUG_FADE_SECONDS = 0.12F;
   private float debugFade = 1.0F;
   private long debugFadeAt;

   public RenderManager() {
      instance = this;
   }

   public static RenderManager getInstance() {
      return instance;
   }

   public void init() {
      LOGGER.info("[RenderManager] Initialized");
   }

   public void onRenderHudDirect(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      long started = System.nanoTime();
      this.renderAllModules(graphics, deltaTracker);
      FirstRunHint.draw(graphics);
      FrameStats.hud(System.nanoTime() - started);
   }

   public static boolean debugScreenOpen() {
      try {
         Minecraft mc = Minecraft.getInstance();
         return mc.debugEntries.isOverlayVisible() && mc.gui.hud.getDebugOverlay().showDebugScreen();
      } catch (RuntimeException ignored) {
         return false;
      }
   }

   private float debugScreenFade() {
      boolean debug = debugScreenOpen();
      long now = System.nanoTime();
      float seconds = this.debugFadeAt == 0L ? 1.0F : Math.min(1.0F, (float)(now - this.debugFadeAt) / 1.0E9F);
      this.debugFadeAt = now;
      float step = seconds / 0.12F;
      this.debugFade = debug ? Math.max(0.0F, this.debugFade - step) : Math.min(1.0F, this.debugFade + step);
      return this.debugFade;
   }

   private void renderAllModules(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         Screen screen = Minecraft.getInstance().gui.screen();
         if (!(screen instanceof ChatScreen) || ClientPreferences.flag("show_in_chat", true)) {
            if (!(screen instanceof AbstractContainerScreen) || ClientPreferences.flag("show_in_inventory", true)) {
               float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(true);
               DisplaySpace.push(graphics);

               try {
                  float all = this.debugScreenFade();
                  float unit = Math.min(DisplaySpace.width() / 1920.0F, DisplaySpace.height() / 1080.0F);

                  for (Module module : mm.getModulesByCategory(Category.HUD)) {
                     if (CubeonHud.overlayOf(module) == null && !module.isHudPreview()) {
                        float shown = HudStack.shown(module);
                        if (!(shown <= 0.0F) && !(all <= 0.0F) && (module.isEnabled() || module.isHudVisible())) {
                           try {
                              if (shown >= 1.0F && all >= 1.0F) {
                                 module.onRender(graphics, tickDelta);
                              } else {
                                 boolean entering = HudStack.entering(module);
                                 float left = 1.0F - shown;
                                 float eased = entering ? 1.0F - left * left * left : shown * shown * shown;
                                 int rise = entering ? Math.round(6.0F * unit * (1.0F - eased)) : 0;
                                 graphics.pose().pushMatrix();
                                 if (rise != 0) {
                                    graphics.pose().translate(0.0F, rise);
                                 }

                                 HudStack.setFade(eased * all);

                                 try {
                                    module.onRender(graphics, tickDelta);
                                 } finally {
                                    HudStack.endFade();
                                    graphics.pose().popMatrix();
                                 }
                              }
                           } catch (Exception e) {
                              ModuleErrors.report(LOGGER, module.getName(), "render", e);
                           }
                        }
                     }
                  }

                  for (Module module : mm.getModulesByCategory(Category.RENDER)) {
                     if (module.isEnabled() && !module.isHudPreview()) {
                        try {
                           module.onRender(graphics, tickDelta);
                        } catch (Exception e) {
                           ModuleErrors.report(LOGGER, module.getName(), "render", e);
                        }
                     }
                  }

                  for (Module module : mm.getModulesByCategory(Category.UTILITY)) {
                     if (module.isEnabled() && !module.isHudPreview()) {
                        try {
                           module.onRender(graphics, tickDelta);
                        } catch (Exception e) {
                           ModuleErrors.report(LOGGER, module.getName(), "render", e);
                        }
                     }
                  }

                  for (Module module : mm.getModulesByCategory(Category.MOVEMENT)) {
                     if (module.isHudPieceOn() && module.isHudVisible() && !module.isHudPreview()) {
                        try {
                           module.onRender(graphics, tickDelta);
                        } catch (Exception e) {
                           ModuleErrors.report(LOGGER, module.getName(), "render", e);
                        }
                     }
                  }
               } finally {
                  DisplaySpace.pop(graphics);
               }
            }
         }
      }
   }
}
