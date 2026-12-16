package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalCullBounds;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public class ExperimentalCullOwnerMixin implements ExperimentalCullBounds.Owner {
   @Unique
   private ExperimentalCullBounds cubeonclient$bounds;

   @Override
   public ExperimentalCullBounds cubeonclient$cullBounds() {
      if (this.cubeonclient$bounds == null) {
         this.cubeonclient$bounds = new ExperimentalCullBounds();
      }

      return this.cubeonclient$bounds;
   }
}
