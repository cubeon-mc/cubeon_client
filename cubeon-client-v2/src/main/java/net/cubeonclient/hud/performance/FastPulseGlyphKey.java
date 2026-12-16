package net.cubeonclient.hud.performance;

public record FastPulseGlyphKey<S>(int index, S style, int codePoint) {
   @Override
   public boolean equals(Object other) {
      return other instanceof FastPulseGlyphKey<?> glyph && this.index == glyph.index && this.style == glyph.style && this.codePoint == glyph.codePoint;
   }

   @Override
   public int hashCode() {
      return (31 * this.index + System.identityHashCode(this.style)) * 31 + this.codePoint;
   }
}
