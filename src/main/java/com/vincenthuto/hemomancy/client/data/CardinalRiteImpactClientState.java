package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/** Short-lived camera impulse for the daemon's arrival at its caster. */
public final class CardinalRiteImpactClientState {
	private int durationTicks;
	private int remainingTicks;
	private int seed;
	private float strength = 1.0F;

	public void start(int durationTicks, int seed) {
		start(durationTicks, seed, 1.0F);
	}

	/** An impulse at a share of the full shake: 1 is the daemon's arrival, less is a lighter rumble. */
	public void start(int durationTicks, int seed, float strength) {
		this.durationTicks = Math.max(1, durationTicks);
		this.remainingTicks = this.durationTicks;
		this.seed = seed;
		this.strength = Math.max(0.0F, strength);
	}

	public void tick() {
		if (remainingTicks > 0) remainingTicks--;
	}

	public void clear() {
		durationTicks = 0;
		remainingTicks = 0;
		seed = 0;
		strength = 1.0F;
	}

	public boolean isActive() {
		return remainingTicks > 0;
	}

	public float pitchShake(float partialTick) {
		if (!isActive()) return 0.0F;
		float elapsed = durationTicks - remainingTicks + HemoEasing.clamp01(partialTick);
		float envelope = 1.0F - HemoEasing.clamp01(elapsed / durationTicks);
		float direction = (seed & 1) == 0 ? 1.0F : -1.0F;
		return direction * 3.2F * strength * envelope
				* (float) Math.cos(elapsed * Math.PI * 1.35F);
	}

	public float rollShake(float partialTick) {
		return pitchShake(partialTick) * 0.42F;
	}
}
