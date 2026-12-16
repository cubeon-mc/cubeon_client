package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class FastPulseWorldTextGeometry {
   private FastPulseWorldTextGeometry() {
   }

   public static List<TextRenderable> bake(PreparedText text, final long deadline) {
      final List<TextRenderable> result = new ArrayList<>();
      final int[] vertices = new int[]{0};
      final boolean[] overflow = new boolean[]{false};
      text.visit(new GlyphVisitor() {
         public void acceptRenderable(TextRenderable glyph) {
            if (!overflow[0]) {
               if (result.size() != 512 && System.nanoTime() <= deadline) {
                  TextRenderable baked = FastPulseWorldTextGeometry.bakeGlyph(glyph);
                  if (baked instanceof FastPulseWorldTextGeometry.Geometry geometry) {
                     vertices[0] = vertices[0] + geometry.colors.length;
                  }

                  if (vertices[0] > 2048) {
                     overflow[0] = true;
                  } else {
                     result.add(baked);
                  }
               } else {
                  overflow[0] = true;
               }
            }
         }
      });
      return !overflow[0] && vertices[0] != 0 ? List.copyOf(result) : null;
   }

   public static TextRenderable bakeGlyph(TextRenderable glyph) {
      if (!glyph.getClass().getName().equals("net.minecraft.client.gui.font.glyphs.BakedSheetGlyph$GlyphInstance")) {
         return glyph;
      }

      FastPulseWorldTextGeometry.Capture capture = new FastPulseWorldTextGeometry.Capture();
      glyph.render(capture.pose, capture, 0, false);
      return !capture.failed && capture.count != 0 && capture.count % 4 == 0 && capture.attributes == 7
         ? new FastPulseWorldTextGeometry.Geometry(glyph, Arrays.copyOf(capture.data, capture.count * 5), Arrays.copyOf(capture.colors, capture.count))
         : glyph;
   }

   private static final class Capture implements VertexConsumer {
      private final Matrix4fc pose = new Matrix4f();
      private final float[] data = new float[80];
      private final int[] colors = new int[16];
      private int count;
      private int attributes;
      private boolean failed;

      public VertexConsumer addVertex(Matrix4fc matrix, float x, float y, float z) {
         if (matrix == this.pose
            && this.count != 16
            && (this.count == 0 || this.attributes == 7)
            && Float.isFinite(x)
            && Float.isFinite(y)
            && Float.isFinite(z)) {
            int offset = this.count++ * 5;
            this.data[offset] = x;
            this.data[offset + 1] = y;
            this.data[offset + 2] = z;
            this.attributes = 0;
            return this;
         } else {
            this.failed = true;
            return this;
         }
      }

      public VertexConsumer setColor(int color) {
         if (this.count == 0) {
            this.failed = true;
         } else {
            this.colors[this.count - 1] = color;
         }

         this.attributes |= 1;
         return this;
      }

      public VertexConsumer setUv(float u, float v) {
         if (this.count != 0 && Float.isFinite(u) && Float.isFinite(v)) {
            this.data[(this.count - 1) * 5 + 3] = u;
            this.data[(this.count - 1) * 5 + 4] = v;
         } else {
            this.failed = true;
         }

         this.attributes |= 2;
         return this;
      }

      public VertexConsumer setLight(int light) {
         if (light != 0) {
            this.failed = true;
         }

         this.attributes |= 4;
         return this;
      }

      private VertexConsumer unsupported() {
         this.failed = true;
         return this;
      }

      public VertexConsumer addVertex(float x, float y, float z) {
         return this.unsupported();
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this.unsupported();
      }

      public VertexConsumer setUv1(int u, int v) {
         return this.unsupported();
      }

      public VertexConsumer setUv2(int u, int v) {
         return this.unsupported();
      }

      public VertexConsumer setUv3(float u, float v) {
         return this.unsupported();
      }

      public VertexConsumer setNormal(float x, float y, float z) {
         return this.unsupported();
      }

      public VertexConsumer setLineWidth(float width) {
         return this.unsupported();
      }
   }

   private record Geometry(TextRenderable original, float[] data, int[] colors) implements TextRenderable {
      public void render(Matrix4fc pose, VertexConsumer target, int light, boolean gui) {
         if (gui) {
            this.original.render(pose, target, light, true);
         } else {
            int vertex = 0;

            for (int offset = 0; vertex < this.colors.length; offset += 5) {
               target.addVertex(pose, this.data[offset], this.data[offset + 1], this.data[offset + 2])
                  .setColor(this.colors[vertex])
                  .setUv(this.data[offset + 3], this.data[offset + 4])
                  .setLight(light);
               vertex++;
            }
         }
      }

      public RenderType renderType(DisplayMode mode) {
         return this.original.renderType(mode);
      }

      public GpuTextureView textureView() {
         return this.original.textureView();
      }

      public RenderPipeline guiPipeline() {
         return this.original.guiPipeline();
      }

      public float left() {
         return this.original.left();
      }

      public float top() {
         return this.original.top();
      }

      public float right() {
         return this.original.right();
      }

      public float bottom() {
         return this.original.bottom();
      }
   }
}
