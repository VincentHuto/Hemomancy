package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The weapon forms' heavy finishers (weapon forms in the moveset, the owner's table of 2026-11-28): the payoff a form's
 * heavy use takes from a body that carries its Temper's state, spending it. {@code SchoolCombatEvents.prepare} asks
 * {@link #prepare} once a direct hit's root has not yet paid, adds the bonus to the hit and lets the finisher claim the
 * root (so no reaction or other payoff takes it too); {@code commit} spends a consumed state once the hit has landed and
 * then calls {@link #landed}, which spends what the state's own meter keeps (the Axe's needles) and draws the cue.
 *
 * <p>The Blade's rupture (a full-charge hit on three Pressure) is the shared school finisher already authored in
 * {@code SchoolCombatEvents} and is not repeated here. The numbers live in each form's own rules
 * ({@link LivingTorchBreathRules}, {@link LivingFlailRules}, {@link LivingAxeRipRules}); a player's finisher never
 * reaches a body {@link ManipulationCombatHelper#canHarm} refuses.
 */
public final class LivingFormFinishers {
	/** Which finisher a hit takes; each is one form's heavy. */
	public enum Kind { TORCH_FLARE, FLAIL_SHATTER, AXE_RIP }

	/**
	 * One finisher a hit takes: its kind, the damage it adds (not scaled by Temper strength, as every state payoff), the
	 * state the shared commit clears (null when it keeps it), whether the hit still lays its own state, and how much of
	 * the state it spent (seconds of Searing, Rime levels, needles), which sizes its cue.
	 */
	public record Finisher(Kind kind, float bonus, @Nullable SchoolState consumed, boolean lays, int spent) {
	}

	private LivingFormFinishers() {
	}

	/**
	 * The finisher {@code hit} takes from {@code target}, or null when it is no form's heavy or the body carries none of
	 * the state it reads. Server side, before the hit lands; it changes nothing.
	 */
	@Nullable
	public static Finisher prepare(SchoolHitContext hit, @Nullable Entity owner, LivingEntity target) {
		if (hit == null || hit.kind() != SchoolHitContext.Kind.DIRECT || target.level().isClientSide
				|| owner == null || owner == target) return null;
		if (owner instanceof Player player && !ManipulationCombatHelper.canHarm(player, target)) return null;
		if (owner instanceof LivingEntity caster && (caster.isAlliedTo(target) || target.isAlliedTo(caster))) return null;
		String ability = hit.ability().getPath();
		if (LivingTorchBreathRules.FLARE_ABILITY.equals(ability)) return torchFlare(target);
		if (LivingFlailRules.FLAIL_ABILITY.equals(ability) && thrown(hit)) return flailShatter(hit, target);
		if (LivingAxeRipRules.AXE_ABILITY.equals(ability) && !thrown(hit)) return axeRip(owner, target);
		return null;
	}

	/** The Torch: a Searing body the breath reaches flares once, for the burn it had left. */
	@Nullable
	private static Finisher torchFlare(LivingEntity target) {
		if (!SchoolStates.has(target, SchoolState.SEARING)) return null;
		SchoolCombatState.Entry heat = SchoolStates.data(target).get(SchoolState.SEARING);
		long left = heat == null ? 0 : heat.expires - target.level().getGameTime();
		int seconds = LivingTorchBreathRules.flareSeconds(left);
		if (seconds <= 0) return null;
		return new Finisher(Kind.TORCH_FLARE, LivingTorchBreathRules.flareDamage(seconds), SchoolState.SEARING, false, seconds);
	}

	/** The Flail: a Set body (three Rime or more) the thrown head lands on shatters. */
	@Nullable
	private static Finisher flailShatter(SchoolHitContext hit, LivingEntity target) {
		if (hit.primary() != EnumBloodTemper.CONGEATIO) return null;
		int rime = SchoolStates.levels(target, SchoolState.RIME);
		if (!SchoolStateRules.finisherReady(rime)) return null;
		return new Finisher(Kind.FLAIL_SHATTER, LivingFlailRules.shatterDamage(rime, hit.charge()), SchoolState.RIME, false, rime);
	}

	/** The Axe: an unleashed swing rips the needles out of a needled body, for damage a needle. Lodestone stays. */
	@Nullable
	private static Finisher axeRip(Entity owner, LivingEntity target) {
		if (!(owner instanceof Player player)) return null;
		ItemStack held = player.getMainHandItem();
		if (!(held.getItem() instanceof LivingAxeItem) || !LivingAxeItem.isUnleashed(held)) return null;
		int needles = LodgedNeedles.count(target);
		if (!LivingAxeRipRules.rips(needles)) return null;
		return new Finisher(Kind.AXE_RIP, LivingAxeRipRules.ripDamage(needles), null, true, needles);
	}

	/** Whether the hit came from something the owner threw (its direct entity is not the owner). */
	private static boolean thrown(SchoolHitContext hit) {
		return hit.direct() != null && !hit.direct().equals(hit.owner());
	}

	/**
	 * {@code finisher} has landed on {@code target} and the shared commit has spent its consumed state: the Axe's needles
	 * rip out, and the finisher's cue is sent to everyone near enough to see it. Server side.
	 */
	public static void landed(Finisher finisher, SchoolHitContext hit, LivingEntity target) {
		if (finisher == null || !(target.level() instanceof ServerLevel level)) return;
		Vec3 feet = target.position();
		Vec3 chest = target.getBoundingBox().getCenter();
		BlockPos at = BlockPos.containing(chest);
		switch (finisher.kind()) {
			case TORCH_FLARE -> {
				double radius = LivingTorchBreathRules.flareRadius(finisher.spent());
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.IGNITION, feet, chest, radius,
						LivingTorchBreathRules.FLARE_VISUAL_TICKS);
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.VITRIC_SEED_BURST, chest, chest.add(0.0D, 1.0D, 0.0D),
						radius, VitricSeedRules.BURST_TICKS,
						1 + Math.min(4, finisher.spent()) + 8);
				level.playSound(null, at, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9F, 0.7F);
			}
			case FLAIL_SHATTER -> {
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.CRUOR_BREAK, feet, chest,
						LivingFlailRules.shatterRadius(finisher.spent()), LivingFlailRules.SHATTER_VISUAL_TICKS);
				ManipulationVisuals.attached(target, ManipulationVisuals.Form.CRYSTALLINE_BLOOM, target.getBbWidth() * 0.7D,
						LivingFlailRules.SHATTER_VISUAL_TICKS, Math.max(1, finisher.spent()));
				level.playSound(null, at, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.1F, 0.55F);
			}
			case AXE_RIP -> {
				// The shafts rip out on every watching client (NEEDLE_SPENT), then the iron bursts from the wounds.
				LodgedNeedles.spendAll(target);
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.FERRIC_IMPACT, feet, chest,
						LivingAxeRipRules.impactRadius(finisher.spent()), LivingAxeRipRules.VISUAL_TICKS);
				// The blood the shafts tear out with them, thrown back along the swing toward the axe.
				net.minecraft.world.entity.Entity owner = hit.owner() == null ? null : level.getEntity(hit.owner());
				Vec3 back = owner == null ? Vec3.ZERO : owner.getEyePosition().subtract(chest).multiply(1.0D, 0.0D, 1.0D).normalize();
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.BLOOD_SPLASH, chest,
						chest.add(back.scale(1.2D)).add(0.0D, 0.6D, 0.0D),
						LivingAxeRipRules.SPRAY_PER_NEEDLE * Math.max(1, finisher.spent()) + 0.6D, LivingAxeRipRules.VISUAL_TICKS,
						LivingAxeRipRules.SPRAY_COUNT_PER_NEEDLE * Math.max(1, finisher.spent()));
				level.playSound(null, at, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 0.6F);
			}
		}
	}
}
