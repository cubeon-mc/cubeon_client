package net.cubeonclient.hud.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.impl.render.BlockOverlayModule;
import net.minecraft.client.Minecraft;
import net.cubeonclient.hud.port.ClassicWorldDraw;
import net.minecraft.client.renderer.RenderType;

import net.minecraft.client.Camera;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes.DoubleLineConsumer;
import org.joml.Matrix4f;

public class BlockOverlayRenderer {
   public record Target(BlockPos pos,VoxelShape shape) {}
   private static Target target(Minecraft mc){
      if(mc.level==null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit))return null;
      BlockPos p=hit.getBlockPos();return new Target(p,mc.level.getBlockState(p).getShape(mc.level,p));
   }
   private static boolean ownOutlineDrawn;
   private static int outlinesOwed;
   private static final float[] NO_NUMBERS = new float[0];
   private static VoxelShape geometryShape;
   private static float geometryExpand = Float.NaN;
   private static float[] geometryBoxes = NO_NUMBERS;
   private static float[] geometryEdges = NO_NUMBERS;
   private static final BlockOverlayRenderer.ShapeReader BOX_READER = new BlockOverlayRenderer.ShapeReader(false);
   private static final BlockOverlayRenderer.ShapeReader EDGE_READER = new BlockOverlayRenderer.ShapeReader(true);

   public static void onCollectSubmits(WorldRenderContext context) {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm != null) {
         BlockOverlayModule module = mm.getModule(BlockOverlayModule.class);
         if (module != null && module.isEnabled()) {
            PoseStack poseStack = context.matrixStack();
            ClassicWorldDraw output = new ClassicWorldDraw(context.consumers());

            if (poseStack != null && output != null) {
               Camera cameraState = context.camera();
               Vec3 cameraPos = cameraState.getPosition();
               renderBlockIndicator(poseStack, output, cameraPos, module, target(Minecraft.getInstance()));
            }
         }
      }
   }

   public static boolean replacesVanillaOutline() {
      ModuleManager mm = ModuleManager.getInstance();
      if (mm == null) {
         return false;
      }

      BlockOverlayModule module = mm.getModule(BlockOverlayModule.class);
      return ownOutlineDrawn
         && outlinesOwed < 2
         && module != null
         && module.isEnabled()
         && module.shouldShowOutline()
         && !net.minecraft.client.Minecraft.getInstance().options.hideGui;
   }

   public static boolean replacesVanillaOutline(Target target) {
      if (target != null && replacesVanillaOutline()) {
         outlinesOwed++;
         return true;
      } else {
         return false;
      }
   }

   private static float grow(double value, double middle, float expand) {
      return (float)(value > middle ? value + expand : (value < middle ? value - expand : value));
   }

   private static void readGeometry(VoxelShape shape, float expand) {
      if (shape != geometryShape || expand != geometryExpand) {
         float[] boxes;
         float[] edges;
         if (shape != null && !shape.isEmpty()) {
            BOX_READER.start(expand, 0.0, 0.0, 0.0);
            shape.forAllBoxes(BOX_READER);
            EDGE_READER.start(
               expand,
               (shape.min(Axis.X) + shape.max(Axis.X)) / 2.0,
               (shape.min(Axis.Y) + shape.max(Axis.Y)) / 2.0,
               (shape.min(Axis.Z) + shape.max(Axis.Z)) / 2.0
            );
            shape.forAllEdges(EDGE_READER);
            boxes = BOX_READER.result(geometryBoxes);
            edges = EDGE_READER.result(geometryEdges);
         } else {
            boxes = new float[]{-expand, -expand, -expand, 1.0F + expand, 1.0F + expand, 1.0F + expand};
            edges = NO_NUMBERS;
         }

         geometryShape = shape;
         geometryExpand = expand;
         geometryBoxes = boxes;
         geometryEdges = edges;
      }
   }

   private static void renderBlockIndicator(
      PoseStack poseStack, ClassicWorldDraw output, Vec3 cameraPos, BlockOverlayModule module, Target target
   ) {
      Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (target != null && !mc.options.hideGui) {
         BlockPos blockPos = target.pos();
         VoxelShape shape = target.shape();
         float expand = (float)module.getExpandAmount();
         float originX = (float)(blockPos.getX() - cameraPos.x);
         float originY = (float)(blockPos.getY() - cameraPos.y);
         float originZ = (float)(blockPos.getZ() - cameraPos.z);
         readGeometry(shape, expand);
         float[] boxes = geometryBoxes;
         float[] edges = geometryEdges;
         if (module.shouldShowFill()) {
            int fillColor = module.getOverlayColorARGB();
            output.submitCustomGeometry(
               poseStack,
               RenderType.debugFilledBox(),
               (pose, buffer) -> {
                  for (int i = 0; i < boxes.length; i += 6) {
                     renderFilledBox(
                        buffer,
                        pose,
                        originX + boxes[i],
                        originY + boxes[i + 1],
                        originZ + boxes[i + 2],
                        originX + boxes[i + 3],
                        originY + boxes[i + 4],
                        originZ + boxes[i + 5],
                        fillColor
                     );
                  }
               }
            );
         }

         if (module.shouldShowOutline()) {
            int outlineColor = module.getOutlineColorARGB();
            float lineWidth = module.getOutlineWidth();
            output.submitCustomGeometry(
               poseStack,
               RenderType.lines(),
               (pose, buffer) -> {
                  ownOutlineDrawn = true;
                  outlinesOwed = 0;
                  if (edges.length == 0) {
                     for (int i = 0; i < boxes.length; i += 6) {
                        renderBoxOutline(
                           buffer,
                           pose,
                           originX + boxes[i],
                           originY + boxes[i + 1],
                           originZ + boxes[i + 2],
                           originX + boxes[i + 3],
                           originY + boxes[i + 4],
                           originZ + boxes[i + 5],
                           outlineColor,
                           lineWidth
                        );
                     }
                  } else {
                     for (int i = 0; i < edges.length; i += 6) {
                        renderLine(
                           buffer,
                           pose,
                           originX + edges[i],
                           originY + edges[i + 1],
                           originZ + edges[i + 2],
                           originX + edges[i + 3],
                           originY + edges[i + 4],
                           originZ + edges[i + 5],
                           outlineColor,
                           lineWidth
                        );
                     }
                  }
               }
            );
         }
      }
   }

   private static void renderFilledBox(VertexConsumer buffer, Pose pose, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color) {
      Matrix4f matrix = pose.pose();
      buffer.vertex(matrix, minX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, minY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, minX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, minY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, minY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, minX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, minX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, minZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, maxY, maxZ).color(color).endVertex();
      buffer.vertex(matrix, maxX, minY, maxZ).color(color).endVertex();
   }

   private static void renderBoxOutline(
      VertexConsumer buffer, Pose pose, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color, float lineWidth
   ) {
      renderLine(buffer, pose, minX, minY, minZ, maxX, minY, minZ, color, lineWidth);
      renderLine(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, color, lineWidth);
      renderLine(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, color, lineWidth);
      renderLine(buffer, pose, minX, minY, maxZ, minX, minY, minZ, color, lineWidth);
      renderLine(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, color, lineWidth);
      renderLine(buffer, pose, maxX, maxY, minZ, maxX, maxY, maxZ, color, lineWidth);
      renderLine(buffer, pose, maxX, maxY, maxZ, minX, maxY, maxZ, color, lineWidth);
      renderLine(buffer, pose, minX, maxY, maxZ, minX, maxY, minZ, color, lineWidth);
      renderLine(buffer, pose, minX, minY, minZ, minX, maxY, minZ, color, lineWidth);
      renderLine(buffer, pose, maxX, minY, minZ, maxX, maxY, minZ, color, lineWidth);
      renderLine(buffer, pose, maxX, minY, maxZ, maxX, maxY, maxZ, color, lineWidth);
      renderLine(buffer, pose, minX, minY, maxZ, minX, maxY, maxZ, color, lineWidth);
   }

   static void renderLine(VertexConsumer buffer, Pose pose, float x1, float y1, float z1, float x2, float y2, float z2, int color, float lineWidth) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(len < 1.0E-4F)) {
         dx /= len;
         dy /= len;
         dz /= len;
         buffer.vertex(pose.pose(), x1, y1, z1).color(color).normal(pose.normal(), dx, dy, dz).endVertex();
         buffer.vertex(pose.pose(), x2, y2, z2).color(color).normal(pose.normal(), dx, dy, dz).endVertex();
      }
   }

   static final class ShapeReader implements DoubleLineConsumer {
      private final boolean edges;
      private float[] values = new float[96];
      private int count;
      private float expand;
      private double midX;
      private double midY;
      private double midZ;

      ShapeReader(boolean edges) {
         this.edges = edges;
      }

      void start(float expand, double midX, double midY, double midZ) {
         this.count = 0;
         this.expand = expand;
         this.midX = midX;
         this.midY = midY;
         this.midZ = midZ;
      }

      public void consume(double x1, double y1, double z1, double x2, double y2, double z2) {
         if (this.count + 6 > this.values.length) {
            this.values = Arrays.copyOf(this.values, this.values.length * 2);
         }

         float[] v = this.values;
         int i = this.count;
         if (this.edges) {
            v[i] = BlockOverlayRenderer.grow(x1, this.midX, this.expand);
            v[i + 1] = BlockOverlayRenderer.grow(y1, this.midY, this.expand);
            v[i + 2] = BlockOverlayRenderer.grow(z1, this.midZ, this.expand);
            v[i + 3] = BlockOverlayRenderer.grow(x2, this.midX, this.expand);
            v[i + 4] = BlockOverlayRenderer.grow(y2, this.midY, this.expand);
            v[i + 5] = BlockOverlayRenderer.grow(z2, this.midZ, this.expand);
         } else {
            v[i] = (float)x1 - this.expand;
            v[i + 1] = (float)y1 - this.expand;
            v[i + 2] = (float)z1 - this.expand;
            v[i + 3] = (float)x2 + this.expand;
            v[i + 4] = (float)y2 + this.expand;
            v[i + 5] = (float)z2 + this.expand;
         }

         this.count = i + 6;
      }

      float[] result(float[] last) {
         return Arrays.equals(this.values, 0, this.count, last, 0, last.length) ? last : Arrays.copyOf(this.values, this.count);
      }
   }
}
