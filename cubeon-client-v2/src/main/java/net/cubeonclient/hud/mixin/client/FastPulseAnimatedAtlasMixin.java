package net.cubeonclient.hud.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.performance.FastPulseAnimatedItemKey;
import net.cubeonclient.hud.performance.FastPulseAnimationStamps;
import net.cubeonclient.hud.performance.FastPulseSceneClock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.DynamicAtlasAllocator.Slot;
import net.minecraft.client.gui.render.DynamicAtlasAllocator.SlotState;
import net.minecraft.client.gui.render.GuiItemAtlas.SlotView;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiItemAtlas.class)
public class FastPulseAnimatedAtlasMixin {
   @Unique
   private static final boolean cubeonclient$enabled = Boolean.getBoolean("cubeonclient.fastpulse.enableAnimatedItems")
      && !Boolean.getBoolean("cubeonclient.fastpulse.disableAnimatedItems")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod");
   @Unique
   private final FastPulseAnimationStamps cubeonclient$animationStamps = new FastPulseAnimationStamps();
   @Unique
   private boolean cubeonclient$reuseAnimation;
   @Unique
   private boolean cubeonclient$refreshAnimation;

   @Unique
   private Object cubeonclient$key(TrackingItemStackRenderState state) {
      Minecraft client = Minecraft.getInstance();
      return cubeonclient$enabled && client != null && client.isSameThread() && state.isAnimated()
         ? FastPulseAnimatedItemKey.get(state.getModelIdentity(), CuboidItemModelWrapper.class)
         : null;
   }

   @WrapMethod(method = "getOrUpdate")
   private SlotView cubeonclient$updateAfterTextureTick(TrackingItemStackRenderState state, Operation<SlotView> original) {
      Object key = this.cubeonclient$key(state);
      long epoch = FastPulseSceneClock.textures();
      boolean previous = this.cubeonclient$reuseAnimation;
      boolean previousRefresh = this.cubeonclient$refreshAnimation;
      this.cubeonclient$refreshAnimation = key != null && !this.cubeonclient$animationStamps.current(key, epoch);
      this.cubeonclient$reuseAnimation = key != null;

      try {
         SlotView result = (SlotView)original.call(new Object[]{state});
         if (key != null && result != null && epoch == FastPulseSceneClock.textures()) {
            this.cubeonclient$animationStamps.baked(key, epoch);
         }

         return result;
      } finally {
         this.cubeonclient$reuseAnimation = previous;
         this.cubeonclient$refreshAnimation = previousRefresh;
      }
   }

   @WrapOperation(
      method = "getOrUpdate",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/DynamicAtlasAllocator;getOrAllocate(Ljava/lang/Object;Z)Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$Slot;"
      )
   )
   private Slot cubeonclient$invalidateChangedTexture(DynamicAtlasAllocator<Object> allocator, Object identity, boolean animated, Operation<Slot> original) {
      Slot slot = (Slot)original.call(new Object[]{allocator, identity, animated});
      if (this.cubeonclient$refreshAnimation
         && FastPulseAnimatedItemKey.get(identity, CuboidItemModelWrapper.class) != null
         && slot != null
         && slot.state() == SlotState.READY) {
         ((FastPulseAtlasSlotAccessor)slot).cubeonclient$state(SlotState.STALE);
      }

      return slot;
   }

   @WrapOperation(
      method = "getOrUpdate",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;isAnimated()Z")
   )
   private boolean cubeonclient$refreshOnlyAfterTextures(TrackingItemStackRenderState state, Operation<Boolean> original) {
      return (Boolean)original.call(new Object[]{state}) && (!this.cubeonclient$reuseAnimation || this.cubeonclient$key(state) == null);
   }
}
