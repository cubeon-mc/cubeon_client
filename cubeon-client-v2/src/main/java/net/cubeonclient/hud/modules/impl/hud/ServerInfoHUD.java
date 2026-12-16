package net.cubeonclient.hud.modules.impl.hud;

import net.cubeonclient.hud.layout.ServerAddress;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ServerInfoHUD extends Module {
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));

   public ServerInfoHUD() {
      super("ServerInfo", "Shows the connected server address", Category.HUD);
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      int x = this.getHudX();
      int y = this.getHudY();
      float scale = this.getHudScale();
      graphics.pose().pushMatrix();
      try {
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         this.drawHudText(graphics, this.address(), x, y, this.getHudAppearance().textColor());
      } finally {
         graphics.pose().popMatrix();
      }
   }

   @Override
   public int getHudWidth() {
      return mc.font.width(this.address()) + 12;
   }

   private String address() {
      var server = mc.level == null ? null : mc.getCurrentServer();
      return ServerAddress.display(server == null ? null : server.ip);
   }

   @Override
   public int getHudHeight() {
      return 13;
   }
}
