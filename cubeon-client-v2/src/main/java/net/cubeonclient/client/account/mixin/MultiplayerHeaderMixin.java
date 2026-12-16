package net.cubeonclient.client.account.mixin;

import net.cubeonclient.client.account.MultiplayerAccountButton;
import net.cubeonclient.hud.layout.MultiplayerHeader;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class MultiplayerHeaderMixin extends Screen {
   protected MultiplayerHeaderMixin(Component title) {
      super(title);
   }

   @Inject(method = "repositionElements", at = @At("TAIL"))
   private void cubeonclient$header(CallbackInfo ci) {
      for (GuiEventListener child : this.children()) {
         if (child instanceof MultiplayerAccountButton button) {
            button.setPosition(MultiplayerHeader.buttonX(this.width), 6);
         } else if (child instanceof StringWidget label && label.getY() < 33) {
            Component text = Component.literal(this.font.plainSubstrByWidth(this.getTitle().getString(), MultiplayerHeader.titleWidth(this.width)));
            int textWidth = this.font.width(text);
            label.setMessage(text);
            label.setWidth(textWidth);
            label.setPosition(MultiplayerHeader.titleCenter(this.width, textWidth) - textWidth / 2, 12);
         }
      }
   }
}
