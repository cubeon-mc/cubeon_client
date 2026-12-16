package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ChatScreen.class)
public class ClassicChatMouseMixin {
 @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
 private void cubeonclient$mouse(double x,double y,int button,CallbackInfoReturnable<Boolean> ci){if(net.cubeonclient.hud.chat.ChatLines.click((Screen)(Object)this,x,y,button))ci.setReturnValue(true);}
}
