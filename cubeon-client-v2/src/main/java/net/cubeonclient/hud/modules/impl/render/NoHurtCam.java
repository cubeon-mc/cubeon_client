package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;

public class NoHurtCam extends Module {
   public NoHurtCam() {
      super("NoHurtCam", "Disables camera shake when taking damage", Category.RENDER);
   }
}
