package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.block.harbinger.CrimsonFireHelper;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandSculpting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * Crimson Flame Conjuration under held Projection: painted fire. Held on the ground, crimson flame is laid where the
 * caster looks, a cell at a time as the aim moves, so a line of fire follows the aim. Each flame burns for a few
 * seconds and goes out by itself; a creature the caster may harm that stands in one catches crimson fire. The attack
 * button makes the whole line flare: every flame the caster has standing rears up, wounds and sears what stands in it,
 * and is spent. Unlit lights near the aim are still kindled first, by the memory's narrow Sculpting.
 *
 * <p>Painted flames are drawn, never placed: no fire block is set, so nothing in the world catches or spreads. This is a
 * starting Temper's heavy, and a line of real fire was too dangerous for that (the owner's ruling of 2026-11-29). The
 * R cast still sets a crimson flame block on purpose.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class FlamePaintSculpting implements VerbSculpting {
	/** Blood a pulse costs before the cost ledger: 35 mL a second. */
	public static final double BLOOD_PER_PULSE = 17.5D;
	/** How long a painted flame burns, and the most a caster may have standing. */
	public static final int FLAME_TICKS = 100, MAX_FLAMES = 24;
	/** The flare's damage before Crimson Mastery, how long it sears, and how high it reaches. */
	public static final float FLARE_DAMAGE = 5.0F;
	public static final int SEARING_TICKS = 120;
	public static final double FLARE_HEIGHT = 3.0D;
	/** How fast the caster walks while painting, as a share of their pace. */
	public static final double PACE = 0.8D;
	/** How long one pulse keeps the held ball of flame alive: a cadence and a little more, so it never flickers out. */
	public static final int HELD_CUE_TICKS = DEFAULT_CADENCE + 8;
	/** How often a painted flame catches what stands in it, and how long that creature then burns. */
	public static final int CONTACT_INTERVAL = 10, CONTACT_BURN_TICKS = 60;

	/** One painted flame: whose, where, and when it goes out. */
	private record Flame(UUID owner, ResourceKey<Level> dimension, BlockPos pos, long until) {
	}

	private static final List<Flame> FLAMES = new ArrayList<>();
	private static final Map<UUID, Long> LAST_FLARE = new HashMap<>();

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.BLOCK);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return target instanceof VerbTarget.Block block && !StrandSculpting.takesBlood(player.level(), block);
	}

	@Override
	public double bloodPerPulse() {
		return BLOOD_PER_PULSE;
	}

	@Override
	public boolean drawsOwnStream() {
		return false;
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
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, PACE);
	}

	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	/** Each paid pulse keeps the ball of flame burning at the Staff's head while the paint is channelled. */
	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.FLAME_PAINT_HELD, 1.0D, HELD_CUE_TICKS, 1);
	}

	/** The channel let go (or was refused): the ball goes out. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.FLAME_PAINT_HELD, 0.0D, 0, 0);
	}

	/** Each tick the aim rests on a block, the cell against the struck face takes a flame if it can. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		if (!(aimed instanceof VerbTarget.Block block) || !(player.level() instanceof ServerLevel level)) return;
		BlockPos at = block.pos().relative(block.hit().getDirection());
		// Fire needs something to stand on.
		boolean footing = level.getBlockState(at).canBeReplaced() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP);
		if (!footing || standing(player) >= MAX_FLAMES || painted(player, level, at)) return;
		FLAMES.add(new Flame(player.getUUID(), level.dimension(), at.immutable(), level.getGameTime() + FLAME_TICKS));
		Vec3 foot = Vec3.atBottomCenterOf(at);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLAME_CONJURE, foot, foot.add(0.0D, 0.5D, 0.0D), 0.5D, FLAME_TICKS);
		level.playSound(null, at, SoundInit.MANIPULATION_CRIMSON_FLAME_CONJURATION_PAINT.get(), SoundSource.PLAYERS, 0.35F,
				0.9F + level.random.nextFloat() * 0.2F);
	}

	/** The flare: every flame of the caster's rears up, strikes what stands in it, and is spent. */
	@Override
	public boolean accent(ServerPlayer player) {
		BloodManipulation flames = manipulation(player);
		if (flames == null || !(player.level() instanceof ServerLevel level)) return false;
		long now = level.getGameTime();
		Long last = LAST_FLARE.get(player.getUUID());
		if (last != null && now - last < 20) return false;
		List<Flame> mine = FLAMES.stream().filter(flame -> flame.owner().equals(player.getUUID()) && flame.dimension() == level.dimension()).toList();
		if (mine.isEmpty()) return false;
		float damage = HeldSkills.accentDamage(player, (float) (FLARE_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player)));
		int searing = HeldSkills.accentState(player, SEARING_TICKS);
		Set<Integer> struck = new HashSet<>();
		try (var cast = SchoolDamage.cast(flames, player, 1)) {
			for (Flame flame : mine) {
				AABB column = new AABB(flame.pos()).inflate(0.35D, 0.0D, 0.35D).expandTowards(0.0D, FLARE_HEIGHT - 1.0D, 0.0D);
				for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, column, body -> ManipulationCombatHelper.canHarm(player, body))) {
					if (!struck.add(body.getId())) continue;
					body.invulnerableTime = 0;
					ManipulationCombatHelper.hurt(flames, player, body, level, damage, searing, 1);
				}
				Vec3 foot = Vec3.atBottomCenterOf(flame.pos());
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.STRAND_ACCENT, foot, foot.add(0.0D, 1.0D, 0.0D), 0.8D, 20,
						StrandCue.encodeAccent(StrandCue.Accent.ERUPTION, EnumBloodTemper.FLAMMEUS, EnumBloodTemper.ANIMUS));
			}
		}
		FLAMES.removeAll(mine);
		LAST_FLARE.put(player.getUUID(), now);
		level.playSound(null, player.blockPosition(), SoundInit.MANIPULATION_CRIMSON_FLAME_CONJURATION_FLARE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
		return true;
	}

	private static boolean painted(Player player, ServerLevel level, BlockPos pos) {
		for (Flame flame : FLAMES)
			if (flame.owner().equals(player.getUUID()) && flame.dimension() == level.dimension() && flame.pos().equals(pos)) return true;
		return false;
	}

	/** Painted flames catch what the caster may harm standing in them, and go out when their time is up. */
	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (FLAMES.isEmpty()) return;
		for (Iterator<Flame> flames = FLAMES.iterator(); flames.hasNext(); ) {
			Flame flame = flames.next();
			ServerLevel level = event.getServer().getLevel(flame.dimension());
			if (level == null || level.getGameTime() >= flame.until()) {
				flames.remove();
			} else if (level.getGameTime() % CONTACT_INTERVAL == 0
					&& level.getPlayerByUUID(flame.owner()) instanceof ServerPlayer owner) {
				for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(flame.pos()),
						body -> ManipulationCombatHelper.canHarm(owner, body))) {
					// Burning on the body only: a burning creature sets nothing alight.
					body.igniteForTicks(Math.max(body.getRemainingFireTicks(), CONTACT_BURN_TICKS));
					CrimsonFireHelper.markCrimsonForRemainingFire(body, CONTACT_BURN_TICKS);
				}
			}
		}
	}

	/** Painted flames {@code player} has standing. */
	public static int standing(Player player) {
		int count = 0;
		for (Flame flame : FLAMES) if (flame.owner().equals(player.getUUID())) count++;
		return count;
	}

	private static BloodManipulation manipulation(Player player) {
		SculptingSessions.Session session = SculptingSessions.current(player);
		return session == null ? null : ManipulationInit.getByName(session.manipulation());
	}

	/** A server starting or stopping forgets its painted flames; they were never blocks, so nothing is left burning. */
	public static void clearSessionState() {
		FLAMES.clear();
		LAST_FLARE.clear();
	}

	public static void logout(Player player) {
		LAST_FLARE.remove(player.getUUID());
	}
}
