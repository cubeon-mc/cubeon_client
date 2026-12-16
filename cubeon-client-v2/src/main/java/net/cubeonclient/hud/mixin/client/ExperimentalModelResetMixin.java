package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.RandomAccess;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Model.class)
public class ExperimentalModelResetMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.experimental.modelReset");
   @Shadow
   @Final
   private List<ModelPart> allParts;

   @WrapMethod(method = "resetPose")
   private void cubeonclient$reset(Operation<Void> original) {
      if (cubeonclient$enabled && RenderSystem.isOnRenderThread() && this.allParts instanceof RandomAccess) {
         int i = 0;

         for (int size = this.allParts.size(); i < size; i++) {
            this.allParts.get(i).resetPose();
         }
      } else {
         original.call(new Object[0]);
      }
   }
}
