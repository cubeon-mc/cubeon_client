package net.cubeonclient.hud.mixin.client;

import java.util.List;
import net.cubeonclient.hud.servers.RowTops;
import net.cubeonclient.hud.servers.ServerDrag;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
   private LayoutElement cubeonclient$shifted;

   @Override
   public int cubeonclient$rowTop(int index) {
      return this.getRowTop(index);
   }

   @Override
   public void cubeonclient$swapRows(int first, int second) {
      this.swap(first, second);
   }

   @Shadow
   public abstract int getRowTop(int var1);

   @Shadow
   public abstract List<?> children();

   @Shadow
   protected abstract void swap(int var1, int var2);

   @Inject(method = "extractItem", at = @At("HEAD"), cancellable = true)
   private void cubeonclient$makeRoom(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float tickDelta, @Coerce LayoutElement entry, CallbackInfo info) {
      this.cubeonclient$shifted = null;
      if ((Object)this instanceof ServerSelectionList && ServerDrag.carrying()) {
         int index = this.children().indexOf(entry);
         if (index >= 0) {
            if (ServerDrag.inHand(index)) {
               info.cancel();
            } else {
               float shift = ServerDrag.shiftFor(index);
               if (shift != 0.0F) {
                  ctx.pose().pushMatrix();
                  ctx.pose().translate(0.0F, shift);
                  this.cubeonclient$shifted = entry;
               }
            }
         }
      }
   }

   @Inject(method = "extractItem", at = @At("RETURN"))
   private void cubeonclient$putBack(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float tickDelta, @Coerce LayoutElement entry, CallbackInfo info) {
      if (this.cubeonclient$shifted == entry) {
         this.cubeonclient$shifted = null;
         ctx.pose().popMatrix();
      }
   }

   @ModifyVariable(method = "extractWidgetRenderState", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
   private int cubeonclient$noHoverX(int mouseX) {
      return this.cubeonclient$moving() ? -1 : mouseX;
   }

   @ModifyVariable(method = "extractWidgetRenderState", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
   private int cubeonclient$noHoverY(int mouseY) {
      return this.cubeonclient$moving() ? -1 : mouseY;
   }

   @Unique
   private boolean cubeonclient$moving() {
      return (Object)this instanceof ServerSelectionList && ServerDrag.carrying();
   }
}
