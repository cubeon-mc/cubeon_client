package net.cubeonclient.hud.performance;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ExperimentalNameComponents {
   private static boolean supported(Component text, int depth, int[] budget) {
      if (depth <= 16 && ++budget[0] <= 256 && text.getClass() == MutableComponent.class && text.getStyle().getHoverEvent() == null) {
         ComponentContents contents = text.getContents();
         if (contents instanceof PlainTextContents plain) {
            if (!contents.getClass().getName().startsWith("net.minecraft.network.chat.contents.PlainTextContents$")) {
               return false;
            }

            budget[1] += plain.text().length();
         } else {
            if (contents.getClass() != TranslatableContents.class) {
               return false;
            }

            TranslatableContents translated = (TranslatableContents)contents;
            if (translated.getArgs().length > 256) {
               return false;
            }

            budget[1] += translated.getKey().length();
            if (translated.getFallback() != null) {
               budget[1] += translated.getFallback().length();
            }

            for (Object arg : translated.getArgs()) {
               if (arg instanceof Component nested) {
                  if (!supported(nested, depth + 1, budget)) {
                     return false;
                  }
               } else if (arg instanceof String string) {
                  budget[1] += string.length();
               } else if (arg != null
                  && !(arg instanceof Integer)
                  && !(arg instanceof Long)
                  && !(arg instanceof Double)
                  && !(arg instanceof Float)
                  && !(arg instanceof Boolean)
                  && !(arg instanceof Byte)
                  && !(arg instanceof Short)) {
                  return false;
               }
            }
         }

         if (budget[1] > 4096) {
            return false;
         }

         for (Component sibling : text.getSiblings()) {
            if (!supported(sibling, depth + 1, budget)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static MutableComponent snapshot(Component text) {
      ComponentContents contents = text.getContents();
      if (contents instanceof TranslatableContents translated) {
         Object[] args = (Object[])translated.getArgs().clone();

         for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Component nested) {
               args[i] = snapshot(nested);
            }
         }

         contents = new TranslatableContents(translated.getKey(), translated.getFallback(), args);
      }

      MutableComponent copy = MutableComponent.create(contents).setStyle(text.getStyle());

      for (Component sibling : text.getSiblings()) {
         copy.append(snapshot(sibling));
      }

      return copy;
   }

   public interface Owner {
      ExperimentalNameComponents.Slot cubeonclient$nameSlot(boolean var1);
   }

   public static final class Slot {
      private Component saved;
      private Language language;
      private long generation;
      private final int[] budget = new int[2];

      public Component reuse(Component fresh) {
         Language current = Language.getInstance();
         long epoch = FastPulseTextWidths.generation();
         if (this.language != current || this.generation != epoch) {
            this.saved = null;
         }

         this.language = current;
         this.generation = epoch;
         this.budget[0] = 0;
         this.budget[1] = 0;
         if (fresh != null && ExperimentalNameComponents.supported(fresh, 0, this.budget)) {
            if (this.saved == null || !this.saved.equals(fresh)) {
               this.saved = ExperimentalNameComponents.snapshot(fresh);
            }

            return this.saved;
         } else {
            this.saved = null;
            return fresh;
         }
      }
   }
}
