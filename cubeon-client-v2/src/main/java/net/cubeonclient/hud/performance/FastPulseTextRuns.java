package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.List;

public final class FastPulseTextRuns<S> {
   private final List<FastPulseTextRuns.Run<S>> runs = new ArrayList<>();
   private int length;
   private boolean supported = true;

   public boolean add(S style, String text) {
      if (this.supported && text != null && style != null && this.runs.size() < 16 && text.length() <= 512 - this.length) {
         this.length = this.length + text.length();
         this.runs.add(new FastPulseTextRuns.Run<>(style, text));
         return true;
      } else {
         this.supported = false;
         this.runs.clear();
         return false;
      }
   }

   public List<FastPulseTextRuns.Run<S>> snapshot() {
      return this.supported ? List.copyOf(this.runs) : null;
   }

   public record Run<S>(S style, String text) {
      @Override
      public boolean equals(Object other) {
         return other instanceof FastPulseTextRuns.Run<?> run && this.style == run.style && this.text.equals(run.text);
      }

      @Override
      public int hashCode() {
         return 31 * System.identityHashCode(this.style) + this.text.hashCode();
      }
   }
}
