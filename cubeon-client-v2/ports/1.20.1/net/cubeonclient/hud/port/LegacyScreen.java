package net.cubeonclient.hud.port;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.systems.RenderSystem;

/** Bridge native GLFW callbacks to the full client's existing event handlers. */
public abstract class LegacyScreen extends Screen {
    protected LegacyScreen(Component title) { super(title); }
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) { return super.mouseClicked(event.x(), event.y(), event.button()); }
    public boolean mouseReleased(MouseButtonEvent event) { return super.mouseReleased(event.x(), event.y(), event.button()); }
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) { return super.mouseDragged(event.x(), event.y(), event.button(), dx, dy); }
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) { return super.mouseScrolled(x, y, vertical); }
    public boolean keyPressed(KeyEvent event) { return super.keyPressed(event.key(), event.scancode(), event.modifiers()); }
    public boolean keyReleased(KeyEvent event) { return super.keyReleased(event.key(), event.scancode(), event.modifiers()); }
    public boolean charTyped(CharacterEvent event) { return super.charTyped((char)event.codepoint(), event.modifiers()); }
    private MouseButtonEvent mouse(double x, double y, int button) { return new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0)); }
    @Override public final boolean mouseClicked(double x,double y,int button) { return mouseClicked(mouse(x,y,button),false); }
    @Override public final boolean mouseReleased(double x,double y,int button) { return mouseReleased(mouse(x,y,button)); }
    @Override public final boolean mouseDragged(double x,double y,int button,double dx,double dy) { return mouseDragged(mouse(x,y,button),dx,dy); }
    @Override public final boolean mouseScrolled(double x,double y,double vertical) { return mouseScrolled(x,y,0,vertical); }
    @Override public final boolean keyPressed(int key,int scan,int mods) { return keyPressed(new KeyEvent(key,scan,mods)); }
    @Override public final boolean keyReleased(int key,int scan,int mods) { return keyReleased(new KeyEvent(key,scan,mods)); }
    @Override public final boolean charTyped(char ch,int mods) { return charTyped(new CharacterEvent(ch,mods)); }
    public void renderBackground(GuiGraphics draw,int x,int y,float tick) { super.renderBackground(draw); }
    public void renderBlurredBackground(GuiGraphics draw) { net.cubeonclient.hud.render.MenuBlur.render(); }
    public void renderPanorama(GuiGraphics draw,float tick) { super.renderBackground(draw); }
    public void renderTransparentBackground(GuiGraphics draw) { draw.fill(0,0,width,height,0x88000000); }
    public void renderMenuBackground(GuiGraphics draw) { super.renderBackground(draw); }
}
