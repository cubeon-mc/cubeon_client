package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(AbstractSelectionList.class)
public interface ClassicListBoundsMixin extends net.cubeonclient.hud.port.ClassicListBounds {
 @Accessor("y0") int cubeon$top(); @Accessor("y1") int cubeon$bottom();
}
