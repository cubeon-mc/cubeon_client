package net.cubeonclient.core.data;

public record ShieldSkinCosmetic(String id, String modelJson, byte[] texture, String animationJson, int flags) {
   public boolean hasModel() {
      return this.modelJson != null && !this.modelJson.isBlank();
   }

   public boolean isAnimated() {
      return this.hasModel() && this.animationJson != null && !this.animationJson.isBlank();
   }
}
