package net.cubeonclient.hud.input;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.cubeonclient.hud.layout.NumericSliderLayout;
import net.cubeonclient.hud.layout.SquarePanel;

public final class ValueEditor {
   private final Supplier<String> current;
   private final Function<String, String> normalize;
   private final Consumer<String> apply;
   private final boolean hex;
   private final boolean integer;
   private final List<int[]> bounds = new ArrayList<>();
   private String text = "";
   private String original = "";
   private boolean focused;
   private boolean selected;
   private int cursor;
   private static boolean previewing;

   private ValueEditor(Supplier<String> current, Function<String, String> normalize, Consumer<String> apply, boolean hex, boolean integer) {
      this.current = current;
      this.normalize = normalize;
      this.apply = apply;
      this.hex = hex;
      this.integer = integer;
   }

   public static ValueEditor number(DoubleSupplier current, double min, double max, double step, DoubleConsumer apply) {
      return new ValueEditor(() -> NumericSliderLayout.format(current.getAsDouble(), step), value -> {
         if (!value.matches("-?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)")) {
            return null;
         }

         try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) {
               return null;
            }

            parsed = Math.max(min, Math.min(max, parsed));
            parsed = Math.max(min, Math.min(max, Math.round(parsed / step) * step));
            return NumericSliderLayout.format(parsed, step);
         } catch (NumberFormatException ignored) {
            return null;
         }
      }, value -> apply.accept(Double.parseDouble(value)), false, step == Math.rint(step));
   }

   public static ValueEditor hex(IntSupplier current, IntConsumer apply) {
      return new ValueEditor(
         () -> String.format(Locale.ROOT, "#%06X", current.getAsInt() & 16777215),
         value -> value.matches("#?[0-9a-fA-F]{6}") ? "#" + value.replace("#", "").toUpperCase(Locale.ROOT) : null,
         value -> apply.accept(current.getAsInt() & 0xFF000000 | Integer.parseInt(value.substring(1), 16)),
         true,
         false
      );
   }

   public static boolean isPreviewing() {
      return previewing;
   }

   public boolean isFocused() {
      return this.focused;
   }

   public void beginFrame() {
      this.bounds.clear();
   }

   public String display(int x, int y, int w, int h, SquarePanel.Fill fill) {
      this.bounds.add(new int[]{x, y, w, h});
      fill.rect(x - 3, y - 2, w + 6, h + 4, this.focused ? -265935322 : -434760170);
      if (this.focused) {
         fill.rect(x - 3, y + h + 1, w + 6, 1, -1879069109);
         if (this.selected) {
            fill.rect(x, y, w, h, 1717537467);
         }
      }

      String value = this.focused ? this.text : this.current.get();
      if (this.focused && !this.selected && System.currentTimeMillis() / 500L % 2L == 0L) {
         value = value.substring(0, this.cursor) + "|" + value.substring(this.cursor);
      }

      return value;
   }

   public String display(int x, int y, int w, int h, SquarePanel.Fill fill, ToIntFunction<String> measure) {
      String visible = this.display(x, y, w, h, fill);

      while (!visible.isEmpty() && measure.applyAsInt(visible) > w) {
         visible = visible.substring(1);
      }

      return visible;
   }

   public boolean click(double x, double y) {
      for (int[] b : this.bounds) {
         if (x >= b[0] - 3 && x <= b[0] + b[2] + 3 && y >= b[1] - 2 && y <= b[1] + b[3] + 2) {
            if (!this.focused) {
               this.original = this.current.get();
               this.text = this.original;
            }

            this.focused = this.selected = true;
            this.cursor = this.text.length();
            return true;
         }
      }

      this.commit();
      return false;
   }

   public void commit() {
      if (this.focused) {
         this.focused = false;
         String value = this.normalize.apply(this.text);
         this.apply.accept(value == null ? this.original : value);
      }
   }

   public void cancel() {
      if (this.focused) {
         this.focused = false;
         this.apply.accept(this.original);
      }
   }

   public boolean key(int key, boolean control, Supplier<String> clipboard, Consumer<String> copy) {
      if (!this.focused) {
         return false;
      }

      if (key == 256) {
         this.cancel();
      } else if (key == 257 || key == 335 || key == 258) {
         this.commit();
      } else if (control && key == 65) {
         this.selected = true;
         this.cursor = this.text.length();
      } else if (control && key == 67) {
         if (this.selected) {
            copy.accept(this.text);
         }
      } else if (control && key == 86) {
         this.insert(clipboard.get());
      } else if (control && key == 88) {
         if (this.selected) {
            copy.accept(this.text);
            this.insert("");
         }
      } else if (key != 259 && key != 261) {
         if (key == 263 || key == 262 || key == 268 || key == 269) {
            this.cursor = key == 268 ? 0 : (key == 269 ? this.text.length() : Math.max(0, Math.min(this.text.length(), this.cursor + (key == 263 ? -1 : 1))));
            this.selected = false;
         }
      } else if (this.selected) {
         this.insert("");
      } else if (key == 259 && this.cursor > 0) {
         this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
         this.cursor--;
         this.preview();
      } else if (key == 261 && this.cursor < this.text.length()) {
         this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
         this.preview();
      }

      return true;
   }

   public boolean character(int codepoint) {
      if (!this.focused) {
         return false;
      }

      this.insert(new String(Character.toChars(codepoint)));
      return true;
   }

   private void insert(String value) {
      String next = this.selected ? value : this.text.substring(0, this.cursor) + value + this.text.substring(this.cursor);
      if (next.length() <= (this.hex ? 7 : 24)
         && (this.hex ? next.matches("#?[0-9a-fA-F]*") : next.matches(this.integer ? "-?[0-9]*" : "-?[0-9]*(?:\\.[0-9]*)?"))) {
         this.cursor = this.selected ? value.length() : this.cursor + value.length();
         this.selected = false;
         this.text = next;
         this.preview();
      }
   }

   private void preview() {
      String value = this.normalize.apply(this.text);
      if (value != null) {
         previewing = true;

         try {
            this.apply.accept(value);
         } finally {
            previewing = false;
         }
      }
   }
}
