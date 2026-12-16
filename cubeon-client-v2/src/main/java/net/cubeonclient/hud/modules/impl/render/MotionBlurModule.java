package net.cubeonclient.hud.modules.impl.render;

import com.cubeon.client.hud.blur.CameraBlurRenderer;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.NumberSetting;

public class MotionBlurModule extends Module {
   private final NumberSetting strength = register(new NumberSetting("strength", "Motion blur intensity", 1.0, 0.25, 2.0, 0.25));

   public MotionBlurModule() {
      super("Motion Blur", "Blur the world as the camera turns", Category.RENDER);
   }

   public static float activeStrength() {
      ModuleManager manager = ModuleManager.getInstance();
      MotionBlurModule module = manager == null ? null : manager.getModule(MotionBlurModule.class);
      return module != null && module.isEnabled()
         ? module.strength.getFloatValue() : 0.0F;
   }

   @Override
   protected void onDisable() {
      CameraBlurRenderer.reset();
   }
}
