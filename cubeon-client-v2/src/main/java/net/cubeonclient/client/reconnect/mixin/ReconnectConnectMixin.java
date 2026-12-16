package net.cubeonclient.client.reconnect.mixin;

import net.cubeonclient.client.reconnect.ReconnectTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public class ReconnectConnectMixin {
   @Inject(method = "connect", at = @At("HEAD"))
   private void cubeonclient$rememberServer(Minecraft unusedClient, ServerAddress address, ServerData data, TransferState unusedTransfer, CallbackInfo unusedCi) {
      ReconnectTarget.remember(address, data);
   }
}
