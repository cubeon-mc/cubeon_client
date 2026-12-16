package net.cubeonclient.hud.launcher;

import com.mojang.authlib.minecraft.BanDetails;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.HudStack;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.MoreMenuHit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class LauncherRenderer {
   private static final int EDGE = 32;
   private static final int TILE = 46;
   private static final int ACTIONS_W = 600;
   private static final int ACTION_H = 58;
   private static final int GAP = 12;
   static final Identifier FLASHBACK_REPLAYS_ICON = Identifier.fromNamespaceAndPath("flashback", "icon_pixelated.png");
   private static final Identifier FLASHBACK_START_ICON = Identifier.fromNamespaceAndPath("flashback", "icon_pixelated_start.png");
   private static final Identifier FLASHBACK_FINISH_ICON = Identifier.fromNamespaceAndPath("flashback", "icon_pixelated_finish.png");
   private static final Identifier FLASHBACK_PAUSE_ICON = Identifier.fromNamespaceAndPath("flashback", "icon_pixelated_pause.png");
   private static final Identifier FLASHBACK_CANCEL_ICON = Identifier.fromNamespaceAndPath("flashback", "icon_pixelated_cancel.png");
   private static final Map<String, int[]> regions = new LinkedHashMap<>();
   private static String tooltip;
   private static int tooltipX;
   private static int tooltipY;
   private static boolean tooltipOver;
   static boolean tooltipAbove;
   static boolean down;
   public static String multiplayerBlocked;
   public static String serverMenuLabel;
   private static final Map<String, LauncherRenderer.Glide> GLIDES = new HashMap<>();
   private static final int TITLE = 0;
   private static final int PAUSE = 1;
   private static final int OVERLAY = 2;
   private static int drawnKind = -1;
   public static final int PAUSE_DIM_ALPHA = 166;
   private static long pauseReturnAt;
   public static int[] profilePixels;
   public static int[] profileDesign;
   private LauncherRenderer() {
   }

   public static boolean usesCubeonMenu() {
      return LauncherSkinPreference.isCubeOnClientSkinEnabled() && !Minecraft.getInstance().isDemo();
   }

   public static String getClickedButton(int mx, int my) {
      float s = Fx.designScale();
      int dx = Math.round(mx / s);
      int dy = Math.round(my / s);
      String hit = null;

      for (Entry<String, int[]> e : regions.entrySet()) {
         int[] r = e.getValue();
         if (Fx.in(dx, dy, r[0], r[1], r[2], r[3])) {
            if (MoreMenuHit.owns(e.getKey())) {
               return e.getKey();
            }

            if (hit == null) {
               hit = e.getKey();
            }
         }
      }

      return hit;
   }

   public static boolean isSkinToggleClicked(int screenW, int screenH, int mouseX, int mouseY) {
      float s = Fx.designScale();
      int[] b = skinToggleBounds();
      return Fx.in(Math.round(mouseX / s), Math.round(mouseY / s), b[0], b[1], b[2], b[3]);
   }

   private static int[] skinToggleBounds() {
      return new int[]{Fx.designW() - 36 - 52, 32, 52, 52};
   }

   static float hoverT(String id, boolean on) {
      return glide(id, on, 1.2E8F);
   }

   static float glide(String id, boolean on, float nanos) {
      long now = System.nanoTime();
      float target = on ? 1.0F : 0.0F;
      LauncherRenderer.Glide a = GLIDES.get(id);
      if (a == null) {
         a = new LauncherRenderer.Glide();
         a.from = a.to = target;
         a.start = now;
         a.nanos = nanos;
         GLIDES.put(id, a);
      } else if (a.to != target) {
         a.from = glideValue(a, now);
         a.to = target;
         a.start = now;
      }

      return glideValue(a, now);
   }

   private static float glideValue(LauncherRenderer.Glide a, long now) {
      return a.from + (a.to - a.from) * easeOut((float)(now - a.start) / a.nanos);
   }

   static void settle(String id) {
      GLIDES.remove(id);
   }

   static float glideAt(String id) {
      LauncherRenderer.Glide a = GLIDES.get(id);
      return a == null ? 0.0F : glideValue(a, System.nanoTime());
   }

   public static void screenChanged() {
      drawnKind = -1;
      regions.clear();
      GLIDES.clear();
      TitleCompact.closeMenu();
   }

   private static void arrive(int kind) {
      if (kind != drawnKind) {
         screenChanged();
      }

      drawnKind = kind;
   }

   public static boolean dismiss() {
      return drawnKind != -1 && drawnKind != OVERLAY && TitleCompact.closeMenu();
   }

   private static float easeOut(float t) {
      float left = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - left * left * left;
   }

   static void surface(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, float t, boolean pressed) {
      Fx.titlePlate(g, x, y, w, h, radius, t);
      if (pressed) {
         Fx.flat(g, x, y, w, h, radius, 0x25000000, 0);
      }
   }

   static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius) {
      Fx.flat(g, x, y, w, h, radius, 0xF00B0D0A, Fx.TITLE_LINE);
   }

   public static void render(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      arrive(TITLE);
      regions.clear();
      tooltip = null;
      tooltipAbove = false;
      float scale = Fx.designScale();
      int w = Fx.designW();
      int h = Fx.designH();
      int mx = Math.round(mouseX / scale);
      int my = Math.round(mouseY / scale);
      down = Minecraft.getInstance().mouseHandler.isLeftPressed();
      g.pose().pushMatrix();
      g.pose().scale(scale, scale);

      int center = w / 2;
      int x = center - ACTIONS_W / 2;
      int y = h / 2 - 44;
      int half = (ACTIONS_W - GAP) / 2;
      Fx.image(g, Fx.CUBEON_MARK, center - 44, y - 197, 88, 88, Fx.WHITE);
      Fx.wordmark(g, center, y - 66, 49);

      int right = x + half + GAP;
      action(g, "singleplayer", "Singleplayer", Fx.Icons.PERSON, x, y, half, true, null, mx, my);
      action(g, "multiplayer", "Multiplayer", Fx.Icons.GROUP, right, y, half, true, multiplayerBlocked, mx, my);
      y += ACTION_H + GAP;
      action(g, "settings", "Options", Fx.Icons.SETTINGS, x, y, half, false, null, mx, my);
      action(g, "client_settings", "Client Settings", Fx.Icons.TUNE, right, y, half, false, null, mx, my);
      y += ACTION_H + GAP;
      action(g, "chat", "Friends & Chat", Fx.Icons.CHAT, x, y, ACTIONS_W, false, null, mx, my);

      tooltipAbove = true;
      TitleCompact.tile(g, "quit", "Quit Game", Fx.Icons.LOGOUT, w - EDGE, h - EDGE - TILE, false, mx, my);
      tooltipAbove = false;
      if (OptionalMenuIntegrations.isFlashbackReplaysAvailable()) {
         textureTile(g, "flashback_replays", "Open Replays", FLASHBACK_REPLAYS_ICON, EDGE, EDGE, TILE, mx, my);
      }

      TitleCompact.topBar(g, w, mx, my);
      TitleCompact.moreMenu(g, w, mx, my, true);
      drawTooltip(g, w);
      g.pose().popMatrix();
   }

   public static void pauseReturned() {
      pauseReturnAt = System.nanoTime();
   }

   public static void renderPause(GuiGraphicsExtractor g, int mouseX, int mouseY, long shownAt) {
      arrive(PAUSE);
      regions.clear();
      tooltip = null;
      tooltipAbove = false;
      float s = Fx.designScale();
      int w = Fx.designW();
      int h = Fx.designH();
      int mx = Math.round(mouseX / s);
      int my = Math.round(mouseY / s);
      Minecraft mc = Minecraft.getInstance();
      down = mc.mouseHandler.isLeftPressed();
      float sinceMs = shownAt == 0L ? 1000.0F : (float)(System.nanoTime() - shownAt) / 1000000.0F;
      float dim = easeOut(sinceMs / 120.0F);
      float back = 1.0F;
      if (pauseReturnAt != 0L) {
         float ms = (float)(System.nanoTime() - pauseReturnAt) / 1000000.0F;
         if (ms >= 200.0F) {
            pauseReturnAt = 0L;
         } else {
            back = easeOut(ms / 200.0F);
            dim = 1.0F;
         }
      }

      g.pose().pushMatrix();
      g.pose().scale(s, s);
      Fx.rect(g, 0, 0, w + 1, h + 1, Fx.fade(0xA60A0D0B, dim));
      if (back < 1.0F) {
         HudStack.setFade(back);
      }

      int center = w / 2;
      int x = center - ACTIONS_W / 2;
      int y = h / 2 - 126;
      int half = (ACTIONS_W - GAP) / 2;
      int right = x + half + GAP;
      boolean local = mc.hasSingleplayerServer();
      int panelTop = y - 94;
      Fx.flat(g, x - 24, panelTop, ACTIONS_W + 48, 3 * ACTION_H + 2 * GAP + 190, 0, 0xDB0A0D0B, Fx.TITLE_LINE);
      Fx.textCentered(g, "Paused", center, y - 45, 35, true, Fx.TEXT);
      action(g, "pause_backtogame", "Resume Game", Fx.Icons.GAMEPAD, x, y, ACTIONS_W, true, null, mx, my);
      y += ACTION_H + GAP;
      action(g, "pause_options", "Options", Fx.Icons.SETTINGS, x, y, half, false, null, mx, my);
      action(g, "client_settings", "Client Settings", Fx.Icons.TUNE, right, y, half, false, null, mx, my);
      y += ACTION_H + GAP;
      action(g, "pause_multiplayer", "Multiplayer", Fx.Icons.GROUP, x, y, half, false, multiplayerOff(mc), mx, my);
      action(g, "chat", "Friends & Chat", Fx.Icons.CHAT, right, y, half, false, null, mx, my);

      int toolsY = y + ACTION_H + 24;
      int tx = x + TILE;
      TitleCompact.tile(g, "pause_advancements", "Advancements", Fx.Icons.TROPHY, tx, toolsY, false, mx, my);
      tx += TILE + 8;
      TitleCompact.tile(g, "pause_statistics", "Statistics", Fx.Icons.CHART, tx, toolsY, false, mx, my);
      tx += TILE + 8;
      if (nobodyToReport(mc)) {
         TitleCompact.tileOff(g, "pause_player_reporting", Component.translatable("menu.playerReporting.no_players").getString(),
            Fx.Icons.REPORT, tx, toolsY, mx, my);
      } else {
         TitleCompact.tile(g, "pause_player_reporting", "Player Reporting", Fx.Icons.REPORT, tx, toolsY, false, mx, my);
      }
      tx += TILE + 8;
      TitleCompact.tile(g, "pause_minecraftfolder", "Minecraft Folder", Fx.Icons.FOLDER, tx, toolsY, false, mx, my);
      if (local || mc.level != null) {
         tx += TILE + 8;
         TitleCompact.tile(g, local ? "pause_open_to_lan" : "pause_world_options",
            local ? "Open to LAN" : "World Options", local ? Fx.Icons.LAN : Fx.Icons.TUNE, tx, toolsY, false, mx, my);
      }
      if (serverMenuLabel != null) {
         tx += TILE + 8;
         TitleCompact.tile(g, "pause_server_menu", serverMenuLabel, Fx.Icons.APPS, tx, toolsY, false, mx, my);
      }
      TitleCompact.tile(g, "pause_cosmetics", "Cosmetics", Fx.Icons.CHECKROOM, tx + TILE + 8, toolsY, false, mx, my);

      action(g, "pause_disconnect", local ? "Save and Quit" : "Disconnect", Fx.Icons.LOGOUT,
         w - EDGE - 212, h - EDGE - ACTION_H, 212, false, null, mx, my);
      renderFlashbackPauseControls(g, EDGE, EDGE, TILE, mx, my);

      TitleCompact.topBar(g, w, mx, my);
      HudStack.endFade();
      TitleCompact.moreMenu(g, w, mx, my, false);
      drawTooltip(g, w);
      g.pose().popMatrix();
   }

   private static boolean nobodyToReport(Minecraft mc) {
      if (mc.getSingleplayerServer() != null && mc.player != null) {
         UUID self = mc.player.getUUID();

         for (UUID seen : mc.player.connection.getSeenPlayers().keySet()) {
            if (!self.equals(seen)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static String multiplayerOff(Minecraft mc) {
      try {
         if (mc.allowsMultiplayer()) {
            return null;
         }

         String key;
         if (mc.isNameBanned()) {
            key = "title.multiplayer.disabled.banned.name";
         } else {
            BanDetails ban = mc.multiplayerBan();
            if (ban == null) {
               key = "title.multiplayer.disabled";
            } else if (ban.expires() != null) {
               key = "title.multiplayer.disabled.banned.temporary";
            } else {
               key = "title.multiplayer.disabled.banned.permanent";
            }
         }

         return Component.translatable(key).getString();
      } catch (RuntimeException unknown) {
         return null;
      }
   }

   private static void tileSurface(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, int radius, boolean hover) {
      surface(g, x, y, w, h, radius, hoverT(id, hover), hover && down);
   }

   private static void skinToggle(GuiGraphicsExtractor g, int mx, int my) {
      int[] b = skinToggleBounds();
      boolean hover = Fx.in(mx, my, b[0], b[1], b[2], b[3]);
      tileSurface(g, "launcher_skin_toggle", b[0], b[1], b[2], b[3], 8, hover);
      Fx.image(g, Fx.CUBEON_MARK, b[0] + 12, b[1] + 12, 28, 28, Fx.WHITE);
      if (hover) {
         setTooltip("Use Cubeon Client UI", b[0] + b[2] / 2, b[1] + b[3] + 8);
      }
   }

   public static void renderVanillaOverlay(GuiGraphicsExtractor g, Font font, int screenW, int screenH, int mouseX, int mouseY) {
      arrive(OVERLAY);
      float s = Fx.designScale();
      int mx = Math.round(mouseX / s);
      int my = Math.round(mouseY / s);
      tooltip = null;
      tooltipAbove = false;
      down = Minecraft.getInstance().mouseHandler.isLeftPressed();
      g.pose().pushMatrix();
      g.pose().scale(s, s);
      skinToggle(g, mx, my);
      drawTooltip(g, Fx.designW());
      g.pose().popMatrix();
   }

   private static void action(GuiGraphicsExtractor g, String id, String label, String icon,
                              int x, int y, int width, boolean primary, String disabled, int mx, int my) {
      boolean hover = Fx.in(mx, my, x, y, width, ACTION_H);
      float lit = hoverT(id, disabled == null && hover);
      if (disabled == null) {
         reg(id, x, y, width, ACTION_H);
      } else if (hover) {
         setTooltip(disabled, x + width / 2, y + ACTION_H + 8);
      }

      if (primary && disabled == null) {
         int fill = Fx.mix(0xEF46BA34, 0xFF5FD24B, lit);
         Fx.flat(g, x, y, width, ACTION_H, 8, fill, Fx.mix(0xFF5FD24B, Fx.WHITE, lit));
         if (hover && down) {
            Fx.flat(g, x, y, width, ACTION_H, 8, 0x25000000, 0);
         }
      } else {
         surface(g, x, y, width, ACTION_H, 8, lit, hover && down && disabled == null);
      }

      int labelX = x + (width - Fx.textW(label, 19, primary) - 32) / 2;
      int color = disabled != null ? Fx.DIM : primary ? 0xFF0A0D0B : Fx.TEXT;
      float middle = y + ACTION_H / 2.0F;
      Fx.icon(g, icon, labelX + 10, middle, 22, color);
      Fx.text(g, label, labelX + 32, middle, 19, primary, color);
   }

   private static void renderFlashbackPauseControls(GuiGraphicsExtractor g, int x, int y, int size, int mx, int my) {
      OptionalMenuIntegrations.FlashbackRecordingState state = OptionalMenuIntegrations.getFlashbackRecordingState();
      if (state != OptionalMenuIntegrations.FlashbackRecordingState.HIDDEN) {
         int gap = 10;
         if (state == OptionalMenuIntegrations.FlashbackRecordingState.READY) {
            textureTile(g, "flashback_record_start", "Start Recording", FLASHBACK_START_ICON, x, y, size, mx, my);
         } else {
            textureTile(g, "flashback_record_finish", "Finish Recording", FLASHBACK_FINISH_ICON, x, y, size, mx, my);
            x += size + gap;
            if (state == OptionalMenuIntegrations.FlashbackRecordingState.PAUSED) {
               textureTile(g, "flashback_record_resume", "Resume Recording", FLASHBACK_START_ICON, x, y, size, mx, my);
            } else {
               textureTile(g, "flashback_record_pause", "Pause Recording", FLASHBACK_PAUSE_ICON, x, y, size, mx, my);
            }

            x += size + gap;
            textureTile(g, "flashback_record_cancel", "Cancel Recording", FLASHBACK_CANCEL_ICON, x, y, size, mx, my);
         }
      }
   }

   static void textureTile(GuiGraphicsExtractor g, String id, String label, Identifier icon, int x, int y, int size, int mx, int my) {
      reg(id, x, y, size, size);
      boolean hover = Fx.in(mx, my, x, y, size, size);
      tileSurface(g, id, x, y, size, size, 14, hover);
      int iconSize = Math.round(size * 0.5F);
      g.blit(RenderPipelines.GUI_TEXTURED, icon, x + (size - iconSize) / 2, y + (size - iconSize) / 2, 0.0F, 0.0F, iconSize, iconSize, 16, 16, 16, 16);
      if (hover) {
         setTooltip(label, x + size / 2, y + size + 10);
      }
   }

   static void setTooltip(String text, int centerX, int y) {
      setTooltip(text, centerX, y, false);
   }

   static void setTooltip(String text, int centerX, int y, boolean over) {
      tooltip = text;
      tooltipX = centerX;
      tooltipY = y;
      tooltipOver = over;
   }

   public static void renderTopBarTooltip(GuiGraphicsExtractor g, Font font, String labelText, int centerX, int y) {
      if (labelText != null && ClientPreferences.flag("tooltips", true)) {
         int w = Fx.textW(labelText, 14.0F, false) + 24;
         int x = Math.max(4, Math.min(centerX - w / 2, DisplaySpace.width() - w - 4));
         g.nextStratum();
         panel(g, x, y, w, 32, 9);
         Fx.textCentered(g, labelText, x + w / 2.0F, y + 16, 14.0F, false, -1);
      }
   }

   private static void drawTooltip(GuiGraphicsExtractor g, int canvasW) {
      if (tooltip != null && ClientPreferences.flag("tooltips", true)) {
         if (!TitleCompact.menuShowing()) {
            g.nextStratum();
            int w = Fx.textW(tooltip, 14.0F, false) + 24;
            int h = 32;
            int x = Math.max(8, Math.min(canvasW - w - 8, tooltipX - w / 2));
            int y = tooltipOver ? tooltipY - h : tooltipY;
            panel(g, x, y, w, h, 9);
            Fx.textCentered(g, tooltip, x + w / 2.0F, y + h / 2.0F, 14.0F, false, -1);
         }
      }
   }

   static void reg(String name, int x, int y, int w, int h) {
      regions.put(name, new int[]{x, y, w, h});
   }

   private static final class Glide {
      float from;
      float to;
      long start;
      float nanos;
   }
}
