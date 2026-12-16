package net.cubeonclient.hud.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class CubeOnFonts {
   private static final CubeOnFonts.Typeface ACTIVE_TYPEFACE = CubeOnFonts.Typeface.INTER;
   private static final float FIXED_MINECRAFT_UI_SCALE = 2.0F;
   private static final Resource INTER_SEMIBOLD = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "fx-legacy-s"));
   private static final Resource INTER_BOLD = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "fx-legacy-b"));
   private static final Resource INTER_BOLD_14 = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "fx-legacy-t"));
   private static final Resource MINECRAFT_UNIFORM = new Resource(Identifier.fromNamespaceAndPath("minecraft", "uniform"));
   private static final Resource MATERIAL_SYMBOLS_ROUNDED = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "material-symbols-rounded"));
   private static final Resource MATERIAL_SYMBOLS_ROUNDED_FILLED = new Resource(
      Identifier.fromNamespaceAndPath("cubeon-client", "material-symbols-rounded-filled")
   );

   private CubeOnFonts() {
   }

   public static Component body(String text) {
      return styled(text, CubeOnFonts.TextRole.BODY);
   }

   public static Component strong(String text) {
      return styled(text, CubeOnFonts.TextRole.STRONG);
   }

   public static Component title(String text) {
      return styled(text, CubeOnFonts.TextRole.TITLE);
   }

   public static Component moduleName(String text) {
      return Component.literal(text);
   }

   public static CubeOnFonts.Typeface activeTypeface() {
      return ACTIVE_TYPEFACE;
   }

   public static float bodyScale() {
      return configuredUiScale();
   }

   public static float strongScale() {
      return configuredUiScale();
   }

   public static float titleScale() {
      return configuredUiScale();
   }

   private static float configuredUiScale() {
      return ACTIVE_TYPEFACE != CubeOnFonts.Typeface.MINECRAFT_DEFAULT && ACTIVE_TYPEFACE != CubeOnFonts.Typeface.NUNITO ? 1.45F : 2.0F;
   }

   private static Component styled(String text, CubeOnFonts.TextRole role) {
      Style style;
      if (ACTIVE_TYPEFACE == CubeOnFonts.Typeface.NUNITO) {
         style = Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "nunito")));
         if (role != CubeOnFonts.TextRole.BODY) {
            style = style.withBold(true);
         }
      } else if (ACTIVE_TYPEFACE == CubeOnFonts.Typeface.MINECRAFT_DEFAULT) {
         style = Style.EMPTY;
      } else if (ACTIVE_TYPEFACE == CubeOnFonts.Typeface.MINECRAFT_UNIFORM) {
         style = Style.EMPTY.withFont(MINECRAFT_UNIFORM);
         if (role != CubeOnFonts.TextRole.BODY) {
            style = style.withBold(true);
         }
      } else {
         Resource font = switch (role) {
            case BODY -> INTER_SEMIBOLD;
            case STRONG -> INTER_BOLD;
            case TITLE -> INTER_BOLD_14;
         };
         int gui = guiScaledScreen();
         if (gui > 0) {
            String kind = role == CubeOnFonts.TextRole.BODY ? "s" : (role == CubeOnFonts.TextRole.STRONG ? "b" : "t");
            font = new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "fx-legacy-" + kind + "-g" + gui));
         }

         style = Style.EMPTY.withFont(font);
      }

      return Component.literal(text).withStyle(style);
   }

   private static Style guiStyle() {
      Minecraft mc = Minecraft.getInstance();
      int gui = Math.max(1, Math.min(4, mc.getWindow().getGuiScale()));
      return Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "fx-gui-s-g" + gui)));
   }

   public static Component gui(String text) {
      return Component.literal(text).withStyle(guiStyle());
   }

   public static void styleInput(Object box, String hint) {
      if (box instanceof EditBox edit) {
         edit.addFormatter((value, position) -> FormattedCharSequence.forward(value, guiStyle()));
         edit.setTextShadow(false);
         if (hint != null) {
            edit.setHint(Component.literal(hint).withStyle(guiStyle().withColor(9078419)));
         }
      }
   }

   private static int guiScaledScreen() {
      Minecraft mc = Minecraft.getInstance();
      Screen screen = mc.gui.screen();
      if (screen == null) {
         return 0;
      }

      String name = screen.getClass().getName();
      boolean displaySpace = name.startsWith("net.cubeonclient.hud.gui.screens.");
      return displaySpace ? 0 : Math.max(1, Math.min(4, mc.getWindow().getGuiScale()));
   }

   public static Component materialSymbol(String symbol) {
      return Component.literal(symbol).withStyle(Style.EMPTY.withFont(MATERIAL_SYMBOLS_ROUNDED));
   }

   public static Component filledMaterialSymbol(String symbol) {
      return Component.literal(symbol).withStyle(Style.EMPTY.withFont(MATERIAL_SYMBOLS_ROUNDED_FILLED));
   }

   public static Component materialSymbolLabel(String symbol, String label) {
      return Component.empty().append(materialSymbol(symbol)).append(Component.literal(" " + label));
   }

   public static Component filledMaterialSymbolLabel(String symbol, String label) {
      return Component.empty().append(filledMaterialSymbol(symbol)).append(Component.literal(" " + label));
   }

   public static final class Symbols {
      public static final String ALIGN_HORIZONTAL_CENTER = "\ue00f";
      public static final String ALIGN_VERTICAL_CENTER = "\ue011";
      public static final String APPS = "\ue5c3";
      public static final String ARROW_BACK = "\ue5c4";
      public static final String CHECKROOM = "\uf19e";
      public static final String CLOSE = "\ue5cd";
      public static final String DASHBOARD = "\ue871";
      public static final String DASHBOARD_CUSTOMIZE = "\ue99b";
      public static final String DELETE = "\ue872";
      public static final String DIAMOND = "\uead5";
      public static final String DESKTOP_WINDOWS = "\ue30c";
      public static final String DIRECTIONS_RUN = "\ue566";
      public static final String FAVORITE = "\ue87e";
      public static final String FOLDER_OPEN = "\ue2c8";
      public static final String FORUM = "\ue8af";
      public static final String GRID_VIEW = "\ue9b0";
      public static final String GROUP = "\uea21";
      public static final String HANDYMAN = "\uf10b";
      public static final String LOGOUT = "\ue9ba";
      public static final String MANAGE_ACCOUNTS = "\uf02e";
      public static final String PERSON = "\uf0d3";
      public static final String PHOTO_CAMERA = "\ue412";
      public static final String REPORT = "\ue160";
      public static final String REMOVE = "\ue15b";
      public static final String RESTART_ALT = "\uf053";
      public static final String SEARCH = "\uef7a";
      public static final String SETTINGS = "\ue8b8";
      public static final String SPACE_DASHBOARD = "\ue66b";
      public static final String SPEED = "\ue9e4";
      public static final String BAR_CHART = "\ue26b";
      public static final String EMOJI_EVENTS = "\uea23";
      public static final String STOREFRONT = "\uea12";
      public static final String VISIBILITY = "\ue8f4";

      private Symbols() {
      }
   }

   private enum TextRole {
      BODY,
      STRONG,
      TITLE;
   }

   public enum Typeface {
      INTER,
      MINECRAFT_DEFAULT,
      MINECRAFT_UNIFORM,
      NUNITO;
   }
}
