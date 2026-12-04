package com.winterheart.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.winterheart.client.atmosphere.ClientWinterState;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class FootprintParticle extends TextureSheetParticle {
    private final float yawRad;
    private final boolean spiritGlow;

    protected FootprintParticle(ClientLevel level, double x, double y, double z,
                                float yawRad, boolean spiritGlow, SpriteSet sprites) {
        super(level, x, y, z, 0.0, 0.0, 0.0);
        this.yawRad = yawRad;
        this.spiritGlow = spiritGlow;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.quadSize = spiritGlow ? 0.16F : 0.14F;
        this.lifetime = 320; // ~16 seconds in calm weather
        this.setColor(spiritGlow ? 0.45F : 0.78F, spiritGlow ? 0.96F : 0.85F, spiritGlow ? 0.94F : 0.92F);
        this.alpha = spiritGlow ? 0.85F : 0.65F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        // Fade ~2.5x faster during active blizzards as wind sweeps tracks away
        int step = ClientWinterState.getBlizzardIntensity() > 0.65f ? 3 : 1;
        this.age += step;
        if (this.age >= this.lifetime) {
            this.remove();
            return;
        }
        float lifeFrac = 1.0F - ((float) this.age / (float) this.lifetime);
        this.alpha = (spiritGlow ? 0.85F : 0.65F) * lifeFrac;
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 camPos = camera.getPosition();
        float cx = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
        float cy = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
        float cz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());

        float size = this.getQuadSize(partialTicks);
        float cos = Mth.cos(this.yawRad) * size;
        float sin = Mth.sin(this.yawRad) * size;

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = spiritGlow ? LightTexture.FULL_BRIGHT : this.getLightColor(partialTicks);

        // Flat ground-aligned double-sided quad rotated by entity walking yaw
        addCorner(buffer, cx - cos + sin, cy, cz - sin - cos, u0, v1, light);
        addCorner(buffer, cx - cos - sin, cy, cz - sin + cos, u0, v0, light);
        addCorner(buffer, cx + cos - sin, cy, cz + sin + cos, u1, v0, light);
        addCorner(buffer, cx + cos + sin, cy, cz + sin - cos, u1, v1, light);

        addCorner(buffer, cx + cos + sin, cy, cz + sin - cos, u1, v1, light);
        addCorner(buffer, cx + cos - sin, cy, cz + sin + cos, u1, v0, light);
        addCorner(buffer, cx - cos - sin, cy, cz - sin + cos, u0, v0, light);
        addCorner(buffer, cx - cos + sin, cy, cz - sin - cos, u0, v1, light);
    }

    private void addCorner(VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(x, y, z)
                .setUv(u, v)
                .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
                .setLight(light);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final boolean spiritGlow;

        public Provider(SpriteSet sprites, boolean spiritGlow) {
            this.sprites = sprites;
            this.spiritGlow = spiritGlow;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new FootprintParticle(level, x, y, z, (float) xSpeed, spiritGlow, sprites);
        }
    }
}
