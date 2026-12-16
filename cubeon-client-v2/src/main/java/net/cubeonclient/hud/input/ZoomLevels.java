package net.cubeonclient.hud.input;

public final class ZoomLevels {
   private boolean primary;
   private boolean secondary;
   private double primaryLevel;
   private double secondaryLevel;

   public void update(boolean primaryDown, boolean secondaryDown, double primaryDefault, double secondaryDefault) {
      if (primaryDown && !this.primary) {
         this.primaryLevel = primaryDefault;
      }

      if (secondaryDown && !this.secondary) {
         this.secondaryLevel = secondaryDefault;
      }

      this.primary = primaryDown;
      this.secondary = secondaryDown;
   }

   public boolean active() {
      return this.primary || this.secondary;
   }

   public double level() {
      return this.secondary ? this.secondaryLevel : this.primaryLevel;
   }

   public boolean scroll(double delta, boolean enabled, double minimum, double maximum) {
      if (enabled && this.active() && delta != 0.0 && !Double.isNaN(delta)) {
         double low = Math.max(1.0, Math.min(minimum, maximum));
         double high = Math.max(low, Math.max(minimum, maximum));
         double value = Math.max(low, Math.min(high, this.level() * Math.pow(1.15, Math.max(-10.0, Math.min(10.0, delta)))));
         if (this.secondary) {
            this.secondaryLevel = value;
         } else {
            this.primaryLevel = value;
         }

         return true;
      } else {
         return false;
      }
   }

   public void reset() {
      this.primary = false;
      this.secondary = false;
   }
}
