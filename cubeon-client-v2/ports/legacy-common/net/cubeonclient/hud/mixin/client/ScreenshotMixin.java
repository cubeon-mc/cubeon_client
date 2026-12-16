package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.screenshot.ScreenshotActions;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Screenshot.class)
public class ScreenshotMixin {
    @ModifyVariable(method = "grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private static Consumer<Component> cubeonclient$actions(Consumer<Component> chat) { return ScreenshotActions.wrap(chat); }
}
