package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.StrandClientState;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.InitiatoryDegreeEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperamentEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EntityManipulationEffects;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastContext;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * With hemomancy.looksReview, the manipulation looks pass's review client (2026-12-07, plan Task G2): every look in scope,
 * fired the way a player fires it, caught at each mechanic moment its school's brief ({@code docs/looks/<school>.md})
 * names, in first person and from a third-person camera 8 and 16 blocks off, by day and by night.
 *
 * <p>Each look is a {@link Look} row in its school's scene ({@link LooksAnimusScene} to {@link LooksPlainScene}): the
 * memories it needs known, the Staff Cradle's Temper and heavy family as the Cradle would set them, the one memory
 * selected on the radial for R, the grip or weapon form in hand, the floor and bodies its brief stages, the controls it
 * presses ({@link Input}: the R cast, the held verb in the open grip, a moveset slot in the weapon grip, the flick) and its
 * moments ({@link #at} a tick after the first press, or {@link #when} what the client sees). Every look is fired twice, by
 * day ({@code time 6000}) and by night ({@code time 18000}); a plain-kit look ({@link Look#plainKit}) is fired again with
 * Animus set at the Cradle, its stills going to the Animus folder. At each moment the client draws three frames from the
 * same tick (the caster's own eyes, then a detached camera 8 and then 16 blocks from the look's focus, two blocks above the
 * caster's eyes) and writes
 * {@code screenshots/<school>/<id>-<moment>-<view>-<light>-<dist>.png}: view {@code 1p|3p}, light {@code day|night},
 * dist {@code 8|16} for third person and {@code 0} for first person.
 *
 * <p>The {@code budget} scene ({@link LooksBudgetScene}) stands three Wills and the player before twelve husks and has
 * each cast its school's looks in turn, school by school, and logs {@code LOOKS_REVIEW frame <scene> <avg> <worst>} in
 * milliseconds per school and for the whole. The run ends with {@code LOOKS_REVIEW captured <n>} and stops the client.
 *
 * <p>Run with {@code looksReviewClient}; after startup drop {@code {"op":"create","name":"LooksReview","seed":"1"}} into
 * {@code build/looks-review-client/operator/inbox} ({@code {"op":"open","name":"LooksReview"}} once the save exists).
 * {@code -PlooksOnly=<school|id>[,...]} keeps a school's looks (its own folder and the scene's), or the looks whose id
 * starts with a word; {@code budget} runs the budget scene alone. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class LooksClientReview {
	private static final String PROPERTY = "hemomancy.looksReview";
	private static final String ONLY = "hemomancy.looksReview.only";
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";
	/** The memories every look knows: the two verbs and plain blood's base kit. */
	public static final List<String> BASE = List.of("blood_lash", "hematic_riposte", "blood_rush", "venous_cling", "tendon_line");
	/** How long a pose may wait on what the client must see before the run begins anyway. */
	private static final int POSE_TIMEOUT = 120;
	private static final int ARM_TIMEOUT = 40;
	private static final int RELEASE_TIMEOUT = 40;
	/** Frames drawn on a view before it is grabbed: the first frame after a camera jump may cull stale sections. */
	private static final int WARM_FRAMES = 2;
	/** The arena's extent from its floor's centre: the floor at y -1, open air above it. */
	private static final int MIN_X = -24, MAX_X = 24, MIN_Z = -20, MAX_Z = 36, AIR = 20;
	public static final int DAY = 6000, NIGHT = 18000;

	/** One school's scene: its looks, in the order they are taken. */
	public interface Scene {
		/** The school's folder and filter word, such as {@code "plain"}. */
		String school();

		/** The floor this school's brief stands its looks on. */
		default Block floor() {
			return Blocks.SMOOTH_STONE;
		}

		/** The floor in {@code light} ({@link #DAY} or {@link #NIGHT}); a school may change it at night. */
		default Block floor(int light) {
			return floor();
		}

		List<Look> looks();
	}

	/** Every scene, in the order a whole run takes them; the budget scene runs only when asked for by name. */
	private static List<Scene> scenes() {
		return List.of(new LooksPlainScene(), new LooksAnimusScene(), new LooksFlammeusScene(), new LooksDuctilisScene(),
				new LooksLuxScene(), new LooksMortemScene(), new LooksCongeatioScene(), new LooksFerricScene(),
				new LooksTenebrisScene());
	}

	// ── A look and what it needs ──

	/** Where a plain-kit look is fired: as the look itself, with no Temper (plain blood), or with Animus set at the Cradle. */
	public enum Variant { OWN, PLAIN, ANIMUS }

	/**
	 * One look in scope: its brief section ({@code "5.1"}, {@code "P1"}), its still id, and how it is staged and fired. Built
	 * with {@link #look}; every setter returns the look.
	 */
	public static final class Look {
		final String section;
		final String id;
		final List<String> sections = new ArrayList<>();
		String school = "";
		Block floor;
		Scene owner;
		final List<String> learn = new ArrayList<>();
		boolean cradleSet;
		String moveset;
		EnumBloodTemper temper;
		String heavy = "";
		final Map<String, String> variants = new java.util.HashMap<>();
		StaffGrip grip = StaffGrip.WEAPON;
		String select;
		String form;
		boolean bare;
		Verb bareVerb;
		boolean staff = true;
		Vec3 stand = new Vec3(0.5, 0, 0.5);
		Vec3 aim = new Vec3(0.5, 1.2, 8.5);
		Vec3 focus;
		double cameraAngle = 135.0D;
		double cameraRise = 2.0D;
		boolean follow;
		BiConsumer<ServerLevel, ServerPlayer> scene = (level, player) -> { };
		Input input = Inputs.none();
		final List<Moment> moments = new ArrayList<>();
		final List<Timed> server = new ArrayList<>();
		int limit = -1;
		boolean plainKit;
		boolean sneak;
		final List<String> passives = new ArrayList<>();
		java.util.function.Supplier<ItemStack> held;
		int mastery = 1;
		String note = "";

		Look(String section, String id) {
			this.section = section;
			this.id = id;
			sections.add(section);
		}

		/** Further brief sections this look's stills also cover (a carrier and the cloud it becomes, say). */
		public Look also(String... more) {
			sections.addAll(List.of(more));
			return this;
		}

		/** Memories known for this look, beyond the base kit; a family form opens through its baseline. */
		public Look learn(String... ids) {
			learn.addAll(List.of(ids));
			return this;
		}

		/** The Staff's moveset as the Staff Cradle sets it for {@code id} ({@link MovesetFixtures#moveset}); null is plain blood. */
		public Look moveset(String id) {
			cradleSet = true;
			moveset = id;
			temper = null;
			if (id != null) learn(id);
			return this;
		}

		/** The Cradle's Temper and that Temper's heavy family ({@code ""} for none chosen). */
		public Look cradle(EnumBloodTemper school, String heavyFamily) {
			cradleSet = true;
			moveset = null;
			temper = school;
			heavy = heavyFamily == null ? "" : heavyFamily;
			if (!heavy.isEmpty()) learn(heavy);
			return this;
		}

		/** A heavy family's chosen variant, as the Cradle sets it. */
		public Look variant(String baseline, String member) {
			variants.put(baseline, member);
			learn(member);
			return this;
		}

		public Look grip(StaffGrip held) {
			grip = held;
			return this;
		}

		/** The one memory selected on the radial (and equipped), which R casts and the open grip's verbs answer with. */
		public Look select(String id) {
			select = id;
			learn(id);
			return this;
		}

		/** Taken with a Living weapon form out of the Staff ({@code "conjure_spear"}), as the flick leaves it. */
		public Look form(String conjureId) {
			form = conjureId;
			return this;
		}

		/** A passive memory known, equipped and switched on, as the Reliquary and the radial leave it. */
		public Look passive(String id) {
			passives.add(id);
			learn(id);
			return this;
		}

		/** Taken with {@code stack} in the main hand instead of the Staff (a stack to smelt, say). */
		public Look hold(java.util.function.Supplier<ItemStack> stack) {
			held = stack;
			staff = false;
			return this;
		}

		/** Taken without the Staff: an empty main hand, or with {@code verb} that verb's cell hand. */
		public Look bare(Verb verb) {
			bare = true;
			bareVerb = verb;
			return this;
		}

		/** Taken with nothing in hand at all and the Staff away (a cast that needs no Staff). */
		public Look noStaff() {
			staff = false;
			return this;
		}

		/** Where the caster stands, as an offset from the floor's centre. */
		public Look stand(double x, double y, double z) {
			stand = new Vec3(x, y, z);
			return this;
		}

		/** What the caster looks at as the look is fired. */
		public Look aim(double x, double y, double z) {
			aim = new Vec3(x, y, z);
			return this;
		}

		/** What the third-person camera looks at; by default the point between the caster's eyes and the aim. */
		public Look focus(double x, double y, double z) {
			focus = new Vec3(x, y, z);
			return this;
		}

		/**
		 * The third-person camera's bearing, in degrees from the caster's front toward their right: 0 in front looking
		 * back, 90 side-on from the right, 135 behind the right shoulder (the default), 180 behind.
		 */
		public Look camera(double degrees) {
			cameraAngle = degrees;
			return this;
		}

		/** The third-person camera keeps the caster at its middle, bearing off their own look, for a look that travels. */
		public Look follow() {
			follow = true;
			return this;
		}

		/** How far above the caster's eyes the third-person camera sits (two by default). */
		public Look rise(double blocks) {
			cameraRise = blocks;
			return this;
		}

		/** The ground and bodies of this look, built on the server once the arena is cleared. */
		public Look scene(BiConsumer<ServerLevel, ServerPlayer> build) {
			scene = build;
			return this;
		}

		public Look floor(Block block) {
			floor = block;
			return this;
		}

		public Look input(Input controls) {
			input = controls;
			return this;
		}

		/** The mastery level the look's memories are known at (1 by default; a family form opens at its own). */
		public Look mastery(int level) {
			mastery = level;
			return this;
		}

		/** Sneaking from the pose on, for a look that is fired crouched. */
		public Look sneak() {
			sneak = true;
			return this;
		}

		/** A moment {@code tick} client ticks after the first press. */
		public Look at(String name, int tick) {
			moments.add(new Moment(name, run -> run.tick >= tick));
			return this;
		}

		/** A moment taken the first tick {@code when} holds, after the moments before it. */
		public Look when(String name, Predicate<Run> when) {
			moments.add(new Moment(name, when));
			return this;
		}

		/** Something done on the server {@code tick} client ticks after the first press (a husk's swing, an arrow). */
		public Look server(int tick, BiConsumer<ServerLevel, ServerPlayer> action) {
			server.add(new Timed(tick, action));
			return this;
		}

		/** The run's last tick: moments not caught by then are taken as they stand and logged. */
		public Look limit(int ticks) {
			limit = ticks;
			return this;
		}

		/** A plain-kit look, fired with no Temper and again with Animus set at the Cradle. */
		public Look plainKit() {
			plainKit = true;
			return this;
		}

		/** What this look cannot stage exactly, logged with each still. */
		public Look note(String text) {
			note = text;
			return this;
		}

		public String section() {
			return section;
		}

		public String id() {
			return id;
		}

		int lastTick() {
			return limit > 0 ? limit : 240;
		}
	}

	/** A moment's name and when the client sees it. */
	public record Moment(String name, Predicate<Run> when) {
	}

	private record Timed(int tick, BiConsumer<ServerLevel, ServerPlayer> action) {
	}

	/** Starts a look row: its brief section and its still id. */
	public static Look look(String section, String id) {
		return new Look(section, id);
	}

	// ── The controls ──

	/** What a look presses, tick by tick from the first press (tick 0). */
	@FunctionalInterface
	public interface Input {
		void tick(Minecraft mc, Run run);

		/** Before the first press: true once the look may begin (a sneak seen, say). */
		default boolean armed(Minecraft mc, int ticks) {
			return true;
		}

		/** This input, then {@code next} from {@code tick} on (with its own ticks counted from there). */
		default Input then(int tick, Input next) {
			Input first = this;
			return new Input() {
				@Override
				public void tick(Minecraft mc, Run run) {
					first.tick(mc, run);
					if (run.tick >= tick) {
						run.tick -= tick;
						run.offset += tick;
						try {
							next.tick(mc, run);
						} finally {
							run.tick += tick;
							run.offset -= tick;
						}
					}
				}

				@Override
				public boolean armed(Minecraft mc, int ticks) {
					return first.armed(mc, ticks);
				}
			};
		}
	}

	/** The controls a player presses. Each releases what it held at its own tick; {@link Run#released} records it. */
	public static final class Inputs {
		private Inputs() {
		}

		public static Input none() {
			return (mc, run) -> { };
		}

		/** R pressed once: the selected memory's cast. */
		public static Input rCast() {
			return (mc, run) -> {
				if (run.tick == 0) {
					KeyMapping.click(KeyMappings.useManip.getKey());
					KeyMappings.useManip.setDown(true);
				}
				if (run.tick == 2) {
					KeyMappings.useManip.setDown(false);
					run.release();
				}
			};
		}

		/** R held {@code ticks} (a charge, or a continuous cast), then let go. */
		public static Input rHold(int ticks) {
			return (mc, run) -> {
				if (run.tick == 0) KeyMapping.click(KeyMappings.useManip.getKey());
				boolean down = ticks < 0 || run.tick < ticks;
				KeyMappings.useManip.setDown(down);
				if (!down && run.tick == ticks) run.release();
			};
		}

		/** The attack button clicked once (the weapon grip's light, a form's light). */
		public static Input light() {
			return clicks(0);
		}

		/** The attack button clicked at each of {@code ticks}. */
		public static Input clicks(int... ticks) {
			return (mc, run) -> {
				KeyMapping.set(mc.options.keyAttack.getKey(), false);
				for (int at : ticks) {
					if (run.tick == at) {
						clearMissTime(mc);
						KeyMapping.click(mc.options.keyAttack.getKey());
						KeyMapping.set(mc.options.keyAttack.getKey(), true);
					}
				}
			};
		}

		/** Use held {@code ticks} (the weapon grip's heavy, held Projection in the open grip), then let go; negative holds on. */
		public static Input heavy(int ticks) {
			return (mc, run) -> {
				if (run.tick == 0) KeyMapping.click(mc.options.keyUse.getKey());
				boolean down = ticks < 0 || run.tick < ticks;
				KeyMapping.set(mc.options.keyUse.getKey(), down);
				if (!down && run.tick == ticks) run.release();
			};
		}

		/** Held Projection in the open grip: use held {@code ticks}. */
		public static Input project(int ticks) {
			return heavy(ticks);
		}

		/** Held Absorption in the open grip: attack held {@code ticks}. */
		public static Input absorb(int ticks) {
			return (mc, run) -> {
				grabMouse(mc);
				if (run.tick == 0) KeyMapping.click(mc.options.keyAttack.getKey());
				boolean down = ticks < 0 || run.tick < ticks;
				KeyMapping.set(mc.options.keyAttack.getKey(), down);
				if (!down && run.tick == ticks) run.release();
			};
		}

		/** Sneak and use held {@code ticks} (the weapon grip's guard), the sneak seen before the press. */
		public static Input guard(int ticks) {
			return new Input() {
				@Override
				public void tick(Minecraft mc, Run run) {
					KeyMapping.set(mc.options.keyShift.getKey(), true);
					if (run.tick == 0) KeyMapping.click(mc.options.keyUse.getKey());
					boolean down = ticks < 0 || run.tick < ticks;
					KeyMapping.set(mc.options.keyUse.getKey(), down);
					if (!down && run.tick == ticks) run.release();
				}

				@Override
				public boolean armed(Minecraft mc, int armTicks) {
					KeyMapping.set(mc.options.keyShift.getKey(), true);
					return mc.player.isShiftKeyDown() && armTicks >= 3;
				}
			};
		}

		/** The movement key tapped (a press: the rush). */
		public static Input move() {
			return moveHold(1);
		}

		/** The movement key held {@code ticks}; negative holds on. */
		public static Input moveHold(int ticks) {
			return (mc, run) -> moveKey(mc).ifPresent(key -> {
				if (run.tick == 0) KeyMapping.click(key.getKey());
				boolean down = ticks < 0 || run.tick < ticks;
				KeyMapping.set(key.getKey(), down);
				if (!down && run.tick == ticks) run.release();
			});
		}

		/** The flick key (G) pressed once. */
		public static Input flick() {
			return (mc, run) -> {
				if (run.tick == 0) KeyMapping.click(KeyMappings.movesetFlick.getKey());
			};
		}

		/** Walking forward from {@code from} to {@code to} ticks. */
		public static Input walk(int from, int to) {
			return (mc, run) -> KeyMapping.set(mc.options.keyUp.getKey(), run.tick >= from && run.tick < to);
		}

		/** Jump pressed at {@code tick}. */
		public static Input jump(int tick) {
			return (mc, run) -> {
				if (run.tick == tick) {
					KeyMapping.click(mc.options.keyJump.getKey());
					KeyMapping.set(mc.options.keyJump.getKey(), true);
				}
				if (run.tick == tick + 2) KeyMapping.set(mc.options.keyJump.getKey(), false);
			};
		}

		/** The view turned by {@code degrees} a tick from {@code from} to {@code to} ticks (a whip's flick and sweep). */
		public static Input turn(int from, int to, float degrees) {
			return (mc, run) -> {
				if (run.tick >= from && run.tick < to) {
					mc.player.setYRot(mc.player.getYRot() + degrees);
					mc.player.setYHeadRot(mc.player.getYRot());
				}
			};
		}

		/** The look raised or lowered by {@code degrees} a tick from {@code from} to {@code to} ticks. */
		public static Input tilt(int from, int to, float degrees) {
			return (mc, run) -> {
				if (run.tick >= from && run.tick < to) mc.player.setXRot(mc.player.getXRot() + degrees);
			};
		}

		/** Both inputs at once. */
		public static Input both(Input first, Input second) {
			return new Input() {
				@Override
				public void tick(Minecraft mc, Run run) {
					first.tick(mc, run);
					second.tick(mc, run);
				}

				@Override
				public boolean armed(Minecraft mc, int ticks) {
					return first.armed(mc, ticks) && second.armed(mc, ticks);
				}
			};
		}
	}

	// ── A run: what a look's moments read ──

	/** One firing of a look, as the client sees it: ticks since the first press, the release, and what has been drawn. */
	public static final class Run {
		int tick;
		/** Ticks an input started inside {@link Input#then} is offset by, so a release is recorded in the run's own ticks. */
		int offset;
		int releasedAt = -1;
		final Minecraft mc;

		Run(Minecraft mc) {
			this.mc = mc;
		}

		public int tick() {
			return tick;
		}

		public Minecraft mc() {
			return mc;
		}

		public Player player() {
			return mc.player;
		}

		void release() {
			if (releasedAt < 0) releasedAt = tick + offset;
		}

		/** {@code ticks} or more after the input let go of what it held. */
		public boolean released(int ticks) {
			return releasedAt >= 0 && tick - releasedAt >= ticks;
		}

		/** Ticks since the newest cue of {@code form} arrived on this client, or -1 when none is drawn. */
		public long cueAge(ManipulationVisuals.Form form) {
			return LooksClientReview.cueAge(form);
		}

		/** A cue of {@code form} has been drawn for {@code ticks} or more. */
		public boolean cue(ManipulationVisuals.Form form, int ticks) {
			return cueAge(form) >= ticks;
		}

		/** The caster's strand (a lash) is out. */
		public boolean strand() {
			StrandClientState.Strand strand = StrandClientState.of(mc.player.getId());
			return strand != null && strand.cue != null;
		}

		/** The use button has been held {@code ticks} or more. */
		public boolean using(int ticks) {
			return mc.player.isUsingItem() && mc.player.getTicksUsingItem() >= ticks;
		}

		/** {@code slot} is held in the weapon grip for {@code ticks} or more. */
		public boolean holding(MovesetSlot slot, int ticks) {
			return MovesetHolds.holding(mc.player) && MovesetHolds.held(mc.player) == slot && mc.player.getTicksUsingItem() >= ticks;
		}

		/** A guard is up (school or plain) for {@code ticks} or more. */
		public boolean guarding(int ticks) {
			return (GuardService.guarding(mc.player) || MovesetHolds.holding(mc.player) && MovesetHolds.held(mc.player) == MovesetSlot.GUARD)
					&& mc.player.getTicksUsingItem() >= ticks;
		}

		/** {@code verb} is channelled for {@code ticks} or more. */
		public boolean channelling(Verb verb, int ticks) {
			return VerbChannel.channelling(mc.player).orElse(null) == verb && mc.player.getTicksUsingItem() >= ticks;
		}

		/** The caster clings. */
		public boolean clinging() {
			return HemoCapabilityAccess.getCling(mc.player).isClinging();
		}

		/** The caster's Tendon Line is rooted. */
		public boolean anchored() {
			return HemoCapabilityAccess.getTendonAnchor(mc.player).isSet();
		}

		/** The caster moves faster than {@code speed} blocks a tick across the ground. */
		public boolean moving(double speed) {
			return mc.player.getDeltaMovement().horizontalDistance() > speed;
		}

		/** The nearest entity of {@code type} within 40 blocks this client sees that passes {@code test}. */
		public <T extends Entity> java.util.Optional<T> entity(Class<T> type, Predicate<T> test) {
			return mc.level.getEntitiesOfClass(type, mc.player.getBoundingBox().inflate(40.0D), test).stream()
					.min(java.util.Comparator.comparingDouble(found -> found.distanceToSqr(mc.player)));
		}

		/** Whether an entity of {@code type} this client sees passes {@code test}. */
		public <T extends Entity> boolean sees(Class<T> type, Predicate<T> test) {
			return entity(type, test).isPresent();
		}

		/** The cue of {@code form} keyed to the caster, as the renderer holds it, or null. */
		public com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket liveCue(ManipulationVisuals.Form form) {
			return ManipulationVisualRenderer.liveCue(mc.player.getId(), form);
		}

		/** The first tick a condition held, kept per name, so a moment can count from it. */
		private final Map<String, Integer> marks = new java.util.HashMap<>();

		/** Ticks since {@code test} first held (marked under {@code name}), or -1 while it never has. */
		public int since(String name, boolean test) {
			Integer first = marks.get(name);
			if (first == null && test) {
				marks.put(name, tick);
				first = tick;
			}
			return first == null ? -1 : tick - first;
		}
	}

	// ── Run state ──

	private enum Phase { POSE, ARM, RUN, RELEASE, BUDGET, DONE }

	/** One firing: a look, how it is fired and in what light. */
	private record Shot(Look look, Variant variant, int light, boolean rehearsal) {
		Shot(Look look, Variant variant, int light) {
			this(look, variant, light, false);
		}

		String folder() {
			return variant == Variant.ANIMUS ? "animus" : look.school;
		}

		String lightName() {
			return light == DAY ? "day" : "night";
		}

		String label() {
			return folder() + "/" + look.id + (variant == Variant.OWN ? "" : "[" + variant.name().toLowerCase(Locale.ROOT) + "]") + "@" + lightName()
					+ (rehearsal ? " (rehearsal)" : "");
		}
	}

	private static Object stagedWorld;
	private static volatile boolean staged;
	private static volatile BlockPos arena;
	private static List<Shot> shots;
	private static boolean budget;
	private static int shot;
	private static int captured;
	private static Phase phase = Phase.POSE;
	private static int phaseTicks;
	private static boolean posed;
	private static Run run;
	private static int momentIndex;
	/** Ticks waited after staging before the first look; see {@link #WARM_UP_TICKS}. */
	private static int warmTicks;
	private static final int WARM_UP_TICKS = 100;
	private static boolean awaitingRelease;
	private static final Deque<Capture> captures = new ArrayDeque<>();
	private static Capture applied;
	private static int warmFrames;
	private static volatile Vec3 posedAt;
	private static volatile int[] sceneMobs = new int[0];
	private static ArmorStand eye;
	private static boolean thirdFrame;

	/** A still waiting to be drawn: its file and its camera. */
	private record Capture(String file, int distance, Vec3 cameraAt, Vec3 lookAt, Shot shot, String moment) {
		boolean thirdPerson() {
			return distance > 0;
		}
	}

	// ── The client loop ──

	@SubscribeEvent
	public static void tickPre(ClientTickEvent.Pre event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		// The controls and the crosshair are read from the caster's own eyes, whatever the last frame drew.
		Minecraft mc = Minecraft.getInstance();
		if (phase == Phase.BUDGET) return;
		if (mc.player != null && mc.getCameraEntity() != mc.player) restoreView(mc);
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null && mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
			Hemomancy.LOGGER.info("LOOKS_REVIEW skipped the accessibility screen");
		}
		if (mc.player == null || mc.getSingleplayerServer() == null) {
			stagedWorld = null;
			staged = false;
			return;
		}
		mc.options.pauseOnLostFocus = false;
		// A look that kills the caster (Phoenix Debt's lethal blow, when no rite saves them) respawns them at once.
		if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen) {
			mc.player.respawn();
			mc.setScreen(null);
		}
		MinecraftServer server = mc.getSingleplayerServer();
		UUID uuid = mc.player.getUUID();
		if (stagedWorld != server && mc.screen == null && mc.level.isLoaded(mc.player.blockPosition())) {
			stagedWorld = server;
			if (!server.getWorldData().getLevelName().equals(mc.getUser().getName())) {
				Hemomancy.LOGGER.warn("LOOKS_REVIEW the world is not named {}; nothing is staged", mc.getUser().getName());
				return;
			}
			// Frames as fast as the card draws them, so a moment's three views come from one tick.
			mc.options.framerateLimit().set(260);
			mc.options.enableVsync().set(false);
			// No cloud layer passing through the stills: the arena stands near cloud height.
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
			server.execute(() -> stage(server.getPlayerList().getPlayer(uuid), server));
		}
		if (!staged) return;
		runReview(mc, server, uuid);
	}

	/** Draws each waiting still's camera, two frames, then grabs it. */
	@SubscribeEvent
	public static void framePre(RenderFrameEvent.Pre event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		Capture next = captures.peekFirst();
		if (next == null && phase == Phase.BUDGET && budgetView != null) next = budgetView;
		if (next == null) return;
		if (applied != next) {
			applyView(mc, next, event.getPartialTick().getGameTimeDeltaPartialTick(false));
			applied = next;
			warmFrames = 0;
		} else if (next.thirdPerson()) {
			// Held where it is: the stand never moves, but its place follows the camera's eye height.
			placeEye(mc, next, event.getPartialTick().getGameTimeDeltaPartialTick(false));
		}
	}

	@SubscribeEvent
	public static void framePost(RenderFrameEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		Capture next = captures.peekFirst();
		if (next == null || applied != next || mc.player == null) return;
		if (++warmFrames < WARM_FRAMES) return;
		if (next.shot() != null && next.shot().rehearsal()) {
			captures.removeFirst();
			applied = null;
			if (captures.isEmpty()) restoreView(mc);
			return;
		}
		File folder = new File(new File(mc.gameDirectory, "screenshots"), next.file().substring(0, next.file().lastIndexOf('/')));
		folder.mkdirs();
		Screenshot.grab(mc.gameDirectory, next.file(), mc.getMainRenderTarget(), message -> {
		});
		captured++;
		Hemomancy.LOGGER.info("LOOKS_REVIEW still {} tick={} released={} {}", next.file(), run == null ? -1 : run.tick,
				run == null ? -1 : run.releasedAt, stateLine(mc));
		captures.removeFirst();
		applied = null;
		if (captures.isEmpty()) restoreView(mc);
	}

	/** The detached camera stands at the still's place with no distance behind it. */
	@SubscribeEvent
	public static void cameraDistance(CalculateDetachedCameraDistanceEvent event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		if (thirdFrame) event.setDistance(0.0F);
	}

	private static void applyView(Minecraft mc, Capture capture, float partialTick) {
		if (!capture.thirdPerson()) {
			restoreView(mc);
			return;
		}
		if (eye == null || eye.level() != mc.level) {
			eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
			eye.setInvisible(true);
			eye.setNoGravity(true);
		}
		placeEye(mc, capture, partialTick);
		mc.setCameraEntity(eye);
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		mc.gameRenderer.setRenderHand(false);
		mc.options.hideGui = true;
		thirdFrame = true;
	}

	/** The client-only stand placed so the camera's eye (at its own lerped eye height) is the still's camera. */
	private static void placeEye(Minecraft mc, Capture capture, float partialTick) {
		if (eye == null) return;
		double eyeHeight = cameraEyeHeight(mc, partialTick);
		Vec3 at = capture.cameraAt();
		Vec3 to = capture.lookAt().subtract(at);
		float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
		eye.setPos(at.x, at.y - eyeHeight, at.z);
		eye.xo = eye.getX();
		eye.yo = eye.getY();
		eye.zo = eye.getZ();
		eye.xOld = eye.getX();
		eye.yOld = eye.getY();
		eye.zOld = eye.getZ();
		eye.setYRot(yaw);
		eye.yRotO = yaw;
		eye.setXRot(pitch);
		eye.xRotO = pitch;
		eye.setYHeadRot(yaw);
		eye.yHeadRotO = yaw;
	}

	/** The main camera's own eye height this frame, which it lerps from whatever entity it last ticked with. */
	private static double cameraEyeHeight(Minecraft mc, float partialTick) {
		try {
			Field height = net.minecraft.client.Camera.class.getDeclaredField("eyeHeight");
			Field old = net.minecraft.client.Camera.class.getDeclaredField("eyeHeightOld");
			height.setAccessible(true);
			old.setAccessible(true);
			var camera = mc.gameRenderer.getMainCamera();
			float before = old.getFloat(camera), now = height.getFloat(camera);
			return before + (now - before) * partialTick;
		} catch (ReflectiveOperationException problem) {
			return mc.player.getEyeHeight();
		}
	}

	private static void restoreView(Minecraft mc) {
		thirdFrame = false;
		// A still interrupted by the tick is drawn again from its own camera on the next frame.
		applied = null;
		if (mc.player == null) return;
		if (mc.getCameraEntity() != mc.player) mc.setCameraEntity(mc.player);
		mc.options.setCameraType(CameraType.FIRST_PERSON);
		mc.gameRenderer.setRenderHand(true);
		mc.options.hideGui = false;
	}

	// ── The review ──

	private static List<Shot> shots() {
		if (shots == null) {
			List<String> words = Arrays.stream(System.getProperty(ONLY, "").split(",")).map(String::trim)
					.filter(word -> !word.isEmpty()).toList();
			budget = words.contains("budget");
			List<Shot> kept = new ArrayList<>();
			for (Scene scene : scenes()) {
				for (Look look : scene.looks()) {
					look.school = scene.school();
					look.owner = scene;
					List<Variant> variants = look.plainKit ? List.of(Variant.PLAIN, Variant.ANIMUS) : List.of(Variant.OWN);
					for (Variant variant : variants) {
						String folder = variant == Variant.ANIMUS ? "animus" : scene.school();
						boolean wanted = words.isEmpty() && !budget || words.contains(scene.school()) || words.contains(folder)
								|| words.stream().anyMatch(look.id::startsWith);
						if (!wanted) continue;
						kept.add(new Shot(look, variant, DAY));
						kept.add(new Shot(look, variant, NIGHT));
					}
				}
			}
			// A fresh launch draws its first far cameras slowly (their sections still building), which would put the first
			// look's third-person stills a few ticks late: the first firing is rehearsed once, its stills not kept.
			if (!kept.isEmpty()) {
				Shot first = kept.get(0);
				kept.add(0, new Shot(first.look(), first.variant(), first.light(), true));
			}
			shots = kept;
			Hemomancy.LOGGER.info("LOOKS_REVIEW {} firings{}", shots.size(), budget ? " and the budget scene" : "");
		}
		return shots;
	}

	private static void runReview(Minecraft mc, MinecraftServer server, UUID uuid) {
		if (phase == Phase.DONE) return;
		// The first frames of a fresh launch are slow (sections building, shaders warming): wait them out, so the first
		// look's moments are drawn on their own ticks.
		if (warmTicks < WARM_UP_TICKS) {
			warmTicks++;
			return;
		}
		if (phase == Phase.BUDGET) {
			if (LooksBudgetScene.tick(mc, server, uuid)) finish(mc);
			return;
		}
		if (shot >= shots().size()) {
			if (budget) {
				phase = Phase.BUDGET;
				return;
			}
			finish(mc);
			return;
		}
		Shot current = shots().get(shot);
		phaseTicks++;
		switch (phase) {
			case POSE -> {
				if (!posed) {
					posed = true;
					posedAt = null;
					captures.clear();
					applied = null;
					restoreView(mc);
					mc.getTutorial().setStep(TutorialSteps.NONE);
					mc.getToasts().clear();
					mc.gui.getChat().clearMessages(false);
					mc.gui.setOverlayMessage(Component.empty(), false);
					// The last look's cues and strands drawn no longer, so nothing of it is in this one's stills.
					ManipulationVisualRenderer.clearAll();
					StrandClientState.clear();
					clearClientLooks();
					if (current.look.sneak) KeyMapping.set(mc.options.keyShift.getKey(), true);
					server.execute(() -> pose(server.getPlayerList().getPlayer(uuid), current));
				}
				mc.level.setDayTime(current.light);
				String waiting = waitingOn(mc, current);
				if (waiting == null || phaseTicks > POSE_TIMEOUT) {
					if (waiting != null) Hemomancy.LOGGER.warn("LOOKS_REVIEW {} posed without {}", current.label(), waiting);
					next(Phase.ARM);
				}
			}
			case ARM -> {
				hush(mc);
				boolean armed = current.look.input.armed(mc, phaseTicks);
				if (armed || phaseTicks > ARM_TIMEOUT) {
					if (!armed) Hemomancy.LOGGER.warn("LOOKS_REVIEW {} never armed", current.label());
					run = new Run(mc);
					momentIndex = 0;
					awaitingRelease = false;
					next(Phase.RUN);
					act(mc, server, uuid, current);
				}
			}
			case RUN -> {
				hush(mc);
				run.tick++;
				act(mc, server, uuid, current);
			}
			case RELEASE -> {
				hush(mc);
				if (phaseTicks == 1) {
					releaseKeys(mc);
					restoreView(mc);
					if (mc.screen != null) mc.setScreen(null);
					if (HemoCapabilityAccess.getCling(mc.player).isClinging()) KeyMapping.click(mc.options.keyJump.getKey());
					server.execute(() -> letGo(server.getPlayerList().getPlayer(uuid)));
				}
				if (phaseTicks == 2) KeyMapping.set(mc.options.keyJump.getKey(), false);
				if ((!mc.player.isUsingItem() && captures.isEmpty() && phaseTicks > 3) || phaseTicks > RELEASE_TIMEOUT) {
					shot++;
					posed = false;
					next(Phase.POSE);
				}
			}
			default -> {
			}
		}
	}

	/** One tick of a run: the controls, the server's timed acts, and each moment as it comes. */
	private static void act(Minecraft mc, MinecraftServer server, UUID uuid, Shot current) {
		Look look = current.look;
		look.input.tick(mc, run);
		for (Timed timed : look.server) {
			if (timed.tick() == run.tick) server.execute(() -> {
				ServerPlayer player = server.getPlayerList().getPlayer(uuid);
				if (player != null) timed.action().accept(player.serverLevel(), player);
			});
		}
		// A moment waits for the last one's three frames, so each still is of its own tick.
		if (!captures.isEmpty()) return;
		if (awaitingRelease) {
			next(Phase.RELEASE);
			return;
		}
		boolean timedOut = run.tick >= look.lastTick();
		while (momentIndex < look.moments.size()) {
			Moment moment = look.moments.get(momentIndex);
			boolean seen = safeTest(moment, run);
			if (!seen && !timedOut) break;
			if (!seen) Hemomancy.LOGGER.warn("LOOKS_REVIEW {} {} never came; taken at tick {} {}", current.label(), moment.name(),
					run.tick, look.note.isEmpty() ? "" : "(" + look.note + ")");
			queue(mc, current, moment.name());
			momentIndex++;
			if (!timedOut) break;
		}
		// Done once every moment is queued; the release waits for the last moment's frames on the next ticks.
		if (momentIndex >= look.moments.size()) awaitingRelease = true;
	}

	private static boolean safeTest(Moment moment, Run run) {
		try {
			return moment.when().test(run);
		} catch (RuntimeException problem) {
			Hemomancy.LOGGER.warn("LOOKS_REVIEW moment {} could not be read: {}", moment.name(), problem.toString());
			return false;
		}
	}

	/** The three stills of one moment: first person, then 8 and 16 blocks off. */
	private static void queue(Minecraft mc, Shot current, String moment) {
		Look look = current.look;
		Vec3 casterEye = mc.player.getEyePosition();
		Vec3 aim = at(look.aim);
		Vec3 focus = look.follow ? casterEye.add(0, -0.4D, 0) : look.focus != null ? at(look.focus) : casterEye.lerp(aim, 0.5D);
		Vec3 forward = look.follow ? Vec3.directionFromRotation(0, mc.player.getYRot()) : aim.subtract(casterEye).multiply(1, 0, 1);
		if (forward.lengthSqr() < 1.0E-4D) forward = Vec3.directionFromRotation(0, mc.player.getYRot()).multiply(1, 0, 1);
		forward = forward.normalize();
		// The caster's right, facing +Z, is -X.
		Vec3 right = new Vec3(-forward.z, 0, forward.x);
		double angle = Math.toRadians(look.cameraAngle);
		Vec3 bearing = forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle))).normalize();
		String base = current.folder() + "/" + look.id + "-" + moment;
		captures.add(new Capture(base + "-1p-" + current.lightName() + "-0.png", 0, null, null, current, moment));
		for (int distance : new int[]{8, 16}) {
			Vec3 camera = focus.add(bearing.scale(distance));
			camera = new Vec3(camera.x, casterEye.y + look.cameraRise, camera.z);
			captures.add(new Capture(base + "-3p-" + current.lightName() + "-" + distance + ".png", distance, camera, focus, current, moment));
		}
	}

	private static void finish(Minecraft mc) {
		phase = Phase.DONE;
		releaseKeys(mc);
		restoreView(mc);
		Hemomancy.LOGGER.info("LOOKS_REVIEW captured {}", captured);
		mc.stop();
	}

	private static void next(Phase to) {
		phase = to;
		phaseTicks = 0;
	}

	/** No toast, chat line or tutorial hint in a still. */
	private static void hush(Minecraft mc) {
		mc.getToasts().clear();
		mc.gui.getChat().clearMessages(false);
		mc.getTutorial().setStep(TutorialSteps.NONE);
	}

	/** What the client still waits on before a posed look may begin, or null when it is all there. */
	private static String waitingOn(Minecraft mc, Shot current) {
		Look look = current.look;
		Vec3 at = posedAt;
		if (at == null) return "the server's pose";
		if (mc.player.position().distanceTo(at) > 0.4D) return "the player at the stand";
		if (look.form != null) {
			if (!Moveset.formOut(mc.player) || !look.form.equals(LivingStaffWeaponFormHelper.currentFormName(mc.player.getMainHandItem())))
				return "the weapon form in hand";
		} else if (look.bare) {
			ItemStack held = mc.player.getMainHandItem();
			if (look.bareVerb == null ? !held.isEmpty() : !held.is(CellHandFormHelper.itemFor(look.bareVerb))) return "the bare hand";
		} else if (look.staff) {
			if (!Moveset.focused(mc.player)) return "the Staff in hand";
			if (Moveset.grip(mc.player) != look.grip) return "the grip";
		}
		String selected = SculptingDispatcher.selectedManipulation(mc.player).map(BloodManipulation::getName).orElse("");
		if (!selected.equals(look.select == null ? "" : look.select)) return "the selection";
		if (CradleMoveset.temper(mc.player).orElse(null) != expectedTemper(current)) return "the moveset";
		if (mc.player.isUsingItem()) return "the last hold let go";
		for (int id : sceneMobs) if (mc.level.getEntity(id) == null) return "the scene's bodies";
		if (Math.floorMod(mc.level.getDayTime(), 24000L) != current.light) return "the light";
		if (look.sneak && !mc.player.isShiftKeyDown()) return "the sneak";
		return null;
	}

	/** The Temper the Cradle should hold once this firing is posed. */
	private static EnumBloodTemper expectedTemper(Shot current) {
		Look look = current.look;
		if (current.variant == Variant.ANIMUS) return EnumBloodTemper.ANIMUS;
		if (current.variant == Variant.PLAIN) return null;
		if (look.temper != null) return look.temper;
		if (look.moveset == null) return null;
		BloodManipulation registered = ManipulationInit.getByName(look.moveset);
		return registered == null ? null : registered.getTend();
	}

	private static void releaseKeys(Minecraft mc) {
		KeyMapping.set(mc.options.keyUse.getKey(), false);
		KeyMapping.set(mc.options.keyAttack.getKey(), false);
		KeyMapping.set(mc.options.keyShift.getKey(), false);
		KeyMapping.set(mc.options.keyUp.getKey(), false);
		KeyMapping.set(mc.options.keyJump.getKey(), false);
		KeyMappings.useManip.setDown(false);
		moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
	}

	private static java.util.Optional<KeyMapping> moveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) if (MOVE_KEY.equals(key.getName())) return java.util.Optional.of(key);
		return java.util.Optional.empty();
	}

	/** Vanilla holds an attack only with the mouse grabbed, which a background window is not. */
	private static void grabMouse(Minecraft mc) {
		try {
			Field field = net.minecraft.client.MouseHandler.class.getDeclaredField("mouseGrabbed");
			field.setAccessible(true);
			field.setBoolean(mc.mouseHandler, true);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("LOOKS_REVIEW could not hold the attack button: {}", problem.toString());
		}
	}

	private static void clearMissTime(Minecraft mc) {
		try {
			Field field = Minecraft.class.getDeclaredField("missTime");
			field.setAccessible(true);
			field.setInt(mc, 0);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("LOOKS_REVIEW could not clear the miss time: {}", problem.toString());
		}
	}

	/** Ticks since the newest drawn cue of {@code form} arrived, read from the renderer's own list; -1 for none. */
	static long cueAge(ManipulationVisuals.Form form) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return -1;
		try {
			Field list = ManipulationVisualRenderer.class.getDeclaredField("CUES");
			list.setAccessible(true);
			Field packet = ManipulationVisualRenderer.Cue.class.getDeclaredField("packet");
			packet.setAccessible(true);
			Field life = ManipulationVisualRenderer.Cue.class.getDeclaredField("life");
			life.setAccessible(true);
			long newest = Long.MIN_VALUE;
			for (Object cue : new ArrayList<>((List<?>) list.get(null))) {
				var sent = (com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket) packet.get(cue);
				if (sent.form() != form) continue;
				Object lifecycle = life.get(cue);
				Field born = lifecycle.getClass().getDeclaredField("born");
				born.setAccessible(true);
				newest = Math.max(newest, born.getLong(lifecycle));
			}
			return newest == Long.MIN_VALUE ? -1 : mc.level.getGameTime() - newest;
		} catch (ReflectiveOperationException | ClassCastException problem) {
			return -1;
		}
	}

	/**
	 * The client-side state of the looks a look before may have left drawing (laid paths, webs, strings, trails), cleared
	 * by name: each class's {@code clear()} or {@code clearClient()}, skipped when it has none.
	 */
	private static final List<String> CLIENT_LOOK_STATE = List.of(
			"client.data.BloodBindingTendrilClientState", "client.data.CrimsonFireClientState", "client.data.GlacialCourseClientState",
			"client.data.GravewalkClientState", "client.data.SpecularPaneClientState", "client.data.VerbRefusalClientState",
			"client.player.AnimusMovesetPlayerPose", "client.player.DuctilisMovesetPoseState", "client.player.FerricMovesetPoseState",
			"client.player.TenebrisMovesetPoseState", "client.player.WeaponArtClientState", "client.player.LivingStaffMorphClientState",
			"client.render.outpouring.OutpouringClientState", "client.render.world.BloodBindingHeaveGeometry",
			"client.render.world.BloodCloudCondenseGeometry", "client.render.world.BloodGuardGeometry",
			"client.render.world.BloodProjectileEffects", "client.render.world.CinderBreathFlames", "client.render.world.DeadPledgeGeometry",
			"client.render.world.GravewalkGeometry", "client.render.world.GroundRunRenderer", "client.render.world.HematicTideGeometry",
			"client.render.world.HungerDrawGeometry", "client.render.world.IronForkGeometry", "client.render.world.IronRetortGuardGeometry",
			"client.render.world.LuxUmbraEffects", "client.render.world.MarionetteTetherGeometry", "client.render.world.PuppetStringStates",
			"client.render.world.ReapingCutGeometry", "client.render.world.SaltatoryStepGeometry", "client.render.world.SynapticCurrentGeometry",
			"client.render.world.WeaponTrailRenderer", "common.manipulation.congeatio.GlacialCourseMove",
			"common.manipulation.ductilis.SaltatoryRun", "common.manipulation.ferric.FerricRecoilMove",
			"common.manipulation.flammeus.UpdraftMove", "common.manipulation.mortem.DeadPledgeTally",
			"common.manipulation.mortem.GravewalkPassages", "common.manipulation.mortem.GravewalkStrike",
			"common.manipulation.moveset.MovesetHolds", "common.manipulation.tenebris.VeilSlip");

	private static void clearClientLooks() {
		for (String name : CLIENT_LOOK_STATE) {
			try {
				Class<?> type = Class.forName("com.vincenthuto.hemomancy." + name);
				java.lang.reflect.Method clear;
				try {
					clear = type.getMethod("clearClient");
				} catch (NoSuchMethodException none) {
					clear = type.getMethod("clear");
				}
				clear.invoke(null);
			} catch (ReflectiveOperationException | RuntimeException problem) {
				Hemomancy.LOGGER.debug("LOOKS_REVIEW could not clear {}: {}", name, problem.toString());
			}
		}
	}

	/** What the caster is doing, for the log line of each still. */
	private static String stateLine(Minecraft mc) {
		Player player = mc.player;
		StrandClientState.Strand strand = StrandClientState.of(player.getId());
		return "grip=" + Moveset.grip(player) + " held=" + (MovesetHolds.holding(player) ? MovesetHolds.held(player) : "-")
				+ " guarding=" + GuardService.guarding(player) + " using=" + player.getTicksUsingItem()
				+ " channel=" + VerbChannel.channelling(player).map(Enum::name).orElse("-")
				+ " strand=" + (strand == null || strand.cue == null ? "none" : strand.form().name())
				+ " cling=" + HemoCapabilityAccess.getCling(player).isClinging()
				+ " temper=" + Moveset.activeTemper(player).map(Enum::name).orElse("-")
				+ " selected=" + SculptingDispatcher.selectedManipulation(player).map(BloodManipulation::getName).orElse("-")
				+ " heavy=" + Moveset.answering(player, MovesetSlot.HEAVY).map(BloodManipulation::getName).orElse("plain")
				+ " guard=" + Moveset.answering(player, MovesetSlot.GUARD).map(BloodManipulation::getName).orElse("plain")
				+ " move=" + Moveset.answering(player, MovesetSlot.MOVE).map(BloodManipulation::getName).orElse("plain");
	}

	// ── The server side ──

	/** A point given as an offset from the arena floor's centre. */
	public static Vec3 at(Vec3 offset) {
		BlockPos centre = arena;
		return new Vec3(centre.getX() + offset.x, centre.getY() + offset.y, centre.getZ() + offset.z);
	}

	public static Vec3 at(double x, double y, double z) {
		return at(new Vec3(x, y, z));
	}

	/** The block at offset ({@code x}, {@code y}, {@code z}) from the floor's centre (the floor is y -1). */
	public static BlockPos block(int x, int y, int z) {
		return arena.offset(x, y, z);
	}

	/** Sets the block at an offset, as the scene's ground. */
	public static void set(ServerLevel level, int x, int y, int z, BlockState state) {
		level.setBlock(block(x, y, z), state, 2);
	}

	/** Fills the box between two offsets (inclusive) with {@code state}. */
	public static void fill(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
		for (BlockPos pos : BlockPos.betweenClosed(block(x0, y0, z0), block(x1, y1, z1))) level.setBlock(pos, state, 2);
	}

	/** Records the bodies the client must see before a look begins; a scene calls it once with all of them. */
	public static void mobs(Entity... entities) {
		int[] ids = new int[entities.length];
		for (int i = 0; i < entities.length; i++) ids[i] = entities[i] == null ? -1 : entities[i].getId();
		sceneMobs = Arrays.stream(ids).filter(id -> id >= 0).toArray();
	}

	/** Adds bodies to those the client must see. */
	public static void moreMobs(Entity... entities) {
		int[] more = Arrays.stream(entities).filter(e -> e != null).mapToInt(Entity::getId).toArray();
		int[] all = Arrays.copyOf(sceneMobs, sceneMobs.length + more.length);
		System.arraycopy(more, 0, all, sceneMobs.length, more.length);
		sceneMobs = all;
	}

	/** The scene's bodies, as the server holds them. */
	public static List<Entity> sceneBodies(ServerLevel level) {
		List<Entity> bodies = new ArrayList<>();
		for (int id : sceneMobs) {
			Entity entity = level.getEntity(id);
			if (entity != null) bodies.add(entity);
		}
		return bodies;
	}

	/** A body standing still at an offset, facing the caster's spawn or the yaw given, made to stay. */
	public static <T extends Mob> T body(ServerLevel level, EntityType<T> type, double x, double z, float yaw) {
		T mob = type.create(level);
		if (mob == null) return null;
		Vec3 pos = at(x, 0, z);
		mob.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
		mob.setYHeadRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setNoAi(true);
		mob.setSilent(true);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	/** A still husk at an offset facing the caster (yaw 180 faces -Z), with health enough to take a look's hits. */
	public static Husk husk(ServerLevel level, double x, double z) {
		return husk(level, x, z, 180.0F);
	}

	public static Husk husk(ServerLevel level, double x, double z, float yaw) {
		Husk husk = body(level, EntityType.HUSK, x, z, yaw);
		if (husk == null) return null;
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
		husk.setHealth(husk.getMaxHealth());
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		return husk;
	}

	/** A husk of vanilla health, light enough for a look that moves or kills it. */
	public static Husk lightHusk(ServerLevel level, double x, double z) {
		return body(level, EntityType.HUSK, x, z, 180.0F);
	}

	/** A skeleton with a bow and a helmet, so the day does not burn it, standing still. */
	public static AbstractSkeleton skeleton(ServerLevel level, double x, double z) {
		AbstractSkeleton skeleton = body(level, EntityType.SKELETON, x, z, 180.0F);
		if (skeleton == null) return null;
		skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return skeleton;
	}

	/** A Will standing still at an offset, facing +Z, unhurt by the looks it casts beside: the entity casts' caster. */
	public static Mob will(ServerLevel level, double x, double z) {
		Mob will = com.vincenthuto.hemomancy.common.init.EntityInit.will.get().create(level);
		if (will == null) return null;
		Vec3 pos = at(x, 0, z);
		will.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		will.setNoAi(true);
		will.setInvulnerable(true);
		will.setPersistenceRequired();
		level.addFreshEntity(will);
		return will;
	}

	/** One arrow loosed straight at {@code target}'s chest from {@code archer}. */
	public static void loose(LivingEntity archer, LivingEntity target) {
		if (archer == null || target == null) return;
		ItemStack bow = archer.getMainHandItem().isEmpty() ? new ItemStack(Items.BOW) : archer.getMainHandItem();
		Arrow arrow = new Arrow(archer.level(), archer, new ItemStack(Items.ARROW), bow);
		Vec3 from = archer.getEyePosition();
		Vec3 to = target.position().add(0, target.getBbHeight() * 0.6D, 0);
		arrow.setPos(from.add(to.subtract(from).normalize()));
		Vec3 path = to.subtract(arrow.position());
		arrow.shoot(path.x, path.y, path.z, 3.0F, 0.0F);
		arrow.setNoGravity(true);
		archer.level().addFreshEntity(arrow);
	}

	/** The scene's first body of {@code type}, or null. */
	public static <T extends Entity> T first(ServerLevel level, Class<T> type) {
		for (Entity body : sceneBodies(level)) if (type.isInstance(body)) return type.cast(body);
		return null;
	}

	/** A body strikes the caster once, as a swing that lands would. */
	public static void swing(ServerLevel level, ServerPlayer player) {
		Mob striker = first(level, Mob.class);
		if (striker == null) return;
		striker.swing(InteractionHand.MAIN_HAND);
		player.hurt(level.damageSources().mobAttack(striker), 3.0F);
	}

	/** The scene's first archer looses one arrow at the caster. */
	public static void shoot(ServerLevel level, ServerPlayer player) {
		loose(first(level, AbstractSkeleton.class), player);
	}

	/** An entity casts {@code id} at {@code target} through its entity cast, as a Will does. */
	public static boolean entityCast(LivingEntity caster, String id, LivingEntity target) {
		BloodManipulation memory = ManipulationInit.getByName(id);
		if (memory == null || !EntityManipulationEffects.isSupported(memory)) return false;
		return EntityManipulationEffects.cast(memory, ManipulationCastContext.forWill(caster, target, ItemStack.EMPTY));
	}

	/** Runs {@code task} with the player on the integrated server's thread, from a client tick. */
	public static void onServer(Minecraft mc, Consumer<ServerPlayer> task) {
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null || mc.player == null) return;
		UUID uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player != null) task.accept(player);
		});
	}

	/** The arena high above the save's terrain, the rules a still needs, and the player a Harbinger of every Temper. */
	private static void stage(ServerPlayer player, MinecraftServer server) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		arena = player.blockPosition().atY(Math.max(player.getBlockY(), 180));
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String command : new String[]{"gamemode survival", "difficulty easy", "time set 6000", "gamerule doDaylightCycle false",
				"weather clear", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "gamerule keepInventory true",
				"gamerule randomTickSpeed 0", "gamerule doFireTick false", "gamerule mobGriefing false"})
			server.getCommands().performPrefixedCommand(source, command);
		var degree = HemoCapabilityAccess.getInitiatoryDegree(player);
		degree.setDegreeNumber(7);
		InitiatoryDegreeEvents.syncDegree(player, degree);
		HemoCapabilityAccess.getEquipment(player).setStackInSlot(HarbingerEquipmentMenu.CHARM_SLOT_INDEX,
				new ItemStack(ItemInit.charm_of_vascularium.get()));
		buildArena(level, Blocks.SMOOTH_STONE);
		Vec3 spawn = at(0.5, 0, 0.5);
		player.teleportTo(level, spawn.x, spawn.y, spawn.z, 0.0F, 0.0F);
		staged = true;
		Hemomancy.LOGGER.info("LOOKS_REVIEW staged at {}", arena);
	}

	/** The floor and the open air above it, only the blocks that differ set again. */
	private static void buildArena(ServerLevel level, Block floor) {
		BlockState ground = floor.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos pos : BlockPos.betweenClosed(arena.offset(MIN_X, -1, MIN_Z), arena.offset(MAX_X, AIR, MAX_Z))) {
			BlockState want = pos.getY() < arena.getY() ? ground : air;
			if (level.getBlockState(pos) != want) level.setBlock(pos, want, 2);
		}
		// Under the floor too, so a scene that digs or a pond that drains finds stone.
		for (BlockPos pos : BlockPos.betweenClosed(arena.offset(MIN_X, -3, MIN_Z), arena.offset(MAX_X, -2, MAX_Z))) {
			if (!level.getBlockState(pos).is(Blocks.STONE)) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
		}
	}

	/** Everything the last look left let go of, on the server. */
	private static void letGo(ServerPlayer player) {
		if (player == null) return;
		player.stopUsingItem();
		SculptingSessions.end(player, true);
		MovesetHolds.end(player);
		GuardService.lower(player);
		MoveService.release(player);
		if (HemoCapabilityAccess.getCling(player).isClinging()) ClingService.release(player, null);
		com.vincenthuto.hemomancy.common.manipulation.animus.AvatarManifestationManager.dismiss(player);
		com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService.forgetTaps(player);
	}

	/** Clears the last look, builds this one's ground and bodies, sets what it knows and holds, and stands the caster. */
	private static void pose(ServerPlayer player, Shot current) {
		if (player == null) return;
		Look look = current.look;
		ServerLevel level = player.serverLevel();
		letGo(player);
		MovesetTicks.logout(player);
		// Every session the last look left (a channel, a held guard, a run, a pledge, a stare), as a logout ends them.
		com.vincenthuto.hemomancy.common.event.TransientServerStateEvents.endPlayerSession(player);
		player.removeAllEffects();
		player.clearFire();
		player.setArrowCount(0);
		// A Last Rite spent a look before (Phoenix Debt's) is ready again.
		HemoCapabilityAccess.getPowerGuardrails(player).setLastRiteCooldownUntil(0L);
		level.getEntitiesOfClass(Entity.class, new AABB(arena).inflate(48.0D), entity -> !(entity instanceof Player))
				.forEach(Entity::discard);
		buildArena(level, look.floor != null ? look.floor : look.owner != null ? look.owner.floor(current.light) : Blocks.SMOOTH_STONE);
		// The last look's spilled blood, so no pool of it lies in this one's stills.
		for (var pool : com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools.near(level, at(0.5, 0, 6.0), 48.0D))
			com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools.take(level, pool, pool.amount() + 1.0F,
					com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools.Removal.FADED);
		sceneMobs = new int[0];
		level.setDayTime(current.light);
		// What this look knows: the verbs, the base kit and its own memories, nothing left from the look before.
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().clear();
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temperament.setTemperAlignment(school, 20.0F);
		List<String> learned = new ArrayList<>(List.of(ManipulationInit.blood_projection.get().getName(),
				ManipulationInit.blood_absorption.get().getName()));
		learned.addAll(BASE);
		learned.addAll(look.learn);
		if (look.form != null) learned.add(look.form);
		for (String id : learned) learn(player, known, id, look.learn.contains(id) || id.equals(look.form) ? look.mastery : 1);
		for (var entry : ManipulationInit.MANIPS.getEntries()) {
			BloodManipulation memory = entry.get();
			if (memory.getRemainingCooldownTicks(player) > 0) memory.capCooldown(player, 0);
		}
		BloodTemperamentEvents.syncTemperament(player, temperament);
		// The Staff's moveset, as the Cradle sets it.
		for (var variant : look.variants.entrySet()) known.setFamilyVariant(variant.getKey(), variant.getValue());
		if (current.variant == Variant.PLAIN) MovesetFixtures.cradle(player, null, "");
		else if (current.variant == Variant.ANIMUS) MovesetFixtures.cradle(player, EnumBloodTemper.ANIMUS, "");
		else if (look.temper != null) MovesetFixtures.cradle(player, look.temper, look.heavy);
		else MovesetFixtures.moveset(player, look.moveset);
		// The one selection, as the radial leaves it.
		known.setSelectedManip(BloodManipulation.BLANK);
		known.setSelectedMemoryRef(null);
		List<String> equipped = new ArrayList<>();
		if (look.select != null) equipped.add(look.select);
		// The Cradle's family carried too, as the moveset scenes carry it: a family's kit answers through it.
		if (look.moveset != null && !equipped.contains(look.moveset)) equipped.add(look.moveset);
		if (!look.heavy.isEmpty() && !equipped.contains(look.heavy)) equipped.add(look.heavy);
		for (String passive : look.passives) if (!equipped.contains(passive)) equipped.add(passive);
		known.setEquippedManipNames(equipped);
		if (look.select != null) MovesetFixtures.selectTool(player, look.select);
		for (String passive : look.passives) if (!known.isPassiveActive(passive)) known.togglePassive(passive);
		known.setStaffGrip(look.grip);
		known.setActiveVerb(look.bare && look.bareVerb != null ? look.bareVerb : Verb.PROJECT);
		KnownManipulationEvents.syncPlayerEvent(player);
		refill(player);
		// The hands: the Staff (or its form, or a bare hand), and nothing else carried.
		player.getInventory().selected = 0;
		for (int slot = 1; slot < player.getInventory().items.size(); slot++) player.getInventory().items.set(slot, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		if (look.bare) {
			player.setItemInHand(InteractionHand.MAIN_HAND, look.bareVerb == null ? ItemStack.EMPTY
					: new ItemStack(CellHandFormHelper.itemFor(look.bareVerb)));
		} else if (!look.staff) {
			player.setItemInHand(InteractionHand.MAIN_HAND, look.held == null ? ItemStack.EMPTY : look.held.get());
		} else {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
			if (look.form != null && !LivingStaffWeaponFormHelper.takeForm(player, ManipulationInit.getByName(look.form)))
				Hemomancy.LOGGER.warn("LOOKS_REVIEW {} the Staff did not take the form {}", current.label(), look.form);
		}
		look.scene.accept(level, player);
		refill(player);
		Vec3 feet = at(look.stand);
		Vec3 eyeAt = feet.add(0.0D, player.getEyeHeight(), 0.0D);
		Vec3 target = at(look.aim);
		double dx = target.x - eyeAt.x, dy = target.y - eyeAt.y, dz = target.z - eyeAt.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		player.teleportTo(level, feet.x, feet.y, feet.z, yaw, pitch);
		player.setDeltaMovement(Vec3.ZERO);
		player.fallDistance = 0.0F;
		posedAt = feet;
		Hemomancy.LOGGER.info("LOOKS_REVIEW pose {} {}", current.label(), look.note.isEmpty() ? "" : "(" + look.note + ")");
	}

	/** {@code id} known (a family form through its baseline) and its school's Temper enough for it. */
	public static void learn(ServerPlayer player, IKnownManipulations known, String id, int mastery) {
		BloodManipulation registered = ManipulationInit.getByName(id);
		if (registered == null) {
			Hemomancy.LOGGER.warn("LOOKS_REVIEW no manipulation {}", id);
			return;
		}
		known.getKnownManips().put(registered, new ManipLevel(Math.max(1, mastery), 0));
		ManipulationFamilyRegistry.form(id).ifPresent(form -> known.getKnownManips().merge(
				ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(id)), new ManipLevel(Math.max(mastery, form.requiredLevel()), 0),
				(had, now) -> had.getCurrentLevel() >= now.getCurrentLevel() ? had : now));
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		if (registered.getTend() != null && temperament.getAlignmentByTemper(registered.getTend()) < registered.getAlignLevel())
			temperament.setTemperAlignment(registered.getTend(), (float) registered.getAlignLevel() + 1.0F);
	}

	/** Blood topped up, the veins whole, the player whole and fed, Temper carried. */
	public static void refill(ServerPlayer player) {
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5000.0D);
		volume.setBloodVolume(5000.0D);
		BloodVolumeEvents.syncVolume(player, volume);
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		var whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, 100.0F);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		TemperFixtures.carry(player);
		player.setHealth(player.getMaxHealth());
		player.getFoodData().setFoodLevel(20);
	}

	/** The budget scene's camera, held on every frame of the scene. */
	private static Capture budgetView;

	/** Holds the budget scene's camera at {@code from} (an offset) looking at {@code to}, from now until the run ends. */
	static void holdBudgetView(Vec3 from, Vec3 to) {
		budgetView = new Capture("budget", 16, at(from), at(to), null, "budget");
	}

	/** One still of the budget scene from its camera, written to {@code file} under the screenshots folder. */
	static void budgetStill(Minecraft mc, String file) {
		if (budgetView == null) return;
		captures.add(new Capture(file, 16, budgetView.cameraAt(), budgetView.lookAt(), null, "budget"));
	}

	/** The budget scene's ground: the arena cleared and rebuilt by day, the player whole, nothing carried over. */
	static void prepareBudget(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		letGo(player);
		MovesetTicks.logout(player);
		player.removeAllEffects();
		level.getEntitiesOfClass(Entity.class, new AABB(arena).inflate(48.0D), entity -> !(entity instanceof Player))
				.forEach(Entity::discard);
		buildArena(level, Blocks.SMOOTH_STONE);
		level.setDayTime(DAY);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().clear();
		for (var entry : ManipulationInit.MANIPS.getEntries()) {
			BloodManipulation memory = entry.get();
			if (memory.getTend() != null) learn(player, known, memory.getName(), 1);
		}
		KnownManipulationEvents.syncPlayerEvent(player);
		refill(player);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
		Vec3 feet = at(0.5, 0, 0.5);
		player.teleportTo(level, feet.x, feet.y, feet.z, 0.0F, 5.0F);
	}

	private LooksClientReview() {
	}
}
