package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VillagerProfessionLayer.class)
public abstract class ExperimentalExtraVillagerTexturesMixin {
   @Unique
   private final String[] cubeonclient$categories = new String[64];
   @Unique
   private final Identifier[] cubeonclient$keys = new Identifier[64];
   @Unique
   private final Identifier[] cubeonclient$paths = new Identifier[64];

   @WrapMethod(method = "getIdentifier(Ljava/lang/String;Lnet/minecraft/resources/Identifier;)Lnet/minecraft/resources/Identifier;")
   private Identifier cubeonclient$identifier(String category, Identifier key, Operation<Identifier> original) {
      if (RenderSystem.isOnRenderThread() && category != null && key != null) {
         int slot = 31 * key.hashCode() + category.hashCode() & 63;
         if (key.equals(this.cubeonclient$keys[slot]) && category.equals(this.cubeonclient$categories[slot])) {
            return this.cubeonclient$paths[slot];
         }

         Identifier result = (Identifier)original.call(new Object[]{category, key});
         this.cubeonclient$categories[slot] = category;
         this.cubeonclient$keys[slot] = key;
         this.cubeonclient$paths[slot] = result;
         return result;
      } else {
         return (Identifier)original.call(new Object[]{category, key});
      }
   }
}
