package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;
import net.cubeonclient.hud.chat.*;
import net.cubeonclient.hud.screenshot.ScreenshotActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Screen.class)
public class ChatScreenMixin {
 @Inject(method="handleComponentClicked",at=@At("HEAD"),cancellable=true)
 private void cubeonclient$click(Style style,CallbackInfoReturnable<Boolean> ci){if(style!=null&&(ScreenshotActions.clicked(style.getClickEvent())||WaypointLinks.clicked(style.getClickEvent())))ci.setReturnValue(true);}
}
