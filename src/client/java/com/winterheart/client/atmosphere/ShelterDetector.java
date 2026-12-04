package com.winterheart.client.atmosphere;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;

/**
 * Estimates how enclosed/sheltered the client player is [0.0 = open field .. 1.0 = cozy indoor shelter].
 */
public final class ShelterDetector {
    private static int tickCounter = 0;
    private static float smoothedShelter = 0.0f;

    private ShelterDetector() {
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null) {
            smoothedShelter = 0.0f;
            ClientWinterState.setShelterFactor(0.0f);
            return;
        }

        if (++tickCounter % 5 == 0) {
            float target = computeRawShelter(level, player.blockPosition());
            smoothedShelter += (target - smoothedShelter) * 0.35f;
            ClientWinterState.setShelterFactor(smoothedShelter);
        }
    }

    private static float computeRawShelter(ClientLevel level, BlockPos pos) {
        boolean hasRoof = !level.canSeeSky(pos.above());
        if (!hasRoof) {
            // Even without a direct roof, check close overhanging walls
            int walls = countSurroundingWalls(level, pos.above(), 4);
            return walls * 0.08f;
        }

        int walls = countSurroundingWalls(level, pos.above(), 7);
        float enclosure = 0.45f + (walls / 4.0f) * 0.55f;
        return Math.max(0.0f, Math.min(1.0f, enclosure));
    }

    private static int countSurroundingWalls(ClientLevel level, BlockPos origin, int range) {
        int hit = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int d = 1; d <= range; d++) {
                BlockPos check = origin.relative(dir, d);
                if (level.getBlockState(check).isSolidRender(level, check)
                        || level.getBlockState(check.above()).isSolidRender(level, check.above())) {
                    hit++;
                    break;
                }
            }
        }
        return hit;
    }
}
