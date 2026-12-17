package com.vincenthuto.hemomancy.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public final class RoostMosquitoParticle extends TextureSheetParticle {
    private final SpriteSet wings;
    private final float phase;

    private RoostMosquitoParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz, SpriteSet wings) {
        super(level, x, y, z, vx, vy, vz);
        this.wings = wings;
        phase = random.nextFloat() * 6.28F;
        xd = vx;
        yd = vy;
        zd = vz;
        friction = 0.98F;
        lifetime = 32 + random.nextInt(20);
        quadSize = 0.075F;
        hasPhysics = false;
        setSprite(wings.get(0, 1));
    }

    @Override
    public void tick() {
        super.tick();
        yd += Math.sin(age * 0.4F + phase) * 0.006;
        setSprite(wings.get(age & 1, 1));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet wings) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new RoostMosquitoParticle(level, x, y, z, vx, vy, vz, wings);
        }
    }
}
