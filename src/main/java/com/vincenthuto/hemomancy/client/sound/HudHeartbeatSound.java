package com.vincenthuto.hemomancy.client.sound;

import com.vincenthuto.hemomancy.client.screen.overlay.bloodhud.HudHeartbeat;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * The HUD's heart made audible: a quiet beat on each stroke of {@link HudHeartbeat} while the body's blood runs low,
 * louder as it empties and silent above {@link #LOW_RATIO}. It reads the HUD's own clock, so it stops under
 * {@code /tick freeze} and while paused, as the drawn beat does.
 */
public final class HudHeartbeatSound {
	/** Blood share at and above which the heart is not heard. */
	public static final float LOW_RATIO = 0.4f;
	private static final float QUIET = 0.12f;
	private static final float LOUDEST = 0.35f;
	private static final RandomSource RANDOM = RandomSource.create();
	private static long lastBeat = Long.MIN_VALUE;

	private HudHeartbeatSound() {
	}

	/** Called each HUD frame with the HUD clock in seconds and the body's blood share. */
	public static void frame(Minecraft mc, float seconds, float bloodRatio) {
		float period = 60f / HudHeartbeat.bpm(bloodRatio);
		long beat = (long) Math.floor(seconds / period);
		if (beat == lastBeat) return;
		boolean fresh = lastBeat != Long.MIN_VALUE && beat == lastBeat + 1;
		lastBeat = beat;
		if (!fresh || bloodRatio >= LOW_RATIO || mc.player == null || !mc.player.isAlive()) return;
		float low = 1f - bloodRatio / LOW_RATIO;
		float volume = QUIET + (LOUDEST - QUIET) * low;
		mc.getSoundManager().play(new SimpleSoundInstance(SoundInit.UI_HUD_HEARTBEAT.get().getLocation(),
				SoundSource.PLAYERS, volume, 0.97f + RANDOM.nextFloat() * 0.06f, RANDOM, false, 0,
				SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true));
	}
}
