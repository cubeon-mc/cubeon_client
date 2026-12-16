package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulseLightValues;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LightEngine.class)
public abstract class FastPulseLightMixin {
   @Shadow
   @Final
   protected LayerLightSectionStorage<?> storage;
   @Unique
   private static final boolean cubeonclient$lightEnabled = !Boolean.getBoolean("cubeonclient.fastpulse.disableLightCache")
      && !FabricLoader.getInstance().isModLoaded("scalablelux");
   @Unique
   private FastPulseLightValues cubeonclient$lightValues;

   @WrapMethod(method = "getLightValue(Lnet/minecraft/core/BlockPos;)I")
   private int cubeonclient$reusePublishedLight(BlockPos position, Operation<Integer> original) {
      Class<?> type = this.getClass();
      if (cubeonclient$lightEnabled
         && Minecraft.getInstance() != null
         && Minecraft.getInstance().isSameThread()
         && (type == BlockLightEngine.class || type == SkyLightEngine.class)) {
         FastPulseLightStorageAccessor access = (FastPulseLightStorageAccessor)this.storage;
         Object published = access.cubeonclient$visibleLightData();
         if (this.cubeonclient$lightValues == null) {
            this.cubeonclient$lightValues = new FastPulseLightValues();
         }

         long key = position.asLong();
         int cached = this.cubeonclient$lightValues.get(published, key);
         if (cached >= 0) {
            return cached;
         }

         int value = (Integer)original.call(new Object[]{position});
         if (access.cubeonclient$visibleLightData() == published) {
            this.cubeonclient$lightValues.put(published, key, value);
         }

         return value;
      } else {
         return (Integer)original.call(new Object[]{position});
      }
   }
}
