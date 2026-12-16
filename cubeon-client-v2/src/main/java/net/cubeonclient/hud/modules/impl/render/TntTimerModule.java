package net.cubeonclient.hud.modules.impl.render;

import java.util.Arrays;
import net.cubeonclient.hud.layout.FuseCountdown;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public class TntTimerModule extends Module {
   private static final int HUNDREDTHS_PER_TICK = 5;
   private static final int FULL_FUSE = 400;
   private static final int KEPT = 1000;
   private static final double RANGE_SQUARED = 4096.0;
   private static final int GREEN = 5635925;
   private static final int YELLOW = 16777045;
   private static final int RED = 16733525;
   private final BooleanSetting colorByTime = this.register(new BooleanSetting("color_by_time", "Goes from green to red as the fuse burns down", true));
   private final ColorSetting textColor = this.register(new ColorSetting("text_color", "Color of the countdown", 255, 255, 255));
   private final NumberSetting decimals = this.register(new NumberSetting("decimals", "Digits after the point: 4.00, 4.0 or 4", 2.0, 0.0, 2.0, 1.0));
   private final Component[] labels = new Component[1001];
   private int keptPlaces = -1;
   private int keptColor;
   private Vec3 top = Vec3.ZERO;

   public TntTimerModule() {
      super("TNTTimer", "TNT Timer", "Shows a countdown over lit TNT and primed TNT minecarts", Category.RENDER);
      this.textColor.visibleWhen(() -> !this.colorByTime.getValue());
   }

   public void label(TntRenderState state) {
      if (!(state.distanceToCameraSq >= 4096.0)) {
         float ticksLeft = Math.max(0.0F, state.fuseRemainingInTicks - 1.0F);
         int hundredths = (int)Math.ceil(ticksLeft * 5.0F - 0.001F);
         if (this.top.y != state.boundingBoxHeight) {
            this.top = new Vec3(0.0, state.boundingBoxHeight, 0.0);
         }

         state.nameTag = this.label(hundredths);
         state.nameTagAttachment = this.top;
      }
   }

   public void labelMinecart(EntityRenderState state, int fuse, float partialTick) {
      int hundredths = FuseCountdown.hundredths(fuse, partialTick);
      if (hundredths >= 0 && !(state.distanceToCameraSq >= 4096.0)) {
         state.nameTag = this.label(hundredths);
         state.nameTagAttachment = new Vec3(0.0, state.boundingBoxHeight, 0.0);
      }
   }

   private Component label(int hundredths) {
      int places = Math.max(0, Math.min(2, this.decimals.getIntValue()));
      int color = this.colorByTime.getValue() ? -1 : this.textColor.getRGB() & 16777215;
      if (places != this.keptPlaces || color != this.keptColor) {
         Arrays.fill(this.labels, null);
         this.keptPlaces = places;
         this.keptColor = color;
      }

      if (hundredths > 1000) {
         return make(hundredths, places, color);
      }

      Component kept = this.labels[hundredths];
      if (kept == null) {
         this.labels[hundredths] = kept = make(hundredths, places, color);
      }

      return kept;
   }

   private static Component make(int hundredths, int places, int color) {
      return Component.literal(text(hundredths, places)).withColor(color < 0 ? colorAt(hundredths) : color);
   }

   static String text(int hundredths, int places) {
      if (places >= 2) {
         return hundredths / 100 + "." + (hundredths % 100 < 10 ? "0" : "") + hundredths % 100;
      } else if (places == 1) {
         int tenths = (hundredths + 9) / 10;
         return tenths / 10 + "." + tenths % 10;
      } else {
         return String.valueOf((hundredths + 99) / 100);
      }
   }

   static int colorAt(int hundredths) {
      float left = Math.max(0.0F, Math.min(1.0F, hundredths / 400.0F));
      return left >= 0.5F ? blend(16777045, 5635925, (left - 0.5F) * 2.0F) : blend(16733525, 16777045, left * 2.0F);
   }

   private static int blend(int from, int to, float share) {
      int red = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * share);
      int green = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * share);
      int blue = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * share);
      return red << 16 | green << 8 | blue;
   }
}
