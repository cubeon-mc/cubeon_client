package net.cubeonclient.hud.background;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * Loads a user supplied title-screen background from
 * {@code config/cubeonclient/backgrounds/}.
 *
 * <p>PNG, JPG/JPEG, GIF and video files (MP4, WebM, MKV, MOV) are accepted.
 * Animated GIFs and videos are played back. Video frames are extracted with
 * the {@code ffmpeg} executable when it is available.</p>
 *
 * <p>A file named {@code background.*} directly inside
 * {@code config/cubeonclient/} is used as a fallback so existing setups keep
 * working.</p>
 */
public final class CustomBackground {
   private static final String[] EXTENSIONS = new String[]{"png", "jpg", "jpeg", "gif", "mp4", "webm", "mkv", "mov", "m4v"};
   private static final String[] VIDEOS = new String[]{"mp4", "webm", "mkv", "mov", "m4v"};
   private static final int MAX_FRAMES = 48;
   private static final int VIDEO_FPS = 8;
   private static final int VIDEO_MAX_WIDTH = 1280;
   private static final int PHOTO_MAX_WIDTH = 2048;
   private static final long RESCAN_NANOS = 1_000_000_000L;
   private static final String[] FALLBACK_NAMES = new String[]{"background.png", "background.jpg", "background.jpeg", "background.gif", "background.mp4", "background.webm"};

   private static final List<Identifier> IDS = new ArrayList<>();
   private static final List<Integer> WIDTHS = new ArrayList<>();
   private static final List<Integer> HEIGHTS = new ArrayList<>();
   private static final List<Integer> DELAYS = new ArrayList<>();
   private static long totalDelay;
   private static long lastScan = Long.MIN_VALUE;
   private static long loadedStamp = Long.MIN_VALUE;
   private static Path loadedFile;
   private static boolean broken;

   private CustomBackground() {
   }

   public static Path folder() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("cubeonclient").resolve("backgrounds");
   }

   public static void openFolder() {
      try {
         Path folder = folder();
         Files.createDirectories(folder);
         Path readme = folder.resolve("README.txt");
         if (!Files.exists(readme)) {
            Files.writeString(
               readme,
               "CubeOn Client background\n"
                  + "========================\n\n"
                  + "Drop a photo (PNG, JPG), an animated GIF or a video\n"
                  + "(MP4, WebM, MKV, MOV) in this folder to use it as the title-screen\n"
                  + "and pause-menu background.\n\n"
                  + "The first supported file in this folder is used. Videos need the\n"
                  + "ffmpeg executable to be installed. Restart the game (or reopen the\n"
                  + "title screen) after adding or replacing the file.\n",
               StandardCharsets.UTF_8
            );
         }

         Blaze3D.openUri(folder.toUri());
      } catch (Exception ignored) {
      }
   }

   public static boolean render(GuiGraphicsExtractor g, int width, int height, int dim) {
      ensureLoaded();
      if (broken || IDS.isEmpty()) {
         return false;
      }

      int frame = frameAt(Util.getMillis());
      Identifier id = IDS.get(frame);
      int texW = WIDTHS.get(frame);
      int texH = HEIGHTS.get(frame);
      if (texW <= 0 || texH <= 0) {
         return false;
      }

      float scale = Math.max((float)width / texW, (float)height / texH);
      int drawW = Math.max(1, Math.round(texW * scale));
      int drawH = Math.max(1, Math.round(texH * scale));
      int x = (width - drawW) / 2;
      int y = (height - drawH) / 2;
      g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, drawW, drawH, texW, texH, texW, texH, -1);
      g.fill(0, 0, width + 1, height + 1, 0x33000000);
      if (dim >>> 24 != 0) {
         g.fill(0, 0, width + 1, height + 1, dim);
      }

      return true;
   }

   private static int frameAt(long millis) {
      if (IDS.size() <= 1 || totalDelay <= 0L) {
         return 0;
      }

      long at = millis % totalDelay;
      for (int i = 0; i < DELAYS.size(); i++) {
         at -= Math.max(20, DELAYS.get(i));
         if (at < 0L) {
            return Math.min(i, IDS.size() - 1);
         }
      }

      return IDS.size() - 1;
   }

   private static void ensureLoaded() {
      long now = System.nanoTime();
      if (lastScan != Long.MIN_VALUE && now - lastScan < RESCAN_NANOS) {
         return;
      }

      lastScan = now;
      Path file = findFile();
      if (file == null) {
         if (!IDS.isEmpty()) {
            releaseAll();
         }

         broken = false;
         return;
      }

      long stamp;
      try {
         stamp = Files.getLastModifiedTime(file).toMillis() ^ Files.size(file);
      } catch (IOException error) {
         return;
      }

      if (file.equals(loadedFile) && stamp == loadedStamp) {
         return;
      }

      if (!load(file, stamp)) {
         broken = true;
      }
   }

   private static Path findFile() {
      Path folder = folder();
      if (Files.isDirectory(folder)) {
         try (var stream = Files.list(folder)) {
            Path found = stream
               .filter(Files::isRegularFile)
               .filter(CustomBackground::supported)
               .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
               .findFirst()
               .orElse(null);
            if (found != null) {
               return found;
            }
         } catch (IOException ignored) {
         }
      }

      Path root = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("cubeonclient");
      for (String name : FALLBACK_NAMES) {
         Path candidate = root.resolve(name);
         if (Files.isRegularFile(candidate)) {
            return candidate;
         }
      }

      return null;
   }

   private static boolean supported(Path path) {
      String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
      for (String extension : EXTENSIONS) {
         if (name.endsWith("." + extension)) {
            return true;
         }
      }

      return false;
   }

   private static boolean load(Path file, long stamp) {
      List<Frame> frames = readFrames(file);
      if (frames.isEmpty()) {
         return false;
      }

      releaseAll();
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      try {
         for (int i = 0; i < frames.size(); i++) {
            Frame frame = frames.get(i);
            int index = i;
            Identifier id = Identifier.fromNamespaceAndPath("cubeon-client", "custom_background/" + index);
            textures.register(id, new DynamicTexture(() -> "CubeOn Client background " + index, frame.image));
            IDS.add(id);
            WIDTHS.add(frame.width);
            HEIGHTS.add(frame.height);
            DELAYS.add(frame.delay);
            totalDelay += Math.max(20, frame.delay);
         }
      } catch (RuntimeException error) {
         releaseAll();
         return false;
      }

      loadedFile = file;
      loadedStamp = stamp;
      broken = false;
      return true;
   }

   private static List<Frame> readFrames(Path file) {
      List<Frame> frames = new ArrayList<>();
      String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
      try {
         if (name.endsWith(".gif")) {
            readGif(file, frames);
         } else if (isVideo(name)) {
            readVideo(file, frames);
         }

         if (frames.isEmpty()) {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null) {
               return frames;
            }

            image = prepare(image);
            frames.add(new Frame(toNative(image), image.getWidth(), image.getHeight(), 100));
         }
      } catch (Exception ignored) {
         frames.clear();
      }

      return frames;
   }

   private static void readGif(Path file, List<Frame> frames) {
      try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile())) {
         if (input == null) {
            return;
         }

         var readers = ImageIO.getImageReaders(input);
         if (!readers.hasNext()) {
            return;
         }

         ImageReader reader = readers.next();
         try {
            reader.setInput(input, false, false);
            int count = Math.min(reader.getNumImages(true), MAX_FRAMES);
            for (int i = 0; i < count; i++) {
               BufferedImage image = reader.read(i);
               if (image == null) {
                  break;
               }

               int delay = 100;
               try {
                  String meta = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0").toString();
                  int at = meta.indexOf("delayTime");
                  if (at >= 0) {
                     int colon = meta.indexOf(':', at);
                     if (colon > 0) {
                        String digits = meta.substring(colon + 1).replaceAll("[^0-9]", " ").trim();
                        String first = digits.isEmpty() ? "" : digits.split("\\s+")[0];
                        if (!first.isEmpty()) {
                           delay = Math.max(20, Math.min(5000, Integer.parseInt(first) * 10));
                        }
                     }
                  }
               } catch (Exception ignored) {
               }

               image = prepare(image);
               frames.add(new Frame(toNative(image), image.getWidth(), image.getHeight(), delay));
            }
         } finally {
            reader.dispose();
         }
      } catch (Exception ignored) {
      }
   }

   private static boolean isVideo(String name) {
      for (String extension : VIDEOS) {
         if (name.endsWith("." + extension)) {
            return true;
         }
      }

      return false;
   }

   private static BufferedImage prepare(BufferedImage image) {
      if (image.getWidth() <= PHOTO_MAX_WIDTH) {
         return image;
      }

      int width = PHOTO_MAX_WIDTH;
      int height = Math.max(1, Math.round(image.getHeight() * (width / (float)image.getWidth())));
      BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
      scaled.getGraphics().drawImage(image.getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH), 0, 0, null);
      return scaled;
   }

   private static void readVideo(Path file, List<Frame> frames) {
      Path temp = null;
      try {
         temp = Files.createTempDirectory("cubeon-background-");
         Path output = temp.resolve("frame_%03d.png");
         Process process = new ProcessBuilder(
               "ffmpeg", "-v", "error", "-y", "-i", file.toAbsolutePath().toString(),
               "-vf", "fps=" + VIDEO_FPS + ",scale='min(" + VIDEO_MAX_WIDTH + ",iw)':-2",
               "-frames:v", Integer.toString(MAX_FRAMES),
               output.toAbsolutePath().toString())
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .start();
         if (!process.waitFor(30, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            return;
         }

         if (process.exitValue() != 0) {
            return;
         }

         try (var stream = Files.list(temp)) {
            List<Path> files = stream
               .filter(path -> path.getFileName().toString().endsWith(".png"))
               .sorted()
               .toList();
            for (Path frame : files) {
               BufferedImage image = ImageIO.read(frame.toFile());
               if (image == null) {
                  break;
               }

               image = prepare(image);
               frames.add(new Frame(toNative(image), image.getWidth(), image.getHeight(), Math.round(1000.0F / VIDEO_FPS)));
            }
         }
      } catch (Exception ignored) {
      } finally {
         if (temp != null) {
            try (var stream = Files.walk(temp)) {
               stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                  try {
                     Files.deleteIfExists(path);
                  } catch (IOException ignored) {
                  }
               });
            } catch (IOException ignored) {
            }
         }
      }
   }

   private static NativeImage toNative(BufferedImage image) {
      NativeImage nativeImage = new NativeImage(image.getWidth(), image.getHeight(), false);
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int argb = image.getRGB(x, y);
            int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF);
            nativeImage.setPixelABGR(x, y, abgr);
         }
      }

      return nativeImage;
   }

   private static void releaseAll() {
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      for (Identifier id : IDS) {
         try {
            textures.release(id);
         } catch (RuntimeException ignored) {
         }
      }

      IDS.clear();
      WIDTHS.clear();
      HEIGHTS.clear();
      DELAYS.clear();
      totalDelay = 0L;
   }

   private record Frame(NativeImage image, int width, int height, int delay) {
   }
}
