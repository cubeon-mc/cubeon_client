package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.GuiGraphics;
import net.cubeonclient.hud.gui.HudStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(GuiGraphics.class)
public class HudFadeMixin {
 @ModifyVariable(method="drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",at=@At("HEAD"),argsOnly=true,ordinal=2)
 private int cubeonclient$text(int color){return HudStack.faded(color);}
 @ModifyVariable(method="fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V",at=@At("HEAD"),argsOnly=true,ordinal=5)
 private int cubeonclient$fill(int color){return HudStack.fadedShape(color);}
}
