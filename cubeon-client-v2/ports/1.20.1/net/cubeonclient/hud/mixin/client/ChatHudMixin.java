package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.cubeonclient.hud.chat.*;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ChatComponent.class)
public class ChatHudMixin {
 @ModifyVariable(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
 private Component cubeonclient$incoming(Component message,@Local(argsOnly=true)GuiMessageTag tag){return ChatLines.incoming((ChatComponent)(Object)this,message,tag);}
 @Inject(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",at=@At("HEAD"),cancellable=true)
 private void cubeonclient$arriving(Component text,MessageSignature signature,int ticks,GuiMessageTag tag,boolean refresh,CallbackInfo ci){
  GuiMessage line=new GuiMessage(ticks,text,signature,tag);ChatLines.arriving((ChatComponent)(Object)this,line);if(ChatSearch.hidden(line))ci.cancel();
 }
 @Inject(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",at=@At("TAIL"))
 private void cubeonclient$landed(Component text,MessageSignature signature,int ticks,GuiMessageTag tag,boolean refresh,CallbackInfo ci){ChatSlide.landed((ChatComponent)(Object)this,new GuiMessage(ticks,text,signature,tag));}
 @ModifyExpressionValue(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;ILnet/minecraft/client/GuiMessageTag;Z)V",at=@At(value="CONSTANT",args="intValue=100"))
 private int cubeonclient$keepMore(int vanilla){return ChatModule.lines();}
 @WrapMethod(method="render") private void cubeonclient$slide(GuiGraphics graphics,int ticks,int mouseX,int mouseY,Operation<Void> original){
  float shift=ChatSlide.shift();if(shift==0){original.call(graphics,ticks,mouseX,mouseY);return;}
  ChatSlide.begin(graphics,shift);try{original.call(graphics,ticks,mouseX,mouseY);}finally{ChatSlide.end(graphics);}
 }
}
