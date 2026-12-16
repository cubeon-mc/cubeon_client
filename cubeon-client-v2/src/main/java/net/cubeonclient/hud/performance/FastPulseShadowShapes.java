package net.cubeonclient.hud.performance;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FastPulseShadowShapes {
   private static final boolean ENABLED = Boolean.getBoolean("cubeonclient.fastpulse.enableShadowShapes")
      && !Boolean.getBoolean("cubeonclient.fastpulse.disableShadowShapes");
   private static final FastPulseFrameShapes<VoxelShape> CACHE = new FastPulseFrameShapes<>(1024);

   private FastPulseShadowShapes() {
   }

   public static void beginFrame() {
      if (ENABLED) {
         CACHE.clear();
      }
   }

   public static VoxelShape get(BlockState state, BlockGetter world, BlockPos position, Supplier<VoxelShape> original) {
      Minecraft client = Minecraft.getInstance();
      return ENABLED && client != null && client.isSameThread() && !state.getBlock().hasDynamicShape()
         ? CACHE.get(world, state, position.asLong(), original)
         : original.get();
   }
}
