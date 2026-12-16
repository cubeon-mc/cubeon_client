package net.cubeonclient.hud.port;
public final class ClassicPlayers {
 public static net.minecraft.client.multiplayer.PlayerInfo find(String name){var c=net.minecraft.client.Minecraft.getInstance().getConnection();if(c==null)return null;return c.getOnlinePlayers().stream().filter(p->p.getProfile().getName().equalsIgnoreCase(name)).findFirst().orElse(null);}
}
