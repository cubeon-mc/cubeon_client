package net.cubeonclient.core.data;

public record AuraCosmetic(
   String id,
   String modelJson,
   byte[] texture,
   String animationJson,
   String style,
   float height,
   float spinSpeed,
   float offsetX,
   float offsetY,
   float offsetZ,
   int flags
) {
   public boolean hasModel() {
      return this.modelJson != null && !this.modelJson.isBlank();
   }
}
