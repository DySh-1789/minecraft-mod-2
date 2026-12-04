package com.winterheart.client.atmosphere;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.registry.WinterheartBlocks;
import com.winterheart.registry.WinterheartParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks footsteps of nearby living entities across snowy ground and spawns fading horizontal footprint particles.
 */
public final class SnowFootprintTracker {
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, Boolean> LEFT_STEP = new HashMap<>();
    private static final Map<UUID, Long> LAST_SEEN_TICK = new HashMap<>();
    private static final BlockPos.MutableBlockPos FEET_POS = new BlockPos.MutableBlockPos();
    private static final BlockPos.MutableBlockPos BELOW_POS = new BlockPos.MutableBlockPos();
    private static ClientLevel lastLevel = null;

    private SnowFootprintTracker() {
    }

    public static void tick(Minecraft client) {
        ClientLevel level = client.level;
        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }
        if (!WinterheartConfig.get().footprintsEnabled) return;
        if (level == null || client.player == null || client.isPaused()) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        long gameTime = level.getGameTime();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(24.0))) {
            if (!entity.onGround() || entity.isSpectator()) continue;

            UUID id = entity.getUUID();
            LAST_SEEN_TICK.put(id, gameTime);
            Vec3 now = entity.position();
            Vec3 prev = LAST_POS.get(id);
            if (prev == null) {
                LAST_POS.put(id, now);
                continue;
            }

            double dx = now.x - prev.x;
            double dz = now.z - prev.z;
            if (dx * dx + dz * dz < 0.42) continue;

            LAST_POS.put(id, now);

            FEET_POS.set(entity.getBlockX(), entity.getBlockY(), entity.getBlockZ());
            BELOW_POS.set(FEET_POS.getX(), FEET_POS.getY() - 1, FEET_POS.getZ());
            BlockState atFeet = level.getBlockState(FEET_POS);
            BlockState below = level.getBlockState(BELOW_POS);

            boolean onSnow = atFeet.is(Blocks.SNOW) || atFeet.is(Blocks.POWDER_SNOW)
                    || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW)
                    || below.is(Blocks.POWDER_SNOW)
                    || below.is(WinterheartBlocks.FROST_SAND);
            if (!onSnow) continue;

            boolean left = !LEFT_STEP.getOrDefault(id, false);
            LEFT_STEP.put(id, left);

            float yawRad = (float) Math.toRadians(entity.getYRot());
            // Left perpendicular vector in MC yaw space is (+cos(yaw), +sin(yaw))
            double sideOffset = left ? 0.14 : -0.14;
            double fx = now.x + Math.cos(yawRad) * sideOffset;
            double fz = now.z + Math.sin(yawRad) * sideOffset;
            double fy;
            if (atFeet.is(Blocks.SNOW)) {
                fy = FEET_POS.getY() + Math.max(0.0, atFeet.getShape(level, FEET_POS).max(Direction.Axis.Y)) + 0.015;
            } else {
                fy = now.y + 0.015;
            }

            // Guiding stag tracks are emitted from the server via FootprintSpawnPayload to prevent duplicates
            level.addParticle(
                    WinterheartParticles.SNOW_FOOTPRINT,
                    fx, fy, fz,
                    yawRad, 0.0, 0.0
            );
        }

        if (gameTime % 100 == 0 && !LAST_SEEN_TICK.isEmpty()) {
            Iterator<Map.Entry<UUID, Long>> it = LAST_SEEN_TICK.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Long> entry = it.next();
                if (gameTime - entry.getValue() > 100L) {
                    UUID key = entry.getKey();
                    it.remove();
                    LAST_POS.remove(key);
                    LEFT_STEP.remove(key);
                }
            }
        }
    }

    public static void clear() {
        LAST_POS.clear();
        LEFT_STEP.clear();
        LAST_SEEN_TICK.clear();
        lastLevel = null;
    }
}
