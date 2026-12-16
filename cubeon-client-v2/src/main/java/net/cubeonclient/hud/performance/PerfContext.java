package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class PerfContext {
   private static volatile PerfContext.Machine machine;
   private static volatile Boolean launcherOpen;

   private PerfContext() {
   }

   public static PerfContext.Machine machine() {
      PerfContext.Machine known = machine;
      if (known != null) {
         return known;
      }

      String card = "unknown";
      String vendor = "unknown";
      String driver = "unknown";
      String backend = "unknown";

      try {
         DeviceInfo info = RenderSystem.getDevice().getDeviceInfo();
         card = info.name();
         vendor = info.vendorName();
         driver = info.driverInfo();
         backend = info.backendName();
      } catch (RuntimeException var10) {
      }

      String processor = System.getenv("PROCESSOR_IDENTIFIER");
      long systemBytes = 0L;
      if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean system) {
         systemBytes = system.getTotalMemorySize();
      }

      known = new PerfContext.Machine(
         card,
         vendor,
         driver,
         backend,
         processor == null ? "unknown" : processor,
         Runtime.getRuntime().availableProcessors(),
         (int)(Runtime.getRuntime().maxMemory() >> 20),
         (int)(systemBytes >> 20),
         System.getProperty("java.version", "unknown"),
         FabricLoader.getInstance().getAllMods().size()
      );
      machine = known;
      return known;
   }

   public static PerfContext.Scene scene() {
      Minecraft client = Minecraft.getInstance();
      Options options = client.options;
      Window window = client.getWindow();
      return new PerfContext.Scene(
         window.getWidth(),
         window.getHeight(),
         (Boolean)options.fullscreen().get(),
         (Boolean)options.exclusiveFullscreen().get(),
         (Integer)options.framerateLimit().get(),
         (Boolean)options.enableVsync().get(),
         options.getEffectiveRenderDistance(),
         client.level == null ? 0 : client.level.getEntityCount(),
         client.level == null ? 0 : client.level.players().size(),
         client.hasSingleplayerServer()
      );
   }

   public static void lookForLauncher() {
      CompletableFuture.runAsync(
         () -> {
            try {
               launcherOpen = ProcessHandle.allProcesses()
                  .anyMatch(
                     process -> process.info()
                        .command()
                        .map(command -> command.toLowerCase(Locale.ROOT))
                        .filter(command -> command.contains("cubeonclient") && !command.contains("java") && !command.contains("jre") && !command.contains("jdk"))
                        .isPresent()
                  );
            } catch (RuntimeException failure) {
               launcherOpen = null;
            }
         }
      );
   }

   public static Boolean launcherOpen() {
      return launcherOpen;
   }

   public static String line() {
      PerfContext.Machine m = machine();
      PerfContext.Scene s = scene();
      Boolean launcher = launcherOpen;
      return m.graphicsCard()
         + " ("
         + m.backend()
         + ", "
         + m.driver()
         + "), "
         + m.processor()
         + ", "
         + m.threads()
         + " threads, game memory "
         + m.gameMemoryMb()
         + " MB of "
         + m.systemMemoryMb()
         + " MB, Java "
         + m.java()
         + ", "
         + m.mods()
         + " mods; "
         + s.width()
         + "x"
         + s.height()
         + (s.fullscreen() ? (s.exclusiveFullscreen() ? " exclusive fullscreen" : " borderless") : " windowed")
         + ", limit "
         + (s.fpsLimit() >= 260 ? "unlimited" : String.valueOf(s.fpsLimit()))
         + (s.vsync() ? " vsync" : "")
         + ", render distance "
         + s.renderDistance()
         + ", "
         + s.entities()
         + " entities, "
         + s.players()
         + " players, "
         + (s.singleplayer() ? "singleplayer" : "server")
         + ", launcher "
         + (launcher == null ? "unknown" : (launcher ? "open" : "closed"));
   }

   public record Machine(
      String graphicsCard,
      String graphicsVendor,
      String driver,
      String backend,
      String processor,
      int threads,
      int gameMemoryMb,
      int systemMemoryMb,
      String java,
      int mods
   ) {
   }

   public record Scene(
      int width,
      int height,
      boolean fullscreen,
      boolean exclusiveFullscreen,
      int fpsLimit,
      boolean vsync,
      int renderDistance,
      int entities,
      int players,
      boolean singleplayer
   ) {
   }
}
