package net.cubeonclient.hud.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.layout.HudAppearance;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WaypointWorldRenderer {
   private static final int FULL_BRIGHT = 15728880;
   private static final double DRAW_LIMIT = 48.0;
   private static final double FAR_SPREAD = 4.0;
   private static final double OUTLINE_RANGE = 128.0;
   private static final float OUTLINE_WIDTH = 2.5F;
   private static final float OUTLINE_GROW = 0.002F;
   private static final double SHARE = 0.0386;
   private static final double AT = 6.0;
   private static final double GROW = 0.64;
   private static final double CLOSE = 1.0;
   private static final double MOST = 0.12;
   private static final double FADES_FROM = 1000.0;
   private static final double GONE_AT = 1500.0;
   private static final int LINE_HEIGHT = 9;
   private static final int BOX_PAD_X = 6;
   private static final int BOX_PAD_Y = 3;
   private static final int BOX_HEIGHT = 13;
   private static final float BOX_RADIUS = 5.0F;
   private static final int MOST_STEPS = 24;
   private static final int OLD_STOCK_BACKGROUND = -1073741824;
   private static final float[] CUBE = cube(0.002F);
   private static final float[] NO_NUMBERS = new float[0];
   private static final Map<String, WaypointWorldRenderer.Edges> EDGES = new HashMap<>();
   private static final BlockOverlayRenderer.ShapeReader READER = new BlockOverlayRenderer.ShapeReader(true);
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static final float[][] CORNERS = new float[25][];

   private WaypointWorldRenderer() {
   }

   public static void onCollectSubmits(LevelRenderContext context) {
      ModuleManager manager = ModuleManager.getInstance();
      if (manager != null) {
         WaypointsModule module = manager.getModule(WaypointsModule.class);
         if (module != null && module.isEnabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui != null && !mc.gui.hud.isHidden()) {
               PoseStack poseStack = context.poseStack();
               SubmitNodeCollector output = context.submitNodeCollector();
               LevelRenderState worldState = context.levelState();
               if (poseStack != null && output != null && worldState != null) {
                  List<WaypointsModule.Shown> waypoints = module.getVisibleWorldWaypoints();
                  if (!waypoints.isEmpty()) {
                     CameraRenderState camera = worldState.cameraRenderState;
                     double spread = 2.0 * Math.tan(Math.toRadians(((Integer)mc.options.fov().get()).intValue()) / 2.0);
                     float size = module.labelScale();
                     int screen = Math.max(1, mc.getWindow().getHeight());

                     for (int i = waypoints.size() - 1; i >= 0; i--) {
                        WaypointsModule.Shown shown = waypoints.get(i);
                        if (shown.outline) {
                           renderOutline(poseStack, output, camera.pos, mc, shown);
                        }

                        if (!shown.hidden) {
                           renderLabel(poseStack, output, camera, module, shown, size, spread, screen);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static float[] cube(float grow) {
      float a = -grow;
      float b = 1.0F + grow;
      float[] ends = new float[]{a, b};
      float[] out = new float[72];
      int n = 0;

      for (float y : ends) {
         for (float z : ends) {
            out[n++] = a;
            out[n++] = y;
            out[n++] = z;
            out[n++] = b;
            out[n++] = y;
            out[n++] = z;
         }
      }

      for (float x : ends) {
         for (float z : ends) {
            out[n++] = x;
            out[n++] = a;
            out[n++] = z;
            out[n++] = x;
            out[n++] = b;
            out[n++] = z;
         }
      }

      for (float x : ends) {
         for (float y : ends) {
            out[n++] = x;
            out[n++] = y;
            out[n++] = a;
            out[n++] = x;
            out[n++] = y;
            out[n++] = b;
         }
      }

      return out;
   }

   private static float[] edgesOf(Minecraft mc, WaypointsModule.Shown shown) {
      if (mc.level == null) {
         return CUBE;
      }

      VoxelShape shape;
      try {
         POS.set(shown.x, shown.y, shown.z);
         shape = mc.level.getBlockState(POS).getShape(mc.level, POS);
      } catch (RuntimeException e) {
         return CUBE;
      }

      if (shape != null && !shape.isEmpty()) {
         WaypointWorldRenderer.Edges kept = EDGES.get(shown.waypoint.id);
         if (kept != null && kept.shape() == shape) {
            return kept.numbers();
         }

         READER.start(
            0.002F, (shape.min(Axis.X) + shape.max(Axis.X)) / 2.0, (shape.min(Axis.Y) + shape.max(Axis.Y)) / 2.0, (shape.min(Axis.Z) + shape.max(Axis.Z)) / 2.0
         );
         shape.forAllEdges(READER);
         float[] numbers = READER.result(kept == null ? NO_NUMBERS : kept.numbers());
         if (numbers.length == 0) {
            return CUBE;
         }

         if (EDGES.size() > 256) {
            EDGES.clear();
         }

         EDGES.put(shown.waypoint.id, new WaypointWorldRenderer.Edges(shape, numbers));
         return numbers;
      } else {
         return CUBE;
      }
   }

   private static void renderOutline(PoseStack poseStack, SubmitNodeCollector output, Vec3 cameraPos, Minecraft mc, WaypointsModule.Shown shown) {
      double dx = shown.x + 0.5 - cameraPos.x;
      double dy = shown.y + 0.5 - cameraPos.y;
      double dz = shown.z + 0.5 - cameraPos.z;
      if (!(dx * dx + dy * dy + dz * dz > 16384.0)) {
         float[] edges = edgesOf(mc, shown);
         float originX = (float)(shown.x - cameraPos.x);
         float originY = (float)(shown.y - cameraPos.y);
         float originZ = (float)(shown.z - cameraPos.z);
         int color = shown.waypoint.color | 0xFF000000;
         output.submitCustomGeometry(
            poseStack,
            RenderTypes.lines(),
            (pose, buffer) -> {
               for (int i = 0; i < edges.length; i += 6) {
                  BlockOverlayRenderer.renderLine(
                     buffer,
                     pose,
                     originX + edges[i],
                     originY + edges[i + 1],
                     originZ + edges[i + 2],
                     originX + edges[i + 3],
                     originY + edges[i + 4],
                     originZ + edges[i + 5],
                     color,
                     2.5F
                  );
               }
            }
         );
      }
   }

   static double share(double distance) {
      double d = Math.max(distance, 0.05);
      return Math.min(0.12, 0.0386 * (6.0 / d) * Math.pow((1.0 + d) / 7.0, 0.64));
   }

   static double strength(double distance) {
      return distance <= 1000.0 ? 1.0 : Math.max(0.0, (1500.0 - distance) / 500.0);
   }

   private static int faded(int color, double strength) {
      int alpha = (int)Math.round((color >>> 24) * strength);
      return alpha << 24 | color & 16777215;
   }

   private static int boxColor(int picked) {
      return CubeOnUI.hudBoxColor(picked == -1073741824 ? -1726605802 : picked);
   }

   private static float[] corner(int steps) {
      float[] insets = CORNERS[steps];
      if (insets == null) {
         insets = new float[steps];

         for (int i = 0; i < steps; i++) {
            double up = 1.0 - (i + 0.5) / steps;
            insets[i] = (float)(1.0 - Math.sqrt(Math.max(0.0, 1.0 - up * up)));
         }

         CORNERS[steps] = insets;
      }

      return insets;
   }

   private static void renderBox(PoseStack poseStack, SubmitNodeCollector output, float left, float top, float right, float bottom, int steps, int color) {
      float[] insets = corner(steps);
      float step = 5.0F / steps;
      int from = 0;

      for (int i = 1; i <= steps; i++) {
         if (i >= steps || !((insets[from] - insets[i]) * steps < 0.5F)) {
            float inset = insets[(from + i - 1) / 2] * 5.0F;
            output.submitTextBackground(poseStack, left + inset, top + from * step, right - inset, top + i * step, color, DisplayMode.SEE_THROUGH, 15728880);
            output.submitTextBackground(
               poseStack, left + inset, bottom - i * step, right - inset, bottom - from * step, color, DisplayMode.SEE_THROUGH, 15728880
            );
            from = i;
         }
      }

      output.submitTextBackground(poseStack, left, top + steps * step, right, bottom - steps * step, color, DisplayMode.SEE_THROUGH, 15728880);
   }

   private static void renderLabel(
      PoseStack poseStack,
      SubmitNodeCollector output,
      CameraRenderState camera,
      WaypointsModule module,
      WaypointsModule.Shown shown,
      float size,
      double spread,
      int screen
   ) {
      Vec3 cameraPos = camera.pos;
      double dx = shown.x + 0.5 - cameraPos.x;
      double dy = shown.y + 1.0 - cameraPos.y;
      double dz = shown.z + 0.5 - cameraPos.z;
      double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
      double strength = strength(distance);
      if (!(strength < 0.1)) {
         double drawn = distance <= 48.0 ? distance : 48.0 + 4.0 * (1.0 - 48.0 / distance);
         double shrink = distance > 1.0E-6 ? drawn / distance : 1.0;
         double share = share(distance) * size;
         float pixel = (float)(share * spread * Math.max(drawn, 0.05) / 9.0);
         poseStack.pushPose();
         poseStack.translate(dx * shrink, dy * shrink, dz * shrink);
         poseStack.rotate(camera.orientation);
         poseStack.scale(pixel, -pixel, pixel);
         WaypointsModule.WorldLabel label = module.worldLabel(shown);
         HudAppearance appearance = module.getHudAppearance();
         float x = -label.width / 2.0F;
         float y = -12.0F;
         int background = appearance.background.getValue() ? faded(boxColor(appearance.backgroundColor()), strength) : 0;
         if (background >>> 24 >= 26) {
            int steps = (int)Math.round(5.0 * share * screen / 9.0);
            float top = y - 3.0F;
            renderBox(poseStack, output, x - 6.0F, top, x + label.width + 6.0F, top + 13.0F, Math.max(2, Math.min(24, steps)), background);
         }

         output.submitText(poseStack, x, y, label.text, appearance.shadow(), DisplayMode.SEE_THROUGH, 15728880, faded(-1073741825, strength), 0, 0);
         output.submitText(poseStack, x, y, label.text, appearance.shadow(), DisplayMode.NORMAL, 15728880, faded(-1, strength), 0, 0);
         poseStack.popPose();
      }
   }

   private record Edges(VoxelShape shape, float[] numbers) {
   }
}
