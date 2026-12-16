package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.gui.render.DynamicAtlasAllocator.Slot;
import net.minecraft.client.gui.render.DynamicAtlasAllocator.SlotState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Slot.class)
public interface FastPulseAtlasSlotAccessor {
   @Accessor("externalState")
   void cubeonclient$state(SlotState var1);
}
