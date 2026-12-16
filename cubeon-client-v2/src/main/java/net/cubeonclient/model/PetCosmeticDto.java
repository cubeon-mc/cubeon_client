package net.cubeonclient.model;

public record PetCosmeticDto(
   String id,
   String model,
   String texture,
   String textureSource,
   String animation,
   String behaviour,
   Double scale,
   double offsetX,
   double offsetY,
   double offsetZ,
   int flags
) {
}
