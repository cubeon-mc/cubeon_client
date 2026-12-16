package net.cubeonclient.hud.utils;

import net.cubeonclient.hud.layout.MovementSpeed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class PlayerUtils {
   private static final Minecraft mc = Minecraft.getInstance();
   private static int speedTick = -1;
   private static double speed;

   public static LocalPlayer getPlayer() {
      return mc.player;
   }

   public static boolean isInGame() {
      return mc.player != null && mc.level != null;
   }

   public static Vec3 getPosition() {
      return mc.player == null ? Vec3.ZERO : mc.player.position();
   }

   public static double getX() {
      return mc.player == null ? 0.0 : mc.player.getX();
   }

   public static double getY() {
      return mc.player == null ? 0.0 : mc.player.getY();
   }

   public static double getZ() {
      return mc.player == null ? 0.0 : mc.player.getZ();
   }

   public static float getYaw() {
      return mc.player == null ? 0.0F : mc.player.getYRot();
   }

   public static float getPitch() {
      return mc.player == null ? 0.0F : mc.player.getXRot();
   }

   public static String getFacingDirection() {
      if (mc.player == null) {
         return "N/A";
      } else {
         float yaw = mc.player.getYRot();
         yaw = (yaw % 360.0F + 360.0F) % 360.0F;
         if (yaw >= 315.0F || yaw < 45.0F) {
            return "South";
         } else if (yaw >= 45.0F && yaw < 135.0F) {
            return "West";
         } else if (yaw >= 135.0F && yaw < 225.0F) {
            return "North";
         } else {
            return yaw >= 225.0F && yaw < 315.0F ? "East" : "N/A";
         }
      }
   }

   public static double getSpeed() {
      LocalPlayer player = mc.player;
      if (player == null) {
         speedTick = -1;
         return 0.0;
      }

      if (player.tickCount != speedTick) {
         speedTick = player.tickCount;
         Entity moved = player.getRootVehicle();
         Vec3 before = moved.oldPosition();
         double dx = moved.getX() - before.x;
         double dy = moved.getY() - before.y;
         double dz = moved.getZ() - before.z;
         speed = MovementSpeed.perSecond(dx, dy, dz);
      }

      return speed;
   }

   public static double distanceTo(Entity entity) {
      return mc.player != null && entity != null ? mc.player.distanceTo(entity) : 0.0;
   }
}
