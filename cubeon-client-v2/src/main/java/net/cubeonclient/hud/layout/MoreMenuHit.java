package net.cubeonclient.hud.layout;

public final class MoreMenuHit {
   private MoreMenuHit() {
   }

   public static boolean owns(String id) {
      return "more".equals(id) || "morepanel".equals(id) || "background".equals(id) || "useminecraftui".equals(id) || "diamond".equals(id);
   }
}
