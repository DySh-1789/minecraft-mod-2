package com.winterheart.client.atmosphere;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.entity.FrostStagEntity;
import com.winterheart.registry.WinterheartParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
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

    private SnowFootprintTracker() {
    }

    public static void tick(Minecraft client) {
        if (!WinterheartConfig.get().footprintsEnabled) return;
        ClientLevel level = client.level;
        if (level == null || client.player == null || client.isPaused()) return;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(24.0))) {
            if (!entity.onGround() || entity.isSpectator()) continue;

            UUID id = entity.getUUID();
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

            BlockPos feetPos = entity.blockPosition();
            BlockState atFeet = level.getBlockState(feetPos);
            BlockState below = level.getBlockState(feetPos.below());

            boolean onSnow = atFeet.is(Blocks.SNOW) || atFeet.is(Blocks.POWDER_SNOW)
                    || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.SNOW)
                    || below.is(com.winterheart.registry.WinterheartBlocks.FROST_SAND);
            if (!onSnow) continue;

            boolean left = !LEFT_STEP.getOrDefault(id, false);
            LEFT_STEP.put(id, left);

            float yawRad = (float) Math.toRadians(entity.getYRot());
            double sideOffset = (left ? -0.14 : 0.14);
            double fx = now.x + Math.cos(yawRad) * sideOffset;
            double fz = now.z + Math.sin(yawRad) * sideOffset;
            double fy = atFeet.is(Blocks.SNOW)
                    ? feetPos.getY() + atFeet.getShape(level, feetPos).max(net.minecraft.core.Direction.Axis.Y) + 0.015
                    : Math.floor(now.y) + 0.015;

            boolean spirit = entity instanceof FrostStagEntity;
            // Pass entity yaw via velocity X slot so FootprintParticle aligns with walking direction
            level.addParticle(
                    spirit ? WinterheartParticles.SPIRIT_FOOTPRINT : WinterheartParticles.SNOW_FOOTPRINT,
                    fx, fy, fz,
                    yawRad, 0.0, 0.0
            );
        }

        if (level.getGameTime() % 200 == 0) {
            Iterator<UUID> it = LAST_POS.keySet().iterator();
            while (it.hasNext()) {
                UUID key = it.next();
                if (level.getPlayerByUUID(key) == null && LAST_POS.size() > 64) {
                    it.remove();
                    LEFT_STEP.remove(key);
                }
            }
        }
    }

    public static void clear() {
        LAST_POS.clear();
        LEFT_STEP.clear();
    }
}
