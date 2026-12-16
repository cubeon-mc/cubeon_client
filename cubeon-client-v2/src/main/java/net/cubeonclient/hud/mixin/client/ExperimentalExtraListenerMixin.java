package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.ListenerTransform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEngineExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public abstract class ExperimentalExtraListenerMixin {
   @Unique
   private volatile ListenerTransform cubeonclient$lastListener;

   @Inject(method = {"loadLibrary", "stopAll"}, at = @At("HEAD"))
   private void cubeonclient$reset(CallbackInfo ci) {
      this.cubeonclient$lastListener = null;
   }

   @WrapOperation(
      method = "updateSource",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngineExecutor;execute(Ljava/lang/Runnable;)V")
   )
   private void cubeonclient$unchanged(SoundEngineExecutor executor, Runnable task, Operation<Void> original, @Local ListenerTransform transform) {
      if (!Minecraft.getInstance().isSameThread()) {
         this.cubeonclient$lastListener = null;
         original.call(new Object[]{executor, task});
      } else if (!transform.equals(this.cubeonclient$lastListener)) {
         original.call(new Object[]{executor, task});
         this.cubeonclient$lastListener = transform;
      }
   }
}
