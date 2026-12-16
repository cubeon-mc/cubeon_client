package net.cubeonclient.hud.render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.cubeonclient.hud.mixin.client.PostChainAccessor;
public final class MenuBlur {
 public static final ResourceLocation RECIPE=new ResourceLocation("minecraft","shaders/post/blur.json");
 private static PostChain chain; private static Object resources;private static int width,height;
 public static boolean tune(PostChain chain,float share){
  for(var pass:((PostChainAccessor)chain).getPasses()){
   var radius=pass.getEffect().getUniform("Radius");if(radius!=null)radius.set(Math.max(0,Math.min(1,share))*16);
  }return true;
 }
 public static void warm(){prepare();}
 private static void prepare(){
  var mc=Minecraft.getInstance();var main=mc.getMainRenderTarget();
  if(chain!=null && (resources!=mc.getResourceManager()||width!=main.width||height!=main.height)){chain.close();chain=null;}
  if(chain==null)try{chain=new PostChain(mc.getTextureManager(),mc.getResourceManager(),main,RECIPE);chain.resize(main.width,main.height);resources=mc.getResourceManager();width=main.width;height=main.height;}
  catch(Exception e){throw new IllegalStateException("Cannot build Cubeon menu blur",e);}
 }
 public static void render(){
  prepare();var mc=Minecraft.getInstance();
  try{tune(chain,net.cubeonclient.hud.gui.MenuShell.blurShare());chain.process(mc.getFrameTime());}
  finally{mc.getMainRenderTarget().bindWrite(true);}
 }
}
