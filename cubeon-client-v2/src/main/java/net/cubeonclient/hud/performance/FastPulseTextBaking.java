package net.cubeonclient.hud.performance;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.TextRenderable.Styled;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class FastPulseTextBaking {
   public static final boolean ENABLED = Boolean.getBoolean("cubeonclient.experimental.worldTextGeometry")
      && Boolean.getBoolean("cubeonclient.experimental.textBaking")
      && !FabricLoader.getInstance().isModLoaded("tekst")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod")
      && !FabricLoader.getInstance().isModLoaded("polydium")
      && !FabricLoader.getInstance().isModLoaded("modernui")
      && !FabricLoader.getInstance().isModLoaded("caxton");
   public static final boolean GUI_ENABLED = Boolean.getBoolean("cubeonclient.experimental.guiBaking")
      && !FabricLoader.getInstance().isModLoaded("tekst")
      && !FabricLoader.getInstance().isModLoaded("iris")
      && !FabricLoader.getInstance().isModLoaded("vulkanmod")
      && !FabricLoader.getInstance().isModLoaded("polydium");
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("cubeonclient.experimental.renderDiagnostics");
   private static final List<FastPulseTextBaking.Page> PAGES = new ArrayList<>();
   private static long epoch;
   private static long generation = Long.MIN_VALUE;
   private static long lastAttemptFrame = Long.MIN_VALUE;
   private static long fullAt;
   public static long bakedStrings;
   public static long bakedQuads;
   public static long originalQuads;
   public static long bakedVisits;
   public static long rejections;
   public static long resets;
   public static long rejectedGlyph;
   public static long rejectedGeometry;
   public static long rejectedPixels;
   public static long rejectedRaster;
   public static long rejectedBudget;
   private static boolean diagnosticBypass;

   public static boolean capturesPixels() {
      return GUI_ENABLED;
   }

   private FastPulseTextBaking() {
   }

   public static void beginFrame() {
      if (ENABLED || GUI_ENABLED) {
         long next = FastPulseTextWidths.generation();
         if (generation != next || fullAt != 0L && System.nanoTime() - fullAt > 60000000000L) {
            for (FastPulseTextBaking.Page page : PAGES) {
               Minecraft.getInstance().getTextureManager().release(page.id);
            }

            PAGES.clear();
            generation = next;
            fullAt = 0L;
            epoch++;
            if (DIAGNOSTICS) {
               resets++;
            }
         }
      }
   }

   public static int pages() {
      return PAGES.size();
   }

   public static void diagnosticBypass(boolean value) {
      if (DIAGNOSTICS) {
         diagnosticBypass = value;
      }
   }

   private static List<TextRenderable> bake(PreparedText text, boolean gui) {
      if (!gui) {
         return FastPulseWorldTextGeometry.bake(text, System.nanoTime() + 2000000L);
      }

      long deadline = System.nanoTime() + 2000000L;
      final List<TextRenderable> input = new ArrayList<>();
      final boolean[] overflow = new boolean[]{false};
      text.visit(new GlyphVisitor() {
         public void acceptRenderable(TextRenderable renderable) {
            if (input.size() < 512) {
               input.add(renderable);
            } else {
               overflow[0] = true;
            }
         }
      });
      if (overflow[0]) {
         return null;
      }

      List<Object> plan = new ArrayList<>();
      List<TextRenderable> run = new ArrayList<>();
      List<FastPulseTextRaster.Tile> tiles = new ArrayList<>();
      int[] counts = new int[3];
      int pixels = 0;

      for (TextRenderable glyph : input) {
         FastPulseTextBaking.Collector collector = new FastPulseTextBaking.Collector();
         if (glyph.guiPipeline() == RenderPipelines.GUI_TEXT
            && glyph.getClass().getName().equals("net.minecraft.client.gui.font.glyphs.BakedSheetGlyph$GlyphInstance")) {
            collector.texture = glyph.textureView();
            glyph.render(new Matrix4f(), collector, 0, gui);

            for (FastPulseTextRaster.Tile tile : collector.tiles) {
               if (tile.color() >>> 24 != 255) {
                  collector.failed = true;
               }
            }
         } else {
            collector.failed = true;
            if (DIAGNOSTICS && glyph instanceof Styled) {
               rejectedGlyph++;
            }
         }

         pixels += collector.pixelCount;
         if (System.nanoTime() > deadline || pixels > 65536) {
            if (DIAGNOSTICS) {
               rejectedBudget++;
            }

            return null;
         }

         if (!collector.failed && collector.count == 0 && !collector.tiles.isEmpty()) {
            if (!tiles.isEmpty() && tiles.get(0).density() != collector.tiles.get(0).density()) {
               finishRun(plan, run, tiles, counts);
            }

            run.add(glyph);
            tiles.addAll(collector.tiles);
         } else {
            if (DIAGNOSTICS) {
               rejectedGeometry++;
            }

            finishRun(plan, run, tiles, counts);
            plan.add(glyph);
         }
      }

      finishRun(plan, run, tiles, counts);
      if (counts[0] <= counts[1]) {
         return null;
      }

      List<TextRenderable> output = new ArrayList<>();

      for (Object entry : plan) {
         if (entry instanceof TextRenderable renderable) {
            output.add(renderable);
         } else {
            TextRenderable baked = upload((FastPulseTextRaster.Layer)entry);
            if (baked == null) {
               return null;
            }

            output.add(baked);
         }
      }

      if (DIAGNOSTICS) {
         bakedStrings++;
         originalQuads = originalQuads + counts[0];
         bakedQuads = bakedQuads + counts[1];
      }

      return List.copyOf(output);
   }

   private static void finishRun(List<Object> plan, List<TextRenderable> run, List<FastPulseTextRaster.Tile> tiles, int[] counts) {
      if (!run.isEmpty()) {
         List<FastPulseTextRaster.Layer> layers = FastPulseTextRaster.compose(tiles);
         int pixels = 0;
         if (layers != null) {
            for (FastPulseTextRaster.Layer layer : layers) {
               pixels += layer.pixels().length;
            }
         }

         if (counts[2] + pixels > 262144) {
            layers = null;
         }

         if (layers == null) {
            plan.addAll(run);
            if (DIAGNOSTICS) {
               rejectedRaster++;
            }
         } else {
            plan.addAll(layers);
            counts[0] += tiles.size();
            counts[1] += layers.size();
            counts[2] += pixels;
         }

         run.clear();
         tiles.clear();
      }
   }

   private static TextRenderable upload(FastPulseTextRaster.Layer layer) {
      for (FastPulseTextBaking.Page page : PAGES) {
         TextRenderable result = page.put(layer);
         if (result != null) {
            return result;
         }
      }

      if (PAGES.size() == 4) {
         fullAt = System.nanoTime();
         return null;
      } else {
         FastPulseTextBaking.Page page = new FastPulseTextBaking.Page(PAGES.size());
         PAGES.add(page);
         return page.put(layer);
      }
   }

   private record Baked(FastPulseTextBaking.Page page, float left, float top, float z, float width, float height, float u0, float v0, float u1, float v1)
      implements TextRenderable {
      public float right() {
         return this.left + this.width;
      }

      public float bottom() {
         return this.top + this.height;
      }

      public GpuTextureView textureView() {
         return this.page.texture.getTextureView();
      }

      public RenderPipeline guiPipeline() {
         return this.page.types.guiPipeline();
      }

      public RenderType renderType(DisplayMode mode) {
         return this.page.types.select(mode);
      }

      public void render(Matrix4fc pose, VertexConsumer target, int light, boolean gui) {
         target.addVertex(pose, this.left, this.top, this.z).setColor(-1).setUv(this.u0, this.v0).setLight(light);
         target.addVertex(pose, this.left, this.bottom(), this.z).setColor(-1).setUv(this.u0, this.v1).setLight(light);
         target.addVertex(pose, this.right(), this.bottom(), this.z).setColor(-1).setUv(this.u1, this.v1).setLight(light);
         target.addVertex(pose, this.right(), this.top, this.z).setColor(-1).setUv(this.u1, this.v0).setLight(light);
      }
   }

   private static final class Collector implements VertexConsumer {
      private final float[][] vertices = new float[4][5];
      private final int[] colors = new int[4];
      private final List<FastPulseTextRaster.Tile> tiles = new ArrayList<>();
      private GpuTextureView texture;
      private int count;
      private int pixelCount;
      private boolean failed;

      public VertexConsumer addVertex(float x, float y, float z) {
         if (this.count == 4) {
            this.finishQuad();
         }

         this.vertices[this.count][0] = x;
         this.vertices[this.count][1] = y;
         this.vertices[this.count][2] = z;
         this.count++;
         return this;
      }

      public VertexConsumer setColor(int color) {
         this.colors[this.count - 1] = color;
         return this;
      }

      public VertexConsumer setColor(int r, int g, int b, int a) {
         return this.setColor(a << 24 | r << 16 | g << 8 | b);
      }

      public VertexConsumer setUv(float u, float v) {
         this.vertices[this.count - 1][3] = u;
         this.vertices[this.count - 1][4] = v;
         return this;
      }

      public VertexConsumer setUv2(int a, int b) {
         if (this.count == 4) {
            this.finishQuad();
         }

         return this;
      }

      public VertexConsumer setUv1(int a, int b) {
         this.failed = true;
         return this;
      }

      public VertexConsumer setUv3(float a, float b) {
         this.failed = true;
         return this;
      }

      public VertexConsumer setNormal(float a, float b, float c) {
         this.failed = true;
         return this;
      }

      public VertexConsumer setLineWidth(float value) {
         this.failed = true;
         return this;
      }

      private void finishQuad() {
         this.count = 0;
         if (!this.failed && this.tiles.size() < 512) {
            float[] a = this.vertices[0];
            float[] b = this.vertices[1];
            float[] c = this.vertices[2];
            float[] d = this.vertices[3];
            if (a[0] == b[0]
               && c[0] == d[0]
               && a[1] == d[1]
               && b[1] == c[1]
               && a[2] == b[2]
               && a[2] == c[2]
               && a[2] == d[2]
               && a[3] == b[3]
               && c[3] == d[3]
               && a[4] == d[4]
               && b[4] == c[4]
               && this.colors[0] == this.colors[1]
               && this.colors[0] == this.colors[2]
               && this.colors[0] == this.colors[3]) {
               int atlasWidth = this.texture.getWidth(0);
               int atlasHeight = this.texture.getHeight(0);
               int sx = Math.round(a[3] * atlasWidth - 0.01F);
               int sy = Math.round(a[4] * atlasHeight - 0.01F);
               int w = Math.round(c[3] * atlasWidth + 0.01F) - sx;
               int h = Math.round(c[4] * atlasHeight + 0.01F) - sy;
               if (w >= 1 && h >= 1 && w <= 256 && h <= 256 && (this.pixelCount += w * h) <= 65536) {
                  float density = w / (c[0] - a[0]);
                  if (FastPulseTextRaster.integral(density)
                     && Float.isFinite(density)
                     && !(density < 1.0F)
                     && !(density > 4.0F)
                     && !(Math.abs((c[1] - a[1]) * density - h) > 1.0E-4F)) {
                     int[] pixels = FastPulseFontPixels.region(this.texture, sx, sy, w, h);
                     if (pixels == null) {
                        if (FastPulseTextBaking.DIAGNOSTICS) {
                           FastPulseTextBaking.rejectedPixels++;
                        }

                        this.failed = true;
                     } else {
                        this.tiles.add(new FastPulseTextRaster.Tile(a[0], a[1], a[2], w, h, Math.round(density), this.colors[0], pixels));
                     }
                  } else {
                     this.failed = true;
                  }
               } else {
                  this.failed = true;
               }
            } else {
               this.failed = true;
            }
         } else {
            this.failed = true;
         }
      }
   }

   private static final class Page {
      private final Identifier id;
      private final DynamicTexture texture;
      private final GlyphRenderTypes types;
      private int x;
      private int y;
      private int rowHeight;

      private Page(int index) {
         this.id = Identifier.fromNamespaceAndPath("cubeon-client", "fastpulse/text_bake_" + index);
         this.texture = new DynamicTexture("FastPulse text baking", 512, 512, true);
         Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
         this.types = GlyphRenderTypes.createForColorTexture(this.id);
      }

      private TextRenderable put(FastPulseTextRaster.Layer layer) {
         int width = layer.width() + 2;
         int height = layer.height() + 2;
         if (this.x + width > 512) {
            this.x = 0;
            this.y = this.y + this.rowHeight;
            this.rowHeight = 0;
         }

         if (this.y + height > 512) {
            return null;
         }

         NativeImage image = new NativeImage(width, height, true);

         try {
            for (int row = 0; row < layer.height(); row++) {
               for (int col = 0; col < layer.width(); col++) {
                  image.setPixel(col + 1, row + 1, layer.pixels()[row * layer.width() + col]);
               }
            }

            image.copyRect(this.texture.getPixels(), 0, 0, this.x, this.y, width, height, false, false);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture.getTexture(), image, 0, 0, this.x, this.y);
         } catch (Throwable var8) {
            try {
               image.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         image.close();
         FastPulseTextBaking.Baked var9 = new FastPulseTextBaking.Baked(
            this,
            layer.x(),
            layer.y(),
            layer.z(),
            (float)layer.width() / layer.density(),
            (float)layer.height() / layer.density(),
            (this.x + 1 + 0.01F) / 512.0F,
            (this.y + 1 + 0.01F) / 512.0F,
            (this.x + 1 + layer.width() - 0.01F) / 512.0F,
            (this.y + 1 + layer.height() - 0.01F) / 512.0F
         );
         this.x += width;
         this.rowHeight = Math.max(this.rowHeight, height);
         return var9;
      }
   }

   public static final class State {
      private final boolean gui;
      private long seenEpoch = -1L;
      private long firstSeen;
      private long lastSeen;
      private int visits;
      private boolean attempted;
      private List<TextRenderable> result;

      public State() {
         this(false);
      }

      public State(boolean gui) {
         this.gui = gui;
      }

      public boolean visit(PreparedText original, GlyphVisitor visitor) {
         if ((this.gui ? FastPulseTextBaking.GUI_ENABLED : FastPulseTextBaking.ENABLED)
            && !FastPulseTextBaking.diagnosticBypass
            && RenderSystem.isOnRenderThread()
            && FastPulseTextBaking.generation == FastPulseTextWidths.generation()) {
            long now = System.nanoTime();
            long stateEpoch = this.gui ? FastPulseTextBaking.epoch : FastPulseTextBaking.generation;
            if (this.seenEpoch != stateEpoch) {
               this.seenEpoch = stateEpoch;
               this.result = null;
               this.attempted = false;
               this.visits = 0;
               this.firstSeen = now;
            }

            if (now - this.lastSeen > 500000000L && this.result == null) {
               this.firstSeen = now;
               this.visits = 0;
            }

            this.lastSeen = now;
            this.visits++;
            if (this.result == null
               && !this.attempted
               && (!this.gui || FastPulseTextBaking.fullAt == 0L)
               && this.visits >= 8
               && now - this.firstSeen >= 500000000L
               && FastPulseTextBaking.lastAttemptFrame != FastPulseSceneClock.frame()) {
               FastPulseTextBaking.lastAttemptFrame = FastPulseSceneClock.frame();
               this.attempted = true;
               this.result = FastPulseTextBaking.bake(original, this.gui);
               if (FastPulseTextBaking.DIAGNOSTICS && this.result == null) {
                  FastPulseTextBaking.rejections++;
               }
            }

            if (this.result == null) {
               return false;
            }

            if (FastPulseTextBaking.DIAGNOSTICS) {
               FastPulseTextBaking.bakedVisits++;
            }

            for (TextRenderable renderable : this.result) {
               visitor.acceptRenderable(renderable);
            }

            return true;
         } else {
            return false;
         }
      }
   }
}
