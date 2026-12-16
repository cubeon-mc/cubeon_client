package net.cubeonclient.hud.api.input;

public interface InputHandler {
   boolean mouseClicked(double var1, double var3, int var5);

   boolean mouseReleased(double var1, double var3, int var5);

   boolean mouseDragged(double var1, double var3, int var5, double var6, double var8);

   boolean mouseScrolled(double var1, double var3, double var5, double var7);

   boolean keyPressed(int var1, int var2, int var3);

   boolean keyReleased(int var1, int var2, int var3);

   boolean charTyped(char var1, int var2);
}
