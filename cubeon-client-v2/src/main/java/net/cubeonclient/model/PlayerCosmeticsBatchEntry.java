package net.cubeonclient.model;

import java.util.UUID;

public record PlayerCosmeticsBatchEntry(
   UUID uuid, long revision, boolean active, boolean unchanged, String skin, String mojangCape, long appearanceRevision, PlayerCosmeticsDto cosmetics
) {
}
