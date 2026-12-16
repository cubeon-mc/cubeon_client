package net.cubeonclient.hud.modules.impl.render;

import com.cubeon.client.TabLogo;
import com.cubeon.client.ui.ClientUi;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.cubeonclient.hud.core.GameplayInput;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.KeybindSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.cubeonclient.hud.network.CubeOnUserCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;

public class NametagIconModule extends Module {
   private static NametagIconModule instance;
   public static boolean inventoryPreview;
   private final BooleanSetting showPing = this.register(new BooleanSetting("show_ping", "Show latency beside names", true));
   private final BooleanSetting ownPing = this.register(new BooleanSetting("own_ping", "Show your latency", true));
   private final BooleanSetting otherPing = this.register(new BooleanSetting("other_ping", "Show other players' latency", true));
   private static final Int2ObjectOpenHashMap<NametagIconModule.HeadTag> HEAD_TAGS = new Int2ObjectOpenHashMap<>();
   private static final int MAX_HEAD_TAGS = 512;
   private static final Component CUBEON_ICON = TabLogo.icon();
   private static int headTagsLevel;
   private static final Map<Integer, Component> PING_SUFFIXES = new HashMap<>();
   private final BooleanSetting showAboveHead = this.register(new BooleanSetting("show_above_head", "Show icon above players' heads", true));
   private final BooleanSetting showInTabList = this.register(new BooleanSetting("show_in_tab_list", "Show icon in the TAB player list", true));
   private final BooleanSetting ownEnabled = this.register(new BooleanSetting("own_enabled", "Show your own nametag", true));
   private final BooleanSetting ownThirdPerson = this.register(new BooleanSetting("own_third_person", "Show your nametag in both F5 views", true));
   private final BooleanSetting ownInventory = this.register(new BooleanSetting("own_inventory", "Show your nametag above the inventory preview", true));
   private final BooleanSetting ownMenus = this.register(new BooleanSetting("own_menus", "Keep your world nametag visible behind menus", true));
   private final KeybindSetting ownKey = this.register(new KeybindSetting("own_key", "Toggle your own nametag independently", 0));
   private final NumberSetting ownModifiers = this.register(new NumberSetting("own_modifiers", "Migrated binding modifiers", 0.0, 0.0, 7.0, 1.0));
   private boolean ownKeyDown;

   public static Component withIcon(Component name) {
      return Component.empty().append(CUBEON_ICON).append(" ").append(name);
   }

   private static int shownLatency(Player player) {
      if (instance != null && instance.isEnabled() && instance.showPing.getValue()) {
         Minecraft client = Minecraft.getInstance();
         if ((player == client.player ? instance.ownPing : instance.otherPing).getValue() && client.getConnection() != null) {
            PlayerInfo info = client.getConnection().getPlayerInfo(player.getUUID());
            return info == null ? 0 : Math.max(0, info.getLatency());
         } else {
            return 0;
         }
      } else {
         return 0;
      }
   }

   public static Component headTag(Component name, Player player) {
      if (name != null && player != null) {
         int latency = shownLatency(player);
         boolean icon = shouldShowAboveHead()
            && CubeOnUserCache.getInstance().isCubeOnClientUser(player.getUUID(), player.getGameProfile().name());
         if (latency <= 0 && !icon) {
            return name;
         }

         int level = System.identityHashCode(Minecraft.getInstance().level);
         if (level != headTagsLevel || HEAD_TAGS.size() > MAX_HEAD_TAGS) {
            HEAD_TAGS.clear();
            headTagsLevel = level;
         }

         NametagIconModule.HeadTag tag = HEAD_TAGS.get(player.getId());
         if (tag == null) {
            tag = new NametagIconModule.HeadTag();
            HEAD_TAGS.put(player.getId(), tag);
         } else if (tag.latency == latency && tag.icon == icon && tag.name.equals(name)) {
            return tag.built;
         }

         Component built = latency > 0 ? name.copy().append(pingSuffix(latency)) : name;
         if (icon) {
            built = withIcon(built);
         }

         tag.name = name;
         tag.latency = latency;
         tag.icon = icon;
         tag.built = built;
         return built;
      } else {
         return name;
      }
   }

   private static Component pingSuffix(int latency) {
      Component suffix = PING_SUFFIXES.get(latency);
      if (suffix == null) {
         if (PING_SUFFIXES.size() > 512) {
            PING_SUFFIXES.clear();
         }

         suffix = Component.literal(" [" + latency + "ms]").withStyle(Style.EMPTY.withColor(ClientUi.DIM & 0xFFFFFF));
         PING_SUFFIXES.put(latency, suffix);
      }

      return suffix;
   }

   public static boolean showInThirdPerson() {
      return !inventoryPreview && instance != null && instance.isEnabled() && instance.ownEnabled.getValue() && instance.ownThirdPerson.getValue();
   }

   public static boolean showInInventory() {
      return instance != null && instance.isEnabled() && instance.ownEnabled.getValue() && instance.ownInventory.getValue();
   }

   public static boolean showWhileMenusOpen() {
      return instance != null && instance.ownMenus.getValue();
   }

   @Override
   public void onTick() {
      boolean down = GameplayInput.isKeyDown(this.ownKey.getKey());
      int held = GameplayInput.heldModifiers();
      int mods = 0;
      if ((held & 3) != 0) {
         mods |= 1;
      }

      if ((held & 192) != 0) {
         mods |= 2;
      }

      if ((held & 768) != 0) {
         mods |= 4;
      }

      int wanted = this.ownModifiers.getIntValue();
      down &= (mods & wanted) == wanted;
      if (down && !this.ownKeyDown) {
         this.ownEnabled.setValue(!this.ownEnabled.getValue());
         ModuleManager.getInstance().requestSave();
      }

      this.ownKeyDown = down;
   }

   public NametagIconModule() {
      super("NametagIcon", "Show the Cubeon logo beside known Cubeon players", Category.RENDER);
      instance = this;
      this.showPing.setDisplayName("Show Ping");
      this.ownPing.setDisplayName("Show Own Ping");
      this.otherPing.setDisplayName("Show Other Players' Ping");
      this.ownPing.visibleWhen(this.showPing::getValue);
      this.otherPing.visibleWhen(this.showPing::getValue);
      this.ownEnabled.setDisplayName("Show Own Nametag");
      this.ownThirdPerson.setDisplayName("Show In Third Person");
      this.ownInventory.setDisplayName("Show In Inventory");
      this.ownMenus.setDisplayName("Show While Menus Are Open");
      this.ownKey.setDisplayName("Toggle Own Nametag Keybind");
      this.ownModifiers.visibleWhen(() -> false);
      this.setEnabled(true);
   }

   public static boolean shouldShowAboveHead() {
      return instance != null && instance.isEnabled() && instance.showAboveHead.isEnabled();
   }

   public static boolean shouldShowInTabList() {
      return instance != null && instance.isEnabled() && instance.showInTabList.isEnabled();
   }

   private static final class HeadTag {
      Component name;
      int latency;
      boolean icon;
      Component built;
   }
}
