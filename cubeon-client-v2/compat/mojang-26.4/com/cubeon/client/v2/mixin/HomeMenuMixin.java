package com.cubeon.client.v2.mixin;

import com.cubeon.client.v2.HomeMenu;
import com.cubeon.client.v2.MenuActions;
import com.cubeon.client.v2.ShortcutButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class HomeMenuMixin {
    @Shadow protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);
    @Shadow protected abstract void removeWidget(GuiEventListener widget);

    @Unique private final HomeMenu cubeon$layout = new HomeMenu();
    @Unique private final List<Button> cubeon$shortcuts = new ArrayList<>(3);

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void cubeon$prepareMenu(CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof TitleScreen || screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
            cubeon$placeShortcuts(screen);
        }
    }

    @Inject(method = "addRenderableWidget", at = @At("RETURN"))
    private void cubeon$childAdded(CallbackInfoReturnable<?> ci) {
        cubeon$layout.invalidate();
    }

    @Inject(method = {"removeWidget", "clearWidgets"}, at = @At("RETURN"))
    private void cubeon$childRemoved(CallbackInfo ci) {
        cubeon$layout.invalidate();
    }

    @Unique
    private void cubeon$placeShortcuts(Screen screen) {
        if (!cubeon$layout.needsLayout(screen.width, screen.height)) return;
        for (Button shortcut : cubeon$shortcuts) removeWidget(shortcut);
        cubeon$shortcuts.clear();
        List<HomeMenu.Box> occupied = new ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.isVisible()) {
                occupied.add(new HomeMenu.Box(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        List<HomeMenu.Box> slots = cubeon$layout.layout(screen.width, screen.height, occupied, 3);
        if (!slots.isEmpty()) {
            cubeon$add(slots.get(0), HomeMenu.SETTINGS, () -> MenuActions.settings(screen));
            cubeon$add(slots.get(1), HomeMenu.COSMETICS, () -> MenuActions.cosmetics(screen));
            cubeon$add(slots.get(2), HomeMenu.CHAT, () -> MenuActions.chat(screen));
        }
        cubeon$layout.placed();
    }

    @Unique
    private void cubeon$add(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        cubeon$shortcuts.add(addRenderableWidget(new ShortcutButton(box, shortcut, task)));
    }
}
