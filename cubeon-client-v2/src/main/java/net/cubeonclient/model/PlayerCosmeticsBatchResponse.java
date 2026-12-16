package net.cubeonclient.model;

import java.util.List;

public record PlayerCosmeticsBatchResponse(List<PlayerCosmeticsBatchEntry> players, int refreshAfterSeconds) {
}
