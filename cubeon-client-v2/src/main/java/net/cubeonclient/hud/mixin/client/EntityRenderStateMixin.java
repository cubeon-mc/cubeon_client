package net.cubeonclient.hud.mixin.client;

import java.util.UUID;
import net.cubeonclient.hud.accessor.EntityRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements EntityRenderStateAccessor {
   @Unique
   private int cubeonclient$entityId;
   @Unique
   private UUID cubeonclient$entityUuid;

   @Override
   public void cubeonclient$setEntity(Entity entity) {
      this.cubeonclient$entityId = entity == null ? 0 : entity.getId();
      this.cubeonclient$entityUuid = entity == null ? null : entity.getUUID();
   }

   @Override
   public Entity cubeonclient$getEntity() {
      UUID uuid = this.cubeonclient$entityUuid;
      if (uuid == null) {
         return null;
      }

      ClientLevel level = Minecraft.getInstance().level;
      Entity entity = level == null ? null : level.getEntity(this.cubeonclient$entityId);
      return entity != null && uuid.equals(entity.getUUID()) ? entity : null;
   }
}
