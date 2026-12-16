package net.cubeonclient.hud.modules.impl.render;

import com.cubeon.client.ui.ClientUi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.screens.WaypointsScreen;
import net.cubeonclient.hud.layout.AutomaticWaypointScope;
import net.cubeonclient.hud.layout.WaypointScope;
import net.cubeonclient.hud.layout.WaypointWorldSeed;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.impl.hud.HudTextCache;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.modules.settings.TextSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

public class WaypointsModule extends Module {
   private static final Type WAYPOINT_LIST = (new TypeToken<List<WaypointsModule.Waypoint>>() {}).getType();
   public static final String STYLE_BLOCK = "block";
   public static final String STYLE_LABEL = "label";
   public static final String MARKER_OUTLINE = "Outline";
   public static final String MARKER_LABEL = "Label only";
   public static final String[] MARKERS = new String[]{"Outline", "Label only"};
   public static final String OVERWORLD = "overworld";
   public static final String NETHER = "the_nether";
   public static final String END = "the_end";
   public static final String DEATH_NAME = "Last death";
   private static final int DEATH_COLOR = -45747;
   private static final int[] PALETTE = new int[]{ClientUi.ACCENT, -11688193, -11740828, -11713, -41846, -5870593, -13706813, -45747, -855310, -4661174};
   private static final double PICK_RANGE = 20.0;
   private static final double SIGHT_RANGE = 192.0;
   private static final int MAX_SHOWN = 64;
   private final AutomaticWaypointScope automaticScope = new AutomaticWaypointScope();
   private final TextSetting realmProfile = this.register(
      new TextSetting("realm_profile", "World profile for servers sharing an address. Select the same name when returning; blank uses existing waypoints.", "")
   );
   private final KeybindSetting placeKey = this.register(
      new KeybindSetting("place_waypoint_key", "Marks the block you look at. On an existing waypoint, opens its editor.", 16)
   );
   private final ModeSetting newMarker = this.register(
      new ModeSetting("new_waypoint_marker", "What a new waypoint gets: an outline around its block, or only its label", "Outline", MARKERS)
   );
   private final BooleanSetting showDistance = this.register(new BooleanSetting("show_distance", "Show the distance to each waypoint", true));
   private final BooleanSetting showCoordinates = this.register(new BooleanSetting("show_coordinates", "Show the waypoint's coordinates in its label", false));
   private final NumberSetting labelSize = this.register(new NumberSetting("label_size", "How big the waypoint labels are", 100.0, 50.0, 200.0, 5.0));
   private final BooleanSetting throughBlocks = this.register(
      new BooleanSetting("show_through_blocks", "Show a waypoint's label when blocks are in the way", true)
   );
   private final BooleanSetting deathWaypoint = this.register(
      new BooleanSetting("waypoint_on_death", "Moves a \"Last death\" waypoint to the place where you died", true)
   );
   private final BooleanSetting otherDimension = this.register(
      new BooleanSetting("show_in_other_dimension", "Shows Overworld waypoints in the Nether at the matching place, and Nether ones in the Overworld", true)
   );
   private final List<WaypointsModule.Waypoint> waypoints = new ArrayList<>();
   private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
   private final Path configPath = FabricLoader.getInstance().getConfigDir().resolve("cubeon-client").resolve("waypoints.json");
   private boolean placeWasDown;
   private boolean wasDead;
   private int deathWho;
   private boolean fileGood = true;
   private int changes;
   private final HudTextCache<List<WaypointsModule.Shown>> visibleCache = new HudTextCache<>(250L);
   private final Map<String, WaypointsModule.WorldLabel> labels = new HashMap<>();
   private static final int MAX_LABELS = 128;
   private String labelsPlace = "";

   public WaypointsModule() {
      super("Waypoints", "Mark places in the world. Manage saved waypoints with the module key (N by default).", Category.RENDER);
      this.realmProfile.visibleWhen(() -> false);
      this.setKeyBinding(17);
      this.setEnabled(true);
      this.load();
   }

   public List<WaypointsModule.Waypoint> getWaypoints() {
      return List.copyOf(this.waypoints);
   }

   public List<WaypointsModule.Waypoint> getWaypointsHere() {
      String world = this.currentWorld();
      String oldKey = this.nameKey();
      List<WaypointsModule.Waypoint> here = new ArrayList<>();

      for (WaypointsModule.Waypoint waypoint : this.waypoints) {
         if (belongs(waypoint, world, oldKey)) {
            here.add(waypoint);
         }
      }

      return here;
   }

   public String currentWorldName() {
      if (mc.getCurrentServer() != null) {
         return mc.getCurrentServer().ip + (this.automaticScope.realmName().isEmpty() ? "" : " / " + this.automaticScope.realmName());
      } else {
         return mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName() : "this world";
      }
   }

   public boolean isUnassigned(WaypointsModule.Waypoint point) {
      ServerData server = mc.getCurrentServer();
      if (server == null) {
         return false;
      }

      String base = WaypointScope.server(server.ip, "");
      return point.world == null || point.world.equals(base) || point.world.startsWith(base + "|realm:") || point.world.startsWith(base + "|visit:");
   }

   public List<WaypointsModule.Waypoint> getManagedWaypoints() {
      List<WaypointsModule.Waypoint> result = new ArrayList<>(this.getWaypointsHere());

      for (WaypointsModule.Waypoint point : this.waypoints) {
         if (this.isUnassigned(point) && !result.contains(point)) {
            result.add(point);
         }
      }

      return result;
   }

   public void upsert(WaypointsModule.Waypoint waypoint) {
      for (int i = 0; i < this.waypoints.size(); i++) {
         WaypointsModule.Waypoint old = this.waypoints.get(i);
         if (old.id.equals(waypoint.id)) {
            if (waypoint.world == null) {
               waypoint.world = old.world;
            }

            if (waypoint.world != null && waypoint.world.equals(this.nameKey())) {
               waypoint.world = this.currentWorld();
            }

            if (this.isUnassigned(old)) {
               waypoint.world = this.currentWorld();
            }

            waypoint.death = old.death;
            this.waypoints.set(i, waypoint);
            this.save();
            return;
         }
      }

      this.waypoints.add(waypoint);
      this.save();
   }

   public void remove(String id) {
      this.waypoints.removeIf(waypoint -> waypoint.id.equals(id));
      this.save();
   }

   public void setWaypointEnabled(String id, boolean enabled) {
      for (WaypointsModule.Waypoint waypoint : this.waypoints) {
         if (waypoint.id.equals(id)) {
            waypoint.enabled = enabled;
            this.save();
            return;
         }
      }
   }

   public WaypointsModule.Waypoint create(String name, double x, double y, double z, String dimension, int color) {
      WaypointsModule.Waypoint waypoint = new WaypointsModule.Waypoint(
         UUID.randomUUID().toString(), cleanName(name), x, y, z, normalizeDimension(dimension), this.currentWorld(), color | 0xFF000000, true
      );
      waypoint.style = this.defaultStyle();
      return waypoint;
   }

   public WaypointsModule.Waypoint place(int x, int y, int z, String dimension, String name) {
      String given = cleanName(name);
      String where = dimension != null && !dimension.isBlank() ? normalizeDimension(dimension) : this.currentDimension();
      WaypointsModule.Waypoint waypoint = new WaypointsModule.Waypoint(
         UUID.randomUUID().toString(), given.isEmpty() ? this.freshName() : given, x, y, z, where, this.currentWorld(), this.nextColor(), true
      );
      waypoint.style = this.defaultStyle();
      this.waypoints.add(waypoint);
      this.save();
      return waypoint;
   }

   public String freshName() {
      Set<String> taken = new HashSet<>();
      int made = 0;

      for (WaypointsModule.Waypoint waypoint : this.getWaypointsHere()) {
         if (waypoint.name != null) {
            taken.add(waypoint.name.trim());
         }

         if (!waypoint.death) {
            made++;
         }
      }

      int number = made + 1;

      while (taken.contains("Waypoint " + number)) {
         number++;
      }

      return "Waypoint " + number;
   }

   public int nextColor() {
      int made = 0;

      for (WaypointsModule.Waypoint waypoint : this.getWaypointsHere()) {
         if (!waypoint.death) {
            made++;
         }
      }

      return PALETTE[made % PALETTE.length];
   }

   public String defaultStyle() {
      return "Label only".equalsIgnoreCase(this.newMarker.getValue()) ? "label" : "block";
   }

   public int placeKeyCode() {
      Integer code = this.placeKey.getValue();
      return code == null ? 0 : code;
   }

   public WaypointsModule.Waypoint waypointAt(int x, int y, int z, String dimension) {
      String where = normalizeDimension(dimension);

      for (WaypointsModule.Waypoint waypoint : this.getWaypointsHere()) {
         if (waypoint.blockX() == x && waypoint.blockY() == y && waypoint.blockZ() == z && normalizeDimension(waypoint.dimension).equals(where)) {
            return waypoint;
         }
      }

      return null;
   }

   public String currentDimension() {
      return mc.level == null ? "overworld" : mc.level.dimension().identifier().getPath();
   }

   private String automaticWorld(String address) {
      String scope = this.automaticScope.resolve(address, mc.getConnection(), mc.level, WaypointWorldSeed.forWorld(mc.level), this.sidebarRealm());
      this.promotePendingScope(scope);
      return scope;
   }

   private String sidebarRealm() {
      if (mc.level != null && mc.player != null && WaypointWorldSeed.sidebarFresh(mc.level)) {
         Scoreboard board = mc.level.getScoreboard();
         PlayerTeam team = mc.player.getTeam();
         DisplaySlot slot = team == null ? null : team.getColor().<DisplaySlot>map(TeamColor::displaySlot).orElse(null);
         Objective objective = slot == null ? null : board.getDisplayObjective(slot);
         if (objective == null) {
            objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
         }

         return objective == null ? "" : objective.getDisplayName().getString();
      } else {
         return "";
      }
   }

   private void promotePendingScope(String scope) {
      String previous = this.automaticScope.takePromotedFrom();
      if (previous != null) {
         boolean changed = false;

         for (WaypointsModule.Waypoint point : this.waypoints) {
            if (previous.equals(point.world)) {
               point.world = scope;
               changed = true;
            }
         }

         if (changed) {
            this.save();
         }
      }
   }

   public String currentWorld() {
      if (mc.getCurrentServer() != null) {
         return this.automaticWorld(mc.getCurrentServer().ip);
      } else if (mc.getSingleplayerServer() != null) {
         String folder = this.saveFolder();
         return folder != null ? "save:" + folder : this.nameKey();
      } else {
         return "unknown";
      }
   }

   private String saveFolder() {
      try {
         Path folder = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
         return folder == null ? null : folder.toString();
      } catch (RuntimeException e) {
         return null;
      }
   }

   private String nameKey() {
      return mc.getCurrentServer() == null && mc.getSingleplayerServer() != null
         ? "singleplayer:" + mc.getSingleplayerServer().getWorldData().getLevelName().toLowerCase(Locale.ROOT)
         : null;
   }

   private static boolean belongs(WaypointsModule.Waypoint waypoint, String world, String oldKey) {
      return WaypointScope.belongs(waypoint.world, world, oldKey);
   }

   @Override
   public void onInputSuppressed() {
      this.placeWasDown = false;
   }

   @Override
   public void onTick() {
      if (!this.isInGame()) {
         this.placeWasDown = false;
         this.wasDead = false;
         this.deathWho = 0;
      } else {
         this.watchDeath();
         if (this.placePressed()) {
            this.placeLooking();
         }
      }
   }

   private boolean placePressed() {
      int code = this.placeKeyCode();
      if (code != 0 && mc.gui.screen() == null) {
         boolean held = GameplayInput.isKeyDown(code);
         boolean wasDown = this.placeWasDown;
         this.placeWasDown = held;
         return GameplayInput.reportsPresses(code) ? GameplayInput.pressed(code, 0) : held && !wasDown;
      } else {
         this.placeWasDown = false;
         return false;
      }
   }

   public BlockPos aimedBlock() {
      if (mc.player != null && mc.level != null) {
         if (mc.hitResult instanceof BlockHitResult near && near.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return near.getBlockPos();
         } else {
            try {
               if (mc.player.pick(20.0, 1.0F, false) instanceof BlockHitResult hit && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                  return hit.getBlockPos();
               }
            } catch (RuntimeException var3) {
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private void placeLooking() {
      BlockPos pos = this.aimedBlock();
      if (pos == null) {
         this.say(Component.literal("Look at a block to mark it").withStyle(ChatFormatting.RED));
      } else {
         String dimension = this.currentDimension();
         WaypointsModule.Waypoint existing = this.waypointAt(pos.getX(), pos.getY(), pos.getZ(), dimension);
         if (existing != null) {
            mc.gui.setScreen(new WaypointsScreen(this, existing));
         } else {
            WaypointsModule.Waypoint made = this.place(pos.getX(), pos.getY(), pos.getZ(), dimension, null);
            this.say(
               Component.literal("◆ ")
                  .withColor(made.color & 16777215)
                  .append(Component.literal(made.name + "  ·  ").withColor(16777215))
                  .append(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(ChatFormatting.GRAY))
            );
         }
      }
   }

   public void say(Component message) {
      if (mc.gui != null && mc.gui.hud != null) {
         mc.gui.hud.setOverlayMessage(message, false);
      }
   }

   public void onServerDeath(int playerId) {
      if (this.isEnabled() && mc.player != null && mc.level != null && mc.player.getId() == playerId && this.deathWaypoint.getValue()) {
         int who = System.identityHashCode(mc.player);
         if (who != this.deathWho || !this.wasDead) {
            this.deathWho = who;
            this.wasDead = true;
            this.markDeath();
         }
      }
   }

   private void watchDeath() {
      int who = System.identityHashCode(mc.player);
      if (who != this.deathWho) {
         this.deathWho = who;
         this.wasDead = false;
      }

      boolean dead = mc.player.isDeadOrDying();
      if (dead && !this.wasDead && this.deathWaypoint.getValue()) {
         this.markDeath();
      }

      this.wasDead = dead;
   }

   private void markDeath() {
      String world = this.currentWorld();
      String oldKey = this.nameKey();
      WaypointsModule.Waypoint point = null;

      for (WaypointsModule.Waypoint waypoint : this.waypoints) {
         if (waypoint.death && belongs(waypoint, world, oldKey)) {
            point = waypoint;
            break;
         }
      }

      BlockPos at = mc.player.blockPosition();
      if (point == null) {
         point = new WaypointsModule.Waypoint(
            UUID.randomUUID().toString(), "Last death", at.getX(), at.getY(), at.getZ(), this.currentDimension(), world, -45747, true
         );
         point.style = "label";
         point.death = true;
         this.waypoints.add(point);
      } else {
         point.x = at.getX();
         point.y = at.getY();
         point.z = at.getZ();
         point.dimension = this.currentDimension();
         point.world = world;
      }

      this.save();
   }

   public static String shareLine(WaypointsModule.Waypoint waypoint) {
      String name = waypoint.name == null ? "" : waypoint.name.replaceAll("[\\r\\n]", " ").trim();
      if (name.isEmpty()) {
         name = "Waypoint";
      }

      return name + ": " + waypoint.blockX() + " " + waypoint.blockY() + " " + waypoint.blockZ() + " (" + dimensionWord(waypoint.dimension) + ")";
   }

   public static String dimensionWord(String dimension) {
      String path = normalizeDimension(dimension);

      return switch (path) {
         case "overworld", "" -> "overworld";
         case "the_nether" -> "nether";
         case "the_end" -> "end";
         default -> path;
      };
   }

   public static String dimensionFromWord(String word) {
      if (word == null) {
         return null;
      }

      return switch (word.trim().toLowerCase(Locale.ROOT)) {
         case "overworld" -> "overworld";
         case "nether", "the_nether" -> "the_nether";
         case "end", "the_end" -> "the_end";
         default -> null;
      };
   }

   private Path backupPath() {
      return this.configPath.resolveSibling(this.configPath.getFileName() + ".bak");
   }

   private List<WaypointsModule.Waypoint> read(Path file) {
      if (!Files.exists(file)) {
         return null;
      }

      try {
         return (List<WaypointsModule.Waypoint>)this.gson.fromJson(Files.readString(file), WAYPOINT_LIST);
      } catch (Exception e) {
         return null;
      }
   }

   private void load() {
      boolean exists = Files.exists(this.configPath);
      List<WaypointsModule.Waypoint> loaded = this.read(this.configPath);
      if (loaded == null && exists) {
         this.fileGood = false;

         try {
            Files.move(this.configPath, this.configPath.resolveSibling(this.configPath.getFileName() + ".broken-" + System.currentTimeMillis()));
            this.fileGood = true;
         } catch (Exception var4) {
         }
      }

      if (loaded == null) {
         loaded = this.read(this.backupPath());
      }

      if (loaded != null) {
         loaded.removeIf(waypoint -> waypoint == null || waypoint.id == null || waypoint.name == null);
         this.waypoints.addAll(loaded);
      }
   }

   public void save() {
      String text;
      try {
         text = this.gson.toJson(this.waypoints, WAYPOINT_LIST);
      } catch (RuntimeException ignored) {
         this.sendMessage("Could not save waypoints.");
         return;
      }

      Path backup = this.fileGood ? this.backupPath() : null;
      this.fileGood = true;
      this.visibleCache.clear();
      this.labels.clear();
      this.changes++;
      ModuleManager manager = ModuleManager.getInstance();
      if (manager != null) {
         manager.writeLater(this.configPath, text, backup, () -> this.sendMessage("Could not save waypoints."));
      } else {
         try {
            ModuleManager.writeAtomically(this.configPath, text, backup);
         } catch (Exception ignored) {
            this.sendMessage("Could not save waypoints.");
         }
      }
   }

   public int changes() {
      return this.changes;
   }

   public List<WaypointsModule.Shown> getVisibleWorldWaypoints() {
      return !this.isInGame() ? List.of() : this.visibleCache.get(false, this::findVisibleWorldWaypoints);
   }

   private List<WaypointsModule.Shown> findVisibleWorldWaypoints() {
      String dimension = this.currentDimension();
      String world = this.currentWorld();
      String oldKey = this.nameKey();
      String place = world + "|" + dimension;
      if (!place.equals(this.labelsPlace)) {
         this.labelsPlace = place;
         this.labels.clear();
      }

      boolean across = this.otherDimension.getValue();
      List<WaypointsModule.Shown> shown = new ArrayList<>();

      for (WaypointsModule.Waypoint waypoint : this.waypoints) {
         if (waypoint.enabled && belongs(waypoint, world, oldKey)) {
            String at = normalizeDimension(waypoint.dimension);
            int x = waypoint.blockX();
            int y = waypoint.blockY();
            int z = waypoint.blockZ();
            if (at.equals(dimension)) {
               shown.add(new WaypointsModule.Shown(waypoint, x, y, z, null, waypoint.outlined()));
            } else if (across && "the_nether".equals(dimension) && "overworld".equals(at)) {
               shown.add(new WaypointsModule.Shown(waypoint, Math.floorDiv(x, 8), y, Math.floorDiv(z, 8), " (overworld)", false));
            } else if (across && "overworld".equals(dimension) && "the_nether".equals(at)) {
               shown.add(new WaypointsModule.Shown(waypoint, x * 8, y, z * 8, " (nether)", false));
            }
         }
      }

      double px = mc.player.getX();
      double py = mc.player.getY();
      double pz = mc.player.getZ();
      shown.sort(Comparator.comparingDouble(onex -> onex.distanceSquared(px, py, pz)));
      if (shown.size() > 64) {
         shown = new ArrayList<>(shown.subList(0, 64));
      }

      if (!this.throughBlocks.getValue()) {
         Vec3 eye = mc.player.getEyePosition();

         for (WaypointsModule.Shown one : shown) {
            one.hidden = this.blocked(eye, one);
         }
      }

      return List.copyOf(shown);
   }

   private boolean blocked(Vec3 eye, WaypointsModule.Shown shown) {
      Vec3 spot = new Vec3(shown.x + 0.5, shown.y + 1.3, shown.z + 0.5);
      if (eye.distanceToSqr(spot) > 36864.0) {
         return false;
      }

      try {
         BlockHitResult hit = mc.level.clip(new ClipContext(eye, spot, Block.VISUAL, Fluid.NONE, mc.player));
         if (hit != null && hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            BlockPos at = hit.getBlockPos();
            return at.getX() != shown.x || at.getZ() != shown.z || at.getY() != shown.y && at.getY() != shown.y + 1;
         } else {
            return false;
         }
      } catch (RuntimeException e) {
         return false;
      }
   }

   public float labelScale() {
      return this.labelSize.getFloatValue() / 100.0F;
   }

   public WaypointsModule.WorldLabel worldLabel(WaypointsModule.Shown shown) {
      WaypointsModule.Waypoint waypoint = shown.waypoint;
      long metres = this.showDistance.getValue() ? Math.round(this.distanceToPlayer(shown)) : -1L;
      boolean coordinates = this.showCoordinates.getValue();
      int textColor = this.getHudAppearance().textColor() & 16777215;
      WaypointsModule.WorldLabel label = this.labels.get(waypoint.id);
      if (label != null
         && label.metres == metres
         && label.coordinates == coordinates
         && label.textColor == textColor
         && Objects.equals(label.suffix, shown.suffix)) {
         return label;
      }

      int soft = soften(textColor);
      MutableComponent text = Component.literal("◆ ").withColor(waypoint.color & 16777215).append(Component.literal(waypoint.name).withColor(textColor));
      if (shown.suffix != null) {
         text.append(Component.literal(shown.suffix).withColor(soft));
      }

      if (metres >= 0L) {
         text.append(Component.literal("  " + metres + "m").withColor(soft));
      }

      if (coordinates) {
         text.append(Component.literal(String.format(Locale.ROOT, "  [%d, %d, %d]", shown.x, shown.y, shown.z)).withColor(soft));
      }

      label = new WaypointsModule.WorldLabel(text.getVisualOrderText(), mc.font.width(text), metres, coordinates, textColor, shown.suffix);
      if (this.labels.size() >= 128) {
         this.labels.clear();
      }

      this.labels.put(waypoint.id, label);
      return label;
   }

   private static int soften(int rgb) {
      int r = (rgb >> 16 & 0xFF) * 3 / 4;
      int g = (rgb >> 8 & 0xFF) * 3 / 4;
      int b = (rgb & 0xFF) * 3 / 4;
      return r << 16 | g << 8 | b;
   }

   public double distanceToPlayer(WaypointsModule.Shown shown) {
      return mc.player == null ? 0.0 : Math.sqrt(shown.distanceSquared(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
   }

   @Override
   public boolean isHudVisible() {
      return false;
   }

   public static String cleanName(String name) {
      String cleaned = name == null ? "" : name.trim().replaceAll("\\s+", " ");
      return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
   }

   public static String normalizeDimension(String dimension) {
      String cleaned = dimension == null ? "" : dimension.trim().toLowerCase(Locale.ROOT);
      int separator = cleaned.lastIndexOf(58);
      String path = separator >= 0 ? cleaned.substring(separator + 1) : cleaned;
      return "dimension".equals(path) ? "overworld" : path;
   }

   public static final class Shown {
      public final WaypointsModule.Waypoint waypoint;
      public final int x;
      public final int y;
      public final int z;
      public final String suffix;
      public final boolean outline;
      public boolean hidden;

      private Shown(WaypointsModule.Waypoint waypoint, int x, int y, int z, String suffix, boolean outline) {
         this.waypoint = waypoint;
         this.x = x;
         this.y = y;
         this.z = z;
         this.suffix = suffix;
         this.outline = outline;
      }

      private double distanceSquared(double px, double py, double pz) {
         double dx = this.x + 0.5 - px;
         double dy = this.y + 1.0 - py;
         double dz = this.z + 0.5 - pz;
         return dx * dx + dy * dy + dz * dz;
      }
   }

   public static final class Waypoint {
      public String id;
      public String name;
      public double x;
      public double y;
      public double z;
      public String dimension;
      public String world;
      public int color;
      public boolean enabled;
      public String style;
      public boolean death;

      public Waypoint(String id, String name, double x, double y, double z, String dimension, int color, boolean enabled) {
         this(id, name, x, y, z, dimension, null, color, enabled);
      }

      public Waypoint(String id, String name, double x, double y, double z, String dimension, String world, int color, boolean enabled) {
         this.id = id;
         this.name = name;
         this.x = x;
         this.y = y;
         this.z = z;
         this.dimension = dimension;
         this.world = world;
         this.color = color;
         this.enabled = enabled;
      }

      public int blockX() {
         return (int)Math.floor(this.x);
      }

      public int blockY() {
         return (int)Math.floor(this.y);
      }

      public int blockZ() {
         return (int)Math.floor(this.z);
      }

      public boolean outlined() {
         return "block".equals(this.style);
      }
   }

   public static final class WorldLabel {
      public final FormattedCharSequence text;
      public final int width;
      private final long metres;
      private final boolean coordinates;
      private final int textColor;
      private final String suffix;

      private WorldLabel(FormattedCharSequence text, int width, long metres, boolean coordinates, int textColor, String suffix) {
         this.text = text;
         this.width = width;
         this.metres = metres;
         this.coordinates = coordinates;
         this.textColor = textColor;
         this.suffix = suffix;
      }
   }
}
