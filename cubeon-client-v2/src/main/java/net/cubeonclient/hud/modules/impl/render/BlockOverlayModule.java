package net.cubeonclient.hud.modules.impl.render;

import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.HudSampleItems;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class BlockOverlayModule extends Module {
   private static final int ACCENT = 0xFF46BA34;
   private static final int OLD_ACCENT = 0xE98A1E;
   private final ColorSetting overlayColor = this.register(new ColorSetting("color", "Overlay color", ACCENT));
   private final ColorSetting outlineColor = this.register(new ColorSetting("outline_color", "Outline color", ACCENT));
   private final NumberSetting fillTransparency = this.register(
      new NumberSetting("fill_transparency", "Fill opacity: 0 is invisible and 255 is fully opaque", 48.0, 0.0, 255.0, 1.0)
   );
   private final NumberSetting outlineTransparency = this.register(
      new NumberSetting("outline_transparency", "Border opacity: 0 is invisible and 255 is fully opaque", 220.0, 0.0, 255.0, 1.0)
   );
   private final BooleanSetting showOutline = this.register(new BooleanSetting("show_outline", "Show outline", true));
   private final BooleanSetting showFill = this.register(new BooleanSetting("show_fill", "Show filled overlay", true));
   private final NumberSetting outlineWidth = this.register(new NumberSetting("outline_width", "Outline thickness", 2.0, 1.0, 5.0, 0.5));
   private final NumberSetting expandAmount = this.register(new NumberSetting("expand", "Expand overlay (prevents z-fighting)", 0.002, 0.0, 0.01, 0.001));
   private final BooleanSetting showHud = this.register(new BooleanSetting("show_hud", "Show block info HUD", true));
   private final BooleanSetting showIcon = this.register(new BooleanSetting("show_icon", "Show block icon", true));
   private final BooleanSetting showBlockName = this.register(new BooleanSetting("show_name", "Show block name", true));
   private final BooleanSetting showModName = this.register(new BooleanSetting("show_mod", "Show mod/namespace", false));
   private final BooleanSetting showCoords = this.register(new BooleanSetting("show_coords", "Show block coordinates", false));
   private final BooleanSetting hudBackground = this.register(new BooleanSetting("hud_background", "Show HUD background", true));
   private final ColorSetting hudBgColor = this.register(new ColorSetting("hud_bg_color", "HUD background color", 22, 22, 22, 153));
   private final NumberSetting hudBgOpacity = this.register(new NumberSetting("hud_bg_opacity", "HUD background opacity", 153.0, 0.0, 255.0, 1.0));
   private final ColorSetting hudModColor = this.register(new ColorSetting("hud_mod_color", "Mod name color", 255, 255, 255, 255));
   private final ModeSetting hudPosition = this.register(
      new ModeSetting(
         "hud_position",
         "HUD position",
         "Custom",
         new String[]{"Custom", "Top Center", "Top Left", "Top Right", "Bottom Center", "Bottom Left", "Bottom Right"}
      )
   );
   private final NumberSetting hudOffsetX = this.register(new NumberSetting("hud_offset_x", "HUD X offset", 0.0, -500.0, 500.0, 1.0));
   private final NumberSetting hudOffsetY = this.register(new NumberSetting("hud_offset_y", "HUD Y offset", 50.0, -500.0, 500.0, 1.0));
   private String cachedBlockName = "";
   private String cachedModName = "";
   private BlockPos cachedBlockPos = null;
   private BlockState cachedBlockState = null;
   private ItemStack cachedItemStack = ItemStack.EMPTY;

   public BlockOverlayModule() {
      super("Block Overlay", "Highlights the block you're looking at with optional WAILA-like HUD", Category.RENDER);
      this.fillTransparency.visibleWhen(this.showFill::isEnabled);
      this.outlineTransparency.visibleWhen(this.showOutline::isEnabled);
      this.showIcon.visibleWhen(this.showHud::getValue);
      this.showBlockName.visibleWhen(this.showHud::getValue);
      this.showModName.visibleWhen(this.showHud::getValue);
      this.showCoords.visibleWhen(this.showHud::getValue);
      this.hudPosition.visibleWhen(this.showHud::getValue);
      this.hudModColor.visibleWhen(() -> this.showHud.getValue() && this.showModName.getValue());
      this.hudOffsetX.visibleWhen(() -> this.showHud.getValue() && !this.hudPosition.is("Custom"));
      this.hudOffsetY.visibleWhen(() -> this.showHud.getValue() && !this.hudPosition.is("Custom"));
   }

   private boolean aimingAtBlock() {
      return this.isInGame() && mc.hitResult != null && mc.hitResult.getType() == Type.BLOCK;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.hasInfoContent()) {
         if (this.isHudPreview() && !this.aimingAtBlock()) {
            this.renderInfo(graphics, new BlockPos(128, 64, -256), HudSampleItems.stack(Items.GRASS_BLOCK, 0), "Grass Block", "Minecraft");
         } else if (this.isHudPreview() || this.isInGame() && this.showHud.getValue()) {
            if (this.aimingAtBlock()) {
               BlockHitResult blockHit = (BlockHitResult)mc.hitResult;
               BlockPos blockPos = blockHit.getBlockPos();
               BlockState blockState = mc.level.getBlockState(blockPos);
               Block block = blockState.getBlock();
               if (!blockPos.equals(this.cachedBlockPos) || blockState != this.cachedBlockState) {
                  this.cachedBlockPos = blockPos;
                  this.cachedBlockState = blockState;
                  this.cachedItemStack = new ItemStack(block.asItem());
                  this.cachedBlockName = block.getName().getString();
                  Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
                  String namespace = blockId.getNamespace();
                  this.cachedModName = this.formatModName(namespace);
               }

               this.renderInfo(graphics, blockPos, this.cachedItemStack, this.cachedBlockName, this.cachedModName);
            }
         }
      }
   }

   private void renderInfo(GuiGraphicsExtractor graphics, BlockPos blockPos, ItemStack cachedItemStack, String cachedBlockName, String cachedModName) {
      int padding = 6;
      int iconSize = this.showIcon.getValue() ? 16 : 0;
      int iconPadding = this.showIcon.getValue() ? 4 : 0;
      int textHeight = 0;
      int maxTextWidth = 0;
      if (this.showBlockName.getValue()) {
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(cachedBlockName));
         textHeight += 10;
      }

      if (this.showModName.getValue()) {
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(cachedModName));
         textHeight += 10;
      }

      String coordsText = this.showCoords.getValue() ? coordsText(blockPos) : "";
      if (this.showCoords.getValue()) {
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(coordsText));
         textHeight += 10;
      }

      int hudWidth = padding * 2 + iconSize + iconPadding + maxTextWidth;
      int hudHeight = padding * 2 + Math.max(iconSize, textHeight);
      int x = this.getHudX();
      int y = this.getHudY();
      float scale = this.getHudScale();
      graphics.pose().pushMatrix();
      graphics.pose().translate(x, y);
      graphics.pose().scale(scale, scale);
      graphics.pose().translate(-x, -y);
      if (this.hudBackground.getValue()) {
         int backgroundColor = this.hudBgOpacity.getIntValue() << 24 | this.hudBgColor.getRGB() & 16777215;
         CubeOnUI.hudPanelColored(graphics, x, y, hudWidth, hudHeight, backgroundColor);
      }

      int contentX = x + padding;
      int contentY = y + padding;
      if (this.showIcon.getValue() && !cachedItemStack.isEmpty()) {
         if (Fx.itemsVisible()) {
            graphics.item(cachedItemStack, contentX, contentY);
         }

         contentX += iconSize + iconPadding;
      }

      if (this.showIcon.getValue() && textHeight < iconSize) {
         contentY += (iconSize - textHeight) / 2;
      }

      if (this.showBlockName.getValue()) {
         this.drawHudLabel(graphics, cachedBlockName, contentX, contentY, this.getHudAppearance().textColor());
         contentY += 10;
      }

      if (this.showModName.getValue()) {
         this.drawHudLabel(graphics, cachedModName, contentX, contentY, this.hudModColor.getRGB());
         contentY += 10;
      }

      if (this.showCoords.getValue()) {
         this.drawHudLabel(graphics, coordsText, contentX, contentY, this.getHudAppearance().textColor());
      }

      graphics.pose().popMatrix();
   }

   @Override
   public int getHudX() {
      if (!this.isHudPreviewPanel() && this.hudPosition != null && !this.hudPosition.is("Custom") && this.hasViewport()) {
         String position = this.hudPosition.getValue();
         int width = Math.round(this.getHudWidth() * this.getHudScale());
         int x = position.endsWith("Left") ? 10 : (position.endsWith("Right") ? DisplaySpace.width() - width - 10 : (DisplaySpace.width() - width) / 2);
         return x + this.hudOffsetX.getIntValue();
      } else {
         return super.getHudX();
      }
   }

   @Override
   public int getHudY() {
      if (!this.isHudPreviewPanel() && this.hudPosition != null && !this.hudPosition.is("Custom") && this.hasViewport()) {
         String position = this.hudPosition.getValue();
         int y = position.startsWith("Bottom")
            ? DisplaySpace.height() - Math.round(this.getHudHeight() * this.getHudScale()) - (position.endsWith("Center") ? 60 : 10)
            : 10;
         return y + this.hudOffsetY.getIntValue();
      } else {
         return super.getHudY();
      }
   }

   private static String coordsText(BlockPos pos) {
      return "X: " + pos.getX() + "  Y: " + pos.getY() + "  Z: " + pos.getZ();
   }

   private String formatModName(String namespace) {
      if (namespace.equals("minecraft")) {
         return "Minecraft";
      }

      String[] parts = namespace.split("_");
      StringBuilder formatted = new StringBuilder();

      for (String part : parts) {
         if (!part.isEmpty()) {
            formatted.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
         }
      }

      return formatted.toString().trim();
   }

   @Override
   public int getHudWidth() {
      int padding = 6;
      int iconSize = this.showIcon.getValue() ? 16 : 0;
      int iconPadding = this.showIcon.getValue() ? 4 : 0;
      int maxTextWidth = 0;
      boolean sample = this.isHudPreview() && !this.aimingAtBlock();
      String blockName = sample ? "Grass Block" : (this.cachedBlockName.isEmpty() ? "Block Name" : this.cachedBlockName);
      String modName = sample ? "Minecraft" : (this.cachedModName.isEmpty() ? "Minecraft" : this.cachedModName);
      if (this.showBlockName.getValue()) {
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(blockName));
      }

      if (this.showModName.getValue()) {
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(modName));
      }

      if (this.showCoords.getValue()) {
         String coordsText = sample ? "X: 128  Y: 64  Z: -256" : (this.cachedBlockPos != null ? coordsText(this.cachedBlockPos) : "X: 000  Y: 00  Z: 000");
         maxTextWidth = Math.max(maxTextWidth, mc.font.width(coordsText));
      }

      return padding * 2 + iconSize + iconPadding + maxTextWidth;
   }

   @Override
   public int getHudHeight() {
      int padding = 6;
      int iconSize = this.showIcon.getValue() ? 16 : 0;
      int textHeight = 0;
      if (this.showBlockName.getValue()) {
         textHeight += 10;
      }

      if (this.showModName.getValue()) {
         textHeight += 10;
      }

      if (this.showCoords.getValue()) {
         textHeight += 10;
      }

      return padding * 2 + Math.max(iconSize, textHeight);
   }

   public int getOverlayColorARGB() {
      int rgb = this.overlayColor.getRGB() & 0xFFFFFF;
      int alpha = this.fillTransparency.getValue().intValue();
      return alpha << 24 | rgb;
   }

   public void migrateDefaultColors() {
      migrateDefaultColor(this.overlayColor);
      migrateDefaultColor(this.outlineColor);
   }

   private static void migrateDefaultColor(ColorSetting setting) {
      if ((setting.getRGB() & 0xFFFFFF) == OLD_ACCENT) {
         setting.setRGB((ACCENT >> 16) & 255, (ACCENT >> 8) & 255, ACCENT & 255);
      }
   }

   public int getOutlineColorARGB() {
      int rgb = this.outlineColor.getRGB() & 0xFFFFFF;
      int alpha = this.outlineTransparency.getValue().intValue();
      return alpha << 24 | rgb;
   }

   public boolean shouldShowOutline() {
      return this.showOutline.getValue();
   }

   public boolean shouldShowFill() {
      return this.showFill.getValue();
   }

   public float getOutlineWidth() {
      return this.outlineWidth.getFloatValue();
   }

   public double getExpandAmount() {
      return this.expandAmount.getValue();
   }

   private boolean hasInfoContent() {
      return this.showIcon.getValue() || this.showBlockName.getValue() || this.showModName.getValue() || this.showCoords.getValue();
   }

   @Override
   public boolean isHudVisible() {
      return this.showHud.getValue() && this.hasInfoContent();
   }

   public boolean isHudEnabled() {
      return this.showHud.getValue() && this.hasInfoContent();
   }

   public boolean isCustomPosition() {
      return this.hudPosition.is("Custom");
   }

   @Override
   public void setHudPosition(int x, int y) {
      super.setHudPosition(x, y);
      if (!this.hudPosition.is("Custom")) {
         this.hudPosition.setValue("Custom");
      }
   }
}
