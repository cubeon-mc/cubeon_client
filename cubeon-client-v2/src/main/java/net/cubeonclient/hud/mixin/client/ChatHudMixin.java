package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.cubeonclient.hud.chat.ChatLines;
import net.cubeonclient.hud.chat.ChatSearch;
import net.cubeonclient.hud.chat.ChatSlide;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import net.cubeonclient.hud.modules.impl.utility.AutoGG;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class ChatHudMixin {
   private static final String ADD_MESSAGE = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V";
   private static final String ADD_VISIBLE = "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V";
   private static final String ADD_STORED = "addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V";
   private static final String DRAW = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V";

   @ModifyVariable(
      method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private Component cubeonclient$incoming(Component message, @Local(argsOnly = true) GuiMessageTag tag, @Local(argsOnly = true) GuiMessageSource source) {
      return ChatLines.incoming((ChatComponent)(Object)this, message, tag, source);
   }

   @Inject(method = "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$arriving(GuiMessage message, CallbackInfo info) {
      ChatLines.arriving((ChatComponent)(Object)this, message);
      if (ChatSearch.hidden(message)) {
         info.cancel();
      }
   }

   @Inject(method = "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V", at = @At("TAIL"))
   private void cubeonclient$wrapped(GuiMessage message, CallbackInfo info) {
      ChatSlide.landed((ChatComponent)(Object)this, message);
   }

   @ModifyExpressionValue(
      method = "addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V",
      at = @At(value = "CONSTANT", args = "intValue=100")
   )
   private int cubeonclient$keepMore(int vanilla) {
      return ChatModule.lines();
   }

   @ModifyExpressionValue(
      method = "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V",
      at = @At(value = "CONSTANT", args = "intValue=100")
   )
   private int cubeonclient$showMore(int vanilla) {
      return ChatModule.lines();
   }

   @WrapMethod(
      method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V"
   )
   private void cubeonclient$glide(
      GuiGraphicsExtractor graphics, Font font, int ticks, int mouseX, int mouseY, DisplayMode mode, boolean other, Operation<Void> original
   ) {
      float shift = ChatSlide.shift();
      if (shift == 0.0F) {
         original.call(new Object[]{graphics, font, ticks, mouseX, mouseY, mode, other});
      } else {
         ChatSlide.begin(graphics, shift);

         try {
            original.call(new Object[]{graphics, font, ticks, mouseX, mouseY, mode, other});
         } finally {
            ChatSlide.end(graphics);
         }
      }
   }

   @Inject(method = "addServerSystemMessage", at = @At("HEAD"), require = 0)
   private void cubeonclient$systemMessage(Component message, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null && message != null) {
         AutoGG autoGG = mm.getModule(AutoGG.class);
         if (autoGG != null && autoGG.isEnabled()) {
            autoGG.onSystemMessage(message.getString());
         }
      }
   }
}
