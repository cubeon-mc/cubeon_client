package net.cubeonclient.hud.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Motion {
   public static final int PRESS = 80;
   public static final int FAST = 120;
   public static final int BASE = 160;
   public static final int PAGE = 220;
   public static final float WHEEL = 70.0F;
   private static boolean down;
   private static final Map<Object, Motion.Glide> GLIDES = new HashMap<>();

   private Motion() {
   }

   private static float clamp01(float t) {
      return t <= 0.0F ? 0.0F : (t >= 1.0F ? 1.0F : t);
   }

   public static float out(float t) {
      float left = 1.0F - clamp01(t);
      return 1.0F - left * left * left;
   }

   public static float move(float t) {
      return Fx.bezier(0.4F, 0.0F, 0.2F, 1.0F, clamp01(t));
   }

   public static float since(long startNanos, int ms) {
      return startNanos == 0L ? 1.0F : clamp01((float)(Fx.nowNanos() - startNanos) / (ms * 1000000.0F));
   }

   public static float follow(float value, float target, float tauMs) {
      float k = 1.0F - (float)Math.exp(-Fx.frameSeconds() * 1000.0F / tauMs);
      return value + (target - value) * k;
   }

   public static void down(boolean held) {
      down = held;
   }

   public static boolean down() {
      return down;
   }

   public static float glide(Object key, float target, int ms) {
      Motion.Glide gl = GLIDES.get(key);
      long now = Fx.nowNanos();
      if (gl == null) {
         if (GLIDES.size() > 2000) {
            GLIDES.clear();
         }

         gl = new Motion.Glide();
         gl.from = gl.to = target;
         gl.ms = ms;
         GLIDES.put(key, gl);
         return target;
      } else {
         if (gl.to != target) {
            gl.from = current(gl);
            gl.to = target;
            gl.start = now;
            gl.ms = ms;
         }

         return current(gl);
      }
   }

   public static void snap(Object key, float value) {
      Motion.Glide gl = GLIDES.get(key);
      if (gl != null) {
         gl.from = gl.to = value;
         gl.start = 0L;
      }
   }

   static void forget(Predicate<Object> which) {
      GLIDES.keySet().removeIf(which);
   }

   private static float current(Motion.Glide gl) {
      float t = since(gl.start, Math.max(1, gl.ms));
      return t >= 1.0F ? gl.to : gl.from + (gl.to - gl.from) * move(t);
   }

   public static float pixel(GuiGraphicsExtractor g) {
      return Math.max(0.01F, Fx.pixels(g, 0, 0, 1000, 1)[2] / 1000.0F);
   }

   public static void shift(GuiGraphicsExtractor g, float dx, float dy) {
      float s = pixel(g);
      g.pose().pushMatrix();
      g.pose().translate(Math.round(dx * s) / s, Math.round(dy * s) / s);
   }

   public static void unshift(GuiGraphicsExtractor g) {
      g.pose().popMatrix();
   }

   private static final class Glide {
      float from;
      float to;
      long start;
      int ms;
   }

   public static final class Scroll {
      private static final long SHOWN_NANOS = 800000000L;
      private float value;
      private float target;
      private long moved;
      private boolean dragging;
      private float grab;

      public float value() {
         return this.value;
      }

      public float target() {
         return this.target;
      }

      public void set(float position) {
         this.value = this.target = Math.max(0.0F, position);
      }

      public void to(float position) {
         this.target = Math.max(0.0F, position);
      }

      public void wheel(double notches, float max) {
         this.target = Math.max(0.0F, Math.min(max, this.target - (float)notches * 70.0F));
         this.moved = Fx.nowNanos();
      }

      public float update(float max) {
         max = Math.max(0.0F, max);
         this.target = Math.max(0.0F, Math.min(max, this.target));
         if (this.value != this.target) {
            this.value = this.dragging ? this.target : Motion.follow(this.value, this.target, 60.0F);
            if (Math.abs(this.target - this.value) < 0.25F) {
               this.value = this.target;
            }

            this.moved = Fx.nowNanos();
         }

         this.value = Math.max(0.0F, Math.min(max, this.value));
         return this.value;
      }

      public boolean dragging() {
         return this.dragging;
      }

      private static int thumb(int h, float max) {
         return Math.max(40, Math.round(h * (h / (h + max))));
      }

      public void drawBar(GuiGraphicsExtractor g, int x, int y, int h, float max, int mx, int my) {
         if (!(max <= 0.0F) && h > 0) {
            boolean hover = Fx.in(mx, my, x - 7, y, 18, h);
            boolean lit = this.dragging || hover || this.moved != 0L && Fx.nowNanos() - this.moved < 800000000L;
            float a = Fx.anim(this, lit, 120);
            int th = thumb(h, max);
            int ty = y + Math.round((h - th) * (this.value / max));
            int color = Fx.mix(Fx.BAR_BORDER, this.dragging ? Fx.MUTED : Fx.DIM, a);
            Fx.round(g, x, ty, 4, th, 2, color);
         }
      }

      public boolean pressBar(int mx, int my, int x, int y, int h, float max) {
         if (!(max <= 0.0F) && Fx.in(mx, my, x - 7, y, 18, h)) {
            int th = thumb(h, max);
            int ty = y + Math.round((h - th) * (this.value / max));
            this.grab = my >= ty && my < ty + th ? my - ty : th / 2.0F;
            this.dragging = true;
            this.dragBar(my, y, h, max);
            return true;
         } else {
            return false;
         }
      }

      public void dragBar(int my, int y, int h, float max) {
         if (this.dragging && !(max <= 0.0F)) {
            int th = thumb(h, max);
            float room = Math.max(1.0F, h - th);
            this.target = Math.max(0.0F, Math.min(max, (my - y - this.grab) / room * max));
            this.value = this.target;
            this.moved = Fx.nowNanos();
         }
      }

      public void release() {
         this.dragging = false;
      }
   }
}
