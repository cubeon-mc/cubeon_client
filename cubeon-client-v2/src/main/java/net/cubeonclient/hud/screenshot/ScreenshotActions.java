package net.cubeonclient.hud.screenshot;

import java.io.File;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Custom;
import net.minecraft.network.chat.ClickEvent.OpenFile;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

public final class ScreenshotActions {
   public static final Identifier COPY = Identifier.fromNamespaceAndPath("cubeonclient", "copy_screenshot");
   private static final Map<String, File> TAKEN = new ConcurrentHashMap<>();
   private static final ExecutorService COPIER = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "CubeOnClient screenshot copy");
      thread.setDaemon(true);
      return thread;
   });

   private ScreenshotActions() {
   }

   public static Consumer<Component> wrap(Consumer<Component> chat) {
      return line -> {
         Component name = fileName(line);
         File file = name == null ? null : savedFile(name);
         if (file == null) {
            chat.accept(line);
         } else {
            TAKEN.put(file.getName(), file);
            chat.accept(ours(name, file));
            if (ImageClipboard.supported()) {
               COPIER.execute(() -> announce(ImageClipboard.copy(file)));
            }
         }
      };
   }

   public static boolean clicked(ClickEvent click) {
      if (click instanceof Custom custom && COPY.equals(custom.id())) {
         File file = custom.payload().<Object>flatMap(Tag::asString).map(TAKEN::get).orElse(null);
         if (file != null && ImageClipboard.supported()) {
            COPIER.execute(() -> announce(ImageClipboard.copy(file)));
         }

         return true;
      } else {
         return false;
      }
   }

   private static Component fileName(Component line) {
      if (line.getContents() instanceof TranslatableContents text && "screenshot.success".equals(text.getKey())) {
         Object[] args = text.getArgs();
         return args.length > 0 && args[0] instanceof Component name ? name : null;
      } else {
         return null;
      }
   }

   private static File savedFile(Component name) {
      return name.getStyle().getClickEvent() instanceof OpenFile open ? open.file() : null;
   }

   private static Component ours(Component name, File file) {
      MutableComponent line = english()
         ? Component.literal("Screenshot saved as ").append(name)
         : Component.translatable("screenshot.success", new Object[]{name});
      if (ImageClipboard.supported()) {
         line.append(" ").append(button("[Copy]", ChatFormatting.GREEN, new Custom(COPY, Optional.of(StringTag.valueOf(file.getName()))), "Copy to clipboard"));
      }

      line.append(" ").append(button("[Open]", ChatFormatting.AQUA, new OpenFile(file.getAbsoluteFile()), "Open screenshot"));
      return line;
   }

   private static boolean english() {
      try {
         String code = Minecraft.getInstance().getLanguageManager().getSelected();
         return code == null || code.startsWith("en_");
      } catch (RuntimeException failure) {
         return true;
      }
   }

   private static Component button(String label, ChatFormatting color, ClickEvent click, String hint) {
      return Component.literal(label).withStyle(style -> style.withColor(color).withClickEvent(click).withHoverEvent(new ShowText(Component.literal(hint))));
   }

   private static void announce(boolean copied) {
      Minecraft minecraft = Minecraft.getInstance();
      Component message = copied
         ? Component.literal("Screenshot copied to clipboard").withStyle(ChatFormatting.GREEN)
         : Component.literal("Couldn't copy the screenshot").withStyle(ChatFormatting.RED);
      minecraft.execute(() -> minecraft.gui.hud.setOverlayMessage(message, false));
   }
}
