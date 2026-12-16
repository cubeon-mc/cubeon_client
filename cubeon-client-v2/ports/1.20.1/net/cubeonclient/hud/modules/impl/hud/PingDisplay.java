package net.cubeonclient.hud.modules.impl.hud;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.network.PingProbe;
import net.minecraft.client.gui.GuiGraphics;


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
      long ping = this.isHudSample() ? 42L : latency();
      return ping >= 0L ? "Ping: " + ping + " ms" : "Ping: --";
   }

   private long latency(){var info=mc.player==null?null:net.cubeonclient.hud.port.ClassicPlayers.find(mc.player.getGameProfile().getName());return info==null?-1:info.getLatency();}

   @Override
   protected void onDisable() {
      PingProbe.CLIENT.reset();
   }

   @Override
   public void onRender(GuiGraphics graphics, float tickDelta) {
      if (this.isHudPreview() || this.isInGame() && this.hasHudContent()) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushPose();
         graphics.pose().translate(x, y, 0);
         graphics.pose().scale(scale, scale, 1);
         graphics.pose().translate(-x, -y, 0);
         this.drawHudText(graphics, this.text(), x, y, this.getHudAppearance().textColor());
         graphics.pose().popPose();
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
