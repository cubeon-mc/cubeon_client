package net.cubeonclient.hud.mixin.client;

import com.mojang.realmsclient.RealmsMainScreen;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.MenuShell;
import net.cubeonclient.hud.gui.screens.ClickGUIScreen;
import net.cubeonclient.hud.launcher.LauncherRenderer;
import net.cubeonclient.hud.launcher.LauncherSkinPreference;
import net.cubeonclient.hud.launcher.OptionalMenuIntegrations;
import net.cubeonclient.hud.launcher.TitleCompact;
import net.cubeonclient.hud.servers.ScreenHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.cubeonclient.hud.port.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends net.cubeonclient.hud.port.LegacyScreen {
   protected TitleScreenMixin(Component title) {
      super(title);
   }

   @Shadow
   private Component getMultiplayerDisabledReason() {
      throw new AssertionError();
   }

   @Inject(method = "init", at = @At("HEAD"), cancellable = true)
   private void onInit(CallbackInfo ci) {
      if (LauncherRenderer.usesCubeonMenu()) {
         ci.cancel();
      }
   }

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void onExtractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (LauncherRenderer.usesCubeonMenu()) {
         Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         Component blocked = this.getMultiplayerDisabledReason();
         LauncherRenderer.multiplayerBlocked = blocked == null ? null : blocked.getString();
         DisplaySpace.push(graphics);
         LauncherRenderer.render(graphics, DisplaySpace.mouseX(mouseX), DisplaySpace.mouseY(mouseY));
         DisplaySpace.pop(graphics);

         for (AbstractWidget widget : ScreenHooks.widgets((Screen)(Object)this)) {
            widget.render(graphics, mouseX, mouseY, delta);
         }

         ci.cancel();
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void onExtractVanillaRenderState(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (!LauncherRenderer.usesCubeonMenu() && !net.minecraft.client.Minecraft.getInstance().isDemo()) {
         DisplaySpace.push(graphics);
         LauncherRenderer.renderVanillaOverlay(
            graphics, net.minecraft.client.Minecraft.getInstance().font, DisplaySpace.width(), DisplaySpace.height(), DisplaySpace.mouseX(mouseX), DisplaySpace.mouseY(mouseY)
         );
         DisplaySpace.pop(graphics);
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void onMouseClicked(double x,double y,int button,CallbackInfoReturnable<Boolean> cir) {
      Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (!mc.isDemo()) {
         if (button != 0) {
            if (button == 1 && LauncherRenderer.usesCubeonMenu() && LauncherRenderer.dismiss()) {
               cir.setReturnValue(true);
            }
         } else {
            int mouseX = DisplaySpace.mouseX(x);
            int mouseY = DisplaySpace.mouseY(y);
            Screen self = (Screen)(Object)this;
            if (!TitleCompact.active() && LauncherRenderer.isSkinToggleClicked(DisplaySpace.width(), DisplaySpace.height(), mouseX, mouseY)) {
               MenuShell.click();
               LauncherSkinPreference.toggle();
               mc.setScreen(new TitleScreen());
               cir.setReturnValue(true);
            } else if (LauncherSkinPreference.isCubeOnClientSkinEnabled()) {
               for (AbstractWidget widget : ScreenHooks.widgets(self)) {
                  if (widget.visible && widget.active && widget.isMouseOver(x, y)) {
                     return;
                  }
               }

               String clicked = LauncherRenderer.getClickedButton(mouseX, mouseY);
               if (TitleCompact.menuClick(clicked, true)) {
                  cir.setReturnValue(true);
               } else if (clicked == null) {
                  cir.setReturnValue(true);
               } else {
                  MenuShell.click();
                  switch (clicked) {
                     case "chat":
                        OptionalMenuIntegrations.openMenuAction(clicked, self);
                        break;
                     case "singleplayer":
                        mc.setScreen(new SelectWorldScreen(self));
                        break;
                     case "multiplayer":
                        mc.setScreen(new JoinMultiplayerScreen(self));
                        break;
                     case "background":
                        net.cubeonclient.hud.background.CustomBackground.openFolder();
                        break;
                     case "flashback_replays":
                        OptionalMenuIntegrations.openFlashbackReplays(self);
                        break;
                     case "useminecraftui":
                        LauncherSkinPreference.toggle();
                        mc.setScreen(new TitleScreen());
                        break;
                     case "quit":
                        mc.stop();
                        break;
                     case "settings":
                        mc.setScreen(new OptionsScreen(self, mc.options));
                        break;
                     case "diamond":
                        mc.setScreen(new RealmsMainScreen(self));
                        break;
                     case "client_settings":
                        mc.setScreen(ClickGUIScreen.openFresh());
                        break;
                  }

                  cir.setReturnValue(true);
               }
            }
         }
      }
   }
}
