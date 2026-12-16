package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.gui.screens.ModuleConfigScreen;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.WorldPreview;
import net.cubeonclient.hud.modules.settings.NumberSetting;

public class LowFireModule extends Module implements WorldPreview {
   private static LowFireModule instance;
   public static final float TRAVEL = 0.60557973F;
   private final NumberSetting height = this.register(
      new NumberSetting("fire_height", "How high the flames reach: 100 is the game's own, 0 takes them off the screen", 40.0, 0.0, 100.0, 1.0)
   );

   public LowFireModule() {
      super("LowFire", "Low Fire", "Lowers the flames when you are burning", Category.RENDER);
      instance = this;
   }

   private static boolean inUse() {
      LowFireModule module = instance;
      return module != null && (module.isEnabled() || ModuleConfigScreen.previewing(module));
   }

   public static float kept() {
      LowFireModule module = instance;
      return module != null && inUse() ? Math.max(0.0F, Math.min(1.0F, module.height.getFloatValue() / 100.0F)) : 1.0F;
   }

   public static boolean hidden() {
      LowFireModule module = instance;
      return module != null && inUse() && module.height.getValue() <= 0.0;
   }

   public static boolean previewing() {
      LowFireModule module = instance;
      return module != null && ModuleConfigScreen.previewing(module);
   }
}
