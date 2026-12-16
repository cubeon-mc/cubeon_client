package com.cubeon.client.v2.mixin;

import net.minecraft.client.gui.screen.GameMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameMenuScreen.class)
public interface PauseMenuAccessor {
    @Accessor("showMenu") boolean cubeon$showsMenu();
}
