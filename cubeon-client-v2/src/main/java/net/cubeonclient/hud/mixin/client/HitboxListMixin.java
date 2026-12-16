package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.cubeonclient.hud.modules.impl.render.HitboxModule;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DebugRenderer.class)
public class HitboxListMixin {
   @WrapOperation(
      method = "refreshRendererList",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z"
      ),
      require = 0
   )
   private boolean cubeonclient$hitboxesByMod(DebugScreenEntryList entries, Identifier entry, Operation<Boolean> original) {
      return (Boolean)original.call(new Object[]{entries, entry}) || DebugScreenEntries.ENTITY_HITBOXES.equals(entry) && HitboxModule.showsHitboxes();
   }
}
