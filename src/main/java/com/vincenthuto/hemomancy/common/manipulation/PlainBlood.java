package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Plain blood (the manipulation looks pass, 2026-12-07): the plain kit (Blood Lash, the Tendon Line, Venous Cling,
 * Blood Rush, Living Land and the Riposte parry) draws plain blood with no Temper or any Temper but Animus set at the
 * Staff Cradle, and Animus with Animus set (the owner's ruling). The server decides when it sends a cue and says so on
 * the cue: a strand in its own school code ({@code StrandCue}), the Tendon Line on its anchor, and the other plain-kit
 * cues in {@link #BIT} of the count, which the client reads once as the cue arrives and takes off before any look reads
 * the count. So the look never flips mid-cue, and an onlooker draws the caster's case without knowing their Temper.
 * Presentation only: nothing here changes what a manipulation does.
 */
public final class PlainBlood {
	/** The plain bit on a plain-kit cue's count: above every field a form packs into it, and below the sign. */
	public static final int BIT = 1 << 30;
	/** The plain kit, by memory id (the owner's list). */
	private static final Set<String> KIT = Set.of("blood_lash", "tendon_line", "venous_cling", "blood_rush", "living_land",
			"hematic_riposte");

	private PlainBlood() {
	}

	/** Plain blood with no Temper set or a Temper other than Animus; Animus with Animus set. */
	public static boolean drawsPlain(@Nullable EnumBloodTemper active) {
		return active != EnumBloodTemper.ANIMUS;
	}

	/** Whether {@code caster}'s plain kit draws plain blood, from the Temper the Staff Cradle set (server side). */
	public static boolean drawsPlain(Player caster) {
		return drawsPlain(Moveset.activeTemper(caster).orElse(null));
	}

	public static boolean inKit(@Nullable String id) {
		return id != null && KIT.contains(id);
	}

	public static boolean inKit(@Nullable BloodManipulation manipulation) {
		return manipulation != null && inKit(manipulation.getName());
	}

	/**
	 * The cue forms whose count carries {@link #BIT}: the plain kit's own, the impact its strikes raise, and the shared
	 * bursts a world answer throws as plain blood (chum's splash, a brood's birth).
	 */
	public static boolean carries(Form form) {
		return switch (form) {
			case RUSH, RIPOSTE, RIPOSTE_STRIKE, ANIMUS_IMPACT, ANIMUS_CONJURE, CAST_IMPACT, BLOOD_SPLASH,
				 PLAIN_LOOK_1, PLAIN_LOOK_2, PLAIN_LOOK_3, PLAIN_LOOK_4, PLAIN_LOOK_5, PLAIN_LOOK_6, PLAIN_LOOK_7,
				 PLAIN_LOOK_8 -> true;
			default -> false;
		};
	}

	/** {@code count} with the plain bit set to {@code plain}. */
	public static int mark(int count, boolean plain) {
		return plain ? count | BIT : count & ~BIT;
	}

	/** {@code count} marked for a cue {@code caster} sends with their plain kit. */
	public static int forCaster(Player caster, int count) {
		return mark(count, drawsPlain(caster));
	}

	/** Whether a received cue says plain blood. */
	public static boolean marked(ManipulationVisualPacket packet) {
		return carries(packet.form()) && (packet.count() & BIT) != 0;
	}

	/** The cue as its look reads it: the plain bit taken off, every other field as sent. */
	public static ManipulationVisualPacket unmarked(ManipulationVisualPacket packet) {
		if (!carries(packet.form()) || (packet.count() & BIT) == 0) return packet;
		return new ManipulationVisualPacket(packet.form(), packet.entityId(), packet.from(), packet.to(), packet.radius(),
				packet.ticks(), packet.count() & ~BIT);
	}

	/**
	 * Whether a landed hit's impact draws plain blood: a plain-kit hit by a player draws their case. Any other hit draws
	 * its own school, as it did.
	 */
	public static boolean impactDrawsPlain(@Nullable String ability, @Nullable Entity attacker) {
		return inKit(ability) && attacker instanceof Player player && drawsPlain(player);
	}
}
