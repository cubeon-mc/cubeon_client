package net.cubeonclient.hud.input;

public final class ZoomFov {
   private double factor = 1.0;
   private long lastFrame;
   private double target = 1.0;
   private double start = 1.0;
   private long started;
   private double duration;
   private double logFactor;
   private double fromLog;
   private double toLog;
   private long easeStart;
   private double easeMillis;
   private boolean easing;
   private boolean easedActive;
   private long easedFrame;
   private double glideRate;
   private static final double MIN_EASE_MILLIS = 60.0;
   private static final double GLIDE_SPAN = 2.6;

   public double apply(double fov, boolean active, double level, boolean smooth, long now) {
      return this.apply(fov, active, level, smooth, 200.0, 200.0, now);
   }

   public double apply(double fov, boolean active, double level, boolean smooth, double inMillis, double outMillis, long now) {
      double next = active ? 1.0 / Math.max(1.0, level) : 1.0;
      if (next != this.target) {
         this.start = this.factor;
         this.target = next;
         this.started = this.lastFrame == 0L ? now - 16666667L : now;
         this.duration = next < this.factor ? inMillis : outMillis;
      }

      this.lastFrame = now;
      if (smooth && !(this.duration <= 0.0)) {
         double t = Math.max(0.0, Math.min(1.0, (now - this.started) / (this.duration * 1000000.0)));
         this.factor = this.start + (this.target - this.start) * t * t * (3.0 - 2.0 * t);
      } else {
         this.factor = this.target;
      }

      return fov * this.factor;
   }

   public double applyEased(double fov, boolean active, double level, boolean smooth, double inMillis, double outMillis, long now) {
      double full = Math.log(Math.max(1.0, level));
      double goal = active ? -full : 0.0;
      double seconds = this.easedFrame == 0L ? 0.0 : Math.max(0.0, Math.min(0.1, (now - this.easedFrame) / 1.0E9));
      this.easedFrame = now;
      if (!smooth) {
         this.logFactor = goal;
         this.easing = false;
      } else if (active != this.easedActive) {
         double base = active ? inMillis : outMillis;
         this.easing = false;
         if (active) {
            this.glideRate = base <= 0.0 ? 0.0 : 2600.0 / base;
         } else if (base <= 0.0) {
            this.logFactor = goal;
         } else {
            double share = full <= 1.0E-9 ? 1.0 : Math.min(1.0, Math.abs(goal - this.logFactor) / full);
            this.fromLog = this.logFactor;
            this.toLog = goal;
            this.easeStart = now;
            this.easeMillis = Math.max(60.0, base * share);
            this.easing = true;
         }
      }

      this.easedActive = active;
      if (smooth && this.easing) {
         double t = Math.max(0.0, Math.min(1.0, (now - this.easeStart) / (this.easeMillis * 1000000.0)));
         double rest = 1.0 - t;
         this.logFactor = this.fromLog + (this.toLog - this.fromLog) * (1.0 - rest * rest * rest);
         if (t >= 1.0) {
            this.easing = false;
         }
      } else if (smooth && active && this.logFactor != goal) {
         double shown = Math.exp(this.logFactor);
         double wanted = Math.exp(goal);
         shown += (wanted - shown) * (this.glideRate <= 0.0 ? 1.0 : 1.0 - Math.exp(-seconds * this.glideRate));
         this.logFactor = Math.abs(wanted - shown) < 1.0E-4 * wanted ? goal : Math.log(shown);
      }

      this.factor = Math.exp(this.logFactor);
      return fov * this.factor;
   }

   public double factor() {
      return this.factor;
   }

   public double sensitivityFactor(boolean reduce) {
      return reduce ? this.factor : 1.0;
   }

   public void reset() {
      this.factor = 1.0;
      this.target = 1.0;
      this.start = 1.0;
      this.lastFrame = 0L;
      this.logFactor = 0.0;
      this.easing = false;
      this.easedActive = false;
      this.easedFrame = 0L;
   }
}
