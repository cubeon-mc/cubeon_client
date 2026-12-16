package com.cubeon.client.cosmetics;

import com.cubeon.client.hud.CubeonHudConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CosmeticRenderLayer extends RenderLayer<Player, PlayerModel<Player>> {
   private final CosmeticAnimation.PosedQuad posed = new CosmeticAnimation.PosedQuad();
   private boolean replacesElytra;

   public CosmeticRenderLayer(PlayerRenderer renderer) {
      super((RenderLayerParent)renderer);
   }

   public void enableElytraReplacement() {
      this.replacesElytra = true;
   }

   public void render(
      PoseStack matrices,
      MultiBufferSource vertexConsumers,
      int light,
      Player entity,
      float limbAngle,
      float limbDistance,
      float tickDelta,
      float animationProgress,
      float headYaw,
      float headPitch
   ) {
      CosmeticElytra.begin(entity);
      CosmeticView view = CosmeticPlayers.view(entity, (entity.tickCount + tickDelta) / 20.0F, entity.isFallFlying());
      if (view != null) {
         this.draw(matrices, vertexConsumers, light, view);
      }
   }

   private void draw(PoseStack matrices, MultiBufferSource vertexConsumers, int light, CosmeticView view) {
      CosmeticCatalog.Catalog catalog = CosmeticCatalog.get();
      if (catalog != null) {
         for (String slot : CosmeticSelection.SLOTS) {
            if (!"trail".equals(slot) && view.items().get(slot) != null) {
               if ("feet".equals(slot)) {
                  for (String leg : new String[]{"left_leg", "right_leg"}) {
                     matrices.pushPose();

                     try {
                        boolean left = "left_leg".equals(leg);
                        (left ? ((PlayerModel)this.getParentModel()).leftLeg : ((PlayerModel)this.getParentModel()).rightLeg).translateAndRotate(matrices);
                        matrices.translate((left ? -1.9F : 1.9F) / 16.0F, -0.75F, 0.0F);
                        this.drawItem(catalog, slot, matrices, vertexConsumers, light, view, leg);
                     } finally {
                        matrices.popPose();
                     }
                  }
               } else {
                  matrices.pushPose();

                  try {
                     if ("face".equals(slot) || "head".equals(slot)) {
                        ((PlayerModel)this.getParentModel()).head.translateAndRotate(matrices);
                     } else if (!"hand".equals(slot) && (!"aura".equals(slot) || catalog.auraUsesTorso(view.items().get(slot)))) {
                        ((PlayerModel)this.getParentModel()).body.translateAndRotate(matrices);
                     } else {
                        ((PlayerModel)this.getParentModel()).rightArm.translateAndRotate(matrices);
                        matrices.translate(0.3125F, -0.125F, 0.0F);
                     }

                     this.drawItem(catalog, slot, matrices, vertexConsumers, light, view, null);
                  } finally {
                     matrices.popPose();
                  }
               }
            }
         }
      }
   }

   private void drawItem(
      CosmeticCatalog.Catalog catalog, String slot, PoseStack matrices, MultiBufferSource vertexConsumers, int light, CosmeticView view, String leg
   ) {
      CosmeticCatalog.Item selected = catalog.get(view.items().get(slot));
      CosmeticCatalog.Item item = selected == null ? null : selected.forWingDepth(CubeonHudConfig.get().wingDepth);
      if (item != null) {
         CosmeticAnimation.Frame itemAnimation = view.animation() == null ? null : view.animation().forItem(item);
         boolean fullbright = item.usesAuraFullbright();

         for (int pass = 0; pass < item.renderPassCount(); pass++) {
            if (!fullbright || pass != 1 || item.softGlow) {
               boolean halo = pass == 2;
               boolean blended = halo || pass == 1 && item.softGlow;
               int samples = halo ? 8 : 1;
               int tint = halo ? 240 : 255;
               int passLight = pass == 0 && !fullbright ? light : 15728880;
               ResourceLocation texture = ResourceLocation.tryBuild(
                  "cubeon-client", "textures/cosmetics/" + (pass == 0 ? item.texture : item.emissiveTexture)
               );
               VertexConsumer buffer = vertexConsumers.getBuffer(blended ? RenderType.entityTranslucentEmissive(texture, false) : RenderType.entityCutoutNoCull(texture));
               Pose entry = matrices.last();
               Matrix4f position = entry.pose();
               Matrix3f normalMatrix = entry.normal();
               Vector3f normal = new Vector3f();

               for (CosmeticGeometry.Quad quad : CosmeticGeometry.quads(item, catalog.anchorX(item.slot))) {
                  if (leg == null || leg.equals(quad.motion)) {
                     this.posed.set(quad, itemAnimation);
                     normal.set(this.posed.normalX, this.posed.normalY, this.posed.normalZ);
                     normalMatrix.transform(normal);
                     if (normal.lengthSquared() > 1.0E-8F) {
                        normal.normalize();
                     }

                     for (int sample = 0; sample < samples; sample++) {
                        if (halo) {
                           this.posed.setHaloOffset(sample);
                        }

                        float dx = halo ? this.posed.haloX : 0.0F;
                        float dy = halo ? this.posed.haloY : 0.0F;
                        float dz = halo ? this.posed.haloZ : 0.0F;

                        for (int i = 0; i < 4; i++) {
                           buffer.vertex(position, (this.posed.x[i] + dx) / 16.0F, (this.posed.y[i] + dy) / 16.0F, (this.posed.z[i] + dz) / 16.0F)
                              .color(tint, tint, tint, halo ? this.posed.haloAlpha : 255)
                              .uv(quad.u[i], quad.v[i])
                              .overlayCoords(OverlayTexture.NO_OVERLAY)
                              .uv2(passLight)
                              .normal(normal.x, normal.y, normal.z);
                           buffer.endVertex();
                        }
                     }
                  }
               }
            }
         }

         if (this.replacesElytra) {
            CosmeticElytra.drawn(item);
         }
      }
   }
}
