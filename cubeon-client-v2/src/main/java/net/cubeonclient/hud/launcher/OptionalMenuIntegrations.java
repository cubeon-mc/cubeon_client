package net.cubeonclient.hud.launcher;

import com.mojang.blaze3d.Blaze3D;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.client.CubeOnCoreClient;
import net.cubeonclient.hud.CubeOnClientMod;
import net.cubeonclient.hud.gui.screens.SocialsScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class OptionalMenuIntegrations {
   private static final String FLASHBACK_ID = "flashback";
   private static final String FLASHBACK_MAIN = "com.moulberry.flashback.Flashback";
   private static final String FLASHBACK_REPLAY_SCREEN = "com.moulberry.flashback.screen.select_replay.SelectReplayScreen";
   private static final boolean FLASHBACK_LOADED = FabricLoader.getInstance().isModLoaded("flashback");
   private static Boolean flashbackReplaysAvailable;
   private static Method flashbackIncompatibleModsMethod;
   private static Constructor<?> flashbackReplayScreenConstructor;
   private static Boolean flashbackRecordingAvailable;
   private static Class<?> flashbackClass;
   private static Field flashbackRecorderField;
   private static Method flashbackIsInReplayMethod;
   private static Method flashbackStartRecordingMethod;
   private static Method flashbackFinishRecordingMethod;
   private static Method flashbackPauseRecordingMethod;
   private static Method flashbackCancelRecordingMethod;
   private static Method recorderIsPausedMethod;

   private OptionalMenuIntegrations() {
   }

   public static boolean openMenuAction(String action, Screen parent) {
      Minecraft mc = Minecraft.getInstance();
      switch (action) {
         case "chat":
            SocialsScreen.open(parent);
            return true;
         case "camera":
            File screenshots = new File(mc.gameDirectory, "screenshots");
            Blaze3D.openUri((screenshots.isDirectory() ? screenshots : mc.gameDirectory).toURI());
            return true;
         default:
            return false;
      }
   }

   private static Screen alertWithBack(Screen parent, Component title, Component message) {
      final Runnable back = () -> Minecraft.getInstance().gui.setScreen(parent);
      return new AlertScreen(back, title, message) {
         public void onClose() {
            back.run();
         }
      };
   }

   public static boolean isFlashbackReplaysAvailable() {
      if (!FLASHBACK_LOADED) {
         return false;
      }

      if (flashbackReplaysAvailable != null) {
         return flashbackReplaysAvailable;
      }

      try {
         Class<?> mainClass = flashbackClass();
         flashbackIncompatibleModsMethod = requireStaticMethod(mainClass, "getReplayIncompatibleMods", List.class);
         Class<?> replayScreenClass = loadOptionalClass("com.moulberry.flashback.screen.select_replay.SelectReplayScreen");
         if (!Screen.class.isAssignableFrom(replayScreenClass)) {
            throw new NoSuchMethodException("Flashback replay selector is not a Minecraft screen");
         }

         flashbackReplayScreenConstructor = replayScreenClass.getConstructor(Screen.class);
         requireFlashbackResource("icon_pixelated.png");
         flashbackReplaysAvailable = true;
      } catch (Throwable error) {
         disableFlashbackReplays("the expected replay API or icon is unavailable", error);
      }

      return Boolean.TRUE.equals(flashbackReplaysAvailable);
   }

   public static boolean isFlashbackRecordingAvailable() {
      if (!FLASHBACK_LOADED) {
         return false;
      }

      if (flashbackRecordingAvailable != null) {
         return flashbackRecordingAvailable;
      }

      try {
         Class<?> mainClass = flashbackClass();
         flashbackRecorderField = mainClass.getField("RECORDER");
         if (!Modifier.isStatic(flashbackRecorderField.getModifiers())) {
            throw new NoSuchFieldException("Flashback.RECORDER is no longer static");
         }

         recorderIsPausedMethod = requireInstanceMethod(flashbackRecorderField.getType(), "isPaused", boolean.class);
         flashbackIsInReplayMethod = requireStaticMethod(mainClass, "isInReplay", boolean.class);
         flashbackStartRecordingMethod = requireStaticMethod(mainClass, "startRecordingReplay", void.class);
         flashbackFinishRecordingMethod = requireStaticMethod(mainClass, "finishRecordingReplay", void.class);
         flashbackPauseRecordingMethod = requireStaticMethod(mainClass, "pauseRecordingReplay", void.class, boolean.class);
         flashbackCancelRecordingMethod = requireStaticMethod(mainClass, "cancelRecordingReplay", void.class);
         requireFlashbackResource("icon_pixelated_start.png");
         requireFlashbackResource("icon_pixelated_finish.png");
         requireFlashbackResource("icon_pixelated_pause.png");
         requireFlashbackResource("icon_pixelated_cancel.png");
         flashbackRecordingAvailable = true;
      } catch (Throwable error) {
         disableFlashbackRecording("the expected recording API or icons are unavailable", error);
      }

      return Boolean.TRUE.equals(flashbackRecordingAvailable);
   }

   public static boolean openFlashbackReplays(Screen parent) {
      if (!isFlashbackReplaysAvailable()) {
         return false;
      }

      try {
         Minecraft minecraft = Minecraft.getInstance();
         List<String> incompatibleMods = (List<String>)flashbackIncompatibleModsMethod.invoke(null);
         if (!minecraft.hasShiftDown() && incompatibleMods != null && !incompatibleMods.isEmpty()) {
            String mods = String.join(", ", incompatibleMods);
            Component description = Component.translatable("flashback.incompatible_with_viewing_description")
               .append(Component.literal(mods).withStyle(ChatFormatting.RED));
            minecraft.gui.setScreen(alertWithBack(parent, Component.translatable("flashback.incompatible_with_viewing"), description));
            return true;
         } else if (flashbackReplayScreenConstructor.newInstance(parent) instanceof Screen screen) {
            minecraft.gui.setScreen(screen);
            return true;
         } else {
            throw new IllegalStateException("Flashback returned a non-screen replay selector");
         }
      } catch (Throwable error) {
         disableFlashbackReplays("opening the replay selector failed", error);
         reportFailure("Flashback", "The incompatible Replays button was disabled", error);
         return false;
      }
   }

   public static OptionalMenuIntegrations.FlashbackRecordingState getFlashbackRecordingState() {
      if (!isFlashbackRecordingAvailable()) {
         return OptionalMenuIntegrations.FlashbackRecordingState.HIDDEN;
      }

      try {
         if ((Boolean)flashbackIsInReplayMethod.invoke(null)) {
            return OptionalMenuIntegrations.FlashbackRecordingState.HIDDEN;
         }

         Object recorder = flashbackRecorderField.get(null);
         if (recorder == null) {
            return OptionalMenuIntegrations.FlashbackRecordingState.READY;
         }

         Method isPaused = recorderIsPausedMethod;
         if (!isPaused.getDeclaringClass().isInstance(recorder)) {
            isPaused = requireInstanceMethod(recorder.getClass(), "isPaused", boolean.class);
            recorderIsPausedMethod = isPaused;
         }

         return (Boolean)isPaused.invoke(recorder)
            ? OptionalMenuIntegrations.FlashbackRecordingState.PAUSED
            : OptionalMenuIntegrations.FlashbackRecordingState.RECORDING;
      } catch (Throwable error) {
         disableFlashbackRecording("reading the recording state failed", error);
         return OptionalMenuIntegrations.FlashbackRecordingState.HIDDEN;
      }
   }

   public static boolean startFlashbackRecording() {
      return !isFlashbackRecordingAvailable() ? false : invokeFlashbackAndClosePause(flashbackStartRecordingMethod);
   }

   public static boolean finishFlashbackRecording() {
      return !isFlashbackRecordingAvailable() ? false : invokeFlashbackAndClosePause(flashbackFinishRecordingMethod);
   }

   public static boolean pauseFlashbackRecording(boolean paused) {
      return !isFlashbackRecordingAvailable() ? false : invokeFlashbackAndClosePause(flashbackPauseRecordingMethod, paused);
   }

   public static boolean confirmCancelFlashbackRecording() {
      if (!isFlashbackRecordingAvailable()) {
         return false;
      }

      try {
         Minecraft minecraft = Minecraft.getInstance();
         minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
               if (invokeFlashback(flashbackCancelRecordingMethod)) {
                  minecraft.gui.setScreen(null);
               }
            } else {
               minecraft.gui.setScreen(new PauseScreen(true));
            }
         }, Component.translatable("flashback.confirm_cancel_recording"), Component.translatable("flashback.confirm_cancel_recording_description")));
         return true;
      } catch (Throwable error) {
         disableFlashbackRecording("opening the cancel confirmation failed", error);
         reportFailure("Flashback", "The incompatible recording buttons were disabled", error);
         return false;
      }
   }

   private static boolean invokeFlashbackAndClosePause(Method method, Object... arguments) {
      if (!invokeFlashback(method, arguments)) {
         return false;
      }

      Minecraft.getInstance().gui.setScreen(null);
      return true;
   }

   private static boolean invokeFlashback(Method method, Object... arguments) {
      if (!isFlashbackRecordingAvailable()) {
         return false;
      }

      try {
         method.invoke(null, arguments);
         return true;
      } catch (Throwable error) {
         disableFlashbackRecording("performing a recording action failed", error);
         reportFailure("Flashback", "The incompatible recording buttons were disabled", error);
         return false;
      }
   }

   private static Class<?> flashbackClass() throws ClassNotFoundException {
      if (flashbackClass == null) {
         flashbackClass = loadOptionalClass("com.moulberry.flashback.Flashback");
      }

      return flashbackClass;
   }

   private static Class<?> loadOptionalClass(String className) throws ClassNotFoundException {
      return Class.forName(className, false, OptionalMenuIntegrations.class.getClassLoader());
   }

   private static Method requireStaticMethod(Class<?> owner, String name, Class<?> returnType, Class<?>... parameterTypes) throws ReflectiveOperationException {
      Method method = owner.getMethod(name, parameterTypes);
      if (Modifier.isStatic(method.getModifiers()) && returnType.isAssignableFrom(method.getReturnType())) {
         return method;
      } else {
         throw new NoSuchMethodException(owner.getName() + "." + name + " has an incompatible signature");
      }
   }

   private static Method requireInstanceMethod(Class<?> owner, String name, Class<?> returnType, Class<?>... parameterTypes) throws ReflectiveOperationException {
      Method method = owner.getMethod(name, parameterTypes);
      if (!Modifier.isStatic(method.getModifiers()) && returnType.isAssignableFrom(method.getReturnType())) {
         return method;
      } else {
         throw new NoSuchMethodException(owner.getName() + "." + name + " has an incompatible signature");
      }
   }

   private static void requireFlashbackResource(String path) {
      Identifier id = Identifier.fromNamespaceAndPath("flashback", path);
      if (Minecraft.getInstance().getResourceManager().getResource(id).isEmpty()) {
         throw new IllegalStateException("Missing Flashback resource " + id);
      }
   }

   private static void disableFlashbackReplays(String reason, Throwable error) {
      flashbackReplaysAvailable = false;
      logDisabled("Flashback replay", reason, error);
   }

   private static void disableFlashbackRecording(String reason, Throwable error) {
      flashbackRecordingAvailable = false;
      logDisabled("Flashback recording", reason, error);
   }

   private static void logDisabled(String integration, String reason, Throwable error) {
      CubeOnClientMod.LOGGER.warn("Disabled optional {} integration because {}", new Object[]{integration, reason, unwrap(error)});
   }

   private static Throwable unwrap(Throwable error) {
      return error instanceof InvocationTargetException invocation && invocation.getCause() != null ? invocation.getCause() : error;
   }

   private static void reportFailure(String integration, String message, Throwable error) {
      CubeOnClientMod.LOGGER.error("{} integration failed: {}", new Object[]{integration, message, unwrap(error)});
      Minecraft minecraft = Minecraft.getInstance();
      SystemToast.add(minecraft.gui.toastManager(), SystemToastId.PERIODIC_NOTIFICATION, Component.literal(integration), Component.literal(message));
   }

   public enum FlashbackRecordingState {
      HIDDEN,
      READY,
      RECORDING,
      PAUSED;
   }
}
