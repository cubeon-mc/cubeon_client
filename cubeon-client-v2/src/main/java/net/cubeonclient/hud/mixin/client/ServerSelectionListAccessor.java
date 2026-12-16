package net.cubeonclient.hud.mixin.client;

import java.util.List;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerSelectionList.class)
public interface ServerSelectionListAccessor {
   @Accessor("onlineServers")
   List<?> cubeonclient$onlineServers();
}
