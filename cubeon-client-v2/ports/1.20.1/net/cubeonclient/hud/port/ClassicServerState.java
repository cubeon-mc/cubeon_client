package net.cubeonclient.hud.port;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.SharedConstants;
public final class ClassicServerState {
 public enum State { INITIAL,PINGING,SUCCESSFUL,INCOMPATIBLE,UNREACHABLE }
 public static State get(ServerData server){
  if(!server.pinged)return State.INITIAL;
  if(server.ping==-2)return State.PINGING;
  if(server.ping<0)return State.UNREACHABLE;
  return server.protocol==SharedConstants.getCurrentVersion().getProtocolVersion()?State.SUCCESSFUL:State.INCOMPATIBLE;
 }
 public static void set(ServerData server,State state){
  server.pinged=state!=State.INITIAL;
  if(state==State.PINGING)server.ping=-2;
  else if(state==State.UNREACHABLE)server.ping=-1;
 }
}
