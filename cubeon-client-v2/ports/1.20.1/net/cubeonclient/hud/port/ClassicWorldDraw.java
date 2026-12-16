package net.cubeonclient.hud.port;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.util.FormattedCharSequence;
import java.util.function.BiConsumer;
public final class ClassicWorldDraw {
 private final MultiBufferSource buffers;
 public ClassicWorldDraw(MultiBufferSource buffers){this.buffers=buffers;}
 public void submitCustomGeometry(PoseStack stack, RenderType type, BiConsumer<PoseStack.Pose,VertexConsumer> draw){draw.accept(stack.last(),buffers.getBuffer(type));}
 public void submitTextBackground(PoseStack stack,float left,float top,float right,float bottom,int color,DisplayMode mode,int light){
  var b=buffers.getBuffer(mode==DisplayMode.SEE_THROUGH?RenderType.textBackgroundSeeThrough():RenderType.textBackground());var p=stack.last().pose();
  b.vertex(p,left,top,0).color(color).uv2(light).endVertex();b.vertex(p,left,bottom,0).color(color).uv2(light).endVertex();
  b.vertex(p,right,bottom,0).color(color).uv2(light).endVertex();b.vertex(p,right,top,0).color(color).uv2(light).endVertex();
 }
 public void submitText(PoseStack stack,float x,float y,FormattedCharSequence text,boolean shadow,DisplayMode mode,int light,int color,int background,int outline){
  Minecraft.getInstance().font.drawInBatch(text,x,y,color,shadow,stack.last().pose(),buffers,mode,background,light);
 }
}
