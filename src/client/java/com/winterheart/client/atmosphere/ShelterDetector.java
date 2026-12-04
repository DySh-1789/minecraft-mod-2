package com.winterheart.client.atmosphere;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Estimates how enclosed/sheltered the client player is [0.0 = open field .. 1.0 = cozy indoor shelter].
 */
public final class ShelterDetector {
    private static final BlockPos.MutableBlockPos WORK_POS = new BlockPos.MutableBlockPos();
    private static final BlockPos.MutableBlockPos ABOVE_POS = new BlockPos.MutableBlockPos();
    private static int tickCounter = 0;
    private static float smoothedShelter = 0.0f;

    private ShelterDetector() {
    }

    public static void reset() {
        tickCounter = 0;
        smoothedShelter = 0.0f;
        ClientWinterState.setShelterFactor(0.0f);
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || !level.dimension().equals(Level.OVERWORLD)) {
            smoothedShelter = 0.0f;
            ClientWinterState.setShelterFactor(0.0f);
            return;
        }
        if (client.isPaused()) return;

        if (++tickCounter % 5 == 0) {
            float target = computeRawShelter(level, player.getBlockX(), player.getBlockY() + 1, player.getBlockZ());
            smoothedShelter += (target - smoothedShelter) * 0.35f;
            ClientWinterState.setShelterFactor(smoothedShelter);
        }
    }

    private static float computeRawShelter(ClientLevel level, int x, int eyeY, int z) {
        WORK_POS.set(x, eyeY, z);
        boolean hasRoof = !level.canSeeSky(WORK_POS);
        if (!hasRoof) {
            int walls = countSurroundingWalls(level, x, eyeY, z, 4);
            return walls * 0.08f;
        }

        int walls = countSurroundingWalls(level, x, eyeY, z, 7);
        float enclosure = 0.45f + (walls / 4.0f) * 0.55f;
        return Math.max(0.0f, Math.min(1.0f, enclosure));
    }

    private static int countSurroundingWalls(ClientLevel level, int ox, int oy, int oz, int range) {
        int hit = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            int dx = dir.getStepX();
            int dz = dir.getStepZ();
            for (int d = 1; d <= range; d++) {
                int cx = ox + dx * d;
                int cz = oz + dz * d;
                WORK_POS.set(cx, oy, cz);
                ABOVE_POS.set(cx, oy + 1, cz);
                if (level.getBlockState(WORK_POS).isSolidRender(level, WORK_POS)
                        || level.getBlockState(ABOVE_POS).isSolidRender(level, ABOVE_POS)) {
                    hit++;
                    break;
                }
            }
        }
        return hit;
    }
}
