package net.cubeonclient.hud.modules.impl.hud;

import com.cubeon.client.ui.ClientUi;
import java.util.ArrayList;
import java.util.List;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.HudSampleItems;
import net.cubeonclient.hud.layout.DefaultHudLayout;
import net.cubeonclient.hud.layout.HudTextFormat;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ModeSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorHUD extends Module {
   private final BooleanSetting showDurability = this.register(new BooleanSetting("show_durability", "Show durability values", true));
   private final ModeSetting displayMode = this.register(
      new ModeSetting("display_mode", "Durability display format", "value", new String[]{"value", "percentage", "both"})
   );
   private final BooleanSetting horizontal = this.register(new BooleanSetting("horizontal", "Horizontal layout", false));
   private final BooleanSetting showMainHand = this.register(new BooleanSetting("show_main_hand", "Show the item in your main hand", true));
   private final BooleanSetting showOffHand = this.register(new BooleanSetting("show_off_hand", "Show the item in your off hand", true));
   private final BooleanSetting background = this.register(new BooleanSetting("background", "Show background", true));
   private List<ItemStack> sampleItems;
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };
   private static final int LOW_COLOR = ClientUi.DIM;
   private static final int CRITICAL_COLOR = -43691;
   private final HudTextCache<List<ItemStack>> liveCache = new HudTextCache<>();
   private final HudTextCache<ArmorHUD.Layout> layoutCache = new HudTextCache<>();

   public ArmorHUD() {
      super("ArmorHUD", "Shows equipped armor with durability", Category.HUD);
      this.displayMode.visibleWhen(this.showDurability::getValue);
   }

   private List<ItemStack> live() {
      return this.liveCache.get(false, this::readLive);
   }

   private List<ItemStack> readLive() {
      List<ItemStack> items = new ArrayList<>();

      for (EquipmentSlot slot : SLOTS) {
         items.add(mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(slot));
      }

      return items;
   }

   private List<ItemStack> sampleItems() {
      if (this.sampleItems == null) {
         this.sampleItems = List.of(
            HudSampleItems.stack(Items.DIAMOND_HELMET, 363),
            HudSampleItems.stack(Items.DIAMOND_CHESTPLATE, 528),
            HudSampleItems.stack(Items.DIAMOND_LEGGINGS, 495),
            HudSampleItems.stack(Items.DIAMOND_BOOTS, 429),
            HudSampleItems.stack(Items.DIAMOND_SWORD, 1561),
            HudSampleItems.stack(Items.SHIELD, 336)
         );
      }

      return this.sampleItems;
   }

   public List<ItemStack> classicItems(boolean preview) {
      List<ItemStack> equipped = this.live();
      if (preview) {
         for (int i = 0; i < 4; i++) {
            if (wears(equipped.get(i))) return equipped;
         }
         return this.sampleItems();
      }
      return equipped;
   }

   public String classicLabel(ItemStack stack) {
      return this.showDurability.getValue() ? this.label(stack) : "";
   }

   public String classicLabelWidthSample() {
      return this.showDurability.getValue() ? this.widestUsualLabel() : "";
   }

   private ArmorHUD.Layout layout() {
      return this.layoutCache.get(this.isHudSample(), this::buildLayout);
   }

   private ArmorHUD.Layout buildLayout() {
      ArmorHUD.Layout layout = new ArmorHUD.Layout();
      layout.items = this.isHudSample() ? this.sampleItems() : this.live();
      layout.any = this.anyShown(layout.items);
      layout.horizontal = this.horizontal.getValue();
      boolean durability = this.showDurability.getValue();
      int textWidth = durability ? mc.font.width(this.widestUsualLabel()) : 0;

      for (int i = 0; i < SLOTS.length; i++) {
         if (this.shows(i)) {
            layout.shown[layout.count++] = i;
            ItemStack stack = layout.items.get(i);
            layout.labels[i] = durability ? this.label(stack) : "";
            layout.labelWidths[i] = mc.font.width(layout.labels[i]);
            layout.colors[i] = this.labelColor(stack);
            textWidth = Math.max(textWidth, layout.labelWidths[i]);
         }
      }

      layout.cell = Math.max(16, textWidth) + 6;
      layout.width = layout.horizontal ? layout.count * layout.cell + 4 : (durability ? 32 + textWidth : 26);
      layout.height = layout.horizontal ? 24 + (durability ? 9 + 3 : 0) : layout.count * 22 + 2;
      return layout;
   }

   private String widestUsualLabel() {
      String mode = this.displayMode.getValue();
      if ("percentage".equals(mode)) {
         return "100.00%";
      } else {
         return "both".equals(mode) ? "0000 (100.00%)" : "0000";
      }
   }

   private static boolean wears(ItemStack stack) {
      return !stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0;
   }

   private boolean shows(int slot) {
      if (SLOTS[slot] == EquipmentSlot.MAINHAND) {
         return this.showMainHand.getValue();
      } else {
         return SLOTS[slot] == EquipmentSlot.OFFHAND ? this.showOffHand.getValue() : true;
      }
   }

   private boolean anyShown(List<ItemStack> items) {
      for (int i = 0; i < SLOTS.length; i++) {
         if (this.shows(i) && !items.get(i).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private String label(ItemStack stack) {
      if (stack.isEmpty()) {
         return "";
      } else if (wears(stack)) {
         int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
         return HudTextFormat.durability(remaining, stack.getMaxDamage(), this.displayMode.getValue());
      } else {
         return stack.getCount() > 1 ? Integer.toString(stack.getCount()) : "";
      }
   }

   private int labelColor(ItemStack stack) {
      int textColor = this.getHudAppearance().textColor();
      int alpha = textColor & 0xFF000000;
      if (wears(stack)) {
         float left = (float)(stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
         if (left < 0.1F) {
            return alpha | (CRITICAL_COLOR & 0xFFFFFF);
         }

         if (left < 0.25F) {
            return alpha | (LOW_COLOR & 0xFFFFFF);
         }
      }

      return textColor;
   }

   @Override
   public boolean hasHudContent() {
      return this.isHudPreview() || this.isHudEditing() || this.anyShown(this.live());
   }

   @Override
   protected boolean hasLiveHudContent() {
      return this.anyShown(this.live());
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      ArmorHUD.Layout layout = this.layout();
      if (layout.any) {
         int x = this.getHudX();
         int y = this.getHudY();
         float scale = this.getHudScale();
         if (layout.horizontal && this.usesDefaultHudPosition() && !this.isHudPreviewPanel()) {
            DefaultHudLayout.noteArmorStrip((int)Math.ceil(this.getHudVisibleHeight() * scale));
         }

         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(scale, scale);
         graphics.pose().translate(-x, -y);
         if (this.background.getValue()) {
            this.drawHudPanel(graphics, x - 5, y - 4, layout.width, layout.height);
         }

         int cell = layout.cell;

         for (int place = 0; place < layout.count; place++) {
            int i = layout.shown[place];
            ItemStack stack = layout.items.get(i);
            if (!stack.isEmpty()) {
               int itemX = layout.horizontal ? x + place * cell + (cell - 22) / 2 : x;
               int itemY = layout.horizontal ? y : y + place * 22;
               if (Fx.itemsVisible()) {
                  graphics.item(stack, itemX, itemY);
               }

               String label = layout.labels[i];
               if (!label.isEmpty()) {
                  int textX = layout.horizontal ? x + place * cell + (cell - 6 - layout.labelWidths[i]) / 2 : x + 22;
                  int textY = layout.horizontal ? y + 19 : itemY + (16 - 9 + 1) / 2;
                  this.drawHudLabel(graphics, label, textX, textY, layout.colors[i]);
               }
            }
         }

         graphics.pose().popMatrix();
      }
   }

   @Override
   public int getHudWidth() {
      return this.layout().width;
   }

   @Override
   public int getHudHeight() {
      return this.layout().height;
   }

   private static final class Layout {
      List<ItemStack> items;
      final String[] labels = new String[ArmorHUD.SLOTS.length];
      final int[] labelWidths = new int[ArmorHUD.SLOTS.length];
      final int[] colors = new int[ArmorHUD.SLOTS.length];
      final int[] shown = new int[ArmorHUD.SLOTS.length];
      int count;
      boolean any;
      boolean horizontal;
      int cell;
      int width;
      int height;
   }
}
