package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.impact.CastImpactRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The Living Claws' rake finisher (weapon forms in the moveset, 2026-11-28): a rake, held rakes' included, on an
 * Obscured body from behind ({@link LivingClawsRules#fromBehind}) is a critical whatever the raker's footing, and the
 * Obscured is spent once the rake lands, its shade torn open. Any other rake is the claws' plain swing. A weapon-art
 * rake ({@code WeaponArtStrikes}) is a full player attack, so the critical event fires for it as for a plain swing.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LivingClawsCombatEvents {
	/** A rake made critical this tick, keyed by the raked body; spent or forgotten when its damage lands. */
	private record Opened(UUID raker, long tick) {}

	private static final Map<LivingEntity, Opened> OPENED = new WeakHashMap<>();

	private LivingClawsCombatEvents() {
	}

	@SubscribeEvent
	public static void rake(CriticalHitEvent event) {
		Player raker = event.getEntity();
		if (raker.level().isClientSide || !(event.getTarget() instanceof LivingEntity body)
				|| !(raker.getMainHandItem().getItem() instanceof LivingBaghnakhItem)
				|| !qualifies(raker, body)) return;
		event.setCriticalHit(true);
		event.setDamageMultiplier(LivingClawsRules.criticalMultiplier(event.getDamageMultiplier()));
		OPENED.put(body, new Opened(raker.getUUID(), body.level().getGameTime()));
	}

	/** Whether {@code raker}'s rake on {@code body} is the finisher: Obscured, harmable, and struck from behind. */
	public static boolean qualifies(Player raker, LivingEntity body) {
		if (!body.isAlive() || !SchoolStates.has(body, SchoolState.OBSCURED)
				|| !ManipulationCombatHelper.canHarm(raker, body)) return false;
		return LivingClawsRules.fromBehind(body.yBodyRot, raker.getX() - body.getX(), raker.getZ() - body.getZ());
	}

	/** Last, after the school commit: the rake's own Obscured refresh is spent with the rest. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void landed(LivingDamageEvent.Post event) {
		LivingEntity body = event.getEntity();
		Opened opened = OPENED.get(body);
		if (opened == null || !(body.level() instanceof ServerLevel level)) return;
		if (opened.tick() != level.getGameTime()) {
			OPENED.remove(body);
			return;
		}
		if (!(event.getSource().getEntity() instanceof Player raker) || event.getSource().getDirectEntity() != raker
				|| !raker.getUUID().equals(opened.raker())) return;
		OPENED.remove(body);
		if (!SchoolDamage.hasHealthOrAbsorptionDamage(event)) return;
		SchoolStates.clear(body, SchoolState.OBSCURED);
		tear(level, raker, body);
	}

	/**
	 * The blindside, read at once as a finisher (the follow-up of 2026-11-28): Tenebris's three violet-cored cuts raked
	 * across the body's back from behind, a second rake crossing them, Tenebris's cast impact at its heaviest (its rays
	 * drawn into the wound, its streaks raked across it), a puff of shadow, and the spent shade torn across the body as Umbral
	 * Rend tears an Obscured body; heard as Umbral Rend's cut over the bite.
	 */
	private static void tear(ServerLevel level, Player raker, LivingEntity body) {
		Vec3 center = body.position().add(0.0D, body.getBbHeight() * 0.58D, 0.0D);
		Vec3 toward = center.subtract(raker.getEyePosition()).multiply(1.0D, 0.0D, 1.0D);
		Vec3 rake = toward.lengthSqr() < 1.0E-6D ? body.getLookAngle().reverse() : toward.normalize();
		// The back's surface, where the claws went in.
		Vec3 back = center.subtract(rake.scale(body.getBbWidth() * 0.55D));
		double reach = body.getBbHeight() * LivingClawsRules.RAKE_HEIGHT_SHARE;
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.UMBRA_SLASH, back, back.add(rake), reach,
				LivingClawsRules.RAKE_TICKS, LivingClawsRules.RAKE_ROLL + level.random.nextInt(20));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.UMBRA_SLASH, back.add(0.0D, -0.15D, 0.0D),
				back.add(rake), reach * 0.8D, LivingClawsRules.RAKE_TICKS, 180 - LivingClawsRules.RAKE_ROLL - level.random.nextInt(20));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.CAST_IMPACT, back, back.add(rake), LivingClawsRules.IMPACT_RADIUS,
				CastImpactRules.LIFE, CastImpactRules.encode(EnumBloodTemper.TENEBRIS, null, CastImpactRules.Delivery.MELEE, 2));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.UMBRA_MIST, back, back, LivingClawsRules.MIST_RADIUS,
				LivingClawsRules.RAKE_TICKS + 8);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.UMBRAL_REND, center, raker.getEyePosition(),
				body.getBbHeight() * LivingClawsRules.TEAR_HEIGHT_SHARE, UmbralRendRules.VISUAL_TICKS,
				UmbralRendRules.encode(level.random.nextInt(UmbralRendRules.TILTS), level.random.nextBoolean()));
		ManipulationCastSounds.play(level, body.blockPosition(), SoundSource.PLAYERS, BLINDSIDE_CUT, 0.7F);
		level.playSound(null, body.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.0F, 0.6F);
	}

	/** The blindside's sound: Umbral Rend's cut, the Tenebris tear it borrows its shade from, played low. */
	private static final String BLINDSIDE_CUT = "umbral_rend";
}
