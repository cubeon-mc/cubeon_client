package com.cubeon.client.mixin;

import com.cubeon.client.emotes.EmotePose;
import com.cubeon.client.emotes.EmoteState;
import com.cubeon.client.hud.CubeonHudConfig;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class EmoteModelMixin {
   @Unique
   private boolean cubeon$posed;
   @Unique
   private EmotePose cubeon$previous;
   @Unique
   private float cubeon$hatX;
   @Unique
   private float cubeon$hatY;
   @Unique
   private float cubeon$hatZ;

   @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
   private void cubeon$reset(CallbackInfo ci) {
      if (this.cubeon$posed) {
         HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;
         model.head.zRot = 0.0F;
         model.body.zRot = 0.0F;
         cubeon$restore(model.head, 0, this.cubeon$previous);
         cubeon$restore(model.body, 1, this.cubeon$previous);
         cubeon$restore(model.rightArm, 2, this.cubeon$previous);
         cubeon$restore(model.leftArm, 3, this.cubeon$previous);
         cubeon$restore(model.rightLeg, 4, this.cubeon$previous);
         cubeon$restore(model.leftLeg, 5, this.cubeon$previous);
         model.hat.x = model.hat.x - this.cubeon$hatX;
         model.hat.y = model.hat.y - this.cubeon$hatY;
         model.hat.z = model.hat.z - this.cubeon$hatZ;
         this.cubeon$previous = null;
         this.cubeon$posed = false;
      }
   }

   @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
   private void cubeon$emote(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
      if (CubeonHudConfig.get().showEmotes && EmoteState.active()) {
         if (entity instanceof Player player) {
            if (player.isAlive() && !player.isPassenger() && !player.isFallFlying() && !player.isSwimming() && !player.isSleeping()) {
               EmotePose pose = EmoteState.frame(player.getUUID(), player.getName().getString(), animationProgress % 1.0F);
               if (pose != null) {
                  HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;
                  pose.anchorBody(
                     model.body.x,
                     model.body.y,
                     model.body.z,
                     model.body.xRot,
                     model.body.yRot,
                     model.body.zRot
                  );
                  cubeon$pose(model.head, 0, pose);
                  cubeon$pose(model.body, 1, pose);
                  cubeon$pose(model.rightArm, 2, pose);
                  cubeon$pose(model.leftArm, 3, pose);
                  cubeon$pose(model.rightLeg, 4, pose);
                  cubeon$pose(model.leftLeg, 5, pose);
                  this.cubeon$previous = pose;
                  float hatX = model.hat.x;
                  float hatY = model.hat.y;
                  float hatZ = model.hat.z;
                  model.hat.copyFrom(model.head);
                  this.cubeon$hatX = model.hat.x - hatX;
                  this.cubeon$hatY = model.hat.y - hatY;
                  this.cubeon$hatZ = model.hat.z - hatZ;
                  this.cubeon$posed = true;
               }
            }
         }
      }
   }

   @Unique
   private static void cubeon$restore(ModelPart part, int index, EmotePose pose) {
      part.x = part.x - pose.offsets[index * 3];
      part.y = part.y - pose.offsets[index * 3 + 1];
      part.z = part.z - pose.offsets[index * 3 + 2];
   }

   @Unique
   private static void cubeon$pose(ModelPart part, int index, EmotePose pose) {
      part.xRot = pose.blend(index, 0, part.xRot);
      part.yRot = pose.blend(index, 1, part.yRot);
      part.zRot = pose.blend(index, 2, part.zRot);
      pose.position(index, part.x, part.y, part.z);
      part.x = part.x + pose.offsets[index * 3];
      part.y = part.y + pose.offsets[index * 3 + 1];
      part.z = part.z + pose.offsets[index * 3 + 2];
   }
}
