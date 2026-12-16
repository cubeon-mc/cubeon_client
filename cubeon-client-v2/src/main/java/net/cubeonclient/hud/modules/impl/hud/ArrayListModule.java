package net.cubeonclient.hud.modules.impl.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.CubeOnFonts;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ArrayListModule extends Module {
   private final ModeSetting sortMode = this.register(new ModeSetting("sort_mode", "Sort order", "length", new String[]{"length", "alphabetical"}));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private final HudTextCache<List<Module>> listCache = new HudTextCache<>(250L);
   private List<Module> namedList;
   private Class<?> namedScreen;
   private int namedGuiScale;
   private List<Component> names = List.of();
   private int widestName;

   public ArrayListModule() {
      super("ArrayList", "List of active modules", Category.HUD);
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
         List<Component> shownNames = this.names();
         if (!shownNames.isEmpty()) {
            int x = this.getHudX();
            int y = this.getHudY();
            float scale = this.getHudScale();
            graphics.pose().pushMatrix();
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-x, -y);
            int index = 0;
            int rowsPerColumn = this.hudListRows();
            int rowHeight = this.rowHeight();
            int columnWidth = this.getHudWidth() / this.columns();
            if (this.background.getValue()) {
               this.drawHudPanel(graphics, x - 5, y - 4, this.getHudWidth(), this.getHudHeight());
            }

            for (Component name : shownNames) {
               int columnX = x + index / rowsPerColumn * columnWidth;
               int lineY = y + index++ % rowsPerColumn * rowHeight;
               this.drawHudLabel(graphics, name, columnX, lineY, this.getHudAppearance().textColor());
            }

            graphics.pose().popMatrix();
         }
      }
   }

   @Override
   public int getHudWidth() {
      this.names();
      return (this.widestName + 16) * this.columns();
   }

   @Override
   public int getHudHeight() {
      List<Module> enabledModules = this.displayedModules();
      return Math.max(1, Math.min(this.hudListRows(), enabledModules.size())) * this.rowHeight() + 5;
   }

   private int rowHeight() {
      return 9 + 4;
   }

   private int columns() {
      return Math.max(1, (int)Math.ceil((double)this.displayedModules().size() / this.hudListRows()));
   }

   private List<Module> displayedModules() {
      return this.listCache.get(this.isHudSample(), this::buildList);
   }

   private List<Component> names() {
      List<Module> list = this.displayedModules();
      Screen screen = mc.gui.screen();
      Class<?> screenClass = screen == null ? null : screen.getClass();
      int guiScale = mc.getWindow().getGuiScale();
      if (list != this.namedList || screenClass != this.namedScreen || guiScale != this.namedGuiScale) {
         this.namedList = list;
         this.namedScreen = screenClass;
         this.namedGuiScale = guiScale;
         List<Component> made = new ArrayList<>(list.size());
         int widest = 0;

         for (Module module : list) {
            Component name = CubeOnFonts.moduleName(module.getDisplayName());
            made.add(name);
            widest = Math.max(widest, mc.font.width(name));
         }

         this.names = made;
         this.widestName = widest;
      }

      return this.names;
   }

   private static boolean listed(Module module) {
      return module.isEnabled() && !ModuleManager.getInstance().isOnByDefault(module);
   }

   @Override
   public boolean hasHudContent() {
      return this.isHudPreview() || !this.displayedModules().isEmpty();
   }

   @Override
   protected boolean hasLiveHudContent() {
      for (Module module : ModuleManager.getInstance().getModules()) {
         if (module != this && listed(module)) {
            return true;
         }
      }

      return false;
   }

   private List<Module> buildList() {
      boolean sample = this.isHudSample();
      List<Module> list = ModuleManager.getInstance()
         .getModules()
         .stream()
         .filter(m -> m != this)
         .filter(m -> sample ? List.of("FPS", "ArmorHUD", "ServerInfo").contains(m.getName()) : listed(m))
         .collect(Collectors.toList());
      if (this.sortMode.is("length")) {
         Map<Module, Integer> widths = new HashMap<>();

         for (Module module : list) {
            widths.put(module, mc.font.width(CubeOnFonts.moduleName(module.getDisplayName())));
         }

         list.sort((a, b) -> widths.get(b) - widths.get(a));
      } else {
         list.sort(Comparator.comparing(Module::getDisplayName));
      }

      return list;
   }
}
