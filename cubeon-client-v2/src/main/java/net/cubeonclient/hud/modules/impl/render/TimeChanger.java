package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.world.level.Level;

public class TimeChanger extends Module {
   private final ModeSetting mode = this.register(new ModeSetting("mode", "Time preset", "custom", new String[]{"day", "night", "sunset", "custom"}));
   private final NumberSetting customTime = this.register(new NumberSetting("custom_time", "Custom time value", 6000.0, 0.0, 24000.0, 100.0));
   private static TimeChanger instance;
   private static boolean readingRealTime;

   public TimeChanger() {
      super("TimeChanger", "Changes the visual time of day", Category.RENDER);
      instance = this;
      this.customTime.visibleWhen(() -> this.mode.is("custom"));
   }

   public static boolean overrides() {
      TimeChanger module = instance;
      return module != null && !readingRealTime && module.isEnabled();
   }

   public static long shownTime(long realTicks) {
      TimeChanger module = instance;
      return module == null ? realTicks : realTicks - Math.floorMod(realTicks, 24000L) + Math.floorMod(module.getCustomTime(), 24000L);
   }

   public static long realClockTime(Level level) {
      readingRealTime = true;

      try {
         return level.getOverworldClockTime();
      } finally {
         readingRealTime = false;
      }
   }

   public long getCustomTime() {
      if (this.mode.is("day")) {
         return 6000L;
      } else if (this.mode.is("night")) {
         return 18000L;
      } else {
         return this.mode.is("sunset") ? 12000L : this.customTime.getValue().longValue();
      }
   }
}
