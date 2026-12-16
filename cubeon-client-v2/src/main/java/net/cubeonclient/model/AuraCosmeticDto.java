package net.cubeonclient.model;

public record AuraCosmeticDto(
   String id,
   String model,
   String texture,
   String animation,
   String style,
   Double height,
   Double spinSpeed,
   double offsetX,
   double offsetY,
   double offsetZ,
   int flags
) {
}
