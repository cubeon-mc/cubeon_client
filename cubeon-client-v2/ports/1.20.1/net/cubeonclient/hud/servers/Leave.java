package net.cubeonclient.hud.servers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.network.chat.Component;
public final class Leave {
 public static void world(Minecraft client){if(client.level!=null)client.level.disconnect();client.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));}
}
