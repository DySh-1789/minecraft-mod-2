package com.winterheart.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class GeothermalSteamParticle extends TextureSheetParticle {
    protected GeothermalSteamParticle(ClientLevel level, double x, double y, double z,
                                      double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx + (random.nextDouble() - 0.5) * 0.01;
        this.yd = Math.max(0.02, vy);
        this.zd = vz + (random.nextDouble() - 0.5) * 0.01;
        this.gravity = -0.005F;
        this.friction = 0.97F;
        this.quadSize = 0.16F + random.nextFloat() * 0.1F;
        this.lifetime = 45 + random.nextInt(25);
        this.setColor(0.92F, 0.96F, 0.99F);
        this.alpha = 0.52F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.quadSize += 0.003F;
        this.alpha = 0.52F * (1.0F - (float) this.age / (float) this.lifetime);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double vx, double vy, double vz) {
            return new GeothermalSteamParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
