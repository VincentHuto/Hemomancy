package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Lux's focus (blood moveset, stage 3; {@link LuxFocusRules} holds its numbers): the one body each caster is heating,
 * fed by the glint, the pane and the searchlight, and spent by the flash and the White Verdict. Heat is worked out when
 * read, from what it was left at and the game ticks since: it holds through the afterglow, then falls away. The focus
 * is lost when its body dies or goes, leaves {@link LuxFocusRules#LOST_RANGE} or the caster's dimension.
 *
 * <p>The foci are a session map, cleared through {@code TransientServerStateEvents} and on logout. Server only.
 */
public final class LuxFocus {
	private static final Map<UUID, Focus> FOCI = new HashMap<>();

	private LuxFocus() {
	}

	/** One caster's focus: the body, its level, the heat it was left at and when. */
	private static final class Focus {
		final int body;
		final ResourceKey<Level> level;
		double heat;
		long fedAt;

		Focus(int body, ResourceKey<Level> level, double heat, long fedAt) {
			this.body = body;
			this.level = level;
			this.heat = heat;
			this.fedAt = fedAt;
		}
	}

	// ── Feeding ──

	/**
	 * One feed of {@code kind} to {@code body}: on the focus it adds its share; to another body it takes the focus only
	 * while the focus is cold. Returns whether it landed on the focus (the body is the focus after it).
	 */
	public static boolean feed(ServerPlayer player, LivingEntity body, LuxFocusRules.Feed kind) {
		if (player == null || body == null || !body.isAlive()) return false;
		long now = now(player);
		Focus focus = current(player);
		boolean onFocus = focus == null || focus.body == body.getId();
		LuxFocusRules.Fed fed = LuxFocusRules.feed(kind, onFocus, focus == null ? 0.0D : heatNow(focus, now));
		if (!fed.landed()) return false;
		if (focus == null || focus.body != body.getId()) {
			FOCI.put(player.getUUID(), new Focus(body.getId(), player.level().dimension(), fed.heat(), now));
		} else {
			focus.heat = fed.heat();
			focus.fedAt = now;
		}
		return true;
	}

	/** A melee striker glared by the pane always takes the focus: the old one is dropped and heat starts again. */
	public static void take(ServerPlayer player, LivingEntity body) {
		if (player == null || body == null || !body.isAlive()) return;
		FOCI.put(player.getUUID(), new Focus(body.getId(), player.level().dimension(), LuxFocusRules.MELEE_TAKE, now(player)));
	}

	/** Spends the focus's heat (a flash, a Verdict): it goes to nothing; the body stays the focus. Returns what it was. */
	public static double spend(ServerPlayer player) {
		Focus focus = current(player);
		if (focus == null) return 0.0D;
		double was = heatNow(focus, now(player));
		focus.heat = 0.0D;
		focus.fedAt = now(player);
		return was;
	}

	// ── Reading ──

	/** The heat on {@code player}'s focus now, 0 to 1; nothing without one. */
	public static double heat(Player player) {
		if (!(player instanceof ServerPlayer server)) return 0.0D;
		Focus focus = current(server);
		return focus == null ? 0.0D : heatNow(focus, now(server));
	}

	/** {@code player}'s focus body, or null when there is none or it was lost. */
	@Nullable
	public static LivingEntity focus(ServerPlayer player) {
		Focus focus = current(player);
		return focus == null ? null : player.level().getEntity(focus.body) instanceof LivingEntity body ? body : null;
	}

	/** Whether {@code body} is {@code player}'s focus now. */
	public static boolean isFocus(ServerPlayer player, LivingEntity body) {
		Focus focus = current(player);
		return focus != null && body != null && focus.body == body.getId();
	}

	/** Test hook: makes {@code body} the focus at {@code heat}, fed now. */
	public static void set(ServerPlayer player, LivingEntity body, double heat) {
		FOCI.put(player.getUUID(), new Focus(body.getId(), player.level().dimension(),
				Math.max(0.0D, Math.min(LuxFocusRules.FULL, heat)), now(player)));
	}

	/** The focus if it still stands: a lost one is forgotten here. */
	@Nullable
	private static Focus current(ServerPlayer player) {
		Focus focus = FOCI.get(player.getUUID());
		if (focus == null) return null;
		boolean lost = !player.level().dimension().equals(focus.level)
				|| !(player.level().getEntity(focus.body) instanceof LivingEntity body) || !body.isAlive() || body.isRemoved()
				|| body.distanceToSqr(player) > LuxFocusRules.LOST_RANGE * LuxFocusRules.LOST_RANGE;
		if (lost) {
			FOCI.remove(player.getUUID());
			return null;
		}
		return focus;
	}

	private static double heatNow(Focus focus, long now) {
		return LuxFocusRules.decayed(focus.heat, now - focus.fedAt);
	}

	private static long now(ServerPlayer player) {
		return player.level().getGameTime();
	}

	// ── Session state ──

	public static void clearSessionState() {
		FOCI.clear();
	}

	public static void logout(Player player) {
		FOCI.remove(player.getUUID());
	}
}
