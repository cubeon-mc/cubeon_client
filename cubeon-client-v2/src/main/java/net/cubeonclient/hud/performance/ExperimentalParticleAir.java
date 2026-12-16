package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ExperimentalParticleAir {
   private ExperimentalParticleAir() {
   }

   public static boolean empty(ClientLevel level, AABB box, Vec3 motion) {
      if (RenderSystem.isOnRenderThread() && !level.isDebug()) {
         double x0 = box.minX + Math.min(0.0, motion.x) - 1.0000001;
         double y0 = box.minY + Math.min(0.0, motion.y) - 1.0000001;
         double z0 = box.minZ + Math.min(0.0, motion.z) - 1.0000001;
         double x1 = box.maxX + Math.max(0.0, motion.x) + 1.0000001;
         double y1 = box.maxY + Math.max(0.0, motion.y) + 1.0000001;
         double z1 = box.maxZ + Math.max(0.0, motion.z) + 1.0000001;
         if (Double.isFinite(x0)
            && Double.isFinite(y0)
            && Double.isFinite(z0)
            && Double.isFinite(x1)
            && Double.isFinite(y1)
            && Double.isFinite(z1)
            && !(x0 < -3.0E7)
            && !(z0 < -3.0E7)
            && !(x1 > 3.0E7)
            && !(z1 > 3.0E7)
            && !(x1 < x0)
            && !(y1 < y0)
            && !(z1 < z0)
            && !(x1 - x0 > 16.0)
            && !(y1 - y0 > 16.0)
            && !(z1 - z0 > 16.0)
            && !(y0 < level.getMinY())
            && !(y1 > level.getMaxY())) {
            int minX = Mth.floor(x0) >> 4;
            int maxX = Mth.floor(x1) >> 4;
            int minZ = Mth.floor(z0) >> 4;
            int maxZ = Mth.floor(z1) >> 4;
            int minY = Mth.floor(y0) >> 4;
            int maxY = Mth.floor(y1) >> 4;

            for (int x = minX; x <= maxX; x++) {
               for (int z = minZ; z <= maxZ; z++) {
                  LevelChunk chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                  if (chunk == null) {
                     return false;
                  }

                  for (int y = minY; y <= maxY; y++) {
                     int index = chunk.getSectionIndexFromSectionY(y);
                     if (index < 0 || index >= chunk.getSections().length || !chunk.getSections()[index].hasOnlyAir()) {
                        return false;
                     }
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
