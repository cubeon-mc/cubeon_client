package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.MouseHandler;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.modules.impl.hud.CPSCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(MouseHandler.class)
public class MouseButtonMixin {
 @Inject(method="onPress",at=@At("HEAD")) private void cubeonclient$button(long window,int button,int action,int mods,CallbackInfo ci){if(action==0||action==1){GameplayInput.onMouseButton(button,action==1);if(action==1)CPSCounter.onMousePress(button);}}
}
