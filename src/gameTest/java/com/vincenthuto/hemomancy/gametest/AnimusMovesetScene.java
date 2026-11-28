package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMovesetLookRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondensers;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Animus's yard in the moveset tuning client (blood moveset, stage 3): the Hematic Tide gathering, rolling with two
 * carried husks, stopping a ravager too heavy to carry and breaking at a wall; the Hematic Slab raised against a skeleton's arrows,
 * struck, toppling on a husk and bursting, and the guard aimed at a husk (the plain block); the condensed Blood Cloud
 * forming, fed, swollen, bursting and broken into a Tempest; Blood Binding's heave at the tear, mid-reel and at the
 * snap, and the heavy ravager's tug; and the Reliquary's Animus drawer. Every move in first and third person.
 *
 * <p>The holds are the real controls. What a held key cannot reach in a still (a crest let go, a slab let fall, a cloud
 * let burst, the heave's click) is staged on the server through the moves' own public entries, from a ticker under
 * {@code "animus.review"}, so each still waits on what the client sees: the synced crest, slab and cloud, or the heaved
 * husks' distance.
 */
public final class AnimusMovesetScene implements MovesetTuningScene {
	private static final String TICKER = "animus.review";
	private static final String SHOT_FAMILY = "blood_shot";
	private static final String TIDE = "hematic_tide";
	private static final String CLOUD = "blood_cloud";
	private static final String BINDING = "blood_binding";
	private static final List<String> LEARNED = List.of("hematic_tide", "hematic_slab", "blood_shot", "blood_cloud",
			"expansive_blood_cloud", "pursuing_blood_cloud", "sanguine_tempest", "blood_binding", "lingering_blood_binding",
			"chain_blood_binding", "blood_lattice", "summon_avatar", "summon_avatar_arms", "summon_avatar_armor",
			"summon_avatar_legs", "summon_avatar_complete", "blood_aneurysm", "crimson_coronation", "living_land");
	/** Families set as the heavy at the Cradle for this yard, beside what the stage carries. */
	private static final List<String> CARRIED = List.of(TIDE, CLOUD, BINDING, SHOT_FAMILY);

	// Offsets from the arena floor's centre: the caster stands back and faces the far end.
	private static final Vec3 STAND = new Vec3(0.5, 0, -6.5);
	private static final Vec3 AHEAD = new Vec3(0.5, 1.0, 4.0);
	private static final Vec3 FLOOR_NEAR = new Vec3(0.5, -0.5, -2.5);
	private static final Vec3 FLOOR_FAR = new Vec3(0.5, -0.5, -0.5);
	/** The gather stands at the caster's feet: a steep look keeps a first-stage crest in the frame. */
	private static final Vec3 FLOOR_AT_FEET = new Vec3(0.5, -0.5, -4.0);
	/** The cloud forms above the aimed floor: aimed further out, it sits inside the frame rather than over it. */
	private static final Vec3 CLOUD_FLOOR = new Vec3(0.5, -0.5, 2.5);
	/** The heave's husks and ravager stand this far from the stand, inside the held verb's reach (5.5). */
	private static final double HEAVE_SET = 4.5D;
	/** The heavy body's health: past {@code AnimusMassRules.MAX_HEALTH}, so the mass cannot move it. */
	private static final double HEAVY_HEALTH = 200.0D;
	/** A vein section's full health. */
	private static final float VEIN_WHOLE = 100.0F;
	private static final Vec3 HEAVE_AIM = new Vec3(0.5, 1.0, STAND.z + HEAVE_SET);
	private static final Vec3 HUSK_CHEST = new Vec3(0.5, 1.2, -2.5);
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final Vec3 RELIQUARY_FACE = RELIQUARY.add(0.5, 0.5, 0.5);
	private static final Vec3 RELIQUARY_STAND = new Vec3(0.5, 0, 0.5);

	@Override
	public String name() {
		return "animus";
	}

	@Override
	public List<MovesetTuningClient.Shot> shots() {
		List<MovesetTuningClient.Shot> shots = new ArrayList<>();
		// The tide: gathered at the feet by the real hold, then a staged crest let go.
		both(shots, "animus-tide-gather-stage-1", TIDE, FLOOR_AT_FEET, MovesetTuningClient.Input.HOLD_USE,
				mc -> crest(mc).filter(c -> c.phase() == HematicTideEntity.Phase.GATHER && c.stage() == 1
						&& c.phaseAge() >= AnimusMovesetLookRules.TIDE_SWELL_TICKS).isPresent(),
				0, 1, AnimusMovesetScene::yard);
		both(shots, "animus-tide-gather-stage-3", TIDE, FLOOR_FAR, MovesetTuningClient.Input.HOLD_USE,
				mc -> crest(mc).filter(c -> c.phase() == HematicTideEntity.Phase.GATHER && c.stage() == 3).isPresent()
						&& MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 50), 0, 2, AnimusMovesetScene::yard);
		both(shots, "animus-tide-roll-carrying", TIDE, AHEAD, MovesetTuningClient.Input.NONE,
				mc -> crest(mc).filter(c -> c.phase() == HematicTideEntity.Phase.ROLL && c.carried() > 0 && c.phaseAge() >= 4)
						.isPresent(), 0, 2, (level, player) -> rolled(level, player, Ground.CARRY));
		both(shots, "animus-tide-stagger-ravager", TIDE, AHEAD, MovesetTuningClient.Input.NONE,
				mc -> crest(mc).filter(c -> c.phase() == HematicTideEntity.Phase.ROLL && c.phaseAge() >= 6).isPresent(), 0, 2,
				(level, player) -> rolled(level, player, Ground.HEAVY));
		both(shots, "animus-tide-break-wall", TIDE, AHEAD, MovesetTuningClient.Input.NONE,
				mc -> crest(mc).filter(c -> c.phase() == HematicTideEntity.Phase.BREAK && c.phaseAge() >= 2).isPresent(), 0, 3,
				(level, player) -> rolled(level, player, Ground.WALL));
		// The slab: Animus's school guard behind the Blood Shot family, at the floor; at a husk, the plain block.
		both(shots, "animus-slab-raised", SHOT_FAMILY, FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> slab(mc).filter(s -> s.phase() == HematicSlabRules.Phase.HOLD && s.phaseAge() >= 4).isPresent(), 0, 1,
				AnimusMovesetScene::archers);
		both(shots, "animus-slab-struck", SHOT_FAMILY, FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> slab(mc).filter(s -> s.sinceStruck() <= 2).isPresent(), 0, 2, AnimusMovesetScene::archers);
		both(shots, "animus-slab-topple", SHOT_FAMILY, FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> slab(mc).filter(s -> s.phase() == HematicSlabRules.Phase.FALL && s.phaseAge() >= 3).isPresent(), 0, 3,
				(level, player) -> slabEnds(level, player, false));
		both(shots, "animus-slab-burst", SHOT_FAMILY, FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> slab(mc).filter(s -> s.phase() == HematicSlabRules.Phase.BURST && s.phaseAge() >= 1).isPresent(), 0, 2,
				(level, player) -> slabEnds(level, player, true));
		both(shots, "animus-guard-at-husk", SHOT_FAMILY, HUSK_CHEST, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.guardUp(mc, 8), 0, 1, AnimusMovesetScene::huskAhead);
		// The Living Blade (Animus's weapon form): its sneaking use raises the school's slab at the floor, and the movement
		// key, which Animus leaves to plain blood, is the rush.
		shots.add(new MovesetTuningClient.Shot("animus-form-blade-guard-third-person", "conjure_blade", StaffGrip.WEAPON, true, STAND,
				FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> slab(mc).filter(s -> s.phase() == HematicSlabRules.Phase.HOLD && s.phaseAge() >= 4).isPresent(), 0, 2,
				(level, player) -> {
					archers(level, player);
					MovesetTuningClient.form("conjure_blade");
				}));
		shots.add(new MovesetTuningClient.Shot("animus-form-blade-move-third-person", "conjure_blade", StaffGrip.WEAPON, true, STAND,
				AHEAD.add(0, 0.6, 6.0), MovesetTuningClient.Input.MOVE_TAP, mc -> mc.player.getDeltaMovement().horizontalDistance() > 0.4D,
				0, 3, (level, player) -> {
					prepare(player);
					MovesetTuningClient.form("conjure_blade");
				}));
		// The cloud: condensed where it was formed, fed, swollen, let burst, broken into a Tempest.
		both(shots, "animus-cloud-forming", CLOUD, CLOUD_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> cloud(mc).filter(c -> c.fedTicks() >= 3).isPresent(), 0, 1, AnimusMovesetScene::cloudYard);
		both(shots, "animus-cloud-fed", CLOUD, CLOUD_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> cloud(mc).filter(c -> c.fedTicks() >= 36).isPresent(), 0, 2, AnimusMovesetScene::cloudYard);
		both(shots, "animus-cloud-swell", CLOUD, CLOUD_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> cloud(mc).filter(c -> c.radius() >= 3.8D).isPresent(), 0, 1, AnimusMovesetScene::cloudYard);
		both(shots, "animus-cloud-burst", CLOUD, CLOUD_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> cloud(mc).filter(c -> c.bursting() && c.burstAge() >= 3).isPresent(), 0, 2,
				(level, player) -> cloudEnds(level, player, false));
		both(shots, "animus-cloud-tempest", CLOUD, CLOUD_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> tempest(mc).isPresent(), 2, 1, (level, player) -> cloudEnds(level, player, true));
		// The heave: three chain-bound husks reeled to the feet, at the tear, mid-reel and at the snap; the heavy ravager tugged.
		both(shots, "animus-heave-tear", BINDING, HEAVE_AIM, MovesetTuningClient.Input.HOLD_USE,
				mc -> between(nearest(mc), HEAVE_SET - 0.95D, HEAVE_SET - 0.2D), 0, 1, AnimusMovesetScene::heaveYard);
		both(shots, "animus-heave-mid-reel", BINDING, HEAVE_AIM, MovesetTuningClient.Input.HOLD_USE,
				mc -> between(nearest(mc), 2.3D, HEAVE_SET - 1.05D), 0, 1, AnimusMovesetScene::heaveYard);
		both(shots, "animus-heave-snap", BINDING, HEAVE_AIM, MovesetTuningClient.Input.HOLD_USE,
				mc -> nearest(mc) < 2.0D, 0, 2, AnimusMovesetScene::heaveYard);
		both(shots, "animus-heave-ravager-tug", BINDING, HEAVE_AIM.add(0, 0.4, 0), MovesetTuningClient.Input.HOLD_USE,
				mc -> heavyTugged(mc), 0, 2, AnimusMovesetScene::heavyYard);
		// The Reliquary's Animus drawer: the moveset row with the slab in the guard socket, the Binding and Avatar fans
		// with their chosen variants, and a carried Hematic Tide's socket.
		shots.add(new MovesetTuningClient.Shot("animus-reliquary-moveset-row", null, StaffGrip.WEAPON, false, RELIQUARY_STAND,
				RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY, mc -> MovesetTuningClient.waited(12), 0, 1,
				AnimusMovesetScene::reliquary, MovesetTuningClient.Target.socket(EnumBloodTemper.ANIMUS, MovesetSlot.GUARD,
						EnumBloodTemper.ANIMUS)));
		shots.add(new MovesetTuningClient.Shot("animus-reliquary-binding-fan", null, StaffGrip.WEAPON, false, RELIQUARY_STAND,
				RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY_HOLD, mc -> MovesetTuningClient.waited(30), 0, 1,
				AnimusMovesetScene::reliquary, MovesetTuningClient.Target.known(BINDING)));
		shots.add(new MovesetTuningClient.Shot("animus-reliquary-avatar-fan", null, StaffGrip.WEAPON, false, RELIQUARY_STAND,
				RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY_HOLD, mc -> MovesetTuningClient.waited(30), 0, 1,
				AnimusMovesetScene::reliquary, MovesetTuningClient.Target.known("summon_avatar")));
		shots.add(new MovesetTuningClient.Shot("animus-reliquary-tide-socket", null, StaffGrip.WEAPON, false, RELIQUARY_STAND,
				RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY, mc -> MovesetTuningClient.waited(12), 0, 1,
				AnimusMovesetScene::reliquary, MovesetTuningClient.Target.equipped(TIDE)));
		return List.copyOf(shots);
	}

	/** A shot in first person and again from the side camera. */
	private static void both(List<MovesetTuningClient.Shot> shots, String name, String family, Vec3 aim,
			MovesetTuningClient.Input input, Predicate<Minecraft> ready, int delay, int stills,
			BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new MovesetTuningClient.Shot(name, family, StaffGrip.WEAPON, false, STAND, aim, input, ready, delay, stills, scene));
		shots.add(new MovesetTuningClient.Shot(name + "-third-person", family, StaffGrip.WEAPON, true, STAND, aim, input, ready, delay,
				stills, scene));
	}

	// ── What a still waits on, as the client sees it ──

	private static Optional<HematicTideEntity> crest(Minecraft mc) {
		return mc.level.getEntitiesOfClass(HematicTideEntity.class, mc.player.getBoundingBox().inflate(30),
				crest -> crest.ownerId() == mc.player.getId()).stream().findFirst();
	}

	private static Optional<HematicSlabEntity> slab(Minecraft mc) {
		return mc.level.getEntitiesOfClass(HematicSlabEntity.class, mc.player.getBoundingBox().inflate(12),
				slab -> slab.ownerId() == mc.player.getId()).stream().findFirst();
	}

	private static Optional<CloudEntityBlood> cloud(Minecraft mc) {
		return mc.level.getEntitiesOfClass(CloudEntityBlood.class, mc.player.getBoundingBox().inflate(20),
				cloud -> cloud.condensed() && cloud.condenserId() == mc.player.getId()).stream().findFirst();
	}

	/** The condensed cloud become a Tempest: no longer condensed, at the Tempest's width. */
	private static Optional<CloudEntityBlood> tempest(Minecraft mc) {
		return mc.level.getEntitiesOfClass(CloudEntityBlood.class, mc.player.getBoundingBox().inflate(20),
				cloud -> !cloud.condensed() && cloud.radius() >= 2.9D).stream().findFirst();
	}

	/** How far the nearest of the scene's husks stands from the caster. */
	private static double nearest(Minecraft mc) {
		return mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(16), Entity::isAlive).stream()
				.mapToDouble(husk -> husk.distanceTo(mc.player)).min().orElse(Double.MAX_VALUE);
	}

	private static boolean between(double value, double low, double high) {
		return value >= low && value <= high;
	}

	/** The heavy ravager has been tugged half a block nearer than it was set. */
	private static boolean heavyTugged(Minecraft mc) {
		return mc.level.getEntitiesOfClass(Ravager.class, mc.player.getBoundingBox().inflate(16), Entity::isAlive).stream()
				.anyMatch(heavy -> heavy.distanceTo(mc.player) < HEAVE_SET - 0.5D);
	}

	// ── Staging, on the server ──

	/** What a staged crest meets on its roll. */
	private enum Ground { CARRY, HEAVY, WALL }

	/** The yard's knowledge and carried families, and nothing else. */
	private static void yard(ServerLevel level, ServerPlayer player) {
		prepare(player);
	}

	private static void prepare(ServerPlayer player) {
		MovesetTuningClient.learnAll(player, LEARNED);
		// The yard's holds strain the veins shot after shot; the client's refill restores blood, not them, and a dead
		// head section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		for (String family : CARRIED) if (!equipped.contains(family)) equipped.add(family);
		known.setEquippedManipNames(equipped);
		// The chosen forms, set as the Staff Cradle sets them (the pose syncs them); no chosen line in the stills.
		known.setFamilyVariant(BINDING, "chain_blood_binding");
		known.setFamilyVariant("summon_avatar", "summon_avatar_legs");
	}

	/**
	 * A crest gathered at the caster's feet to the full stage and let go along their look: past two husks it carries, at
	 * a ravager too heavy to carry it stops, or into a wall two high.
	 */
	private static void rolled(ServerLevel level, ServerPlayer player, Ground ground) {
		prepare(player);
		switch (ground) {
			case CARRY -> {
				Husk near = husk(level, new Vec3(0.5, 0, -2.5));
				Husk far = husk(level, new Vec3(1.8, 0, -1.0));
				MovesetTuningClient.sceneMobs(near.getId(), far.getId());
			}
			case HEAVY -> MovesetTuningClient.sceneMobs(heavy(level, new Vec3(0.5, 0, -2.0)).getId());
			case WALL -> {
				for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(MovesetTuningClient.at(new Vec3(-4, 0, 1))),
						BlockPos.containing(MovesetTuningClient.at(new Vec3(5, 1, 1)))))
					level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
				Husk rider = husk(level, new Vec3(0.5, 0, -3.0));
				MovesetTuningClient.sceneMobs(rider.getId());
			}
		}
		HematicTideEntity crest = new HematicTideEntity(EntityInit.hematic_tide.get(), level);
		crest.gather(player);
		level.addFreshEntity(crest);
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (crest.isRemoved()) return false;
			if (ticks[0] < 30) {
				crest.setStage(ticks[0] < 10 ? 1 : ticks[0] < 20 ? 2 : 3);
				crest.follow(caster);
				return true;
			}
			crest.roll(caster);
			return false;
		});
	}

	/** A skeleton at the far end loosing an arrow at the caster every three quarters of a second. */
	private static void archers(ServerLevel level, ServerPlayer player) {
		prepare(player);
		AbstractSkeleton archer = MovesetTuningClient.skeleton(level, new Vec3(0.5, 0, 6.5), player);
		if (archer == null) return;
		archer.setNoAi(true);
		MovesetTuningClient.sceneMobs(archer.getId());
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (!archer.isAlive() || ticks[0] > 400) return false;
			if (ticks[0] >= 24 && ticks[0] % 15 == 0) loose(archer, caster);
			return true;
		});
	}

	/** A husk in the slab's fall strip; the slab is let fall, or struck past its pool, once it has stood a moment. */
	private static void slabEnds(ServerLevel level, ServerPlayer player, boolean burst) {
		prepare(player);
		Husk under = husk(level, new Vec3(0.5, 0, -1.2));
		MovesetTuningClient.sceneMobs(under.getId());
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			Optional<HematicSlabEntity> standing = HematicSlabs.standing(caster);
			if (standing.isEmpty()) return ticks[0] < 120;
			if (standing.get().phase() != HematicSlabRules.Phase.HOLD || standing.get().phaseAge() < 10) return true;
			if (burst) HematicSlabs.strike(caster, standing.get(), HematicSlabRules.POOL + 5.0D);
			else HematicSlabs.fall(caster);
			return false;
		});
	}

	/** A husk straight ahead, for the guard aimed at a creature. */
	private static void huskAhead(ServerLevel level, ServerPlayer player) {
		prepare(player);
		MovesetTuningClient.sceneMobs(husk(level, new Vec3(0.5, 0, -2.5)).getId());
	}

	/** Two husks beside the cloud's patch, under its rain. */
	private static void cloudYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk one = husk(level, CLOUD_FLOOR.add(1.1, 0.5, 0));
		Husk two = husk(level, CLOUD_FLOOR.add(-1.1, 0.5, 0.8));
		MovesetTuningClient.sceneMobs(one.getId(), two.getId());
	}

	/** The cloud let burst, or broken into a Tempest by the click, once it has been fed a little more than a second. */
	private static void cloudEnds(ServerLevel level, ServerPlayer player, boolean tempest) {
		cloudYard(level, player);
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			Optional<CloudEntityBlood> fed = BloodCloudCondensers.cloud(caster);
			if (fed.isEmpty() || fed.get().fedTicks() < 24) return ticks[0] < 160;
			if (tempest) return !SculptingSessions.accent(caster) && ticks[0] < 160;
			fed.get().rainOut(com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondenseRules.RAIN_OUT_TICKS);
			return false;
		});
	}

	/** Three husks inside the binding's reach for the chain binding, and the click that heaves them once the bind has held. */
	private static void heaveYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		double z = STAND.z + HEAVE_SET;
		Husk middle = husk(level, new Vec3(0.5, 0, z));
		Husk left = husk(level, new Vec3(2.0, 0, z + 0.3));
		Husk right = husk(level, new Vec3(-1.0, 0, z + 0.3));
		MovesetTuningClient.sceneMobs(middle.getId(), left.getId(), right.getId());
		heaveWhenBound(player);
	}

	/** A ravager inside the binding's reach, too heavy to reel: bound by the plain binding, then tugged. */
	private static void heavyYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant(BINDING, "");
		MovesetTuningClient.sceneMobs(heavy(level, new Vec3(0.5, 0, STAND.z + HEAVE_SET)).getId());
		heaveWhenBound(player);
	}

	/** The heave's click, sent as the attack button would be, once the hold has bound for a while. */
	private static void heaveWhenBound(ServerPlayer player) {
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (ticks[0] < 36) return true;
			return !SculptingSessions.accent(caster) && ticks[0] < 160;
		});
	}

	/** The Reliquary on the floor ahead, facing the stand. */
	private static void reliquary(ServerLevel level, ServerPlayer player) {
		prepare(player);
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/** A husk light enough for Animus's mass to move: standing still, the vanilla health. */
	private static Husk husk(ServerLevel level, Vec3 offset) {
		Husk husk = EntityType.HUSK.create(level);
		Vec3 pos = MovesetTuningClient.at(offset);
		husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		husk.setNoAi(true);
		husk.setPersistenceRequired();
		level.addFreshEntity(husk);
		return husk;
	}

	/**
	 * A ravager standing still, past Animus's mass by its health. A hostile body, so the strict harm rule lets the tide
	 * and the binding reach it (an iron golem is refused).
	 */
	private static Mob heavy(ServerLevel level, Vec3 offset) {
		Ravager heavy = EntityType.RAVAGER.create(level);
		Vec3 pos = MovesetTuningClient.at(offset);
		heavy.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		heavy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEAVY_HEALTH);
		heavy.setHealth(heavy.getMaxHealth());
		// Goals cleared rather than no AI: a mob without AI ignores the tug's push, and the tug is the shot.
		heavy.goalSelector.removeAllGoals(goal -> true);
		heavy.targetSelector.removeAllGoals(goal -> true);
		heavy.setPersistenceRequired();
		level.addFreshEntity(heavy);
		return heavy;
	}

	/** One arrow loosed straight at the caster's chest. */
	private static void loose(AbstractSkeleton archer, ServerPlayer target) {
		Arrow arrow = new Arrow(archer.level(), archer, new ItemStack(Items.ARROW), archer.getMainHandItem());
		Vec3 from = archer.getEyePosition();
		Vec3 to = target.position().add(0, target.getBbHeight() * 0.6D, 0);
		arrow.setPos(from.add(to.subtract(from).normalize()));
		Vec3 path = to.subtract(arrow.position());
		arrow.shoot(path.x, path.y, path.z, 3.0F, 0.0F);
		arrow.setNoGravity(true);
		archer.level().addFreshEntity(arrow);
	}
}
