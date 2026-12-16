package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;

public final class FastPulsePreparedGeometry {
   private static final boolean CACHE_BOUNDS = Boolean.getBoolean("cubeonclient.experimental.textBounds");
   private final FastPulseGeometryCache<Object, PreparedText> cache = new FastPulseGeometryCache<>(128);

   public PreparedText prepare(Object key, Object language, long generation, Supplier<PreparedText> original) {
      PreparedText cached = this.cache.get(key, language, generation);
      if (cached != null) {
         return cached;
      }

      final PreparedText prepared = original.get();
      PreparedText result = new FastPulsePreparedGeometry.WorldPrepared() {
         private List<TextRenderable> worldRuns;
         private boolean attempted;
         private FastPulseTextBaking.State baking;
         private FastPulseTextBaking.State guiBaking;
         private ScreenRectangle cachedBounds;
         private boolean boundsKnown;

         @Override
         public boolean visitGuiBaked(GlyphVisitor visitor) {
            if (this.guiBaking == null) {
               this.guiBaking = new FastPulseTextBaking.State(true);
            }

            return this.guiBaking.visit(prepared, visitor);
         }

         @Override
         public void visitBaked(GlyphVisitor visitor) {
            if (this.baking == null) {
               this.baking = new FastPulseTextBaking.State();
            }

            if (!this.baking.visit(prepared, visitor)) {
               prepared.visit(visitor);
            }
         }

         @Override
         public void visitWorld(GlyphVisitor visitor) {
            if (!this.attempted) {
               this.worldRuns = ExperimentalWorldText.collect(prepared);
               this.attempted = true;
            }

            if (this.worldRuns == null) {
               prepared.visit(visitor);
            } else {
               for (TextRenderable run : this.worldRuns) {
                  visitor.acceptRenderable(run);
               }
            }
         }

         public void visit(GlyphVisitor visitor) {
            prepared.visit(visitor);
         }

         public ScreenRectangle bounds() {
            if (FastPulsePreparedGeometry.CACHE_BOUNDS && RenderSystem.isOnRenderThread()) {
               if (!this.boundsKnown) {
                  this.cachedBounds = prepared.bounds();
                  this.boundsKnown = true;
               }

               return this.cachedBounds;
            } else {
               return prepared.bounds();
            }
         }
      };
      this.cache.put(key, language, generation, result);
      return result;
   }

   public interface WorldPrepared extends PreparedText {
      void visitWorld(GlyphVisitor var1);

      void visitBaked(GlyphVisitor var1);

      boolean visitGuiBaked(GlyphVisitor var1);
   }
}
