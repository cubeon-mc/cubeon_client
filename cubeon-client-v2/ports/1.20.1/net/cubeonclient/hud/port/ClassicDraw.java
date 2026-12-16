package net.cubeonclient.hud.port;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draw the original assets through 1.20.1's native immediate renderer. */
public final class ClassicDraw {
    public static int argb(int abgr) { return abgr & 0xFF00FF00 | (abgr & 255)<<16 | (abgr>>>16 & 255); }
    public static int pixel(NativeImage image,int x,int y) { return argb(image.getPixelRGBA(x,y)); }
    public static void pixel(NativeImage image,int x,int y,int color) { image.setPixelRGBA(x,y,argb(color)); }
    public static int[] pixels(NativeImage image) {
        int[] result=new int[image.getWidth()*image.getHeight()];
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)result[y*image.getWidth()+x]=pixel(image,x,y);
        return result;
    }
    public static void blit(GuiGraphics d,ResourceLocation t,int x,int y,float u,float v,int w,int h,int tw,int th){blit(d,t,x,y,u,v,w,h,tw,th,-1);}
    public static void blit(GuiGraphics d,ResourceLocation t,int x,int y,float u,float v,int w,int h,int rw,int rh,int tw,int th){blit(d,t,x,y,u,v,w,h,rw,rh,tw,th,-1);}
    public static void sprite(GuiGraphics draw,ResourceLocation id,int x,int y,int w,int h){
        String path=id.getPath();
        if(path.startsWith("server_list/")){
            int row=path.contains("pinging")?1:0;
            int bar=path.matches(".*[1-5]$")?Integer.parseInt(path.substring(path.length()-1)):0;
            blit(draw,new ResourceLocation("minecraft","textures/gui/icons.png"),x,y,bar==0?0:(5-bar)*10,176+row*8,w,h,10,8,256,256,-1);
        } else if(path.startsWith("widget/button")) {
            int v=path.contains("disabled")?46:path.contains("highlighted")?86:66;
            draw.blit(new ResourceLocation("minecraft","textures/gui/widgets.png"),x,y,0,v,w/2,h,256,256);
            draw.blit(new ResourceLocation("minecraft","textures/gui/widgets.png"),x+w/2,y,200-w/2,v,w-w/2,h,256,256);
        } else {
            blit(draw,new ResourceLocation(id.getNamespace(),"textures/gui/sprites/"+path+".png"),x,y,0,0,w,h,w,h,-1);
        }
    }
    public static void blit(GuiGraphics draw,ResourceLocation texture,int x,int y,float u,float v,int w,int h,int tw,int th,int color) {
        blit(draw,texture,x,y,u,v,w,h,w,h,tw,th,color);
    }
    public static void blit(GuiGraphics draw,ResourceLocation texture,int x,int y,float u,float v,int w,int h,int rw,int rh,int tw,int th,int color) {
        draw.flush();
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,texture);
        var pose=draw.pose().last().pose();var buffer=Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
        int a=color>>>24,r=color>>16&255,g=color>>8&255,b=color&255;
        buffer.vertex(pose,x,y,0).uv(u/tw,v/th).color(r,g,b,a).endVertex();
        buffer.vertex(pose,x,y+h,0).uv(u/tw,(v+rh)/th).color(r,g,b,a).endVertex();
        buffer.vertex(pose,x+w,y+h,0).uv((u+rw)/tw,(v+rh)/th).color(r,g,b,a).endVertex();
        buffer.vertex(pose,x+w,y,0).uv((u+rw)/tw,v/th).color(r,g,b,a).endVertex();
        BufferUploader.drawWithShader(buffer.end());
    }
}
