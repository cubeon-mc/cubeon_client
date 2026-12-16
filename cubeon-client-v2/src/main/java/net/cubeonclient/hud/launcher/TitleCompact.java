package net.cubeonclient.hud.launcher;

import java.util.ArrayList;
import java.util.List;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.gui.MenuShell;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class TitleCompact {
   static final int M = 32;
   static final int TILE = 46;
   static final int GAP = 8;
   private static final int R = 12;
   private static final int ROW_H = 40;
   private static final int MENU_W = 224;
   private static boolean moreOpen;

   private TitleCompact() {
   }

   public static boolean active() {
      return LauncherRenderer.usesCubeonMenu();
   }

   static boolean closeMenu() {
      boolean was = moreOpen;
      moreOpen = false;
      return was;
   }

   static boolean menuShowing() {
      return moreOpen || LauncherRenderer.glideAt("more_panel") > 0.01F;
   }

   public static boolean menuClick(String clicked, boolean shown) {
      if (!shown) {
         moreOpen = false;
         return false;
      }

      if ("more".equals(clicked)) {
         moreOpen = !moreOpen;
         MenuShell.click();
         return true;
      }

      if (!moreOpen) {
         return false;
      }

      if ("morepanel".equals(clicked)) {
         return true;
      }

      moreOpen = false;
      if (clicked != null) {
         LauncherRenderer.settle("more_panel");
      }

      return false;
   }

   static void topBar(GuiGraphicsExtractor g, int w, int mx, int my) {
      LauncherRenderer.tooltipAbove = false;
      moreTile(g, w - M, mx, my);
   }

   private static void tileSurface(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, boolean hover) {
      LauncherRenderer.surface(g, x, y, w, h, 12, LauncherRenderer.hoverT(id, hover), hover && LauncherRenderer.down);
   }

   static int tile(GuiGraphicsExtractor g, String id, String label, String icon, int rightX, int y, boolean badge, int mx, int my) {
      int x = rightX - 46;
      LauncherRenderer.reg(id, x, y, 46, 46);
      boolean hover = Fx.in(mx, my, x, y, 46, 46);
      tileSurface(g, id, x, y, 46, 46, hover);
      Fx.icon(g, icon, x + 23.0F, y + 23.0F, 22.0F, Fx.mix(Fx.TEXT_SOFT, Fx.TEXT, LauncherRenderer.hoverT(id, hover)));
      if (badge) {
         Fx.circle(g, x + 46 - 9, y + 9, 4, 0xFF46BA34);
      }

      if (hover) {
         showLabel(label, x, y);
      }

      return x;
   }

   static int tileOff(GuiGraphicsExtractor g, String id, String reason, String icon, int rightX, int y, int mx, int my) {
      int x = rightX - 46;
      tileSurface(g, id, x, y, 46, 46, false);
      Fx.icon(g, icon, x + 23.0F, y + 23.0F, 22.0F, -7697782);
      if (Fx.in(mx, my, x, y, 46, 46)) {
         showLabel(reason, x, y);
      }

      return x;
   }

   private static void showLabel(String text, int x, int y) {
      boolean over = LauncherRenderer.tooltipAbove;
      LauncherRenderer.setTooltip(text, x + 23, over ? y - 8 : y + 46 + 8, over);
   }

   private static int moreTile(GuiGraphicsExtractor g, int rightX, int mx, int my) {
      int x = rightX - 46;
      LauncherRenderer.reg("more", x, 32, 46, 46);
      boolean hover = Fx.in(mx, my, x, 32, 46, 46);
      tileSurface(g, "more", x, 32, 46, 46, hover || moreOpen);
      int color = Fx.mix(-2236963, -1, LauncherRenderer.hoverT("more", hover || moreOpen));
      int cy = 55;

      for (int i = -1; i <= 1; i++) {
         Fx.rect(g, x + 21 + i * 7, cy - 2, 4, 4, color);
      }

      if (hover && !moreOpen) {
         String text = "More";
         LauncherRenderer.setTooltip(text, x + 46 - Fx.textW(text, 14.0F, false) / 2 - 12, 86);
      }

      return x;
   }

   static void moreMenu(GuiGraphicsExtractor g, int w, int mx, int my, boolean realms) {
      float shown = LauncherRenderer.hoverT("more_panel", moreOpen);
      if (!(shown <= 0.01F)) {
         List<String[]> rows = new ArrayList<>();
         if (realms) {
            rows.add(new String[]{"diamond", "Minecraft Realms", Fx.Icons.DIAMOND});
            rows.add(new String[]{"background", "Custom background", Fx.Icons.EDIT});
         }

         rows.add(new String[]{"useminecraftui", "Use Minecraft UI", Fx.Icons.GAMEPAD});
         int pad = 6;
         int ph = pad * 2 + rows.size() * 40;
         int px = w - 32 - 224;
         int py = 86;
         HudStack.setFade(shown);

         try {
            Fx.shadow(g, px, py, 224, ph, 12);
            LauncherRenderer.panel(g, px, py, 224, ph, 12);

            for (int i = 0; i < rows.size(); i++) {
               String[] row = rows.get(i);
               int ry = py + pad + i * 40;
               if (moreOpen) {
                  LauncherRenderer.reg(row[0], px + pad, ry, 224 - pad * 2, 40);
               }

               boolean over = moreOpen && Fx.in(mx, my, px + pad, ry, 224 - pad * 2, 40);
               if (over) {
                  Fx.flat(g, px + pad, ry, MENU_W - pad * 2, ROW_H, 8, 0x3346BA34, 0);
               }

               int color = over ? Fx.TEXT : Fx.TEXT_SOFT;
               Fx.icon(g, row[2], px + pad + 22, ry + 20.0F, 20.0F, color);
               Fx.text(g, row[1], px + pad + 44, ry + 20.0F, 14.0F, false, color);
            }

            if (moreOpen) {
               LauncherRenderer.reg("morepanel", px, py, 224, ph);
            }
         } finally {
            HudStack.endFade();
         }
      }
   }
}
