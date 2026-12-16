package net.cubeonclient.hud.modules.settings;

public class BooleanSetting extends Setting<Boolean> {
   public BooleanSetting(String name, String description, boolean defaultValue) {
      super(name, description, defaultValue);
   }

   public boolean isEnabled() {
      return this.getValue();
   }

   public void toggle() {
      this.setValue(!this.getValue());
   }
}
