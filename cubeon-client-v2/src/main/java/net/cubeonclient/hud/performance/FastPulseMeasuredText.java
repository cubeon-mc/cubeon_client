package net.cubeonclient.hud.performance;

import java.util.function.ToIntFunction;

public final class FastPulseMeasuredText<T> {
   private T text;
   private Object font;
   private Object language;
   private long generation;
   private int width;
   private boolean valid;

   public int width(T value, Object nextFont, Object nextLanguage, long nextGeneration, ToIntFunction<T> measure) {
      if (!this.valid || this.text != value || this.font != nextFont || this.language != nextLanguage || this.generation != nextGeneration) {
         int measured = measure.applyAsInt(value);
         this.text = value;
         this.font = nextFont;
         this.language = nextLanguage;
         this.generation = nextGeneration;
         this.width = measured;
         this.valid = true;
      }

      return this.width;
   }
}
