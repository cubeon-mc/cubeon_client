package net.cubeonclient.core.data;

public final class CosmeticDefaults {
   public static final String PET_BEHAVIOUR = "follow";
   public static final float PET_SCALE = 1.0F;
   public static final String AURA_STYLE = "ring";
   public static final float AURA_HEIGHT = 0.02F;
   public static final float AURA_SPIN_SPEED = 40.0F;

   private CosmeticDefaults() {
   }

   public static String petBehaviour(String sent) {
      return sent == null ? "follow" : sent;
   }

   public static float petScale(Double sent) {
      return sent == null ? 1.0F : sent.floatValue();
   }

   public static String auraStyle(String sent) {
      return sent == null ? "ring" : sent;
   }

   public static float auraHeight(Double sent) {
      return sent == null ? 0.02F : sent.floatValue();
   }

   public static float auraSpinSpeed(Double sent) {
      return sent == null ? 40.0F : sent.floatValue();
   }
}
