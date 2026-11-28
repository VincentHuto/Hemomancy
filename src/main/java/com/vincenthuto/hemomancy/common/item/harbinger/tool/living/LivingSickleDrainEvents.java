package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingSickleHookEntity;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The Living Sickle's Blood Hook finisher (weapon forms in the moveset, 2026-11-28): a body the hook catches while it
 * is already Necrotic is drained. Its banked Necrosis (the debt it would release at expiry, this catch's own wound
 * included) is spent, and the caster heals by it ({@link LivingSickleCombatRules#drainHeal}) through the ordinary heal,
 * so every heal reduction stage applies. A body the hook makes Necrotic with this catch is not drained. Only a
 * player's hook drains; Vesper's catch is his own.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LivingSickleDrainEvents {
	/** Keyed by the hit's source, which lives only as long as the hit: nothing outlives the damage event. */
	private static final Map<DamageSource, Set<UUID>> NECROTIC = new WeakHashMap<>();

	private LivingSickleDrainEvents() {
	}

	/** Before the catch lands, so the Necrosis it lays on a fresh body never reads as one to drain. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void readNecrosis(LivingIncomingDamageEvent event) {
		LivingEntity body = event.getEntity();
		if (body.level().isClientSide || !(event.getSource().getDirectEntity() instanceof LivingSickleHookEntity)
				|| !(event.getSource().getEntity() instanceof Player)
				|| !SchoolStates.has(body, SchoolState.NECROSIS)) return;
		NECROTIC.computeIfAbsent(event.getSource(), ignored -> new HashSet<>()).add(body.getUUID());
	}

	/** After the school commit banked this catch's wound into the debt. */
	@SubscribeEvent(priority = EventPriority.LOW)
	public static void drain(LivingDamageEvent.Post event) {
		LivingEntity body = event.getEntity();
		if (!(event.getSource().getDirectEntity() instanceof LivingSickleHookEntity)
				|| !(event.getSource().getEntity() instanceof Player caster)
				|| !(body.level() instanceof ServerLevel level)) return;
		Set<UUID> necrotic = NECROTIC.get(event.getSource());
		if (necrotic == null || !necrotic.remove(body.getUUID())) return;
		if (!SchoolDamage.hasHealthOrAbsorptionDamage(event) || !ManipulationCombatHelper.canHarm(caster, body)
				|| !SchoolStates.has(body, SchoolState.NECROSIS)) return;
		SchoolCombatState.Entry debt = SchoolStates.data(body).get(SchoolState.NECROSIS);
		float banked = debt == null ? 0.0F : debt.stored;
		SchoolStates.clear(body, SchoolState.NECROSIS);
		float healed = LivingSickleCombatRules.drainHeal(banked);
		if (healed > 0.0F) caster.heal(healed);
		cue(level, caster, body, healed);
	}

	/** The debt drawn out of the body down the hook's line into the caster, and the rot bursting where it left. */
	private static void cue(ServerLevel level, Player caster, LivingEntity body, float healed) {
		Vec3 chest = body.position().add(0.0D, body.getBbHeight() * 0.55D, 0.0D);
		Vec3 casterChest = caster.position().add(0.0D, caster.getBbHeight() * 0.6D, 0.0D);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.DRAIN, casterChest, chest,
				LivingSickleCombatRules.drainCueRadius(healed), LivingSickleCombatRules.DRAIN_CUE_TICKS);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.MORTEM_BURST, chest, chest,
				LivingSickleCombatRules.drainCueRadius(healed), LivingSickleCombatRules.DRAIN_CUE_TICKS);
		level.playSound(null, body.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 0.6F);
	}
}
