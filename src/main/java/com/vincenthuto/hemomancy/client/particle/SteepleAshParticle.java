package com.vincenthuto.hemomancy.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * A flake of grey-white ash off the People's Steeple's flame: it is thrown off with the swing, slows, then tumbles and
 * drifts down, swaying, fading as it goes.
 */
public class SteepleAshParticle extends TextureSheetParticle {
	private final float spin;
	private final float sway;

	protected SteepleAshParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
			SpriteSet sprites) {
		super(level, x, y, z, 0, 0, 0);
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.lifetime = 30 + random.nextInt(25);
		this.quadSize = .035F + random.nextFloat() * .03F;
		this.gravity = .02F;
		this.friction = .9F;
		this.spin = (random.nextFloat() - .5F) * .3F;
		this.sway = random.nextFloat() * Mth.TWO_PI;
		this.alpha = .85F;
		this.hasPhysics = true;
		pickSprite(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		oRoll = roll;
		roll += spin;
		xd += Mth.sin(age * .25F + sway) * .0015F;
		zd += Mth.cos(age * .21F + sway) * .0015F;
		alpha = .85F * (1 - (float) age / lifetime);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static final class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
				double xd, double yd, double zd) {
			return new SteepleAshParticle(level, x, y, z, xd, yd, zd, sprites);
		}
	}
}
