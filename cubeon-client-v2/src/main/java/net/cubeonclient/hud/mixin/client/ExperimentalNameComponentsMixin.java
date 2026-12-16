package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.cubeonclient.hud.performance.ExperimentalNameComponents;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public abstract class ExperimentalNameComponentsMixin {
   @ModifyExpressionValue(
      method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;getNameTag(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/Component;"
      )
   )
   private Component cubeonclient$name(Component fresh, @Local(argsOnly = true) Entity entity) {
      return RenderSystem.isOnRenderThread() ? ((ExperimentalNameComponents.Owner)entity).cubeonclient$nameSlot(false).reuse(fresh) : fresh;
   }

   @ModifyExpressionValue(
      method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;belowNameDisplay()Lnet/minecraft/network/chat/Component;")
   )
   private Component cubeonclient$score(Component fresh, @Local(argsOnly = true) Entity entity) {
      return RenderSystem.isOnRenderThread() ? ((ExperimentalNameComponents.Owner)entity).cubeonclient$nameSlot(true).reuse(fresh) : fresh;
   }
}
