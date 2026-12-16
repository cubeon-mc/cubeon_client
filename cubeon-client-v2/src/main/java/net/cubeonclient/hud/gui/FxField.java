package net.cubeonclient.hud.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

public final class FxField {
   private final int max;
   private boolean multiline;
   private String text = "";
   private int caret;
   private boolean all;
   private boolean focused;
   private long touched;
   private Consumer<String> onChange;
   private int first;
   private static final List<FxField> ACTIVE = new ArrayList<>();

   public FxField(int maxLength) {
      this.max = Math.max(1, maxLength);
   }

   public FxField multiline() {
      this.multiline = true;
      return this;
   }

   public FxField onChange(Consumer<String> listener) {
      this.onChange = listener;
      return this;
   }

   public String text() {
      return this.text;
   }

   public void set(String value) {
      this.text = value == null ? "" : value;
      this.caret = this.text.length();
      this.all = false;
      this.first = 0;
   }

   public boolean focused() {
      return this.focused;
   }

   public boolean allSelected() {
      return this.all && !this.text.isEmpty();
   }

   public void selectAll() {
      this.all = !this.text.isEmpty();
      this.caret = this.text.length();
      this.touched = Fx.nowNanos();
   }

   public void caretToEnd() {
      this.all = false;
      this.caret = this.text.length();
      this.touched = Fx.nowNanos();
   }

   public void focus(boolean on) {
      this.touched = Fx.nowNanos();
      if (this.focused != on) {
         this.focused = on;
         if (!on) {
            this.all = false;
         }

         ACTIVE.remove(this);
         if (on) {
            ACTIVE.add(this);
         }

         try {
            Minecraft.getInstance().textInputManager().onTextInputFocusChange(this, on);
            if (!on && !ACTIVE.isEmpty()) {
               Minecraft.getInstance().textInputManager().onTextInputFocusChange(ACTIVE.get(ACTIVE.size() - 1), true);
            }
         } catch (RuntimeException var3) {
         }
      }
   }

   public static void releaseAll() {
      for (FxField field : ACTIVE) {
         field.focused = false;
         field.all = false;
      }

      ACTIVE.clear();
   }

   private void changed() {
      this.touched = Fx.nowNanos();
      if (this.onChange != null) {
         this.onChange.accept(this.text);
      }
   }

   private void replaceAll(String value) {
      this.text = value;
      this.caret = this.text.length();
      this.all = false;
      this.first = 0;
   }

   private void insert(String piece) {
      if (piece != null && !piece.isEmpty()) {
         if (this.all) {
            this.replaceAll("");
         }

         int room = this.max - this.text.length();
         if (room > 0) {
            String add = piece;
            if (add.length() > room) {
               int cut = room;
               if (cut > 0 && Character.isHighSurrogate(add.charAt(cut - 1))) {
                  cut--;
               }

               add = add.substring(0, cut);
            }

            if (!add.isEmpty()) {
               this.caret = Math.max(0, Math.min(this.caret, this.text.length()));
               this.text = this.text.substring(0, this.caret) + add + this.text.substring(this.caret);
               this.caret = this.caret + add.length();
               this.changed();
            }
         }
      }
   }

   private String clean(String raw) {
      StringBuilder out = new StringBuilder();
      raw.codePoints().forEach(code -> {
         if (code == 10 && this.multiline) {
            out.append('\n');
         } else if (code == 10 || code == 9) {
            out.append(' ');
         } else if (code >= 32 && code != 127 && code != 167) {
            out.appendCodePoint(code);
         }
      });
      return out.toString();
   }

   public void paste(String raw) {
      if (raw != null) {
         this.insert(this.clean(raw));
      }
   }

   public boolean typed(int codepoint) {
      if (!this.focused || codepoint < 32 || codepoint == 127) {
         return false;
      }

      if (codepoint == 167) {
         return true;
      }

      this.insert(new String(Character.toChars(codepoint)));
      this.touched = Fx.nowNanos();
      return true;
   }

   public boolean key(KeyEvent event) {
      if (!this.focused) {
         return false;
      }

      int code = event.key();
      this.touched = Fx.nowNanos();
      this.caret = Math.max(0, Math.min(this.caret, this.text.length()));
      if (event.isSelectAll()) {
         this.selectAll();
         return true;
      }

      if (event.isPaste()) {
         this.paste(Minecraft.getInstance().keyboardHandler.getClipboard());
         return true;
      }

      if (!event.isCopy() && !event.isCut()) {
         if (code != 42) {
            if (code == 76) {
               if (this.all) {
                  this.replaceAll("");
                  this.changed();
               } else if (this.caret < this.text.length()) {
                  int to = this.text.offsetByCodePoints(this.caret, 1);
                  this.text = this.text.substring(0, this.caret) + this.text.substring(to);
                  this.changed();
               }

               return true;
            } else if (code == 80) {
               if (this.all) {
                  this.caret = 0;
               } else if (this.caret > 0) {
                  this.caret = this.text.offsetByCodePoints(this.caret, -1);
               }

               this.all = false;
               return true;
            } else if (code == 79) {
               if (this.all) {
                  this.caret = this.text.length();
               } else if (this.caret < this.text.length()) {
                  this.caret = this.text.offsetByCodePoints(this.caret, 1);
               }

               this.all = false;
               return true;
            } else if (code == 74) {
               this.caret = 0;
               this.all = false;
               return true;
            } else if (code == 77) {
               this.caret = this.text.length();
               this.all = false;
               return true;
            } else {
               return false;
            }
         } else {
            if (this.all) {
               this.replaceAll("");
               this.changed();
            } else if (this.caret > 0) {
               int from = this.text.offsetByCodePoints(this.caret, -1);
               if ((event.modifiers() & 192) != 0) {
                  from = this.caret;

                  while (from > 0 && Character.isWhitespace(this.text.charAt(from - 1))) {
                     from--;
                  }

                  while (from > 0 && !Character.isWhitespace(this.text.charAt(from - 1))) {
                     from--;
                  }
               }

               this.text = this.text.substring(0, from) + this.text.substring(this.caret);
               this.caret = from;
               this.changed();
            }

            return true;
         }
      } else {
         if (!this.text.isEmpty()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.text);
         }

         if (event.isCut() && !this.text.isEmpty()) {
            this.replaceAll("");
            this.changed();
         }

         return true;
      }
   }

   private static int startToFit(String s, int from, int to, float px, int max) {
      if (from < to && Fx.textW(s.substring(from, to), px, false) > max) {
         int lo = 0;
         int hi = s.codePointCount(from, to);

         while (hi - lo > 1) {
            int mid = lo + hi >>> 1;
            if (Fx.textW(s.substring(s.offsetByCodePoints(from, mid), to), px, false) > max) {
               lo = mid;
            } else {
               hi = mid;
            }
         }

         return s.offsetByCodePoints(from, hi);
      } else {
         return from;
      }
   }

   private static int endToFit(String s, float px, int max) {
      int length = s.length();
      if (length != 0 && Fx.textW(s, px, false) > max) {
         int lo = 1;
         int hi = s.codePointCount(0, length);

         while (hi - lo > 1) {
            int mid = lo + hi >>> 1;
            if (Fx.textW(s.substring(0, s.offsetByCodePoints(0, mid)), px, false) <= max) {
               lo = mid;
            } else {
               hi = mid;
            }
         }

         return s.offsetByCodePoints(0, Math.min(lo, hi));
      } else {
         return length;
      }
   }

   private boolean caretOn() {
      return (Fx.nowNanos() - this.touched) / 500000000L % 2L == 0L;
   }

   public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean focused, boolean hover, Object key) {
      float lit = Fx.anim(key, focused, 120);
      int rest = hover ? Fx.PLATE_LINE_HOT : Fx.CARD_BORDER;
      Fx.box(g, x, y, w, h, 8, Fx.PANEL, Fx.mix(rest, 0xFF46BA34, lit));
   }

   public void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, String hint, boolean hover, float px) {
      box(g, x, y, w, h, this.focused, hover, this);
      this.drawText(g, x + 12, y, w - 24, h, hint, px, -1);
   }

   public void drawText(GuiGraphicsExtractor g, int x, int y, int w, int h, String hint, float px, int color) {
      float mid = y + h / 2.0F;
      int caretH = Math.round(px * 1.3F);
      int caretY = y + (h - caretH) / 2;
      if (this.text.isEmpty()) {
         if (hint != null) {
            Fx.text(g, Fx.fit(hint, w, px, false), x, mid, px, false, -6052957);
         }

         if (this.focused && this.caretOn()) {
            Fx.rect(g, x, caretY, 1, caretH, -1);
         }
      } else {
         String shown = this.text.replace('\n', ' ');
         this.caret = Math.max(0, Math.min(this.caret, shown.length()));
         if (!this.focused) {
            this.first = 0;
         } else {
            if (this.first > this.caret) {
               this.first = this.caret;
            }

            this.first = Math.max(0, Math.min(this.first, shown.length()));
            this.first = startToFit(shown, this.first, this.caret, px, w - 2);
         }

         String visible = shown.substring(this.first);
         visible = visible.substring(0, endToFit(visible, px, w));
         int visibleW = Fx.textW(visible, px, false);
         if (this.focused && this.allSelected()) {
            Fx.round(g, x - 4, caretY - 2, Math.min(w, visibleW) + 8, caretH + 4, 5, Fx.alpha(Fx.GREEN, 115));
         }

         Fx.text(g, visible, x, mid, px, false, color);
         if (this.focused && !this.allSelected() && this.caretOn()) {
            int before = Math.max(0, Math.min(visible.length(), this.caret - this.first));
            Fx.rect(g, x + Fx.textW(visible.substring(0, before), px, false), caretY, 1, caretH, -1);
         }
      }
   }
}
