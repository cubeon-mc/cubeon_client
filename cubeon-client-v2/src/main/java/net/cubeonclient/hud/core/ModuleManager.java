package net.cubeonclient.hud.core;

import com.cubeon.client.ui.ClientUi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.FxPrefs;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.input.OwnNametagMigration;
import net.cubeonclient.hud.layout.HudPosition;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.hud.ArmorHUD;
import net.cubeonclient.hud.modules.impl.hud.ArrayListModule;
import net.cubeonclient.hud.modules.impl.hud.CPSCounter;
import net.cubeonclient.hud.modules.impl.hud.ChatModule;
import net.cubeonclient.hud.modules.impl.hud.ClockHUD;
import net.cubeonclient.hud.modules.impl.hud.ComboCounter;
import net.cubeonclient.hud.modules.impl.hud.CoordinatesModule;
import net.cubeonclient.hud.modules.impl.hud.DayCounter;
import net.cubeonclient.hud.modules.impl.hud.DirectionHUD;
import net.cubeonclient.hud.modules.impl.hud.FPSModule;
import net.cubeonclient.hud.modules.impl.hud.Keystrokes;
import net.cubeonclient.hud.modules.impl.hud.MemoryHUD;
import net.cubeonclient.hud.modules.impl.hud.PackDisplay;
import net.cubeonclient.hud.modules.impl.hud.PingDisplay;
import net.cubeonclient.hud.modules.impl.hud.PotionHUD;
import net.cubeonclient.hud.modules.impl.hud.SaturationHUD;
import net.cubeonclient.hud.modules.impl.hud.ServerInfoHUD;
import net.cubeonclient.hud.modules.impl.hud.ServerTPS;
import net.cubeonclient.hud.modules.impl.hud.SpeedHUD;
import net.cubeonclient.hud.modules.impl.movement.SprintModule;
import net.cubeonclient.hud.modules.impl.player.CosmeticsModule;
import net.cubeonclient.hud.modules.impl.player.ToggleSneak;
import net.cubeonclient.hud.modules.impl.render.BlockOverlayModule;
import net.cubeonclient.hud.modules.impl.render.ColourSaturationModule;
import net.cubeonclient.hud.modules.impl.render.Crosshair;
import net.cubeonclient.hud.modules.impl.render.DamageIndicator;
import net.cubeonclient.hud.modules.impl.render.CubeOnSkinsModule;
import net.cubeonclient.hud.modules.impl.render.FreelookModule;
import net.cubeonclient.hud.modules.impl.render.FullbrightModule;
import net.cubeonclient.hud.modules.impl.render.HitboxModule;
import net.cubeonclient.hud.modules.impl.render.LowFireModule;
import net.cubeonclient.hud.modules.impl.render.MotionBlurModule;
import net.cubeonclient.hud.modules.impl.render.NametagIconModule;
import net.cubeonclient.hud.modules.impl.render.NoBossBar;
import net.cubeonclient.hud.modules.impl.render.NoHurtCam;
import net.cubeonclient.hud.modules.impl.render.Particles;
import net.cubeonclient.hud.modules.impl.render.PingOverlay;
import net.cubeonclient.hud.modules.impl.render.ScoreboardMod;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.cubeonclient.hud.modules.impl.render.TimeChanger;
import net.cubeonclient.hud.modules.impl.render.TntTimerModule;
import net.cubeonclient.hud.modules.impl.render.WaypointsModule;
import net.cubeonclient.hud.modules.impl.utility.AutoGG;
import net.cubeonclient.hud.modules.impl.utility.AutoText;
import net.cubeonclient.hud.modules.impl.utility.Notifications;
import net.cubeonclient.hud.modules.impl.utility.ShulkerPreviewModule;
import net.cubeonclient.hud.modules.impl.utility.ToolWarning;
import net.cubeonclient.hud.modules.impl.utility.ZoomModule;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.cubeonclient.hud.modules.settings.TextSetting;
import net.cubeonclient.hud.render.ModuleErrors;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleManager {
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   private static ModuleManager instance;
   private final List<Module> modules = new ArrayList<>();
   private final Map<String, Module> modulesByName = new HashMap<>();
   private final Map<Category, List<Module>> modulesByCategory = new HashMap<>();
   private final Map<String, ModuleManager.ModuleSnapshot> defaultSnapshots = new HashMap<>();
   private static final String INPUT_CODES = "sdl";
   private static final String FORMAT_ENTRY = "_format";
   private final Map<Class<?>, Module> modulesByClass = new HashMap<>();
   private final Path configPath;
   private final Gson gson;
   private volatile boolean saveRequested;
   private volatile boolean preferencesSaveRequested;
   private volatile boolean optionsSaveRequested;
   private long lastSaveNanos;
   private volatile boolean configFileGood = true;
   private final ExecutorService configWriter = Executors.newSingleThreadExecutor(this::newConfigWriterThread);
   private volatile Thread configWriterThread;
   private volatile CompletableFuture<Void> lastConfigWrite;
   private volatile boolean configBackupRefreshed;
   private volatile boolean gameStopping;
   private boolean configLoadedOnce;
   private static final long SAVE_INTERVAL_NANOS = 1000000000L;
   private final Set<Module> presetModules = new LinkedHashSet<>();
   private final Map<Module, Set<String>> presetSettings = new LinkedHashMap<>();
   private boolean presetReachKnown;
   private boolean learningPresets;
   private boolean presetsBroughtUp;
   private static final List<ModuleManager.HudPreset> HUD_PRESETS = List.of(
      new ModuleManager.HudPreset("pvp", "PvP Focus", "Combat stats, plus Auto Sprint, crosshair and Damage Indicator."),
      new ModuleManager.HudPreset("stream", "Stream Clean", "Clean streaming layout. Chat times and notifications on."),
      new ModuleManager.HudPreset("survival", "Survival Scout", "Navigation and survival stats."),
      new ModuleManager.HudPreset("performance", "Performance", "FPS, memory, ping. Fewer particles, no rain, no boss bar, Full Bright."),
      new ModuleManager.HudPreset("builder", "Builder Utility", "Building tools, block info, Toggle Sneak and a square crosshair."),
      new ModuleManager.HudPreset("minimal", "Minimal Vanilla", "Only the essentials.")
   );

   public ModuleManager() {
      instance = this;
      this.configPath = FabricLoader.getInstance().getConfigDir().resolve("cubeon-client").resolve("modules.json");
      Path preferences = this.configPath.resolveSibling("client.properties");
      setAsideIfUnreadable(preferences);
      ClientPreferences.initialize(preferences);
      this.gson = new GsonBuilder().setPrettyPrinting().create();

      for (Category category : Category.values()) {
         this.modulesByCategory.put(category, new ArrayList<>());
      }

      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> this.flushRequestedSave(false));
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> this.flushSaveAndWait());
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> client.execute(() -> this.flushRequestedSave(true)));
      LOGGER.info("[ModuleManager] Initialized");
   }

   private static void setAsideIfUnreadable(Path file) {
      if (Files.exists(file)) {
         try (InputStream in = Files.newInputStream(file)) {
            new Properties().load(in);
         } catch (IOException | RuntimeException var7) {
            Exception e = var7;
            Path broken = file.resolveSibling(file.getFileName() + ".broken-" + System.currentTimeMillis());

            try {
               Files.move(file, broken);
               LOGGER.error("[ModuleManager] Could not read {} ({}); kept as {}", new Object[]{file.getFileName(), e.toString(), broken.getFileName()});
            } catch (IOException | RuntimeException moveError) {
               LOGGER.error(
                  "[ModuleManager] Could not read {} ({}) or move it aside: {}", new Object[]{file.getFileName(), var7.toString(), moveError.toString()}
               );
            }
         }
      }
   }

   public static ModuleManager getInstance() {
      return instance;
   }

   public void register(Module module) {
      this.modules.add(module);
      this.modulesByName.put(module.getName().toLowerCase(Locale.ROOT), module);
      this.modulesByClass.put(module.getClass(), module);
      this.modulesByCategory.get(module.getCategory()).add(module);
      LOGGER.debug("[ModuleManager] Registered: {}", module.getName());
   }

   public void registerModules() {
      LOGGER.info("[ModuleManager] Registering modules...");
      this.register(new FPSModule());
      this.register(new CoordinatesModule());
      this.register(new DirectionHUD());
      this.register(new Module("Biome", "Biome", "Show the current biome", Category.HUD) {});
      this.register(new ClockHUD());
      this.register(new MemoryHUD());
      this.register(new PackDisplay());
      this.register(new ServerInfoHUD());
      this.register(new PingDisplay());
      this.register(new ServerTPS());
      this.register(new DayCounter());
      this.register(new SpeedHUD());
      this.register(new SaturationHUD());
      this.register(new ArmorHUD());
      this.register(new PotionHUD());
      this.register(new Keystrokes());
      this.register(new CPSCounter());
      this.register(new ArrayListModule());
      this.register(new ComboCounter());
      this.register(new ChatModule());
      this.register(new FullbrightModule());
      this.register(new BlockOverlayModule());
      this.register(new HitboxModule());
      this.register(new NoHurtCam());
      this.register(new NoBossBar());
      this.register(new TimeChanger());
      this.register(new Crosshair());
      this.register(new ScoreboardMod());
      this.register(new DamageIndicator());
      this.register(new Particles());
      this.register(new MotionBlurModule());
      this.register(new ColourSaturationModule());
      this.register(new LowFireModule());
      this.register(new ShieldModule());
      this.register(new SmallItemsModule());
      this.register(new NametagIconModule());
      this.register(new CubeOnSkinsModule());
      this.register(new PingOverlay());
      this.register(new WaypointsModule());
      this.register(new FreelookModule());
      this.register(new TntTimerModule());
      this.register(new SprintModule());
      this.register(new CosmeticsModule());
      this.register(new ToggleSneak());
      this.register(new ZoomModule());
      this.register(new AutoGG());
      this.register(new AutoText());
      this.register(new Notifications());
      this.register(new ToolWarning());
      this.register(new ShulkerPreviewModule());
      this.modules.forEach(HudPosition::resetHudPosition);
      this.captureDefaults();
      this.getModule(ZoomModule.class).importLegacyOptions();
      LOGGER.info("[ModuleManager] {} modules registered", this.modules.size());
      this.loadConfig();
   }

   public void onTick() {
      if (!this.presetsBroughtUp) {
         this.presetsBroughtUp = true;

         try {
            FxPrefs.afterStartUp(this);
         } catch (Exception e) {
            LOGGER.warn("[ModuleManager] Could not bring the active preset up to this version: {}", e.toString());
         }
      }

      for (Module module : this.modules) {
         if (module.isEnabled()) {
            try {
               module.onTick();
            } catch (Exception e) {
               ModuleErrors.report(LOGGER, module.getName(), "tick", e);
            }
         }
      }
   }

   public Module getModule(String name) {
      return this.modulesByName.get(name.toLowerCase(Locale.ROOT));
   }

   public <T extends Module> T getModule(Class<T> clazz) {
      Module exact = this.modulesByClass.get(clazz);
      if (exact != null) {
         return (T)exact;
      }

      for (Module module : this.modules) {
         if (clazz.isInstance(module)) {
            return (T)module;
         }
      }

      return null;
   }

   public List<Module> getModulesByCategory(Category category) {
      return this.modulesByCategory.getOrDefault(category, Collections.emptyList());
   }

   public List<Module> getEnabledModules() {
      return this.modules.stream().filter(Module::isEnabled).collect(Collectors.toList());
   }

   public List<Module> getModules() {
      return this.modules;
   }

   public boolean isOnByDefault(Module module) {
      ModuleManager.ModuleSnapshot snapshot = module == null ? null : this.defaultSnapshots.get(module.getName());
      return snapshot != null && snapshot.enabled;
   }

   public void toggleModule(Module module) {
      if (module != null) {
         if (module.isEnabled()) {
            module.setEnabled(false);
            this.notifyModuleToggle(module, false);
            this.requestSave();
         } else {
            module.setEnabled(true);
            this.notifyModuleToggle(module, true);
            this.requestSave();
         }
      }
   }

   public void requestSave() {
      this.saveRequested = true;
      FxPrefs.setupChanged();
   }

   public void requestWrite() {
      this.saveRequested = true;
   }

   public void requestPreferencesSave(boolean options) {
      this.preferencesSaveRequested = true;
      if (options) {
         this.optionsSaveRequested = true;
      }
   }

   public void flushSave() {
      this.flushRequestedSave(true);
   }

   private void flushRequestedSave(boolean now) {
      if (this.saveRequested || this.preferencesSaveRequested || this.optionsSaveRequested) {
         if (now || System.nanoTime() - this.lastSaveNanos >= 1000000000L) {
            if (this.preferencesSaveRequested) {
               this.preferencesSaveRequested = false;
               this.lastSaveNanos = System.nanoTime();
               ClientPreferences.save();
            }

            if (this.optionsSaveRequested) {
               this.optionsSaveRequested = false;
               this.lastSaveNanos = System.nanoTime();

               try {
                  Minecraft.getInstance().options.save();
               } catch (RuntimeException e) {
                  LOGGER.error("[ModuleManager] Failed to save the game options: {}", e.toString());
               }
            }

            if (this.saveRequested) {
               this.saveConfig(false);
            }
         }
      }
   }

   private void flushSaveAndWait() {
      this.gameStopping = true;

      try {
         this.flushRequestedSave(true);
      } finally {
         this.awaitConfigWrites();
      }
   }

   private void notifyModuleToggle(Module module, boolean enabled) {
      Notifications notifications = this.getModule(Notifications.class);
      if (notifications != null) {
         notifications.onModuleToggle(module.getDisplayName(), enabled);
      }
   }

   public void ensureSmartHudPlacement(Module module) {
      if (module != null && module.isHudVisible()) {
         module.setHudScale(Math.max(2.0F, module.getHudScale()));
         int screenWidth = Math.max(1, DisplaySpace.width());
         int screenHeight = Math.max(1, DisplaySpace.height());
         int width = Math.max(24, Math.round(module.getHudWidth() * module.getHudScale()));
         int height = Math.max(18, Math.round(module.getHudHeight() * module.getHudScale()));
         int margin = Math.max(24, Math.min(screenWidth, screenHeight) / 32);
         int contentTop = Math.max(84, margin * 3);
         int maxX = Math.max(margin, screenWidth - margin - width);
         int maxY = Math.max(contentTop, screenHeight - margin - height);
         List<ModuleManager.HudRect> occupied = new ArrayList<>();

         for (Module other : this.modules) {
            if (other != module && other.isEnabled() && other.isHudVisible()) {
               occupied.add(ModuleManager.HudRect.of(other).inflate(12));
            }
         }

         ModuleManager.HudRect current = new ModuleManager.HudRect(module.getHudX(), module.getHudY(), width, height);
         boolean safelyOnScreen = current.x >= margin
            && current.y >= contentTop
            && current.right() <= screenWidth - margin
            && current.bottom() <= screenHeight - margin;
         if (!safelyOnScreen || !occupied.stream().noneMatch(current::intersects)) {
            int scanStep = 16;
            ModuleManager.HudRect best = null;
            long bestOverlap = Long.MAX_VALUE;

            for (int y = contentTop; y <= maxY; y += scanStep) {
               for (int x = margin; x <= maxX; x += scanStep) {
                  ModuleManager.HudRect candidate = new ModuleManager.HudRect(x, y, width, height);
                  long overlap = occupied.stream().mapToLong(candidate::overlapArea).sum();
                  if (overlap == 0L) {
                     module.setHudPosition(x, y);
                     return;
                  }

                  if (overlap < bestOverlap) {
                     bestOverlap = overlap;
                     best = candidate;
                  }
               }
            }

            if (best != null) {
               module.setHudPosition(best.x, best.y);
            } else {
               module.setHudPosition(Math.min(margin, maxX), Math.min(contentTop, maxY));
            }
         }
      }
   }

   public List<ModuleManager.HudPreset> getHudPresets() {
      return HUD_PRESETS;
   }

   public Path getConfigPath() {
      return this.configPath;
   }

   public void resetToDefaults() {
      KeybindManager.resetModuleKeys();

      for (Module module : this.modules) {
         ModuleManager.ModuleSnapshot snapshot = this.defaultSnapshots.get(module.getName());
         if (snapshot != null) {
            this.applySnapshot(module, snapshot);
         }
      }

      this.saveConfig();
   }

   public void resetAllRemoved() {
      for (Module module : this.modules) {
         module.setEnabled(false);
      }

      this.saveConfig();
   }

   public void applyHudPreset(String presetId) {
      boolean known = false;

      for (ModuleManager.HudPreset preset : HUD_PRESETS) {
         known |= preset.id().equals(presetId);
      }

      if (known) {
         this.learnPresetReach();

         for (Module module : this.modules) {
            if (module.getCategory() == Category.HUD && module.isHudVisible()) {
               module.setEnabled(false);
            }
         }

         for (Module module : this.presetModules) {
            ModuleManager.ModuleSnapshot snapshot = this.defaultSnapshots.get(module.getName());
            boolean hudItem = module.getCategory() == Category.HUD && module.isHudVisible();
            if (!hudItem && snapshot != null) {
               module.setEnabled(snapshot.enabled && !module.isHotkeyOnly());
            }

            module.resetHudPosition();
            module.resetHudScale();
         }

         for (Entry<Module, Set<String>> touched : this.presetSettings.entrySet()) {
            ModuleManager.ModuleSnapshot snapshot = this.defaultSnapshots.get(touched.getKey().getName());
            if (snapshot != null) {
               for (String name : touched.getValue()) {
                  Setting<?> setting = touched.getKey().getSetting(name);
                  if (setting != null && snapshot.settings.containsKey(setting.getName())) {
                     this.setSettingValue(setting, snapshot.settings.get(setting.getName()));
                  }
               }
            }
         }

         this.runPreset(presetId);
         this.saveConfig();
      }
   }

   private void learnPresetReach() {
      if (!this.presetReachKnown) {
         this.presetReachKnown = true;
         this.learningPresets = true;

         try {
            for (ModuleManager.HudPreset preset : HUD_PRESETS) {
               this.runPreset(preset.id());
            }
         } finally {
            this.learningPresets = false;
         }
      }
   }

   private void runPreset(String presetId) {
      switch (presetId) {
         case "pvp":
            this.on("PingDisplay");
            this.setting("PingDisplay", "opacity", 95.0);
            this.on("FPS");
            this.setting("FPS", "show_average", false);
            this.setting("FPS", "show_min", false);
            this.on("SpeedHUD");
            this.on("Keystrokes");
            this.setting("Keystrokes", "key_size", 24.0);
            this.setting("Keystrokes", "spacing", 3.0);
            this.setting("Keystrokes", "pressed_color", new Color(Keystrokes.DEFAULT_PRESSED_COLOR, true));
            this.setting("Keystrokes", "normal_color", new Color(16, 21, 24));
            this.on("CPSCounter");
            this.on("ArmorHUD");
            this.setting("ArmorHUD", "horizontal", true);
            this.setting("ArmorHUD", "display_mode", "percentage");
            this.on("ComboCounter");
            this.setting("ComboCounter", "mid_color", new Color(ClientUi.ACCENT, true));
            this.setting("ComboCounter", "high_color", new Color(ClientUi.ACCENT_HI, true));
            this.on("PotionHUD");
            this.setting("PotionHUD", "opacity", 95.0);
            this.on("DamageIndicator");
            this.on("Crosshair");
            this.setting("Crosshair", "style", "cross");
            this.setting("Crosshair", "size", 7.0);
            this.setting("Crosshair", "gap", 3.0);
            this.on("Sprint");
            break;
         case "stream":
            this.on("FPS");
            this.setting("FPS", "show_average", true);
            this.setting("FPS", "show_min", false);
            this.on("Coordinates");
            this.setting("Coordinates", "display_mode", "minimal");
            this.setting("Coordinates", "show_direction", false);
            this.setting("Coordinates", "show_dimension", false);
            this.setting("Coordinates", "color", new Color(245, 245, 245));
            this.on("Clock");
            this.setting("Clock", "format", "12h");
            this.on("ArmorHUD");
            this.setting("ArmorHUD", "horizontal", true);
            this.on("PotionHUD");
            this.on("Chat");
            this.setting("Chat", "timestamps", true);
            this.on("Notifications");
            this.setting("Notifications", "duration", 2.0);
            break;
         case "survival":
            this.on("Coordinates");
            this.setting("Coordinates", "display_mode", "detailed");
            this.setting("Coordinates", "biome", true);
            this.setting("Coordinates", "color_mode", "axis");
            this.on("DirectionHUD");
            this.on("DayCounter");
            this.setting("DayCounter", "show_time", true);
            this.on("Clock");
            this.setting("Clock", "format", "24h");
            this.on("PotionHUD");
            this.on("ArmorHUD");
            this.setting("ArmorHUD", "horizontal", false);
            this.on("Saturation");
            this.on("ToolWarning");
            break;
         case "performance":
            this.on("FPS");
            this.setting("FPS", "show_average", true);
            this.setting("FPS", "show_min", true);
            this.setting("FPS", "color_mode", "dynamic");
            this.on("Memory");
            this.setting("Memory", "display", "both");
            this.on("PingDisplay");
            this.on("ServerInfo");
            this.on("PackDisplay");
            this.on("Particles");
            this.setting("Particles", "multiplier", 0.5);
            this.setting("Particles", "weather", false);
            this.setting("Particles", "smoke", false);
            this.on("Fullbright");
            this.on("NoBossBar");
            this.on("PingOverlay");
            break;
         case "builder":
            this.on("Coordinates");
            this.setting("Coordinates", "display_mode", "detailed");
            this.setting("Coordinates", "color_mode", "axis");
            this.setting("Coordinates", "biome", false);
            this.on("DirectionHUD");
            this.on("Block Overlay");
            this.setting("Block Overlay", "show_hud", true);
            this.setting("Block Overlay", "show_coords", true);
            this.setting("Block Overlay", "hud_position", "Custom");
            this.setting("Block Overlay", "hud_offset_y", 50.0);
            this.setting("Block Overlay", "hud_mod_color", new Color(0xFF46BA34, true));
            this.setting("Block Overlay", "fill_transparency", 36.0);
            this.setting("Block Overlay", "outline_transparency", 220.0);
            this.on("Clock");
            this.setting("Clock", "format", "24h");
            this.on("ToolWarning");
            this.on("PackDisplay");
            this.on("ToggleSneak");
            this.on("Crosshair");
            this.setting("Crosshair", "style", "square");
            this.setting("Crosshair", "size", 5.0);
            break;
         case "minimal":
            this.on("FPS");
            this.setting("FPS", "show_average", false);
            this.setting("FPS", "show_min", false);
            this.setting("FPS", "background", false);
            this.on("Coordinates");
            this.setting("Coordinates", "display_mode", "minimal");
            this.setting("Coordinates", "show_direction", false);
            this.setting("Coordinates", "show_dimension", false);
            this.setting("Coordinates", "background", false);
            this.on("DirectionHUD");
            this.setting("DirectionHUD", "background", false);
      }
   }

   public void saveConfig() {
      this.saveConfig(true);
   }

   private void saveConfig(boolean wait) {
      this.saveRequested = false;
      this.lastSaveNanos = System.nanoTime();

      try {
         JsonObject root = new JsonObject();

         for (Module module : this.modules) {
            JsonObject moduleObj = new JsonObject();
            moduleObj.addProperty("enabled", module.isEnabled());
            moduleObj.addProperty("keyBinding", module.getKeyBinding());
            moduleObj.addProperty("keyModifiers", module.getKeyModifiers());
            moduleObj.addProperty("hudX", module.getStoredHudX());
            moduleObj.addProperty("hudY", module.getStoredHudY());
            moduleObj.addProperty("hudAnchorW", module.getHudAnchorWidth());
            moduleObj.addProperty("hudAnchorH", module.getHudAnchorHeight());
            moduleObj.addProperty("hudAnchorX", module.getHudAnchorX());
            moduleObj.addProperty("hudAnchorY", module.getHudAnchorY());
            moduleObj.addProperty("hudAnchorScale", module.getHudAnchorScale());
            moduleObj.addProperty("hudScale", module.getStoredHudScale());
            moduleObj.addProperty("defaultHudPosition", module.usesDefaultHudPosition());
            moduleObj.addProperty("defaultHudScale", module.usesDefaultHudScale());
            moduleObj.addProperty("hudEdgeX", module.getHudEdgeX());
            moduleObj.addProperty("hudEdgeY", module.getHudEdgeY());
            JsonObject settingsObj = new JsonObject();

            for (Setting<?> setting : module.getSettings()) {
               Object value = setting.getValue();
               if (value instanceof Boolean) {
                  settingsObj.addProperty(setting.getName(), (Boolean)value);
               } else if (value instanceof Number) {
                  settingsObj.addProperty(setting.getName(), (Number)value);
               } else if (value instanceof String) {
                  settingsObj.addProperty(setting.getName(), (String)value);
               } else if (value instanceof Color color) {
                  JsonObject colorObj = new JsonObject();
                  colorObj.addProperty("r", color.getRed());
                  colorObj.addProperty("g", color.getGreen());
                  colorObj.addProperty("b", color.getBlue());
                  colorObj.addProperty("a", color.getAlpha());
                  settingsObj.add(setting.getName(), colorObj);
               }
            }

            moduleObj.add("settings", settingsObj);
            root.add(module.getName(), moduleObj);
         }

         JsonObject format = new JsonObject();
         format.addProperty("inputCodes", "sdl");
         root.add("_format", format);
         String json = this.gson.toJson(root);
         if (Thread.currentThread() == this.configWriterThread) {
            this.writeConfigFile(json);
            return;
         }

         CompletableFuture<Void> write = CompletableFuture.runAsync(() -> this.writeConfigFile(json), this.configWriter);
         this.lastConfigWrite = write;
         if (wait || this.gameStopping) {
            awaitConfigWrite(write);
         }
      } catch (Exception e) {
         LOGGER.error("[ModuleManager] Failed to save config: {}", e.toString());
      }
   }

   private Thread newConfigWriterThread(Runnable work) {
      Thread thread = new Thread(work, "CubeOnClient-Settings-Writer");
      thread.setDaemon(true);
      this.configWriterThread = thread;
      return thread;
   }

   private void awaitConfigWrites() {
      CompletableFuture<Void> last = this.lastConfigWrite;
      if (last != null && Thread.currentThread() != this.configWriterThread) {
         awaitConfigWrite(last);
      }
   }

   private static void awaitConfigWrite(CompletableFuture<Void> write) {
      try {
         write.join();
      } catch (RuntimeException e) {
         LOGGER.error("[ModuleManager] Waiting for the settings write failed: {}", e.toString());
      }
   }

   private Path backupPath() {
      return this.configPath.resolveSibling(this.configPath.getFileName() + ".bak");
   }

   private void writeConfigFile(String json) {
      try {
         writeFile(this.configPath, json, !this.configBackupRefreshed && this.configFileGood ? this.backupPath() : null);
         this.configBackupRefreshed = true;
         this.configFileGood = true;
         LOGGER.debug("[ModuleManager] Config saved");
      } catch (Throwable e) {
         LOGGER.error("[ModuleManager] Failed to save config: {}", e.toString());
      }
   }

   public void writeLater(Path target, String text, Path backup, Runnable failed) {
      Runnable write = () -> {
         try {
            writeFile(target, text, backup);
         } catch (Throwable e) {
            LOGGER.error("[ModuleManager] Failed to save {}: {}", target.getFileName(), e.toString());
            if (failed != null) {
               Minecraft.getInstance().execute(failed);
            }
         }
      };
      if (Thread.currentThread() == this.configWriterThread) {
         write.run();
      } else {
         CompletableFuture<Void> handed = CompletableFuture.runAsync(write, this.configWriter);
         this.lastConfigWrite = handed;
         if (this.gameStopping) {
            awaitConfigWrite(handed);
         }
      }
   }

   public static void writeAtomically(Path target, String text, Path backup) throws IOException {
      ModuleManager manager = instance;
      if (manager != null && target.equals(manager.configPath)) {
         manager.awaitConfigWrites();
      }

      writeFile(target, text, backup);
   }

   private static void writeFile(Path target, String text, Path backup) throws IOException {
      Files.createDirectories(target.getParent());
      Path temp = Files.createTempFile(target.getParent(), "write-", ".tmp");

      try {
         Files.writeString(temp, text);
         if (backup != null && Files.exists(target)) {
            try {
               Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
               LOGGER.warn("[ModuleManager] Could not refresh {}: {}", backup.getFileName(), e.toString());
            }
         }

         try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   private JsonObject readConfigFile(Path file) {
      if (!Files.exists(file)) {
         return null;
      }

      try {
         JsonObject root = (JsonObject)this.gson.fromJson(Files.readString(file), JsonObject.class);
         if (root == null) {
            LOGGER.error("[ModuleManager] {} is empty", file.getFileName());
         }

         return root;
      } catch (Exception e) {
         LOGGER.error("[ModuleManager] Could not read {}: {}", file.getFileName(), e.toString());
         return null;
      }
   }

   public void loadConfig() {
      this.awaitConfigWrites();
      boolean startUp = !this.configLoadedOnce;
      this.configLoadedOnce = true;
      if (!Files.exists(this.configPath)) {
         this.configFileGood = true;
         LOGGER.info("[ModuleManager] No config file found, using defaults");
      } else {
         JsonObject root = this.readConfigFile(this.configPath);
         Crosshair crosshair = startUp && root != null ? this.getModule(Crosshair.class) : null;
         if (crosshair != null) {
            crosshair.startedWith(root);
         }

         this.configFileGood = root != null;
         if (root == null) {
            Path broken = this.configPath.resolveSibling(this.configPath.getFileName() + ".broken-" + System.currentTimeMillis());

            try {
               Files.move(this.configPath, broken);
               this.configFileGood = true;
               LOGGER.error("[ModuleManager] Damaged config kept as {}", broken.getFileName());
            } catch (Exception e) {
               LOGGER.error("[ModuleManager] Could not move the damaged config aside: {}", e.toString());
            }

            root = this.readConfigFile(this.backupPath());
            if (root == null) {
               LOGGER.error("[ModuleManager] No usable config or backup, using defaults");
               return;
            }

            LOGGER.warn("[ModuleManager] Loaded the backup config");
            this.requestWrite();
         }

         try {
            OwnNametagMigration.apply(root, false);
         } catch (Exception e) {
            LOGGER.error("[ModuleManager] Nametag migration failed: {}", e.toString());
         }

         try {
            migrateChatTimestamps(root);
         } catch (Exception e) {
            LOGGER.error("[ModuleManager] Chat migration failed: {}", e.toString());
         }

         try {
            CoordinatesModule.migrateOldBiome(root);
         } catch (Exception e) {
            LOGGER.error("[ModuleManager] Biome migration failed: {}", e.toString());
         }

         for (Module module : this.modules) {
            try {
               this.loadModule(module, root);
            } catch (Exception e) {
               LOGGER.error("[ModuleManager] Could not load settings of {}: {}", module.getName(), e.toString());
            }
         }

         String codes = inputCodesOf(root);
         if (codes != null && !codes.equals("sdl")) {
            this.resetKeySettings();
            LOGGER.warn("[ModuleManager] The settings file numbers keys as {} and this game as {}: key settings reset", codes, "sdl");
            this.requestWrite();
         }

         LOGGER.info("[ModuleManager] Config loaded");
      }
   }

   static String inputCodesOf(JsonObject root) {
      if (root != null && root.has("_format") && root.get("_format").isJsonObject()) {
         JsonObject format = root.getAsJsonObject("_format");
         return format.has("inputCodes") && format.get("inputCodes").isJsonPrimitive() ? format.get("inputCodes").getAsString() : null;
      } else {
         return null;
      }
   }

   private void resetKeySettings() {
      for (Module module : this.modules) {
         ModuleManager.ModuleSnapshot snapshot = this.defaultSnapshots.get(module.getName());
         if (snapshot != null) {
            module.setKeyBinding(snapshot.keyBinding, snapshot.keyModifiers);

            for (Setting<?> setting : module.getSettings()) {
               boolean key = setting instanceof KeybindSetting || setting.getName().endsWith("_modifiers");
               if (key && snapshot.settings.containsKey(setting.getName())) {
                  this.setSettingValue(setting, snapshot.settings.get(setting.getName()));
               }
            }
         }
      }
   }

   static void migrateChatTimestamps(JsonObject root) {
      if (!root.has("Chat") && root.has("ChatTimestamps") && root.get("ChatTimestamps").isJsonObject()) {
         JsonObject old = root.getAsJsonObject("ChatTimestamps");
         boolean stamps = old.has("enabled") && old.get("enabled").isJsonPrimitive() && old.get("enabled").getAsBoolean();
         JsonObject chat = new JsonObject();
         chat.addProperty("enabled", true);
         if (old.has("keyBinding")) {
            chat.add("keyBinding", old.get("keyBinding"));
         }

         if (old.has("keyModifiers")) {
            chat.add("keyModifiers", old.get("keyModifiers"));
         }

         JsonObject settings = new JsonObject();
         settings.addProperty("timestamps", stamps);
         chat.add("settings", settings);
         root.add("Chat", chat);
      }
   }

   private void loadModule(Module module, JsonObject root) {
      if (root.has(module.getName())) {
         JsonObject moduleObj = root.getAsJsonObject(module.getName());
         if (moduleObj.has("enabled") && !module.isHotkeyOnly()) {
            module.setEnabled(moduleObj.get("enabled").getAsBoolean());
         }

         if (moduleObj.has("keyBinding")) {
            module.setKeyBinding(moduleObj.get("keyBinding").getAsInt());
         }

         if (moduleObj.has("keyModifiers")) {
            module.setKeyBinding(module.getKeyBinding(), moduleObj.get("keyModifiers").getAsInt());
         }

         boolean placeChosen = !(module instanceof SprintModule) || moduleObj.has("hudAnchorW");
         if (placeChosen && (moduleObj.has("hudX") || moduleObj.has("hudY"))) {
            module.setHudPosition(
               moduleObj.has("hudX") ? moduleObj.get("hudX").getAsInt() : module.getHudX(),
               moduleObj.has("hudY") ? moduleObj.get("hudY").getAsInt() : module.getHudY()
            );
            if (moduleObj.has("hudAnchorW") && moduleObj.has("hudAnchorH")) {
               module.setHudAnchorViewport(moduleObj.get("hudAnchorW").getAsInt(), moduleObj.get("hudAnchorH").getAsInt());
               if (moduleObj.has("hudAnchorX") && moduleObj.has("hudAnchorY")) {
                  module.setHudAnchorSides(
                     moduleObj.get("hudAnchorX").getAsInt(),
                     moduleObj.get("hudAnchorY").getAsInt(),
                     moduleObj.has("hudAnchorScale") ? moduleObj.get("hudAnchorScale").getAsFloat() : 0.0F
                  );
               }
            }
         }

         if (placeChosen && moduleObj.has("defaultHudPosition") && moduleObj.get("defaultHudPosition").getAsBoolean()) {
            module.resetHudPosition();
         }

         if (placeChosen && moduleObj.has("hudScale")) {
            module.setStoredHudScale(moduleObj.get("hudScale").getAsFloat());
         }

         if (placeChosen && moduleObj.has("defaultHudScale") && moduleObj.get("defaultHudScale").getAsBoolean()) {
            module.resetHudScale();
         }

         if (placeChosen) {
            module.setHudEdges(
               moduleObj.has("hudEdgeX") ? moduleObj.get("hudEdgeX").getAsInt() : 0, moduleObj.has("hudEdgeY") ? moduleObj.get("hudEdgeY").getAsInt() : 0
            );
         }

         if (module instanceof ZoomModule zoom && (!moduleObj.has("settings") || !moduleObj.getAsJsonObject("settings").has("activation_key"))) {
            zoom.migrateLegacyBinding();
         }

         if (moduleObj.has("settings")) {
            JsonObject settingsObj = moduleObj.getAsJsonObject("settings");

            for (Setting<?> setting : module.getSettings()) {
               if (settingsObj.has(setting.getName())) {
                  try {
                     this.loadSetting(setting, settingsObj);
                  } catch (Exception e) {
                     LOGGER.error("[ModuleManager] Bad value for {}.{}: {}", new Object[]{module.getName(), setting.getName(), e.toString()});
                  }
               }
            }
            if (module instanceof BlockOverlayModule overlay) {
               overlay.migrateDefaultColors();
            } else if (module instanceof ChatModule) {
               this.migrateDefaultColor(module, "name_color", 0xFF852D, ChatModule.DEFAULT_NAME_COLOUR);
            } else if (module instanceof Keystrokes) {
               this.migrateDefaultColor(module, "pressed_color", 0xE98A1E, Keystrokes.DEFAULT_PRESSED_COLOR);
            } else if (module instanceof ComboCounter) {
               this.migrateDefaultColor(module, "mid_color", 0xE98A1E, ClientUi.ACCENT);
               this.migrateDefaultColor(module, "high_color", 0xE98A1E, ClientUi.ACCENT_HI);
            }
         }
      }
   }

   private void migrateDefaultColor(Module module, String key, int previousRgb, int replacement) {
      if (module.getSetting(key) instanceof ColorSetting color && (color.getRGB() & 0xFFFFFF) == previousRgb) {
         color.setRGB((replacement >> 16) & 255, (replacement >> 8) & 255, replacement & 255);
         this.requestWrite();
      }
   }

   private void loadSetting(Setting<?> setting, JsonObject settingsObj) {
      if (setting instanceof BooleanSetting bs) {
         bs.setValue(settingsObj.get(setting.getName()).getAsBoolean());
      } else if (setting instanceof NumberSetting ns) {
         ns.setValue(settingsObj.get(setting.getName()).getAsDouble());
      } else if (setting instanceof ModeSetting ms) {
         ms.setValue(settingsObj.get(setting.getName()).getAsString());
      } else if (setting instanceof ColorSetting cs) {
         JsonObject colorObj = settingsObj.getAsJsonObject(setting.getName());
         cs.setRGBA(colorObj.get("r").getAsInt(), colorObj.get("g").getAsInt(), colorObj.get("b").getAsInt(), colorObj.get("a").getAsInt());
      } else if (setting instanceof TextSetting ts) {
         ts.setValue(settingsObj.get(setting.getName()).getAsString());
      } else if (setting instanceof KeybindSetting ks) {
         ks.setKey(settingsObj.get(setting.getName()).getAsInt());
      }
   }

   private void captureDefaults() {
      this.defaultSnapshots.clear();

      for (Module module : this.modules) {
         this.defaultSnapshots.put(module.getName(), ModuleManager.ModuleSnapshot.from(module));
      }
   }

   private void applySnapshot(Module module, ModuleManager.ModuleSnapshot snapshot) {
      module.setEnabled(snapshot.enabled && !module.isHotkeyOnly());
      module.setKeyBinding(snapshot.keyBinding, snapshot.keyModifiers);
      module.resetHudPosition();
      module.setStoredHudScale(snapshot.hudScale);
      module.resetHudScale();
      this.applySettingSnapshot(module, snapshot.settings);
   }

   private void applySettingSnapshot(Module module, Map<String, Object> settings) {
      for (Setting<?> setting : module.getSettings()) {
         if (settings.containsKey(setting.getName())) {
            this.setSettingValue(setting, settings.get(setting.getName()));
         }
      }
   }

   private void on(String moduleName) {
      Module module = this.getModule(moduleName);
      if (module != null) {
         if (this.learningPresets) {
            this.presetModules.add(module);
         } else {
            module.setEnabled(true);
         }
      }
   }

   private void setting(String moduleName, String settingName, Object value) {
      Module module = this.getModule(moduleName);
      if (module != null) {
         Setting<?> setting = module.getSetting(settingName);
         if (setting != null) {
            if (this.learningPresets) {
               this.presetSettings.computeIfAbsent(module, key -> new LinkedHashSet<>()).add(setting.getName());
            } else {
               this.setSettingValue(setting, value);
            }
         }
      }
   }

   public int setupSignature() {
      int hash = 17;

      for (Module module : this.modules) {
         hash = hash * 31 + module.getName().hashCode();
         if (!module.isHotkeyOnly() && !module.isKeyHeld()) {
            hash = hash * 31 + (module.isEnabled() ? 1 : 2);
         }

         if (KeybindManager.mappingOf(module) == null) {
            hash = hash * 31 + module.getKeyBinding() * 7 + module.getKeyModifiers();
         }

         hash = hash * 31 + (module.usesDefaultHudPosition() ? 1 : 2);
         hash = hash * 31 + (module.usesDefaultHudScale() ? 1 : 2);

         for (Setting<?> setting : module.getSettings()) {
            Object value = setting.getValue();
            hash = hash * 31 + (value == null ? 0 : value.hashCode());
         }
      }

      return hash;
   }

   public int setupShape() {
      int hash = 17;

      for (Module module : this.modules) {
         hash = hash * 31 + module.getName().hashCode();

         for (Setting<?> setting : module.getSettings()) {
            hash = hash * 31 + setting.getName().hashCode();
         }
      }

      return hash;
   }

   public boolean resetOldPresetPlaces(String presetId) {
      String[] placed;
      switch (presetId) {
         case "pvp":
            placed = new String[]{"Keystrokes", "ArmorHUD", "PotionHUD"};
            break;
         case "stream":
            placed = new String[]{"ArmorHUD", "PotionHUD"};
            break;
         case "survival":
            placed = new String[]{"DirectionHUD", "PotionHUD", "ArmorHUD", "Saturation", "ToolWarning"};
            break;
         case "performance":
            placed = new String[]{"PackDisplay"};
            break;
         case "builder":
            placed = new String[]{"DirectionHUD", "ToolWarning", "PackDisplay"};
            break;
         case "minimal":
            placed = new String[]{"DirectionHUD"};
            break;
         default:
            return false;
      }

      boolean moved = false;

      for (String name : placed) {
         Module module = this.getModule(name);
         if (module != null && (!module.usesDefaultHudPosition() || !module.usesDefaultHudScale())) {
            module.resetHudPosition();
            module.resetHudScale();
            moved = true;
         }
      }

      if ("builder".equals(presetId)) {
         Module box = this.getModule("Block Overlay");
         Setting<?> where = box == null ? null : box.getSetting("hud_position");
         if (where != null && "Top Center".equals(where.getValue())) {
            this.setSettingValue(where, "Custom");
            Setting<?> offset = box.getSetting("hud_offset_y");
            if (offset != null) {
               this.setSettingValue(offset, 50.0);
            }

            moved = true;
         }
      }

      if (moved) {
         this.requestWrite();
      }

      return moved;
   }

   private void setSettingValue(Setting<?> setting, Object value) {
      if (setting instanceof BooleanSetting bs && value instanceof Boolean bool) {
         bs.setValue(bool);
      } else if (setting instanceof NumberSetting ns && value instanceof Number number) {
         ns.setValue(number.doubleValue());
      } else if (setting instanceof ModeSetting ms && value instanceof String str) {
         ms.setValue(str);
      } else if (setting instanceof TextSetting ts && value instanceof String str) {
         ts.setValue(str);
      } else if (setting instanceof KeybindSetting ks && value instanceof Number number) {
         ks.setValue(number.intValue());
      } else if (setting instanceof ColorSetting cs && value instanceof Color color) {
         cs.setRGBA(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
      } else {
         ((Setting<Object>)setting).setValue(value);
      }
   }

   public static final class HudPreset {
      private final String id;
      private final String name;
      private final String description;

      public HudPreset(String id, String name, String description) {
         this.id = id;
         this.name = name;
         this.description = description;
      }

      public String id() {
         return this.id;
      }

      public String name() {
         return this.name;
      }

      public String description() {
         return this.description;
      }
   }

   private record HudRect(int x, int y, int width, int height) {
      private static ModuleManager.HudRect of(Module module) {
         return new ModuleManager.HudRect(
            module.getHudX(),
            module.getHudY(),
            Math.max(24, Math.round(module.getHudWidth() * module.getHudScale())),
            Math.max(18, Math.round(module.getHudHeight() * module.getHudScale()))
         );
      }

      private int right() {
         return this.x + this.width;
      }

      private int bottom() {
         return this.y + this.height;
      }

      private boolean intersects(ModuleManager.HudRect other) {
         return this.x < other.right() && this.right() > other.x && this.y < other.bottom() && this.bottom() > other.y;
      }

      private long overlapArea(ModuleManager.HudRect other) {
         int overlapWidth = Math.max(0, Math.min(this.right(), other.right()) - Math.max(this.x, other.x));
         int overlapHeight = Math.max(0, Math.min(this.bottom(), other.bottom()) - Math.max(this.y, other.y));
         return (long)overlapWidth * overlapHeight;
      }

      private ModuleManager.HudRect inflate(int amount) {
         return new ModuleManager.HudRect(this.x - amount, this.y - amount, this.width + amount * 2, this.height + amount * 2);
      }
   }

   private static final class ModuleSnapshot {
      private final boolean enabled;
      private final int keyBinding;
      private final int keyModifiers;
      private final float hudScale;
      private final Map<String, Object> settings;

      private ModuleSnapshot(boolean enabled, int keyBinding, int keyModifiers, float hudScale, Map<String, Object> settings) {
         this.enabled = enabled;
         this.keyBinding = keyBinding;
         this.keyModifiers = keyModifiers;
         this.hudScale = hudScale;
         this.settings = settings;
      }

      private static ModuleManager.ModuleSnapshot from(Module module) {
         Map<String, Object> settings = new HashMap<>();

         for (Setting<?> setting : module.getSettings()) {
            Object value = setting.getValue();
            if (value instanceof Color color) {
               value = new Color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
            }

            settings.put(setting.getName(), value);
         }

         return new ModuleManager.ModuleSnapshot(module.isEnabled(), module.getKeyBinding(), module.getKeyModifiers(), module.getStoredHudScale(), settings);
      }
   }
}
