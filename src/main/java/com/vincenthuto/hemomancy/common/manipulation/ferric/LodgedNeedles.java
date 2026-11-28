package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Lodged needles (blood moveset, stage 3): the count of forged needles a body carries beside its Lodestone, kept on
 * Lodestone's own {@code SchoolCombatState} entry (its {@code needles} field), so it is saved and synced with it and
 * falls out with it. Lodestone's levels stay 1. {@link LodgedNeedleRules} holds the numbers.
 *
 * <p>Only a forged needle a player loosed lodges, and only the first of each volley to reach a body: a needle is tagged
 * with its {@link Volley} where it is spawned ({@link #tag}), and the hit lodges once Lodestone has been laid by the
 * shared school commit ({@link #onNeedleHit}, after it). An untagged needle (a Will's, a Drudge's, Vesper's) wounds and
 * lays Lodestone through the ordinary school path, and never lodges. The Retort's barb lodges directly ({@link #lodge}).
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LodgedNeedles {
	/**
	 * One loosing of forged needles by a player: a flick, a burst, a fan, a hold's release, an R volley, a Choir pulse,
	 * a barb. Each body it reaches takes one needle at most. A full Lance volley also pins.
	 */
	public static final class Volley {
		final UUID caster;
		final boolean pins;
		final Set<UUID> lodged = new HashSet<>();

		private Volley(UUID caster, boolean pins) {
			this.caster = caster;
			this.pins = pins;
		}
	}

	/** Each live tagged needle's volley. Weak: a needle that is gone takes its tag with it. Server only. */
	private static final Map<BloodNeedleEntity, Volley> TAGS = new WeakHashMap<>();

	private LodgedNeedles() {
	}

	/** A new volley loosed by {@code caster}; {@code pins} for a full Lance volley. */
	public static Volley volley(ServerPlayer caster, boolean pins) {
		return new Volley(caster.getUUID(), pins);
	}

	/** Marks {@code needle} as part of {@code volley}, so its first hit on each body lodges. */
	public static void tag(BloodNeedleEntity needle, Volley volley) {
		if (needle != null && volley != null && !needle.level().isClientSide) TAGS.put(needle, volley);
	}

	/** Needles lodged in {@code body} now; 0 when it carries no Lodestone. Both sides (a client reads the synced entry). */
	public static int count(LivingEntity body) {
		if (body == null || !SchoolStates.has(body, SchoolState.LODESTONE)) return 0;
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(SchoolState.LODESTONE);
		return entry == null ? 0 : Math.max(0, entry.needles);
	}

	/** Whether {@code body} is needled: one or more lodged. */
	public static boolean needled(LivingEntity body) {
		return LodgedNeedleRules.needled(count(body));
	}

	/** The count {@code caster} builds a body to: three, or five in a full Edacious set. */
	public static int cap(@Nullable Entity caster) {
		return LodgedNeedleRules.cap(SchoolStates.gorges(caster));
	}

	/**
	 * One forged needle of {@code volley} (null for a lone barb) reaches {@code body}: Lodestone is laid or refreshed and,
	 * if this volley has not already lodged one in it, a needle lodges, up to {@code caster}'s cap. Whether one lodged.
	 */
	public static boolean lodge(ServerPlayer caster, LivingEntity body, @Nullable Volley volley) {
		if (caster == null || body == null || !body.isAlive() || body.level().isClientSide) return false;
		boolean already = volley != null && !volley.lodged.add(body.getUUID());
		if (already) return false;
		// A body the caster may not lay Lodestone on (an ally, one it may not harm) takes no needle either.
		if (!SchoolStates.apply(caster, body, SchoolState.LODESTONE, LodgedNeedleRules.LODESTONE_TICKS)) return false;
		SchoolCombatState data = SchoolStates.data(body);
		SchoolCombatState.Entry entry = data.get(SchoolState.LODESTONE);
		if (entry == null) return false;
		int next = LodgedNeedleRules.lodge(entry.needles, cap(caster), false);
		if (next == entry.needles) return false;
		entry.needles = next;
		data.changed();
		return true;
	}

	/**
	 * Spends up to {@code spent} of {@code body}'s needles; Lodestone stays for the rest of its time. Each spent shaft
	 * rips out on every watching client ({@code NEEDLE_SPENT}). Returns how many were spent.
	 */
	public static int spend(LivingEntity body, int spent) {
		return spend(body, spent, true);
	}

	/**
	 * {@link #spend(LivingEntity, int)}; {@code show} false when the spender draws its own going (the run's forks dive
	 * out of the body into the ground under their own {@code IRON_FORK} cue).
	 */
	public static int spend(LivingEntity body, int spent, boolean show) {
		int had = count(body);
		if (had <= 0 || spent <= 0 || body.level().isClientSide) return 0;
		SchoolCombatState data = SchoolStates.data(body);
		SchoolCombatState.Entry entry = data.get(SchoolState.LODESTONE);
		if (entry == null) return 0;
		int left = LodgedNeedleRules.spend(had, spent);
		entry.needles = left;
		data.changed();
		// Radius: how many ripped out; count: how many stay, so the client rips out the shafts from that slot up.
		if (show) ManipulationVisuals.attached(body, ManipulationVisuals.Form.NEEDLE_SPENT, had - left, LodgedNeedleRules.SPENT_TICKS, left);
		return had - left;
	}

	/** Spends every needle in {@code body}; how many there were. */
	public static int spendAll(LivingEntity body) {
		return spend(body, count(body));
	}

	/**
	 * A tagged forged needle's hit has landed: after the school commit has laid Lodestone ({@code SchoolCombatEvents}
	 * runs at HIGH), the needle lodges if its volley has not lodged one in this body, and a full Lance volley pins the
	 * body longer for every needle it carries.
	 */
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onNeedleHit(LivingDamageEvent.Post event) {
		if (!(event.getSource().getDirectEntity() instanceof BloodNeedleEntity needle) || !SchoolDamage.hasHealthOrAbsorptionDamage(event)) return;
		Volley volley = TAGS.get(needle);
		LivingEntity body = event.getEntity();
		if (volley == null || !(body.level() instanceof ServerLevel level)) return;
		// The needle's own shooter first (it is cached on the projectile), else the caster by UUID.
		ServerPlayer caster = needle.getOwner() instanceof ServerPlayer shooter && shooter.getUUID().equals(volley.caster)
				? shooter : level.getServer().getPlayerList().getPlayer(volley.caster);
		if (caster == null || caster == body) return;
		lodge(caster, body, volley);
		if (volley.pins && !HemoEntityPredicates.isBoss(body)) {
			body.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LodgedNeedleRules.lancePinTicks(count(body)),
					ForgedNeedleRules.LANCE_PIN_AMPLIFIER, false, true));
		}
	}

	/** Whether {@code needle} was loosed by a player's volley (it lodges and may home). */
	public static boolean tagged(BloodNeedleEntity needle) {
		return TAGS.containsKey(needle);
	}

	/** Tagged needles are forgotten when the server's session state is cleared. */
	public static void clearSessionState() {
		TAGS.clear();
	}
}
