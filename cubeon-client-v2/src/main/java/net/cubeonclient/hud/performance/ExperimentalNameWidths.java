package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;

public final class ExperimentalNameWidths {
   public static final boolean ENABLED = Boolean.getBoolean("cubeonclient.experimental.nameWidths");
   public static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   public static long hits;
   public static long misses;
   private FastPulseGeometryCache<List<FastPulseTextRuns.Run<Style>>, Integer> widths = new FastPulseGeometryCache<>(128);
   private Object font;

   public int width(FormattedText text, Object nextFont, Object language, long generation, ToIntFunction<FormattedText> original) {
      if (this.font != nextFont) {
         this.widths = new FastPulseGeometryCache<>(128);
         this.font = nextFont;
      }

      FastPulseTextRuns<Style> capture = new FastPulseTextRuns<>();
      text.visit(
         (style, contents) -> capture.add(
               style.getClass() == Style.class && !style.isObfuscated() && style.getFont() instanceof Resource ? style : null, contents
            )
            ? Optional.empty()
            : Optional.of(Boolean.TRUE),
         Style.EMPTY
      );
      List<FastPulseTextRuns.Run<Style>> key = capture.snapshot();
      if (key == null) {
         return original.applyAsInt(text);
      }

      Integer cached = this.widths.get(key, language, generation);
      if (cached != null) {
         if (DIAGNOSTICS) {
            hits++;
         }

         return cached;
      } else {
         List<FormattedText> pieces = new ArrayList<>(key.size());

         for (FastPulseTextRuns.Run<Style> run : key) {
            pieces.add(FormattedText.of(run.text(), run.style()));
         }

         int value = original.applyAsInt(FormattedText.composite(pieces));
         this.widths.put(key, language, generation, value);
         if (DIAGNOSTICS) {
            misses++;
         }

         return value;
      }
   }
}
