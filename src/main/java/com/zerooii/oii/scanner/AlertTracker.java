package com.zerooii.oii.scanner;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tracks alerted block positions and base detection zones to prevent
 * duplicate alerts during a play session.
 *
 * - Individual blocks: once alerted, never alert again (even if player
 *   leaves and comes back to the same area)
 * - Base zones: 100-block exclusion radius around detected bases prevents
 *   the same cluster from triggering "Found base" multiple times
 */
public class AlertTracker {

    // All block positions that have been alerted (toast shown)
    private final Set<Long> alertedBlocks = new HashSet<>();

    // Centers of detected bases (100-block exclusion zone each)
    private final List<BlockPos> baseAlertCenters = new ArrayList<>();

    private static final double BASE_EXCLUSION_RADIUS = 100.0;

    /**
     * Check if a block position has already been alerted.
     */
    public boolean isAlerted(BlockPos pos) {
        return alertedBlocks.contains(pos.asLong());
    }

    /**
     * Mark a block position as alerted.
     */
    public void markAlerted(BlockPos pos) {
        alertedBlocks.add(pos.asLong());
    }

    /**
     * Check if a position is within any base exclusion zone.
     * Blocks in exclusion zones should NOT be counted toward base detection thresholds.
     */
    public boolean isInBaseZone(BlockPos pos) {
        for (BlockPos center : baseAlertCenters) {
            double distance = Math.sqrt(center.getSquaredDistance(pos));
            if (distance <= BASE_EXCLUSION_RADIUS) {
                return true;
            }
        }
        return false;
    }

    /**
     * Add a new base exclusion zone centered at the given position.
     */
    public void addBaseZone(BlockPos center) {
        baseAlertCenters.add(center.toImmutable());
    }

    /**
     * Get the number of alerted blocks (for debug/HUD display).
     */
    public int getAlertedCount() {
        return alertedBlocks.size();
    }

    /**
     * Clear all tracking data (called on disconnect).
     */
    public void clear() {
        alertedBlocks.clear();
        baseAlertCenters.clear();
    }
}
