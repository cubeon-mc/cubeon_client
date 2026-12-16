package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.gui.screens.ModuleConfigScreen;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.render.ColourSaturationPass;

public class ColourSaturationModule extends Module implements WorldPreview {
   private static ColourSaturationModule instance;
   private final NumberSetting saturation = this.register(
      new NumberSetting(
         "saturation", "How much color the world has: 100 is the game's own, 0 is black and white, 200 is twice the color", 125.0, 0.0, 200.0, 1.0
      )
   );

   public ColourSaturationModule() {
      super("ColourSaturation", "Color Saturation", "More or less color in the world, from gray to vivid", Category.RENDER);
      instance = this;
   }

   @Override
   protected void onEnable() {
      ColourSaturationPass.retry();
   }

   public static float amount() {
      ColourSaturationModule module = instance;
      return module != null && (module.isEnabled() || ModuleConfigScreen.previewing(module))
         ? Math.max(0.0F, Math.min(2.0F, module.saturation.getFloatValue() / 100.0F))
         : 1.0F;
   }

   @Override
   public void previewOpened() {
      ColourSaturationPass.retry();
   }

   @Override
   public boolean previewNeedsFirstPerson() {
      return false;
   }
}
