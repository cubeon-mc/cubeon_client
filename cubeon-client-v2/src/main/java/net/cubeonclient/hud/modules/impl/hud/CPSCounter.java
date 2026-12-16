package net.cubeonclient.hud.modules.impl.hud;

import java.util.ArrayDeque;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CPSCounter extends Module {
   private static CPSCounter instance;
   private final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
   private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
   private final HudTextCache<String> text = new HudTextCache<>();

   public CPSCounter() {
      super("CPSCounter", "Clicks per second counter", Category.HUD);
      instance = this;
   }

   public static void onMousePress(int button) {
      CPSCounter module = instance;
      if (module != null && module.isEnabled() && mc.player != null && mc.gui.screen() == null) {
         long now = System.currentTimeMillis();
         if (button == 1) {
            module.leftClicks.add(now);
         } else if (button == 3) {
            module.rightClicks.add(now);
         }
      }
   }

   @Override
   public void onTick() {
      long now = System.currentTimeMillis();

      while (!this.leftClicks.isEmpty() && now - this.leftClicks.peek() > 1000L) {
         this.leftClicks.poll();
      }

      while (!this.rightClicks.isEmpty() && now - this.rightClicks.peek() > 1000L) {
         this.rightClicks.poll();
      }
   }

   @Override
   protected void onDisable() {
      this.leftClicks.clear();
      this.rightClicks.clear();
   }

   private String text() {
      return this.text.get(this.isHudSample(), this::buildText);
   }

   private String buildText() {
      return this.isHudSample() ? "CPS: 6 | 0" : "CPS: " + this.leftClicks.size() + " | " + this.rightClicks.size();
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
