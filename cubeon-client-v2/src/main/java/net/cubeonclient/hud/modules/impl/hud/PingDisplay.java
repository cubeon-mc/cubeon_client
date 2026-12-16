package net.cubeonclient.hud.modules.impl.hud;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.network.PingProbe;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;

public class PingDisplay extends Module {
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final BooleanSetting colorByLatency = this.register(new BooleanSetting("color_by_latency", "Color text based on server latency", true));
   private final HudTextCache<String> text = new HudTextCache<>(250L);

   public PingDisplay() {
      super("PingDisplay", "Shows network latency", Category.HUD);
      this.getHudAppearance().textColor.visibleWhen(() -> !this.colorByLatency.getValue());
   }

   @Override
   public boolean hasHudContent() {
      return this.isHudPreview() || this.isHudEditing() || !mc.hasSingleplayerServer();
   }

   @Override
   protected boolean hasLiveHudContent() {
      return !mc.hasSingleplayerServer();
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      long ping = this.isHudSample() ? 42L : PingProbe.CLIENT.value(mc.getConnection(), System.nanoTime());
      return ping >= 0L ? "Ping: " + ping + " ms" : "Ping: --";
   }

   @Override
   public void onTick() {
      if (!mc.hasSingleplayerServer() && mc.getConnection() != null) {
         Long token = PingProbe.CLIENT.request(mc.getConnection(), System.nanoTime());
         if (token != null) {
            mc.getConnection().send(new ServerboundPingRequestPacket(token));
         }
      } else {
         PingProbe.CLIENT.reset();
      }
   }

   @Override
   protected void onDisable() {
      PingProbe.CLIENT.reset();
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudPreview() || this.isInGame() && this.hasHudContent()) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         this.drawHudText(graphics, this.text(), x, y, this.getHudAppearance().textColor());
         graphics.pose().popMatrix();
      }
   }

   @Override
   public int getHudWidth() {
      return mc.font.width(this.text()) + 12;
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
