package net.cubeonclient.client.reconnect.mixin;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.cubeonclient.client.reconnect.ReconnectTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(DisconnectedScreen.class)
public abstract class ReconnectDisconnectedMixin extends Screen {
 @Shadow @Final private Screen parent;
 protected ReconnectDisconnectedMixin(Component title){super(title);}
 @Inject(method="init",at=@At("TAIL")) private void cubeonclient$reconnect(CallbackInfo ci){
  var target=ReconnectTarget.current();if(target==null||!minecraft.allowsMultiplayer())return;
  int y=height/2+40;for(var child:children())if(child instanceof Button b)y=Math.min(height-24,b.getY()+24);
  addRenderableWidget(Button.builder(Component.translatable("cubeonclient.reconnect"),b->{b.active=false;ConnectScreen.startConnecting(parent,minecraft,target.address(),target.data(),false);}).bounds(width/2-100,y,200,20).build());
 }
}
