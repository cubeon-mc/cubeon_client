package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.cubeonclient.hud.modules.impl.render.FreelookModule;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
public class FreelookRenderDispatcherMixin {
   @ModifyReturnValue(method = "shouldRender", at = @At("RETURN"), require = 0)
   private boolean cubeonclient$freelookHidePlayer(boolean render, @Local(argsOnly = true) Entity entity) {
      return render && !FreelookModule.hidePlayer(entity);
   }
}
