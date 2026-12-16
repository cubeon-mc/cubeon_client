package net.cubeonclient.hud.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

public final class FxDialog {
   public static final int CANCEL = 0;
   public static final int NEUTRAL = 1;
   public static final int PRIMARY = 2;
   public static final int DANGER = 3;
   private static final int PAD = 24;
   private static final int BUTTON_H = 44;
   private static final int BUTTON_GAP = 12;
   private final String title;
   private final String text;
   private final List<FxDialog.Button> buttons = new ArrayList<>();
   private FxField field;
   private String fieldHint = "";
   private final long opened = Fx.nowNanos();
   private long closed;
   private final Fx.Kept wrapped = new Fx.Kept();

   public FxDialog(String title, String text) {
      this.title = title == null ? "" : title;
      this.text = text == null ? "" : text;
   }

   public FxDialog button(String label, int kind, Runnable action) {
      this.buttons.add(new FxDialog.Button(label, kind, action));
      return this;
   }

   public FxDialog field(String value, String hint, int maxLength) {
      this.field = new FxField(maxLength);
      this.field.set(value);
      this.field.focus(true);
      this.field.selectAll();
      this.fieldHint = hint == null ? "" : hint;
      return this;
   }

   public String value() {
      return this.field == null ? "" : this.field.text().trim();
   }

   public boolean closing() {
      return this.closed != 0L;
   }

   public boolean done() {
      return this.closed != 0L && Motion.since(this.closed, 120) >= 1.0F;
   }

   public void close() {
      if (this.closed == 0L) {
         this.closed = Fx.nowNanos();
      }

      if (this.field != null) {
         this.field.focus(false);
      }
   }

   private int buttonW(FxDialog.Button button) {
      return Math.max(110, Fx.textW(button.label(), 15.0F, true) + 40);
   }

   private int buttonsW() {
      int total = 0;

      for (FxDialog.Button button : this.buttons) {
         total += this.buttonW(button) + 12;
      }

      return Math.max(0, total - 12);
   }

   private int width() {
      return Math.max(460, Math.min(900, this.buttonsW() + 48));
   }

   private List<String> lines() {
      return this.wrapped.wrap(this.text, this.width() - 48, 15.0F, false, 4);
   }

   private int height() {
      int h = 62 + this.lines().size() * 22 + 18 + 44 + 24;
      if (this.field != null) {
         h += 54;
      }

      return h;
   }

   private int x(Fx.Canvas c) {
      return (c.w - this.width()) / 2;
   }

   private int y(Fx.Canvas c) {
      return (c.h - this.height()) / 2;
   }

   private int buttonsY(Fx.Canvas c) {
      return this.y(c) + this.height() - 24 - 44;
   }

   private int buttonX(Fx.Canvas c, int index) {
      int bx = this.x(c) + this.width() - 24 - this.buttonsW();

      for (int i = 0; i < index; i++) {
         bx += this.buttonW(this.buttons.get(i)) + 12;
      }

      return bx;
   }

   private int fieldY(Fx.Canvas c) {
      return this.y(c) + 62 + this.lines().size() * 22 + 6;
   }

   public void draw(GuiGraphicsExtractor g, Fx.Canvas c, int dx, int dy, int dw, int dh, int dr) {
      float in = Motion.out(Motion.since(this.opened, 160));
      float out = this.closed == 0L ? 0.0F : Motion.since(this.closed, 120);
      float a = in * (1.0F - out);
      if (!(a <= 0.005F)) {
         Fx.round(g, dx, dy, dw, dh, dr, Fx.fade(-1610020340, a));
         int w = this.width();
         int h = this.height();
         int x = this.x(c);
         int y = this.y(c);
         boolean live = this.closed == 0L;
         Motion.shift(g, 0.0F, 6.0F * (1.0F - in));
         float base = HudStack.fade();

         try {
            HudStack.setFade(base * a);
            Fx.shadow(g, x, y, w, h, 16);
         } finally {
            HudStack.setFade(base);
         }

         Fx.flat(g, x, y, w, h, 16, Fx.fade(Fx.CARD, a), Fx.fade(Fx.BAR_BORDER, a));
         Fx.text(g, Fx.fit(this.title, w - 48, 20.0F, true), x + 24, y + 34, 20.0F, true, Fx.fade(-1, a));
         List lines = this.lines();

         for (int by = 0; by < lines.size(); by++) {
            Fx.text(g, (String)lines.get(by), x + 24, y + 68 + by * 22, 15.0F, false, Fx.fade(-6052957, a));
         }

         if (this.field != null) {
            int fy = this.fieldY(c);

            try {
               HudStack.setFade(base * a);
               this.field.draw(g, x + 24, fy, w - 48, 40, this.fieldHint, Fx.in(c.mx, c.my, x + 24, fy, w - 48, 40), 15.0F);
            } finally {
               HudStack.setFade(base);
            }
         }

         int by = this.buttonsY(c);

         for (int i = 0; i < this.buttons.size(); i++) {
            FxDialog.Button button = this.buttons.get(i);
            int bx = this.buttonX(c, i);
            int bw = this.buttonW(button);
            boolean hover = live && Fx.in(c.mx, c.my, bx, by, bw, 44);
            if (button.kind() == 2) {
               try {
                  HudStack.setFade(base * a);
                  MenuShell.drawAccentButton(g, bx, by, bw, 44, 10, button.label(), hover);
               } finally {
                  HudStack.setFade(base);
               }
            } else {
               boolean danger = button.kind() == 3;
               float t = Fx.anim("dialog:" + i, hover, 120);
               Fx.plate(g, bx, by, bw, 44, 10, t, a, danger ? -42419 : Fx.plateLine(t));
               if (hover && Motion.down()) {
                  Fx.press(g, bx, by, bw, 44, 10);
               }

               int color = danger ? -30080 : Fx.mix(-2236963, -1, t);
               Fx.textCentered(g, button.label(), bx + bw / 2.0F, by + 22.0F, 15.0F, false, Fx.fade(color, a));
            }
         }

         Motion.unshift(g);
      }
   }

   private void run(FxDialog.Button button) {
      this.close();
      MenuShell.click();
      if (button.action() != null) {
         button.action().run();
      }
   }

   public void click(Fx.Canvas c) {
      if (this.closed == 0L) {
         int by = this.buttonsY(c);

         for (int i = 0; i < this.buttons.size(); i++) {
            FxDialog.Button button = this.buttons.get(i);
            if (Fx.in(c.mx, c.my, this.buttonX(c, i), by, this.buttonW(button), 44)) {
               this.run(button);
               return;
            }
         }

         if (this.field != null) {
            int fy = this.fieldY(c);
            if (Fx.in(c.mx, c.my, this.x(c) + 24, fy, this.width() - 48, 40)) {
               this.field.focus(true);
               this.field.caretToEnd();
               return;
            }
         }

         if (!Fx.in(c.mx, c.my, this.x(c), this.y(c), this.width(), this.height())) {
            this.close();
         }
      }
   }

   public void key(KeyEvent event) {
      if (this.closed == 0L) {
         int code = event.key();
         if (code == 41) {
            this.close();
         } else if (code != 40 && code != 88) {
            if (this.field != null) {
               this.field.key(event);
            }
         } else {
            for (FxDialog.Button button : this.buttons) {
               if (button.kind() == 2) {
                  this.run(button);
                  return;
               }
            }
         }
      }
   }

   public void typed(int codepoint) {
      if (this.closed == 0L && this.field != null) {
         this.field.typed(codepoint);
      }
   }

   private record Button(String label, int kind, Runnable action) {
   }
}
