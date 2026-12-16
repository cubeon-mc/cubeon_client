package net.cubeonclient.core.data;

import java.util.List;
import java.util.function.Consumer;

public record PlayerCosmetics(
   List<ModelCosmetic> hats,
   List<ModelCosmetic> face,
   List<ModelCosmetic> arm,
   List<ModelCosmetic> boots,
   List<ModelCosmetic> back,
   List<ShieldSkinCosmetic> shields,
   List<WingCosmetic> wings,
   CapeCosmetic cape,
   List<PetCosmetic> pets,
   List<AuraCosmetic> auras,
   List<EmoteCosmetic> emotes,
   List<String> missing
) {
   public PlayerCosmetics {
      hats = first(hats);
      face = first(face);
      arm = first(arm);
      boots = first(boots);
      back = first(back);
      shields = first(shields);
      wings = first(wings);
      pets = first(pets);
      auras = first(auras);
      emotes = first(emotes);
      missing = missing == null ? List.of() : List.copyOf(missing);
   }

   public PlayerCosmetics(
      List<ModelCosmetic> hats,
      List<ModelCosmetic> face,
      List<ModelCosmetic> arm,
      List<ModelCosmetic> boots,
      List<ModelCosmetic> back,
      List<ShieldSkinCosmetic> shields,
      List<WingCosmetic> wings,
      CapeCosmetic cape,
      List<PetCosmetic> pets,
      List<AuraCosmetic> auras,
      List<EmoteCosmetic> emotes
   ) {
      this(hats, face, arm, boots, back, shields, wings, cape, pets, auras, emotes, List.of());
   }

   private static <T> List<T> first(List<T> items) {
      return items.isEmpty() ? List.of() : List.of(items.getFirst());
   }

   public static PlayerCosmetics emptyInstance() {
      return new PlayerCosmetics(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), null, List.of(), List.of(), List.of());
   }

   public void forEachTexture(Consumer<byte[]> use) {
      modelTextures(use, this.hats);
      modelTextures(use, this.face);
      modelTextures(use, this.arm);
      modelTextures(use, this.boots);
      modelTextures(use, this.back);

      for (ShieldSkinCosmetic item : this.shields) {
         give(use, item.texture());
      }

      for (WingCosmetic item : this.wings) {
         give(use, item.texture());
      }

      if (this.cape != null) {
         give(use, this.cape.texture());
      }

      for (PetCosmetic item : this.pets) {
         give(use, item.texture());
      }

      for (AuraCosmetic item : this.auras) {
         give(use, item.texture());
      }
   }

   private static void modelTextures(Consumer<byte[]> use, List<ModelCosmetic> slot) {
      for (ModelCosmetic item : slot) {
         give(use, item.texture());
      }
   }

   private static void give(Consumer<byte[]> use, byte[] texture) {
      if (texture != null) {
         use.accept(texture);
      }
   }

   public boolean isEmpty() {
      return this.hats.isEmpty()
         && this.face.isEmpty()
         && this.arm.isEmpty()
         && this.boots.isEmpty()
         && this.back.isEmpty()
         && this.shields.isEmpty()
         && this.wings.isEmpty()
         && this.cape == null
         && this.pets.isEmpty()
         && this.auras.isEmpty()
         && this.emotes.isEmpty();
   }
}
