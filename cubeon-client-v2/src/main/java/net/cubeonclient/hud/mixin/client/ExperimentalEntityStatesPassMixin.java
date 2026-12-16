package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.cubeonclient.hud.performance.ExperimentalEntityStates;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelExtractor.class)
public abstract class ExperimentalEntityStatesPassMixin {
   @WrapMethod(method = "extractVisibleEntities")
   private void cubeonclient$scope(Camera camera, Frustum frustum, DeltaTracker delta, LevelRenderState state, Operation<Void> original) {
      boolean entered = ExperimentalEntityStates.enter();

      try {
         original.call(new Object[]{camera, frustum, delta, state});
      } finally {
         if (entered) {
            ExperimentalEntityStates.leave();
         }
      }
   }
}
