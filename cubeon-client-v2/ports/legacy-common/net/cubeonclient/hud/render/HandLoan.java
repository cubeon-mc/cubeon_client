package net.cubeonclient.hud.render;

import net.cubeonclient.hud.mixin.client.FreelookHandsMixin;
import net.cubeonclient.hud.modules.impl.render.ShieldModule;
import net.cubeonclient.hud.modules.impl.render.SmallItemsModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

/** Lend render-only stacks; never change the player's inventory or send a packet. */
public final class HandLoan {
    private final FreelookHandsMixin hands;
    private final ItemStack main;
    private final ItemStack off;

    private HandLoan(FreelookHandsMixin hands) {
        this.hands = hands;
        this.main = hands.cubeonclient$mainItem();
        this.off = hands.cubeonclient$offItem();
    }

    public static HandLoan give(LocalPlayer player, ItemInHandRenderer renderer) {
        var hands = (FreelookHandsMixin) renderer;
        ItemStack sample = SmallItemsModule.lentMainHand(hands.cubeonclient$mainItem());
        if (sample == null && !ShieldModule.previewing()) return null;
        var loan = new HandLoan(hands);
        if (sample != null) hands.cubeonclient$mainItem(sample);
        if (ShieldModule.previewing()) {
            boolean main = loan.main.getItem() instanceof ShieldItem;
            ItemStack shield = main ? loan.main : loan.off.getItem() instanceof ShieldItem ? loan.off : ShieldModule.lentShield();
            if (main) hands.cubeonclient$mainItem(shield);
            else hands.cubeonclient$offItem(shield);
            if (ShieldModule.raisedInPreview()) ShieldModule.pose(player, main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, shield);
        }
        return loan;
    }

    public void takeBack() {
        hands.cubeonclient$mainItem(main);
        hands.cubeonclient$offItem(off);
        ShieldModule.unpose();
    }
}
