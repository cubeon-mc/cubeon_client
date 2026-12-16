package com.cubeon.client.hud;

import com.cubeon.client.ui.ClientUi;
import com.cubeon.client.hud.screen.ClientUiDraw;
import com.cubeon.client.hud.screen.MoveOverlayScreen;
import net.cubeonclient.hud.core.ModuleManager;
import net.cubeonclient.hud.gui.CubeOnUI;
import net.cubeonclient.hud.gui.DisplaySpace;
import net.cubeonclient.hud.gui.Fx;
import net.cubeonclient.hud.gui.screens.HudOverlayScreen;
import net.cubeonclient.hud.input.ClientPreferences;
import net.cubeonclient.hud.layout.HudAppearance;
import net.cubeonclient.hud.layout.HudPanel;
import net.cubeonclient.hud.modules.impl.hud.ArmorHUD;
import net.cubeonclient.hud.modules.impl.hud.ComboCounter;
import net.cubeonclient.hud.modules.impl.hud.FPSModule;
import net.cubeonclient.hud.modules.settings.BooleanSetting;
import net.cubeonclient.hud.modules.settings.ColorSetting;
import net.cubeonclient.hud.modules.settings.Setting;
import net.cubeonclient.hud.modules.Module;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.List;

/**
 * The five movable HUD overlays: FPS, keystrokes (W / A S D / LMB RMB / space, lit
 * green while held), armour durability, ping and a CPS counter. The keystroke boxes
 * read the player's real movement and attack bindings, so rebinding in controls also
 * rebinds the display. Everything can be dragged anywhere from the Cubeon Client menu.
 */
public final class CubeonHud {
	/** Which of the overlays a screen method refers to. */
	public enum Overlay {
		FPS,
		KEYS,
		ARMOR,
		PING,
		CPS, CLOCK, SYSTEM, POTIONS, COORDINATES, DIRECTION, BIOME, DAYLIGHT, COMBO
	}

	private static final Overlay[] OVERLAYS = Overlay.values();

	static final int KEY_SIZE = 20;
	static final int GAP = 2;
	static final int MOUSE_BUTTON_WIDTH = (3 * KEY_SIZE + GAP) / 2;
	static final int SPACE_HEIGHT = 6;

	// Armour rows: a real item icon with the remaining durability next to it, the
	// layout used by the usual PvP clients - helmet, chestplate, leggings, boots.
	// Only worn, damageable items get a row; empty slots are simply skipped. The
	// held item and offhand deliberately have no row (2026-10-28): their durability
	// is already on the hotbar, and this HUD is about armour.
	static final int ARMOR_ICON_SIZE = 16;
	static final int ARMOR_ROW_HEIGHT = 16;
	static final int ARMOR_SLOTS = 4;
	static final int ARMOR_WIDTH = 44;
	static final int ARMOR_HEIGHT = ARMOR_SLOTS * ARMOR_ROW_HEIGHT;


	private static final int BOX_BACKGROUND = 0xC80A0D0B;
	private static final int BOX_BACKGROUND_DOWN = 0xE0295721;
	private static final int BOX_BORDER = 0xFF39422F;
	private static final int BOX_BORDER_DOWN = 0xFF46BA34;
	private static final int KEY_TEXT = 0xFF8C8C92;
	private static final int KEY_TEXT_DOWN = 0xFFFFFFFF;
	private static final int FPS_BACKGROUND = 0x88000000;
	private static final int DIM_TEXT = 0xFF6A6A70;

	private static final int COLOR_GOOD = 0xFF46BA34;
	private static final int COLOR_OK = ClientUi.DIM;
	private static final int COLOR_BAD = 0xFFFF5F5F;

	// CPS sampling: press edges collected once per rendered frame, pruned to the last second.
	private static final ArrayDeque<Long> LEFT_CLICKS = new ArrayDeque<>();
	private static final ArrayDeque<Long> RIGHT_CLICKS = new ArrayDeque<>();
	private static boolean wasAttackDown;
	private static boolean wasUseDown;

	private CubeonHud() {
	}

	public static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("cubeon-client", "overlays"), CubeonHud::render);
	}

	private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft client = Minecraft.getInstance();

		if (client.player == null) {
			return;
		}

		sampleClicks(client);

		// Debug tools (F3/F3+B) keep the HUD visible. F1 still hides it,
		// and the position editor draws its own live ghost instead.
		var screen = client.gui.screen();
		if (client.gui.hud.isHidden() || screen instanceof MoveOverlayScreen || screen instanceof HudOverlayScreen
                || screen instanceof ChatScreen && !ClientPreferences.flag("show_in_chat", true)
                || screen instanceof AbstractContainerScreen<?> && !ClientPreferences.flag("show_in_inventory", true)) {
			return;
		}

		CubeonHudConfig config = CubeonHudConfig.get();
		int screenW = graphics.guiWidth();
		int screenH = graphics.guiHeight();

        for (Overlay overlay : OVERLAYS) {
            Module module = moduleFor(overlay);
            if (enabled(overlay, config, module)) {
                renderOverlay(graphics, client, config, overlay, module, screenW, screenH, false);
            }
        }

        var camera = client.gameRenderer.mainCamera();
        EnemyHealthRenderer.render(graphics, client, deltaTracker.getGameTimeDeltaPartialTick(false),
                client.gui.screen() == null, camera.rotation(), camera.position());
	}

	/** Counts press edges of the attack/use bindings once per frame. */
	private static void sampleClicks(Minecraft client) {
		boolean attack = client.options.keyAttack.isDown();
		boolean use = client.options.keyUse.isDown();
		long now = System.currentTimeMillis();

		if (attack && !wasAttackDown) {
			LEFT_CLICKS.addLast(now);
		}

		if (use && !wasUseDown) {
			RIGHT_CLICKS.addLast(now);
		}

		wasAttackDown = attack;
		wasUseDown = use;

		prune(LEFT_CLICKS, now);
		prune(RIGHT_CLICKS, now);
	}

	private static void prune(ArrayDeque<Long> clicks, long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
			clicks.removeFirst();
		}
	}

	// ------------------------------------------------------------- size & placement math

	public static int widthOf(Overlay overlay, Minecraft client) {
		return Math.max(1, Math.round(naturalWidth(overlay, client, moduleFor(overlay), false) * scaleOf(overlay)));
	}

	private static int naturalWidth(Overlay overlay, Minecraft client, Module module, boolean preview) {
		return switch (overlay) {
			case FPS -> client.font.width(fpsLabel(client, module, preview)) + 4;
			case KEYS -> widgetWidth();
			case ARMOR -> armorWidth(client, module);
			case PING -> pingWidth(client);
			case CPS -> cpsWidth(client);
            case COMBO -> module instanceof ComboCounter combo
                    ? client.font.width(combo.classicText(true)) + 4
                    : ExtraHud.width(HudFeatures.COMBO, client.font::width);
			default -> ExtraHud.width(HudFeatures.at(overlay.ordinal()), client.font::width);
		};
	}

	public static int heightOf(Overlay overlay, Minecraft client) {
		return Math.max(1, Math.round(naturalHeight(overlay, client, moduleFor(overlay)) * scaleOf(overlay)));
	}

	private static int naturalHeight(Overlay overlay, Minecraft client, Module module) {
		return switch (overlay) {
			case FPS -> fpsHeight(client);
			case KEYS -> widgetHeight(module);
			case ARMOR -> ARMOR_HEIGHT;
			case PING -> client.font.lineHeight + 3;
			case CPS -> cpsHeight(client);
			default -> ExtraHud.height(HudFeatures.at(overlay.ordinal()));
		};
	}

	public static int widgetWidth() {
		return 3 * KEY_SIZE + 2 * GAP;
	}

	private static int widgetHeight(Module module) {
        int rows = option(module, "show_mouse", true) ? 3 : 2;
        int height = rows * KEY_SIZE + (rows - 1) * GAP;
        return option(module, "show_space", true) ? height + GAP + SPACE_HEIGHT : height;
	}

	public static int posX(Overlay overlay, CubeonHudConfig config, Minecraft client, int screenW) {
		float fraction = switch (overlay) {
			case FPS -> config.fpsX;
			case KEYS -> config.keysX;
			case ARMOR -> config.armorX;
			case PING -> config.pingX;
			case CPS -> config.cpsX;
			default -> config.extra(slotOf(overlay)).x;
		};
		return Math.round(fraction * Math.max(0, screenW - widthOf(overlay, client)));
	}

	public static int posY(Overlay overlay, CubeonHudConfig config, Minecraft client, int screenH) {
		float fraction = switch (overlay) {
			case FPS -> config.fpsY;
			case KEYS -> config.keysY;
			case ARMOR -> config.armorY;
			case PING -> config.pingY;
			case CPS -> config.cpsY;
			default -> config.extra(slotOf(overlay)).y;
		};
		return Math.round(fraction * Math.max(0, screenH - heightOf(overlay, client)));
	}

	/** Stores a new top-left pixel position of an overlay as clamped fractions. */
	public static void moveTo(Overlay overlay, CubeonHudConfig config, Minecraft client,
			int x, int y, int screenW, int screenH) {
		int freeX = Math.max(0, screenW - widthOf(overlay, client));
		int freeY = Math.max(0, screenH - heightOf(overlay, client));
		float fractionX = freeX == 0 ? 0.0F : (float) x / freeX;
		float fractionY = freeY == 0 ? 0.0F : (float) y / freeY;

		switch (overlay) {
			case FPS -> {
				config.fpsX = CubeonHudConfig.clamp01(fractionX);
				config.fpsY = CubeonHudConfig.clamp01(fractionY);
			}
			case KEYS -> {
				config.keysX = CubeonHudConfig.clamp01(fractionX);
				config.keysY = CubeonHudConfig.clamp01(fractionY);
			}
			case ARMOR -> {
				config.armorX = CubeonHudConfig.clamp01(fractionX);
				config.armorY = CubeonHudConfig.clamp01(fractionY);
			}
			case PING -> {
				config.pingX = CubeonHudConfig.clamp01(fractionX);
				config.pingY = CubeonHudConfig.clamp01(fractionY);
			}
			case CPS -> {
				config.cpsX = CubeonHudConfig.clamp01(fractionX);
				config.cpsY = CubeonHudConfig.clamp01(fractionY);
			}
			default -> {
                var value = config.extra(slotOf(overlay));
                value.x = CubeonHudConfig.clamp01(fractionX); value.y = CubeonHudConfig.clamp01(fractionY);
            }
		}
	}

	/**
	 * Draws one overlay at its own size. A single transform around the whole HUD
	 * cannot work any more: each overlay has a size of its own
	 * ({@link CubeonHudConfig#scaleFor(String)}), so its pixels are scaled and
	 * its screen position is divided by that same scale.
	 */
	private static void renderOverlay(GuiGraphicsExtractor graphics, Minecraft client, CubeonHudConfig config,
			Overlay overlay, Module module, int screenW, int screenH, boolean preview) {
		if (module != null && !module.usesDefaultHudPosition()) {
			drawEditedOverlay(graphics, client, overlay, module,
					1.0F / DisplaySpace.nativeTextCompensationScale(), preview);
			return;
		}
		float scale = config.scaleFor(slotOf(overlay));
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
        try {
            drawOverlay(graphics, client, overlay, module,
                    Math.round(posX(overlay, config, client, screenW) / scale),
                    Math.round(posY(overlay, config, client, screenH) / scale), preview);
        } finally {
            graphics.pose().popMatrix();
        }
	}

	/** Give the v2 editor its starting point from the existing Cubeon HUD layout. */
	public static void importLayout(Module module) {
		Overlay overlay = overlayOf(module);
		Minecraft client = Minecraft.getInstance();
		if (overlay == null || !module.usesDefaultHudPosition() || client.player == null) return;
		CubeonHudConfig old = CubeonHudConfig.get();
		float toDisplay = DisplaySpace.nativeTextCompensationScale();
		if (module.usesDefaultHudScale()) {
			float scale = Math.max((float) widthOf(overlay, client) / module.getHudVisibleWidth(),
					(float) heightOf(overlay, client) / module.getHudVisibleHeight());
			module.setStoredHudScale(scale * toDisplay);
		}
		int left = Math.round(posX(overlay, old, client, client.getWindow().getGuiScaledWidth()) * toDisplay);
		int top = Math.round(posY(overlay, old, client, client.getWindow().getGuiScaledHeight()) * toDisplay);
		int[] bounds = module.getHudBounds();
		module.setHudPosition(module.getHudX() + left - bounds[0], module.getHudY() + top - bounds[1]);
	}

	/** Preview the same renderer and placement used in gameplay. */
	public static boolean drawEditorPreview(GuiGraphicsExtractor graphics, Module module) {
		Overlay overlay = overlayOf(module);
		if (overlay == null) return false;
		drawEditedOverlay(graphics, Minecraft.getInstance(), overlay, module, 1.0F, true);
		return true;
	}

	private static void drawEditedOverlay(GuiGraphicsExtractor graphics, Minecraft client, Overlay overlay,
			Module module, float unit, boolean preview) {
        int[] bounds = module.getHudBounds();
		float scale = unit * Math.min((float) bounds[2] / naturalWidth(overlay, client, module, preview),
				(float) bounds[3] / naturalHeight(overlay, client, module));
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(bounds[0] * unit, bounds[1] * unit);
			graphics.pose().scale(scale, scale);
			drawOverlay(graphics, client, overlay, module, 0, 0, preview);
		} finally {
			graphics.pose().popMatrix();
		}
	}

	/** Enabled overlays are previewed without changing the player's visibility choices. */
    public static Overlay overlayOf(Module module) {
        return switch (module.getName()) {
            case "FPS" -> Overlay.FPS;
            case "Keystrokes" -> Overlay.KEYS;
            case "ArmorHUD" -> Overlay.ARMOR;
            case "PingDisplay" -> Overlay.PING;
            case "CPSCounter" -> Overlay.CPS;
            case "Clock" -> Overlay.CLOCK;
            case "Memory" -> Overlay.SYSTEM;
            case "PotionHUD" -> Overlay.POTIONS;
            case "Coordinates" -> Overlay.COORDINATES;
            case "DirectionHUD" -> Overlay.DIRECTION;
            case "Biome" -> Overlay.BIOME;
            case "DayCounter" -> Overlay.DAYLIGHT;
            case "ComboCounter" -> Overlay.COMBO;
            default -> null;
        };
    }

    private static String moduleName(Overlay overlay) {
        return switch (overlay) {
            case FPS -> "FPS";
            case KEYS -> "Keystrokes";
            case ARMOR -> "ArmorHUD";
            case PING -> "PingDisplay";
            case CPS -> "CPSCounter";
            case CLOCK -> "Clock";
            case SYSTEM -> "Memory";
            case POTIONS -> "PotionHUD";
            case COORDINATES -> "Coordinates";
            case DIRECTION -> "DirectionHUD";
            case BIOME -> "Biome";
            case DAYLIGHT -> "DayCounter";
            case COMBO -> "ComboCounter";
        };
    }

    private static Module moduleFor(Overlay overlay) {
        ModuleManager manager = ModuleManager.getInstance();
        return manager == null ? null : manager.getModule(moduleName(overlay));
    }

    public static boolean enabled(Overlay overlay, CubeonHudConfig config) {
        return enabled(overlay, config, moduleFor(overlay));
    }

    private static boolean enabled(Overlay overlay, CubeonHudConfig config, Module module) {
        if (module != null) return module.isEnabled();
        return switch (overlay) {
            case FPS -> config.showFps; case KEYS -> config.showKeys;
            case ARMOR -> config.showArmor; case PING -> config.showPing; case CPS -> config.showCps;
            default -> config.extraEnabled(slotOf(overlay));
        };
    }

    public static boolean supportsSetting(Overlay overlay, HudAppearance appearance, Setting<?> setting) {
        if (appearance != null && (setting == appearance.background || setting == appearance.backgroundColor
                || setting == appearance.opacity || setting == appearance.textColor || setting == appearance.textShadow)) {
            return true;
        }

        String key = setting.getName();
        return switch (overlay) {
            case FPS -> key.equals("show_average") || key.equals("show_min") || key.equals("color_mode");
            case KEYS -> key.equals("show_mouse") || key.equals("show_space") || key.equals("pressed_color");
            case ARMOR -> key.equals("show_durability") || key.equals("display_mode");
            case PING -> key.equals("color_by_latency");
            case POTIONS -> key.equals("hide_vanilla_effect_icons");
            case COMBO -> key.equals("timeout") || key.equals("reset_on_damage") || key.equals("show_label")
                    || key.equals("color_by_combo") || key.equals("low_color") || key.equals("mid_color") || key.equals("high_color");
            default -> false;
        };
    }

    public static void renderPreview(GuiGraphicsExtractor graphics, Minecraft client, CubeonHudConfig config,
                                     Overlay overlay, int screenW, int screenH) {
        renderOverlay(graphics, client, config, overlay, moduleFor(overlay), screenW, screenH, true);
    }

    private static void drawOverlay(GuiGraphicsExtractor graphics, Minecraft client, Overlay overlay, Module module,
                                    int x, int y, boolean preview) {
        HudAppearance appearance = module == null ? null : module.getHudAppearance();
        switch (overlay) {
            case FPS -> renderFps(graphics, client, module, appearance, x, y, preview);
            case KEYS -> renderKeys(graphics, client, module, appearance, x, y, preview);
            case ARMOR -> renderArmor(graphics, client, module, appearance, x, y, preview);
            case PING -> renderPing(graphics, client, module, appearance, x, y);
            case CPS -> renderCps(graphics, client, appearance, x, y);
            case COMBO -> {
                if (module instanceof ComboCounter combo) {
                    renderCombo(graphics, client, combo, appearance, x, y, preview);
                } else {
                    renderExtra(graphics, client, overlay, appearance, x, y, preview);
                }
            }
            default -> renderExtra(graphics, client, overlay, appearance, x, y, preview);
        }
    }

    private static boolean option(Module module, String key, boolean fallback) {
        return module != null && module.getSetting(key) instanceof BooleanSetting setting ? setting.getValue() : fallback;
    }

    private static int background(HudAppearance appearance, int fallback) {
        if (appearance == null) return fallback;
        return appearance.background.getValue() ? CubeOnUI.hudBoxColor(appearance.backgroundColor()) : 0;
    }

    private static int text(HudAppearance appearance, int fallback) {
        return appearance == null ? fallback : appearance.textColor();
    }

    private static boolean shadow(HudAppearance appearance) {
        return appearance == null || appearance.shadow();
    }

	/** One overlay's saved size, including the legacy shared-size fallback. */
	public static float scaleOf(Overlay overlay) {
		return CubeonHudConfig.get().scaleFor(slotOf(overlay));
	}

	/** The config slot name of an overlay ("fps", "keys", ...). */
	public static String slotOf(Overlay overlay) {
		return switch (overlay) {
			case FPS -> "fps";
			case KEYS -> "keys";
			case ARMOR -> "armor";
			case PING -> "ping";
			case CPS -> "cps";
			default -> HudFeatures.at(overlay.ordinal()).slot;
		};
	}

    private static Component fpsLabel(Minecraft client, Module module, boolean preview) {
        return module instanceof FPSModule fps ? fps.classicText(preview) : Component.literal(client.getFps() + " FPS");
    }

    private static void renderFps(GuiGraphicsExtractor graphics, Minecraft client, Module module,
                                  HudAppearance appearance, int x, int y, boolean preview) {
        Component label = fpsLabel(client, module, preview);
        Fx.round(graphics, x, y, client.font.width(label) + 4, fpsHeight(client), HudPanel.RADIUS,
                background(appearance, FPS_BACKGROUND));
        int color = text(appearance, 0xFFFFFFFF);
        if (color >>> 24 != 0) graphics.text(client.font, label, x + 2, y + 1, color, shadow(appearance));
    }

    private static void renderKeys(GuiGraphicsExtractor graphics, Minecraft client, Module module, HudAppearance appearance,
                                   int x, int y, boolean preview) {
        int secondRowY = y + KEY_SIZE + GAP;
        int thirdRowY = secondRowY + KEY_SIZE + GAP;
        int pressed = BOX_BACKGROUND_DOWN;
        if (module != null && module.getSetting("pressed_color") instanceof ColorSetting setting) {
            pressed = CubeOnUI.hudBoxColor(setting.getRGB());
        }
        if (appearance != null && !appearance.background.getValue()) pressed = 0;
        int idle = background(appearance, BOX_BACKGROUND);

        keyBox(graphics, client, appearance, idle, pressed, x + KEY_SIZE + GAP, y, KEY_SIZE, "W", preview || client.options.keyUp.isDown());
        keyBox(graphics, client, appearance, idle, pressed, x, secondRowY, KEY_SIZE, "A", !preview && client.options.keyLeft.isDown());
        keyBox(graphics, client, appearance, idle, pressed, x + KEY_SIZE + GAP, secondRowY, KEY_SIZE, "S", !preview && client.options.keyDown.isDown());
        keyBox(graphics, client, appearance, idle, pressed, x + 2 * (KEY_SIZE + GAP), secondRowY, KEY_SIZE, "D", !preview && client.options.keyRight.isDown());

        boolean mouse = option(module, "show_mouse", true);
        if (mouse) {
            keyBox(graphics, client, appearance, idle, pressed, x, thirdRowY, MOUSE_BUTTON_WIDTH, "LMB", preview || client.options.keyAttack.isDown());
            keyBox(graphics, client, appearance, idle, pressed, x + MOUSE_BUTTON_WIDTH + GAP, thirdRowY, MOUSE_BUTTON_WIDTH, "RMB", !preview && client.options.keyUse.isDown());
        }
        if (option(module, "show_space", true)) {
            spaceBar(graphics, appearance, idle, pressed, x, mouse ? thirdRowY + KEY_SIZE + GAP : thirdRowY,
                    widgetWidth(), !preview && client.options.keyJump.isDown());
        }
    }

    private static int armorWidth(Minecraft client, Module module) {
        return module instanceof ArmorHUD armor
                ? Math.max(ARMOR_WIDTH, ARMOR_ICON_SIZE + 5 + client.font.width(armor.classicLabelWidthSample()))
                : ARMOR_WIDTH;
    }

    private static void renderArmor(GuiGraphicsExtractor graphics, Minecraft client, Module module, HudAppearance appearance,
                                    int x, int y, boolean preview) {
        ArmorHUD armor = module instanceof ArmorHUD value ? value : null;
        List<ItemStack> stacks;
        if (armor != null) {
            stacks = armor.classicItems(preview);
        } else if (client.player != null) {
            var player = client.player;
            stacks = List.of(player.getItemBySlot(EquipmentSlot.HEAD), player.getItemBySlot(EquipmentSlot.CHEST),
                    player.getItemBySlot(EquipmentSlot.LEGS), player.getItemBySlot(EquipmentSlot.FEET));
        } else {
            return;
        }

        CubeonHudConfig config = CubeonHudConfig.get();
        boolean[] slots = {config.showArmorHelmet, config.showArmorChest, config.showArmorLegs, config.showArmorFeet};
        int width = armorWidth(client, module);
        int fill = background(appearance, 0);
        int color = text(appearance, 0xFFFFFFFF);
        if (fill >>> 24 != 0) {
            int rows = 0;
            for (int i = 0; i < ARMOR_SLOTS; i++) {
                ItemStack stack = stacks.get(i);
                if (slots[i] && !stack.isEmpty() && stack.getMaxDamage() > 0) rows++;
            }
            Fx.round(graphics, x, y, width, rows * ARMOR_ROW_HEIGHT, HudPanel.RADIUS, fill);
        }
        int row = 0;
        for (int i = 0; i < ARMOR_SLOTS; i++) {
            if (!slots[i]) continue;
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty() || stack.getMaxDamage() <= 0) continue;

            int rowY = y + row++ * ARMOR_ROW_HEIGHT;
            graphics.fakeItem(stack, x, rowY);
            String label = armor == null ? String.valueOf(stack.getMaxDamage() - stack.getDamageValue()) : armor.classicLabel(stack);
            if (!label.isEmpty() && color >>> 24 != 0) {
                graphics.text(client.font, label, x + ARMOR_ICON_SIZE + 3, rowY + 4, color, shadow(appearance));
            }
        }
    }

    private static void renderPing(GuiGraphicsExtractor graphics, Minecraft client, Module module, HudAppearance appearance, int x, int y) {
        int measured = (int) net.cubeonclient.hud.network.PingProbe.CLIENT.value(client.getConnection(), System.nanoTime());
        int latency = measured >= 0 ? measured : tabLatency(client);
        String label = latency >= 0 ? "Ping: " + latency + " ms" : "Ping: --";
        int latencyColor = latency < 0 ? DIM_TEXT : latency <= 60 ? COLOR_GOOD : latency <= 130 ? COLOR_OK : COLOR_BAD;
        int color = text(appearance, 0xFFFFFFFF);
        if (option(module, "color_by_latency", true)) color = (color & 0xFF000000) | (latencyColor & 0xFFFFFF);
        Fx.round(graphics, x, y, pingWidth(client), client.font.lineHeight + 3, HudPanel.RADIUS,
                background(appearance, FPS_BACKGROUND));
        if (color >>> 24 != 0) graphics.text(client.font, label, x + 2, y + 1, color, shadow(appearance));
    }

    private static void renderCps(GuiGraphicsExtractor graphics, Minecraft client, HudAppearance appearance, int x, int y) {
        int lineHeight = client.font.lineHeight + 2;
        int color = text(appearance, 0xFFFFFFFF);
        Fx.round(graphics, x, y, cpsWidth(client), cpsHeight(client), HudPanel.RADIUS, background(appearance, FPS_BACKGROUND));
        if (color >>> 24 == 0) return;
        graphics.text(client.font, "LMB: " + LEFT_CLICKS.size() + " CPS", x + 2, y + 1, color, shadow(appearance));
        graphics.text(client.font, "RMB: " + RIGHT_CLICKS.size() + " CPS", x + 2, y + lineHeight + 1, color, shadow(appearance));
    }

    private static void renderCombo(GuiGraphicsExtractor graphics, Minecraft client, ComboCounter combo, HudAppearance appearance,
                                    int x, int y, boolean preview) {
        String label = combo.classicText(preview);
        if (label.isEmpty()) return;
        Fx.round(graphics, x, y, client.font.width(label) + 4, HudFeatures.COMBO.height, HudPanel.RADIUS,
                background(appearance, FPS_BACKGROUND));
        int color = combo.classicColor(preview);
        if (color >>> 24 != 0) graphics.text(client.font, label, x + 2, y + 1, color, shadow(appearance));
    }

	/** Latency the server reports for us through the tab list; -1 when unknown. */
	private static int tabLatency(Minecraft client) {
		var handler = client.getConnection();
		var entry = handler == null || client.player == null ? null : handler.getPlayerInfo(client.player.getUUID());

		return entry == null ? -1 : entry.getLatency();
	}

	private static int fpsHeight(Minecraft client) {
		return client.font.lineHeight + 3;
	}

	private static int pingWidth(Minecraft client) {
		return client.font.width("Ping: 9999 ms") + 4;
	}

	private static int cpsWidth(Minecraft client) {
		return client.font.width("LMB: 99 CPS") + 4;
	}

	private static int cpsHeight(Minecraft client) {
		return 2 * (client.font.lineHeight + 2) + 2;
	}




    private static void keyBox(GuiGraphicsExtractor graphics, Minecraft client, HudAppearance appearance, int idle, int pressed,
                               int x, int y, int width, String label, boolean down) {
        Fx.box(graphics, x, y, width, KEY_SIZE, HudPanel.RADIUS, down ? pressed : idle,
                down ? BOX_BORDER_DOWN : BOX_BORDER);
        Font font = client.font;
        int color = keyLabel(appearance, down);
        if (color >>> 24 != 0) {
            graphics.text(font, label, x + (width - font.width(label)) / 2, y + (KEY_SIZE - font.lineHeight) / 2, color, shadow(appearance));
        }
    }

    private static void spaceBar(GuiGraphicsExtractor graphics, HudAppearance appearance, int idle, int pressed,
                                 int x, int y, int width, boolean down) {
        Fx.box(graphics, x, y, width, SPACE_HEIGHT, HudPanel.RADIUS, down ? pressed : idle,
                down ? BOX_BORDER_DOWN : BOX_BORDER);
        int dashX = x + width / 2 - 5;
        int dashY = y + SPACE_HEIGHT / 2;
        graphics.fill(dashX, dashY, dashX + 10, dashY + 1, keyLabel(appearance, down));
    }

    private static int keyLabel(HudAppearance appearance, boolean down) {
        if (appearance == null) return down ? KEY_TEXT_DOWN : KEY_TEXT;
        return HudAppearance.scaleAlpha(appearance.textColor(), down ? 1.0F : 0.72F);
    }

    /** Names and bars share the projected label plane, including walking/hurt tilt. */
    private static void applyEnemyPose(GuiGraphicsExtractor graphics, EnemyHealthBar.Pose pose) {
        graphics.pose().mul(new org.joml.Matrix3x2f(pose.rightX(), pose.rightY(),
                pose.downX(), pose.downY(), pose.originX(), pose.originY()));
    }

    public static void drawEnemyName(GuiGraphicsExtractor graphics, Minecraft client, net.minecraft.network.chat.Component label,
                                     EnemyHealthBar.Pose pose) {
        graphics.pose().pushMatrix();
        try {
            applyEnemyPose(graphics, pose);
            graphics.text(client.font, label, -client.font.width(label) / 2, 0, 0xFFE4E7EB, true);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    public static void drawEnemyBar(GuiGraphicsExtractor graphics, Minecraft client,
                                    EnemyHealthBar.Pose pose, int hearts) {
        graphics.pose().pushMatrix();
        try {
            applyEnemyPose(graphics, pose);
            EnemyHealthBar.drawLocal((x, y, right, bottom, color) ->
                    fillEnemyRect(graphics, x, y, right, bottom, color), hearts);
            graphics.text(client.font, Integer.toString(hearts), Math.round(EnemyHealthBar.numberX(hearts)),
                    EnemyHealthBar.TOP, 0xFFE4E7EB, true);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    /** Unit quads keep health-bar coordinates fractional until native rasterization. */
    public static void fillEnemyRect(GuiGraphicsExtractor graphics, float x, float y, float right, float bottom, int color) {
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(x, y);
            graphics.pose().scale(right - x, bottom - y);
            graphics.fill(0, 0, 1, 1, color);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    public static boolean screenOpen() { var client = Minecraft.getInstance(); return client.gui.screen() != null; }
    public static boolean hudHidden() { var client = Minecraft.getInstance(); return client.gui.hud.isHidden(); }
    private static void renderExtra(GuiGraphicsExtractor context, Minecraft client, Overlay overlay, HudAppearance appearance,
                                    int x, int y, boolean preview) {
        ExtraHud.render(extraCanvas(context, client, appearance), HudFeatures.at(overlay.ordinal()), x, y, preview,
                background(appearance, FPS_BACKGROUND), text(appearance, 0xFFFFFFFF));
        if (overlay == Overlay.POTIONS) for (int i = 0; i < ExtraHud.effects().size(); i++) {
            if (ExtraHud.effects().get(i).icon() instanceof net.minecraft.resources.Identifier icon) { context.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, icon, x + 2, y + 1 + i * 12, 10, 10); }
        }
    }
    private static com.cubeon.client.ui.ClientUi.Canvas extraCanvas(GuiGraphicsExtractor context, Minecraft client, HudAppearance appearance) {
        return new com.cubeon.client.ui.ClientUi.Canvas() {
            public void fill(int x0, int y0, int x1, int y1, int color) { context.fill(x0, y0, x1, y1, color); }
            public boolean textures() { return true; }
            public void image(String path, int x, int y, int w, int h, int u, int v,
                              int regionW, int regionH, int textureW, int textureH, int color) {
                ClientUiDraw.image(context, path, x, y, w, h, u, v, regionW, regionH, textureW, textureH, color);
            }
            public void text(String value, int centerX, int y, int color) {
                if (color >>> 24 != 0) context.text(client.font, value, centerX - client.font.width(value) / 2, y, color, shadow(appearance));
            }
            public int width(String value) { return client.font.width(value); }
            public String translate(String key) { return net.minecraft.network.chat.Component.translatable(key).getString(); }
        };
    }
}
