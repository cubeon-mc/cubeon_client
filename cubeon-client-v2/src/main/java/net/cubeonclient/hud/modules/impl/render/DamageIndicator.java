package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;

public final class DamageIndicator extends Module {
   public DamageIndicator() {
      super("DamageIndicator", "Enemy Health", "Show Cubeon health bars above visible enemy players and hostile mobs", Category.RENDER);
   }

   public static boolean active() {
      ModuleManager manager = ModuleManager.getInstance();
      DamageIndicator module = manager == null ? null : manager.getModule(DamageIndicator.class);
      return module != null && module.isEnabled();
   }
}
