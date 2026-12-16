package net.cubeonclient.hud.modules.settings;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
   private final String name;
   private String displayName;
   private final String description;
   protected T value;
   private final T defaultValue;
   private BooleanSupplier visibility = () -> true;

   public Setting(String name, String description, T defaultValue) {
      this.name = name;
      this.description = description;
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public String getName() {
      return this.name;
   }

   public String getDisplayName() {
      return this.displayName == null ? this.name : this.displayName;
   }

   public void setDisplayName(String displayName) {
      this.displayName = displayName;
   }

   public String getDescription() {
      return this.description;
   }

   public T getValue() {
      return this.value;
   }

   public void setValue(T value) {
      this.value = value;
   }

   public void reset() {
      this.setValue(this.defaultValue);
   }

   public boolean isVisible() {
      return this.visibility.getAsBoolean();
   }

   public void visibleWhen(BooleanSupplier condition) {
      this.visibility = condition;
   }
}
