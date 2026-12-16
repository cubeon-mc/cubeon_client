package net.cubeonclient.hud.performance;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

public final class FastPulseTextLayouts {
   private final FastPulseBoundedCache<List<Object>, List<FormattedCharSequence>> layouts = new FastPulseBoundedCache<>(128, false);

   public List<FormattedCharSequence> split(
      FormattedText text, int width, Object language, long generation, BiFunction<FormattedText, Integer, List<FormattedCharSequence>> original
   ) {
      FastPulseTextRuns<Style> capture = new FastPulseTextRuns<>();
      text.visit((style, contents) -> {
         boolean accepted = capture.add(style.getClass() == Style.class ? style : null, contents);
         return accepted ? Optional.empty() : Optional.of(Boolean.TRUE);
      }, Style.EMPTY);
      List<FastPulseTextRuns.Run<Style>> runs = capture.snapshot();
      if (runs == null) {
         return original.apply(text, width);
      }

      List<Object> key = List.of(runs, width);
      List<FormattedCharSequence> cached = this.layouts.get(key, language, generation);
      if (cached != null) {
         return new ArrayList<>(cached);
      }

      List<FormattedText> pieces = new ArrayList<>(runs.size());

      for (FastPulseTextRuns.Run<Style> run : runs) {
         pieces.add(FormattedText.of(run.text(), run.style()));
      }

      List<FormattedCharSequence> lines = original.apply(FormattedText.composite(pieces), width);
      if (lines.size() <= 128) {
         this.layouts.put(key, language, generation, List.copyOf(lines));
      }

      return lines;
   }
}
