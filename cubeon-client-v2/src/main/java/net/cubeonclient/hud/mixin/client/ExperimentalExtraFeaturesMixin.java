package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FeatureRendererMap.class)
public abstract class ExperimentalExtraFeaturesMixin {
   @Unique
   private List<FeatureRenderer<?>> cubeonclient$values;

   @Inject(method = {"put", "close"}, at = @At("HEAD"))
   private void cubeonclient$invalidate(CallbackInfo ci) {
      this.cubeonclient$values = null;
   }

   @WrapMethod(method = "values")
   private Iterable<FeatureRenderer<?>> cubeonclient$values(Operation<Iterable<FeatureRenderer<?>>> original) {
      if (!RenderSystem.isOnRenderThread()) {
         return (Iterable<FeatureRenderer<?>>)original.call(new Object[0]);
      }

      if (this.cubeonclient$values == null) {
         ArrayList<FeatureRenderer<?>> values = new ArrayList<>();

         for (FeatureRenderer<?> renderer : (Iterable<FeatureRenderer<?>>)(Object)original.call(new Object[0])) {
            values.add(renderer);
         }

         this.cubeonclient$values = List.copyOf(values);
      }

      return this.cubeonclient$values;
   }
}
