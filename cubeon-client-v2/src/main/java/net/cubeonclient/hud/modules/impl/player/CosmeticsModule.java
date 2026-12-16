package net.cubeonclient.hud.modules.impl.player;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;

public final class CosmeticsModule extends Module {
   private static CosmeticsModule instance;
   private final BooleanSetting others = register(new BooleanSetting("show_other_cosmetics", "Show other Cubeon players’ cosmetics", false));
   private final BooleanSetting animated = register(new BooleanSetting("cosmetic_animations", "Animate Cubeon cosmetics and their effects", true));
   private final BooleanSetting depth = register(new BooleanSetting("wing_depth", "Use the three-dimensional wing models", true));

   public CosmeticsModule() {
      super("Cosmetics", "Render cosmetics equipped in the Cubeon Launcher", Category.PLAYER);
      instance = this;
      others.setDisplayName("Other cosmetics");
      animated.setDisplayName("Animate cosmetics");
      depth.setDisplayName("Wing depth");
      setEnabled(true);
   }

   public static boolean isCosmeticsEnabled() {
      return instance != null && instance.isEnabled();
   }

   public static boolean showOthers() {
      return isCosmeticsEnabled() && instance.others.getValue();
   }

   public static boolean animations() {
      return isCosmeticsEnabled() && instance.animated.getValue();
   }

   public static boolean wingDepth() {
      return instance == null || instance.depth.getValue();
   }
}
