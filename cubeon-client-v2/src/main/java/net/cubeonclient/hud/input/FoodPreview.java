package net.cubeonclient.hud.input;

public final class FoodPreview {
   private FoodPreview() {
   }

   public static float saturationAfter(int food, float saturation, int nutrition, float restoration) {
      return Math.max(0.0F, Math.min(Math.min(20, food + nutrition), saturation + restoration));
   }

   public static float healthAfterEating(
      int food, float saturation, float exhaustion, int nutrition, float restoration, float missingHealth, boolean naturalRegeneration, boolean legacy
   ) {
      if (naturalRegeneration && !(missingHealth <= 0.0F)) {
         food = Math.min(20, food + nutrition);
         saturation = Math.min(food, Math.max(0.0F, saturation + restoration));
         float healed = 0.0F;

         for (int steps = 0; steps < 2000 && healed < missingHealth; steps++) {
            while (exhaustion > 4.0F) {
               exhaustion -= 4.0F;
               if (saturation > 0.0F) {
                  saturation = Math.max(0.0F, saturation - 1.0F);
               } else {
                  food = Math.max(0, food - 1);
               }
            }

            if (!legacy && food >= 20 && saturation > 0.0F) {
               float amount = Math.min(saturation, 6.0F);
               healed += amount / 6.0F;
               exhaustion += amount;
            } else {
               if (food < 18) {
                  break;
               }

               healed++;
               exhaustion += legacy ? 3.0F : 6.0F;
            }
         }

         return Math.min(missingHealth, healed);
      } else {
         return 0.0F;
      }
   }
}
