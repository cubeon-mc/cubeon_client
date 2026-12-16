package net.cubeonclient.hud.mixin.client;

import com.cubeon.client.hud.screen.SkinLibraryScreen;
import java.awt.Desktop;
import java.util.Locale;
import java.util.Optional;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.screens.ClickGUIScreen;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.cubeonclient.hud.launcher.LauncherSkinPreference;
import net.cubeonclient.hud.launcher.OptionalMenuIntegrations;
import net.cubeonclient.hud.launcher.TitleCompact;
import net.cubeonclient.hud.layout.MoreMenuHit;
import net.cubeonclient.hud.servers.ScreenHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastIds;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.cubeonclient.hud.port.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends net.cubeonclient.hud.port.LegacyScreen {
   @Shadow private boolean showPauseMenu;
   @Unique
   private long cubeonclient$shownAt;
   @Unique
   private boolean cubeonclient$started;
   @Unique
   private static boolean cubeonclient$skipIntro;

   protected PauseScreenMixin(Component title) {
      super(title);
   }

   @Unique
   private static boolean cubeonclient$usesCubeonMenu() {
      return LauncherSkinPreference.isCubeOnClientSkinEnabled() && !ClientPreferences.flag("vanilla_pause_menu", false);
   }

   @Inject(method = "init", at = @At("HEAD"), cancellable = true)
   private void onInit(CallbackInfo ci) {
      if (this.showsMenu() && cubeonclient$usesCubeonMenu()) {
         ci.cancel();
      }
   }

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void onExtractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.showsMenu() && cubeonclient$usesCubeonMenu()) {
         Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         if (!this.cubeonclient$started) {
            this.cubeonclient$started = true;
            this.cubeonclient$shownAt = cubeonclient$skipIntro ? 0L : System.nanoTime();
            cubeonclient$skipIntro = false;
         }

         LauncherRenderer.serverMenuLabel = null;
         DisplaySpace.push(graphics);
         LauncherRenderer.renderPause(
            graphics, DisplaySpace.mouseX(mouseX), DisplaySpace.mouseY(mouseY), this.cubeonclient$shownAt
         );
         DisplaySpace.pop(graphics);

         for (AbstractWidget widget : ScreenHooks.widgets(this)) {
            widget.render(graphics, mouseX, mouseY, delta);
         }


         ci.cancel();
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void onExtractVanillaRenderState(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.showsMenu() && !cubeonclient$usesCubeonMenu()) {
         DisplaySpace.push(graphics);
         LauncherRenderer.renderVanillaOverlay(
            graphics, net.minecraft.client.Minecraft.getInstance().font, DisplaySpace.width(), DisplaySpace.height(), DisplaySpace.mouseX(mouseX), DisplaySpace.mouseY(mouseY)
         );
         DisplaySpace.pop(graphics);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
      int mouseX = DisplaySpace.mouseX(event.x());
      int mouseY = DisplaySpace.mouseY(event.y());
      Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      Screen self = this;
      if (this.showsMenu()
         && !cubeonclient$usesCubeonMenu()
         && event.button() == 0
         && LauncherRenderer.isSkinToggleClicked(DisplaySpace.width(), DisplaySpace.height(), mouseX, mouseY)) {
         MenuShell.click();
         LauncherSkinPreference.togglePause();
         cubeonclient$skipIntro = true;
         mc.setScreen(new PauseScreen(this.showsMenu()));
         return true;
      }

      if (!this.showsMenu()) {
         return super.mouseClicked(event, bl);
      }

      if (!cubeonclient$usesCubeonMenu()) {
         return super.mouseClicked(event, bl);
      }

      String clicked = LauncherRenderer.getClickedButton(mouseX, mouseY);
      if (!MoreMenuHit.owns(clicked)) {
         for (AbstractWidget widget : ScreenHooks.widgets(self)) {
            if (widget.visible && widget.active && widget.isMouseOver(event.x(), event.y())) {
               return super.mouseClicked(event, bl);
            }
         }
      }

      if (event.button() == 0) {
         if (TitleCompact.menuClick(clicked, true)) {
            return true;
         }

         if (clicked == null) {
            return true;
         }

         MenuShell.click();
         switch (clicked) {
            case "useminecraftui":
               LauncherSkinPreference.togglePause();
               cubeonclient$skipIntro = true;
               mc.setScreen(new PauseScreen(this.showsMenu()));
               break;
            case "pause_backtogame":
               mc.setScreen(null);
               mc.mouseHandler.grabMouse();
               break;
            case "client_settings":
               mc.setScreen(ClickGUIScreen.openFresh());
               break;
            case "chat":
               OptionalMenuIntegrations.openMenuAction(clicked, self);
               break;
            case "pause_multiplayer":
               mc.setScreen(new JoinMultiplayerScreen(self));
               break;
            case "pause_options":
            case "settings":
               mc.setScreen(new OptionsScreen(self, mc.options));
               break;
            case "pause_open_to_lan":
            case "pause_world_options":
               if (mc.level != null) {
                  mc.setScreen(new ShareToLanScreen(self));
               }
               break;
            case "pause_disconnect":
               mc.getReportingContext().draftReportHandled(mc, self, () -> net.cubeonclient.hud.servers.Leave.world(mc), true);
               break;
            case "pause_advancements":
               mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
               break;
            case "pause_cosmetics":
               SkinLibraryScreen.open(self);
               break;
            case "pause_statistics":
               mc.setScreen(new StatsScreen(self, mc.player.getStats()));
               break;
            case "pause_player_reporting":
               mc.setScreen(new SocialInteractionsScreen());
               break;
            case "pause_minecraftfolder":
               openGameDirectory(mc);
               break;
            case "flashback_record_start":
               OptionalMenuIntegrations.startFlashbackRecording();
               break;
            case "flashback_record_finish":
               OptionalMenuIntegrations.finishFlashbackRecording();
               break;
            case "flashback_record_pause":
               OptionalMenuIntegrations.pauseFlashbackRecording(true);
               break;
            case "flashback_record_resume":
               OptionalMenuIntegrations.pauseFlashbackRecording(false);
               break;
            case "flashback_record_cancel":
               OptionalMenuIntegrations.confirmCancelFlashbackRecording();
         }

         return true;
      } else {
         return event.button() == 1 && LauncherRenderer.dismiss();
      }
   }

   private static void openGameDirectory(Minecraft mc) {
      boolean opened = false;
      if (isWindows()) {
         try {
            new ProcessBuilder("explorer.exe", mc.gameDirectory.getAbsolutePath()).start();
            opened = true;
         } catch (Exception var4) {
         }
      }

      if (!opened) {
         try {
            if (Desktop.isDesktopSupported()) {
               Desktop.getDesktop().open(mc.gameDirectory);
               opened = true;
            }
         } catch (Exception var3) {
         }
      }

      if (!opened) {
         SystemToast.add(
            mc.getToasts(), SystemToastIds.PERIODIC_NOTIFICATION, Component.literal("CubeOnClient"), Component.literal("Could not open folder")
         );
      }
   }

   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   private boolean showsMenu() {
      return this.showPauseMenu;
   }
}
