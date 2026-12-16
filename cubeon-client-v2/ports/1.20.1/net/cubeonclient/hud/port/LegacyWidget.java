package net.cubeonclient.hud.port;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

public abstract class LegacyWidget extends AbstractWidget {
    protected LegacyWidget(int x,int y,int width,int height,Component message) { super(x,y,width,height,message); }
    public void setSize(int w,int h){this.width=w;this.height=h;}
    public boolean mouseClicked(MouseButtonEvent event,boolean doubled) { return super.mouseClicked(event.x(),event.y(),event.button()); }
    public boolean mouseReleased(MouseButtonEvent event) { return super.mouseReleased(event.x(),event.y(),event.button()); }
    public boolean mouseDragged(MouseButtonEvent event,double dx,double dy) { return super.mouseDragged(event.x(),event.y(),event.button(),dx,dy); }
    @Override public boolean mouseClicked(double x,double y,int button) { return mouseClicked(new MouseButtonEvent(x,y,new MouseButtonInfo(button,0)),false); }
    @Override public boolean mouseReleased(double x,double y,int button) { return mouseReleased(new MouseButtonEvent(x,y,new MouseButtonInfo(button,0))); }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) { return mouseDragged(new MouseButtonEvent(x,y,new MouseButtonInfo(button,0)),dx,dy); }
}
