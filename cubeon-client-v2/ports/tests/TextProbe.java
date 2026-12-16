package probe;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.cubeonclient.hud.performance.ExperimentalWorldText;
import net.cubeonclient.hud.gui.screens.*;
import net.cubeonclient.hud.gui.*;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import com.cubeon.client.ui.MenuLayout;
import net.cubeonclient.hud.input.ClientPreferences;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
public class TextProbe implements ClientModInitializer {
 int ticks,stage; boolean failed; Minecraft client;
 Path output=Path.of(System.getProperty("probe.output"));
 public void onInitializeClient(){try{
  Class<?> type=Class.forName("net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents");
  Class<?> callback=Class.forName(type.getName()+"$EndTick");
  Object event=type.getField("END_CLIENT_TICK").get(null);
  Object listener=Proxy.newProxyInstance(callback.getClassLoader(),new Class[]{callback},(p,m,a)->{if(m.getName().equals("onEndTick")){client=(Minecraft)a[0];tick();}return null;});
  Class.forName("net.fabricmc.fabric.api.event.Event").getMethod("register",Object.class).invoke(event,listener);
 }catch(Exception e){throw new RuntimeException(e);}}
 void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 void glyphs(){
  for(String value:List.of("Singleplayer","Multiplayer","Options...","Cubeon 123")){
   var text=client.font.prepareText(value,0,0,0xffffffff,true,0);
   int[] nativeCount={0},replayed={0};
   text.visit(new Font.GlyphVisitor(){public void acceptGlyph(TextRenderable.Styled glyph){nativeCount[0]++;}});
   var collected=ExperimentalWorldText.collect(text);
   check(nativeCount[0]>0,"Native glyphs missing: "+value);
   check(collected!=null&&!collected.isEmpty(),"Port dropped native glyph callbacks: "+value);
   for(var run:collected)run.render(new org.joml.Matrix4f(),new Counter(replayed),0,false);
   check(replayed[0]>0,"Cached text has no vertices: "+value);
  }
  var styled=Component.literal("Styled ").withStyle(ChatFormatting.BOLD).append(Component.literal("text").withStyle(ChatFormatting.UNDERLINE));
  var prepared=client.font.prepareText(styled.getVisualOrderText(),0,0,0xffffffff,true,false,0);
  check(!ExperimentalWorldText.collect(prepared).isEmpty(),"Styled glyph/effect collection");
  System.out.println("CUBEON_GLYPHS_PASS native, cached, shadow and styled glyphs");
 }
 static class Counter implements com.mojang.blaze3d.vertex.VertexConsumer {
  int[] count;Counter(int[] c){count=c;}
  public Counter addVertex(float x,float y,float z){count[0]++;return this;}
  public Counter setColor(int r,int g,int b,int a){return this;}
  public Counter setColor(int rgba){return this;}
  public Counter setUv(float u,float v){return this;}
  public Counter setUv1(int a,int b){return this;}
  public Counter setUv2(int a,int b){return this;}
  public Counter setNormal(float x,float y,float z){return this;}
  public Counter setLineWidth(float width){return this;}
 }
 void capture(String name){Screenshot.takeScreenshot(client.getMainRenderTarget(),image->{try(image){image.writeToFile(output.resolve(name+".png"));System.out.println("CUBEON_CAPTURE "+name);}catch(Exception e){throw new RuntimeException(e);}});}
 void tick(){try{
  if(Boolean.getBoolean("probe.world")){worldTick();return;}
  if(client.getOverlay()!=null||client.screen==null)return;
  if(++ticks<100)return;
  ticks=0;
  if(stage==0){try{glyphs();}catch(Throwable error){failed=true;System.out.println("CUBEON_TEXT_FAIL "+error);}capture("title");}
  else if(stage==1){if(failed){client.stop();return;}client.setScreen(new ClickGUIScreen());}
  else if(stage==2)capture("cubeon");
  else if(stage==3)client.setScreen(new OptionsScreen(client.screen,client.options));
  else if(stage==4)capture("options");
  else if(stage==5){client.setScreen(new TitleScreen());client.reloadResourcePacks();}
  else if(stage==6){glyphs();capture("reloaded");}
  else {System.out.println("CUBEON_TEXT_PASS title, Cubeon UI, options, reload");client.stop();}
  stage++;
 }catch(Throwable error){System.out.println("CUBEON_TEXT_FAIL "+error);error.printStackTrace();client.stop();}}
 MouseButtonEvent left(double x, double y) {
  double scale = DisplaySpace.nativeTextCompensationScale();
  return new MouseButtonEvent(x / scale, y / scale, new MouseButtonInfo(0, 0));
 }
 Object field(Object owner, String name) throws ReflectiveOperationException {
  Field field = owner.getClass().getDeclaredField(name);
  field.setAccessible(true);
  return field.get(owner);
 }
 void checkBack() throws ReflectiveOperationException {
  ClickGUIScreen mods = (ClickGUIScreen)client.screen;
  Motion.Scroll scroll = (Motion.Scroll)field(mods, "scroll");
  scroll.set(300);
  scroll.to(480);
  Fx.Canvas c = Fx.canvas(0, 0);
  var gear = left((MenuShell.contentX(c) + MenuLayout.CARD_W - 26) * c.scale,
                  (MenuShell.listY(c) + MenuLayout.CARD_H / 2) * c.scale);
  mods.mouseClicked(gear, false);
  check(client.screen instanceof ModuleConfigScreen, "gear did not open settings");
  client.screen.onClose();
  check(client.screen == mods && scroll.value() == 300 && scroll.target() == 300, "mod list moved on Back");
  System.out.println("CUBEON_BACK_PASS 300");
 }
 void checkDrag() throws ReflectiveOperationException {
  HudOverlayScreen hud = (HudOverlayScreen)client.screen;
  var widgets = (List<?>)field(hud, "moduleList");
  check(!widgets.isEmpty(), "no HUD previews");
  var widget = (net.cubeonclient.hud.modules.Module)widgets.get(0);
  int[] b = widget.getHudBounds();
  int x = b[0] + b[2]/2, y = b[1] + b[3]/2;
  int dx = x < DisplaySpace.width()/2 ? 135 : -135;
  int dy = y < DisplaySpace.height()/2 ? 86 : -86;
  int beforeX = widget.getHudX(), beforeY = widget.getHudY();
  var end = left(x+dx, y+dy);
  check(hud.mouseClicked(left(x,y), false), "HUD click");
  check(hud.mouseDragged(end, dx, dy), "HUD drag");
  check(hud.mouseReleased(end), "HUD release");
  check(Math.abs(widget.getHudX()-beforeX)>60 && Math.abs(widget.getHudY()-beforeY)>35, "HUD widget did not move");
  System.out.println("CUBEON_DRAG_PASS " + widget.getName() + " " + beforeX + "," + beforeY + " -> " + widget.getHudX() + "," + widget.getHudY());
 }
 void worldTick() throws ReflectiveOperationException {
  if(client.getOverlay()!=null||client.level==null||client.player==null)return;
  if(++ticks<100)return;
  ticks=0;
  if(stage==0){
   glyphs();
   System.out.println("CUBEON_WORLD_POSITION "+client.player.position());
   client.player.setYRot(45);client.player.setXRot(5);
   client.options.menuBackgroundBlurriness().set(6);
   ClientPreferences.set("menu_blur",false);
   ClientPreferences.set("menu_dim",40);
   client.setScreen(null);
  }
  else if(stage==1)capture("world");
  else if(stage==2)client.setScreen(new ClickGUIScreen());
  else if(stage==3)capture("menu-clear");
  else if(stage==4)ClientPreferences.set("menu_blur",true);
  else if(stage==5)capture("menu-blur");
  else if(stage==6){client.player.setYRot(135);}
  else if(stage==7)capture("menu-turned");
  else if(stage==8){checkBack();client.setScreen(new HudOverlayScreen());}
  else if(stage==9)checkDrag();
  else {System.out.println("CUBEON_TEXT_PASS live world, translucent menu, blur off/on and camera change");client.stop();}
  stage++;
 }
}
