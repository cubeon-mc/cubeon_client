package net.cubeonclient.hud.mixin.client;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatComponent.class)
public interface ChatHudAccessor {
   @Accessor("allMessages")
   List<GuiMessage> cubeonclient$messages();

   @Accessor("trimmedMessages")
   List<Line> cubeonclient$visibleMessages();

   @Accessor("chatScrollbarPos")
   int cubeonclient$scrolledLines();

   @Accessor("chatScrollbarPos")
   void cubeonclient$setScrolledLines(int var1);
}
