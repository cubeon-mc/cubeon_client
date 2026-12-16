package net.cubeonclient.client.account.mixin;

import net.cubeonclient.client.account.MultiplayerAccountButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class MultiplayerAccountMixin extends Screen {
   protected MultiplayerAccountMixin(Component title) {
      super(title);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void cubeonclient$accounts(CallbackInfo ci) {
      this.addRenderableWidget(new MultiplayerAccountButton(this));
   }
}
