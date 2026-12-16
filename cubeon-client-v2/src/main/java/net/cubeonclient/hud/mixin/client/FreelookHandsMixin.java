package net.cubeonclient.hud.mixin.client;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FirstPersonHandsAndItems.class)
public interface FreelookHandsMixin {
   @Accessor("mainHandHeight")
   void cubeonclient$setMainHandHeight(float var1);

   @Accessor("oMainHandHeight")
   void cubeonclient$setOldMainHandHeight(float var1);

   @Accessor("offHandHeight")
   void cubeonclient$setOffHandHeight(float var1);

   @Accessor("oOffHandHeight")
   void cubeonclient$setOldOffHandHeight(float var1);
}
