package net.cubeonclient.hud.modules.impl.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HitboxModule extends Module {
   private final ColorSetting boxColor = this.register(new ColorSetting("box_color", "Hitbox color", 255, 255, 255, 255));
   private final ColorSetting eyeHeightColor = this.register(new ColorSetting("eye_height_color", "Eye height indicator color", 255, 0, 0, 255));
   private final ColorSetting lookDirColor = this.register(new ColorSetting("look_dir_color", "Look direction line color", 0, 0, 255, 255));
   private final BooleanSetting showEyeHeight = this.register(new BooleanSetting("show_eye_height", "Show eye height indicator", true));
   private final BooleanSetting showLookVector = this.register(new BooleanSetting("show_look_vector", "Show look direction line", false));
   private static HitboxModule instance;
   private boolean lastReduced;

   public HitboxModule() {
      super("Hitbox", "Shows entity hitboxes in your own colors", Category.RENDER);
      instance = this;
      this.eyeHeightColor.visibleWhen(this.showEyeHeight::getValue);
      this.lookDirColor.visibleWhen(this.showLookVector::getValue);
   }

   public static boolean showsHitboxes() {
      HitboxModule module = instance;
      return module != null && module.isEnabled() && mc.options != null && !mc.showOnlyReducedInfo();
   }

   private static void refreshGameList() {
      if (mc != null && mc.debugEntries != null) {
         mc.debugEntries.rebuildCurrentList();
      }
   }

   @Override
   protected void onEnable() {
      refreshGameList();
   }

   @Override
   protected void onDisable() {
      refreshGameList();
   }

   @Override
   public void onTick() {
      boolean reduced = mc.showOnlyReducedInfo();
      if (reduced != this.lastReduced) {
         this.lastReduced = reduced;
         refreshGameList();
      }
   }

   public void renderCustomHitbox(PoseStack poseStack, VertexConsumer vertices, Entity entity, float tickDelta) {
      AABB box = entity.getBoundingBox().move(-entity.getX(), -entity.getY(), -entity.getZ());
      float r = this.boxColor.getRed() / 255.0F;
      float g = this.boxColor.getGreen() / 255.0F;
      float b = this.boxColor.getBlue() / 255.0F;
      float a = this.boxColor.getAlpha() / 255.0F;
      Matrix4f matrix = poseStack.last().pose();
      this.drawBoxOutline(vertices, matrix, box, r, g, b, a);
      if (this.showEyeHeight.getValue()) {
         float eyeR = this.eyeHeightColor.getRed() / 255.0F;
         float eyeG = this.eyeHeightColor.getGreen() / 255.0F;
         float eyeB = this.eyeHeightColor.getBlue() / 255.0F;
         float eyeA = this.eyeHeightColor.getAlpha() / 255.0F;
         double eyeHeight = entity.getEyeHeight();
         float minX = (float)box.minX;
         float maxX = (float)box.maxX;
         float minZ = (float)box.minZ;
         float maxZ = (float)box.maxZ;
         this.drawLine(vertices, matrix, minX, (float)eyeHeight, minZ, maxX, (float)eyeHeight, minZ, eyeR, eyeG, eyeB, eyeA);
         this.drawLine(vertices, matrix, minX, (float)eyeHeight, maxZ, maxX, (float)eyeHeight, maxZ, eyeR, eyeG, eyeB, eyeA);
         this.drawLine(vertices, matrix, minX, (float)eyeHeight, minZ, minX, (float)eyeHeight, maxZ, eyeR, eyeG, eyeB, eyeA);
         this.drawLine(vertices, matrix, maxX, (float)eyeHeight, minZ, maxX, (float)eyeHeight, maxZ, eyeR, eyeG, eyeB, eyeA);
      }

      if (this.showLookVector.getValue()) {
         float lookR = this.lookDirColor.getRed() / 255.0F;
         float lookG = this.lookDirColor.getGreen() / 255.0F;
         float lookB = this.lookDirColor.getBlue() / 255.0F;
         float lookA = this.lookDirColor.getAlpha() / 255.0F;
         double eyeHeight = entity.getEyeHeight();
         Vec3 look = entity.getViewVector(tickDelta);
         this.drawLine(
            vertices,
            matrix,
            0.0F,
            (float)eyeHeight,
            0.0F,
            (float)(look.x * 2.0),
            (float)(eyeHeight + look.y * 2.0),
            (float)(look.z * 2.0),
            lookR,
            lookG,
            lookB,
            lookA
         );
      }
   }

   private void drawBoxOutline(VertexConsumer vertices, Matrix4f matrix, AABB box, float r, float g, float b, float a) {
      float minX = (float)box.minX;
      float minY = (float)box.minY;
      float minZ = (float)box.minZ;
      float maxX = (float)box.maxX;
      float maxY = (float)box.maxY;
      float maxZ = (float)box.maxZ;
      this.drawLine(vertices, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, minY, minZ, minX, minY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, minY, maxZ, maxX, minY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, maxY, minZ, minX, maxY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, maxY, maxZ, maxX, maxY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
      this.drawLine(vertices, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
      this.drawLine(vertices, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
      this.drawLine(vertices, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
   }

   private void drawLine(
      VertexConsumer vertices, Matrix4f matrix, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a
   ) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len > 0.0F) {
         dx /= len;
         dy /= len;
         dz /= len;
      }

      vertices.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a).setNormal(dx, dy, dz).setLineWidth(1.0F);
      vertices.addVertex(matrix, x2, y2, z2).setColor(r, g, b, a).setNormal(dx, dy, dz).setLineWidth(1.0F);
   }

   public int getBoxColorARGB() {
      return this.boxColor.getAlpha() << 24 | this.boxColor.getRed() << 16 | this.boxColor.getGreen() << 8 | this.boxColor.getBlue();
   }

   public int getEyeHeightColorARGB() {
      return this.eyeHeightColor.getAlpha() << 24 | this.eyeHeightColor.getRed() << 16 | this.eyeHeightColor.getGreen() << 8 | this.eyeHeightColor.getBlue();
   }

   public int getLookDirColorARGB() {
      return this.lookDirColor.getAlpha() << 24 | this.lookDirColor.getRed() << 16 | this.lookDirColor.getGreen() << 8 | this.lookDirColor.getBlue();
   }

   public boolean shouldShowEyeHeight() {
      return this.showEyeHeight.getValue();
   }

   public boolean shouldShowLookVector() {
      return this.showLookVector.getValue();
   }

   public float getBoxColorR() {
      return this.boxColor.getRed() / 255.0F;
   }

   public float getBoxColorG() {
      return this.boxColor.getGreen() / 255.0F;
   }

   public float getBoxColorB() {
      return this.boxColor.getBlue() / 255.0F;
   }
}
