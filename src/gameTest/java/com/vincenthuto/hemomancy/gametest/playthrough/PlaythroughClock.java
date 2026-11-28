package com.vincenthuto.hemomancy.gametest.playthrough;

import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRitePhase;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteWaveRules;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteOrdealEngine;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteTargetGeometry;
import com.vincenthuto.hemomancy.common.entity.utility.HumanitySpriteEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * The order of a test that spans server ticks. Steps run one after another on real server ticks, driven by one
 * {@code helper.onEachTick} task; game time is never jumped. A step that finishes on its first tick hands over to the
 * next in the same tick, so instant checks between timed steps cost nothing.
 *
 * <pre>{@code
 * PlaythroughClock.start(helper)
 *     .then(() -> player.choose(vicar, "vicar_begin_initiation"))
 *     .step(player.tickPlayer(EarlyInitiation.DURATION + 1))
 *     .then(() -> helper.assertTrue(player.degree() == 1, "initiated"))
 *     .run();
 * }</pre>
 *
 * Pending blood crafts and infusions tick on the level's own tick ({@code HarbingerCardinalRiteEvents#onLevelTick}),
 * exactly as in play; nothing here ticks them again.
 *
 * {@link #run()} must be called from the test method itself: the GameTest framework schedules tick tasks in a map it
 * is iterating while ticks run, so nothing here schedules from inside a tick. When the last step finishes the test
 * succeeds; a step that throws fails it; a clock still running at the test's timeout fails with the step it was on.
 */
public final class PlaythroughClock {
	/** One stretch of a test. {@code tick} is called once per server tick with the ticks spent in the step so far. */
	@FunctionalInterface
	public interface Step {
		/** Does this tick's work; true once the step is finished. */
		boolean tick(int ticks);

		default String label() {
			return "step";
		}
	}

	private record Labelled(String label, Step step) implements Step {
		@Override public boolean tick(int ticks) { return step.tick(ticks); }
	}

	private final GameTestHelper helper;
	private final List<Step> steps = new ArrayList<>();
	private boolean started;
	/** Where a running segment inserts the steps it builds; -1 outside a segment. */
	private int insertAt = -1;
	private int index;
	private int stepTicks;
	private boolean finished;

	private PlaythroughClock(GameTestHelper helper) {
		this.helper = helper;
	}

	public static PlaythroughClock start(GameTestHelper helper) {
		return new PlaythroughClock(helper);
	}

	/** An instant step. */
	public PlaythroughClock then(Runnable action) {
		add(new Labelled("then", ticks -> {
			action.run();
			return true;
		}));
		return this;
	}

	/** A timed step built now. */
	public PlaythroughClock step(Step step) {
		add(step);
		return this;
	}

	/** A timed step built when the clock reaches it, so it can use what earlier steps made. */
	public PlaythroughClock step(Supplier<? extends Step> factory) {
		Step[] built = new Step[1];
		add(new Labelled("lazy step", ticks -> {
			if (built[0] == null) built[0] = factory.get();
			return built[0].tick(ticks);
		}));
		return this;
	}

	/** Waits {@code ticks} server ticks. */
	public PlaythroughClock idle(int ticks) {
		add(new Labelled("idle " + ticks, spent -> spent >= ticks));
		return this;
	}

	/** Runs {@code action} once per tick for {@code ticks} ticks, given the tick index. */
	public PlaythroughClock everyTick(int ticks, IntConsumer action) {
		add(new Labelled("every tick x" + ticks, spent -> {
			if (spent >= ticks) return true;
			action.accept(spent);
			return spent + 1 >= ticks;
		}));
		return this;
	}

	/** Waits until {@code done}, checked once per tick, failing with {@code what} after {@code maxTicks}. */
	public PlaythroughClock until(int maxTicks, BooleanSupplier done, String what) {
		add(new Labelled("until " + what, spent -> {
			if (done.getAsBoolean()) return true;
			if (spent >= maxTicks) helper.fail("Still waiting after " + maxTicks + " ticks: " + what);
			return false;
		}));
		return this;
	}

	/**
	 * A stretch whose steps are built when the clock reaches it: {@code build} runs then, may set things up (spawn the
	 * band's speakers, lay its blocks) and adds its steps to this clock, and they run next, before anything added after
	 * the segment. This is how one long test plays several band chains in turn, each set up only when its turn comes.
	 */
	public PlaythroughClock segment(String label, Consumer<PlaythroughClock> build) {
		add(new Labelled("segment " + label, ticks -> {
			insertAt = index + 1;
			try {
				build.accept(this);
			} finally {
				insertAt = -1;
			}
			return true;
		}));
		return this;
	}

	private void add(Step step) {
		if (insertAt >= 0) steps.add(insertAt++, step);
		else steps.add(step);
	}

	/** Starts the clock. Call once, from the test method. The test succeeds when the last step finishes. */
	public void run() {
		if (started) throw new IllegalStateException("The clock is already running");
		started = true;
		int timeout = helper.testInfo.getTimeoutTicks();
		helper.onEachTick(() -> {
			if (finished) return;
			while (index < steps.size()) {
				Step step = steps.get(index);
				boolean done = step.tick(stepTicks);
				if (!done) {
					stepTicks++;
					break;
				}
				boolean instant = stepTicks == 0;
				index++;
				stepTicks = 0;
				if (!instant) break;
			}
			if (index >= steps.size()) {
				finished = true;
				helper.succeed();
				return;
			}
			if (helper.getTick() >= timeout - 1) {
				helper.fail("Timed out at step " + (index + 1) + "/" + steps.size() + " ("
						+ steps.get(index).label() + ") after " + stepTicks + " ticks in it");
			}
		});
	}

	// --- Static conveniences ---------------------------------------------------------------------------------------

	/** Runs {@code check} after {@code ticks} ticks. Call from the test method only. */
	public static void afterTicks(GameTestHelper helper, int ticks, Runnable check) {
		helper.runAfterDelay(ticks, check);
	}

	/** Runs {@code action} each tick for {@code ticks} ticks, then {@code then}. Call from the test method only. */
	public static void everyTick(GameTestHelper helper, int ticks, IntConsumer action, Runnable then) {
		start(helper).everyTick(ticks, action).then(then).run();
	}

	// --- Cardinal Rites --------------------------------------------------------------------------------------------

	/** A rite driven as {@link #rite(PlaythroughPlayer, BlockPos, int, BiFunction)} with no extra targets. */
	public static Step rite(PlaythroughPlayer player, BlockPos focusPos) {
		return rite(player, focusPos, 12000, (rite, recipe) -> null);
	}

	/**
	 * A Cardinal Rite played through: the player plants the Living Staff they hold on the focus (a real
	 * {@code useItemOn}; the rite must start), then holds Blood Projection (it must be in their inventory) at whatever
	 * the rite hungers for, each tick: an open anchor first, then {@code extraAim} (a sigil node or another target a
	 * band test knows), then the rite's daemon to seal it. Between targets the projection is released and the rite
	 * ticks on its own. The step ends when {@link CardinalRiteSavedData} holds no rite for the player, and fails after
	 * {@code maxTicks}. It never calls {@code CardinalRiteCompletion.complete}. The rite, its threats and the escrowed
	 * Staff are cleared when the test ends.
	 */
	public static Step rite(PlaythroughPlayer player, BlockPos focusPos, int maxTicks,
			BiFunction<ActiveCardinalRite, CardinalRiteRecipe, Vec3> extraAim) {
		return rite(player, focusPos, maxTicks, extraAim, true, () -> false);
	}

	/**
	 * {@link #rite(PlaythroughPlayer, BlockPos, int, BiFunction)} with two controls for interruption tests: with
	 * {@code plant} false the step takes up a rite already running for the player (after a relog, say) instead of
	 * planting the Staff, and when {@code pauseWhen} turns true (checked each tick once the rite runs) the projection
	 * is let go and the step ends with the rite still running.
	 */
	public static Step rite(PlaythroughPlayer player, BlockPos focusPos, int maxTicks,
			BiFunction<ActiveCardinalRite, CardinalRiteRecipe, Vec3> extraAim, boolean plant, BooleanSupplier pauseWhen) {
		RitePlan plan = RitePlan.standard().maxTicks(maxTicks).extraAim(extraAim).pauseWhen(pauseWhen);
		return rite(player, focusPos, plant ? plan : plan.takeUp());
	}

	/**
	 * A Cardinal Rite played through as {@code plan} says (see {@link RitePlan}). Each tick while the rite runs, in
	 * this order: the {@code onPhase} hook for the current phase; let go during a still interval once no anchor needs
	 * repair ({@code releaseOnStill}); attack the trial body ({@code trialPuppet}); Projection into an anchor that needs
	 * blood (siphoned anchors included); attack the nearest live rite threat ({@code fightThreats}); Projection at
	 * {@code extraAim} (by default the required support sigils' nodes); Projection at the daemon. The step ends when
	 * no rite is left for the player, and fails after {@code maxTicks} (by default {@link PlaythroughRites#defaultTicks}).
	 * It never calls {@code CardinalRiteCompletion.complete}. The rite, its threats and the escrowed Staff are cleared
	 * when the test ends.
	 */
	/** Past this many blocks from the eye a rite target is walked up to before projecting (Projection reaches 5.5). */
	private static final double WALK_IN_RANGE = 5.0D;
	/**
	 * A seeded rite waits to be planted until a player the level ticks (one in its entity storage, as after a real
	 * Chamber round trip) has a {@code tickCount} that is a multiple of this. That clock drives the player's periodic
	 * work (blood regeneration every 20 ticks, set and charm pulses) and how many level ticks pass before a rite
	 * depends on chunk loading, so without the wait the same seeded ordeal plays out differently. A captured player the
	 * level does not tick keeps {@code tickCount} 0 and never waits.
	 */
	private static final int LIVING_CLOCK_PHASE = 1200;

	public static Step rite(PlaythroughPlayer player, BlockPos focusPos, RitePlan plan) {
		GameTestHelper helper = player.helper();
		PlaythroughCleanup.onEnd(helper, () -> clearRite(player));
		BiFunction<ActiveCardinalRite, CardinalRiteRecipe, Vec3> extraAim = plan.extraAim() != null ? plan.extraAim()
				: PlaythroughRites.supportSigilNodes(player);
		return new Step() {
			private boolean planted;
			private boolean projecting;
			private Outcome.Probe probe;
			private int limit = plan.maxTicks();
			private CardinalRitePhase phase;
			private int phaseTicks;
			private boolean walkedIn;
			private java.util.Map<BlockPos, net.minecraft.world.level.block.Block> ground;
			private int groundNotes;
			private ActiveCardinalRite lastRite;
			private int waited;

			/** Whether the level ticks the player itself (after a real round trip it holds them in its entity storage). */
			private boolean ticking() {
				return riteLevel().getEntity(player.uuid()) == player.player();
			}

			/**
			 * The level the rite was planted in. A Chamber ordeal takes the player to another level while the rite runs
			 * on, so the rite is read here, never from wherever the player stands.
			 */
			private net.minecraft.server.level.ServerLevel riteLevel;

			private net.minecraft.server.level.ServerLevel riteLevel() {
				if (riteLevel == null) riteLevel = player.player().serverLevel();
				return riteLevel;
			}

			/**
			 * Diagnostic: the blocks round the focus when the rite starts, so a floor disturbed while the rite runs is
			 * logged with its cell, tick, phase and what the player was doing (this found the Projection infusing the
			 * Vascular Mending floor).
			 */
			private void watchGround(ActiveCardinalRite rite, int ticks) {
				var level = riteLevel();
				BlockPos centre = rite.getCenterPos();
				if (ground == null) {
					ground = new java.util.HashMap<>();
					for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-5, -2, -5), centre.offset(5, 2, 5))) {
						var state = level.getBlockState(pos);
						if (!state.isAir() && level.getBlockEntity(pos) == null) ground.put(pos.immutable(), state.getBlock());
					}
					return;
				}
				// A completed rite may consume its own structure; only a change while it still runs is news.
				if (groundNotes >= 3 || rite.isComplete() || rite.getPhase() == CardinalRitePhase.COMPLETE) return;
				for (var cell : ground.entrySet()) {
					var now = level.getBlockState(cell.getKey()).getBlock();
					if (now == cell.getValue()) continue;
					PlaythroughLog.note(helper, "rite ground changed at " + cell.getKey().toShortString() + " ("
							+ cell.getKey().subtract(centre).toShortString() + " from the focus): " + cell.getValue() + " -> " + now
							+ " at tick " + ticks + ", phase " + rite.getPhase() + ", wave " + rite.getCurrentWave()
							+ ", player at " + player.player().position() + " holding " + player.player().getMainHandItem()
							+ " using " + player.player().getUseItem() + ", projecting " + projecting);
					cell.setValue(now);
					if (++groundNotes >= 3) return;
				}
			}

			private void release() {
				if (projecting) player.releaseHold();
				projecting = false;
			}

			private final java.util.Set<java.util.UUID> seeded = new java.util.HashSet<>();

			/**
			 * Seeds the random of every creature that appears round the rite (its threats, what they summon, the
			 * daemon, a helper) the first tick it is seen; the ordeal spawns after the level's entities have ticked, so
			 * that is before their first tick. The seed comes from the plan, the wave, the kind and the offset from the
			 * centre: never from a UUID or a set's order, which differ from run to run.
			 *
			 * <p>Then the next entity id is made even. Vanilla runs a mob's full goal pass only on ticks where
			 * {@code tickCount + id} is even ({@code Mob.serverAiStep}), and the id is a server-wide counter: without
			 * this a wave's Wills start on one beat in one run and the other beat in the next, and hit on different
			 * ticks. Two throwaway Markers (never added to the level) are enough to set the parity.
			 */
			private void seedNewEntities(ActiveCardinalRite rite) {
				var level = riteLevel();
				net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(rite.getCenterPos())
						.inflate(rite.getRiteSize() / 2.0D + 16.0D);
				for (Entity entity : level.getEntities((Entity) null, around, e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
					if (!seeded.add(entity.getUUID())) continue;
					BlockPos offset = entity.blockPosition().subtract(rite.getCenterPos());
					long kind = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).hashCode();
					entity.getRandom().setSeed(plan.seed() ^ (31L * rite.getCurrentWave() + offset.asLong()) ^ (kind << 32));
				}
				Entity marker = net.minecraft.world.entity.EntityType.MARKER.create(level);
				if (marker != null && (marker.getId() & 1) == 0) net.minecraft.world.entity.EntityType.MARKER.create(level);
			}

			@Override
			public boolean tick(int ticks) {
				CardinalRiteSavedData saved = CardinalRiteSavedData.get(riteLevel());
				if (!planted && !plan.plant()) {
					planted = true;
					probe = Outcome.begin(player, null, "rite at " + focusPos.toShortString() + " (taken up)");
				}
				if (!planted && plan.seed() != null && ticking() && player.player().tickCount % LIVING_CLOCK_PHASE != 0) {
					waited++; // the level's own player clock is brought to the same phase every run
					return false;
				}
				if (!planted) {
					planted = true;
					probe = Outcome.begin(player, null, "rite at " + focusPos.toShortString());
					helper.assertTrue(player.player().getMainHandItem().is(ItemInit.living_staff.get()),
							"the player holds a Living Staff to plant on the focus");
					if (plan.seed() != null) player.player().getRandom().setSeed(plan.seed());
					Outcome use = player.useOn(focusPos);
					helper.assertTrue(saved.getRite(player.uuid()) != null,
							"planting the Staff starts a rite at " + focusPos.toShortString() + "; " + use.describe());
					return false;
				}
				ActiveCardinalRite rite = saved.getRite(player.uuid());
				if (rite == null) {
					if (lastRite != null) watchGround(lastRite, ticks);
					release();
					probe.finish();
					return true;
				}
				lastRite = rite;
				if (plan.seed() != null) seedNewEntities(rite);
				if (plan.pauseWhen().getAsBoolean()) {
					release();
					probe.finish();
					return true;
				}
				watchGround(rite, ticks);
				CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(player.player().level(), rite.getRecipeId());
				if (limit <= 0) limit = PlaythroughRites.defaultTicks(recipe);
				if (ticks - waited > limit) {
					HumanitySpriteEntity daemon = HumanitySpriteEntity.findBoundToRite(riteLevel(),
							player.uuid(), rite.getCenterPos());
					helper.fail("The rite at " + focusPos.toShortString() + " is still running after " + limit
							+ " ticks, phase " + rite.getPhase() + " (anchors consecrated=" + rite.areAnchorsConsecrated()
							+ ", sigil progress " + rite.getSigilProgress() + ", awakened " + rite.getAwakenedSigils()
							+ ", sacrifice " + rite.getSacrificeMl() + " mL, allies " + rite.getAllyRoles()
							+ ", daemon " + (daemon == null ? "none" : daemon.position()) + ", blood " + player.blood()
							+ ", at " + player.player().position() + ", next aim " + extraAim.apply(rite, recipe)
							+ ", hungry anchors " + hungryAnchors(rite, recipe) + ", threats " + rite.getRiteThreats().size()
							+ ", instability " + rite.getInstability() + ", "
							+ PlaythroughRites.describeAim(player, rite, recipe) + "); "
							+ player.chat());
				}
				if (rite.getPhase() != phase) {
					phase = rite.getPhase();
					phaseTicks = 0;
				}
				var hook = plan.onPhase().get(phase);
				int inPhase = phaseTicks++;
				if (hook != null) hook.accept(rite, inPhase);
				if (plan.releasesOnStill() && phase == CardinalRitePhase.STILL_INTERVAL && anchorAim(player, rite, recipe) == null) {
					release();
					return false;
				}
				if (plan.attacksTrialPuppet() && phase == CardinalRitePhase.PUPPET_TRIAL) {
					var trial = rite.puppeteerTrial();
					if (trial != null && trial.isManifested() && !trial.isDefeated() && trial.entityId() != null) {
						Entity body = player.player().serverLevel().getEntity(trial.entityId());
						if (body != null && body.isAlive()) {
							release();
							strike(player, body, plan);
							return false;
						}
					}
				}
				if (plan.fightsThreats() && phase == CardinalRitePhase.ORDEAL && defeatWave(rite)) {
					// "Defeat the puppeteers within 18s or the rite fails": a player kills them before tending anchors.
					Entity threat = nearestThreat(player, rite);
					if (threat != null) {
						release();
						strike(player, threat, plan);
						if (inPhase % 100 == 0) {
							PlaythroughLog.note(helper, "DEFEAT wave: struck " + PlaythroughPlayer.describe(threat) + " at "
									+ Math.round(threat.distanceTo(player.player())) + " blocks, health "
									+ (threat instanceof net.minecraft.world.entity.LivingEntity living ? living.getHealth() : -1)
									+ ", " + rite.getRiteThreats().size() + " threats left");
						}
						return false;
					}
					if (!rite.getRiteThreats().isEmpty() && inPhase % 100 == 0) {
						PlaythroughLog.note(helper, rite.getRiteThreats().size() + " rite threats of a DEFEAT wave are not live in "
								+ "the level (unloaded or gone); nothing to strike");
					}
				}
				Vec3 aim = plan.tracesFirst() && phase == CardinalRitePhase.ORDEAL ? extraAim.apply(rite, recipe) : null;
				if (aim == null) aim = anchorAim(player, rite, recipe);
				if (aim == null && plan.fightsThreats()) {
					Entity threat = nearestThreat(player, rite);
					if (threat != null) {
						release();
						strike(player, threat, plan);
						return false;
					}
				}
				if (aim == null) aim = extraAim.apply(rite, recipe);
				if (aim == null) {
					HumanitySpriteEntity daemon = HumanitySpriteEntity.findBoundToRite(riteLevel(),
							player.uuid(), rite.getCenterPos());
					aim = daemon == null ? null : daemon.position();
				}
				if (aim == null) {
					release();
					return false;
				}
				if (player.player().getEyePosition().distanceTo(aim) > WALK_IN_RANGE) {
					// ARRANGE: a target past Projection's reach (5.5 blocks) is walked up to, along the line from the
					// target toward the rite's centre so the player stays inside the circle.
					Vec3 centre = Vec3.atBottomCenterOf(rite.getCenterPos());
					Vec3 inward = new Vec3(centre.x - aim.x, 0.0D, centre.z - aim.z);
					// A target over the centre (the daemon) is walked up to from the player's own side instead.
					double reach = 2.5D;
					if (inward.lengthSqr() <= 1.0E-6D) {
						inward = new Vec3(player.player().getX() - aim.x, 0.0D, player.player().getZ() - aim.z);
						reach = 2.0D;
					}
					if (inward.lengthSqr() > 1.0E-6D) {
						Vec3 spot = aim.add(inward.normalize().scale(reach));
						player.moveTo(new Vec3(spot.x, player.player().getY(), spot.z));
						if (!walkedIn) PlaythroughLog.note(helper, "walked within reach of the rite target at " + aim);
						walkedIn = true;
					}
				}
				if (!projecting) {
					player.startHold(ItemInit.blood_projection.get(), aim);
					projecting = true;
				} else {
					player.aim(aim);
				}
				player.holdTick();
				return false;
			}

			@Override
			public String label() {
				return "rite at " + focusPos.toShortString();
			}
		};
	}

	/** One swing at {@code target}, with the plan's weapon when the player carries it. */
	private static void strike(PlaythroughPlayer player, Entity target, RitePlan plan) {
		if (plan.weapon() != null && player.count(plan.weapon()) > 0) player.wield(plan.weapon());
		player.attack(target);
	}

	/** Whether the ordeal's current wave must be won by killing its threats (the false omens' puppeteers). */
	private static boolean defeatWave(ActiveCardinalRite rite) {
		return rite.getCurrentWave() < rite.getWaveDeck().size() && CardinalRiteWaveRules.objective(
				rite.getWaveDeck().get(rite.getCurrentWave())) == CardinalRiteWaveRules.Objective.DEFEAT;
	}

	/**
	 * The live rite threat nearest the player, or null. A tie goes to the lower x, then z: the threat set's order changes
	 * from run to run.
	 */
	private static Entity nearestThreat(PlaythroughPlayer player, ActiveCardinalRite rite) {
		var level = player.player().serverLevel();
		Entity nearest = null;
		double best = Double.MAX_VALUE;
		for (java.util.UUID id : rite.getRiteThreats()) {
			Entity entity = level.getEntity(id);
			if (entity == null || !entity.isAlive()) continue;
			double distance = entity.distanceToSqr(player.player());
			if (distance < best || (distance == best && (entity.getX() < nearest.getX()
					|| (entity.getX() == nearest.getX() && entity.getZ() < nearest.getZ())))) {
				best = distance;
				nearest = entity;
			}
		}
		return nearest;
	}

	/**
	 * An open anchor's aim point (an anchor that needs blood or instability repair), or null. Dry anchors come first,
	 * damaged or not: a dry anchor takes Projection as fill before its repair (PT-88), and while any anchor is dry the
	 * deficit keeps pressing instability back onto the ring, so mending a full anchor first never ends. Repairs follow.
	 */
	private static Vec3 anchorAim(PlaythroughPlayer player, ActiveCardinalRite rite, CardinalRiteRecipe recipe) {
		if (recipe == null || recipe.getCeremony() == null) return null;
		var anchors = recipe.getCeremony().anchors();
		for (int index = 0; index < anchors.size(); index++) {
			if (rite.bloodNeededForAnchor(index) > 0 && rite.instabilityRepairBloodNeeded(index) <= 0) {
				return CardinalRiteTargetGeometry.anchorAimPoint(rite.getCenterPos(), anchors.get(index).offset());
			}
		}
		for (int index = 0; index < anchors.size(); index++) {
			if (rite.bloodNeededForAnchor(index) > 0) {
				return CardinalRiteTargetGeometry.anchorAimPoint(rite.getCenterPos(), anchors.get(index).offset());
			}
		}
		for (int index = 0; index < anchors.size(); index++) {
			if (rite.instabilityRepairBloodNeeded(index) > 0) {
				return CardinalRiteTargetGeometry.anchorAimPoint(rite.getCenterPos(), anchors.get(index).offset());
			}
		}
		return null;
	}

	/** Each anchor that still asks for blood: index@offset need/repair (stall diagnostics). */
	private static String hungryAnchors(ActiveCardinalRite rite, CardinalRiteRecipe recipe) {
		if (recipe == null || recipe.getCeremony() == null) return "[]";
		List<String> out = new java.util.ArrayList<>();
		var anchors = recipe.getCeremony().anchors();
		for (int index = 0; index < anchors.size(); index++) {
			int need = rite.bloodNeededForAnchor(index);
			int repair = rite.instabilityRepairBloodNeeded(index);
			if (need > 0 || repair > 0) out.add(index + "@" + anchors.get(index).offset().toShortString() + " " + need + "/" + repair);
		}
		return out.toString();
	}

	private static void clearRite(PlaythroughPlayer player) {
		// The rite stands in the test's level even when an ordeal has the player elsewhere.
		var level = player.helper().getLevel();
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(level);
		ActiveCardinalRite rite = saved.getRite(player.uuid());
		if (rite == null) return;
		CardinalRiteOrdealEngine.clearThreats(level, rite);
		CardinalRiteStaffEscrow.restore(player.player(), rite);
		saved.removeRite(player.uuid());
		HumanitySpriteEntity daemon = HumanitySpriteEntity.findBoundToRite(level, player.uuid(), rite.getCenterPos());
		if (daemon != null) daemon.discard();
	}
}
