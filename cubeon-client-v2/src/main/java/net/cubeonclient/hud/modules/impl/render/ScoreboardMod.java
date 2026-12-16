package net.cubeonclient.hud.modules.impl.render;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.layout.DefaultHudLayout;
import net.cubeonclient.hud.layout.SidebarLayout;
import net.cubeonclient.hud.modules.Category;
import net.cubeonclient.hud.modules.Module;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

public class ScoreboardMod extends Module {
   private static final Comparator<PlayerScoreEntry> ROW_ORDER = Comparator.<PlayerScoreEntry>comparingInt(PlayerScoreEntry::value)
      .reversed()
      .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
   private static final long ROWS_REFRESH_NANOS = 50000000L;
   private int width = 120;
   private int height = 30;
   private Component title;
   private Component[] names = new Component[0];
   private Component[] numbers = new Component[0];
   private WeakReference<Objective> rowsObjective;
   private boolean rowsHideNumbers;
   private long rowsReadAt;
   private int titleWidth;
   private int widestRow;
   private int[] numberWidths = new int[0];
   private FormattedCharSequence titleText;
   private FormattedCharSequence[] nameTexts = new FormattedCharSequence[0];
   private FormattedCharSequence[] numberTexts = new FormattedCharSequence[0];
   private boolean textsStale = true;
   private boolean textsPreserve;
   private int textsTitleColor;
   private int textsNameColor;
   private int textsNumberColor;
   private WeakReference<Objective> reachObjective;
   private long reachCountedAt;
   private int reachLines;
   private final BooleanSetting hideScoreboard = this.register(new BooleanSetting("hide_scoreboard", "Hide scoreboard completely", false));
   private final BooleanSetting preserveServerColors = this.register(
      new BooleanSetting("preserve_server_colors", "Keep server title, team and score colors", true)
   );
   private final ColorSetting titleColor = this.register(new ColorSetting("title_color", "Scoreboard title color", 255, 255, 255));
   private final ColorSetting numberColor = this.register(new ColorSetting("number_color", "Score number color", 255, 255, 255));
   private final BooleanSetting hideNumbers = this.register(new BooleanSetting("hide_numbers", "Hide score numbers", false));
   private final BooleanSetting customBackground = this.register(new BooleanSetting("custom_background", "Use custom background color", false));
   private final ColorSetting backgroundColor = this.register(new ColorSetting("background_color", "Background color", 0, 0, 0));
   private final NumberSetting backgroundOpacity = this.register(new NumberSetting("background_opacity", "Background opacity", 64.0, 0.0, 255.0, 1.0));
   private final NumberSetting corners = this.register(
      new NumberSetting(
         "background_corners",
         "How round the corners of the scoreboard are. 0% keeps them square; very round corners give the text a little more room.",
         0.0,
         0.0,
         100.0,
         5.0
      )
   );
   private static final int TITLE_HEIGHT = 9;
   private static final int ROW_HEIGHT = 9;
   private static final int SIDE = 2;
   private static final float ROUNDEST = 15.0F;
   private static final float PAINTED_ROUNDER = 0.25F;

   private Objective currentObjective() {
      if (mc.level != null && mc.player != null) {
         Scoreboard board = mc.level.getScoreboard();
         PlayerTeam team = mc.player.getTeam();
         DisplaySlot slot = team == null ? null : team.getColor().<DisplaySlot>map(TeamColor::displaySlot).orElse(null);
         Objective objective = slot == null ? null : board.getDisplayObjective(slot);
         return objective == null ? board.getDisplayObjective(DisplaySlot.SIDEBAR) : objective;
      } else {
         return null;
      }
   }

   private boolean samplePreview() {
      if (!this.isHudPreview()) {
         return false;
      }

      Objective objective = this.currentObjective();
      if (objective == null) {
         return true;
      }

      this.readScoreboard(objective);
      return false;
   }

   @Override
   public boolean isHudVisible() {
      return true;
   }

   @Override
   public int getHudWidth() {
      return this.samplePreview()
         ? this.boardWidth(mc.font.width("CubeOnClient"), mc.font.width("Player") + (this.shouldHideNumbers() ? 0 : mc.font.width("42: ")))
         : this.width;
   }

   @Override
   public int getHudHeight() {
      return this.samplePreview() ? this.boardHeight(3) : this.height;
   }

   @Override
   public float getHudScale() {
      if (this.isHudPreviewPanel()) {
         return super.getHudScale();
      } else {
         return this.usesDefaultHudScale() && this.hasViewport() ? DisplaySpace.nativeTextCompensationScale() : this.getStoredHudScale();
      }
   }

   @Override
   protected int[] defaultPoint() {
      return SidebarLayout.position(
         mc.getWindow().getGuiScaledWidth(),
         mc.getWindow().getGuiScaledHeight(),
         this.getHudWidth(),
         this.getHudHeight(),
         DisplaySpace.nativeTextCompensationScale(),
         this.getHudScale()
      );
   }

   public void renderScoreboard(GuiGraphicsExtractor graphics, Objective objective) {
      if (!this.isHudPreview() && !this.shouldHideScoreboard()) {
         this.readScoreboard(objective);
         this.styleRows();
         DisplaySpace.push(graphics);
         this.renderRows(graphics, this.titleText, this.titleWidth, this.nameTexts, this.numberTexts, this.numberWidths);
         DisplaySpace.pop(graphics);
      }
   }

   public void noteSidebarReach(Objective objective) {
      if (objective != null) {
         boolean own = this.isEnabled();
         if (!own || !this.shouldHideScoreboard() && this.usesDefaultHudPosition()) {
            long now = System.nanoTime();
            Objective counted = this.reachObjective == null ? null : this.reachObjective.get();
            if (counted != objective || now - this.reachCountedAt >= 250000000L) {
               this.reachLines = (int)objective.getScoreboard().listPlayerScores(objective).stream().filter(e -> !e.isHidden()).limit(15L).count();
               if (counted != objective) {
                  this.reachObjective = new WeakReference<>(objective);
               }

               this.reachCountedAt = now;
            }

            DefaultHudLayout.noteSidebar(this.reachLines, own ? this.getHudScale() : DisplaySpace.nativeTextCompensationScale());
         }
      }
   }

   private void readScoreboard(Objective objective) {
      boolean hideNumbers = this.shouldHideNumbers();
      long now = System.nanoTime();
      Objective read = this.rowsObjective == null ? null : this.rowsObjective.get();
      if (read != objective || this.title != objective.getDisplayName() || hideNumbers != this.rowsHideNumbers || now - this.rowsReadAt >= 50000000L) {
         this.readRows(objective, hideNumbers);
         if (read != objective) {
            this.rowsObjective = new WeakReference<>(objective);
         }

         this.rowsHideNumbers = hideNumbers;
         this.rowsReadAt = now;
      }

      this.width = this.boardWidth(this.titleWidth, this.widestRow);
      this.height = this.boardHeight(this.names.length);
   }

   private void readRows(Objective objective, boolean hideNumbers) {
      Component title = objective.getDisplayName();
      Scoreboard board = objective.getScoreboard();
      List<PlayerScoreEntry> entries = board.listPlayerScores(objective).stream().filter(e -> !e.isHidden()).sorted(ROW_ORDER).limit(15L).toList();
      NumberFormat format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
      Component[] names = new Component[entries.size()];
      Component[] numbers = new Component[entries.size()];
      int[] numberWidths = new int[entries.size()];
      int widestRow = 0;

      for (int i = 0; i < entries.size(); i++) {
         PlayerScoreEntry entry = entries.get(i);
         names[i] = PlayerTeam.formatNameForTeam(board.getPlayersTeam(entry.owner()), entry.ownerName());
         numbers[i] = hideNumbers ? Component.empty() : entry.formatValue(format);
         int numberWidth = mc.font.width(numbers[i]);
         numberWidths[i] = numberWidth;
         widestRow = Math.max(widestRow, mc.font.width(names[i]) + (numberWidth == 0 ? 0 : numberWidth + mc.font.width(": ")));
      }

      int titleWidth = mc.font.width(title);
      this.title = title;
      this.names = names;
      this.numbers = numbers;
      this.numberWidths = numberWidths;
      this.widestRow = widestRow;
      this.titleWidth = titleWidth;
      this.textsStale = true;
   }

   private void styleRows() {
      boolean preserve = this.preserveServerColors.getValue();
      int titleRgb = this.titleColor.getRGB();
      int nameRgb = this.getHudAppearance().textColor();
      int numberRgb = this.numberColor.getRGB();
      if (this.textsStale
         || preserve != this.textsPreserve
         || titleRgb != this.textsTitleColor
         || nameRgb != this.textsNameColor
         || numberRgb != this.textsNumberColor) {
         this.textsStale = false;
         this.textsPreserve = preserve;
         this.textsTitleColor = titleRgb;
         this.textsNameColor = nameRgb;
         this.textsNumberColor = numberRgb;
         this.titleText = this.styledText(this.title, titleRgb);
         if (this.nameTexts.length != this.names.length) {
            this.nameTexts = new FormattedCharSequence[this.names.length];
            this.numberTexts = new FormattedCharSequence[this.names.length];
         }

         for (int i = 0; i < this.names.length; i++) {
            this.nameTexts[i] = this.styledText(this.names[i], nameRgb);
            this.numberTexts[i] = this.styledText(this.numbers[i], numberRgb);
         }
      }
   }

   private int boardWidth(int titleWidth, int widestRow) {
      float corner = this.cornerRadius();
      int room = this.room(corner);
      return Math.max(titleWidth + titleInset(corner, room) * 2, widestRow + (2 + room) * 2);
   }

   private int boardHeight(int rows) {
      return 10 + rows * 9 + this.room(this.cornerRadius()) * 2;
   }

   @Override
   public void onRender(GuiGraphicsExtractor graphics, float tickDelta) {
      if (this.isHudPreview() && !this.shouldHideScoreboard()) {
         if (!this.samplePreview()) {
            this.styleRows();
            this.renderRows(graphics, this.titleText, this.titleWidth, this.nameTexts, this.numberTexts, this.numberWidths);
         } else {
            Component[] names = new Component[]{Component.literal("Player"), Component.literal("Wins"), Component.literal("Coins")};
            Component[] numbers = new Component[]{Component.literal("42"), Component.literal("12"), Component.literal("64")};
            if (this.shouldHideNumbers()) {
               Arrays.fill(numbers, Component.empty());
            }

            Component sampleTitle = Component.literal("CubeOnClient");
            FormattedCharSequence[] sampleNames = new FormattedCharSequence[names.length];
            FormattedCharSequence[] sampleNumbers = new FormattedCharSequence[names.length];
            int[] sampleNumberWidths = new int[names.length];

            for (int i = 0; i < names.length; i++) {
               sampleNames[i] = this.styledText(names[i], this.getHudAppearance().textColor());
               sampleNumbers[i] = this.styledText(numbers[i], this.numberColor.getRGB());
               sampleNumberWidths[i] = mc.font.width(numbers[i]);
            }

            this.renderRows(
               graphics, this.styledText(sampleTitle, this.titleColor.getRGB()), mc.font.width(sampleTitle), sampleNames, sampleNumbers, sampleNumberWidths
            );
         }
      }
   }

   private void renderRows(
      GuiGraphicsExtractor graphics,
      FormattedCharSequence titleText,
      int titleWidth,
      FormattedCharSequence[] nameTexts,
      FormattedCharSequence[] numberTexts,
      int[] numberWidths
   ) {
      int width = this.getHudWidth();
      int height = this.getHudHeight();
      float scale = this.getHudScale();
      graphics.pose().pushMatrix();
      float originX;
      float originY;
      if (!this.isHudPreview() && this.usesDefaultHudPosition()) {
         float[] origin = SidebarLayout.origin(
            mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), width, height, DisplaySpace.nativeTextCompensationScale(), scale
         );
         originX = origin[0];
         originY = origin[1];
      } else {
         originX = this.getHudX();
         originY = this.getHudY();
      }

      graphics.pose().translate(originX, originY);
      graphics.pose().scale(scale, scale);
      float corner = this.cornerRadius();
      int room = this.room(corner);
      int bar = 9 + room;
      if (this.getHudAppearance().background.getValue()) {
         int titleFill = this.hasCustomBackground() ? this.getBackgroundColor() : mc.options.getBackgroundColor(0.4F);
         int rowsFill = this.hasCustomBackground() ? this.getBackgroundColor() : mc.options.getBackgroundColor(0.3F);
         if (corner > 0.0F) {
            Fx.roundTwoTone(graphics, 0, 0, width, height, bar, corner, titleFill, rowsFill);
         } else {
            graphics.fill(0, 0, width, bar, titleFill);
            graphics.fill(0, bar, width, height, rowsFill);
         }
      }

      int side = 2 + room;
      boolean preserve = this.preserveServerColors.getValue();
      int titleArgb = preserve ? -1 : this.titleColor.getRGB();
      int nameArgb = preserve ? -1 : this.getHudAppearance().textColor();
      int numberArgb = preserve ? -1 : this.numberColor.getRGB();
      this.drawHudLabel(graphics, titleText, side + (width - side * 2) / 2 - titleWidth / 2, titleY(room), titleArgb);
      int rows = Math.min(nameTexts.length, Math.min(numberTexts.length, numberWidths.length));

      for (int i = 0; i < rows; i++) {
         int y = bar + 1 + i * 9;
         this.drawHudLabel(graphics, nameTexts[i], side, y, nameArgb);
         this.drawHudLabel(graphics, numberTexts[i], width - room - numberWidths[i], y, numberArgb);
      }

      graphics.pose().popMatrix();
   }

   public ScoreboardMod() {
      super("ScoreboardMod", "Customize the scoreboard appearance", Category.RENDER);
      this.hideNumbers.visibleWhen(() -> !this.hideScoreboard.isEnabled());
      this.corners.setDisplayName("Rounded corners");
      this.corners.visibleWhen(() -> !this.hideScoreboard.isEnabled() && this.getHudAppearance().background.getValue());
      this.customBackground.visibleWhen(() -> !this.hideScoreboard.isEnabled());
      this.backgroundOpacity.visibleWhen(this.customBackground::isEnabled);
      this.backgroundColor.visibleWhen(this.customBackground::isEnabled);
      this.titleColor.visibleWhen(() -> !this.hideScoreboard.getValue() && !this.preserveServerColors.getValue());
      this.numberColor.visibleWhen(() -> !this.hideScoreboard.getValue() && !this.hideNumbers.getValue() && !this.preserveServerColors.getValue());
      this.setEnabled(true);
   }

   public boolean shouldHideScoreboard() {
      return this.hideScoreboard.isEnabled();
   }

   private FormattedCharSequence styledText(Component text, int color) {
      return this.preserveServerColors.getValue() ? text.getVisualOrderText() : CubeOnUI.hudTextColor(text.getVisualOrderText(), color);
   }

   public boolean shouldHideNumbers() {
      return this.hideNumbers.isEnabled();
   }

   public boolean hasCustomBackground() {
      return this.customBackground.isEnabled();
   }

   public int getBackgroundColor() {
      int alpha = this.backgroundOpacity.getIntValue();
      return alpha << 24 | this.backgroundColor.getRGB() & 16777215;
   }

   private float cornerRadius() {
      return !this.getHudAppearance().background.getValue() ? 0.0F : (float)Math.max(0.0, Math.min(100.0, this.corners.getValue())) / 100.0F * 15.0F;
   }

   private int room(float corner) {
      if (corner <= 0.0F) {
         return 0;
      }

      int nearest = this.getHudAppearance().shadow() ? 0 : 1;
      int room = 0;

      while (room < 8 && !clears(corner, nearest + room, nearest + 1 + room)) {
         room++;
      }

      return room;
   }

   private static int titleInset(float corner, int room) {
      int inset = 2 + room;
      int down = titleY(room);

      while (inset < 16 && !clears(corner, inset, down)) {
         inset++;
      }

      return inset;
   }

   private static int titleY(int room) {
      return 1 + (room + 1) / 2;
   }

   private static boolean clears(float corner, int a, int b) {
      float r = corner + 0.25F;
      return !(a >= r) && !(b >= r) ? (r - a) * (r - a) + (r - b) * (r - b) <= r * r : true;
   }
}
