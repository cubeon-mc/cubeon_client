package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalEntityStates;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class ExperimentalEntityStatesOwnerMixin implements ExperimentalEntityStates.Owner {
   @Unique
   private ExperimentalEntityStates.Slot cubeonclient$state;

   @Override
   public ExperimentalEntityStates.Slot cubeonclient$stateSlot() {
      if (this.cubeonclient$state == null) {
         this.cubeonclient$state = new ExperimentalEntityStates.Slot();
      }

      return this.cubeonclient$state;
   }
}
