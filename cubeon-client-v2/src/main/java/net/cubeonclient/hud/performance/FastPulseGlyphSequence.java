package net.cubeonclient.hud.performance;

import java.util.Arrays;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

public final class FastPulseGlyphSequence implements FormattedCharSequence {
   private static final ThreadLocal<FastPulseGlyphSequence.Builder> BUILDERS = ThreadLocal.withInitial(FastPulseGlyphSequence.Builder::new);
   private final int[] characters;
   private final Style[] styles;
   private final boolean completed;
   private final int hash;

   private FastPulseGlyphSequence(FastPulseGlyphSequence.Builder builder, boolean completed) {
      this.characters = Arrays.copyOf(builder.characters, builder.size * 2);
      this.styles = Arrays.copyOf(builder.styles, builder.size);
      this.completed = completed;
      this.hash = 31 * builder.hash + Boolean.hashCode(completed);
   }

   public static FastPulseGlyphSequence capture(FormattedCharSequence text) {
      FastPulseGlyphSequence.Builder builder = BUILDERS.get();
      if (builder.busy) {
         builder = new FastPulseGlyphSequence.Builder();
      }

      builder.busy = true;

      try {
         boolean complete = text.accept(builder);
         return builder.rejected ? null : new FastPulseGlyphSequence(builder, complete);
      } finally {
         Arrays.fill(builder.styles, 0, builder.size, null);
         builder.size = 0;
         builder.hash = 1;
         builder.rejected = false;
         builder.busy = false;
      }
   }

   public static boolean cacheable(String text) {
      if (text != null && text.length() <= 256) {
         for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) == 167 && Character.toLowerCase(text.charAt(i + 1)) == 'k') {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean accept(FormattedCharSink sink) {
      for (int i = 0; i < this.styles.length; i++) {
         if (!sink.accept(this.characters[i * 2], this.styles[i], this.characters[i * 2 + 1])) {
            return false;
         }
      }

      return this.completed;
   }

   @Override
   public int hashCode() {
      return this.hash;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }

      if (other instanceof FastPulseGlyphSequence that
         && this.hash == that.hash
         && this.completed == that.completed
         && Arrays.equals(this.characters, that.characters)
         && this.styles.length == that.styles.length) {
         for (int i = 0; i < this.styles.length; i++) {
            if (this.styles[i] != that.styles[i]) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static final class Builder implements FormattedCharSink {
      private final int[] characters = new int[512];
      private final Style[] styles = new Style[256];
      private int size;
      private int hash = 1;
      private boolean rejected;
      private boolean busy;

      public boolean accept(int index, Style style, int codePoint) {
         if (this.size < 256 && style != null && style.getClass() == Style.class && !style.isObfuscated() && style.getFont() instanceof Resource) {
            this.characters[this.size * 2] = index;
            this.characters[this.size * 2 + 1] = codePoint;
            this.styles[this.size++] = style;
            this.hash = 31 * this.hash + (31 * index + System.identityHashCode(style)) * 31 + codePoint;
            return true;
         } else {
            this.rejected = true;
            return false;
         }
      }
   }
}
