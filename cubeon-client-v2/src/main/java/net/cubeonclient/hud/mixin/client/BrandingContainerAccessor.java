package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface BrandingContainerAccessor {
   @Accessor("leftPos")
   int cubeonclient$left();

   @Accessor("topPos")
   int cubeonclient$top();

   @Accessor("imageWidth")
   int cubeonclient$width();

   @Accessor("imageHeight")
   int cubeonclient$height();

   @Accessor("hoveredSlot")
   Slot cubeonclient$hoveredSlot();
}
