package net.cubeonclient.hud.mixin.client;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(GuiGraphics.class)
public interface ClassicTooltipDrawMixin extends net.cubeonclient.hud.port.ClassicTooltipDraw {
 @Invoker("renderTooltipInternal") void cubeon$tooltip(Font font,List<ClientTooltipComponent> lines,int x,int y,ClientTooltipPositioner position);
}
