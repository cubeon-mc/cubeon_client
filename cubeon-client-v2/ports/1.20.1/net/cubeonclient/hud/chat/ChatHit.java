package net.cubeonclient.hud.chat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Style;
import net.cubeonclient.hud.mixin.client.ChatHudAccessor;
public final class ChatHit {
 public static Style styleAt(Minecraft client,ChatComponent hud,double x,double y){return hud.getClickedComponentStyleAt(x,y);}
 public static int lineAt(Minecraft client,ChatComponent hud,double x,double y){
  double scale=hud.getScale();double cx=x/scale-4;double cy=(client.getWindow().getGuiScaledHeight()-y-40)/scale;
  int height=(int)(9*(client.options.chatLineSpacing().get()+1));
  if(cx<0||cx>hud.getWidth()/scale||cy<0)return -1;
  int line=(int)Math.floor(cy/height)+((ChatHudAccessor)hud).cubeonclient$scrolledLines();
  return line<((ChatHudAccessor)hud).cubeonclient$visibleMessages().size()?line:-1;
 }
}
