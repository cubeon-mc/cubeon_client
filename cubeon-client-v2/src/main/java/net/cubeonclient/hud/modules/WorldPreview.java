package net.cubeonclient.hud.modules;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface WorldPreview {
   float[] WHOLE_VIEW = new float[]{0.0F, 0.0F, 1.0F, 1.0F};

   default void previewOpened() {
   }

   default void previewClosed() {
   }

   default float[] previewFocus() {
      return WHOLE_VIEW;
   }

   default String previewNote() {
      return null;
   }

   default boolean previewHolds() {
      return false;
   }

   default void previewHeld(boolean down) {
   }

   default boolean previewNeedsFirstPerson() {
      return true;
   }

   default boolean previewsRealSize() {
      return false;
   }

   default void previewOverlay(GuiGraphicsExtractor graphics) {
   }
}
