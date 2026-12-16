package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;

public final class CubeOnSkinsModule extends Module {
   private static CubeOnSkinsModule instance;

   public CubeOnSkinsModule() {
      super("CubeOnClientSkins", "Skins", "Show skins from the Cubeon Launcher and supported profile services", Category.RENDER);
      instance = this;
      this.setEnabled(true);
   }

   public static boolean isActive() {
      return instance != null && instance.isEnabled();
   }
}
