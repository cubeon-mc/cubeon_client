package net.cubeonclient.hud.gui;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.render.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

public final class FxRows {
   public static final int ROW_H = 42;
   private static final int PAD = 16;
   private static final float LABEL_PX = 15.0F;
   private static final Map<String, String> LABELS = Map.ofEntries(
      Map.entry("hud_scale", "Size"),
      Map.entry("background_fps", "Limit FPS when tabbed out"),
      Map.entry("background_fps_limit", "FPS limit when tabbed out"),
      Map.entry("show_hud", "Show info box"),
      Map.entry("look_dir_color", "Direction line color"),
      Map.entry("threshold_mode", "Warn by"),
      Map.entry("absolute_threshold", "Warn below (uses left)"),
      Map.entry("percent_threshold", "Warn below (%)"),
      Map.entry("custom_time", "Time of day"),
      Map.entry("multiplier", "Particle amount"),
      Map.entry("blur_algorithm", "Blur style"),
      Map.entry("refresh_rate_scaling", "Match monitor refresh rate"),
      Map.entry("menu_scale", "Menu size"),
      Map.entry("menu_blur", "Blur behind menu"),
      Map.entry("menu_dim", "Menu dim"),
      Map.entry("menu_background", "Menu background picture"),
      Map.entry("menu_sounds", "Menu sounds"),
      Map.entry("title_animation", "Title screen animation"),
      Map.entry("tooltips", "Tooltips"),
      Map.entry("show_discord_banner", "Show Discord banner"),
      Map.entry("show_in_chat", "Show HUD while chatting"),
      Map.entry("show_in_inventory", "Show HUD in inventories"),
      Map.entry("alignment_guides", "Alignment guides"),
      Map.entry("snapping", "Snap to grid"),
      Map.entry("snap_distance", "Grid size")
   );
   private static final Map<String, String> OPTIONS = Map.of("Mb", "MB", "24h Seconds", "24h + seconds", "12h Seconds", "12h + seconds");
   private static final Set<String> CAPITALS = Set.of(
      "fps", "hud", "cps", "tps", "gg", "xyz", "rgb", "mb", "gb", "id", "gui", "pvp", "ui", "afk", "hp", "tnt", "xp", "ip", "f3", "waila", "ms"
   );

   private FxRows() {
   }

   public static void forget(Collection<?> edited) {
      Set<Object> theirs = Collections.newSetFromMap(new IdentityHashMap<>());
      theirs.addAll((Collection<? extends Object>)edited);
      Predicate<Object> kept = key -> theirs.contains(key) || key instanceof FxRows.Part part && theirs.contains(part.key());
      Fx.forget(kept);
      Motion.forget(kept);
   }

   public static String sentence(String text) {
      if (text != null && !text.isEmpty()) {
         String[] words = text.trim().split("\\s+");
         StringBuilder out = new StringBuilder();

         for (int i = 0; i < words.length; i++) {
            String word = words[i];
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.equals("colour")) {
               lower = "color";
            } else if (lower.equals("colours")) {
               lower = "colors";
            }

            boolean plain = word.chars().allMatch(Character::isLetter);
            String shown;
            if (CAPITALS.contains(lower)) {
               shown = lower.toUpperCase(Locale.ROOT);
            } else if (!plain) {
               shown = word;
            } else if (i == 0) {
               shown = Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
            } else {
               shown = lower;
            }

            if (i > 0) {
               out.append(' ');
            }

            out.append(shown);
         }

         return out.toString();
      } else {
         return "";
      }
   }

   public static String label(String settingKey, String displayName) {
      String fixed = settingKey == null ? null : LABELS.get(settingKey.toLowerCase(Locale.ROOT));
      return fixed != null ? fixed : sentence(pretty(displayName));
   }

   public static String option(String value) {
      if (value == null) {
         return "";
      }

      String fixed = OPTIONS.get(value);
      return fixed != null ? fixed : sentence(pretty(value));
   }

   public static String pretty(String name) {
      return Theme.formatSettingName(name);
   }

   public static final class ColorRow extends FxRows.Row {
      private static final int SV_W = 208;
      private static final int SV_H = 104;
      private static final int BAR_H = 12;
      private static final int OPEN_EXTRA = 170;
      private static final int HEX_W = 92;
      private final Supplier<Color> get;
      private final Consumer<Color> set;
      private final FxField hex = new FxField(9);
      private boolean open;
      private int dragging;
      private float hue = -1.0F;
      private float sat;
      private float val;
      private boolean opacityBar = true;

      public ColorRow(String label, Supplier<Color> get, Consumer<Color> set) {
         super(label);
         this.get = get;
         this.set = set;
      }

      public FxRows.ColorRow solid() {
         this.opacityBar = false;
         return this;
      }

      private float opened() {
         return this.glide("open", this.open ? 1.0F : 0.0F);
      }

      private int openExtra() {
         return this.opacityBar ? 170 : 146;
      }

      @Override
      public int height() {
         return 42 + Math.round(this.openExtra() * this.opened());
      }

      @Override
      protected boolean wholeRow() {
         return true;
      }

      private void sync() {
         Color c = this.get.get();
         float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
         int now = Color.HSBtoRGB(Math.max(0.0F, this.hue), this.sat, this.val) & 16777215;
         if (this.hue < 0.0F || now != (c.getRGB() & 16777215)) {
            this.hue = hsb[0];
            this.sat = hsb[1];
            this.val = hsb[2];
         }
      }

      private int svX() {
         return this.right() - 208;
      }

      private int svY() {
         return this.y + 42 + 4;
      }

      private int hueY() {
         return this.svY() + 104 + 12;
      }

      private int alphaY() {
         return this.hueY() + 12 + 12;
      }

      private int hexX() {
         return this.right() - 34 - 92;
      }

      private static String code(Color c) {
         return c.getAlpha() < 255
            ? String.format(Locale.ROOT, "#%02X%06X", c.getAlpha(), c.getRGB() & 16777215)
            : String.format(Locale.ROOT, "#%06X", c.getRGB() & 16777215);
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         Color c = this.get.get();
         int rgb = 0xFF000000 | c.getRGB() & 16777215;
         this.label(g, this.w - 32 - 150);
         Fx.box(g, this.right() - 24, this.y + 9, 24, 24, 7, rgb, Fx.PLATE_LINE_HOT);
         if (this.hex.focused()) {
            FxField.box(g, this.hexX(), this.y + 7, 92, 28, true, false, this.part("hex"));
            this.hex.drawText(g, this.hexX() + 8, this.y + 7, 76, 28, "#RRGGBB", 14.0F, -1);
         } else {
            boolean over = Fx.in(mx, my, this.hexX(), this.y + 7, 92, 28);
            Fx.textRightTabular(g, code(c), this.right() - 34, this.y + 21.0F, 14.0F, false, over ? -1 : -2236963);
         }

         float o = this.opened();
         if (!(o <= 0.01F)) {
            this.sync();
            boolean moving = o < 0.999F;
            if (moving) {
               Fx.clip(g, this.x, this.y + 42, this.w, this.height() - 42);
            }

            int sx = this.svX();
            int sy = this.svY();
            Fx.rect(g, sx, sy, 208, 104, 0xFF000000 | Color.HSBtoRGB(this.hue, 1.0F, 1.0F));
            Fx.stretched(g, Fx.RAMP_WHITE, sx, sy, 208, 104, -1);
            Fx.gradient(g, sx, sy, 208, 104, 0, -16777216);
            int kx = sx + Math.round(this.sat * 208.0F);
            int ky = sy + Math.round((1.0F - this.val) * 104.0F);
            Fx.circle(g, kx, ky, 7, -1);
            Fx.circle(g, kx, ky, 5, rgb);
            int hy = this.hueY();
            Fx.stretched(g, Fx.HUE, sx, hy, 208, 12, -1);
            int hx = sx + Math.round(this.hue * 208.0F);
            Fx.round(g, hx - 3, hy - 3, 6, 18, 3, -1);
            Fx.text(g, "Color", this.x + 16, sy + 10, 13.0F, false, -6643544);
            Fx.text(g, "Hue", this.x + 16, hy + 6.0F, 13.0F, false, -6643544);
            if (this.opacityBar) {
               int ay = this.alphaY();
               Fx.rect(g, sx, ay, 208, 12, rgb);
               Fx.stretched(g, Fx.RAMP_WHITE, sx, ay, 208, 12, Fx.CHIP);
               int ax = sx + Math.round(c.getAlpha() / 255.0F * 208.0F);
               Fx.round(g, ax - 3, ay - 3, 6, 18, 3, -1);
               Fx.text(g, "Opacity", this.x + 16, ay + 6.0F, 13.0F, false, -6643544);
               Fx.textRightTabular(g, Math.round(c.getAlpha() / 255.0F * 100.0F) + "%", sx - 14, ay + 6.0F, 13.0F, false, -2236963);
            }

            if (moving) {
               Fx.unclip(g);
            }
         }
      }

      private void pick(int mx, int my) {
         Color old = this.get.get();
         int alpha = old.getAlpha();
         if (this.dragging == 1) {
            this.sat = Math.max(0.0F, Math.min(1.0F, (mx - this.svX()) / 208.0F));
            this.val = 1.0F - Math.max(0.0F, Math.min(1.0F, (my - this.svY()) / 104.0F));
         } else if (this.dragging == 2) {
            this.hue = Math.max(0.0F, Math.min(0.999F, (mx - this.svX()) / 208.0F));
         } else {
            if (this.dragging != 3) {
               return;
            }

            alpha = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, (mx - this.svX()) / 208.0F)));
         }

         int rgb = Color.HSBtoRGB(this.hue, this.sat, this.val);
         this.set.accept(new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha));
      }

      private void commitHex() {
         if (this.hex.focused()) {
            String typed = this.hex.text().trim().replace("#", "");
            this.hex.focus(false);

            try {
               if (typed.length() == 6) {
                  int rgb = Integer.parseInt(typed, 16);
                  this.set.accept(new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, this.get.get().getAlpha()));
               } else if (typed.length() == 8) {
                  long argb = Long.parseLong(typed, 16);
                  this.set.accept(new Color((int)(argb >> 16 & 255L), (int)(argb >> 8 & 255L), (int)(argb & 255L), (int)(argb >> 24 & 255L)));
               }
            } catch (NumberFormatException var4) {
            }

            this.hue = -1.0F;
         }
      }

      @Override
      public boolean click(int mx, int my, int button) {
         if (Fx.in(mx, my, this.hexX(), this.y + 7, 92, 28)) {
            if (!this.hex.focused()) {
               this.hex.set(code(this.get.get()));
               this.hex.focus(true);
               this.hex.selectAll();
            }

            return true;
         } else {
            this.commitHex();
            if (Fx.in(mx, my, this.x, this.y, this.w, 42)) {
               this.open = !this.open;
               MenuShell.click();
               return true;
            }

            if (!this.open) {
               return false;
            }

            this.sync();
            if (Fx.in(mx, my, this.svX() - 6, this.svY() - 6, 220, 114)) {
               this.dragging = 1;
            } else if (Fx.in(mx, my, this.svX() - 6, this.hueY() - 6, 220, 24)) {
               this.dragging = 2;
            } else {
               if (!this.opacityBar || !Fx.in(mx, my, this.svX() - 6, this.alphaY() - 6, 220, 24)) {
                  return Fx.in(mx, my, this.x, this.y, this.w, this.height());
               }

               this.dragging = 3;
            }

            this.pick(mx, my);
            return true;
         }
      }

      @Override
      public void drag(int mx, int my) {
         this.pick(mx, my);
      }

      @Override
      public void release() {
         this.dragging = 0;
      }

      @Override
      public boolean capturesKeys() {
         return this.hex.focused();
      }

      @Override
      public boolean key(KeyEvent event) {
         if (!this.hex.focused()) {
            return false;
         }

         int code = event.key();
         if (code == 41) {
            this.hex.focus(false);
         } else if (code != 40 && code != 88) {
            this.hex.key(event);
         } else {
            this.commitHex();
         }

         return true;
      }

      @Override
      public boolean typed(int codepoint) {
         if (!this.hex.focused()) {
            return false;
         }

         boolean digit = codepoint >= 48 && codepoint <= 57 || codepoint >= 97 && codepoint <= 102 || codepoint >= 65 && codepoint <= 70 || codepoint == 35;
         if (digit) {
            this.hex.typed(Character.toUpperCase(codepoint));
         }

         return true;
      }

      @Override
      public void blur() {
         this.commitHex();
      }
   }

   public static final class KeyRow extends FxRows.Row {
      private static final int FIELD_W = 150;
      private final IntSupplier key;
      private final IntSupplier mods;
      private final BiConsumer<Integer, Integer> set;
      private boolean listening;
      private boolean mouseAllowed;
      private long listenStart;
      private int heldModifier;
      private Supplier<String> note;
      private String noteText = "";
      private long noteAt;
      private int noteCode;
      private int noteModifiers;

      public KeyRow(String label, IntSupplier key, IntSupplier mods, BiConsumer<Integer, Integer> set) {
         super(label);
         this.key = key;
         this.mods = mods;
         this.set = set;
      }

      public FxRows.KeyRow note(Supplier<String> note) {
         this.note = note;
         return this;
      }

      private String noteFor(int code, int modifiers) {
         if (this.note != null && code != 0) {
            long now = Fx.nowNanos();
            if (code != this.noteCode || modifiers != this.noteModifiers || now - this.noteAt > 500000000L || now < this.noteAt) {
               this.noteCode = code;
               this.noteModifiers = modifiers;
               this.noteAt = now;
               String text = this.note.get();
               this.noteText = text == null ? "" : text;
            }

            return this.noteText;
         } else {
            return "";
         }
      }

      private static boolean modifierKey(int code) {
         return code == 225 || code == 229 || code == 224 || code == 228 || code == 226 || code == 230;
      }

      public FxRows.KeyRow allowMouse() {
         this.mouseAllowed = true;
         return this;
      }

      public static String keyName(int keyCode, int modifiers) {
         if (keyCode == 0) {
            return "Not set";
         }

         StringBuilder name = new StringBuilder();
         if ((modifiers & 192) != 0) {
            name.append("Ctrl + ");
         }

         if ((modifiers & 768) != 0) {
            name.append("Alt + ");
         }

         if ((modifiers & 3) != 0) {
            name.append("Shift + ");
         }

         if (GameplayInput.isMouseCode(keyCode)) {
            int button = -keyCode - 1;
            if (button == 1) {
               name.append("Left click");
            } else if (button == 3) {
               name.append("Right click");
            } else if (button == 2) {
               name.append("Middle click");
            } else {
               name.append("Mouse ").append(button);
            }

            return name.toString();
         } else {
            try {
               name.append(Type.KEYBOARD.getOrCreate(keyCode).getDisplayName().getString());
            } catch (Exception e) {
               name.append("Key ").append(keyCode);
            }

            return name.toString();
         }
      }

      private int fieldX() {
         return this.right() - 150;
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         int bx = this.fieldX();
         int code = this.key.getAsInt();
         int labelRoom = bx - this.x - 16 - 12;
         String shared = this.listening ? "" : this.noteFor(code, this.mods.getAsInt());
         if (!shared.isEmpty()) {
            int labelW = Fx.textW(this.label, 15.0F, false);
            String shown = Fx.fit(shared, Math.max(0, labelRoom - labelW - 16), 12.0F, false);
            Fx.textRight(g, shown, bx - 12, this.y + 21.0F, 12.0F, false, 0xFF46BA34);
            labelRoom -= Fx.textW(shown, 12.0F, false) + 12;
         }

         this.label(g, labelRoom);
         boolean hover = Fx.in(mx, my, bx, this.y + 6, 150, 30);
         int border = hover ? Fx.PLATE_LINE_HOT : Fx.CARD_BORDER;
         if (this.listening) {
            float wave = 0.5F + 0.5F * (float)Math.sin((Fx.nowNanos() - this.listenStart) / 1.0E9 * 5.0);
            border = Fx.mix(0xFF46BA34, Fx.PLATE_LINE_HOT, wave);
         }

         Fx.box(g, bx, this.y + 6, 150, 30, 8, Fx.PANEL, border);
         boolean clear = !this.listening && code != 0;
         String text = this.listening ? "Press a key…" : keyName(code, this.mods.getAsInt());
         int color = code == 0 && !this.listening ? -6052957 : -1;
         int room = 134 - (clear ? 22 : 0);
         if (this.listening && this.mouseAllowed) {
            Fx.textCentered(g, "Press a key", bx + 75.0F, this.y + 14, 12.0F, false, color);
            Fx.textCentered(g, "or mouse button", bx + 75.0F, this.y + 28, 12.0F, false, color);
         } else {
            Fx.textCentered(g, Fx.fit(text, room, 14.0F, false), bx + (150 - (clear ? 22 : 0)) / 2.0F, this.y + 21.0F, 14.0F, false, color);
         }

         if (clear) {
            boolean over = Fx.in(mx, my, bx + 150 - 28, this.y + 6, 28, 30);
            Fx.icon(g, "\ue5cd", bx + 150 - 15, this.y + 21.0F, 14.0F, over ? -1 : -6643544);
         }
      }

      @Override
      public boolean click(int mx, int my, int button) {
         if (!this.listening || !this.mouseAllowed || button != 2 && button < 4) {
            int bx = this.fieldX();
            if (!Fx.in(mx, my, bx, this.y + 6, 150, 30)) {
               this.listening = false;
               return false;
            }

            boolean onClear = !this.listening && this.key.getAsInt() != 0 && mx >= bx + 150 - 28;
            if (button != 3 && !onClear) {
               this.listening = true;
               this.heldModifier = 0;
               this.listenStart = Fx.nowNanos();
            } else {
               this.listening = false;
               this.set.accept(0, 0);
            }

            MenuShell.click();
            return true;
         } else {
            this.listening = false;
            this.heldModifier = 0;
            this.set.accept(GameplayInput.mouseCode(button), 0);
            MenuShell.click();
            return true;
         }
      }

      @Override
      public boolean capturesKeys() {
         return this.listening;
      }

      @Override
      public void blur() {
         this.listening = false;
         this.heldModifier = 0;
      }

      @Override
      public boolean key(KeyEvent event) {
         if (!this.listening) {
            return false;
         } else {
            int code = event.key();
            if (code == 41) {
               this.listening = false;
               this.heldModifier = 0;
               return true;
            } else if (!GameplayInput.isKeyboardCode(code)) {
               return true;
            } else if (modifierKey(code)) {
               this.heldModifier = code;
               return true;
            } else {
               int m = event.modifiers() & 963;
               this.listening = false;
               this.heldModifier = 0;
               this.set.accept(code, m);
               return true;
            }
         }
      }

      @Override
      public boolean keyUp(KeyEvent event) {
         if (this.listening && this.heldModifier != 0 && event.key() == this.heldModifier) {
            this.listening = false;
            this.heldModifier = 0;
            this.set.accept(event.key(), 0);
            return true;
         } else {
            return false;
         }
      }
   }

   public static final class ModeRow extends FxRows.Row {
      private final String[] modes;
      private final Supplier<String> get;
      private final Consumer<String> set;
      private final String[] labels;
      private final int[] widths;
      private int total;
      private long measuredAt = Long.MIN_VALUE;

      public ModeRow(String label, String[] modes, Supplier<String> get, Consumer<String> set) {
         super(label);
         this.modes = modes;
         this.get = get;
         this.set = set;
         this.labels = new String[modes.length];

         for (int i = 0; i < modes.length; i++) {
            this.labels[i] = FxRows.option(modes[i]);
         }

         this.widths = new int[modes.length];
      }

      private void measure() {
         long now = Fx.nowNanos();
         if (now != this.measuredAt) {
            this.measuredAt = now;
            this.total = 6 + 3 * (this.modes.length - 1);

            for (int i = 0; i < this.modes.length; i++) {
               this.widths[i] = Fx.textW(this.labels[i], 14.0F, false) + 32;
               this.total = this.total + this.widths[i];
            }
         }
      }

      private int segW(int index) {
         this.measure();
         return this.widths[index];
      }

      private int totalW() {
         this.measure();
         return this.total;
      }

      private boolean segmented() {
         return this.modes.length <= 4 && this.totalW() <= this.w - 32 - 150;
      }

      private String labelOf(String value) {
         for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i].equals(value)) {
               return this.labels[i];
            }
         }

         return FxRows.option(value);
      }

      @Override
      protected boolean wholeRow() {
         return !this.segmented();
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         String value = this.get.get();
         if (this.segmented()) {
            int total = this.totalW();
            int bx = this.right() - total;
            this.label(g, bx - this.x - 16 - 12);
            Fx.box(g, bx, this.y + 5, total, 32, 10, Fx.PANEL, Fx.CARD_BORDER);
            int onX = -1;
            int onW = 0;
            int sx = bx + 3;

            for (int i = 0; i < this.modes.length; i++) {
               int sw = this.segW(i);
               if (this.modes[i].equals(value)) {
                  onX = sx - bx;
                  onW = sw;
               }

               sx += sw + 3;
            }

            if (onX >= 0) {
               float px = this.glide("pill-x", onX);
               float pw = this.glide("pill-w", onW);
               int whole = (int)Math.floor(px);
               Motion.shift(g, px - whole, 0.0F);
               MenuShell.drawRailBox(g, bx + whole, this.y + 8, Math.round(pw), 26, 7);
               Motion.unshift(g);
            }

            sx = bx + 3;

            for (int i = 0; i < this.modes.length; i++) {
               String mode = this.modes[i];
               int sw = this.segW(i);
               boolean on = mode.equals(value);
               boolean hover = Fx.in(mx, my, sx, this.y + 8, sw, 26);
               if (!on) {
                  MenuShell.lift(g, sx, this.y + 8, sw, 26, 7, this.part(mode), hover);
               }

               Fx.textCentered(g, this.labels[i], sx + sw / 2.0F, this.y + 21.0F, 14.0F, false, on ? -1 : -4671304);
               sx += sw + 3;
            }
         } else {
            int bw = 210;
            int bx = this.right() - bw;
            this.label(g, bx - this.x - 16 - 12);
            Fx.box(g, bx, this.y + 6, bw, 30, 8, Fx.PANEL, Fx.CARD_BORDER);
            Fx.icon(g, "\ue5cb", bx + 15, this.y + 21.0F, 18.0F, Fx.in(mx, my, bx, this.y + 6, 30, 30) ? -1 : -6052957);
            Fx.icon(g, "\ue5cc", bx + bw - 15, this.y + 21.0F, 18.0F, Fx.in(mx, my, bx + bw - 30, this.y + 6, 30, 30) ? -1 : -6052957);
            Fx.textCentered(g, Fx.fit(value == null ? "" : this.labelOf(value), bw - 64, 14.0F, false), bx + bw / 2.0F, this.y + 21.0F, 14.0F, false, -1);
         }
      }

      private void step(int direction) {
         String value = this.get.get();
         int index = 0;

         for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i].equals(value)) {
               index = i;
            }
         }

         this.set.accept(this.modes[Math.floorMod(index + direction, this.modes.length)]);
      }

      @Override
      public boolean click(int mx, int my, int button) {
         if (this.modes.length == 0 || !Fx.in(mx, my, this.x, this.y, this.w, 42)) {
            return false;
         }

         if (button != 1 && button != 3) {
            return false;
         }

         if (this.segmented()) {
            int sx = this.right() - this.totalW() + 3;

            for (int i = 0; i < this.modes.length; i++) {
               String mode = this.modes[i];
               int sw = this.segW(i);
               if (Fx.in(mx, my, sx, this.y + 5, sw, 32)) {
                  if (!mode.equals(this.get.get())) {
                     this.set.accept(mode);
                     MenuShell.click();
                  }

                  return true;
               }

               sx += sw + 3;
            }

            return false;
         } else {
            int bx = this.right() - 210;
            boolean back = mx >= bx && mx < bx + 34 || button == 3;
            this.step(back ? -1 : 1);
            MenuShell.click();
            return true;
         }
      }
   }

   private record Part(Object key, String part) {
   }

   public abstract static class Row {
      protected final String label;
      protected int x;
      protected int y;
      protected int w;
      protected Object key;
      private BooleanSupplier visible = () -> true;
      private final Map<String, FxRows.Part> parts = new HashMap<>(8);
      private final Set<String> settled = new HashSet<>(4);
      private String description = "";

      protected Row(String label) {
         this.label = label;
         this.key = label;
      }

      public FxRows.Row visibleWhen(BooleanSupplier check) {
         this.visible = check;
         return this;
      }

      public FxRows.Row keyed(Object stable) {
         if (stable != null) {
            this.key = stable;
            this.parts.clear();
         }

         return this;
      }

      final FxRows.Part part(String name) {
         FxRows.Part id = this.parts.get(name);
         if (id == null) {
            id = new FxRows.Part(this.key, name);
            this.parts.put(name, id);
         }

         return id;
      }

      public boolean isVisible() {
         return this.visible.getAsBoolean();
      }

      protected float glide(String part, float target) {
         FxRows.Part id = this.part(part);
         if (this.settled.add(part)) {
            Motion.snap(id, target);
         }

         return Motion.glide(id, target, 160);
      }

      public FxRows.Row describe(String text) {
         this.description = text == null ? "" : text;
         return this;
      }

      public String description() {
         return this.description;
      }

      public int height() {
         return 42;
      }

      protected boolean wholeRow() {
         return false;
      }

      final void place(int x, int y, int w) {
         this.x = x;
         this.y = y;
         this.w = w;
      }

      protected void label(GuiGraphicsExtractor g, int maxWidth) {
         Fx.text(g, Fx.fit(this.label, maxWidth, 15.0F, false), this.x + 16, this.y + 21.0F, 15.0F, false, -1);
      }

      protected int right() {
         return this.x + this.w - 16;
      }

      public abstract void draw(GuiGraphicsExtractor var1, int var2, int var3);

      public boolean click(int mx, int my, int button) {
         return false;
      }

      public void drag(int mx, int my) {
      }

      public void release() {
      }

      public boolean capturesKeys() {
         return false;
      }

      public boolean key(KeyEvent event) {
         return false;
      }

      public boolean keyUp(KeyEvent event) {
         return false;
      }

      public boolean typed(int codepoint) {
         return false;
      }

      public void blur() {
      }
   }

   public static final class Section {
      public final String title;
      public final List<FxRows.Row> rows = new ArrayList<>();

      public Section(String title) {
         this.title = title;
      }

      public FxRows.Section add(FxRows.Row row) {
         this.rows.add(row);
         return this;
      }

      private static float shown(FxRows.Row row) {
         return row.glide("row", row.isVisible() ? 1.0F : 0.0F);
      }

      private static int shownHeight(FxRows.Row row) {
         float v = shown(row);
         return v <= 0.001F ? 0 : Math.round(row.height() * v);
      }

      public int height() {
         int h = 28;

         for (FxRows.Row row : this.rows) {
            h += shownHeight(row);
         }

         return h;
      }

      public void draw(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my) {
         Fx.text(g, this.title, x + 4, y + 8, 16.0F, true, -1);
         int cardY = y + 26;
         Fx.box(g, x, cardY, w, this.height() - 26, 14, Fx.CARD, Fx.CARD_BORDER);
         int ry = cardY + 1;
         boolean first = true;

         for (FxRows.Row row : this.rows) {
            int h = shownHeight(row);
            if (h > 0) {
               if (!first) {
                  Fx.rect(g, x + 1, ry, w - 2, 1, Fx.CARD_BORDER);
               }

               first = false;
               row.place(x, ry, w);
               boolean partly = h < row.height();
               if (partly) {
                  Fx.clip(g, x, ry, w, h);
               }

               if (row.wholeRow()) {
                  float t = Fx.anim(row.part("hover"), Fx.in(mx, my, x, ry, w, 42), 120);
                  if (t > 0.01F) {
                     Fx.round(g, x + 3, ry + 3, w - 6, 37, 9, Fx.alpha(-1, Math.round(9.0F * t)));
                  }
               }

               row.draw(g, mx, my);
               if (partly) {
                  Fx.unclip(g);
               }

               ry += h;
            }
         }
      }

      private List<FxRows.Row> live() {
         List<FxRows.Row> out = new ArrayList<>();

         for (FxRows.Row row : this.rows) {
            if (row.isVisible()) {
               out.add(row);
            }
         }

         return out;
      }

      public boolean click(int mx, int my, int button) {
         if (button != 1 && button != 3) {
            for (FxRows.Row row : this.live()) {
               if (row.capturesKeys() && row.click(mx, my, button)) {
                  return true;
               }
            }
         }

         boolean used = false;

         for (FxRows.Row row : this.live()) {
            if (!used && row.click(mx, my, button)) {
               used = true;
            } else if (!Fx.in(mx, my, row.x, row.y, row.w, row.height())) {
               row.blur();
            }
         }

         return used;
      }

      public void drag(int mx, int my) {
         for (FxRows.Row row : this.rows) {
            row.drag(mx, my);
         }
      }

      public void release() {
         for (FxRows.Row row : this.rows) {
            row.release();
         }
      }

      public void blur() {
         for (FxRows.Row row : this.rows) {
            row.blur();
         }
      }

      public boolean capturesKeys() {
         for (FxRows.Row row : this.rows) {
            if (row.capturesKeys()) {
               return true;
            }
         }

         return false;
      }

      public FxRows.Row hovered(int mx, int my) {
         for (FxRows.Row row : this.live()) {
            if (Fx.in(mx, my, row.x, row.y, row.w, 42) && !row.description().isEmpty()) {
               return row;
            }
         }

         return null;
      }

      public boolean key(KeyEvent event) {
         for (FxRows.Row row : this.rows) {
            if (row.capturesKeys() && row.key(event)) {
               return true;
            }
         }

         return false;
      }

      public boolean typed(int codepoint) {
         for (FxRows.Row row : this.rows) {
            if (row.typed(codepoint)) {
               return true;
            }
         }

         return false;
      }

      public boolean keyUp(KeyEvent event) {
         for (FxRows.Row row : this.rows) {
            if (row.capturesKeys() && row.keyUp(event)) {
               return true;
            }
         }

         return false;
      }
   }

   public static final class SliderRow extends FxRows.Row {
      private final double min;
      private final double max;
      private final double step;
      private final DoubleSupplier get;
      private final DoubleConsumer set;
      private boolean dragging;
      private double hundred;
      private double percentStep = 1.0;
      private boolean whole;
      private FxField edit;

      public SliderRow(String label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set) {
         super(label);
         this.min = min;
         this.max = max;
         this.step = step <= 0.0 ? 1.0 : step;
         this.get = get;
         this.set = set;
      }

      public FxRows.SliderRow percent(double hundred, double stepPercent, boolean wholeValues) {
         this.hundred = hundred;
         this.percentStep = stepPercent <= 0.0 ? 1.0 : stepPercent;
         this.whole = wholeValues;
         return this;
      }

      private int trackW() {
         return Math.min(200, Math.max(90, Math.round(this.w * 0.36F)));
      }

      private int trackX() {
         return this.right() - 56 - 14 - this.trackW();
      }

      private boolean editing() {
         return this.edit != null && this.edit.focused();
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         this.label(g, this.trackX() - this.x - 16 - 12);
         double value = this.get.getAsDouble();
         float t = this.max > this.min ? (float)Math.max(0.0, Math.min(1.0, (value - this.min) / (this.max - this.min))) : 0.0F;
         int cy = this.y + 21;
         boolean near = this.dragging || Fx.in(mx, my, this.trackX() - 10, this.y, this.trackW() + 20, 42);
         float hover = Fx.anim(this.part("knob"), near, 120);
         Fx.slider(g, this.trackX(), cy, this.trackW(), t, hover);
         int bx = this.right() - 56;
         if (this.editing()) {
            FxField.box(g, bx, this.y + 7, 56, 28, true, false, this.part("box"));
            this.edit.drawText(g, bx + 6, this.y + 7, 44, 28, null, 14.0F, -1);
         } else {
            FxField.box(g, bx, this.y + 7, 56, 28, false, Fx.in(mx, my, bx, this.y + 7, 56, 28), this.part("box"));
            Fx.textCenteredTabular(g, this.format(value), bx + 28, this.y + 21.0F, 14.0F, false, -1);
         }
      }

      private String number(double value) {
         if (this.hundred > 0.0) {
            return String.valueOf(Math.round(value / this.hundred * 100.0));
         } else if (this.step >= 1.0 && Math.abs(value - Math.rint(value)) < 1.0E-6) {
            return String.valueOf((long)Math.rint(value));
         } else if (this.step >= 0.1) {
            return String.format(Locale.ROOT, "%.1f", value);
         } else {
            return this.step >= 0.01 ? String.format(Locale.ROOT, "%.2f", value) : String.format(Locale.ROOT, this.step >= 0.001 ? "%.3f" : "%.4f", value);
         }
      }

      private String format(double value) {
         return this.hundred > 0.0 ? this.number(value) + "%" : this.number(value);
      }

      private void store(double value) {
         if (this.whole) {
            value = Math.rint(value);
         }

         this.set.accept(Math.max(this.min, Math.min(this.max, value)));
      }

      private void update(int mx) {
         double t = Fx.sliderValue(mx, this.trackX(), this.trackW());
         double value = this.min + (this.max - this.min) * t;
         if (this.hundred > 0.0) {
            value = Math.round(value / this.hundred * 100.0 / this.percentStep) * this.percentStep / 100.0 * this.hundred;
         } else {
            value = Math.round(value / this.step) * this.step;
         }

         this.store(value);
      }

      private void commit() {
         if (this.edit != null && this.edit.focused()) {
            String typed = this.edit.text().trim().replace(',', '.').replace("%", "");
            this.edit.focus(false);

            try {
               double n = Double.parseDouble(typed);
               if (!Double.isNaN(n) && !Double.isInfinite(n)) {
                  this.store(this.hundred > 0.0 ? n / 100.0 * this.hundred : n);
               }
            } catch (NumberFormatException var4) {
            }
         }
      }

      @Override
      public boolean click(int mx, int my, int button) {
         if (button != 1) {
            return false;
         }

         if (Fx.in(mx, my, this.right() - 56, this.y + 7, 56, 28)) {
            if (this.edit == null) {
               this.edit = new FxField(8);
            }

            this.edit.set(this.number(this.get.getAsDouble()));
            this.edit.focus(true);
            this.edit.selectAll();
            return true;
         } else {
            this.commit();
            if (!Fx.in(mx, my, this.trackX() - 10, this.y, this.trackW() + 20, 42)) {
               return false;
            }

            this.dragging = true;
            this.update(mx);
            return true;
         }
      }

      @Override
      public void drag(int mx, int my) {
         if (this.dragging) {
            this.update(mx);
         }
      }

      @Override
      public void release() {
         this.dragging = false;
      }

      @Override
      public boolean capturesKeys() {
         return this.editing();
      }

      @Override
      public boolean key(KeyEvent event) {
         if (!this.editing()) {
            return false;
         }

         int code = event.key();
         if (code == 41) {
            this.edit.focus(false);
         } else if (code != 40 && code != 88) {
            this.edit.key(event);
         } else {
            this.commit();
         }

         return true;
      }

      @Override
      public boolean typed(int codepoint) {
         if (!this.editing()) {
            return false;
         }

         if (codepoint >= 48 && codepoint <= 57 || codepoint == 46 || codepoint == 44 || codepoint == 45) {
            this.edit.typed(codepoint);
         }

         return true;
      }

      @Override
      public void blur() {
         this.commit();
      }
   }

   public static final class TextRow extends FxRows.Row {
      private final Supplier<String> get;
      private final FxField field;

      public TextRow(String label, Supplier<String> get, Consumer<String> set) {
         super(label);
         this.get = get;
         this.field = new FxField(64).onChange(set);
      }

      private int fieldW() {
         return Math.min(260, Math.max(120, this.w - 32 - 170));
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         int bw = this.fieldW();
         int bx = this.right() - bw;
         this.label(g, bx - this.x - 16 - 12);
         if (!this.field.focused()) {
            String value = this.get.get() == null ? "" : this.get.get();
            if (!value.equals(this.field.text())) {
               this.field.set(value);
            }
         }

         this.field.draw(g, bx, this.y + 6, bw, 30, null, Fx.in(mx, my, bx, this.y + 6, bw, 30), 14.0F);
      }

      @Override
      public boolean click(int mx, int my, int button) {
         boolean inside = Fx.in(mx, my, this.right() - this.fieldW(), this.y + 6, this.fieldW(), 30);
         if (inside && !this.field.focused()) {
            this.field.focus(true);
            this.field.caretToEnd();
         } else if (!inside) {
            this.field.focus(false);
         }

         return inside;
      }

      @Override
      public boolean capturesKeys() {
         return this.field.focused();
      }

      @Override
      public void blur() {
         this.field.focus(false);
      }

      @Override
      public boolean key(KeyEvent event) {
         if (!this.field.focused()) {
            return false;
         }

         int code = event.key();
         if (code != 41 && code != 40 && code != 88) {
            this.field.key(event);
         } else {
            this.field.focus(false);
         }

         return true;
      }

      @Override
      public boolean typed(int codepoint) {
         return this.field.typed(codepoint);
      }
   }

   public static final class ToggleRow extends FxRows.Row {
      private final BooleanSupplier get;
      private final Consumer<Boolean> set;

      public ToggleRow(String label, BooleanSupplier get, Consumer<Boolean> set) {
         super(label);
         this.get = get;
         this.set = set;
      }

      @Override
      protected boolean wholeRow() {
         return true;
      }

      @Override
      public void draw(GuiGraphicsExtractor g, int mx, int my) {
         this.label(g, this.w - 32 - 60);
         Fx.toggle(g, this.right() - 46, this.y + 8, this.get.getAsBoolean(), Fx.in(mx, my, this.x, this.y, this.w, 42), this.key);
      }

      @Override
      public boolean click(int mx, int my, int button) {
         if (button == 1 && Fx.in(mx, my, this.x, this.y, this.w, 42)) {
            this.set.accept(!this.get.getAsBoolean());
            MenuShell.click();
            return true;
         } else {
            return false;
         }
      }
   }
}
