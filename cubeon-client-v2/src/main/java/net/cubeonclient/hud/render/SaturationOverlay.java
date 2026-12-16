package net.cubeonclient.hud.render;

import com.cubeon.client.ui.ClientUi;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.input.FoodPreview;
import net.cubeonclient.hud.layout.FoodIcons;
import net.cubeonclient.hud.mixin.client.FoodDataAccessor;
import net.cubeonclient.hud.modules.impl.hud.SaturationHUD;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.gamerules.GameRules;

public final class SaturationOverlay {
   private static final Minecraft MC = Minecraft.getInstance();
   private static final boolean APPLESKIN = FabricLoader.getInstance().isModLoaded("appleskin");
   private static volatile SaturationOverlay.Snapshot snapshot;
   private static final AtomicBoolean pending = new AtomicBoolean();
   private static final FoodIcons.Rect<GuiGraphicsExtractor> FILL = (graphics, left, top, right, bottom, color) -> graphics.fill(
      left, top, right, bottom, color
   );

   private SaturationOverlay() {
   }

   public static void tick() {
      IntegratedServer server = MC.getSingleplayerServer();
      if (server == null || MC.player == null) {
         snapshot = null;
      } else if (pending.compareAndSet(false, true)) {
         UUID id = MC.player.getUUID();
         server.execute(
            () -> {
               try {
                  ServerPlayer player = server.getPlayerList().getPlayer(id);
                  if (player != null) {
                     FoodData food = player.getFoodData();
                     snapshot = new SaturationOverlay.Snapshot(
                        server,
                        id,
                        food.getFoodLevel(),
                        food.getSaturationLevel(),
                        ((FoodDataAccessor)food).cubeonclient$exhaustion(),
                        (Boolean)player.level().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION)
                     );
                  }
               } finally {
                  pending.set(false);
               }
            }
         );
      }
   }

   public static void release() {
      snapshot = null;
      pending.set(false);
   }

   private static SaturationOverlay.Snapshot authoritative() {
      SaturationOverlay.Snapshot value = snapshot;
      return value != null && MC.player != null && value.server == MC.getSingleplayerServer() && value.player.equals(MC.player.getUUID()) ? value : null;
   }

   public static boolean exact() {
      return authoritative() != null;
   }

   public static float saturation() {
      SaturationOverlay.Snapshot value = authoritative();
      return value == null ? MC.player.getFoodData().getSaturationLevel() : value.saturation;
   }

   private static SaturationHUD module() {
      ModuleManager manager = ModuleManager.getInstance();
      return manager == null ? null : manager.getModule(SaturationHUD.class);
   }

   private static FoodProperties food() {
      if (MC.player == null) {
         return null;
      }

      FoodProperties main = (FoodProperties)MC.player.getMainHandItem().get(DataComponents.FOOD);
      FoodProperties value = main == null ? (FoodProperties)MC.player.getOffhandItem().get(DataComponents.FOOD) : main;
      return value == null || !MC.player.getFoodData().needsFood() && !value.canAlwaysEat() ? null : value;
   }

   public static void hunger(GuiGraphicsExtractor graphics, int y, int right) {
      SaturationHUD module = module();
      if (!APPLESKIN && module != null && module.overlay() && MC.player != null) {
         int hunger = MC.player.getFoodData().getFoodLevel();
         float saturation = saturation();
         if (module.saturationOverlay()) {
            marks(graphics, right, y, 0.0F, saturation, ClientUi.ACCENT_HI, true);
         }

         FoodProperties food = food();
         if (module.foodPreview() && food != null) {
            marks(graphics, right, y, hunger, Math.min(20, hunger + food.nutrition()), -1711276033, false);
            marks(graphics, right, y, saturation, FoodPreview.saturationAfter(hunger, saturation, food.nutrition(), food.saturation()), -1713978575, true);
         }

         SaturationOverlay.Snapshot value = authoritative();
         if (module.exhaustionIndicator() && value != null) {
            graphics.fill(right - 81, y + 10, right, y + 12, -2010897372);
            graphics.fill(right - 81, y + 10, right - 81 + Math.round(81.0F * Math.min(1.0F, value.exhaustion / 4.0F)), y + 12, -2004977599);
         }
      }
   }

   private static void marks(GuiGraphicsExtractor graphics, int right, int y, float from, float to, int color, boolean outline) {
      for (int i = 0; i < 10; i++) {
         FoodIcons.drawRectsFromRight(FILL, graphics, right - i * 8 - 9, y, false, outline, from - i * 2, to - i * 2, color >>> 24);
      }
   }

   public static void health(GuiGraphicsExtractor graphics, int x, int y, int rowHeight) {
      SaturationHUD module = module();
      SaturationOverlay.Snapshot value = authoritative();
      FoodProperties food = food();
      if (!APPLESKIN && module != null && module.overlay() && module.healthPreview() && value != null && food != null) {
         float health = MC.player.getHealth();
         float restored = FoodPreview.healthAfterEating(
            value.hunger, value.saturation, value.exhaustion, food.nutrition(), food.saturation(), MC.player.getMaxHealth() - health, value.regen, false
         );

         for (int heart = 0; heart < Math.ceil((health + restored) / 2.0F); heart++) {
            FoodIcons.drawRects(
               FILL, graphics, x + heart % 10 * 8, y - heart / 10 * rowHeight, true, false, health - heart * 2, health + restored - heart * 2, 128
            );
         }
      }
   }

   public static void debug(GuiGraphicsExtractor graphics) {
      SaturationHUD module = module();
      if (module != null && module.isEnabled() && module.debugInformation() && MC.player != null) {
         SaturationOverlay.Snapshot value = authoritative();
         String text = value == null
            ? String.format(
               Locale.ROOT,
               "Hunger: %d | Saturation: ~%.1f | Exhaustion: unavailable (server support required)",
               MC.player.getFoodData().getFoodLevel(),
               saturation()
            )
            : String.format(
               Locale.ROOT, "Hunger: %d | Saturation: %.1f | Exhaustion: %.2f (integrated server)", value.hunger, value.saturation, value.exhaustion
            );
         graphics.text(MC.font, text, 2, graphics.guiHeight() - 12, -1, true);
      }
   }

   public static void initializeTooltips() {
      ItemTooltipCallback.EVENT.register((ItemTooltipCallback)(stack, context, type, lines) -> {
         SaturationHUD module = module();
         FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
         if (!APPLESKIN && module != null && module.isEnabled() && module.foodTooltips() && food != null && !lines.isEmpty()) {
            Style style = Style.EMPTY.withFont(new Resource(Identifier.fromNamespaceAndPath("cubeon-client", "food")));

            try {
               lines.add(1, Component.literal(icons(food.nutrition(), '\ue000', '\ue001')).withStyle(style));
               lines.add(2, Component.literal(icons(food.saturation(), '\ue002', '\ue003')).withStyle(style));
            } catch (UnsupportedOperationException | IndexOutOfBoundsException var8) {
            }
         }
      });
   }

   private static String icons(float value, char full, char half) {
      StringBuilder text = new StringBuilder();

      for (int i = 0; i < Math.min(20, (int)Math.ceil(value / 2.0F)); i++) {
         text.append(value - i * 2 >= 2.0F ? full : half);
      }

      return text.toString();
   }

   private record Snapshot(Object server, UUID player, int hunger, float saturation, float exhaustion, boolean regen) {
   }
}
