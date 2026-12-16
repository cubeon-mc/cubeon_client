package net.cubeonclient.hud.mixin.client;

import java.util.List;
import net.cubeonclient.hud.servers.RowTops;
import net.cubeonclient.hud.servers.ServerDrag;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class ServerListDragMixin implements RowTops {
   @Unique
   private Object cubeonclient$shifted;

   @Override
   public int cubeonclient$rowTop(int index) {
      return this.getRowTop(index);
   }

   @Override
   public void cubeonclient$swapRows(int first, int second) {
      java.util.Collections.swap(this.children(),first,second);
   }

   @Shadow
   public abstract int getRowTop(int var1);

   @Shadow
   public abstract List<?> children();



   @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$makeRoom(GuiGraphics ctx, int mouseX, int mouseY, float tickDelta,int index,int x,int y,int width,int height, CallbackInfo info) {
      Object entry=this.children().get(index);
      this.cubeonclient$shifted = null;
      if ((Object)this instanceof ServerSelectionList && ServerDrag.carrying()) {

         if (index >= 0) {
            if (ServerDrag.inHand(index)) {
               info.cancel();
            } else {
               float shift = ServerDrag.shiftFor(index);
               if (shift != 0.0F) {
                  ctx.pose().pushPose();
                  ctx.pose().translate(0.0F, shift, 0);
                  this.cubeonclient$shifted = entry;
               }
            }
         }
      }
   }

   @Inject(method = "renderItem", at = @At("RETURN"))
   private void cubeonclient$putBack(GuiGraphics ctx, int mouseX, int mouseY, float tickDelta,int index,int x,int y,int width,int height, CallbackInfo info) {
      Object entry=this.children().get(index);
      if (this.cubeonclient$shifted == entry) {
         this.cubeonclient$shifted = null;
         ctx.pose().popPose();
      }
   }

   @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
   private int cubeonclient$noHoverX(int mouseX) {
      return this.cubeonclient$moving() ? -1 : mouseX;
   }

   @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
   private int cubeonclient$noHoverY(int mouseY) {
      return this.cubeonclient$moving() ? -1 : mouseY;
   }

   @Unique
   private boolean cubeonclient$moving() {
      return (Object)this instanceof ServerSelectionList && ServerDrag.carrying();
   }
}
