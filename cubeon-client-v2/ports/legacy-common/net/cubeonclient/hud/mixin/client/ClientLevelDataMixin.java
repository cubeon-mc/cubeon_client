package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.modules.impl.render.TimeChanger;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.ClientLevelData.class)
public class ClientLevelDataMixin {
    @Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
    private void cubeonclient$shownTime(CallbackInfoReturnable<Long> cir) {
        if (TimeChanger.overrides()) cir.setReturnValue(TimeChanger.shownTime(cir.getReturnValue()));
    }
}
