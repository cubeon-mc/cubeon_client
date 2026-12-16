package net.cubeonclient.hud.mixin.client;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.cubeonclient.hud.modules.impl.render.HitboxModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityRenderDispatcher.class)
public class HitboxListMixin {
 @Inject(method="shouldRenderHitBoxes",at=@At("RETURN"),cancellable=true) private void cubeonclient$hitboxes(CallbackInfoReturnable<Boolean> ci){if(HitboxModule.showsHitboxes())ci.setReturnValue(true);}
}
