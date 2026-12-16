package net.cubeonclient.core.data;

import java.util.Locale;

public enum Attach {
   HEAD,
   BODY,
   LEFT_ARM,
   RIGHT_ARM,
   LEFT_LEG,
   RIGHT_LEG,
   BOTH_LEGS;

   public static Attach of(String value, Attach fallback) {
      if (value == null) {
         return fallback;
      }

      try {
         return valueOf(value.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException e) {
         return fallback;
      }
   }
}
