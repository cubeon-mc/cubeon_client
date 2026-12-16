package net.cubeonclient.hud.modules.settings;

import java.awt.Color;

public class ColorSetting extends Setting<Color> {
   public ColorSetting(String name, String description, int argb) {
      super(name, description, new Color(argb, true));
   }

   public ColorSetting(String name, String description, int r, int g, int b) {
      super(name, description, new Color(r, g, b));
   }

   public ColorSetting(String name, String description, int r, int g, int b, int a) {
      super(name, description, new Color(r, g, b, a));
   }

   public int getRed() {
      return this.getValue().getRed();
   }

   public int getGreen() {
      return this.getValue().getGreen();
   }

   public int getBlue() {
      return this.getValue().getBlue();
   }

   public int getAlpha() {
      return this.getValue().getAlpha();
   }

   public int getRGB() {
      return this.getValue().getRGB();
   }

   public void setRGB(int r, int g, int b) {
      this.setValue(new Color(r, g, b, this.getAlpha()));
   }

   public void setRGBA(int r, int g, int b, int a) {
      this.setValue(new Color(r, g, b, a));
   }
}
