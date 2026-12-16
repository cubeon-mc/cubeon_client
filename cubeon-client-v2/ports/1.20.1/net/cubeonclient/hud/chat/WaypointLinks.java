package net.cubeonclient.hud.chat;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.cubeonclient.hud.port.ClassicClick;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;

public final class WaypointLinks {
   public static final ResourceLocation ADD = new ResourceLocation("cubeonclient", "add_waypoint");
   public static final String BUTTON = "[+ Waypoint]";
   private static final Pattern PLACE = Pattern.compile("(?<![\\w.$-])(?<!\\d )(-?\\d{1,8}) (-?\\d{1,4}) (-?\\d{1,8}) \\((overworld|nether|end)\\)");
   private static final Pattern NAMED = Pattern.compile("(?:^|[>»›\\]:]\\s*)([^<>\\[\\]:»›]{1,40}?):\\s*$");
   private static final int FARTHEST = 30000000;

   private WaypointLinks() {
   }

   private static WaypointsModule module() {
      ModuleManager manager = ModuleManager.getInstance();
      return manager == null ? null : manager.getModule(WaypointsModule.class);
   }

   public static Component marked(Component message) {
      if (message == null) {
         return null;
      }

      WaypointsModule module = module();
      if (module != null && module.isEnabled()) {
         String plain = message.getString();
         if (plain.indexOf("(overworld)") < 0 && plain.indexOf("(nether)") < 0 && plain.indexOf("(end)") < 0) {
            return message;
         }

         if (plain.contains("[+ Waypoint]")) {
            return message;
         }

         Matcher place = PLACE.matcher(plain);
         if (!place.find()) {
            return message;
         }

         int x;
         int y;
         int z;
         try {
            x = Integer.parseInt(place.group(1));
            y = Integer.parseInt(place.group(2));
            z = Integer.parseInt(place.group(3));
         } catch (NumberFormatException notANumber) {
            return message;
         }

         if (Math.abs(x) <= 30000000 && Math.abs(z) <= 30000000) {
            String name = "";
            Matcher named = NAMED.matcher(plain.substring(0, place.start()));
            if (named.find()) {
               name = clean(named.group(1));
            }

            String payload = x + " " + y + " " + z + " " + place.group(4) + " " + name;
            Component button = Component.literal("[+ Waypoint]")
               .withStyle(
                  style -> style.withColor(TextColor.fromRgb((Fx.GREEN & 0xFFFFFF)))
                     .withClickEvent(new ClassicClick(ADD, Optional.of(StringTag.valueOf(payload))))
                     .withHoverEvent(new net.minecraft.network.chat.HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("Add this place as a waypoint")))
               );
            return Component.empty().append(message).append(" ").append(button);
         } else {
            return message;
         }
      } else {
         return message;
      }
   }

   public static boolean clicked(ClickEvent click) {
      if (click instanceof ClassicClick custom && ADD.equals(custom.id())) {
         try {
            custom.payload().<String>map(Tag::getAsString).ifPresent(WaypointLinks::add);
         } catch (RuntimeException var3) {
         }

         return true;
      } else {
         return false;
      }
   }

   private static void add(String payload) {
      Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      WaypointsModule module = module();
      if (module != null && mc != null && mc.player != null && mc.level != null) {
         if (!module.isEnabled()) {
            module.say(Component.literal("Switch the Waypoints mod on to save places").withStyle(ChatFormatting.RED));
         } else {
            String[] parts = payload.split(" ", 5);
            if (parts.length >= 4) {
               int x;
               int y;
               int z;
               try {
                  x = Integer.parseInt(parts[0]);
                  y = Integer.parseInt(parts[1]);
                  z = Integer.parseInt(parts[2]);
               } catch (NumberFormatException notANumber) {
                  return;
               }

               if (Math.abs(x) <= 30000000 && Math.abs(z) <= 30000000 && Math.abs(y) <= 9999) {
                  String dimension = WaypointsModule.dimensionFromWord(parts[3]);
                  if (dimension == null) {
                     dimension = module.currentDimension();
                  }

                  WaypointsModule.Waypoint saved = module.waypointAt(x, y, z, dimension);
                  if (saved != null) {
                     module.say(Component.literal("Already saved as " + saved.name).withStyle(ChatFormatting.GRAY));
                  } else {
                     WaypointsModule.Waypoint made = module.place(x, y, z, dimension, parts.length > 4 ? clean(parts[4]) : "");
                     module.say(
                        Component.literal("◆ ")
                           .withStyle(style -> style.withColor(made.color & 16777215))
                           .append(Component.literal("Saved " + made.name + "  ·  ").withStyle(style -> style.withColor(16777215)))
                           .append(Component.literal(x + ", " + y + ", " + z).withStyle(ChatFormatting.GRAY))
                     );
                  }
               }
            }
         }
      }
   }

   private static String clean(String name) {
      return name == null ? "" : WaypointsModule.cleanName(net.minecraft.SharedConstants.filterText(name.replaceAll("§.", "")));
   }
}
