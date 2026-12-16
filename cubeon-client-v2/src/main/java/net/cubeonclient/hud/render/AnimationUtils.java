package net.cubeonclient.hud.render;

import java.util.function.Function;

public final class AnimationUtils {
   private AnimationUtils() {
   }

   public static float easeInOutCubic(float t) {
      t = clamp(t);
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0 * t + 2.0, 3.0) / 2.0F;
   }

   public static float easeOutCubic(float t) {
      return 1.0F - (float)Math.pow(1.0 - clamp(t), 3.0);
   }

   public static float easeInCubic(float t) {
      t = clamp(t);
      return t * t * t;
   }

   public static float easeOutQuad(float t) {
      t = clamp(t);
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   public static float easeInQuad(float t) {
      t = clamp(t);
      return t * t;
   }

   public static float easeOutBack(float t) {
      t = clamp(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      return 1.0F + c3 * (float)Math.pow(t - 1.0F, 3.0) + c1 * (float)Math.pow(t - 1.0F, 2.0);
   }

   public static float lerp(float start, float end, float progress) {
      return start + (end - start) * clamp(progress);
   }

   public static float clamp(float t) {
      return Math.max(0.0F, Math.min(1.0F, t));
   }

   public static float smoothDelta(float current, float target, float speed, float delta) {
      float factor = 1.0F - (float)Math.pow(1.0 - clamp(speed), delta);
      return current + (target - current) * factor;
   }

   public static class Animation {
      private float startValue;
      private float value;
      private float target;
      private long startTime;
      private long duration;
      private Function<Float, Float> easing;

      public Animation(float initialValue, long durationMs) {
         this.startValue = initialValue;
         this.value = initialValue;
         this.target = initialValue;
         this.duration = durationMs;
         this.startTime = System.currentTimeMillis();
         this.easing = AnimationUtils::easeOutCubic;
      }

      public void animateTo(float target) {
         if (this.target != target) {
            this.startValue = this.getValue();
            this.target = target;
            this.startTime = System.currentTimeMillis();
         }
      }

      public void reset(float value) {
         this.startValue = value;
         this.value = value;
         this.target = value;
         this.startTime = System.currentTimeMillis();
      }

      public float getValue() {
         long elapsed = System.currentTimeMillis() - this.startTime;
         if (elapsed >= this.duration) {
            this.value = this.target;
            return this.value;
         } else {
            float progress = (float)elapsed / (float)this.duration;
            progress = this.easing.apply(progress);
            return AnimationUtils.lerp(this.startValue, this.target, progress);
         }
      }

      public float getProgress() {
         long elapsed = System.currentTimeMillis() - this.startTime;
         return AnimationUtils.clamp((float)elapsed / (float)this.duration);
      }

      public boolean isComplete() {
         return System.currentTimeMillis() - this.startTime >= this.duration;
      }

      public boolean isAnimating() {
         return !this.isComplete() && this.startValue != this.target;
      }

      public void setEasing(Function<Float, Float> easing) {
         this.easing = easing;
      }

      public void setDuration(long durationMs) {
         this.duration = durationMs;
      }

      public float getTarget() {
         return this.target;
      }

      public void toggle(float valueA, float valueB) {
         this.animateTo(this.target == valueA ? valueB : valueA);
      }
   }
}
