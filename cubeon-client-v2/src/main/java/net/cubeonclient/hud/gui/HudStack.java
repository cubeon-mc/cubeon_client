package net.cubeonclient.hud.gui;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;

public final class HudStack {
   private static final List<String> ORDER = List.of(
      "FPS", "PingDisplay", "ServerTPS", "Memory", "CPSCounter", "ComboCounter", "SpeedHUD", "Coordinates", "DayCounter", "Clock", "ServerInfo"
   );
   private static final float LEFT = 15.0F;
   private static final float TOP = 18.0F;
   private static final float GAP = 17.0F;
   private static final float MAX_HEIGHT = 0.62F;
   private static final float POP_IN_SECONDS = 0.16F;
   private static final float POP_OUT_SECONDS = 0.14F;
   private static final float GLIDE = 24.0F;
   private static final long ENTER_DELAY_NANOS = 60000000L;
   private static final long IDLE_MEASURE_NANOS = 100000000L;
   private static final long SNAP_GAP_NANOS = 500000000L;
   private static final Map<Module, HudStack.State> STATES = new HashMap<>();
   private static final int[] COLUMN_WIDTH = new int[ORDER.size()];
   private static List<Module> hudModules = List.of();
   private static int knownModules = -1;
   private static long lastUpdate;
   private static long lastMeasure;
   private static int lastWidth;
   private static int lastHeight;
   private static int lastSignature;
   private static boolean updating;
   private static float fade = 1.0F;
   private static float shapeShare = 1.0F;

   public static boolean contains(String name) {
      return ORDER.contains(name);
   }

   public static boolean textBox(String name) {
      return ORDER.contains(name);
   }

   public static Integer x(Module module) {
      HudStack.State s = stackedState(module);
      return s == null ? null : Math.round(s.x);
   }

   public static Integer y(Module module) {
      HudStack.State s = stackedState(module);
      return s == null ? null : Math.round(s.y);
   }

   public static float shown(Module module) {
      update();
      HudStack.State s = STATES.get(module);
      return s == null ? (module.isEnabled() && module.hasHudContent() ? 1.0F : 0.0F) : s.shown;
   }

   public static boolean entering(Module module) {
      HudStack.State s = STATES.get(module);
      return s == null || s.on;
   }

   public static void touch() {
      if (lastUpdate != 0L) {
         lastUpdate = Math.min(lastUpdate, System.nanoTime() - 3000000L);
      }
   }

   public static void beginFade(float shown) {
      fade = shown * shown * (3.0F - 2.0F * shown);
   }

   public static void endFade() {
      fade = 1.0F;
      shapeShare = 1.0F;
   }

   public static void setFade(float amount) {
      fade = Math.max(0.0F, Math.min(1.0F, amount));
   }

   public static boolean fading() {
      return fade < 1.0F;
   }

   public static float fade() {
      return fade;
   }

   public static int faded(int color) {
      if (fade >= 1.0F) {
         return color;
      }

      int alpha = Math.round((color >>> 24) * fade);
      return alpha << 24 | color & 16777215;
   }

   public static void onSurface(float solid, float windowFade) {
      float cover = Math.max(0.0F, Math.min(1.0F, solid));
      float there = Math.max(0.0F, Math.min(1.0F, windowFade));
      shapeShare = !(there >= 1.0F) && !(cover <= 0.0F) ? (1.0F - cover) / (1.0F - cover * there) : 1.0F;
   }

   public static void offSurface() {
      shapeShare = 1.0F;
   }

   public static int fadedShape(int color) {
      if (fade >= 1.0F) {
         return color;
      }

      float share = fade;
      if (shapeShare < 1.0F && (color >> 16 & 0xFF) < 96 && (color >> 8 & 0xFF) < 96 && (color & 0xFF) < 96) {
         share *= shapeShare;
      }

      int alpha = Math.round((color >>> 24) * share);
      return alpha << 24 | color & 16777215;
   }

   private static HudStack.State stackedState(Module module) {
      if (!updating && ORDER.contains(module.getName()) && module.usesDefaultHudPosition()) {
         update();
         HudStack.State s = STATES.get(module);
         return s != null && s.stacked && s.placed ? s : null;
      } else {
         return null;
      }
   }

   private static boolean wanted(Module module) {
      return module.isEnabled() && (module.hasHudContent() || module.isHudPreview());
   }

   private static void update() {
      if (!updating) {
         long now = System.nanoTime();
         if (lastUpdate == 0L || now - lastUpdate >= 3000000L) {
            ModuleManager manager = ModuleManager.getInstance();
            if (manager != null) {
               int width = DisplaySpace.width();
               int height = DisplaySpace.height();
               boolean snap = lastUpdate == 0L || now - lastUpdate > 500000000L || width != lastWidth || height != lastHeight;
               float seconds = snap ? 0.0F : Math.min(0.1F, (float)(now - lastUpdate) / 1.0E9F);
               lastUpdate = now;
               lastWidth = width;
               lastHeight = height;
               updating = true;

               try {
                  if (knownModules != manager.getModules().size()) {
                     knownModules = manager.getModules().size();
                     hudModules = List.copyOf(manager.getModulesByCategory(Category.HUD));
                  }

                  boolean changed = snap;

                  for (Module module : hudModules) {
                     boolean on = wanted(module);
                     boolean stacked = ORDER.contains(module.getName()) && module.usesDefaultHudPosition();
                     boolean sample = on && stacked && module.showsHudSample();
                     HudStack.State s = STATES.get(module);
                     if (s == null) {
                        s = new HudStack.State();
                        s.on = on;
                        s.stacked = stacked;
                        s.sample = sample;
                        s.shown = on ? 1.0F : 0.0F;
                        STATES.put(module, s);
                        changed = true;
                     }

                     if (on != s.on) {
                        s.on = on;
                        s.onSince = now;
                        changed = true;
                     }

                     if (stacked != s.stacked) {
                        s.stacked = stacked;
                        changed = true;
                     }

                     if (sample != s.sample) {
                        s.sample = sample;
                        changed = true;
                     }

                     if (snap) {
                        s.shown = on ? 1.0F : 0.0F;
                     } else if (!on) {
                        s.shown = Math.max(0.0F, s.shown - seconds / 0.14F);
                     } else if (!stacked || s.shown > 0.0F || now - s.onSince >= 60000000L) {
                        s.shown = Math.min(1.0F, s.shown + seconds / 0.16F);
                     }
                  }

                  if (changed || now - lastMeasure >= 100000000L) {
                     lastMeasure = now;
                     measure(manager, width, height);
                  }

                  float glide = 1.0F - (float)Math.exp(-24.0F * seconds);

                  for (String name : ORDER) {
                     Module module = manager.getModule(name);
                     HudStack.State s = module == null ? null : STATES.get(module);
                     if (s != null) {
                        if (s.stacked && (s.on || !(s.shown <= 0.0F))) {
                           if (!s.placed || snap) {
                              s.x = s.targetX;
                              s.y = s.targetY;
                              s.placed = true;
                           } else if (s.on) {
                              s.x = s.x + (s.targetX - s.x) * glide;
                              s.y = s.y + (s.targetY - s.y) * glide;
                              if (Math.abs(s.targetX - s.x) < 0.5F) {
                                 s.x = s.targetX;
                              }

                              if (Math.abs(s.targetY - s.y) < 0.5F) {
                                 s.y = s.targetY;
                              }
                           }
                        } else {
                           s.placed = false;
                        }
                     }
                  }
               } finally {
                  updating = false;
               }
            }
         }
      }
   }

   private static void measure(ModuleManager manager, int width, int height) {
      float unit = Math.min(width / 1920.0F, height / 1080.0F);
      int signature = width * 31 + height;

      for (int i = 0; i < ORDER.size(); i++) {
         Module module = manager.getModule(ORDER.get(i));
         HudStack.State s = module == null ? null : STATES.get(module);
         if (s != null && s.stacked && s.on) {
            signature = ((signature * 31 + i) * 31 + Float.floatToIntBits(module.getHudScale())) * 31 + (s.sample ? 1 : 0);
         }
      }

      if (signature != lastSignature) {
         lastSignature = signature;
         Arrays.fill(COLUMN_WIDTH, 0);
      }

      float top = 18.0F * unit;
      float limit = height * 0.62F;
      float left = 15.0F * unit;
      float y = top;
      int column = 0;

      for (int pass = 0; pass < 2; pass++) {
         for (String name : ORDER) {
            Module module = manager.getModule(name);
            HudStack.State s = module == null ? null : STATES.get(module);
            if (s != null && s.stacked && s.on && s.sample == (pass == 1)) {
               float scale = module.getHudScale();
               int padX = module.getHudPadX();
               int padY = module.getHudPadY();
               int originX = ceil((double)padX * scale);
               int originY = ceil((double)padY * scale);
               int boxWidth = ceil(originX + (double)(module.getHudWidth() - padX) * scale);
               int boxHeight = ceil(originY + (double)(module.getHudHeight() - padY) * scale);
               if (y + boxHeight > limit && y > top + 0.5F && column < COLUMN_WIDTH.length - 1) {
                  left += COLUMN_WIDTH[column] + 17.0F * unit;
                  column++;
                  y = top;
               }

               COLUMN_WIDTH[column] = Math.max(COLUMN_WIDTH[column], boxWidth);
               s.targetX = Math.round(left) + originX;
               s.targetY = Math.round(y) + originY;
               y = Math.round(y) + boxHeight + 17.0F * unit;
            }
         }
      }
   }

   private static int ceil(double value) {
      return (int)Math.ceil(value - 0.001);
   }

   private HudStack() {
   }

   private static final class State {
      boolean on;
      float shown;
      float x;
      float y;
      float targetX;
      float targetY;
      boolean placed;
      boolean stacked;
      boolean sample;
      long onSince;
   }
}
