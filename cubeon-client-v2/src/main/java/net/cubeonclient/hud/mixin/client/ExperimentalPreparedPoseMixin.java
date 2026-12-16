package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.cubeonclient.hud.performance.ExperimentalPoseOwner;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher.PreparedFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PreparedFrame.class)
public class ExperimentalPreparedPoseMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.poseBatch");
   @Shadow
   private SubmitNodeStorage submitNodeStorage;

   @WrapMethod(method = "close")
   private void cubeonclient$releasePrepared(Operation<Void> original) {
      SubmitNodeStorage storage = this.submitNodeStorage;
      original.call(new Object[0]);
      if (cubeonclient$enabled && RenderSystem.isOnRenderThread()) {
         ObjectIterator var3 = storage.getSubmitsPerOrder().values().iterator();

         while (var3.hasNext()) {
            SubmitNodeCollection collection = (SubmitNodeCollection)var3.next();
            ((ExperimentalPoseOwner)collection).cubeonclient$posesPrepared();
         }
      }
   }
}
