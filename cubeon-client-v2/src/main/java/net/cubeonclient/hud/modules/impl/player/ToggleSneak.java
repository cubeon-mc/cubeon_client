package net.cubeonclient.hud.modules.impl.player;

import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.player.LocalPlayer;

public class ToggleSneak extends Module {
   private static ToggleSneak instance;
   private boolean sneakToggled = false;
   private boolean wasKeyPressed = false;
   private boolean awaitRelease = false;
   private int playerMark;

   public ToggleSneak() {
      super("ToggleSneak", "Press sneak once to toggle sneaking on/off - great for building!", Category.PLAYER);
      instance = this;
   }

   public static boolean filterSneak(boolean physical) {
      ToggleSneak module = instance;
      return module != null && module.isEnabled() ? module.apply(physical) : physical;
   }

   public static boolean isOn() {
      ToggleSneak module = instance;
      return module != null && module.isEnabled();
   }

   public static boolean holdsSneak() {
      ToggleSneak module = instance;
      return module != null && module.isEnabled() && module.sneakToggled && mc.gui.screen() == null && !(Boolean)mc.options.toggleCrouch().get();
   }

   private boolean apply(boolean physical) {
      if ((Boolean)mc.options.toggleCrouch().get()) {
         this.sneakToggled = false;
         this.wasKeyPressed = physical;
         this.awaitRelease = false;
         return physical;
      }

      LocalPlayer player = mc.player;
      int mark = System.identityHashCode(player);
      if (player == null || player.isDeadOrDying() || mark != this.playerMark) {
         this.playerMark = mark;
         this.sneakToggled = false;
      }

      if (mc.gui.screen() != null) {
         this.awaitRelease = true;
         return physical;
      }

      if (this.awaitRelease) {
         if (physical) {
            this.wasKeyPressed = true;
            return this.sneakToggled;
         }

         this.awaitRelease = false;
      }

      if (physical && !this.wasKeyPressed) {
         this.sneakToggled = !this.sneakToggled;
      }

      this.wasKeyPressed = physical;
      return this.sneakToggled;
   }

   @Override
   protected void onEnable() {
      this.sneakToggled = false;
      this.wasKeyPressed = false;
      this.awaitRelease = true;
   }

   @Override
   public void onInputSuppressed() {
      this.awaitRelease = true;
   }

   @Override
   protected void onDisable() {
      this.sneakToggled = false;
      this.wasKeyPressed = false;
      this.awaitRelease = false;
   }

   public boolean isSneakToggled() {
      return this.sneakToggled;
   }
}
