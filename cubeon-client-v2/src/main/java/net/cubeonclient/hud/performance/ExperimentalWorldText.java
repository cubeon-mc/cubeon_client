package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;

public final class ExperimentalWorldText {
   public static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   public static long visits;
   public static long glyphsCollected;
   public static long runsCollected;

   private ExperimentalWorldText() {
   }

   public static List<TextRenderable> collect(PreparedText prepared) {
      final List<TextRenderable> glyphs = new ArrayList<>();
      final boolean[] overflow = new boolean[]{false};
      prepared.visit(new GlyphVisitor() {
         public void acceptRenderable(TextRenderable glyph) {
            if (glyphs.size() < 512) {
               glyphs.add(glyph);
            } else {
               overflow[0] = true;
            }
         }
      });
      if (overflow[0]) {
         return null;
      }

      List<TextRenderable> runs = new ArrayList<>();
      int start = 0;

      while (start < glyphs.size()) {
         TextRenderable first = glyphs.get(start);
         int end = start + 1;

         while (end < glyphs.size() && compatible(first, glyphs.get(end))) {
            end++;
         }

         runs.add(end == start + 1 ? first : new ExperimentalWorldText.Run(glyphs.subList(start, end).toArray(TextRenderable[]::new)));
         start = end;
      }

      if (DIAGNOSTICS) {
         glyphsCollected = glyphsCollected + glyphs.size();
         runsCollected = runsCollected + runs.size();
      }

      return List.copyOf(runs);
   }

   private static boolean compatible(TextRenderable a, TextRenderable b) {
      for (DisplayMode mode : DisplayMode.values()) {
         if (a.renderType(mode) != b.renderType(mode)) {
            return false;
         }
      }

      return a.textureView() == b.textureView() && a.guiPipeline() == b.guiPipeline();
   }

   private record Run(TextRenderable[] glyphs) implements TextRenderable {
      public void render(Matrix4fc pose, VertexConsumer consumer, int light, boolean shadow) {
         for (TextRenderable glyph : this.glyphs) {
            glyph.render(pose, consumer, light, shadow);
         }
      }

      public RenderType renderType(DisplayMode mode) {
         return this.glyphs[0].renderType(mode);
      }

      public GpuTextureView textureView() {
         return this.glyphs[0].textureView();
      }

      public RenderPipeline guiPipeline() {
         return this.glyphs[0].guiPipeline();
      }

      public float left() {
         float value = Float.POSITIVE_INFINITY;

         for (TextRenderable glyph : this.glyphs) {
            value = Math.min(value, glyph.left());
         }

         return value;
      }

      public float top() {
         float value = Float.POSITIVE_INFINITY;

         for (TextRenderable glyph : this.glyphs) {
            value = Math.min(value, glyph.top());
         }

         return value;
      }

      public float right() {
         float value = Float.NEGATIVE_INFINITY;

         for (TextRenderable glyph : this.glyphs) {
            value = Math.max(value, glyph.right());
         }

         return value;
      }

      public float bottom() {
         float value = Float.NEGATIVE_INFINITY;

         for (TextRenderable glyph : this.glyphs) {
            value = Math.max(value, glyph.bottom());
         }

         return value;
      }
   }
}
