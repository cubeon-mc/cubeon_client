package net.cubeonclient.hud.modules.impl.hud;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.layout.HudTextFormat;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.FixedPathPackResources;
import net.minecraft.server.packs.OverlayedPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PackDisplay extends Module {
   private final ColorSetting descriptionColor = this.register(new ColorSetting("description_color", "Pack description color", 170, 170, 170));
   private final BooleanSetting preservePackColors = this.register(new BooleanSetting("preserve_pack_colors", "Keep colors supplied by resource packs", true));
   private static final Logger LOGGER = LoggerFactory.getLogger("CubeOnClient");
   private static final Identifier FALLBACK = Identifier.withDefaultNamespace("textures/misc/unknown_pack.png");
   private static final int PADDING = 6;
   private static final int ICON = 32;
   private static final int GAP = 8;
   private static final int TEXT_WIDTH = 160;
   private static final float TITLE_SCALE = 1.25F;
   private List<PackResources> applied = List.of();
   private final List<PackDisplay.Row> rows = new ArrayList<>();
   private int width = 160;
   private int height = 44;
   private List<PackDisplay.Row> previewRows;
   private int ticksSinceRefresh = 40;
   private static final int REFRESH_TICKS = 40;
   private boolean packsRead;

   @Override
   protected boolean hasLiveHudContent() {
      return !this.rows.isEmpty();
   }

   private List<PackDisplay.Row> displayedRows() {
      if (!this.isHudSample()) {
         return this.rows;
      }

      if (this.previewRows == null) {
         PackDisplay.Row row = new PackDisplay.Row();
         row.title = mc.font.split(Component.literal("Default"), 128);
         row.description = mc.font.split(Component.literal("The default look and feel of Minecraft"), 160);
         row.titleHeight = (int)Math.ceil(row.title.size() * 9 * 1.25F);
         row.height = Math.max(32, row.titleHeight + 3 + row.description.size() * 9);
         this.previewRows = List.of(row);
      }

      return this.previewRows;
   }

   public PackDisplay() {
      super("PackDisplay", "Shows active resource packs", Category.HUD);
   }

   private static boolean visiblePack(PackResources pack) {
      PackSource source = pack.location().source();
      return pack instanceof FixedPathPackResources && source == PackSource.BUILT_IN
         || source == PackSource.SERVER
         || source == PackSource.WORLD
         || (source == PackSource.DEFAULT || source == PackSource.BUILT_IN)
            && (pack instanceof FilePackResources || pack instanceof PathPackResources || pack instanceof OverlayedPackResources);
   }

   @Override
   public void onTick() {
      if (++this.ticksSinceRefresh >= 40 || !this.packsRead) {
         this.ticksSinceRefresh = 0;
         this.refresh();
      }
   }

   private void refresh() {
      if (mc.getResourceManager() != null && mc.font != null) {
         this.packsRead = true;
         LinkedHashMap<PackLocationInfo, PackResources> byLocation = new LinkedHashMap<>();
         mc.getResourceManager().listPacks().filter(PackDisplay::visiblePack).forEach(packx -> byLocation.put(packx.location(), packx));
         List<PackResources> current = List.copyOf(byLocation.values());
         if (!this.applied.equals(current)) {
            this.clearIcons();
            this.applied = current;
            List<PackResources> ordered = new ArrayList<>(current);
            Collections.reverse(ordered);
            this.width = 0;
            this.height = 12;

            for (PackResources pack : ordered) {
               PackDisplay.Row row = new PackDisplay.Row();
               Component description = Component.empty();

               try {
                  PackMetadataSection metadata = (PackMetadataSection)pack.getMetadataSection(PackMetadataSection.CLIENT_TYPE);
                  if (metadata != null) {
                     description = metadata.description();
                  }
               } catch (IOException | RuntimeException e) {
                  LOGGER.debug("Cannot read active pack metadata: {}", pack.packId(), e);
               }

               row.title = mc.font.split(Component.literal(HudTextFormat.white(pack.location().title().getString())), 128);
               row.description = mc.font.split(description, 160);
               row.titleHeight = (int)Math.ceil(row.title.size() * 9 * 1.25F);
               row.height = Math.max(32, row.titleHeight + 3 + row.description.size() * 9);
               int textWidth = 0;

               for (FormattedCharSequence line : row.title) {
                  textWidth = Math.max(textWidth, (int)Math.ceil(mc.font.width(line) * 1.25F));
               }

               for (FormattedCharSequence line : row.description) {
                  textWidth = Math.max(textWidth, mc.font.width(line));
               }

               this.width = Math.max(this.width, 52 + textWidth);
               this.loadIcon(pack, row, this.rows.size());
               if (!this.rows.isEmpty()) {
                  this.height += 8;
               }

               this.height = this.height + row.height;
               this.rows.add(row);
            }
         }
      }
   }

   private void loadIcon(PackResources pack, PackDisplay.Row row, int index) {
      IoSupplier<InputStream> resource = pack.getRootResource(new String[]{"pack.png"});
      if (resource == null) {
         resource = mc.getResourceManager()
            .listPacks()
            .filter(layer -> layer.location().equals(pack.location()))
            .map(layer -> layer.getRootResource(new String[]{"pack.png"}))
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
      }

      if (resource != null) {
         try (InputStream stream = (InputStream)resource.get()) {
            NativeImage image = NativeImage.read(stream);
            row.iconWidth = image.getWidth();
            row.iconHeight = image.getHeight();
            Identifier icon = Identifier.fromNamespaceAndPath("cubeon-client", "active_pack/" + index);
            mc.getTextureManager().register(icon, new DynamicTexture(() -> "HUD resource pack", image));
            row.icon = icon;
         } catch (IOException | RuntimeException e) {
            LOGGER.debug("Cannot read active pack icon: {}", pack.packId(), e);
         }
      }
   }

   private void clearIcons() {
      for (PackDisplay.Row row : this.rows) {
         if (!row.icon.equals(FALLBACK)) {
            mc.getTextureManager().release(row.icon);
         }
      }

      this.rows.clear();
   }

   @Override
   protected void onDisable() {
      this.clearIcons();
      this.applied = List.of();
      this.packsRead = false;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudSample() || this.isInGame()) {
         if (!this.displayedRows().isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.getHudX(), this.getHudY());
            graphics.pose().scale(this.getHudScale(), this.getHudScale());
            this.drawHudPanel(graphics, -5, -4, this.getHudWidth(), this.getHudHeight());
            int y = 2;

            for (PackDisplay.Row row : this.displayedRows()) {
               graphics.blit(RenderPipelines.GUI_TEXTURED, row.icon, 1, y, 0.0F, 0.0F, 32, 32, row.iconWidth, row.iconHeight, row.iconWidth, row.iconHeight);
               int textX = 41;
               graphics.pose().pushMatrix();
               graphics.pose().translate(textX, y);
               graphics.pose().scale(1.25F, 1.25F);

               for (int i = 0; i < row.title.size(); i++) {
                  this.drawHudLabel(
                     graphics,
                     this.preservePackColors.getValue() ? row.title.get(i) : CubeOnUI.hudTextColor(row.title.get(i), this.getHudAppearance().textColor()),
                     0,
                     i * 9,
                     this.getHudAppearance().textColor()
                  );
               }

               graphics.pose().popMatrix();

               for (int i = 0; i < row.description.size(); i++) {
                  this.drawHudLabel(
                     graphics,
                     this.preservePackColors.getValue()
                        ? row.description.get(i)
                        : CubeOnUI.hudTextColor(row.description.get(i), this.descriptionColor.getRGB()),
                     textX,
                     y + row.titleHeight + 3 + i * 9,
                     this.descriptionColor.getRGB()
                  );
               }

               y += row.height + 8;
            }

            graphics.pose().popMatrix();
         }
      }
   }

   @Override
   public int getHudWidth() {
      return this.isHudSample() ? 212 : this.width;
   }

   @Override
   public int getHudHeight() {
      return this.isHudSample() ? 12 + this.displayedRows().getFirst().height : this.height;
   }

   private static final class Row {
      List<FormattedCharSequence> title;
      List<FormattedCharSequence> description;
      Identifier icon = PackDisplay.FALLBACK;
      int iconWidth = 32;
      int iconHeight = 32;
      int titleHeight;
      int height;
   }
}
