package net.cubeonclient.hud.modules.impl.utility;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.shulker.ShulkerData;
import net.cubeonclient.hud.shulker.ShulkerTooltip;

public class ShulkerPreviewModule extends Module {
   private static final String SHOW_ALWAYS = "Always";
   private static final String SHOW_SHIFT = "Holding Shift";
   private static ShulkerPreviewModule active;
   private final ModeSetting show = this.register(new ModeSetting("opens", "When the preview opens", "Holding Shift", new String[]{"Always", "Holding Shift"}));
   private final BooleanSetting empties = this.register(new BooleanSetting("show_when_empty", "Show the grid for an empty box too", false));
   private final BooleanSetting tinted = this.register(new BooleanSetting("match_box_colour", "Tint the panel with the box's own dye color", false));

   public ShulkerPreviewModule() {
      super("ShulkerPreview", "Shulker Preview", "See what's inside a shulker box by hovering it.", Category.UTILITY);
      this.show.setDisplayName("Show");
      this.empties.setDisplayName("Show when empty");
      this.tinted.setDisplayName("Match box color");
      this.setEnabled(true);
      install(this);
   }

   private static void install(ShulkerPreviewModule module) {
      boolean first = active == null;
      active = module;
      if (first) {
         ClientTooltipComponentCallback.EVENT
            .register((ClientTooltipComponentCallback)data -> data instanceof ShulkerData shulker ? new ShulkerTooltip.Component(shulker) : null);
      }
   }

   public static boolean showing() {
      ShulkerPreviewModule module = active;
      return module != null && module.isEnabled() ? module.show.is("Always") || InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229) : false;
   }

   public static boolean showsEmpty() {
      ShulkerPreviewModule module = active;
      return module != null && module.empties.getValue();
   }

   public static boolean matchesColour() {
      ShulkerPreviewModule module = active;
      return module != null && module.tinted.getValue();
   }
}
