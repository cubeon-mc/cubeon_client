package net.cubeonclient.hud.modules.impl.utility;

import com.cubeon.client.ui.ClientUi;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.layout.HudAppearance;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Notifications extends Module {
   private final ColorSetting messageColor = this.register(new ColorSetting("message_color", "Notification message color", 255, 255, 255));
   private final BooleanSetting moduleToggle = this.register(new BooleanSetting("module_toggle", "Show notification when modules are toggled", true));
   private final BooleanSetting showEnabled = this.register(new BooleanSetting("show_enabled", "Show when modules are enabled", true));
   private final BooleanSetting showDisabled = this.register(new BooleanSetting("show_disabled", "Show when modules are disabled", true));
   private final NumberSetting duration = this.register(new NumberSetting("duration", "How long notifications stay on screen", 3.0, 1.0, 10.0, 0.5));
   private static final int MAX_SHOWN = 5;
   private static final int MAX_WAITING = 20;
   private static final int WIDTH = 160;
   private static final int HEIGHT = 30;
   private static final int GAP = 4;
   private static final long IN_NANOS = 160000000L;
   private static final long OUT_NANOS = 120000000L;
   private static final float GLIDE_TAU_SECONDS = 0.042F;
   private static final long RESUME_GAP_NANOS = 500000000L;
   private static final ArrayDeque<Notifications.Notification> waiting = new ArrayDeque<>();
   private static final List<Notifications.Notification> shown = new ArrayList<>();
   private static long lastFrameNanos;
   private final Notifications.Notification sample = new Notifications.Notification("Module Preview", "CubeOn Client", Notifications.NotificationType.INFO);

   public Notifications() {
      super("Notifications", "Shows popup notifications for module toggles", Category.UTILITY);
      this.moduleToggle.setDisplayName("Module change notifications");
      this.showEnabled.setDisplayName("When a module is enabled");
      this.showDisabled.setDisplayName("When a module is disabled");
      this.showEnabled.visibleWhen(this.moduleToggle::getValue);
      this.showDisabled.visibleWhen(this.moduleToggle::getValue);
   }

   public static void addNotification(String title, String message, Notifications.NotificationType type) {
      waiting.add(new Notifications.Notification(title, message, type));

      while (waiting.size() > 20) {
         waiting.poll();
      }
   }

   public void onModuleToggle(String moduleName, boolean enabled) {
      if (this.isEnabled() && this.moduleToggle.getValue()) {
         if (!enabled || this.showEnabled.getValue()) {
            if (enabled || this.showDisabled.getValue()) {
               String title = enabled ? "Module Enabled" : "Module Disabled";
               Notifications.NotificationType type = enabled ? Notifications.NotificationType.INFO : Notifications.NotificationType.WARNING;
               addNotification(title, moduleName, type);
            }
         }
      }
   }

   @Override
   protected void onDisable() {
      waiting.clear();
      shown.clear();
   }

   private void advance(long now) {
      boolean resumed = lastFrameNanos != 0L && now - lastFrameNanos > 500000000L;
      float seconds = lastFrameNanos != 0L && !resumed ? Math.min(0.1F, (float)(now - lastFrameNanos) / 1.0E9F) : 0.0F;
      lastFrameNanos = now;
      long stayNanos = (long)(this.duration.getValue() * 1.0E9);

      while (!waiting.isEmpty()) {
         if (now - waiting.peek().createdAt >= stayNanos) {
            waiting.poll();
         } else {
            int staying = 0;
            Notifications.Notification oldest = null;

            for (Notifications.Notification n : shown) {
               if (n.leftAt == 0L) {
                  staying++;
                  if (oldest == null) {
                     oldest = n;
                  }
               }
            }

            if (staying >= 5 && oldest != null) {
               oldest.leftAt = now;
            }

            Notifications.Notification next = waiting.poll();
            next.shownAt = now;
            next.placed = false;
            shown.add(next);
         }
      }

      Iterator<Notifications.Notification> each = shown.iterator();

      while (each.hasNext()) {
         Notifications.Notification n = each.next();
         if (n.leftAt == 0L && now - n.shownAt >= stayNanos) {
            n.leftAt = now;
         }

         if (n.leftAt != 0L && (resumed || now - n.leftAt >= 120000000L)) {
            each.remove();
         }
      }

      float glide = seconds <= 0.0F ? 1.0F : 1.0F - (float)Math.exp(-seconds / 0.042F);

      for (int i = 0; i < shown.size(); i++) {
         Notifications.Notification n = shown.get(i);
         float target = i * 34;
         if (!n.placed) {
            n.offset = target;
            n.placed = true;
         } else {
            n.offset = n.offset + (target - n.offset) * glide;
            if (Math.abs(target - n.offset) < 0.25F) {
               n.offset = target;
            }
         }
      }
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudPreview() || this.isInGame()) {
         long now = System.nanoTime();
         this.advance(now);
         List<Notifications.Notification> displayed = shown;
         if (this.isHudSample()) {
            this.sample.shownAt = now - 160000000L;
            this.sample.offset = 0.0F;
            this.sample.placed = true;
            displayed = List.of(this.sample);
         }

         if (!displayed.isEmpty()) {
            float scale = this.getHudScale();
            int originX = this.getHudX();
            int originY = this.getHudY();
            boolean fromLeft = originX + 160.0F * scale / 2.0F < DisplaySpace.width() / 2.0F;
            boolean upward = originY + 30.0F * scale / 2.0F > DisplaySpace.height() / 2.0F;
            boolean single = this.isHudPreviewPanel();
            graphics.pose().pushMatrix();
            graphics.pose().translate(originX, originY);
            graphics.pose().scale(scale, scale);

            for (Notifications.Notification n : displayed) {
               if (single && n != displayed.get(0)) {
                  break;
               }

               float alpha = 1.0F;
               int x = 0;
               long age = now - n.shownAt;
               if (age < 160000000L) {
                  float rest = 1.0F - (float)age / 1.6E8F;
                  float eased = 1.0F - rest * rest * rest;
                  alpha = eased;
                  x = Math.round((1.0F - eased) * 168.0F) * (fromLeft ? -1 : 1);
               }

               if (n.leftAt != 0L) {
                  alpha *= Math.max(0.0F, 1.0F - (float)(now - n.leftAt) / 1.2E8F);
               }

               if (!(alpha < 0.02F)) {
                  int y = upward ? -Math.round(n.offset) : Math.round(n.offset);

                  int accentColor = switch (n.type) {
                     case SUCCESS -> -13721533;
                     case WARNING -> ClientUi.DIM;
                     case ERROR -> 0xFFFF5F5F;
                     default -> 1725422816;
                  };
                  int panelColor = CubeOnUI.withAlpha(
                     this.getHudAppearance().backgroundColor(), (int)(alpha * this.getHudAppearance().opacity.getIntValue())
                  );
                  if (this.getHudAppearance().background.getValue()) {
                     CubeOnUI.hudPanelColored(graphics, x, y, 160, 30, panelColor);
                  }

                  graphics.fill(x + 1, y + 1, x + 4, y + 30 - 1, CubeOnUI.withAlpha(accentColor, (int)(alpha * 255.0F)));
                  this.drawHudLabel(graphics, n.title, x + 8, y + 4, this.getHudAppearance().textColor(alpha));
                  this.drawHudLabel(graphics, n.message, x + 8, y + 16, HudAppearance.scaleAlpha(this.messageColor.getRGB(), alpha));
               }
            }

            graphics.pose().popMatrix();
         }
      }
   }

   @Override
   public int getHudWidth() {
      return 160;
   }

   @Override
   public int getHudHeight() {
      return 30;
   }

   @Override
   protected boolean hasLiveHudContent() {
      return !shown.isEmpty();
   }

   private static class Notification {
      final String title;
      final String message;
      final Notifications.NotificationType type;
      final long createdAt = System.nanoTime();
      long shownAt;
      long leftAt;
      float offset;
      boolean placed;

      Notification(String title, String message, Notifications.NotificationType type) {
         this.title = title;
         this.message = message;
         this.type = type;
      }
   }

   public enum NotificationType {
      INFO,
      SUCCESS,
      WARNING,
      ERROR;
   }
}
