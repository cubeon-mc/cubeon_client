package net.cubeonclient.hud.modules.impl.hud;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.network.TpsTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ServerTPS extends Module {
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final HudTextCache<String> text = new HudTextCache<>(500L);

   public ServerTPS() {
      super("ServerTPS", "Server TPS estimated from game-time packets", Category.HUD);
   }

   private String text() {
      return !this.isHudSample() && mc.hasSingleplayerServer() && mc.isPaused() ? "TPS: Paused" : this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      return this.isHudSample() ? "TPS: 20.0" : "TPS: " + TpsTracker.SERVER.text(mc.getConnection()).replace(" TPS", "");
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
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
