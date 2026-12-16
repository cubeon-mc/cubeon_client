package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ByteBufferBuilder.class)
public abstract class ExperimentalExtraBufferGrowthMixin {
   @Shadow
   private long capacity;

   @ModifyExpressionValue(method = "ensureCapacity", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(JJ)J"))
   private long cubeonclient$growth(long original) {
      return this.capacity > 4194304L && this.capacity <= 9223372036837998591L ? Math.max(original, Math.min(this.capacity / 2L, 16777216L)) : original;
   }
}
