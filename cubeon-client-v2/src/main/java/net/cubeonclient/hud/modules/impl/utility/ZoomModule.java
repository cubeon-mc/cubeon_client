package net.cubeonclient.hud.modules.impl.utility;

import com.cubeon.client.hud.Zoom;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.io.IOException;
import java.nio.file.Files;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.input.ZoomActivation;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;

public class ZoomModule extends Module {
   private final NumberSetting zoomLevel = register(new NumberSetting("zoom_level", "Maximum zoom multiplier", 4, 1.25, Zoom.MAX, 0.25));
   private final KeybindSetting activationKey = register(new KeybindSetting("activation_key", "Hold to zoom", InputConstants.KEY_Z));
   private final NumberSetting activationModifiers = register(new NumberSetting("activation_modifiers", "Activation key modifiers", 0, 0, 963, 1));
   private final ZoomActivation activation = new ZoomActivation();
   private boolean held;
   private boolean debugChord;

   public ZoomModule() {
      super("Zoom", "Hold for Cubeon zoom and scroll to adjust the view", Category.UTILITY);
      activationKey.setDisplayName("Zoom key");
      activationModifiers.visibleWhen(() -> false);
      setEnabled(true);
   }

   public static float initialLevel() {
      ModuleManager manager = ModuleManager.getInstance();
      ZoomModule zoom = manager == null ? null : manager.getModule(ZoomModule.class);
      return zoom == null ? 4.0F : zoom.zoomLevel.getFloatValue();
   }

   public int getActivationModifiers() {
      return activationModifiers.getIntValue();
   }

   public void setActivationKey(int key, int modifiers) {
      activationKey.setKey(key);
      activationModifiers.setValue((double)modifiers);
      stopZoom();
   }

   public void migrateLegacyBinding() {
      if (getKeyBinding() != 0) {
         setActivationKey(getKeyBinding(), getKeyModifiers());
         setKeyBinding(0, 0);
      }
   }

   public void importLegacyOptions() {
      try {
         for (String line : Files.readAllLines(mc.gameDirectory.toPath().resolve("options.txt"))) {
            if (line.startsWith("key_key.cubeon-client.zoom:") || line.startsWith("key_key.cubeonclient.zoom:")) {
               Key key = InputConstants.getKey(line.substring(line.indexOf(':') + 1));
               if (key.getValue() > 0) {
                  setActivationKey(key.getType() == Type.MOUSE ? GameplayInput.mouseCode(key.getValue()) : key.getValue(), 0);
               }
               return;
            }
         }
      } catch (IOException | IllegalArgumentException ignored) {
      }
   }

   @Override
   protected void onDisable() {
      stopZoom();
   }

   @Override
   public void onInputSuppressed() {
      stopZoom();
   }

   private void stopZoom() {
      held = false;
      activation.reset();
      Zoom.resetView();
   }

   @Override
   public void onTick() {
      int key = activationKey.getKey();
      int modifiers = 0;
      if (InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229)) modifiers |= 3;
      if (InputConstants.isKeyDown(224) || InputConstants.isKeyDown(228)) modifiers |= 192;
      if (InputConstants.isKeyDown(226) || InputConstants.isKeyDown(230)) modifiers |= 768;
      int required = activationModifiers.getIntValue();
      boolean down = GameplayInput.isKeyDown(key);
      if (key > 0 && (InputConstants.isKeyDown(60) || debugChord)) {
         debugChord = down;
         down = false;
      }
      down &= ZoomActivation.modifiersMatch(modifiers & required, required, 3);
      held = activation.update(isEnabled(), key != 0, GameplayInput.eligible(), true, down);
      Zoom.setHeld(held);
   }

   public boolean held() {
      return held && GameplayInput.eligible();
   }

   public boolean blocksSaveToolbar() {
      if (!held() || mc.options.keySaveHotbarActivator.isUnbound()) return false;
      Key bound = KeyMappingHelper.getBoundKeyOf(mc.options.keySaveHotbarActivator);
      int code = bound.getType() == Type.MOUSE ? GameplayInput.mouseCode(bound.getValue()) : bound.getValue();
      return code != 0 && code == activationKey.getKey();
   }

   public double sensitivityFactor() {
      return held() ? Zoom.lookFactor() : 1.0;
   }

   public double applyZoom(double fov) {
      if (!isEnabled() || !GameplayInput.eligible()) {
         Zoom.resetView();
         return fov;
      }
      onTick();
      return fov * Zoom.fovFactor(held);
   }

   public boolean scroll(double amount) {
      if (!isEnabled() || !Double.isFinite(amount) || amount == 0) return false;
      onTick();
      if (!held()) return false;
      Zoom.onScroll(amount);
      return true;
   }
}
