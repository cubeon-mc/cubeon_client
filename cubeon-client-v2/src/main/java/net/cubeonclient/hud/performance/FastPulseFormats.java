package net.cubeonclient.hud.performance;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public final class FastPulseFormats {
   private final FastPulseFormats.Entry[] entries = new FastPulseFormats.Entry[64];

   public String get(Locale locale, String format, Object[] arguments) {
      if (!supported(format, arguments)) {
         return null;
      }

      FastPulseFormats.Entry entry = this.entries[slot(locale, format, arguments)];
      return entry != null && Objects.equals(locale, entry.locale) && format.equals(entry.format) && Arrays.equals(arguments, entry.arguments)
         ? entry.result
         : null;
   }

   public void put(Locale locale, String format, Object[] arguments, String result) {
      if (supported(format, arguments) && result != null && result.length() <= 2048) {
         this.entries[slot(locale, format, arguments)] = new FastPulseFormats.Entry(locale, format, (Object[])arguments.clone(), result);
      }
   }

   private static boolean supported(String format, Object[] arguments) {
      if (format != null && format.length() <= 256 && arguments != null && arguments.length <= 16) {
         for (Object value : arguments) {
            if (value != null) {
               if (value instanceof String text) {
                  if (text.length() > 256) {
                     return false;
                  }
               } else if (!(value instanceof Integer)
                  && !(value instanceof Long)
                  && !(value instanceof Float)
                  && !(value instanceof Double)
                  && !(value instanceof Byte)
                  && !(value instanceof Short)
                  && !(value instanceof Boolean)
                  && !(value instanceof Character)) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static int slot(Locale locale, String format, Object[] arguments) {
      int hash = 31 * (31 * Objects.hashCode(locale) + format.hashCode()) + Arrays.hashCode(arguments);
      return (hash ^ hash >>> 16) & 63;
   }

   private record Entry(Locale locale, String format, Object[] arguments, String result) {
   }
}
