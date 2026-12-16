package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.components.ChatComponent;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(ChatComponent.class)
public class ChatFadeMixin {
 @ModifyExpressionValue(method="getTimeFactor",at=@At(value="CONSTANT",args="doubleValue=200.0"))
 private static double cubeonclient$linger(double vanilla){return vanilla*ChatModule.linger();}
}
