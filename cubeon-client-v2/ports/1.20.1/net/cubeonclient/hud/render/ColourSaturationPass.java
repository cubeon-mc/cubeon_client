package net.cubeonclient.hud.render;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.cubeonclient.hud.mixin.client.PostChainAccessor;
import net.cubeonclient.hud.modules.impl.render.ColourSaturationModule;
public final class ColourSaturationPass {
   private static boolean irisChecked;
   private static Method irisInstance;
   private static Method irisPackInUse;
   private static boolean shaderPackActive;
   private static long shaderPackCheckedAt;

 private static PostChain chain;private static int width,height;private static Object resources;
 public static void retry(){if(chain!=null)chain.close();chain=null;}
 public static void apply(){
  var mc=Minecraft.getInstance();float amount=ColourSaturationModule.amount();
  if(mc.level==null||Math.abs(amount-1)<0.005||isShaderPackActive())return;
  var main=mc.getMainRenderTarget();
  if(chain!=null&&(width!=main.width||height!=main.height||resources!=mc.getResourceManager()))retry();
  if(chain==null)try{chain=new PostChain(mc.getTextureManager(),mc.getResourceManager(),main,new ResourceLocation("cubeon-client","shaders/post/colour_saturation.json"));chain.resize(main.width,main.height);width=main.width;height=main.height;resources=mc.getResourceManager();}
  catch(Exception e){throw new IllegalStateException("Cannot build Cubeon saturation shader",e);}
  try{((PostChainAccessor)chain).getPasses().get(0).getEffect().safeGetUniform("Amount").set(amount);chain.process(mc.getFrameTime());}
  finally{main.bindWrite(true);}
 }
   public static boolean isShaderPackActive() {
      long now = System.nanoTime();
      if (irisChecked && now - shaderPackCheckedAt < 500000000L) {
         return shaderPackActive;
      }

      shaderPackCheckedAt = now;
      if (!irisChecked) {
         irisChecked = true;
         if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
               Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               irisInstance = api.getMethod("getInstance");
               irisPackInUse = api.getMethod("isShaderPackInUse");
            } catch (Throwable t) {
               irisInstance = null;
               irisPackInUse = null;
               shaderPackActive = true;
               return true;
            }
         }
      }

      if (irisInstance != null && irisPackInUse != null) {
         try {
            shaderPackActive = Boolean.TRUE.equals(irisPackInUse.invoke(irisInstance.invoke(null)));
         } catch (Throwable t) {
            shaderPackActive = true;
         }

         return shaderPackActive;
      } else {
         return shaderPackActive;
      }
   }
}
