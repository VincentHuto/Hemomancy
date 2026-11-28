package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.StrandClientState;
import com.vincenthuto.hemomancy.client.screen.manips.RadialChooseManipScreen;
import com.vincenthuto.hemomancy.client.screen.radial.GenericRadialMenu;
import com.vincenthuto.hemomancy.client.screen.radial.TextRadialMenuItem;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.client.screen.overlay.VerbPreviewOverlay;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperamentEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandForm;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * With hemomancy.movesetTuning, a place to tune the blood moveset (stage 1) by hand, and its review stills.
 *
 * <p>Open or create any single-player world: once the world has loaded the player stands on a cleared floor with the
 * Living Staff in the weapon grip, blood that never runs low, the five base memories (Blood Lash, Hematic Riposte, Blood
 * Rush, Venous Cling, Tendon Line), Glacial Grasp, Blood Shot with its forms and Sanguine Magnetism with its forms
 * equipped, Hemorrhage selected for R and Blood Rush's full cast also on the radial. Around them: still husks to strike, three
 * that wander, two helmeted skeletons to guard against, a wall to cling to on either side and a ledge to zip to. Every
 * number of {@link MovesetTuning} is in {@code moveset-tuning.json} in the game directory and is read again within a
 * second of the file being saved; a line above the hotbar reads out the grip, the held slot, the guard, the speed and
 * the cling. Nothing is captured and nothing stops the game.
 *
 * <p>A world named after the player (the review inbox's {@code {"op":"create","name":"MovesetTuning","seed":"1"}})
 * is a review run instead: each slot in both grips is staged and held as a hand would, each still waits on what the
 * client sees (the grip and selection synced, the use running, the strand out, the guard up, the cling rooted, the
 * player moving), the stills land in {@code build/moveset-tuning-client/screenshots}, the log reads
 * {@code MOVESET_REVIEW captured N} and the client stops. {@code -PmovesetOnly=a,b} keeps only the shots whose names
 * start with one of those words. Run with {@code movesetTuningClient}. Excluded from release jars.
 *
 * <p>Stage 2 (the target decides): the player also knows the tool memories, none equipped, and the {@code yard-} shots
 * stand in the open grip with nothing selected on the radial before a tool yard built for them (a small oak, an ore face, a
 * furnace with raw iron in it, an unlit campfire, an Iron Brazier, dropped raw iron, a dropped damaged iron pickaxe, a
 * pond, a row of wheat and a cow). Each waits until the idle preview by the crosshair reads what answers there, and the
 * log line carries the preview and the answering memory; one shot sneaks before the cow and one before the oak, and one
 * holds Projection on the oak.
 *
 * <p>Stage 3 (school moves): the {@code hud-school-} shots set a Flammeus, a Congeatio and a Ferric family as the heavy at the
 * Cradle, each waiting until the panel reads something other than plain blood in the slot its Temper's school move fills,
 * and log what answers each slot. For them and for the {@code radial-weapon-} and {@code reliquary-} shots the player
 * also knows a spread of memories across all eight Tempers (Gloam Laceration left unknown, so Tenebris's light socket
 * reads dim). The {@code reliquary-} shots open a Mnemonic Reliquary set in the scene and rest the cursor where each still
 * needs it, read off the screen's own icon lists: a moveset socket on each wall, a family's tooltip, the family fan held
 * open, and an equipped family's socket; {@code radial-weapon-family} hovers a family's slice on the radial. Each logs
 * what it pointed at.
 *
 * <p>Each school's own scene (its shots, ground and creatures) is a {@link MovesetTuningScene} listed in
 * {@link MovesetTuningScenes}, taken after these shots; a school adds its scene there, never here. The pieces a scene
 * needs ({@link Shot}, {@link Input}, {@link Target}, {@link #at}, {@link #husk}, {@link #skeleton}, {@link #sceneMobs},
 * {@link #learnAll} and the wait conditions) are public for it.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class MovesetTuningClient {
	private static final String PROPERTY = "hemomancy.movesetTuning";
	private static final String ONLY = "hemomancy.movesetTuning.only";
	/** The movement key's name; looked up by name so this client needs nothing from the key registry. */
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";
	private static final String SHOT_FAMILY = "blood_shot";
	private static final String FERRIC_FAMILY = "sanguine_magnetism";
	/** The Ferric family's form the fan still marks as chosen. */
	private static final String GRASP = "glacial_grasp";
	private static final String FLAME = "crimson_flame_conjuration";
	private static final List<String> BASE = List.of("blood_lash", "hematic_riposte", "blood_rush", "venous_cling", "tendon_line");
	private static final List<String> FORMS = List.of("guided_blood_shot", "hematic_mortar", "sanguine_halo", "ferric_spikes",
			"ferric_rampart");
	private static final String SELECTED_R = "hemorrhage";
	private static final String SECOND_R = "blood_rush";
	private static final List<String> EQUIPPED = List.of(GRASP, SHOT_FAMILY, FERRIC_FAMILY, SELECTED_R, SECOND_R);
	/**
	 * The tool memories the yard answers with (blood moveset, stage 2): known only, never equipped, since known is
	 * enough and tool memories take no slot. Synaptic Jolt is known so the brazier shows a tank fed ahead of a memory
	 * that would claim it, and the pond the freeze ahead of the conductor.
	 */
	private static final List<String> TOOLS = List.of("sanguine_mending", "pyretic_forge", "lode_draw", "lignum_mortis",
			"furnace_veins", "crimson_flame_conjuration", "vital_effusion", "carrion_communion", "blood_eclipse", "synaptic_jolt");
	/**
	 * Stage 3's spread across the eight Tempers, known only from its own shots on (every registered school move's owner
	 * but Gloam Laceration, so one moveset socket reads dim): Animus, Flammeus, Ductilis and Lux fill the Reliquary's left
	 * wall, Mortem, Congeatio, Ferric and Tenebris its right.
	 */
	private static final List<String> SPREAD = List.of("blood_binding", "blood_cloud",
			"searing_lash", "scalding_updraft", "soaring_updraft", "sanguine_ignition", "cauterizing_rebuke",
			"sanguine_ward", "hematic_rebuke", "deadly_gaze",
			"hematic_flare", "prismatic_reproof", "lumen_suture",
			"exsanguinate", "grave_debt", "insatiable_hunger",
			"glacial_rampart", "cruor_javelin", "cryogenic_pulse", "osseous_bloom",
			"blood_needle", "blood_needle_fan", "iron_retort",
			"umbral_step", "void_shroud", "black_veil_covenant");
	/** How long one wait may run before the still is taken anyway and the miss is logged. */
	private static final int POSE_TIMEOUT = 100;
	private static final int READY_TIMEOUT = 200;
	private static final int RELEASE_TIMEOUT = 40;
	/** Ticks between the stills of one shot, once it is ready. */
	private static final int STILL_GAP = 3;
	/** The wait tick a third-person shot moves onto its side camera; its first still comes a tick after. */
	private static final int SIDE_VIEW_AT = 2;

	private static MovesetTuningFile file;
	private static Object stagedWorld;
	private static volatile boolean staged;
	private static boolean review;
	private static int ticks;
	private static volatile BlockPos arena;

	private MovesetTuningClient() {
	}

	/**
	 * A second client watching the review run ({@link OnlookerClientReview}): with one set, any world is a review run, only
	 * the watcher's shots are taken, each third-person shot's side camera is also handed to the watcher, each still is
	 * told to it as it is taken, and the run waits on the watcher before its first shot and after its last.
	 */
	public interface Watcher {
		/** Shot names to take, exactly; the run keeps the tuning order. */
		List<String> shots();

		/** Whether the first shot may begin (client thread, once staged). */
		boolean mayBegin(Minecraft mc, MinecraftServer server);

		/** A shot is about to be posed: nothing of it has been staged yet (server thread). */
		void posing(ServerPlayer caster);

		/** A third-person shot's camera: its eye and look (server thread, as the shot is posed). */
		void camera(ServerPlayer caster, Vec3 eye, float yaw, float pitch);

		/** A still taken now, under {@code name} (client thread). */
		void still(Minecraft mc, MinecraftServer server, String name);

		/** After the last shot, each tick until it answers true; then the client stops. */
		boolean finished(Minecraft mc, MinecraftServer server);
	}

	private static volatile Watcher watcher;
	private static boolean begun;

	/** Sets the run's watcher; call before the world loads. */
	public static void watchedBy(Watcher watching) {
		watcher = watching;
	}

	// ── The arena (offsets from its floor's centre) ──

	/** The wall to cling to: its face toward the arena is z -7. */
	private static final Vec3 CLING_WALL = new Vec3(-10.0, 0, -8.0);
	/** The ledge to zip to: its front face is z 14, its top y 5. */
	private static final Vec3 LEDGE = new Vec3(0.0, 3.0, 14.0);
	private static final Vec3 SPAWN = new Vec3(0.5, 0, 0.5);
	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 TARGET = new Vec3(0.5, 0, 7.5);
	private static final Vec3 TARGET_CHEST = TARGET.add(0, 1.2, 0);
	/** The stage 3 shots' Mnemonic Reliquary, on the floor two blocks ahead of the spawn. */
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);

	// The tool yard (blood moveset, stage 2), built only for its own shots, on the right of the spawn in two rows: each
	// thing at z 5 or z 11 stood before from 2.5 blocks nearer the spawn. Block offsets are the block's corner.
	private static final int YARD_NEAR_ROW = 5;
	private static final int YARD_FAR_ROW = 11;
	private static final int YARD_TREE = 4, YARD_ORE = 7, YARD_FURNACE = 10, YARD_CAMPFIRE = 13, YARD_TANK = 16;
	private static final int YARD_IRON = 4, YARD_PICKAXE = 7, YARD_POND = 10, YARD_CROPS = 13, YARD_COW = 16;

	/** Where to stand before the yard's thing in column {@code x} of a row. */
	private static Vec3 yardStand(int x, int row) {
		return new Vec3(x + 0.5, 0, row - 2.5);
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null && mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
		}
		if (mc.player == null || mc.getSingleplayerServer() == null) {
			stagedWorld = null;
			staged = false;
			ticks = 0;
			resetReview();
			return;
		}
		mc.options.pauseOnLostFocus = false;
		MinecraftServer server = mc.getSingleplayerServer();
		UUID uuid = mc.player.getUUID();
		ticks++;
		// Staged once the world is really there: the loading screen gone and the player's chunk in.
		if (stagedWorld != server && mc.screen == null && mc.level.isLoaded(mc.player.blockPosition())) {
			stagedWorld = server;
			review = watcher != null || server.getWorldData().getLevelName().equals(mc.getUser().getName());
			server.execute(() -> stage(server.getPlayerList().getPlayer(uuid), server));
		}
		if (file == null) file = new MovesetTuningFile(mc.gameDirectory.toPath());
		if (ticks % 20 == 0) {
			MovesetTuningFile.Poll poll = file.poll();
			if (poll.error() != null) {
				mc.player.displayClientMessage(Component.translatable("gui.hemomancy.moveset_tuning.unread", String.valueOf(poll.error()))
						.withStyle(ChatFormatting.RED), false);
			} else if (poll.tuning() != null) {
				// The integrated server shares this static, so one set reaches both sides.
				MovesetTuning.set(poll.tuning());
				if (!review) mc.player.displayClientMessage(Component.translatable("gui.hemomancy.moveset_tuning.read",
						String.valueOf(file.path().getFileName())).withStyle(ChatFormatting.GRAY), false);
			}
			if (staged && !review) server.execute(() -> upkeep(server.getPlayerList().getPlayer(uuid)));
		}
		if (!staged) return;
		if (review) runReview(mc, server, uuid);
		else readout(mc);
	}

	/** The grip, the held slot, the guard, the speed and the cling, in one line above the hotbar. */
	private static void readout(Minecraft mc) {
		var player = mc.player;
		Component grip = Component.translatable(Moveset.grip(player).langKey());
		Component held = MovesetHolds.holding(player) ? Component.translatable(MovesetHolds.held(player).langKey())
				: Component.translatable("gui.hemomancy.moveset_tuning.none");
		Component guard = Component.translatable(GuardService.guarding(player) ? "gui.hemomancy.moveset_tuning.on"
				: "gui.hemomancy.moveset_tuning.off");
		Component cling = Component.translatable(HemoCapabilityAccess.getCling(player).isClinging()
				? "gui.hemomancy.moveset_tuning.on" : "gui.hemomancy.moveset_tuning.off");
		Vec3 motion = player.position().subtract(player.xo, player.yo, player.zo);
		mc.gui.setOverlayMessage(Component.translatable("gui.hemomancy.moveset_tuning.readout", grip, held, guard,
				String.format(Locale.ROOT, "%.2f", motion.horizontalDistance()), String.format(Locale.ROOT, "%.2f", motion.y), cling),
				false);
	}

	// ── Staging, both modes ──

	private static void stage(ServerPlayer player, MinecraftServer server) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		// A review run stands high above the save's terrain, so nothing but the stage is in a still; by hand it is
		// built where the player stands.
		arena = review ? player.blockPosition().atY(Math.max(player.getBlockY(), 180)) : player.blockPosition();
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String command : new String[]{"gamemode survival", "difficulty easy", "time set 6000",
				"gamerule doDaylightCycle false", "weather clear", "gamerule doMobSpawning false", "gamerule keepInventory true"})
			server.getCommands().performPrefixedCommand(source, command);
		clearMobs(level);
		buildArena(level);
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temperament.setTemperAlignment(school, 20.0F);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> learned = new ArrayList<>(List.of(ManipulationInit.blood_projection.get().getName(),
				ManipulationInit.blood_absorption.get().getName()));
		learned.addAll(BASE);
		learned.addAll(EQUIPPED);
		learned.addAll(FORMS);
		learned.addAll(TOOLS);
		for (String id : learned) learn(player, known, id);
		BloodTemperamentEvents.syncTemperament(player, temperament);
		known.setEquippedManipNames(new ArrayList<>(EQUIPPED));
		known.setSelectedManip(BloodManipulation.BLANK);
		known.setSelectedMemoryRef(null);
		known.setStaffGrip(StaffGrip.WEAPON);
		known.setActiveVerb(Verb.PROJECT);
		KnownManipulationEvents.syncPlayerEvent(player);
		// The blood HUD beside the moveset panel.
		HemoCapabilityAccess.getEquipment(player).setStackInSlot(HarbingerEquipmentMenu.CHARM_SLOT_INDEX,
				new ItemStack(ItemInit.charm_of_vascularium.get()));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
		Vec3 spawn = at(SPAWN);
		player.teleportTo(level, spawn.x, spawn.y, spawn.z, 0.0F, 0.0F);
		refill(player);
		if (!review) upkeep(player);
		staged = true;
		Hemomancy.LOGGER.info("MOVESET_TUNING staged at {} review={}", arena, review);
	}

	/** {@code id} known, a family form opened through its baseline, and its school's Temper enough for it. */
	private static void learn(ServerPlayer player, IKnownManipulations known, String id) {
		BloodManipulation registered = ManipulationInit.getByName(id);
		if (registered == null) {
			Hemomancy.LOGGER.warn("MOVESET_TUNING no manipulation {}", id);
			return;
		}
		// The saved copy is a different instance from the registered one: drop it, or a reused world knows it twice.
		known.getKnownManips().keySet().removeIf(had -> had != null && had != registered && id.equals(had.getName()));
		known.getKnownManips().put(registered, new ManipLevel(1, 0));
		// A family form opens once its baseline is known to the form's level.
		ManipulationFamilyRegistry.form(id).ifPresent(form -> known.getKnownManips().merge(
				ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(id)), new ManipLevel(form.requiredLevel(), 0),
				(had, now) -> had.getCurrentLevel() >= now.getCurrentLevel() ? had : now));
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		if (temperament.getAlignmentByTemper(registered.getTend()) < registered.getAlignLevel())
			temperament.setTemperAlignment(registered.getTend(), (float) registered.getAlignLevel() + 1.0F);
	}

	/**
	 * The floor (stone bricks), the air over it, a wall to cling to on each side, and a ledge on a pillar ahead to zip
	 * to, its front face toward the spawn.
	 */
	private static void buildArena(ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(arena.offset(-18, -1, -12), arena.offset(18, 12, 20)))
			level.setBlock(pos, pos.getY() < arena.getY() ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
		BlockPos wall = BlockPos.containing(at(CLING_WALL));
		for (BlockPos pos : BlockPos.betweenClosed(wall.offset(-2, 0, 0), wall.offset(2, 6, 0)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
		// The second wall, across the arena and side on.
		for (BlockPos pos : BlockPos.betweenClosed(arena.offset(12, 0, -6), arena.offset(12, 6, -2)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
		BlockPos ledge = BlockPos.containing(at(LEDGE));
		for (BlockPos pos : BlockPos.betweenClosed(ledge.offset(-2, 0, 0), ledge.offset(2, 1, 3)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(arena.offset(-1, 0, ledge.getZ() - arena.getZ() + 3),
				arena.offset(1, ledge.getY() - arena.getY() - 1, ledge.getZ() - arena.getZ() + 3)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
	}

	/** Blood topped up, the player whole and fed, Temper carried. */
	private static void refill(ServerPlayer player) {
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5000.0D);
		if (volume.getBloodVolume() < 4000.0D) {
			volume.setBloodVolume(5000.0D);
			BloodVolumeEvents.syncVolume(player, volume);
		}
		TemperFixtures.carry(player);
		player.setHealth(player.getMaxHealth());
		player.getFoodData().setFoodLevel(20);
	}

	/** By hand, once a second: blood and health, and any fallen husk or skeleton stood up again. */
	private static void upkeep(ServerPlayer player) {
		if (player == null || arena == null) return;
		refill(player);
		ServerLevel level = player.serverLevel();
		List<Husk> husks = level.getEntitiesOfClass(Husk.class, new AABB(arena).inflate(30.0D), Entity::isAlive);
		long still = husks.stream().filter(Mob::isNoAi).count();
		if (still < 4) {
			husks.stream().filter(Mob::isNoAi).forEach(Entity::discard);
			// Off to the right of the spawn: one ahead at six blocks, three in an arc beyond a single stroke.
			husk(level, new Vec3(6.5, 0, 6.5), true);
			for (int i = 0; i < 3; i++) {
				double angle = Math.toRadians(-30.0D + i * 30.0D);
				husk(level, new Vec3(6.5 + Math.sin(angle) * 9.0D, 0, 0.5 + Math.cos(angle) * 9.0D), true);
			}
		}
		for (long i = husks.size() - still; i < 3; i++) husk(level, new Vec3(-6.0 + i * 6.0, 0, 9.0), false);
		long skeletons = level.getEntitiesOfClass(Skeleton.class, new AABB(arena).inflate(30.0D), Entity::isAlive).size();
		for (long i = skeletons; i < 2; i++) skeleton(level, new Vec3(i == 0 ? -8.5 : 9.5, 0, 12.5), player);
	}

	public static Husk husk(ServerLevel level, Vec3 offset, boolean still) {
		Husk husk = EntityType.HUSK.create(level);
		if (husk == null) return null;
		Vec3 pos = at(offset);
		husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		husk.setNoAi(still);
		husk.setPersistenceRequired();
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(still ? 400.0D : 60.0D);
		husk.setHealth(husk.getMaxHealth());
		if (still) husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		level.addFreshEntity(husk);
		return husk;
	}

	/** A skeleton with a helmet, so the day does not burn it, set on the player. */
	public static Skeleton skeleton(ServerLevel level, Vec3 offset, ServerPlayer target) {
		Skeleton skeleton = EntityType.SKELETON.create(level);
		if (skeleton == null) return null;
		Vec3 pos = at(offset);
		skeleton.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		skeleton.setPersistenceRequired();
		skeleton.reassessWeaponGoal();
		level.addFreshEntity(skeleton);
		skeleton.setTarget(target);
		return skeleton;
	}

	private static void clearMobs(ServerLevel level) {
		if (arena == null) return;
		level.getEntitiesOfClass(Mob.class, new AABB(arena).inflate(30.0D)).forEach(Entity::discard);
		// The yard's drops, so no later still carries them.
		level.getEntitiesOfClass(ItemEntity.class, new AABB(arena).inflate(30.0D)).forEach(Entity::discard);
		level.getEntitiesOfClass(Projectile.class, new AABB(arena).inflate(30.0D)).forEach(Entity::discard);
		level.getEntitiesOfClass(ArmorStand.class, new AABB(arena).inflate(30.0D)).forEach(Entity::discard);
	}

	/** {@code id} of every listed memory known, for a scene's shots: {@link #learn} on each. */
	public static void learnAll(ServerPlayer player, List<String> ids) {
		if (player == null) return;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		for (String id : ids) learn(player, known, id);
		BloodTemperamentEvents.syncTemperament(player, HemoCapabilityAccess.getBloodTemperament(player));
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	/** The creatures a shot's scene set, which the client must see before the shot begins. */
	/**
	 * Frames this shot's side camera across {@code middle} (an arena offset) from {@code side} blocks off the caster's left,
	 * for a shot whose move carries the caster further than the usual frame holds. Called from a scene; reset each shot.
	 */
	public static void frame(Vec3 middle, double side) {
		frameMiddle = middle;
		frameSide = side;
	}

	/**
	 * Frames this shot's side camera from {@code from} (an arena offset) looking at {@code look}, for a shot that wants the
	 * caster seen from the front or from above. Called from a scene; reset each shot.
	 */
	public static void camera(Vec3 from, Vec3 look) {
		cameraFrom = from;
		cameraLook = look;
	}

	/**
	 * This shot is taken with a Living weapon form out ({@code conjureId}, such as {@code "conjure_torch"}) instead of the
	 * Staff: the pose knows the form's memory, carries it, and reshapes the Staff into it as the form's selection would.
	 * Called from a scene; reset each shot.
	 */
	public static void form(String conjureId) {
		formOut = conjureId;
	}

	/**
	 * This shot is posed with {@code id} the one selected memory, as a pick on the radial leaves it (2026-11-27: R casts
	 * it; it never sets the Staff's moveset). Unset, nothing is selected.
	 */
	public static void select(String id) {
		selectOut = id;
	}

	/**
	 * A shot's own controls beyond its {@link Input}, run on the client each tick from the tick its controls went down
	 * (1 the first), through the wait and the stills. Called from a scene; reset each shot.
	 */
	@FunctionalInterface
	public interface Script {
		void tick(Minecraft mc, int tick);
	}

	public static void script(Script running) {
		script = running;
	}

	/**
	 * This shot is posed without the Staff: an empty main hand, or with {@code verb} that verb's cell hand. Called from a
	 * scene; reset each shot.
	 */
	public static void bareHand(Verb verb) {
		bareHand = true;
		bareVerb = verb;
	}

	/** The wait tick a third-person shot moves onto its side camera, for a shot that must aim from its own eye longer. */
	public static void sideViewAt(int tick) {
		sideViewAt = tick;
	}

	/** Presses the flick key (G as bound) once, as a finger would. */
	public static void pressFlick() {
		KeyMapping.click(com.vincenthuto.hemomancy.client.registry.KeyMappings.movesetFlick.getKey());
	}

	/** Clicks attack once at the crosshair, the miss time cleared first. */
	public static void clickAttack(Minecraft mc) {
		clearMissTime(mc);
		KeyMapping.click(mc.options.keyAttack.getKey());
	}

	/** Presses use and keeps it down ({@code down}), or lets it go. */
	public static void use(Minecraft mc, boolean down) {
		if (down) KeyMapping.click(mc.options.keyUse.getKey());
		KeyMapping.set(mc.options.keyUse.getKey(), down);
	}

	/** Runs {@code task} with this client's player on the integrated server's thread. */
	public static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> task) {
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null || mc.player == null) return;
		UUID uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player != null) task.accept(player);
		});
	}

	public static void sceneMobs(int... ids) {
		sceneMobs = ids == null ? new int[0] : ids.clone();
	}

	/** A point given as an offset from the arena floor's centre. */
	public static Vec3 at(Vec3 offset) {
		return new Vec3(arena.getX() + offset.x, arena.getY() + offset.y, arena.getZ() + offset.z);
	}

	// ── The review run ──

	/** What a shot does with the controls once it is posed. */
	/** {@code GUARD_STRUCK} is a sneaking hold that the scene's archer looses straight at, past the parry window. */
	/** {@code RUN_MOVE_HOLD} walks forward with the movement key held, which is also vanilla's sprint by default. */
	/** {@code SNEAK} only sneaks, nothing pressed: the idle preview's plain marks. */
	/** {@code RADIAL} opens the memory radial and keeps it open, as a held menu key would; with a target it hovers that slice. */
	/** {@code RELIQUARY} opens the scene's Mnemonic Reliquary and rests the cursor on the shot's target. */
	/** {@code RELIQUARY_HOLD} also presses on the target and keeps the button down, which opens a family's fan. */
	/**
	 * {@code RADIAL_PICK} opens the radial, rests the cursor on the target's slice and clicks it, as a player picks a
	 * memory; the radial then closes, and the log compares the moveset's slots before and after the pick.
	 */
	public enum Input { NONE, TAP, HOLD_USE, SNEAK_HOLD_USE, GUARD_STRUCK, HOLD_ATTACK, MOVE_TAP, MOVE_HOLD, RUN_MOVE_HOLD, SNEAK, RADIAL,
		RELIQUARY, RELIQUARY_HOLD, RADIAL_PICK }

	private enum Phase { POSE, ACT, WAIT, STILLS, RELEASE, DONE }

	/**
	 * One staged still. {@code family} sets the Staff's moveset as the Cradle would (null for plain blood); the player stands at {@code stand}
	 * looking at {@code aim} (offsets from the arena); {@code ready} is what the client must see before the first of
	 * {@code stills} frames, {@code delay} ticks after it first holds and {@link #STILL_GAP} apart; {@code scene} sets the
	 * stage's mobs on the server. {@code target} is where a screen shot rests the cursor (null for none).
	 */
	public record Shot(String name, String family, StaffGrip grip, boolean thirdPerson, Vec3 stand, Vec3 aim, Input input,
			Predicate<Minecraft> ready, int delay, int stills, BiConsumer<ServerLevel, ServerPlayer> scene, Target target) {
		public Shot(String name, String family, StaffGrip grip, boolean thirdPerson, Vec3 stand, Vec3 aim, Input input,
				Predicate<Minecraft> ready, int delay, int stills, BiConsumer<ServerLevel, ServerPlayer> scene) {
			this(name, family, grip, thirdPerson, stand, aim, input, ready, delay, stills, scene, null);
		}
	}

	/**
	 * Where a screen shot rests the cursor: a Reliquary icon in the screen's list named {@code list} showing {@code id};
	 * or a Reliquary moveset socket for {@code temper}'s {@code slot}, else the first known icon of {@code fallback}; or
	 * the radial's slice for {@code id} ({@code list} "slice").
	 */
	public record Target(String list, String id, EnumBloodTemper temper, MovesetSlot slot, EnumBloodTemper fallback) {
		public static Target known(String id) {
			return new Target("knownIcons", id, null, null, null);
		}

		public static Target equipped(String id) {
			return new Target("equippedIcons", id, null, null, null);
		}

		public static Target socket(EnumBloodTemper temper, MovesetSlot slot, EnumBloodTemper fallback) {
			return new Target(null, null, temper, slot, fallback);
		}

		public static Target slice(String id) {
			return new Target("slice", id, null, null, null);
		}

		/** The radial's inner-ring slice for {@code id} (a verb, or the Living Staff's {@code conjure_staff}). */
		public static Target inner(String id) {
			return new Target("inner", id, null, null, null);
		}

		/** The cursor in the screen's top left corner, over nothing, so the still shows the screen with no tooltip. */
		public static Target away() {
			return new Target("away", null, null, null, null);
		}
	}

	private static final List<Shot> ALL = List.of(
			// The panel and the grips, standing still.
			new Shot("hud-weapon-plain", null, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE, mc -> true, 2, 1,
					MovesetTuningClient::targetScene),
			new Shot("hud-weapon-family", GRASP, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE, mc -> true, 2, 1,
					MovesetTuningClient::targetScene),
			new Shot("hud-open", GRASP, StaffGrip.OPEN, false, SPAWN, TARGET_CHEST, Input.NONE, mc -> true, 10, 1,
					MovesetTuningClient::targetScene),
			new Shot("hud-selected-cooldown", null, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE,
					MovesetTuningClient::selectedCooling, 2, 1, MovesetTuningClient::cooldownScene),
			new Shot("grip-weapon-third-person", null, StaffGrip.WEAPON, true, SPAWN, TARGET_CHEST, Input.NONE, mc -> true, 2, 1,
					MovesetTuningClient::targetScene),
			new Shot("grip-open-third-person", null, StaffGrip.OPEN, true, SPAWN, TARGET_CHEST, Input.NONE, mc -> true, 10, 1,
					MovesetTuningClient::targetScene),
			// Light: plain blood's whip tap.
			new Shot("light-whip", null, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.TAP, MovesetTuningClient::tapped, 1, 3,
					MovesetTuningClient::targetScene),
			new Shot("light-whip-third-person", null, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.TAP,
					MovesetTuningClient::tapped, 1, 3, MovesetTuningClient::targetScene),
			// Heavy: plain blood's charged whip, then a family's own heavy.
			new Shot("heavy-whip", null, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.HOLD_USE,
					MovesetTuningClient::lashCharged, 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-whip-third-person", null, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.HOLD_USE,
					MovesetTuningClient::lashCharged, 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-ice-hand", GRASP, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.HOLD_USE,
					mc -> holding(mc, MovesetSlot.HEAVY, 24), 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-ice-hand-third-person", GRASP, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.HOLD_USE,
					mc -> holding(mc, MovesetSlot.HEAVY, 24), 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-blood-shot-charge", SHOT_FAMILY, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.HOLD_USE,
					mc -> holding(mc, MovesetSlot.HEAVY, 42), 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-blood-shot-charge-third-person", SHOT_FAMILY, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST,
					Input.HOLD_USE, mc -> holding(mc, MovesetSlot.HEAVY, 42), 0, 2, MovesetTuningClient::targetScene),
			new Shot("heavy-ferric-run-third-person", FERRIC_FAMILY, StaffGrip.WEAPON, true, NEAR, TARGET.add(0, 0, -1.0),
					Input.HOLD_USE, mc -> holding(mc, MovesetSlot.HEAVY, 24), 0, 2, MovesetTuningClient::targetScene),
			// Guard: the plain block raised, and struck by an arrow; the iron wall as a family's guard.
			new Shot("guard-raised", null, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
					mc -> guardUp(mc, 8), 0, 1, MovesetTuningClient::emptyScene),
			new Shot("guard-raised-third-person", null, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
					mc -> guardUp(mc, 8), 0, 2, MovesetTuningClient::emptyScene),
			new Shot("guard-struck-third-person", null, StaffGrip.WEAPON, true, NEAR, new Vec3(0.5, 1.5, 13.5),
					Input.GUARD_STRUCK, mc -> guardUp(mc, 1) && mc.player.hurtTime > 0, 0, 3, MovesetTuningClient::archerScene),
			// The movement key: a rush, a cling at the wall, a tendon to the ledge.
			new Shot("move-rush-third-person", null, StaffGrip.WEAPON, true, SPAWN, new Vec3(0.5, 1.6, 12.0), Input.MOVE_TAP,
					mc -> mc.player.getDeltaMovement().horizontalDistance() > 0.4D, 0, 3, MovesetTuningClient::emptyScene),
			new Shot("move-cling-third-person", null, StaffGrip.WEAPON, true, CLING_WALL.add(0.5, 0, 1.31),
					CLING_WALL.add(0.5, 1.6, 0.5), Input.MOVE_HOLD, mc -> HemoCapabilityAccess.getCling(mc.player).isClinging(), 4, 2,
					MovesetTuningClient::emptyScene),
			new Shot("move-tendon-third-person", null, StaffGrip.WEAPON, true, NEAR, LEDGE.add(0.5, 0.9, -0.05), Input.MOVE_HOLD,
					MovesetTuningClient::hauled, 0, 3, MovesetTuningClient::emptyScene),
			// The movement key shares Left Control with sprint: running forward with it held and the crosshair on the floor
			// ahead, as a sprinting player would. The log's strand and cling say what the latch did.
			new Shot("move-sprint-floor", null, StaffGrip.WEAPON, false, SPAWN, new Vec3(-5.5, -0.5, 0.5), Input.RUN_MOVE_HOLD,
					mc -> waited(12), 0, 3, MovesetTuningClient::emptyScene),
			new Shot("move-sprint-floor-third-person", null, StaffGrip.WEAPON, true, SPAWN, new Vec3(-5.5, -0.5, 0.5),
					Input.RUN_MOVE_HOLD, mc -> waited(12), 0, 3, MovesetTuningClient::emptyScene),
			// The open grip: the two verbs on two buttons.
			new Shot("open-projection", null, StaffGrip.OPEN, false, NEAR, new Vec3(0.5, -0.5, 6.5), Input.HOLD_USE,
					mc -> channelling(mc, Verb.PROJECT, 12), 0, 2, MovesetTuningClient::emptyScene),
			new Shot("open-projection-third-person", null, StaffGrip.OPEN, true, NEAR, new Vec3(0.5, -0.5, 6.5), Input.HOLD_USE,
					mc -> channelling(mc, Verb.PROJECT, 12), 0, 2, MovesetTuningClient::emptyScene),
			new Shot("open-absorption", null, StaffGrip.OPEN, false, NEAR, TARGET_CHEST, Input.HOLD_ATTACK,
					mc -> channelling(mc, Verb.ABSORB, 12), 0, 2, MovesetTuningClient::targetScene),
			new Shot("open-absorption-third-person", null, StaffGrip.OPEN, true, NEAR, TARGET_CHEST, Input.HOLD_ATTACK,
					mc -> channelling(mc, Verb.ABSORB, 12), 0, 2, MovesetTuningClient::targetScene),
			// The tool yard (stage 2): the open grip with nothing selected, the idle preview by the crosshair on each thing.
			// Each waits until the preview reads what the spec's table says answers (Projection, then Absorption); a shot
			// that never reads it is taken at the timeout and the log names what it read instead.
			yardShot("yard-tree", yardStand(YARD_TREE, YARD_NEAR_ROW), new Vec3(YARD_TREE + 0.5, 1.5, YARD_NEAR_ROW),
					"lignum_mortis", "none", false),
			yardShot("yard-ore", yardStand(YARD_ORE, YARD_NEAR_ROW), new Vec3(YARD_ORE + 0.5, 1.5, YARD_NEAR_ROW),
					"lode_draw", "none", false),
			yardShot("yard-furnace", yardStand(YARD_FURNACE, YARD_NEAR_ROW), new Vec3(YARD_FURNACE + 0.5, 0.5, YARD_NEAR_ROW),
					"furnace_veins", "none", false),
			yardShot("yard-campfire", yardStand(YARD_CAMPFIRE, YARD_NEAR_ROW),
					new Vec3(YARD_CAMPFIRE + 0.5, 0.3, YARD_NEAR_ROW + 0.5), "crimson_flame_conjuration", "none", false),
			// Synaptic Jolt would claim the brazier, but a block that receives blood always gets the plain pour.
			yardShot("yard-tank", yardStand(YARD_TANK, YARD_NEAR_ROW), new Vec3(YARD_TANK + 0.5, 0.5, YARD_NEAR_ROW + 0.5),
					"plain", "plain", false),
			yardShot("yard-drop-iron", yardStand(YARD_IRON, YARD_FAR_ROW), new Vec3(YARD_IRON + 0.5, 0.15, YARD_FAR_ROW + 0.5),
					"pyretic_forge", "sanguine_magnetism", false),
			// A damaged iron tool is mended, not melted: Mending answers ahead of Pyretic Forge.
			yardShot("yard-drop-pickaxe", yardStand(YARD_PICKAXE, YARD_FAR_ROW),
					new Vec3(YARD_PICKAXE + 0.5, 0.15, YARD_FAR_ROW + 0.5), "sanguine_mending", "sanguine_magnetism", false),
			// The freeze answers water ahead of the conductor.
			yardShot("yard-pond", yardStand(YARD_POND, YARD_FAR_ROW), new Vec3(YARD_POND + 0.5, -0.15, YARD_FAR_ROW + 0.5),
					"glacial_grasp", "none", false),
			yardShot("yard-crops", yardStand(YARD_CROPS, YARD_FAR_ROW), new Vec3(YARD_CROPS + 0.5, 0.25, YARD_FAR_ROW + 0.5),
					"vital_effusion", "none", false),
			yardShot("yard-cow", yardStand(YARD_COW, YARD_FAR_ROW), new Vec3(YARD_COW + 0.5, 0.9, YARD_FAR_ROW + 0.5),
					"tendon_line", "plain", true),
			// Sneaking pours plainly: the cow is dosed and drawn, the log stands down to the plain pour (nothing marked).
			new Shot("yard-sneak-cow", null, StaffGrip.OPEN, false, yardStand(YARD_COW, YARD_FAR_ROW),
					new Vec3(YARD_COW + 0.5, 0.9, YARD_FAR_ROW + 0.5), Input.SNEAK, mc -> previewReads(mc, "plain", "plain"), 2, 1,
					MovesetTuningClient::yardCowScene),
			new Shot("yard-sneak-tree", null, StaffGrip.OPEN, false, yardStand(YARD_TREE, YARD_NEAR_ROW),
					new Vec3(YARD_TREE + 0.5, 1.5, YARD_NEAR_ROW), Input.SNEAK, mc -> previewReads(mc, "none", "none"), 2, 1,
					MovesetTuningClient::yardScene),
			// Mid-hold: the preview gives way, and the channel's readout names the memory that answered unasked.
			new Shot("yard-hold-tree", null, StaffGrip.OPEN, false, yardStand(YARD_TREE, YARD_NEAR_ROW),
					new Vec3(YARD_TREE + 0.5, 1.5, YARD_NEAR_ROW), Input.HOLD_USE,
					mc -> channelling(mc, Verb.PROJECT, 12) && answering(mc, Verb.PROJECT, "lignum_mortis"), 0, 2,
					MovesetTuningClient::yardScene),
			// The same from beside the caster, as another player would see the memory answer unasked.
			new Shot("yard-hold-tree-third-person", null, StaffGrip.OPEN, true, yardStand(YARD_TREE, YARD_NEAR_ROW),
					new Vec3(YARD_TREE + 0.5, 1.5, YARD_NEAR_ROW), Input.HOLD_USE,
					mc -> channelling(mc, Verb.PROJECT, 12) && answering(mc, Verb.PROJECT, "lignum_mortis"), 0, 2,
					MovesetTuningClient::yardScene),
			// The radial in the open grip: what the Reliquary equipped, none selected.
			new Shot("radial-open-grip", null, StaffGrip.OPEN, false, SPAWN, TARGET_CHEST, Input.RADIAL,
					mc -> mc.screen instanceof RadialChooseManipScreen && waited(20), 0, 1, MovesetTuningClient::emptyScene),
			// Stage 3: a family of each of three Tempers, the panel reading its Temper's school move where the family has
			// none of its own (Flammeus's light, Congeatio's guard; the Ferric family's guard is its own form's).
			new Shot("hud-school-flammeus", FLAME, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE,
					mc -> schoolAnswers(mc, EnumBloodTemper.FLAMMEUS, MovesetSlot.LIGHT), 2, 1, MovesetTuningClient::schoolScene),
			new Shot("hud-school-congeatio", GRASP, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE,
					mc -> schoolAnswers(mc, EnumBloodTemper.CONGEATIO, MovesetSlot.GUARD), 2, 1, MovesetTuningClient::schoolScene),
			new Shot("hud-school-ferric", FERRIC_FAMILY, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE,
					mc -> schoolAnswers(mc, EnumBloodTemper.FERRIC, MovesetSlot.GUARD), 2, 1, MovesetTuningClient::schoolScene),
			// A family equipped on the radial for its R cast, its slice hovered.
			new Shot("radial-weapon-family", null, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.RADIAL,
					mc -> pointedFor(3) && radialHovering(mc), 0, 1, MovesetTuningClient::schoolScene, Target.slice(FERRIC_FAMILY)),
			// The correction in play (2026-11-27): the Staff's moveset set at the Cradle (Congeatio, Glacial Grasp its heavy) and
			// Hemorrhage selected for R; the radial open with Hemorrhage marked and a Ferric heavy family hovered; then that
			// family picked on the radial with a click. The pick selects it for R and the panel's four slots stay as they were
			// (the log compares them before and after).
			new Shot("select-hud-before", GRASP, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.NONE, mc -> waited(10), 2, 1,
					MovesetTuningClient::selectScene),
			new Shot("select-radial-open", GRASP, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.RADIAL,
					mc -> pointedFor(3) && radialHovering(mc), 0, 1, MovesetTuningClient::selectScene, Target.slice(FERRIC_FAMILY)),
			new Shot("select-radial-picked", GRASP, StaffGrip.WEAPON, false, SPAWN, TARGET_CHEST, Input.RADIAL_PICK,
					mc -> pickedOn(mc, FERRIC_FAMILY) && waited(30), 2, 1, MovesetTuningClient::selectScene, Target.slice(FERRIC_FAMILY)),
			// The Reliquary: one still per wall, the cursor on a drawer memory; a family's tooltip; a carried family's socket.
			new Shot("reliquary-left-wall", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
					mc -> pointedFor(3), 0, 1, MovesetTuningClient::reliquaryScene,
					Target.socket(EnumBloodTemper.FLAMMEUS, MovesetSlot.LIGHT, EnumBloodTemper.FLAMMEUS)),
			new Shot("reliquary-right-wall", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
					mc -> pointedFor(3), 0, 1, MovesetTuningClient::reliquaryScene,
					Target.socket(EnumBloodTemper.TENEBRIS, MovesetSlot.LIGHT, EnumBloodTemper.MORTEM)),
			new Shot("reliquary-family-tooltip", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
					Input.RELIQUARY, mc -> pointedFor(3), 0, 1, MovesetTuningClient::reliquaryScene, Target.known(FERRIC_FAMILY)),
			new Shot("reliquary-carried-socket", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
					Input.RELIQUARY, mc -> pointedFor(3), 0, 1, MovesetTuningClient::reliquaryScene, Target.equipped(GRASP)));

	/** A first-person yard still in the open grip, ready once the preview reads {@code projection} and {@code absorption}. */
	private static Shot yardShot(String name, Vec3 stand, Vec3 aim, String projection, String absorption, boolean cow) {
		return new Shot(name, null, StaffGrip.OPEN, false, stand, aim, Input.NONE, mc -> previewReads(mc, projection, absorption),
				2, 1, cow ? MovesetTuningClient::yardCowScene : MovesetTuningClient::yardScene);
	}

	private static List<Shot> shots;
	private static int shot;
	private static int captured;
	private static Phase phase = Phase.POSE;
	private static int phaseTicks;
	private static int readyTicks;
	private static int stillsTaken;
	private static boolean posed;
	private static double startDistance;
	/** Written on the server thread when a shot is posed, read on the client. */
	private static volatile Vec3 posedAt;
	private static volatile int cameraId = -1;
	/** A scene's own framing for its side camera ({@link #frame}): the point it looks across at, and how far off it stands. */
	private static volatile Vec3 frameMiddle;
	private static volatile double frameSide = 5.0D;
	/** A scene's own camera place and look for its side camera ({@link #camera}), or null for the side framing. */
	private static volatile Vec3 cameraFrom, cameraLook;
	/** The weapon form a scene asked this shot to be taken with ({@link #form}), or null for the Staff. */
	private static volatile String formOut;
	/** A scene's own controls ({@link #script}), its bare hand ({@link #bareHand}) and its side camera's tick ({@link #sideViewAt}). */
	private static volatile Script script;
	private static int scriptTicks;
	private static volatile boolean bareHand;
	private static volatile Verb bareVerb;
	private static volatile int sideViewAt = SIDE_VIEW_AT;
	/** The memory a scene asked to be selected ({@link #select}), or null; and what the pose left selected and set as the moveset's Temper. */
	private static volatile String selectOut;
	private static volatile String posedSelection = "";
	private static volatile EnumBloodTemper posedTemper;
	/** A radial pick's click went out, and the moveset's slots and the selection as the client read them just before it. */
	private static boolean picked;
	private static String pickedSlots = "", pickedSelection = "";
	private static volatile int[] sceneMobs = new int[0];
	/** Whether a screen shot has rested the cursor on its target, where, the phase tick it did, and what it found there. */
	private static boolean pointed;
	private static double pointX, pointY;
	private static int pointedAt;
	private static String pointedOn = "nothing";

	private static List<Shot> shots() {
		if (shots == null) {
			String only = System.getProperty(ONLY, "").trim();
			List<String> prefixes = only.isEmpty() ? List.of() : List.of(only.split(","));
			Watcher watching = watcher;
			if (watching != null) {
				List<String> names = watching.shots();
				shots = MovesetTuningScene.select(ALL, MovesetTuningScenes.ALL, names).stream()
						.filter(kept -> names.contains(kept.name())).toList();
				for (String name : names)
					if (shots.stream().noneMatch(kept -> kept.name().equals(name))) Hemomancy.LOGGER.warn("MOVESET_REVIEW no shot {}", name);
			} else {
				shots = MovesetTuningScene.select(ALL, MovesetTuningScenes.ALL, prefixes);
			}
		}
		return shots;
	}

	private static void resetReview() {
		shot = 0;
		captured = 0;
		phase = Phase.POSE;
		phaseTicks = 0;
		posed = false;
		begun = false;
	}

	private static void runReview(Minecraft mc, MinecraftServer server, UUID uuid) {
		Watcher watching = watcher;
		if (phase == Phase.DONE) {
			if (watching != null && watching.finished(mc, server)) {
				watcher = null;
				mc.stop();
			}
			return;
		}
		if (!begun) {
			if (watching != null && !watching.mayBegin(mc, server)) return;
			begun = true;
		}
		if (watching != null) sendPositionFromSideCamera(mc);
		if (shot >= shots().size()) {
			phase = Phase.DONE;
			Hemomancy.LOGGER.info("MOVESET_REVIEW captured {}", captured);
			if (watching == null) mc.stop();
			return;
		}
		Shot current = shots().get(shot);
		phaseTicks++;
		switch (phase) {
			case POSE -> {
				if (!posed) {
					posed = true;
					posedAt = null;
					pointed = false;
					pointedOn = "nothing";
					mc.options.setCameraType(CameraType.FIRST_PERSON);
					mc.options.hideGui = false;
					// Nothing in a still but the stage: no tutorial hint, advancement toast or chat line.
					mc.getTutorial().setStep(TutorialSteps.NONE);
					mc.getToasts().clear();
					mc.gui.getChat().clearMessages(false);
					// The last shot's action-bar line (a sickle's mode, a dry Sculpting) would still be fading in this one.
					mc.gui.setOverlayMessage(Component.empty(), false);
					server.execute(() -> pose(server.getPlayerList().getPlayer(uuid), current));
				}
				String waiting = posedWaitingOn(mc, current);
				if (waiting == null || phaseTicks > POSE_TIMEOUT) {
					if (waiting != null) Hemomancy.LOGGER.warn("MOVESET_REVIEW {} posed without {}", current.name(), waiting);
					next(Phase.ACT);
				}
			}
			case ACT -> {
				if (act(mc, current)) {
					startDistance = mc.player.getEyePosition().distanceTo(at(current.aim()));
					readyTicks = 0;
					scriptTicks = 0;
					next(Phase.WAIT);
				}
			}
			case WAIT -> {
				hold(mc, current);
				// The side camera only once the controls have been read from the player's own view: the crosshair
				// is picked from the camera entity, and a tap or a click aimed from the stand would find the floor.
				if (current.thirdPerson() && phaseTicks == sideViewAt) sideView(mc);
				if (current.ready().test(mc)) readyTicks++;
				else readyTicks = 0;
				boolean timedOut = phaseTicks > READY_TIMEOUT;
				if (timedOut) Hemomancy.LOGGER.warn("MOVESET_REVIEW {} never ready; taking the still as it stands (preview {})",
						current.name(), previewLine(mc));
				boolean viewed = !current.thirdPerson() || phaseTicks > sideViewAt;
				if ((readyTicks > current.delay() && viewed) || timedOut) {
					stillsTaken = 0;
					next(Phase.STILLS);
					still(mc, current);
				}
			}
			case STILLS -> {
				hold(mc, current);
				if (stillsTaken >= current.stills()) next(Phase.RELEASE);
				else if (phaseTicks % STILL_GAP == 0) still(mc, current);
			}
			case RELEASE -> {
				boolean clinging = HemoCapabilityAccess.getCling(mc.player).isClinging();
				if (phaseTicks == 1) {
					if (mc.screen instanceof RadialChooseManipScreen) mc.setScreen(null);
					if (mc.screen instanceof MnemonicReliquaryScreen) mc.player.closeContainer();
					// The Cradle's seated still lays its screen aside with the menu still open: close the menu itself.
					if (mc.player.containerMenu instanceof StaffCradleMenu) mc.player.closeContainer();
					if (mc.player.containerMenu instanceof HarbingerEquipmentMenu) mc.player.closeContainer();
					releaseKeys(mc);
					mc.setCameraEntity(mc.player);
					mc.gameRenderer.setRenderHand(true);
					// Jump pushes off a cling.
					if (clinging) KeyMapping.click(mc.options.keyJump.getKey());
				}
				if (phaseTicks == 2) KeyMapping.set(mc.options.keyJump.getKey(), false);
				if ((!mc.player.isUsingItem() && !clinging) || phaseTicks > RELEASE_TIMEOUT) {
					shot++;
					posed = false;
					next(Phase.POSE);
				}
			}
			default -> {
			}
		}
	}

	/** Onto the shot's side camera, detached, so the caster is drawn as onlookers see them: with a first-person camera
	 * type the renderers would place the hand, the guard and the streams at the caster's eye. */
	private static void sideView(Minecraft mc) {
		if (cameraId < 0 || mc.level.getEntity(cameraId) == null) return;
		mc.setCameraEntity(mc.level.getEntity(cameraId));
		mc.gameRenderer.setRenderHand(false);
		mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
	}

	/**
	 * A client whose camera is another entity sends its player's position to nobody (vanilla's {@code sendPosition} asks
	 * for the controlled camera), so with the side camera on, the server, and every onlooker, would keep the caster where
	 * the shot began while this client moves them. A watched run sends it each tick as an uncontrolled camera would not.
	 */
	private static void sendPositionFromSideCamera(Minecraft mc) {
		Entity camera = mc.cameraEntity;
		if (camera == null || camera == mc.player) return;
		try {
			Method send = net.minecraft.client.player.LocalPlayer.class.getDeclaredMethod("sendPosition");
			send.setAccessible(true);
			mc.cameraEntity = mc.player;
			send.invoke(mc.player);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not send the position: {}", problem.toString());
		} finally {
			mc.cameraEntity = camera;
		}
	}

	private static void next(Phase to) {
		phase = to;
		phaseTicks = 0;
	}

	/** What the client still waits on before a posed shot may begin, or null when it is all there. */
	private static String posedWaitingOn(Minecraft mc, Shot shot) {
		Vec3 at = posedAt;
		if (at == null) return "the server's pose";
		if (mc.player.position().distanceTo(at) > 0.3D) return "the player at the stand";
		String form = formOut;
		if (bareHand) {
			ItemStack held = mc.player.getMainHandItem();
			Verb verb = bareVerb;
			if (verb == null ? !held.isEmpty() : !held.is(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper.itemFor(verb)))
				return "the bare hand";
		} else if (form != null) {
			if (!Moveset.formOut(mc.player) || !form.equals(LivingStaffWeaponFormHelper.currentFormName(mc.player.getMainHandItem())))
				return "the weapon form in hand";
		} else {
			if (!Moveset.focused(mc.player)) return "the Staff in hand";
			if (Moveset.grip(mc.player) != shot.grip()) return "the grip";
		}
		// The shot's family is the Staff's moveset (the Cradle's), never the selection: what the pose selected is its own.
		String selected = SculptingDispatcher.selectedManipulation(mc.player).map(BloodManipulation::getName).orElse("");
		String expected = posedSelection;
		if (!selected.equals(expected)) return "the selection";
		if (expected.isEmpty() && SculptingDispatcher.selectedTool(mc.player).isPresent()) return "the selection cleared";
		if (CradleMoveset.temper(mc.player).orElse(null) != posedTemper) return "the moveset";
		if (mc.player.isUsingItem()) return "the last hold let go";
		for (int id : sceneMobs) if (mc.level.getEntity(id) == null) return "the scene's mobs";
		if (shot.thirdPerson() && (cameraId < 0 || mc.level.getEntity(cameraId) == null)) return "the side camera";
		return null;
	}

	/** Presses the shot's controls; true once they are all down. A sneaking hold waits for the sneak to be seen first. */
	private static boolean act(Minecraft mc, Shot shot) {
		switch (shot.input()) {
			case NONE -> {
				return true;
			}
			case TAP -> {
				// A background window keeps vanilla's miss time high, which swallows the click before the tap sees it.
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				return true;
			}
			case HOLD_USE -> {
				KeyMapping.click(mc.options.keyUse.getKey());
				KeyMapping.set(mc.options.keyUse.getKey(), true);
				return true;
			}
			case SNEAK_HOLD_USE, GUARD_STRUCK -> {
				KeyMapping.set(mc.options.keyShift.getKey(), true);
				// Two ticks of sneak seen on the client, so the server has it before the press.
				if (!mc.player.isShiftKeyDown() || phaseTicks < 3) return false;
				KeyMapping.click(mc.options.keyUse.getKey());
				KeyMapping.set(mc.options.keyUse.getKey(), true);
				return true;
			}
			case RADIAL, RADIAL_PICK -> {
				picked = false;
				mc.setScreen(heldRadial(mc));
				return true;
			}
			case RELIQUARY, RELIQUARY_HOLD -> {
				MinecraftServer server = mc.getSingleplayerServer();
				UUID uuid = mc.player.getUUID();
				if (server != null) server.execute(() -> openReliquary(server.getPlayerList().getPlayer(uuid)));
				return true;
			}
			case SNEAK -> {
				KeyMapping.set(mc.options.keyShift.getKey(), true);
				// The sneak seen on the client for two ticks, as the preview reads it.
				return mc.player.isShiftKeyDown() && phaseTicks >= 3;
			}
			case HOLD_ATTACK -> {
				grabMouse(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				KeyMapping.set(mc.options.keyAttack.getKey(), true);
				return true;
			}
			case MOVE_TAP, MOVE_HOLD, RUN_MOVE_HOLD -> {
				if (shot.input() == Input.RUN_MOVE_HOLD) KeyMapping.set(mc.options.keyUp.getKey(), true);
				Optional<KeyMapping> move = moveKey(mc);
				if (move.isEmpty()) {
					Hemomancy.LOGGER.warn("MOVESET_REVIEW no key named {} is registered", MOVE_KEY);
					return true;
				}
				KeyMapping.click(move.get().getKey());
				KeyMapping.set(move.get().getKey(), true);
				return true;
			}
		}
		return true;
	}

	/** Keeps a shot's held controls down; a tap's click and a rush's press come up the tick after. */
	private static void hold(Minecraft mc, Shot shot) {
		// A memory or form learned for the shot grants its advancement mid-shot; its toast and chat line would cover the still.
		mc.getToasts().clear();
		mc.gui.getChat().clearMessages(false);
		// The side camera's stand stays unseen: a move that lights or reveals the bodies round it (Lux's Wake) would
		// otherwise strip its Invisibility and stand it in the still.
		if (cameraId >= 0 && mc.level.getEntity(cameraId) instanceof ArmorStand stand) stand.setInvisible(true);
		if (shot.target() != null) point(mc, shot);
		if (shot.input() == Input.RADIAL_PICK) pick(mc);
		Script running = script;
		if (running != null && (phase == Phase.WAIT || phase == Phase.STILLS)) running.tick(mc, ++scriptTicks);
		switch (shot.input()) {
			case TAP -> KeyMapping.set(mc.options.keyAttack.getKey(), false);
			case MOVE_TAP -> moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
			case RUN_MOVE_HOLD -> KeyMapping.set(mc.options.keyUp.getKey(), true);
			case HOLD_ATTACK -> grabMouse(mc);
			// A skeleton's own aim misses often at ten blocks; this arrow is loosed true, after the raise's parry window,
			// and again every second and a half until one lands.
			case GUARD_STRUCK -> {
				if (phase == Phase.WAIT && phaseTicks % 30 == 14) {
					MinecraftServer server = mc.getSingleplayerServer();
					UUID uuid = mc.player.getUUID();
					if (server != null) server.execute(() -> loose(server.getPlayerList().getPlayer(uuid)));
				}
			}
			default -> {
			}
		}
	}

	/**
	 * Once the cursor has rested on the target's slice and the menu has hovered it, clicks there as a player would (the
	 * slice's own pick sends the selection and closes the menu), then lays the radial aside, its menu key let go.
	 */
	private static void pick(Minecraft mc) {
		if (picked || !pointedFor(4) || !radialHovering(mc) || !(mc.screen instanceof RadialChooseManipScreen radial)) return;
		picked = true;
		pickedSlots = slotsLine(mc.player);
		pickedSelection = SculptingDispatcher.selectedManipulation(mc.player).map(BloodManipulation::getName).orElse("none");
		radial.mouseReleased(pointX, pointY, 0);
		mc.setScreen(null);
	}

	/** Whether a radial pick has gone out, the radial is closed and the client reads {@code id} as the selection. */
	public static boolean pickedOn(Minecraft mc, String id) {
		return picked && mc.screen == null
				&& SculptingDispatcher.selectedManipulation(mc.player).map(BloodManipulation::getName).filter(id::equals).isPresent();
	}

	/** The moveset's Temper and its four slots' answers, as the panel reads them. */
	private static String slotsLine(net.minecraft.world.entity.player.Player player) {
		return "temper=" + Moveset.activeTemper(player).map(Enum::name).orElse("-") + " light=" + answerName(player, MovesetSlot.LIGHT)
				+ " heavy=" + answerName(player, MovesetSlot.HEAVY) + " guard=" + answerName(player, MovesetSlot.GUARD)
				+ " move=" + answerName(player, MovesetSlot.MOVE);
	}

	private static void releaseKeys(Minecraft mc) {
		KeyMapping.set(mc.options.keyUse.getKey(), false);
		KeyMapping.set(mc.options.keyAttack.getKey(), false);
		KeyMapping.set(mc.options.keyShift.getKey(), false);
		KeyMapping.set(mc.options.keyUp.getKey(), false);
		moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
	}

	/**
	 * The memory radial, kept open: the screen closes itself, picking what the cursor is over, once the physical menu key
	 * is up, and a review run never presses it, so this one only runs the menu's opening.
	 */
	private static RadialChooseManipScreen heldRadial(Minecraft mc) {
		return new RadialChooseManipScreen(HemoCapabilityAccess.getEquipment(mc.player)) {
			@Override
			public void tick() {
				try {
					var field = RadialChooseManipScreen.class.getDeclaredField("menu");
					field.setAccessible(true);
					((GenericRadialMenu) field.get(this)).tick();
				} catch (ReflectiveOperationException problem) {
					Hemomancy.LOGGER.warn("MOVESET_REVIEW could not open the radial: {}", problem.toString());
				}
			}
		};
	}

	private static Optional<KeyMapping> moveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) if (MOVE_KEY.equals(key.getName())) return Optional.of(key);
		return Optional.empty();
	}

	/** Vanilla holds an attack only with the mouse grabbed, which a background window is not. */
	private static void grabMouse(Minecraft mc) {
		try {
			var field = net.minecraft.client.MouseHandler.class.getDeclaredField("mouseGrabbed");
			field.setAccessible(true);
			field.setBoolean(mc.mouseHandler, true);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not hold the attack button: {}", problem.toString());
		}
	}

	private static void clearMissTime(Minecraft mc) {
		try {
			var field = Minecraft.class.getDeclaredField("missTime");
			field.setAccessible(true);
			field.setInt(mc, 0);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not clear the miss time: {}", problem.toString());
		}
	}

	private static void still(Minecraft mc, Shot shot) {
		Screenshot.grab(mc.gameDirectory, "moveset-" + MovesetTuningClient.shot + "-" + shot.name() + "-" + stillsTaken + ".png",
				mc.getMainRenderTarget(), message -> {
				});
		Watcher watching = watcher;
		if (watching != null) watching.still(mc, mc.getSingleplayerServer(), MovesetTuningClient.shot + "-" + shot.name() + "-" + stillsTaken);
		stillsTaken++;
		captured++;
		var player = mc.player;
		Hemomancy.LOGGER.info("MOVESET_REVIEW shot {} {} still {} grip={} holding={} held={} guarding={} using={} channel={} "
						+ "clinging={} speed={} strand={} sprinting={} sprintKey={} moveKey={} onGround={} preview={} answering={}",
				MovesetTuningClient.shot, shot.name(), stillsTaken - 1,
				Moveset.grip(player), MovesetHolds.holding(player), MovesetHolds.held(player), GuardService.guarding(player),
				player.getTicksUsingItem(), VerbChannel.channelling(player).map(Enum::name).orElse("-"),
				HemoCapabilityAccess.getCling(player).isClinging(),
				String.format(Locale.ROOT, "%.2f", player.getDeltaMovement().horizontalDistance()), strandName(player.getId()),
				player.isSprinting(), mc.options.keySprint.isDown(), moveKey(mc).map(KeyMapping::isDown).orElse(false),
				player.onGround(), previewLine(mc),
				VerbChannel.channelling(player).flatMap(verb -> SculptingDispatcher.currentClaim(player, verb))
						.map(claim -> claim.selected().manipulation().getName()).orElse("-"));
		if (shot.input() == Input.RADIAL_PICK) {
			String after = slotsLine(player);
			String selectedNow = SculptingDispatcher.selectedManipulation(player).map(BloodManipulation::getName).orElse("none");
			Hemomancy.LOGGER.info("MOVESET_REVIEW {} picked selection {} -> {}; moveset before [{}] after [{}]; {}", shot.name(),
					pickedSelection, selectedNow, pickedSlots, after, after.equals(pickedSlots) ? "moveset unchanged" : "MOVESET CHANGED");
		}
		Hemomancy.LOGGER.info("MOVESET_REVIEW {} selected {}", shot.name(),
				SculptingDispatcher.selectedManipulation(player).map(BloodManipulation::getName).orElse("none"));
		if (shot.input() == Input.RADIAL || shot.input() == Input.RADIAL_PICK) Hemomancy.LOGGER.info("MOVESET_REVIEW {} offers {}", shot.name(),
				HemoCapabilityAccess.getKnownManipulations(player).getEquippedManipNames());
		Hemomancy.LOGGER.info("MOVESET_REVIEW {} answers temper={} light={} heavy={} guard={} move={}", shot.name(),
				Moveset.activeTemper(player).map(Enum::name).orElse("-"), answerName(player, MovesetSlot.LIGHT),
				answerName(player, MovesetSlot.HEAVY), answerName(player, MovesetSlot.GUARD), answerName(player, MovesetSlot.MOVE));
		if (shot.target() != null) Hemomancy.LOGGER.info("MOVESET_REVIEW {} pointed at {}", shot.name(), pointedOn);
	}

	/** Who answers {@code slot} now ahead of plain blood, as the panel reads it. */
	private static String answerName(net.minecraft.world.entity.player.Player player, MovesetSlot slot) {
		return Moveset.answering(player, slot).map(BloodManipulation::getName).orElse("plain");
	}

	private static String strandName(int id) {
		StrandClientState.Strand strand = StrandClientState.of(id);
		return strand == null || strand.cue == null ? "none" : strand.form().name();
	}

	// ── What a shot waits on, as the client sees it ──

	public static boolean holding(Minecraft mc, MovesetSlot slot, int ticks) {
		return MovesetHolds.holding(mc.player) && MovesetHolds.held(mc.player) == slot && mc.player.getTicksUsingItem() >= ticks;
	}

	public static boolean guardUp(Minecraft mc, int ticks) {
		return (GuardService.guarding(mc.player) || MovesetHolds.holding(mc.player) && MovesetHolds.held(mc.player) == MovesetSlot.GUARD)
				&& mc.player.getTicksUsingItem() >= ticks;
	}

	/**
	 * The tap went out: the client swings only once it has sent the tap. The tap is drawn as a strand accent burst (11
	 * ticks), not as a strand, so it never shows in {@link StrandClientState}.
	 */
	public static boolean tapped(Minecraft mc) {
		return mc.player.swinging;
	}

	/** A lash out from this hold (the last shot's fading whip does not count) and half charged. */
	private static boolean lashCharged(Minecraft mc) {
		StrandClientState.Strand strand = StrandClientState.of(mc.player.getId());
		return strand != null && strand.cue != null && strand.form() == StrandForm.LASH && mc.player.getTicksUsingItem() >= 8
				&& strand.presence(mc.level.getGameTime()) >= 1.0F && strand.lash.charge() >= 0.5D;
	}

	public static boolean channelling(Minecraft mc, Verb verb, int ticks) {
		return VerbChannel.channelling(mc.player).orElse(null) == verb && mc.player.getTicksUsingItem() >= ticks;
	}

	/** The tendon has hauled the player four blocks nearer the ledge (a rush alone carries two), or the haul has already become a cling. */
	private static boolean hauled(Minecraft mc) {
		Vec3 face = at(LEDGE.add(0.5, 0.9, -0.05));
		return startDistance - mc.player.getEyePosition().distanceTo(face) >= 4.0D
				|| HemoCapabilityAccess.getCling(mc.player).isClinging();
	}

	/** The shot has waited this many ticks since its controls went down. */
	public static boolean waited(int ticks) {
		return phaseTicks >= ticks;
	}

	/** The idle preview by the crosshair reads {@code projection} on the right and {@code absorption} on the left. */
	private static boolean previewReads(Minecraft mc, String projection, String absorption) {
		Map<Verb, VerbPreviewOverlay.Mark> marks = VerbPreviewOverlay.marks(mc.player, mc.gui.getGuiTicks());
		return marks.getOrDefault(Verb.PROJECT, VerbPreviewOverlay.Mark.NONE).describe().equals(projection)
				&& marks.getOrDefault(Verb.ABSORB, VerbPreviewOverlay.Mark.NONE).describe().equals(absorption);
	}

	/** The preview's two marks as the log reads them. */
	private static String previewLine(Minecraft mc) {
		Map<Verb, VerbPreviewOverlay.Mark> marks = VerbPreviewOverlay.marks(mc.player, mc.gui.getGuiTicks());
		if (marks.isEmpty()) return "hidden";
		return "P:" + marks.getOrDefault(Verb.PROJECT, VerbPreviewOverlay.Mark.NONE).describe()
				+ " A:" + marks.getOrDefault(Verb.ABSORB, VerbPreviewOverlay.Mark.NONE).describe();
	}

	/** The client's dispatcher has {@code id} answering {@code verb} on the aim now, as the channel's readout names it. */
	private static boolean answering(Minecraft mc, Verb verb, String id) {
		return SculptingDispatcher.currentClaim(mc.player, verb).map(claim -> claim.selected().manipulation().getName())
				.filter(id::equals).isPresent();
	}

	/** A family of {@code temper} is active and something other than plain blood answers {@code slot}. */
	public static boolean schoolAnswers(Minecraft mc, EnumBloodTemper temper, MovesetSlot slot) {
		return Moveset.activeTemper(mc.player).orElse(null) == temper && Moveset.answering(mc.player, slot).isPresent();
	}

	/** The cursor has rested on the shot's target for {@code ticks}. */
	public static boolean pointedFor(int ticks) {
		return pointed && phaseTicks - pointedAt >= ticks;
	}

	/** A slice of the open radial is hovered. */
	public static boolean radialHovering(Minecraft mc) {
		return mc.screen instanceof RadialChooseManipScreen screen
				&& fieldValue(screen, "menu") instanceof GenericRadialMenu menu && menu.getHoveredItem() != null;
	}

	private static boolean selectedCooling(Minecraft mc) {
		BloodManipulation selected = ManipulationInit.getByName(SELECTED_R);
		return selected != null && selected.getRemainingCooldownTicks(mc.player) > 0;
	}

	// ── Posing a shot, on the server ──

	/** Lets go of the last shot, relays the floor, sets the selection and grip, stands and aims the player. */
	private static void pose(ServerPlayer player, Shot shot) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		Watcher watching = watcher;
		if (watching != null) watching.posing(player);
		player.stopUsingItem();
		SculptingSessions.end(player, true);
		MovesetHolds.end(player);
		GuardService.lower(player);
		MoveService.release(player);
		if (HemoCapabilityAccess.getCling(player).isClinging()) ClingService.release(player, null);
		buildArena(level);
		// After the rebuild: a furnace cleared away drops what was in it.
		clearMobs(level);
		sceneMobs = new int[0];
		frameMiddle = null;
		frameSide = 5.0D;
		cameraFrom = null;
		cameraLook = null;
		formOut = null;
		selectOut = null;
		script = null;
		bareHand = false;
		bareVerb = null;
		sideViewAt = SIDE_VIEW_AT;
		shot.scene().accept(level, player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		String form = formOut;
		// A form is known, never equipped (weapon forms in the moveset, 2026-11-28).
		if (form != null) learn(player, known, form);
		// The shot's family is the Staff's moveset, as the Staff Cradle sets it; nothing is selected on the radial, so in
		// the open grip the target decides.
		MovesetFixtures.moveset(player, shot.family());
		known.setSelectedManip(BloodManipulation.BLANK);
		known.setSelectedMemoryRef(null);
		String selection = selectOut;
		if (selection != null) {
			List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
			if (!equipped.contains(selection)) equipped.add(selection);
			known.setEquippedManipNames(equipped);
			MovesetFixtures.selectTool(player, selection);
		}
		posedSelection = selection == null ? "" : selection;
		posedTemper = known.getMovesetTemper();
		known.setStaffGrip(shot.grip());
		known.setActiveVerb(bareHand && bareVerb != null ? bareVerb : Verb.PROJECT);
		KnownManipulationEvents.syncPlayerEvent(player);
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setBloodVolume(4500.0D);
		BloodVolumeEvents.syncVolume(player, volume);
		refill(player);
		player.getInventory().selected = 0;
		// Only the Staff in the hotbar, so nothing a scene dropped and the player picked up shows in a still.
		for (int slot = 1; slot < player.getInventory().items.size(); slot++) player.getInventory().items.set(slot, ItemStack.EMPTY);
		if (!Moveset.focused(player)) player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
		// The last shot's paired claw, if the form was the claws.
		if (LivingStaffWeaponFormHelper.isTransformedStaffWeapon(player.getOffhandItem()))
			player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		if (bareHand) {
			Verb verb = bareVerb;
			player.setItemInHand(InteractionHand.MAIN_HAND, verb == null ? ItemStack.EMPTY
					: new ItemStack(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper.itemFor(verb)));
		}
		if (form != null && !LivingStaffWeaponFormHelper.takeForm(player, ManipulationInit.getByName(form)))
			Hemomancy.LOGGER.warn("MOVESET_REVIEW {} the Staff did not take the form {}", shot.name(), form);
		// The reshaping's price is paid: the shot starts with its blood topped up again.
		if (form != null) refill(player);
		Vec3 feet = at(shot.stand());
		Vec3 eye = feet.add(0.0D, player.getEyeHeight(), 0.0D);
		Vec3 target = at(shot.aim());
		double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		player.teleportTo(level, feet.x, feet.y, feet.z, yaw, pitch);
		player.setDeltaMovement(Vec3.ZERO);
		player.fallDistance = 0.0F;
		// The archer's arrows stay stuck in the body otherwise, into every later still.
		player.setArrowCount(0);
		cameraId = shot.thirdPerson() ? sideCamera(player, eye, target) : -1;
		posedAt = feet;
	}

	/**
	 * An invisible stand whose detached camera sits off the caster's left and a little behind, looking across at the
	 * middle of the shot.
	 */
	private static int sideCamera(ServerPlayer player, Vec3 eye, Vec3 target) {
		ServerLevel level = player.serverLevel();
		Vec3 forward = target.subtract(eye).multiply(1, 0, 1).normalize();
		Vec3 left = new Vec3(forward.z, 0, -forward.x);
		Vec3 middle = frameMiddle != null ? at(frameMiddle) : eye.lerp(target, 0.35D);
		Vec3 camera = middle.add(left.scale(-frameSide)).add(forward.scale(-1.5D)).add(0, 0.8D, 0);
		if (cameraFrom != null && cameraLook != null) {
			camera = at(cameraFrom);
			// The look below aims 0.6 under the middle; a scene's look is the point itself.
			middle = at(cameraLook).add(0, 0.6D, 0);
		}
		ArmorStand stand = new ArmorStand(level, camera.x, camera.y, camera.z);
		// A marker: invisible and without a hitbox, so no lash, spike or rush that passes near it can find it.
		net.minecraft.nbt.CompoundTag marker = new net.minecraft.nbt.CompoundTag();
		marker.putBoolean("Marker", true);
		marker.putBoolean("Invisible", true);
		stand.readAdditionalSaveData(marker);
		stand.setNoGravity(true);
		double cx = middle.x - camera.x, cy = middle.y - camera.y - 0.6D, cz = middle.z - camera.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-cx, cz));
		float pitch = (float) -Math.toDegrees(Math.atan2(cy, Math.hypot(cx, cz)));
		// The detached camera sits its zoom (four blocks) behind the stand's eye, so the stand stands that far ahead.
		Vec3 eyeAt = camera.add(Vec3.directionFromRotation(pitch, yaw).scale(4.0D));
		stand.moveTo(eyeAt.x, eyeAt.y - stand.getEyeHeight(), eyeAt.z, yaw, pitch);
		stand.setYHeadRot(yaw);
		stand.yHeadRotO = yaw;
		stand.setXRot(pitch);
		stand.xRotO = pitch;
		level.addFreshEntity(stand);
		Watcher watching = watcher;
		if (watching != null) watching.camera(player, camera, yaw, pitch);
		return stand.getId();
	}

	public static void emptyScene(ServerLevel level, ServerPlayer player) {
	}

	/** A still husk to strike, straight ahead. */
	public static void targetScene(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, TARGET, true);
		if (husk != null) sceneMobs = new int[]{husk.getId()};
	}

	/** A still husk ahead, the stage 3 spread known and the Flammeus family carried, so each school shot has its family. */
	private static void schoolScene(ServerLevel level, ServerPlayer player) {
		targetScene(level, player);
		learnSpread(player);
	}

	/** The spread known and the Flammeus family carried, with a Mnemonic Reliquary on the floor ahead. */
	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		learnSpread(player);
		// Facing the spawn, as a player standing there would have set it.
		level.setBlock(BlockPos.containing(at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/** Stage 3's spread known, and the Flammeus family carried beside the three the stage carries. */
	private static void learnSpread(ServerPlayer player) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		for (String id : SPREAD) learn(player, known, id);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		if (!equipped.contains(FLAME)) equipped.add(FLAME);
		known.setEquippedManipNames(equipped);
		BloodTemperamentEvents.syncTemperament(player, HemoCapabilityAccess.getBloodTemperament(player));
	}

	/** Opens the scene's Reliquary as a hand on it would, through the block's own use: its menu and its opening are real. */
	private static void openReliquary(ServerPlayer player) {
		if (player == null) return;
		ServerLevel level = player.serverLevel();
		BlockPos pos = BlockPos.containing(at(RELIQUARY));
		BlockState state = level.getBlockState(pos);
		if (!state.is(BlockInit.mnemonic_reliquary.get())) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW no Reliquary at {}", pos);
			return;
		}
		state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
	}

	/** {@link #schoolScene}, with Hemorrhage the one selected memory, as the radial left it. */
	private static void selectScene(ServerLevel level, ServerPlayer player) {
		schoolScene(level, player);
		select(SELECTED_R);
	}

	/** Hemorrhage, selected for R, just cast: its cooldown sweeps the selected cell. */
	private static void cooldownScene(ServerLevel level, ServerPlayer player) {
		targetScene(level, player);
		BloodManipulation selected = ManipulationInit.getByName(SELECTED_R);
		if (selected != null) selected.restartCooldown(player);
		select(SELECTED_R);
	}

	/** The scene's archer looses one arrow straight at {@code player}'s chest. */
	private static void loose(ServerPlayer player) {
		if (player == null || sceneMobs.length == 0 || !(player.level().getEntity(sceneMobs[0]) instanceof AbstractSkeleton archer)) return;
		Arrow arrow = new Arrow(player.level(), archer, new ItemStack(Items.ARROW), archer.getMainHandItem());
		Vec3 from = archer.getEyePosition();
		Vec3 to = player.position().add(0, player.getBbHeight() * 0.6D, 0);
		arrow.setPos(from.add(to.subtract(from).normalize()));
		Vec3 path = to.subtract(arrow.position());
		arrow.shoot(path.x, path.y, path.z, 3.0F, 0.0F);
		arrow.setNoGravity(true);
		player.level().addFreshEntity(arrow);
	}

	/** A skeleton ten blocks ahead, drawing on the player. */
	private static void archerScene(ServerLevel level, ServerPlayer player) {
		AbstractSkeleton archer = skeleton(level, new Vec3(0.5, 0, 13.5), player);
		if (archer != null) sceneMobs = new int[]{archer.getId()};
	}

	/**
	 * The tool yard: in the near row a small oak, an ore face, a furnace with raw iron to cook, an unlit campfire and an
	 * Iron Brazier (a block that receives blood); in the far row dropped raw iron, a dropped damaged iron pickaxe, a pond
	 * and a row of wheat. Each stands apart enough that the aim at one finds no other. Rebuilt away by the next pose.
	 */
	private static void yardScene(ServerLevel level, ServerPlayer player) {
		// A small oak: four logs and a crown of leaves that do not decay.
		BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
		for (BlockPos pos : BlockPos.betweenClosed(yard(YARD_TREE - 1, 3, YARD_NEAR_ROW - 1), yard(YARD_TREE + 1, 4, YARD_NEAR_ROW + 1)))
			level.setBlock(pos, leaves, 2);
		level.setBlock(yard(YARD_TREE, 5, YARD_NEAR_ROW), leaves, 2);
		for (int y = 0; y <= 3; y++) level.setBlock(yard(YARD_TREE, y, YARD_NEAR_ROW), Blocks.OAK_LOG.defaultBlockState(), 2);
		// An ore face: iron in a wall of deepslate.
		for (BlockPos pos : BlockPos.betweenClosed(yard(YARD_ORE - 1, 0, YARD_NEAR_ROW), yard(YARD_ORE + 1, 2, YARD_NEAR_ROW)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
		level.setBlock(yard(YARD_ORE, 1, YARD_NEAR_ROW), Blocks.IRON_ORE.defaultBlockState(), 2);
		// A furnace facing the stand, raw iron in it and no fuel.
		BlockPos furnace = yard(YARD_FURNACE, 0, YARD_NEAR_ROW);
		level.setBlock(furnace, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
		if (level.getBlockEntity(furnace) instanceof AbstractFurnaceBlockEntity oven) oven.setItem(0, new ItemStack(Items.RAW_IRON, 4));
		level.setBlock(yard(YARD_CAMPFIRE, 0, YARD_NEAR_ROW), Blocks.CAMPFIRE.defaultBlockState()
				.setValue(BlockStateProperties.LIT, false).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
		level.setBlock(yard(YARD_TANK, 0, YARD_NEAR_ROW), BlockInit.iron_brazier.get().defaultBlockState(), 2);
		// A pond sunk into the floor, three by three, on a bed of stone under the floor so it cannot drain.
		for (BlockPos pos : BlockPos.betweenClosed(yard(YARD_POND - 1, -1, YARD_FAR_ROW - 1), yard(YARD_POND + 1, -1, YARD_FAR_ROW + 1))) {
			level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2);
			level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
		}
		// Half-grown wheat on wet farmland, three wide.
		for (int dx = -1; dx <= 1; dx++) {
			level.setBlock(yard(YARD_CROPS + dx, -1, YARD_FAR_ROW), Blocks.FARMLAND.defaultBlockState()
					.setValue(BlockStateProperties.MOISTURE, 7), 2);
			level.setBlock(yard(YARD_CROPS + dx, 0, YARD_FAR_ROW), Blocks.WHEAT.defaultBlockState()
					.setValue(BlockStateProperties.AGE_7, 3), 2);
		}
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(pickaxe.getMaxDamage() / 2);
		ItemEntity iron = drop(level, new Vec3(YARD_IRON + 0.5, 0.0, YARD_FAR_ROW + 0.5), new ItemStack(Items.RAW_IRON, 3));
		ItemEntity tool = drop(level, new Vec3(YARD_PICKAXE + 0.5, 0.0, YARD_FAR_ROW + 0.5), pickaxe);
		sceneMobs = new int[]{iron.getId(), tool.getId()};
	}

	/** The yard, with a cow standing still in the far row's last place. */
	private static void yardCowScene(ServerLevel level, ServerPlayer player) {
		yardScene(level, player);
		Cow cow = EntityType.COW.create(level);
		if (cow == null) return;
		Vec3 pos = at(new Vec3(YARD_COW + 0.5, 0, YARD_FAR_ROW + 0.5));
		cow.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		cow.setNoAi(true);
		cow.setPersistenceRequired();
		level.addFreshEntity(cow);
		int[] withCow = java.util.Arrays.copyOf(sceneMobs, sceneMobs.length + 1);
		withCow[sceneMobs.length] = cow.getId();
		sceneMobs = withCow;
	}

	/** The block at yard offset ({@code x}, {@code y}, {@code z}) from the arena's floor centre. */
	private static BlockPos yard(int x, int y, int z) {
		return arena.offset(x, y, z);
	}

	// ── Resting the cursor on a screen's target ──

	/**
	 * Rests the cursor on the shot's target once the screen shows it, and holds it there every tick after; a
	 * {@code RELIQUARY_HOLD} also presses there once and keeps the button down.
	 */
	private static void point(Minecraft mc, Shot shot) {
		// The Reliquary's first opening teaches it, and the advancement's toast would cover the screen.
		mc.getToasts().clear();
		if (pointed) {
			cursor(mc, pointX, pointY);
			return;
		}
		if (phase != Phase.WAIT) return;
		double[] at = null;
		boolean radialShot = shot.input() == Input.RADIAL || shot.input() == Input.RADIAL_PICK;
		if (radialShot && mc.screen instanceof RadialChooseManipScreen radial) at = slicePoint(radial, shot.target());
		if (!radialShot && mc.screen instanceof MnemonicReliquaryScreen reliquary) {
			if ("away".equals(shot.target().list())) {
				at = new double[]{2.0D, 2.0D};
				pointedOn = "nothing (away)";
			} else {
				at = reliquaryPoint(reliquary, shot.target());
			}
		}
		if (at == null) return;
		pointX = at[0];
		pointY = at[1];
		cursor(mc, pointX, pointY);
		if (shot.input() == Input.RELIQUARY_HOLD) mc.screen.mouseClicked(pointX, pointY, 0);
		pointed = true;
		pointedAt = phaseTicks;
	}

	/** The cursor at GUI ({@code x}, {@code y}): a screen reads the mouse handler's window position each frame. */
	private static void cursor(Minecraft mc, double x, double y) {
		var window = mc.getWindow();
		try {
			Field xpos = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
			Field ypos = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
			xpos.setAccessible(true);
			ypos.setAccessible(true);
			xpos.setDouble(mc.mouseHandler, x * window.getScreenWidth() / (double) window.getGuiScaledWidth());
			ypos.setDouble(mc.mouseHandler, y * window.getScreenHeight() / (double) window.getGuiScaledHeight());
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not move the cursor: {}", problem.toString());
		}
	}

	/** The middle of the radial slice that shows {@code target}'s memory, once the menu has opened. */
	private static double[] slicePoint(RadialChooseManipScreen screen, Target target) {
		if (!(fieldValue(screen, "menu") instanceof GenericRadialMenu menu) || !menu.isReady()) return null;
		boolean inner = "inner".equals(target.list());
		if (!(fieldValue(menu, inner ? "visibleInnerItems" : "visibleItems") instanceof List<?> visible) || visible.isEmpty()) return null;
		BloodManipulation memory = ManipulationInit.getByName(target.id());
		if (memory == null) return null;
		String name = memory.getDisplayName().getString();
		for (int i = 0; i < visible.size(); i++) {
			if (!(visible.get(i) instanceof TextRadialMenuItem item) || item.getText() == null
					|| !item.getText().getString().startsWith(name)) continue;
			// The menu's own angle for a slice's middle (GenericRadialMenu.getAngleFor), on the ring's middle radius.
			double angle = ((i / (double) visible.size()) + 0.25D) * 2.0D * Math.PI + Math.PI;
			double radius = inner ? (menu.centerRadius + menu.innerRadiusOut) * 0.5D : (menu.radiusIn + menu.radiusOut) * 0.5D;
			pointedOn = (inner ? "inner slice " : "slice ") + i + " of " + visible.size() + " (" + target.id() + ")";
			return new double[]{screen.width / 2.0D + radius * Math.cos(angle), screen.height / 2.0D + radius * Math.sin(angle)};
		}
		return null;
	}

	/**
	 * The middle of the Reliquary icon or socket the target names, read off the screen's own lists. A moveset socket is
	 * any listed record carrying the target's Temper and slot; with none, the first known icon of the fallback Temper.
	 */
	private static double[] reliquaryPoint(MnemonicReliquaryScreen screen, Target target) {
		List<Spot> spots = spots(screen);
		Spot found;
		if (target.slot() != null) {
			found = spots.stream().filter(spot -> spot.slot() == target.slot() && spot.temper() == target.temper()).findFirst()
					.orElseGet(() -> spots.stream().filter(spot -> "knownIcons".equals(spot.list()) && spot.temper() == target.fallback())
							.findFirst().orElse(null));
		} else {
			found = spots.stream().filter(spot -> target.list().equals(spot.list()) && spot.manip() != null
					&& target.id().equals(spot.manip().getName())).findFirst().orElse(null);
		}
		if (found == null) return null;
		pointedOn = found.describe();
		return new double[]{found.x() + found.size() / 2.0D, found.y() + found.size() / 2.0D};
	}

	/** One drawn icon or socket of a screen: the list it is in, what it shows, and its box. */
	private record Spot(String list, BloodManipulation manip, EnumBloodTemper temper, MovesetSlot slot, int x, int y, int size) {
		String describe() {
			return list + " " + (manip == null ? "-" : manip.getName()) + " " + temper + " " + slot + " at " + x + "," + y;
		}
	}

	/** Every record with an x and a y in any of {@code screen}'s collections (its icon and socket lists are private). */
	private static List<Spot> spots(Screen screen) {
		List<Spot> spots = new ArrayList<>();
		for (Class<?> type = screen.getClass(); type != null && type != Screen.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) || !Collection.class.isAssignableFrom(field.getType())) continue;
				try {
					field.setAccessible(true);
					if (!(field.get(screen) instanceof Collection<?> elements)) continue;
					for (Object element : new ArrayList<>(elements)) {
						Spot spot = spot(field.getName(), element);
						if (spot != null) spots.add(spot);
					}
				} catch (ReflectiveOperationException | RuntimeException problem) {
					Hemomancy.LOGGER.debug("MOVESET_REVIEW could not read {}: {}", field.getName(), problem.toString());
				}
			}
		}
		return spots;
	}

	private static Spot spot(String list, Object element) throws ReflectiveOperationException {
		if (element == null || !element.getClass().isRecord()) return null;
		BloodManipulation manip = null;
		EnumBloodTemper temper = null;
		MovesetSlot slot = null;
		Integer x = null, y = null;
		int size = 16;
		for (RecordComponent component : element.getClass().getRecordComponents()) {
			Method accessor = component.getAccessor();
			accessor.setAccessible(true);
			Object value = accessor.invoke(element);
			if (value instanceof BloodManipulation memory) manip = memory;
			else if (value instanceof EnumBloodTemper school) temper = school;
			else if (value instanceof MovesetSlot moveSlot) slot = moveSlot;
			else if (value instanceof Integer number) {
				switch (component.getName()) {
					case "x" -> x = number;
					case "y" -> y = number;
					case "size", "w", "width" -> size = number;
					default -> {
					}
				}
			}
		}
		return x == null || y == null ? null : new Spot(list, manip, temper, slot, x, y, size);
	}

	/** {@code owner}'s field {@code name}, declared on its class or one above it; null when there is none. */
	private static Object fieldValue(Object owner, String name) {
		for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
			try {
				Field field = type.getDeclaredField(name);
				field.setAccessible(true);
				return field.get(owner);
			} catch (NoSuchFieldException missing) {
				// Declared further up, if anywhere.
			} catch (ReflectiveOperationException problem) {
				return null;
			}
		}
		return null;
	}

	/** {@code stack} lying still at {@code offset}, for as long as the shot needs it. */
	private static ItemEntity drop(ServerLevel level, Vec3 offset, ItemStack stack) {
		Vec3 pos = at(offset);
		ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack, 0.0D, 0.0D, 0.0D);
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		return item;
	}
}
