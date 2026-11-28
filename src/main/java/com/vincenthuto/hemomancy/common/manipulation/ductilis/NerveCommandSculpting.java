package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.HematicCommandManager;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Command, Hematic Rebuke's family heavy (blood moveset, stage 3; {@link NerveCommandGestures} holds its numbers).
 * At the press the first commandable body on the line (no boss, nothing over 80 health, nothing bloodless) is read: a
 * calm impulse at its nape, free. Let go quickly, or with no puppet taken, and that body is Rebuked through Rebuke's own
 * cast. Past the quick window, with Sanguine Marionette unlocked, the read body becomes the puppet, steered from the aim
 * as the Marionette is, its entry paid once at the taking and once for every further stretch of puppet hold. The accent
 * seals the puppet with Hematic Impressment, through that form's own cast, and ends the hold. Each hit the puppet lands
 * marks its victim ({@link #puppetHit}, a reader in {@code DamageStages}), so the puppet spreads charge for the run, the
 * current and the Storm.
 *
 * <p>It names its forms only through {@link Forms}, set from {@code ManipulationInit}. The holds are a session map,
 * cleared through {@code TransientServerStateEvents}.
 */
public final class NerveCommandSculpting implements VerbSculpting {
	/** The family's three registry entries: the baseline Rebuke, the held Marionette and the accent's Impressment. */
	public record Forms(Supplier<? extends BloodManipulation> rebuke, Supplier<? extends BloodManipulation> marionette,
			Supplier<? extends BloodManipulation> impressment) {
	}

	private static Forms forms;

	/** Names the family's forms; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	/** One running hold: the read body (-1 for none), when the hold opened, the puppet's taking and last payment. */
	private static final class Command {
		final int read;
		final long start;
		long puppetAt = -1L;
		long paidAt = -1L;

		Command(int read, long start) {
			this.read = read;
			this.start = start;
		}

		boolean puppet() {
			return puppetAt >= 0L;
		}
	}

	private static final Map<UUID, Command> COMMANDS = new HashMap<>();

	@Override
	public Set<VerbTargetKind> wants() {
		return Set.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.FLUID, VerbTargetKind.ITEMS, VerbTargetKind.AIR);
	}

	/** Any aim: the read is made along the line itself, and a hold that read nothing pays nothing. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return NerveCommandGestures.CADENCE;
	}

	/** The reading is free; each form pays through its own entry. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** The opening is free and works nothing, so a quick release straight after another pulse still Rebukes. */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return true;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(NerveCommandGestures.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		LivingEntity read = read(player);
		COMMANDS.put(player.getUUID(), new Command(read == null ? -1 : read.getId(), player.level().getGameTime()));
		if (read != null) {
			ManipulationVisuals.attached(read, ManipulationVisuals.Form.NERVE_COMMAND, player.getEyePosition(), read.getBbHeight(),
					NerveCommandRules.IMPULSE_TICKS, NerveCommandRules.READ);
		}
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	/** Each tick of the hold: the puppet taken once the window has passed, then steered and paid for. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Command command = COMMANDS.get(player.getUUID());
		if (command == null) return;
		long now = player.level().getGameTime();
		if (!command.puppet()) {
			LivingEntity read = body(player, command.read);
			BloodManipulation marionette = forms.marionette().get();
			if (read == null || !NerveCommandGestures.takesPuppet(now - command.start, Moveset.knows(player, marionette),
					HematicCommandManager.availableForMarionette(player, read))) return;
			// The first stretch is paid at the taking; a body the Marionette will not take waits, and its release Rebukes.
			if (marionette.isOnCooldown(player) || PulsePrice.pay(player, marionette, NerveCommandGestures.MARIONETTE_ML,
					NerveCommandGestures.MARIONETTE_PAY_TICKS, 1).isEmpty()) return;
			if (!HematicCommandManager.acquireMarionette(player, read)) return;
			command.puppetAt = now;
			command.paidAt = now;
			return;
		}
		if (!HematicCommandManager.maintainMarionette(player)) {
			letGo(player);
			return;
		}
		if (command.paidAt != now && NerveCommandGestures.marionetteDue(now - command.puppetAt)) {
			command.paidAt = now;
			if (PulsePrice.pay(player, forms.marionette().get(), NerveCommandGestures.MARIONETTE_ML,
					NerveCommandGestures.MARIONETTE_PAY_TICKS, 1).isEmpty()) {
				letGo(player);
				return;
			}
		}
		HematicCommandManager.aimMarionette(player);
	}

	/** The accent seals the puppet with Hematic Impressment and ends the hold; with no puppet yet it is refused, unpaid. */
	@Override
	public boolean accent(ServerPlayer player) {
		Command command = COMMANDS.get(player.getUUID());
		if (command == null || !NerveCommandGestures.accentTakes(command.puppet())) return false;
		Mob puppet = HematicCommandManager.marionette(player);
		if (puppet == null || !(forms.impressment().get() instanceof HematicCommandManip impressment)
				|| !impressment.ready(player) || !HematicCommandManager.canCommand(puppet)) return false;
		// A puppet counts among the caster's own, a body they may not harm, so Impressment would not take it: it is let
		// go of first, and taken back with the span it had if the cast is still refused (its price, a gate), so a refused
		// accent never buys the puppet a fresh hold.
		long until = HematicCommandManager.marionetteUntil(player);
		HematicCommandManager.releaseMarionette(player.getUUID());
		if (!impressment.castOn(player, puppet)) {
			HematicCommandManager.retakeMarionette(player, puppet, until);
			return false;
		}
		COMMANDS.remove(player.getUUID());
		SculptingSessions.end(player, false);
		player.stopUsingItem();
		return true;
	}

	/** Let go: a puppet is released (Marionette's stop cooldown starts); a read body with no puppet taken is Rebuked. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Command command = COMMANDS.remove(player.getUUID());
		if (command == null) return;
		switch (NerveCommandGestures.release(command.read >= 0, command.puppet())) {
			case LET_GO -> releasePuppet(player);
			case REBUKE -> {
				LivingEntity read = body(player, command.read);
				if (released && read != null && forms.rebuke().get() instanceof HematicCommandManip rebuke) {
					rebuke.castOn(player, read);
				}
			}
			case NOTHING -> {
			}
		}
	}

	/** The puppet is let go before the use stops: the hold ends with no Rebuke after it. */
	private static void letGo(ServerPlayer player) {
		COMMANDS.remove(player.getUUID());
		releasePuppet(player);
		SculptingSessions.end(player, false);
		player.stopUsingItem();
	}

	private static void releasePuppet(ServerPlayer player) {
		HematicCommandManager.releaseMarionette(player.getUUID());
		forms.marionette().get().restartCooldown(player);
	}

	/** The first commandable body the caster may harm on the read's line, or null. */
	@Nullable
	private static LivingEntity read(ServerPlayer player) {
		EntityHitResult hit = DeadlyGazeManip.rayTraceEntities(player, NerveCommandGestures.READ_RANGE,
				entity -> entity instanceof Mob && entity.isAlive());
		return hit != null && hit.getEntity() instanceof LivingEntity living && HematicCommandManager.canCommand(living)
				&& ManipulationCombatHelper.canHarm(player, living) ? living : null;
	}

	@Nullable
	private static LivingEntity body(ServerPlayer player, int id) {
		return id >= 0 && player.level().getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
	}

	// ── The puppet's hits ──

	/**
	 * A school reader in {@code DamageStages} (registered in {@code ManipulationInit}): a hit a Command puppet lands on a
	 * body its puppeteer may harm marks that body.
	 */
	public static void puppetHit(LivingDamageEvent.Pre event) {
		if (event.getNewDamage() <= 0.0F || !(event.getSource().getEntity() instanceof Mob puppet)) return;
		LivingEntity victim = event.getEntity();
		if (victim == puppet || !victim.isAlive() || victim.level().isClientSide) return;
		ServerPlayer puppeteer = puppeteer(puppet);
		if (puppeteer == null || !ManipulationCombatHelper.canHarm(puppeteer, victim)) return;
		SchoolHitHelper.charge(puppeteer, victim, NerveCommandGestures.PUPPET_CHARGE_LEVELS);
	}

	/** The player whose Command hold steers {@code mob} as its puppet now, or null. Server only. */
	@Nullable
	public static ServerPlayer puppeteer(Mob mob) {
		if (mob.level().getServer() == null) return null;
		for (Map.Entry<UUID, Command> entry : COMMANDS.entrySet()) {
			if (!entry.getValue().puppet()) continue;
			ServerPlayer player = mob.level().getServer().getPlayerList().getPlayer(entry.getKey());
			if (player != null && HematicCommandManager.marionette(player) == mob) return player;
		}
		return null;
	}

	// ── Queries ──

	/** Whether {@code player}'s Command hold has taken its puppet. Server only. */
	public static boolean steering(Player player) {
		Command command = COMMANDS.get(player.getUUID());
		return command != null && command.puppet();
	}

	public static void clearSessionState() {
		COMMANDS.clear();
	}

	public static void logout(Player player) {
		Command command = COMMANDS.remove(player.getUUID());
		if (command != null && command.puppet()) HematicCommandManager.releaseMarionette(player.getUUID());
	}
}
