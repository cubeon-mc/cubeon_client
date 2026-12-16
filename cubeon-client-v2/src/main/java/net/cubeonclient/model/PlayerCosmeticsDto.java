package net.cubeonclient.model;

import java.util.List;

public record PlayerCosmeticsDto(
   List<ModelCosmeticDto> hats,
   List<ModelCosmeticDto> face,
   List<ModelCosmeticDto> arm,
   List<ModelCosmeticDto> boots,
   List<ModelCosmeticDto> back,
   List<ShieldSkinDto> shields,
   List<WingCosmeticDto> wings,
   CapeCosmeticDto cape,
   List<PetCosmeticDto> pets,
   List<AuraCosmeticDto> auras,
   List<EmoteCosmeticDto> emotes
) {
   public PlayerCosmeticsDto {
      hats = nonNull(hats);
      face = nonNull(face);
      arm = nonNull(arm);
      boots = nonNull(boots);
      shields = nonNull(shields);
      back = nonNull(back);
      wings = nonNull(wings);
      pets = nonNull(pets);
      auras = nonNull(auras);
      emotes = nonNull(emotes);
   }

   public static PlayerCosmeticsDto empty() {
      return new PlayerCosmeticsDto(null, null, null, null, null, null, null, null, null, null, null);
   }

   private static <T> List<T> nonNull(List<T> list) {
      return list == null ? List.of() : List.copyOf(list);
   }
}
