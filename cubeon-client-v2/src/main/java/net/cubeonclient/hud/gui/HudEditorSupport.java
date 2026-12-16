package net.cubeonclient.hud.gui;

import java.util.List;
import java.util.function.Supplier;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.layout.HudEditorInteraction;
import net.cubeonclient.hud.layout.HudPosition;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudEditorSupport {
   public final HudEditorInteraction input;
   private float helpShown;
   private long helpAt;

   public HudEditorSupport(Supplier<List<Module>> modules) {
      this(modules, () -> CubeOnClientMod.getInstance().getModuleManager().saveConfig());
   }

   public HudEditorSupport(Supplier<List<Module>> modules, Runnable changed) {
      this.input = new HudEditorInteraction(modules, changed);
   }

   public void layout() {
      this.input.layout(DisplaySpace.width(), DisplaySpace.height());
   }

   public boolean selected(Module module) {
      return this.input.selection.contains(module);
   }

   public HudPosition primary() {
      return this.input.selection.first();
   }

   public boolean key(int key, int modifiers) {
      HudEditorInteraction.Key action = switch (key) {
         case 43 -> HudEditorInteraction.Key.TAB;
         case 44 -> HudEditorInteraction.Key.SPACE;
         case 79 -> HudEditorInteraction.Key.RIGHT;
         case 80 -> HudEditorInteraction.Key.LEFT;
         case 81 -> HudEditorInteraction.Key.DOWN;
         case 82 -> HudEditorInteraction.Key.UP;
         default -> HudEditorInteraction.Key.OTHER;
      };
      return this.input.key(action, (modifiers & 192) != 0, (modifiers & 3) != 0);
   }

   public static int mouseButton(int button) {
      return button == 1 ? 0 : (button == 3 ? 1 : 2);
   }

   public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      this.layout();
      if (this.input.selection.isSelecting() && this.input.selection.wasDragged()) {
         int[] rect = this.input.selection.rectangle();
         graphics.fill(rect[0], rect[1], rect[0] + rect[2], rect[1] + rect[3], Fx.alpha(Fx.GREEN, 48));
         CubeOnUI.outline(graphics, rect[0], rect[1], rect[2], rect[3], 0xFF46BA34);
      }

      int[] geo = this.input.help.geometry();
      int bx = geo[0];
      int by = geo[1];
      int size = geo[2];
      boolean hover = mouseX >= bx && mouseX < bx + size && mouseY >= by && mouseY < by + size;
      boolean lit = hover || this.input.help.isOpen();
      Fx.glassPlate(graphics, bx, by, size, size, Math.max(4, size / 4), lit ? 1.0F : 0.0F);
      Fx.textCentered(graphics, "?", bx + size / 2.0F, by + size / 2.0F, size * 0.5F, true, lit ? -1 : -2236963);
      long now = System.nanoTime();
      float step = this.helpAt == 0L ? 1.0F : Math.min(1.0F, (float)(now - this.helpAt) / 1.6E8F);
      this.helpAt = now;
      this.helpShown = this.input.help.isOpen() ? Math.min(1.0F, this.helpShown + step) : Math.max(0.0F, this.helpShown - step);
      if (!(this.helpShown <= 0.0F)) {
         float left = 1.0F - this.helpShown;
         HudStack.setFade(1.0F - left * left * left);

         try {
            float k = this.input.help.scale();
            int px = bx;
            int py = geo[3];
            Fx.glassPlate(graphics, px, py, geo[4], geo[5], Math.round(14.0F * k), 0.0F);
            Fx.text(graphics, "Shortcuts", px + Math.round(16.0F * k), py + Math.round(24.0F * k), 15.0F * k, true, -1);
            String[][] rows = this.input.help.rows();

            for (int i = 0; i < rows.length; i++) {
               int rowY = py + Math.round((46 + i * 33) * k);
               int rowH = Math.round(26.0F * k);
               Fx.round(graphics, px + Math.round(14.0F * k), rowY, Math.round(146.0F * k), rowH, Math.round(7.0F * k), Fx.CHIP);
               Fx.text(graphics, rows[i][0], px + Math.round(24.0F * k), rowY + rowH / 2.0F, 12.5F * k, false, -1);
               Fx.text(graphics, rows[i][1], px + Math.round(174.0F * k), rowY + rowH / 2.0F, 12.5F * k, false, -2236963);
            }
         } finally {
            HudStack.endFade();
         }
      }
   }
}
