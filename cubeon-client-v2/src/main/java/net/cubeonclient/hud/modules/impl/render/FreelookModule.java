package net.cubeonclient.hud.modules.impl.render;

import com.mojang.blaze3d.platform.InputConstants;
import com.cubeon.client.hud.Freelook;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.mixin.client.FreelookHandsMixin;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public class FreelookModule extends Module {
   private static final String MODE_HOLD = "Hold";
   private static final String MODE_TOGGLE = "Toggle";
   private static final float SPEED = 10.0F;
   private static final float HURRY = 34.0F;
   private static final float INSIDE = 0.9F;
   private static final float TURN_SCALE = 0.15F;
   private static FreelookModule active;
   private final KeybindSetting key = this.register(new KeybindSetting("activation_key", "The key that swings the camera out", 226) {
      public void setValue(Integer value) {
         super.setValue(value);
         FreelookModule.this.release();
      }
   });
   private final ModeSetting mode = this.register(
      new ModeSetting("mode", "Hold the key to look around, or press it once to start and again to stop", "Hold", new String[]{"Hold", "Toggle"}) {
         public void setValue(String value) {
            super.setValue(value);
            FreelookModule.this.release();
         }
      }
   );
   private final BooleanSetting smooth = this.register(new BooleanSetting("smooth_transition", "Glide the camera out and back instead of jumping", true));
   private final Freelook.OrbitDistance orbit = new Freelook.OrbitDistance();
   private FreelookModule.Phase phase = FreelookModule.Phase.OFF;
   private float progress;
   private float yaw;
   private float pitch;
   private float from;
   private CameraType restore = CameraType.FIRST_PERSON;
   private boolean latched;
   private boolean keyDown;
   private boolean keyWasDown;
   private boolean chorded;
   private long lastFrame;
   private static final float[] ANGLES = new float[2];

   public FreelookModule() {
      super("Freelook", "Look around without turning your body. Scroll to adjust camera distance.", Category.RENDER);
      active = this;
      this.key.setDisplayName("Freelook key");
      this.mode.setDisplayName("Activation");
      this.smooth.setDisplayName("Smooth transition");
   }

   public static boolean consumeLook(Object entity, double cursorDeltaX, double cursorDeltaY) {
      FreelookModule module = active;
      if (module == null || module.phase != FreelookModule.Phase.ON) {
         return false;
      }

      if (entity != mc.player) {
         return false;
      }

      double zoom = zoomFactor();
      module.yaw = Mth.wrapDegrees(module.yaw + (float)(cursorDeltaX / zoom) * 0.15F);
      module.pitch = Mth.clamp(module.pitch + (float)(cursorDeltaY / zoom) * 0.15F, -90.0F, 90.0F);
      return true;
   }

   public static void frameUpdate() {
      if (active != null) {
         active.step();
      }
   }

   public static boolean consumeScroll(double notches) {
      FreelookModule module = active;
      if (module == null || !module.isEnabled() || !GameplayInput.eligible()
            || !Double.isFinite(notches) || notches == 0) {
         return false;
      }

      module.step();
      return module.phase == FreelookModule.Phase.ON && module.orbit.scroll(notches);
   }

   public static float[] cameraAngles(Entity entity, float tickDelta) {
      FreelookModule module = active;
      if (module != null && module.phase != FreelookModule.Phase.OFF && entity != null) {
         float t = module.progress;
         ANGLES[0] = Mth.rotLerp(t, entity.getViewYRot(tickDelta), module.yaw);
         ANGLES[1] = Mth.lerp(t, entity.getViewXRot(tickDelta), module.pitch);
         return ANGLES;
      } else {
         return null;
      }
   }

   public static float distanceFactor() {
      FreelookModule module = active;
      if (module == null || module.phase == FreelookModule.Phase.OFF) {
         return 1.0F;
      }
      return Mth.lerp(module.progress, module.from, (float)(module.orbit.value() / Freelook.DEFAULT_DISTANCE));
   }

   public static boolean hidePlayer(Entity entity) {
      FreelookModule module = active;
      if (module == null || module.phase == FreelookModule.Phase.OFF) {
         return false;
      } else {
         return entity == mc.player && distanceFactor() * Freelook.DEFAULT_DISTANCE < INSIDE;
      }
   }

   private void readKey() {
      boolean menu = mc.gui.screen() != null;
      boolean down = !menu && this.rawDown();
      boolean pressed = !menu && !this.keyWasDown && down;
      this.keyDown = down;
      this.keyWasDown = down;
      if (pressed && this.isEnabled() && this.mode.is("Toggle")) {
         this.latched = !this.latched;
      }
   }

   private void release() {
      this.latched = false;
      this.chorded = false;
   }

   private boolean rawDown() {
      int code = this.key.getKey();
      if (code != 0 && GameplayInput.eligible()) {
         boolean down = GameplayInput.isKeyDown(code);
         if (code < 0) {
            return down;
         }

         if (InputConstants.isKeyDown(60)) {
            this.chorded = down;
            return false;
         }

         if (this.chorded) {
            if (down) {
               return false;
            }

            this.chorded = false;
         }

         return down;
      } else {
         return false;
      }
   }

   private boolean wants() {
      LocalPlayer player = mc.player;
      if (!this.isEnabled() || player == null || player.isSpectator()) {
         return false;
      } else if (player.isDeadOrDying()) {
         this.latched = false;
         return false;
      } else {
         return this.mode.is("Hold") ? this.keyDown : this.latched;
      }
   }

   private void step() {
      this.readKey();
      boolean want = this.wants();
      if (this.phase == FreelookModule.Phase.OFF) {
         if (!want) {
            this.lastFrame = 0L;
            return;
         }

         this.begin();
      } else if (this.phase == FreelookModule.Phase.ON && !want) {
         this.phase = FreelookModule.Phase.LEAVING;
      } else if (this.phase == FreelookModule.Phase.LEAVING && want) {
         this.phase = FreelookModule.Phase.ON;
      }

      if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
         this.drop();
      } else {
         float target = this.phase == FreelookModule.Phase.ON ? 1.0F : 0.0F;
         if (this.smooth.getValue()) {
            float dt = this.frameSeconds();
            this.orbit.ease(dt);
            float speed = this.phase == FreelookModule.Phase.LEAVING && distanceFactor() * Freelook.DEFAULT_DISTANCE < INSIDE ? HURRY : SPEED;
            this.progress = this.progress + (target - this.progress) * (1.0F - (float)Math.exp(-dt * speed));
         } else {
            this.orbit.snap();
            this.progress = target;
         }

         if (this.phase == FreelookModule.Phase.LEAVING && this.progress < 0.004F) {
            mc.options.setCameraType(this.restore);
            if (this.restore.isFirstPerson()) {
               reequipHands();
            }

            this.drop();
         }
      }
   }

   private void begin() {
      LocalPlayer player = mc.player;
      this.yaw = player.getYRot();
      this.pitch = player.getXRot();
      this.restore = mc.options.getCameraType();
      this.from = this.restore.isFirstPerson() ? 0.0F : 1.0F;
      this.orbit.snap();
      this.progress = 0.0F;
      this.lastFrame = 0L;
      this.phase = FreelookModule.Phase.ON;
      mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
   }

   private static void reequipHands() {
      LocalPlayer player = mc.player;
      if (player != null) {
         FreelookHandsMixin hands = (FreelookHandsMixin)player.firstPersonHandsAndItems();
         hands.cubeonclient$setMainHandHeight(0.0F);
         hands.cubeonclient$setOldMainHandHeight(0.0F);
         hands.cubeonclient$setOffHandHeight(0.0F);
         hands.cubeonclient$setOldOffHandHeight(0.0F);
      }
   }

   private void drop() {
      this.phase = FreelookModule.Phase.OFF;
      this.progress = 0.0F;
      this.latched = false;
      this.lastFrame = 0L;
   }

   private float frameSeconds() {
      long now = System.nanoTime();
      if (this.lastFrame == 0L) {
         this.lastFrame = now;
         return 0.0F;
      } else {
         float dt = (float)(now - this.lastFrame) / 1.0E9F;
         this.lastFrame = now;
         return Math.min(dt, 0.05F);
      }
   }

   private static double zoomFactor() {
      ModuleManager manager = ModuleManager.getInstance();
      ZoomModule zoom = manager == null ? null : manager.getModule(ZoomModule.class);
      if (zoom == null) {
         return 1.0;
      }

      double factor = zoom.sensitivityFactor();
      return factor > 0.0 && Double.isFinite(factor) ? factor : 1.0;
   }

   private enum Phase {
      OFF,
      ON,
      LEAVING;
   }
}
