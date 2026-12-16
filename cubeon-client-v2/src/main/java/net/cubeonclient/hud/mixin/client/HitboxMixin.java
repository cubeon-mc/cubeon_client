package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.HitboxModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityHitboxDebugRenderer.class)
public class HitboxMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true)
   private void onShowHitboxes(Entity entity, float tickDelta, boolean showVehicle, CallbackInfo ci) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         HitboxModule hitboxModule = mm.getModule(HitboxModule.class);
         if (hitboxModule != null && hitboxModule.isEnabled()) {
            if (this.minecraft.showOnlyReducedInfo()) {
               ci.cancel();
               return;
            }

            this.renderCustomHitboxGizmo(entity, tickDelta, hitboxModule);
            if (showVehicle && entity.getVehicle() != null) {
               this.renderCustomHitboxGizmo(entity.getVehicle(), tickDelta, hitboxModule);
            }

            ci.cancel();
         }
      }
   }

   private void renderCustomHitboxGizmo(Entity entity, float tickDelta, HitboxModule module) {
      Vec3 drawn = entity.getPosition(tickDelta);
      AABB box = entity.getBoundingBox().move(drawn.subtract(entity.position()));
      int boxColor = module.getBoxColorARGB();
      int eyeColor = module.getEyeHeightColorARGB();
      int lookColor = module.getLookDirColorARGB();
      float lineWidth = 1.0F;
      Gizmos.cuboid(box, GizmoStyle.stroke(boxColor, lineWidth));
      if (module.shouldShowEyeHeight()) {
         double eyeY = drawn.y + entity.getEyeHeight();
         double halfWidth = entity.getBbWidth() / 2.0;
         Gizmos.line(new Vec3(drawn.x - halfWidth, eyeY, drawn.z - halfWidth), new Vec3(drawn.x + halfWidth, eyeY, drawn.z + halfWidth), eyeColor, lineWidth);
         Gizmos.line(new Vec3(drawn.x - halfWidth, eyeY, drawn.z + halfWidth), new Vec3(drawn.x + halfWidth, eyeY, drawn.z - halfWidth), eyeColor, lineWidth);
      }

      if (module.shouldShowLookVector()) {
         Vec3 eyePos = entity.getEyePosition(tickDelta);
         Vec3 look = entity.getViewVector(tickDelta);
         Vec3 lookEnd = eyePos.add(look.scale(2.0));
         Gizmos.line(eyePos, lookEnd, lookColor, lineWidth);
      }
   }
}
