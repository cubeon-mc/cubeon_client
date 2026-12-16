package net.cubeonclient.core.data;

public enum PetAnimationState {
   IDLE("idle"),
   RUN("run"),
   FLY("fly"),
   SWIM("swim");

   private final String clipName;

   PetAnimationState(String clipName) {
      this.clipName = clipName;
   }

   public String clipName() {
      return this.clipName;
   }
}
