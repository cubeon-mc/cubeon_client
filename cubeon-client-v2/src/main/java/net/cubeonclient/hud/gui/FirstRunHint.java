package net.cubeonclient.hud.gui;

import net.cubeonclient.hud.input.ClientPreferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class FirstRunHint {
   private static final String SHOWN = "first_run_hint_shown";
   private static final float SECONDS = 8.0F;
   private static long start;
   private static boolean done;

   private FirstRunHint() {
   }

   public static void draw(GuiGraphicsExtractor g) {
      if (!done) {
         Minecraft mc = Minecraft.getInstance();
         if (start == 0L) {
            if (ClientPreferences.flag("first_run_hint_shown", false)) {
               done = true;
               return;
            }

            if (mc.player == null || mc.level == null || mc.gui.screen() != null) {
               return;
            }

            start = System.nanoTime();
            ClientPreferences.set("first_run_hint_shown", true);
            ClientPreferences.save();
         }

         float seconds = (float)(System.nanoTime() - start) / 1.0E9F;
         if (!(seconds >= 8.0F) && mc.gui.screen() == null) {
            float shown = Math.min(1.0F, seconds / 0.25F) * Math.min(1.0F, (8.0F - seconds) / 0.4F);
            String before = "Press ";
            String key = MenuShell.editorKeyName();
            String after = " to set up CubeOnClient";
            g.nextStratum();
            Fx.Canvas c = Fx.begin(g, 0.0, 0.0);

            try {
               int bw = Fx.textW(before, 16.0F, false);
               int kw = Fx.textW(key, 16.0F, true);
               int aw = Fx.textW(after, 16.0F, false);
               int w = bw + kw + aw + 44;
               int x = (c.w - w) / 2;
               int y = 28;
               HudStack.setFade(Math.max(0.0F, shown));
               Fx.flat(g, x, y, w, 44, 12, -435418100, Fx.BAR_BORDER);
               float mid = y + 22;
               Fx.text(g, before, x + 22, mid, 16.0F, false, -2236963);
               Fx.text(g, key, x + 22 + bw, mid, 16.0F, true, 0xFF46BA34);
               Fx.text(g, after, x + 22 + bw + kw, mid, 16.0F, false, -2236963);
            } finally {
               HudStack.endFade();
               Fx.end(g);
            }
         } else {
            done = seconds >= 8.0F || seconds > 1.0F;
         }
      }
   }
}
