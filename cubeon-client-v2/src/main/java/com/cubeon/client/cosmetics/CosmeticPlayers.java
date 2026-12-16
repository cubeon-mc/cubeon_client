package com.cubeon.client.cosmetics;

import net.cubeonclient.hud.modules.impl.player.CosmeticsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import java.util.WeakHashMap;

/** Native player identity, visibility and individual animation trackers. */
public final class CosmeticPlayers {
    private static final WeakHashMap<Player, CosmeticAnimation.Tracker> MOTION = new WeakHashMap<>();
    private static Object world;
    private CosmeticPlayers() { }
    /** Selection-only query: layer visibility must not advance animation time. */
    public static CosmeticSelection.Items selection(Player player) {
        Minecraft client = Minecraft.getInstance();
        if (!CosmeticsModule.isCosmeticsEnabled() || client == null || client.player == null || client.level == null) return null;
        boolean local = player == client.player;
        if (player.isInvisible() || player.isSpectator()
                || !local && (!CosmeticsModule.showOthers() || player.distanceToSqr(client.player) > 4096)) return null;
        RemoteCosmetics.context(client.level, CosmeticsModule.showOthers());
        return local ? CosmeticSelection.snapshot() : RemoteCosmetics.get(player.getName().getString());
    }
    public static CosmeticView view(int id, float age, boolean gliding) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.level == null) return null;
        var entity = client.level.getEntity(id);
        return entity instanceof Player player ? view(player, age, gliding) : null;
    }
    public static CosmeticView view(Player player, float age, boolean gliding) {
        Minecraft client = Minecraft.getInstance();
        if (!CosmeticsModule.isCosmeticsEnabled() || client == null || client.player == null || client.level == null) return null;
        RemoteCosmetics.context(client.level, CosmeticsModule.showOthers());
        if (world != client.level) { world = client.level; MOTION.clear(); }
        boolean local = player == client.player;
        if (player.isInvisible() || player.isSpectator()
                || !local && (!CosmeticsModule.showOthers() || player.distanceToSqr(client.player) > 4096)) return null;
        CosmeticSelection.Items items = local ? CosmeticSelection.snapshot()
                : RemoteCosmetics.get(player.getName().getString());
        if (items.empty()) {
            MOTION.remove(player);
            return null;
        }
        var motion = MOTION.computeIfAbsent(player, ignored -> new CosmeticAnimation.Tracker());
        CosmeticAnimation.Frame frame = CosmeticsModule.animations()
                ? motion.sample(age, (float) player.getDeltaMovement().horizontalDistance() * 4,
                    gliding, player.isSprinting(), local
                        ? WingAction.INSTANCE.elapsed(client.player, client.level, age) : -1f,
                    CosmeticSelection.orbitalAura(items))
                : motion.disabled();
        return new CosmeticView(items, frame);
    }
}
