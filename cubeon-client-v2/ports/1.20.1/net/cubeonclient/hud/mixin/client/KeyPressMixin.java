package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.KeyboardHandler;
import net.cubeonclient.hud.core.GameplayInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardHandler.class)
public class KeyPressMixin {
 @Inject(method="keyPress",at=@At("HEAD")) private void cubeonclient$key(long window,int key,int scan,int action,int mods,CallbackInfo ci){if(action==0||action==1)GameplayInput.onKey(key,action==1,mods);}
}
