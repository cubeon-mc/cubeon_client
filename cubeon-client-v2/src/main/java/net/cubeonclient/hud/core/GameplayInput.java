package net.cubeonclient.hud.core;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import net.cubeonclient.hud.input.GameplayInputGate;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.Minecraft;

public final class GameplayInput {
   private static final GameplayInputGate GATE = new GameplayInputGate(512);
   private static final int MOUSE_BUTTONS = 16;
   private static final GameplayInputGate MOUSE_GATE = new GameplayInputGate(16);
   private static final boolean[] MOUSE_DOWN = new boolean[16];
   private static final int KEYS = 512;
   private static final boolean[] KEY_EVENT_DOWN = new boolean[512];
   private static final boolean[] KEY_PRESSED = new boolean[512];
   private static final boolean[] KEY_TICK = new boolean[512];
   private static final int[] KEY_PRESS_MODIFIERS = new int[512];
   private static final boolean[] MOUSE_PRESSED = new boolean[16];
   private static final boolean[] MOUSE_TICK = new boolean[16];
   private static final int[] MOUSE_PRESS_MODIFIERS = new int[16];
   private static boolean keyPressesReported;
   private static boolean mousePressesReported;
   private static boolean inputWasAllowed = true;

   private GameplayInput() {
   }

   public static boolean eligible() {
      Minecraft mc = Minecraft.getInstance();
      return GameplayInputGate.eligible(mc.player != null && mc.level != null, mc.gui.screen() != null, mc.isWindowActive());
   }

   public static void suspend() {
      GATE.suspend();
      MOUSE_GATE.suspend();
      Arrays.fill(KEY_PRESSED, false);
      Arrays.fill(KEY_TICK, false);
      Arrays.fill(MOUSE_PRESSED, false);
      Arrays.fill(MOUSE_TICK, false);
      ModuleManager manager = ModuleManager.getInstance();
      if (manager != null) {
         for (Module module : manager.getModules()) {
            module.onInputSuppressed();
            if (module.isKeyHeld() && module.isEnabled()) {
               module.setEnabled(false);
            }
         }
      }
   }

   public static int mouseCode(int button) {
      return -(button + 1);
   }

   public static boolean isMouseCode(int code) {
      return code < 0;
   }

   public static boolean isKeyboardCode(int code) {
      return code > 0 && code < 512;
   }

   public static void onMouseButton(int button, boolean down) {
      if (button > 0 && button < 16) {
         mousePressesReported = true;
         MOUSE_DOWN[button] = down;
         if (down && eligible()) {
            MOUSE_PRESSED[button] = true;
            MOUSE_PRESS_MODIFIERS[button] = heldModifiers();
         }
      }
   }

   public static boolean isHeld(int key) {
      return key > 0 && key < 512 && (KEY_EVENT_DOWN[key] || InputConstants.isKeyDown(key));
   }

   public static void onKey(int key, boolean down, int modifiers) {
      if (key > 0 && key < 512) {
         keyPressesReported = true;
         boolean fresh = down && !KEY_EVENT_DOWN[key];
         KEY_EVENT_DOWN[key] = down;
         if (fresh && eligible() && !KEY_EVENT_DOWN[60]) {
            KEY_PRESSED[key] = true;
            KEY_PRESS_MODIFIERS[key] = modifiers;
         }
      }
   }

   public static boolean reportsPresses(int code) {
      return code < 0 ? mousePressesReported : keyPressesReported;
   }

   public static boolean pressed(int code, int requiredModifiers) {
      if (code < 0) {
         int button = -code - 1;
         return button > 0 && button < 16 && MOUSE_TICK[button] && covers(MOUSE_PRESS_MODIFIERS[button], requiredModifiers);
      } else {
         return code > 0 && code < 512 && KEY_TICK[code] && covers(KEY_PRESS_MODIFIERS[code], requiredModifiers);
      }
   }

   public static void beginTick() {
      System.arraycopy(KEY_PRESSED, 0, KEY_TICK, 0, 512);
      System.arraycopy(MOUSE_PRESSED, 0, MOUSE_TICK, 0, 16);
      Arrays.fill(KEY_PRESSED, false);
      Arrays.fill(MOUSE_PRESSED, false);

      for (int key = 1; key < 512; key++) {
         if (KEY_EVENT_DOWN[key] && !InputConstants.isKeyDown(key)) {
            KEY_EVENT_DOWN[key] = false;
         }
      }
   }

   public static boolean isKeyDown(int key) {
      if (key == 0) {
         return false;
      }

      if (!eligible()) {
         if (inputWasAllowed) {
            inputWasAllowed = false;
            suspend();
         }

         return false;
      } else {
         inputWasAllowed = true;
         if (key < 0) {
            int button = -key - 1;
            return button > 0 && button < 16 ? MOUSE_GATE.keyDown(button, MOUSE_DOWN[button]) : false;
         } else {
            return key >= 512 ? false : GATE.keyDown(key, InputConstants.isKeyDown(key));
         }
      }
   }

   public static int heldModifiers() {
      int modifiers = 0;
      if (InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229)) {
         modifiers |= 3;
      }

      if (InputConstants.isKeyDown(224) || InputConstants.isKeyDown(228)) {
         modifiers |= 192;
      }

      if (InputConstants.isKeyDown(226) || InputConstants.isKeyDown(230)) {
         modifiers |= 768;
      }

      return modifiers;
   }

   public static boolean modifiersHeld(int required) {
      return covers(heldModifiers(), required);
   }

   private static boolean covers(int held, int required) {
      return ((required & 3) == 0 || (held & 3) != 0) && ((required & 192) == 0 || (held & 192) != 0) && ((required & 768) == 0 || (held & 768) != 0);
   }
}
