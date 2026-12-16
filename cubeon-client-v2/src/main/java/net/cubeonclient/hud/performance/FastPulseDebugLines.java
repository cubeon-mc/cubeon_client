package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class FastPulseDebugLines<K> {
   public static final int PRIORITY = 0;
   public static final int PLAIN = 1;
   public static final int GROUP = 2;
   private final List<FastPulseDebugLines.Line<K>> lines = new ArrayList<>();
   private int characters;
   private int count;
   private boolean cacheable = true;

   public void add(int kind, K group, Collection<String> text) {
      if (this.cacheable) {
         if (kind >= 0 && kind <= 2 && text != null && text.size() <= 128 - this.count && this.lines.size() < 128) {
            for (String line : text) {
               if (line == null || line.length() > 16384 - this.characters) {
                  this.reject();
                  return;
               }

               this.characters = this.characters + line.length();
            }

            this.count = this.count + text.size();
            this.lines.add(new FastPulseDebugLines.Line<>(kind, group, List.copyOf(text)));
         } else {
            this.reject();
         }
      }
   }

   public List<FastPulseDebugLines.Line<K>> snapshot() {
      return this.cacheable ? List.copyOf(this.lines) : null;
   }

   private void reject() {
      this.cacheable = false;
      this.lines.clear();
   }

   public record Line<K>(int kind, K group, List<String> text) {
   }
}
