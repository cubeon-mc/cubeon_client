package net.cubeonclient.client.reconnect.mixin;

import net.cubeonclient.client.reconnect.ReconnectTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DisconnectedScreen.class)
public class ReconnectDisconnectedMixin {
   @Shadow
   @Final
   private Screen parent;

   @ModifyArg(
      method = "init",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
         ordinal = 2
      ),
      index = 0
   )
   private LayoutElement cubeonclient$addReconnect(LayoutElement original) {
      ReconnectTarget target = ReconnectTarget.current();
      Minecraft client = Minecraft.getInstance();
      if (target != null && client.allowsMultiplayer() && original instanceof Button back) {
         LinearLayout row = LinearLayout.vertical().spacing(4);
         row.addChild(Button.builder(Component.translatable("cubeonclient.reconnect"), button -> {
            button.active = false;
            ConnectScreen.startConnecting(this.parent, client, target.address(), target.data(), false, null);
         }).size(back.getWidth(), back.getHeight()).build());
         row.addChild(back);
         return row;
      } else {
         return original;
      }
   }
}
