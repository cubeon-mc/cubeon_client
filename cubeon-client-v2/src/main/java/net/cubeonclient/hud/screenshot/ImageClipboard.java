package net.cubeonclient.hud.screenshot;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ImageClipboard {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient-Screenshot");
   private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");

   private ImageClipboard() {
   }

   static boolean supported() {
      return WINDOWS;
   }

   static boolean copy(File file) {
      if (!WINDOWS) {
         return false;
      }

      try {
         byte[] png = Files.readAllBytes(file.toPath());
         byte[] dib = null;

         try {
            dib = bitmap(file);
         } catch (Throwable t) {
            LOGGER.warn("Screenshot {}: no bitmap form, copying the PNG form only", file.getName(), t);
         }

         return ImageClipboard.Win32.put(file.getName(), png, dib);
      } catch (Throwable t) {
         LOGGER.warn("Couldn't copy screenshot {}", file.getName(), t);
         return false;
      }
   }

   private static byte[] bitmap(File file) throws IOException {
      BufferedImage image = ImageIO.read(file);
      if (image == null) {
         throw new IOException("not a picture");
      }

      int width = image.getWidth();
      int height = image.getHeight();
      int stride = width * 3 + 3 & -4;
      byte[] out = new byte[40 + stride * height];
      ByteBuffer.wrap(out)
         .order(ByteOrder.LITTLE_ENDIAN)
         .putInt(40)
         .putInt(width)
         .putInt(height)
         .putShort((short)1)
         .putShort((short)24)
         .putInt(0)
         .putInt(stride * height);
      int[] row = new int[width];

      for (int y = 0; y < height; y++) {
         image.getRGB(0, height - 1 - y, width, 1, row, 0, width);
         int at = 40 + y * stride;

         for (int argb : row) {
            out[at++] = (byte)argb;
            out[at++] = (byte)(argb >> 8);
            out[at++] = (byte)(argb >> 16);
         }
      }

      return out;
   }

   private interface Kernel32 extends StdCallLibrary {
      Pointer GlobalAlloc(int var1, long var2);

      Pointer GlobalLock(Pointer var1);

      boolean GlobalUnlock(Pointer var1);

      Pointer GlobalFree(Pointer var1);
   }

   private interface User32 extends StdCallLibrary {
      boolean OpenClipboard(Pointer var1);

      boolean EmptyClipboard();

      Pointer SetClipboardData(int var1, Pointer var2);

      boolean CloseClipboard();

      int RegisterClipboardFormatW(WString var1);
   }

   private static final class Win32 {
      private static final ImageClipboard.User32 USER = (ImageClipboard.User32)Native.load("user32", ImageClipboard.User32.class);
      private static final ImageClipboard.Kernel32 KERNEL = (ImageClipboard.Kernel32)Native.load("kernel32", ImageClipboard.Kernel32.class);
      private static final int CF_DIB = 8;
      private static final int GMEM_MOVEABLE = 2;

      static boolean put(String name, byte[] png, byte[] dib) throws InterruptedException {
         int pngFormat = USER.RegisterClipboardFormatW(new WString("PNG"));
         Pointer pngMemory = pngFormat == 0 ? null : memory(png);
         Pointer dibMemory = dib == null ? null : memory(dib);
         if (pngMemory == null && dibMemory == null) {
            ImageClipboard.LOGGER.warn("Screenshot {}: no memory for the clipboard", name);
            return false;
         }

         boolean open = false;

         for (int attempt = 0; attempt < 20 && !(open = USER.OpenClipboard(null)); attempt++) {
            Thread.sleep(25L);
         }

         if (!open) {
            ImageClipboard.LOGGER.warn("Screenshot {}: the clipboard stayed busy (error {})", name, Native.getLastError());
            free(pngMemory);
            free(dibMemory);
            return false;
         }

         try {
            USER.EmptyClipboard();
            boolean bitmapIn = hand(8, dibMemory, name, "bitmap");
            boolean pngIn = hand(pngFormat, pngMemory, name, "PNG");
            return bitmapIn || pngIn;
         } finally {
            USER.CloseClipboard();
         }
      }

      private static boolean hand(int format, Pointer memory, String name, String form) {
         if (memory == null) {
            return false;
         }

         if (USER.SetClipboardData(format, memory) != null) {
            return true;
         }

         ImageClipboard.LOGGER.warn("Screenshot {}: the clipboard refused the {} form (error {})", new Object[]{name, form, Native.getLastError()});
         free(memory);
         return false;
      }

      private static Pointer memory(byte[] bytes) {
         Pointer memory = KERNEL.GlobalAlloc(2, bytes.length);
         if (memory == null) {
            return null;
         } else {
            Pointer at = KERNEL.GlobalLock(memory);
            if (at == null) {
               KERNEL.GlobalFree(memory);
               return null;
            } else {
               at.write(0L, bytes, 0, bytes.length);
               KERNEL.GlobalUnlock(memory);
               return memory;
            }
         }
      }

      private static void free(Pointer memory) {
         if (memory != null) {
            KERNEL.GlobalFree(memory);
         }
      }
   }
}
