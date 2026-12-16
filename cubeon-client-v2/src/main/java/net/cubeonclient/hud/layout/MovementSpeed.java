package net.cubeonclient.hud.layout;

public final class MovementSpeed {
   private MovementSpeed() {
   }

   public static double perSecond(double x, double y, double z) {
      return Math.sqrt(x * x + y * y + z * z) * 20.0;
   }
}
