package net.cubeonclient.hud.performance;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ExperimentalBlockEntityChecks {
   public static final AtomicLong RENDERERS = new AtomicLong();
   private static final ClassValue<Boolean> FIXED = new ClassValue<Boolean>() {
      protected Boolean computeValue(Class<?> renderer) {
         try {
            return renderer.getMethod("getRenderBoundingBox", BlockEntity.class)
               .getDeclaringClass()
               .getName()
               .equals("dev.tr7zw.entityculling.BlockEntityRenderFabricExtension");
         } catch (NoSuchMethodException absent) {
            return true;
         } catch (SecurityException | LinkageError unsupported) {
            return false;
         }
      }
   };

   public static boolean fixedBounds(Object renderer) {
      return renderer != null && FIXED.get(renderer.getClass());
   }

   public interface Owner {
      ExperimentalBlockEntityChecks.Slot cubeonclient$prefetchSlot();

      void cubeonclient$invalidatePrefetch();
   }

   public static final class Slot {
      public Object owner;
      public Object dispatcher;
      public long generation;
      public Map<BlockPos, BlockEntity> map;
      public int size;
      public Object[] entries;

      public boolean matches(Object owner, Object dispatcher, long generation, Map<BlockPos, BlockEntity> map) {
         if (this.entries != null
            && this.owner == owner
            && this.dispatcher == dispatcher
            && this.generation == generation
            && this.map == map
            && this.size == map.size()) {
            for (Object entry : this.entries) {
               if (((BlockEntity)entry).isRemoved()) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }

      public void clear() {
         this.entries = null;
         this.map = null;
         this.owner = null;
         this.dispatcher = null;
      }
   }
}
