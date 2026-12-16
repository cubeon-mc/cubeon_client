package net.cubeonclient.core.data;

public record PetCosmetic(
   String id,
   String modelJson,
   byte[] texture,
   String textureSource,
   String animationJson,
   String behaviour,
   float scale,
   float offsetX,
   float offsetY,
   float offsetZ,
   int flags
) {
   public boolean usesPlayerSkin() {
      return "player_skin".equalsIgnoreCase(this.textureSource);
   }
}
