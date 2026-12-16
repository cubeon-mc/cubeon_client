package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

public class CoordinatesModule extends Module {
   private final ModeSetting displayMode = this.register(
      new ModeSetting("display_mode", "Display format", "compact", new String[]{"compact", "detailed", "minimal"})
   );
   private final BooleanSetting showDimension = this.register(new BooleanSetting("show_dimension", "Show dimension", true));
   private final BooleanSetting showDirection = this.register(new BooleanSetting("show_direction", "Show facing direction", true));
   private final BooleanSetting showBiome = this.register(new BooleanSetting("biome", "Show biome", true));
   private final ModeSetting colorMode = this.register(new ModeSetting("color_mode", "Color mode", "static", new String[]{"static", "axis"}));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private static final int[] AXIS_COLORS = new int[]{-43691, -11141291, -11184641};
   private static final Pattern FORMAT_CODE = Pattern.compile("§.");
   private final HudTextCache<CoordinatesModule.Lines> lineCache = new HudTextCache<>();
   private static final String BIOME_LABEL = "Biome: ";
   private static final int BIOME_COLOR = -14685185;
   private static final int SIDE_GAP = 14;

   public CoordinatesModule() {
      super("Coordinates", "Display player coordinates on screen", Category.HUD);
      this.colorMode.visibleWhen(() -> this.displayMode.is("detailed"));
      this.showDimension.visibleWhen(() -> this.displayMode.is("detailed"));
      this.showDirection.visibleWhen(() -> !this.displayMode.is("minimal"));
      this.showBiome.visibleWhen(() -> !this.displayMode.is("minimal"));
   }

   public static void migrateOldBiome(JsonObject root) {
      if (root.has("Biome") && root.get("Biome").isJsonObject()) {
         JsonObject old = root.getAsJsonObject("Biome");
         if (old.has("enabled") && old.get("enabled").isJsonPrimitive() && old.get("enabled").getAsBoolean()) {
            JsonObject coordinates = root.has("Coordinates") && root.get("Coordinates").isJsonObject() ? root.getAsJsonObject("Coordinates") : new JsonObject();
            JsonObject settings = coordinates.has("settings") && coordinates.get("settings").isJsonObject()
               ? coordinates.getAsJsonObject("settings")
               : new JsonObject();
            coordinates.addProperty("enabled", true);
            settings.addProperty("biome", true);
            if (settings.has("display_mode")
               && settings.get("display_mode").isJsonPrimitive()
               && "minimal".equalsIgnoreCase(settings.get("display_mode").getAsString())) {
               settings.addProperty("display_mode", "compact");
            }

            coordinates.add("settings", settings);
            root.add("Coordinates", coordinates);
         }
      }
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame() && mc.player != null) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         if (this.isHudSample()) {
            double playerX = 128.0;
         } else {
            mc.player.getX();
         }

         if (this.isHudSample()) {
            double playerY = 64.0;
         } else {
            mc.player.getY();
         }

         if (this.isHudSample()) {
            double playerZ = -256.0;
         } else {
            mc.player.getZ();
         }

         int lineHeight = 9;
         int currentY = y;
         int maxWidth = 0;
         CoordinatesModule.Lines shown = this.lines();
         String[] lines = shown.text;
         maxWidth = this.contentWidth(shown);
         if (this.background.getValue()) {
            int totalHeight = lines.length * lineHeight + 8;
            this.drawHudPanel(graphics, x - 6, y - 5, maxWidth + 12, totalHeight);
         }

         int textColor = this.getHudAppearance().textColor();
         int alpha = textColor & 0xFF000000;

         for (int i = 0; i < lines.length; i++) {
            int color = this.colorMode.is("axis") && this.displayMode.is("detailed") && i < 3 ? alpha | AXIS_COLORS[i] & 16777215 : textColor;
            if (shown.biome[i] != null) {
               this.drawHudLabel(graphics, "Biome: ", x, currentY, color);
               this.drawHudLabel(graphics, shown.biome[i], x + shown.biomeLabelWidth, currentY, alpha | shown.biomeTint[i] & 16777215);
            } else {
               this.drawHudLabel(graphics, lines[i], x, currentY, color);
            }

            String side = this.sideText(i);
            if (side != null) {
               this.drawHudLabel(graphics, side, x + maxWidth - mc.font.width(side), currentY, color);
            }

            currentY += lineHeight;
         }

         graphics.pose().popMatrix();
      }
   }

   private CoordinatesModule.Lines lines() {
      return this.lineCache.get(this.isHudSample(), this::buildLines);
   }

   private CoordinatesModule.Lines buildLines() {
      return new CoordinatesModule.Lines(this.buildDisplayLines());
   }

   private String[] buildDisplayLines() {
      if (!this.isHudSample() && mc.player == null) {
         return new String[0];
      }

      double playerX = this.isHudSample() ? 128.0 : mc.player.getX();
      double playerY = this.isHudSample() ? 64.0 : mc.player.getY();
      double playerZ = this.isHudSample() ? -256.0 : mc.player.getZ();
      return this.buildDisplayLines(playerX, playerY, playerZ);
   }

   private static String decimals(double value) {
      String text = String.format(Locale.ROOT, "%.2f", value);
      return text.equals("-0.00") ? "0.00" : text;
   }

   private String[] buildDisplayLines(double playerX, double playerY, double playerZ) {
      List<String> lines = new ArrayList<>();
      if (this.displayMode.is("minimal")) {
         lines.add((int)Math.floor(playerX) + ", " + (int)Math.floor(playerY) + ", " + (int)Math.floor(playerZ));
      } else if (this.displayMode.is("compact")) {
         lines.add("X: " + (int)Math.floor(playerX));
         lines.add("Y: " + (int)Math.floor(playerY));
         lines.add("Z: " + (int)Math.floor(playerZ));
         if (this.showBiome.getValue()) {
            lines.add("Biome: " + this.getBiomeName());
         }
      } else {
         lines.add("X: " + decimals(playerX));
         lines.add("Y: " + decimals(playerY));
         lines.add("Z: " + decimals(playerZ));
         if (this.showDirection.getValue()) {
            float yaw = this.isHudSample() ? 0.0F : mc.player.getYRot();
            lines.add(String.format(Locale.ROOT, "Facing: %s (%.1f°)", this.getCardinalDirection(), this.wrapDegrees(yaw)));
         }

         if (this.showDimension.getValue()) {
            lines.add("Dimension: " + this.getDimensionName());
         }

         if (this.showBiome.getValue()) {
            lines.add("Biome: " + this.getBiomeName());
         }

         BlockPos blockPos = this.isHudSample() ? new BlockPos(128, 64, -256) : mc.player.blockPosition();
         lines.add("Block: " + blockPos.getX() + ", " + blockPos.getY() + ", " + blockPos.getZ());
      }

      return lines.toArray(new String[0]);
   }

   static int biomeColor(String name) {
      String id = name.toLowerCase(Locale.ROOT).replace(' ', '_');
      if (has(id, "nether", "crimson", "basalt", "soul_sand")) {
         return -46531;
      } else if (has(id, "warped")) {
         return -14680110;
      } else if (has(id, "end_", "the_end", "small_end")) {
         return -2716417;
      } else if (has(id, "deep_dark")) {
         return -14688042;
      } else if (has(id, "lush")) {
         return -7536850;
      } else if (has(id, "dripstone")) {
         return ClientUi.DIM;
      } else if (has(id, "ocean", "river", "beach")) {
         return has(id, "warm") ? -14685185 : (has(id, "frozen", "cold") ? -8399617 : -13722625);
      } else if (has(id, "mushroom")) {
         return -1676289;
      } else if (has(id, "cherry")) {
         return -30000;
      } else if (has(id, "badlands")) {
         return 0xFFE99696;
      } else if (has(id, "desert")) {
         return -7619;
      } else if (has(id, "savanna")) {
         return -1645010;
      } else if (has(id, "snow", "ice", "frozen", "grove")) {
         return -4198401;
      } else if (has(id, "jungle", "bamboo")) {
         return -14680246;
      } else if (has(id, "swamp", "mangrove")) {
         return -6561731;
      } else if (has(id, "taiga", "pine", "spruce")) {
         return -13700960;
      } else if (has(id, "meadow")) {
         return -9699441;
      } else if (has(id, "forest", "birch")) {
         return -13701038;
      } else {
         return has(id, "plains") ? -11665570 : -14685185;
      }
   }

   private static boolean has(String id, String... words) {
      for (String word : words) {
         if (id.contains(word)) {
            return true;
         }
      }

      return false;
   }

   private String sideText(int line) {
      if (this.displayMode.is("compact") && this.showDirection.getValue() && line <= 1) {
         return line == 0 ? this.getAxisDirection() : this.getCardinalDirection();
      } else {
         return null;
      }
   }

   private int contentWidth(CoordinatesModule.Lines lines) {
      int maxWidth = 0;

      for (int i = 0; i < lines.width.length; i++) {
         int lineWidth = lines.width[i];
         String side = this.sideText(i);
         if (side != null) {
            lineWidth += 14 + mc.font.width(side);
         }

         if (lineWidth > maxWidth) {
            maxWidth = lineWidth;
         }
      }

      return maxWidth;
   }

   private String getAxisDirection() {
      if (!this.isHudSample() && mc.player != null) {
         float yaw = this.wrapDegrees(mc.player.getYRot());
         if (yaw >= -45.0F && yaw < 45.0F) {
            return "+Z";
         } else if (yaw >= 45.0F && yaw < 135.0F) {
            return "-X";
         } else {
            return yaw >= -135.0F && yaw < -45.0F ? "+X" : "-Z";
         }
      } else {
         return "+Z";
      }
   }

   private String getCardinalDirection() {
      if (this.isHudSample()) {
         return "S";
      } else if (mc.player == null) {
         return "?";
      } else {
         float yaw = this.wrapDegrees(mc.player.getYRot());
         if (yaw >= -22.5 && yaw < 22.5) {
            return "S";
         } else if (yaw >= 22.5 && yaw < 67.5) {
            return "SW";
         } else if (yaw >= 67.5 && yaw < 112.5) {
            return "W";
         } else if (yaw >= 112.5 && yaw < 157.5) {
            return "NW";
         } else if (yaw >= 157.5 || yaw < -157.5) {
            return "N";
         } else if (yaw >= -157.5 && yaw < -112.5) {
            return "NE";
         } else if (yaw >= -112.5 && yaw < -67.5) {
            return "E";
         } else {
            return yaw >= -67.5 && yaw < -22.5 ? "SE" : "?";
         }
      }
   }

   private float wrapDegrees(float degrees) {
      degrees %= 360.0F;
      if (degrees >= 180.0F) {
         degrees -= 360.0F;
      }

      if (degrees < -180.0F) {
         degrees += 360.0F;
      }

      return degrees;
   }

   private String getDimensionName() {
      if (this.isHudSample()) {
         return "Overworld";
      }

      if (mc.level == null) {
         return "Unknown";
      }

      String dimension = mc.level.dimension().identifier().getPath();

      return switch (dimension) {
         case "overworld" -> "Overworld";
         case "the_nether" -> "Nether";
         case "the_end" -> "End";
         default -> dimension;
      };
   }

   private String getBiomeName() {
      if (this.isHudSample()) {
         return "Plains";
      } else if (mc.level != null && mc.player != null) {
         BlockPos pos = mc.player.blockPosition();
         Holder<Biome> biomeHolder = mc.level.getBiome(pos);
         String biomePath = biomeHolder.unwrapKey().map(key -> key.identifier().getPath()).orElse("unknown");
         return this.prettifyName(biomePath);
      } else {
         return "Unknown";
      }
   }

   private String prettifyName(String name) {
      String[] parts = name.split("_");
      StringBuilder result = new StringBuilder();

      for (String part : parts) {
         if (!part.isEmpty()) {
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
         }
      }

      return result.toString().trim();
   }

   @Override
   public int getHudWidth() {
      return !this.isHudSample() && mc.player == null ? 120 : this.contentWidth(this.lines()) + 12;
   }

   @Override
   public int getHudHeight() {
      return !this.isHudSample() && mc.player == null ? 33 : this.lines().text.length * 9 + 8;
   }

   private static final class Lines {
      final String[] text;
      final int[] width;
      final String[] biome;
      final int[] biomeTint;
      final int biomeLabelWidth;

      Lines(String[] text) {
         this.text = text;
         this.width = new int[text.length];
         this.biome = new String[text.length];
         this.biomeTint = new int[text.length];
         this.biomeLabelWidth = CoordinatesModule.mc.font.width("Biome: ");

         for (int i = 0; i < text.length; i++) {
            this.width[i] = CoordinatesModule.mc.font.width(CoordinatesModule.FORMAT_CODE.matcher(text[i]).replaceAll(""));
            if (text[i].startsWith("Biome: ")) {
               this.biome[i] = text[i].substring("Biome: ".length());
               this.biomeTint[i] = CoordinatesModule.biomeColor(this.biome[i]);
            }
         }
      }
   }
}
