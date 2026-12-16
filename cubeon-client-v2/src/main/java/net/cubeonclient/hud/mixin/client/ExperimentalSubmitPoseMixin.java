package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.cubeonclient.hud.performance.ExperimentalPoseBatch;
import net.cubeonclient.hud.performance.ExperimentalPoseOwner;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SubmitNodeCollection.class)
public class ExperimentalSubmitPoseMixin implements ExperimentalPoseOwner {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.poseBatch");
   @Unique
   private ExperimentalPoseBatch cubeonclient$batch;

   @WrapOperation(
      method = "submitModel",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;"),
      require = 1
   )
   private Pose cubeonclient$snapshot(Pose source, Operation<Pose> original) {
      if (cubeonclient$enabled && RenderSystem.isOnRenderThread()) {
         if (this.cubeonclient$batch == null) {
            this.cubeonclient$batch = new ExperimentalPoseBatch(512);
         }

         return this.cubeonclient$batch.snapshot(source);
      } else {
         return (Pose)original.call(new Object[]{source});
      }
   }

   @Override
   public void cubeonclient$posesPrepared() {
      SubmitNodeCollection collection = (SubmitNodeCollection)(Object)this;
      if (this.cubeonclient$batch != null
         && collection.solid.isEmpty()
         && collection.waterMask.isEmpty()
         && collection.outline.isEmpty()
         && collection.translucentModels.isEmpty()) {
         this.cubeonclient$batch.prepared();
      }
   }
}
