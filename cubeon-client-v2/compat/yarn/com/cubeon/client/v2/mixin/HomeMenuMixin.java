package com.cubeon.client.v2.mixin;

import com.cubeon.client.hud.screen.CubeonHudMenuScreen;
import com.cubeon.client.hud.screen.FriendsChatScreen;
import com.cubeon.client.hud.screen.SkinLibraryScreen;
import com.cubeon.client.ui.MenuLayout;
import com.cubeon.client.v2.HomeMenu;
import com.cubeon.client.v2.ShortcutButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class HomeMenuMixin {
    @Shadow protected abstract <T extends Element & Drawable & Selectable> T addDrawableChild(T widget);
    @Shadow protected abstract void remove(Element widget);

    @Unique private final HomeMenu cubeon$layout = new HomeMenu();
    @Unique private final List<ButtonWidget> cubeon$shortcuts = new ArrayList<>(3);

    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void cubeon$prepareMenu(CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (screen instanceof TitleScreen || screen instanceof PauseMenuAccessor pause && pause.cubeon$showsMenu()) {
            cubeon$placeShortcuts(screen);
        }
    }

    @Inject(method = "addDrawableChild", at = @At("RETURN"))
    private void cubeon$childAdded(CallbackInfoReturnable<?> ci) {
        cubeon$layout.invalidate();
    }

    @Inject(method = {"remove", "clearChildren"}, at = @At("RETURN"))
    private void cubeon$childRemoved(CallbackInfo ci) {
        cubeon$layout.invalidate();
    }

    @Unique
    private void cubeon$placeShortcuts(Screen screen) {
        if (!cubeon$layout.needsLayout(screen.width, screen.height)) return;
        for (ButtonWidget shortcut : cubeon$shortcuts) remove(shortcut);
        cubeon$shortcuts.clear();
        List<HomeMenu.Box> occupied = new ArrayList<>();
        for (Element child : screen.children()) {
            if (child instanceof ClickableWidget widget && widget.visible) {
                occupied.add(new HomeMenu.Box(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        List<HomeMenu.Box> slots = cubeon$layout.layout(screen.width, screen.height, occupied, 3);
        if (!slots.isEmpty()) {
            cubeon$add(slots.get(0), HomeMenu.SETTINGS,
                    () -> CubeonHudMenuScreen.openPage(MenuLayout.Page.MODS, screen));
            cubeon$add(slots.get(1), HomeMenu.COSMETICS, () -> SkinLibraryScreen.open(screen));
            cubeon$add(slots.get(2), HomeMenu.CHAT, () -> FriendsChatScreen.open(screen));
        }
        cubeon$layout.placed();
    }

    @Unique
    private void cubeon$add(HomeMenu.Box box, HomeMenu.Shortcut shortcut, Runnable task) {
        cubeon$shortcuts.add(addDrawableChild(new ShortcutButton(box, shortcut, task)));
    }
}
