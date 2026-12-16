package net.cubeonclient.hud.mixin.client;

import net.cubeonclient.hud.performance.ExperimentalNameComponents;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class ExperimentalNameComponentsOwnerMixin implements ExperimentalNameComponents.Owner {
   @Unique
   private ExperimentalNameComponents.Slot cubeonclient$name;
   @Unique
   private ExperimentalNameComponents.Slot cubeonclient$score;

   @Override
   public ExperimentalNameComponents.Slot cubeonclient$nameSlot(boolean score) {
      if (score) {
         if (this.cubeonclient$score == null) {
            this.cubeonclient$score = new ExperimentalNameComponents.Slot();
         }

         return this.cubeonclient$score;
      } else {
         if (this.cubeonclient$name == null) {
            this.cubeonclient$name = new ExperimentalNameComponents.Slot();
         }

         return this.cubeonclient$name;
      }
   }
}
