package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.accessor.EntityRenderStateAccessor;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import net.cubeonclient.hud.modules.impl.render.TntTimerModule;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void onExtractRenderState(T entity, S state, float partialTicks, CallbackInfo ci) {
      if (state instanceof EntityRenderStateAccessor accessor) {
         accessor.cubeonclient$setEntity(entity);
      }

      if (entity instanceof MinecartTNT cart) {
         ModuleManager manager = ModuleManager.getInstance();
         TntTimerModule timer = manager == null ? null : manager.getModule(TntTimerModule.class);
         if (timer != null && timer.isEnabled()) {
            timer.labelMinecart(state, cart.getFuse(), partialTicks);
         }
      }

   }

   @Inject(
      method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",
      at = @At("RETURN")
   )
   private void cubeon$decoratePlayerName(T entity, S state, float partialTicks, double distance, double range, CallbackInfo ci) {
      if (entity instanceof Player player && state.nameTag != null) {
         state.nameTag = NametagIconModule.headTag(state.nameTag, player);
      }
   }
}
