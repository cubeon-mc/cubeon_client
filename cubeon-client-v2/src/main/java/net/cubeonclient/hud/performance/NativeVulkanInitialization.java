package net.cubeonclient.hud.performance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class NativeVulkanInitialization {
   public static final String MARKER = ".cubeonclient-native-vulkan-once";
   public static final String BORDERLESS_MARKER = ".cubeonclient-vulkan-borderless-once";

   private NativeVulkanInitialization() {
   }

   public static boolean consume(Path gameDirectory) throws IOException {
      Path marker = gameDirectory.resolve(".cubeonclient-native-vulkan-once");
      if (!Files.isRegularFile(marker)) {
         return false;
      } else {
         return !"26.3".equals(Files.readString(marker)) ? false : Files.deleteIfExists(marker);
      }
   }

   public static boolean borderlessOnce(Path gameDirectory, String backend) throws IOException {
      if (backend != null && backend.contains("vulkan")) {
         Path marker = gameDirectory.resolve(".cubeonclient-vulkan-borderless-once");
         if (Files.exists(marker)) {
            return false;
         }

         Files.writeString(marker, "1");
         return true;
      } else {
         return false;
      }
   }
}
