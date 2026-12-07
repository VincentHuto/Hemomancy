package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import com.vincenthuto.hemomancy.common.world.ground.DarkFields;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Where Tenebris decides shade (blood moveset, stage 3): the raw light at a place, then what darkens it synthetically.
 * A pool of blood turned to shade counts on both sides, read from the synced pools. Beyond it the server reads its own
 * records (Black Veils and Eclipse Wells through {@link BlackVeilCovenantManager}, hung fields and carried domes through
 * {@link DarkFields#shades}); a client reads its mirror of the cues it has received
 * ({@link ClientBridge#syntheticShade}), which only predicts: where the two disagree the server's answer stands. The
 * rule itself is {@link ShadeRules}. Safe on both sides.
 */
public final class TenebrisShade {
	private TenebrisShade() {
	}

	/** Whether {@code pos} is in shade: raw light {@link ShadeRules#MAX_LIGHT} or less, or synthetic dark. */
	public static boolean dark(Level level, BlockPos pos) {
		if (level == null || pos == null) return false;
		return ShadeRules.dark(rawLight(level, pos), synthetic(level, pos));
	}

	/** Whether the shade step may land at {@code pos}: shade, or anywhere with a full Phantasmal Bloodlust set. */
	public static boolean stepLanding(Level level, BlockPos pos, boolean phantasmal) {
		if (level == null || pos == null) return false;
		return ShadeRules.stepLanding(rawLight(level, pos), !phantasmal && synthetic(level, pos), phantasmal);
	}

	/**
	 * The raw light at {@code pos}. The server keeps its sky darkening current; a client level works its own out only
	 * when it loads, so a client reading here takes the darkening from the hour now ({@link ShadeRules#skyDarken}).
	 */
	public static int rawLight(Level level, BlockPos pos) {
		if (!level.isClientSide) return level.getMaxLocalRawBrightness(pos);
		return level.getMaxLocalRawBrightness(pos, ShadeRules.skyDarken(level.getRainLevel(1.0F), level.getThunderLevel(1.0F),
				level.getTimeOfDay(1.0F)));
	}

	/**
	 * Whether something synthetic darkens {@code pos}: a pool of blood turned to shade, a veil, a well, a hung field or a
	 * carried dome. Turned pools are synced on their chunks, so both sides read them alike; any turned Tenebris pool is
	 * shade for anyone, as a Black Veil is (ground blood, stage 3).
	 */
	public static boolean synthetic(Level level, BlockPos pos) {
		if (BloodPools.turnedCovers(level, pos, EnumBloodTemper.TENEBRIS)) return true;
		if (level.isClientSide) return ClientBridge.get().syntheticShade(pos);
		return BlackVeilCovenantManager.isSyntheticDarkness(level, pos) || DarkFields.shades(level, pos);
	}
}
