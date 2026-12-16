package net.cubeonclient.core.data;

public record CatalogEntry(
   String id,
   String displayName,
   String category,
   boolean defaultOwned,
   Attach attach,
   int flags,
   String model,
   String texture,
   String textureSource,
   String animation,
   String anim,
   String behaviour,
   Double scale,
   String style,
   Double height,
   Double spinSpeed,
   Double offsetX,
   Double offsetY,
   Double offsetZ,
   Integer mspf,
   String keybind
) {
   public String label() {
      return this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.id;
   }
}
