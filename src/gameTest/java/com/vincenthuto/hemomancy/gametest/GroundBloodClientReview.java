package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.pool.SpillRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWaking;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWaking;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWaking;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWaking;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWaking;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.FlammeusWaking;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.Napalm;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWaking;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWaking;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * With hemomancy.groundBloodReview, stages ground blood (stage 1) on an open daylit floor of a disposable world,
 * captures it into build/ground-blood-review-client/screenshots and stops: small and large pools on stone, grass, oak and
 * blackstone; pools on a wall and under a ceiling; one pool across a block edge, a missing block and a raised block, and
 * one running off a ledge; wet, tacky and dry side by side, close and from above; the eight formerly bloodless kinds'
 * blood in a row beside a pig's; and a Harbinger's kill in front of the camera. Stage 2 adds Flammeus blood woken: pools
 * turned to flame on a floor (a husk burning in one), a wall and a ceiling; a spurt; a burst with its orbs in flight;
 * napalm clinging to two husks, one standing in water; and a pool recoiling from its spiller. Stage 3 adds Animus blood
 * woken (beating pools on a floor and a wall, the tendons, the hearts and a rupture close up) and Ferric blood woken
 * (filings on a floor and a wall, a snap of two marked husks and of one into its pool, the plates and a crush close up), and
 * Mortem blood woken (rot on a floor and a wall, mold taking a husk and its wound reopening, a fruiting body riding a husk
 * and its seeding when the host dies), and Congeatio blood woken (glaze on a floor and a wall with a husk sliding over it,
 * frost climbing two husks, the frost front and a husk set solid), and Ductilis blood woken (live pools on a floor and a wall
 * with a husk shocked in one, an arc run on through a husk carrying Lodestone, an impulse through three husks and a seizure
 * close up), and Lux blood woken (lenses of light on a floor and a wall with a husk lit in one, a prism sweep finding an
 * invisible husk, the faceted eye over three husks turning a skeleton's arrow back, and an answer close up), and Tenebris
 * blood woken on pale quartz (shade on a floor and a wall with a husk Obscured in it, the player Veiled standing in their
 * own shade seen from behind, the dark field over three husks and its band across one's eyes close up, the shadows torn
 * loose for four husks and one clinging to a face close up). With
 * hemomancy.groundBloodReview.only (-PgroundBloodOnly=flame,burst) only the shots whose names start with one of those
 * words are taken. Run with groundBloodReviewClient and
 * drop {"op":"create","name":"GroundBlood","seed":"1"} into operator/inbox after startup ({"op":"open","name":"GroundBlood"}
 * once the save exists). Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class GroundBloodClientReview {
	private static final String PROPERTY = "hemomancy.groundBloodReview";
	private static final String ONLY = "hemomancy.groundBloodReview.only";
	private static final int SETUP_TICK = 40;
	private static final int FIRST_SHOT_TICK = 80;
	private static final int SHOT_TICKS = 80;
	/** The kinds whose blood was once left on no ground, in a row after a pig's for plain blood. */
	private static final List<String> KINDS = List.of("pig", "skeleton", "wither_skeleton", "blaze", "enderman", "shulker",
			"wither", "iron_golem", "snow_golem");
	private static int ticks;
	private static int shot;
	private static int captured;
	private static BlockPos row;
	private static final List<Pig> VICTIMS = new ArrayList<>();
	/** The molded husks the player strikes in the reopening shot. */
	private static final List<Husk> REOPENED = new ArrayList<>();
	/** The skeletons that loose an arrow at a faceted eye at tick 28 of its shot, and the point they aim at. */
	private static final List<Skeleton> SHOOTERS = new ArrayList<>();
	private static Vec3 shotAt;

	/** One staged moment: offsets from the row (the floor is one below), the scene laid at its start, its captures. */
	private record Shot(String name, Vec3 stand, Vec3 aim, int[] captures, BiConsumer<ServerLevel, ServerPlayer> scene) {
	}

	private static final List<Shot> SHOTS = List.of(
			new Shot("floors", new Vec3(0.0, 4.5, -3.0), new Vec3(0.0, 0.0, 4.0), new int[]{30},
					GroundBloodClientReview::floors),
			new Shot("floors-low", new Vec3(-4.0, 0.4, -1.5), new Vec3(-3.0, 0.0, 4.0), new int[]{20}, null),
			new Shot("wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{30},
					GroundBloodClientReview::wall),
			new Shot("ceiling", new Vec3(0.0, -0.6, 1.0), new Vec3(0.0, 3.0, 5.0), new int[]{30},
					GroundBloodClientReview::ceiling),
			new Shot("edges", new Vec3(0.5, 3.5, -1.5), new Vec3(0.5, 0.0, 4.0), new int[]{30},
					GroundBloodClientReview::edges),
			new Shot("ages", new Vec3(0.5, 3.0, -1.5), new Vec3(0.5, 0.0, 4.5), new int[]{30},
					GroundBloodClientReview::ages),
			new Shot("ages-low", new Vec3(0.5, 0.2, 0.5), new Vec3(0.5, 0.0, 5.0), new int[]{20}, null),
			new Shot("kinds", new Vec3(0.5, 4.0, -2.0), new Vec3(0.5, 0.0, 4.0), new int[]{30},
					GroundBloodClientReview::kinds),
			new Shot("kill", new Vec3(0.5, 1.0, 0.0), new Vec3(0.5, 0.2, 5.0), new int[]{16, 40, 75},
					GroundBloodClientReview::killing),
			new Shot("flame-floor", new Vec3(0.5, 2.0, -1.0), new Vec3(0.5, 0.2, 4.5), new int[]{3, 30, 64},
					GroundBloodClientReview::flameFloor),
			new Shot("flame-floor-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.4, 5.0), new int[]{20},
					GroundBloodClientReview::flameFloor),
			new Shot("flame-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{30},
					GroundBloodClientReview::flameWall),
			new Shot("flame-ceiling", new Vec3(0.0, -0.6, 1.0), new Vec3(0.0, 3.0, 5.0), new int[]{30},
					GroundBloodClientReview::flameCeiling),
			new Shot("spurt", new Vec3(-3.5, 1.0, 0.5), new Vec3(0.5, 0.6, 4.5), new int[]{3, 6, 11},
					GroundBloodClientReview::spurt),
			new Shot("burst", new Vec3(-4.0, 1.6, -0.5), new Vec3(0.5, 0.6, 4.5), new int[]{2, 5, 9, 16},
					GroundBloodClientReview::burst),
			new Shot("cling", new Vec3(0.5, 0.6, 1.5), new Vec3(0.5, 1.0, 4.5), new int[]{20, 50},
					GroundBloodClientReview::cling),
			new Shot("recoil", new Vec3(0.5, 0.4, 2.2), new Vec3(0.5, 0.0, 4.5), new int[]{3, 8, 14},
					GroundBloodClientReview::recoil),
			new Shot("animus-beat", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{2, 21, 26, 50},
					GroundBloodClientReview::animusBeat),
			new Shot("animus-beat-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.3, 5.0), new int[]{21},
					GroundBloodClientReview::animusBeat),
			new Shot("animus-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{21},
					GroundBloodClientReview::animusWall),
			new Shot("animus-tendons", new Vec3(0.5, 2.4, 0.0), new Vec3(0.5, 0.4, 5.0), new int[]{2, 5, 9, 14, 22},
					GroundBloodClientReview::animusTendons),
			new Shot("animus-hearts", new Vec3(-3.5, 2.0, 0.0), new Vec3(0.5, 0.4, 5.0), new int[]{3, 8, 14, 20},
					GroundBloodClientReview::animusHearts),
			new Shot("animus-rupture", new Vec3(0.5, 1.0, 1.5), new Vec3(0.5, 0.9, 5.0), new int[]{3, 6, 9, 14, 22},
					GroundBloodClientReview::animusRupture),
			new Shot("ferric-bed", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{4, 25, 50},
					GroundBloodClientReview::ferricBed),
			new Shot("ferric-bed-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.3, 5.0), new int[]{25},
					GroundBloodClientReview::ferricBed),
			new Shot("ferric-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{25},
					GroundBloodClientReview::ferricWall),
			new Shot("ferric-snap", new Vec3(0.5, 2.4, 0.0), new Vec3(0.5, 0.4, 5.0), new int[]{2, 4, 6, 8, 12},
					GroundBloodClientReview::ferricSnap),
			new Shot("ferric-snap-pool", new Vec3(-2.5, 1.6, 1.0), new Vec3(0.5, 0.4, 5.0), new int[]{3, 6, 10},
					GroundBloodClientReview::ferricSnapPool),
			new Shot("ferric-plates", new Vec3(-3.5, 2.0, 0.0), new Vec3(0.5, 0.4, 5.0), new int[]{4, 20, 34, 39, 43, 52},
					GroundBloodClientReview::ferricPlates),
			new Shot("ferric-crush", new Vec3(0.5, 1.2, 2.0), new Vec3(0.5, 0.8, 5.5), new int[]{8, 30, 38, 41, 44, 50},
					GroundBloodClientReview::ferricCrush),
			new Shot("mortem-rot", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{3, 12, 30, 62},
					GroundBloodClientReview::mortemRot),
			new Shot("mortem-rot-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.3, 5.0), new int[]{30},
					GroundBloodClientReview::mortemRot),
			new Shot("mortem-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{30},
					GroundBloodClientReview::mortemWall),
			new Shot("mortem-mold", new Vec3(-2.5, 1.4, 1.0), new Vec3(0.5, 0.6, 5.0), new int[]{3, 7, 14, 26, 60},
					GroundBloodClientReview::mortemMold),
			new Shot("mortem-reopen", new Vec3(0.5, 1.2, 2.5), new Vec3(0.5, 0.9, 5.5), new int[]{28, 32, 35, 40, 48},
					GroundBloodClientReview::mortemReopen),
			new Shot("mortem-fruit", new Vec3(-2.0, 1.6, 2.0), new Vec3(0.5, 1.0, 5.5), new int[]{4, 14, 22, 26, 50, 75},
					GroundBloodClientReview::mortemFruit),
			new Shot("mortem-seed", new Vec3(-3.0, 2.0, 0.5), new Vec3(1.0, 0.6, 5.5), new int[]{16, 22, 25, 30, 38},
					GroundBloodClientReview::mortemSeed),
			new Shot("congeatio-glaze", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{3, 10, 30, 62},
					GroundBloodClientReview::congeatioGlaze),
			new Shot("congeatio-glaze-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.3, 5.0), new int[]{8, 14, 30},
					GroundBloodClientReview::congeatioGlaze),
			new Shot("congeatio-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{30},
					GroundBloodClientReview::congeatioWall),
			new Shot("congeatio-climb", new Vec3(-2.5, 1.4, 1.0), new Vec3(0.5, 0.6, 5.0), new int[]{3, 6, 10, 18, 34},
					GroundBloodClientReview::congeatioClimb),
			new Shot("congeatio-front", new Vec3(-4.0, 2.6, 0.0), new Vec3(0.5, 0.2, 5.0), new int[]{4, 9, 15, 24, 32, 44},
					GroundBloodClientReview::congeatioFront),
			new Shot("congeatio-set", new Vec3(0.5, 1.2, 1.0), new Vec3(0.5, 0.8, 5.5), new int[]{8, 14, 22, 40},
					GroundBloodClientReview::congeatioSet),
			new Shot("ductilis-net", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{2, 5, 14, 31, 60},
					GroundBloodClientReview::ductilisNet),
			new Shot("ductilis-net-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.3, 5.0), new int[]{4, 22, 41},
					GroundBloodClientReview::ductilisNet),
			new Shot("ductilis-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{3, 30},
					GroundBloodClientReview::ductilisWall),
			new Shot("ductilis-arc", new Vec3(-1.5, 1.3, 2.5), new Vec3(1.8, 0.9, 7.0), new int[]{1, 3, 5, 7, 10, 14},
					GroundBloodClientReview::ductilisArc),
			new Shot("ductilis-impulse", new Vec3(-2.5, 1.7, 2.0), new Vec3(1.8, 0.7, 7.0), new int[]{2, 4, 6, 9, 12, 16, 22},
					GroundBloodClientReview::ductilisImpulse),
			new Shot("ductilis-seize", new Vec3(0.5, 1.2, 1.5), new Vec3(0.5, 0.9, 5.5), new int[]{3, 5, 7, 10, 15},
					GroundBloodClientReview::ductilisSeize),
			new Shot("lux-lens", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{2, 5, 14, 31, 60},
					GroundBloodClientReview::luxLens),
			new Shot("lux-lens-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.6, 5.0), new int[]{4, 22, 41},
					GroundBloodClientReview::luxLens),
			new Shot("lux-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{3, 30},
					GroundBloodClientReview::luxWall),
			new Shot("lux-prism", new Vec3(-1.5, 1.6, 1.5), new Vec3(1.0, 0.8, 6.0), new int[]{2, 4, 7, 10, 14, 19},
					GroundBloodClientReview::luxPrism),
			new Shot("lux-eye", new Vec3(-3.0, 1.8, 1.0), new Vec3(2.5, 1.6, 6.0), new int[]{3, 8, 20, 31, 33, 36, 42},
					GroundBloodClientReview::luxEye),
			new Shot("lux-answer", new Vec3(0.5, 1.6, 0.5), new Vec3(1.5, 2.2, 5.0), new int[]{29, 31, 33, 36, 40},
					GroundBloodClientReview::luxAnswer),
			new Shot("tenebris-shade", new Vec3(0.5, 2.2, -0.5), new Vec3(0.5, 0.2, 4.5), new int[]{2, 5, 12, 30, 62},
					GroundBloodClientReview::tenebrisShade),
			new Shot("tenebris-shade-low", new Vec3(-2.0, 0.3, 1.5), new Vec3(0.5, 0.4, 5.0), new int[]{4, 22, 41},
					GroundBloodClientReview::tenebrisShade),
			new Shot("tenebris-wall", new Vec3(0.0, 0.6, 1.0), new Vec3(0.0, 1.8, 6.0), new int[]{3, 30},
					GroundBloodClientReview::tenebrisWall),
			new Shot("tenebris-host", new Vec3(0.5, 0.0, 4.5), new Vec3(0.5, 0.0, 9.0), new int[]{8, 30},
					GroundBloodClientReview::tenebrisHost),
			new Shot("tenebris-field", new Vec3(-2.5, 2.4, 0.0), new Vec3(0.5, 0.2, 5.0), new int[]{2, 5, 9, 20, 45, 56},
					GroundBloodClientReview::tenebrisField),
			new Shot("tenebris-blind", new Vec3(0.5, 1.2, 2.0), new Vec3(0.5, 1.4, 5.5), new int[]{4, 9, 14, 30},
					GroundBloodClientReview::tenebrisBlind),
			new Shot("tenebris-shadow", new Vec3(-2.5, 2.0, 0.5), new Vec3(0.8, 0.8, 5.5), new int[]{3, 6, 9, 20, 42, 75},
					GroundBloodClientReview::tenebrisShadow),
			new Shot("tenebris-eyes", new Vec3(0.5, 1.4, 3.2), new Vec3(0.5, 1.6, 5.5), new int[]{4, 8, 14, 21, 23, 40, 70},
					GroundBloodClientReview::tenebrisEyes));
	/** The shots this run takes, by the only filter. */
	private static List<Shot> active;

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean(PROPERTY)) return;
		Minecraft mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("ground-blood-review-client")) return;
		if (mc.level == null && mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
			Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW skipped the accessibility screen");
		}
		if (mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
		mc.getToasts().clear();
		MinecraftServer server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		if (++ticks == SETUP_TICK) server.execute(() -> stage(server.getPlayerList().getPlayer(uuid), server));
		if (ticks < FIRST_SHOT_TICK || row == null) return;
		int local = (ticks - FIRST_SHOT_TICK) % SHOT_TICKS;
		if (local == 0) {
			if (shot == shots().size()) {
				Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW captured {}", captured);
				mc.stop();
				return;
			}
			Shot current = shots().get(shot);
			if (mc.screen != null) mc.setScreen(null);
			// The shade's Veil is looked at from behind its spiller, who sees themself through it as a teammate would.
			mc.options.setCameraType(current.name().startsWith("tenebris-host") ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
			mc.options.hideGui = true;
			server.execute(() -> pose(server.getPlayerList().getPlayer(uuid), current));
		}
		if (shot >= shots().size()) return;
		Shot current = shots().get(shot);
		if (local == 10 && current.name().equals("kill")) server.execute(() -> strike(server.getPlayerList().getPlayer(uuid)));
		if (local == 30 && current.name().equals("mortem-reopen")) server.execute(() -> reopenStrike(server.getPlayerList().getPlayer(uuid)));
		if (local == 28 && (current.name().equals("lux-eye") || current.name().equals("lux-answer"))) server.execute(GroundBloodClientReview::loose);
		// The spiller standing in their shade is visited twice a second, as the engine would, so its Veil holds.
		if (local % 10 == 5 && current.name().startsWith("tenebris-host")) {
			long seed = local;
			server.execute(() -> SympathyService.visit(server.getPlayerList().getPlayer(uuid), RandomSource.create(seed)));
		}
		for (int at : current.captures()) {
			if (local != at) continue;
			Screenshot.grab(mc.gameDirectory, "ground-blood-" + shot + "-" + current.name() + "-" + at + ".png",
					mc.getMainRenderTarget(), message -> {});
			captured++;
			Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW shot {} {} at {}: {} pools drawn near", shot, current.name(), at,
					BloodPools.near(mc.level, mc.player.position(), 24.0D).size());
		}
		if (local == SHOT_TICKS - 1) shot++;
	}

	/** The shots whose names start with a word of the only filter; every shot when it is empty. */
	private static List<Shot> shots() {
		if (active == null) {
			List<String> words = java.util.Arrays.stream(System.getProperty(ONLY, "").split(","))
					.map(String::trim).filter(word -> !word.isEmpty()).toList();
			active = SHOTS.stream().filter(each -> words.isEmpty() || words.stream().anyMatch(each.name()::startsWith)).toList();
			Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW shots: {}", active.stream().map(Shot::name).toList());
		}
		return active;
	}

	/** An open daylit floor, no weather, no mobs; the player a flying Harbinger. */
	private static void stage(ServerPlayer player, MinecraftServer server) {
		row = player.blockPosition().above(2);
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear",
				"gamerule doWeatherCycle false", "gamerule doMobSpawning false", "gamerule randomTickSpeed 0"})
			server.getCommands().performPrefixedCommand(source, cmd);
		player.setGameMode(GameType.CREATIVE);
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5000.0D);
		volume.setBloodVolume(4500.0D);
		BloodVolumeEvents.syncVolume(player, volume);
		player.getInventory().clearContent();
		lean(player, 0.0F);
		Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW staged at {}", row);
	}

	private static void pose(ServerPlayer player, Shot shot) {
		ServerLevel level = player.serverLevel();
		Vec3 eye = at(shot.stand()).add(0.0D, 1.62D, 0.0D);
		Vec3 target = at(shot.aim());
		double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
		player.setDeltaMovement(Vec3.ZERO);
		// Laid once the player stands where the shot is taken, so a scene that reads their place (the recoil) finds it.
		if (shot.scene() != null) shot.scene().accept(level, player);
	}

	// ── Scenes ──

	/** Clears the space over the floor, lays {@code floor} under it everywhere, and takes away pools and creatures. */
	private static void clear(ServerLevel level, Block floor) {
		for (BloodPool pool : BloodPools.near(level, Vec3.atCenterOf(row), 40.0D)) {
			BloodPools.take(level, pool, pool.amount(), BloodPools.Removal.FADED);
		}
		for (BlockPos pos : BlockPos.betweenClosed(row.offset(-14, -1, -8), row.offset(14, 8, 16))) {
			level.setBlock(pos, pos.getY() == row.getY() - 1 ? floor.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
		}
		for (BlockPos pos : BlockPos.betweenClosed(row.offset(-14, -3, -8), row.offset(14, -2, 16))) {
			level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
		}
		level.getEntitiesOfClass(Entity.class, new AABB(row).inflate(24.0D), entity -> !(entity instanceof ServerPlayer))
				.forEach(Entity::discard);
		VICTIMS.clear();
		REOPENED.clear();
		SHOOTERS.clear();
	}

	/** Small and large pools on four strips of floor: stone, grass, oak planks, polished blackstone. */
	private static void floors(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Block[] strips = {Blocks.STONE, Blocks.GRASS_BLOCK, Blocks.OAK_PLANKS, Blocks.POLISHED_BLACKSTONE};
		for (int i = 0; i < strips.length; i++) {
			int x0 = -8 + i * 4;
			for (int x = x0; x < x0 + 4; x++) for (int z = -2; z <= 10; z++) level.setBlock(cell(x, -1, z), strips[i].defaultBlockState(), 2);
			double middle = x0 + 2.0D;
			floorPool(level, middle, 2.5D, 6.0F, 0L, "pig");
			floorPool(level, middle, 6.0D, 160.0F, 0L, "pig");
		}
	}

	/** A wall, half stone bricks and half deepslate tiles, splashed small and large. */
	private static void wall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wallPool(level, -3.2D, 1.4D, 5.0F);
		wallPool(level, -1.5D, 2.6D, 110.0F);
		wallPool(level, 2.0D, 1.9D, 140.0F);
		wallPool(level, 4.3D, 3.4D, 6.0F);
	}

	/** A low roof of oak planks and stone bricks with blood hanging under it. */
	private static void ceiling(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int z = 2; z <= 10; z++) {
				level.setBlock(cell(x, 2, z), (x < 0 ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS).defaultBlockState(), 2);
			}
		}
		ceilingPool(level, -2.5D, 5.0D, 120.0F);
		ceilingPool(level, 2.0D, 6.0D, 160.0F);
		ceilingPool(level, 0.2D, 3.6D, 6.0F);
	}

	/**
	 * Where a pool meets the end of its surface: one centred on a block corner by a missing floor block; one round a
	 * block standing on the floor; one on the edge of a raised step, hanging over nothing.
	 */
	private static void edges(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		level.setBlock(cell(-3, -1, 4), Blocks.AIR.defaultBlockState(), 2);
		level.setBlock(cell(-3, -2, 4), Blocks.AIR.defaultBlockState(), 2);
		floorPool(level, -3.25D, 4.25D, 120.0F, 0L, "pig");
		level.setBlock(cell(1, 0, 4), Blocks.STONE_BRICKS.defaultBlockState(), 2);
		floorPool(level, 0.6D, 5.2D, 120.0F, 0L, "pig");
		for (int x = 4; x <= 7; x++) for (int z = 2; z <= 6; z++) level.setBlock(cell(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
		pool(level, new Vec3(row.getX() + 4.3D, row.getY() + 1.0D, row.getZ() + 4.5D), Direction.UP, 120.0F, 0L, "pig");
	}

	/** Wet, tacky and dry side by side, on stone and on grass. */
	private static void ages(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 6; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		long[] ages = {0L, BloodPoolRules.WET_TICKS + BloodPoolRules.TACKY_TICKS / 2,
				BloodPoolRules.WET_TICKS + BloodPoolRules.TACKY_TICKS + BloodPoolRules.DRY_TICKS * 2 / 5};
		for (int i = 0; i < ages.length; i++) {
			floorPool(level, -3.0D + i * 3.5D, 3.5D, 100.0F, ages[i], "pig");
			floorPool(level, -3.0D + i * 3.5D, 8.0D, 100.0F, ages[i], "pig");
		}
	}

	/** A pig's blood, then the eight once bloodless kinds', wet, in a row on smooth stone. */
	private static void kinds(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_STONE);
		for (int i = 0; i < KINDS.size(); i++) {
			floorPool(level, -7.5D + i * 2.0D, 3.5D, 40.0F, 0L, KINDS.get(i));
			floorPool(level, -7.5D + i * 2.0D, 6.5D, 40.0F, BloodPoolRules.WET_TICKS + BloodPoolRules.TACKY_TICKS + 600L, KINDS.get(i));
		}
		Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW kinds left to right: {}", KINDS);
	}

	/** Three pigs before a wall, struck down by the player at tick 10 of the shot. */
	private static void killing(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -3; x <= 4; x++) for (int y = 0; y <= 3; y++) level.setBlock(cell(x, y, 8), Blocks.STONE_BRICKS.defaultBlockState(), 2);
		double[][] spots = {{-0.5, 4.5}, {1.5, 4.5}, {0.5, 6.0}};
		for (double[] spot : spots) {
			Pig pig = EntityType.PIG.create(level);
			if (pig == null) continue;
			pig.moveTo(row.getX() + spot[0], row.getY(), row.getZ() + spot[1], 180.0F, 0.0F);
			pig.setNoAi(true);
			level.addFreshEntity(pig);
			VICTIMS.add(pig);
		}
	}

	/** The player strikes each pig down; each blow's roll passes, so it throws drops, and the kill rolls as it falls. */
	private static void strike(ServerPlayer player) {
		long laidBefore = BloodPools.near(player.serverLevel(), Vec3.atCenterOf(row), 24.0D).size();
		for (int i = 0; i < VICTIMS.size(); i++) {
			Pig pig = VICTIMS.get(i);
			pig.getRandom().setSeed(seedWhere(SpillRules.HIT_CHANCE, i));
			pig.hurt(player.damageSources().playerAttack(player), 40.0F);
		}
		Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW struck {} pigs; pools {} -> {}", VICTIMS.size(), laidBefore,
				BloodPools.near(player.serverLevel(), Vec3.atCenterOf(row), 24.0D).size());
	}

	/** The seed after {@code skip} others whose first roll lies under {@code chance}. */
	private static long seedWhere(float chance, int skip) {
		for (long seed = 1; seed < 10_000; seed++) {
			if (RandomSource.create(seed).nextFloat() < chance && skip-- == 0) return seed;
		}
		return 1L;
	}

	// ── Stage 2: Flammeus blood woken ──

	/**
	 * Three Flammeus pools of the player's caught alight, small, middling and wide, with a husk standing in the wide one
	 * (it burns as the player's visits touch it); plain blood beside them for scale.
	 */
	private static void flameFloor(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		husk(level, 3.5D, 6.5D);
		turn(level, player, flammeus(level, player, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F));
		turn(level, player, flammeus(level, player, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F));
		turn(level, player, flammeus(level, player, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Flammeus blood up a wall of stone bricks and deepslate, caught alight. */
	private static void flameWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		turn(level, player, flammeus(level, player, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F));
		turn(level, player, flammeus(level, player, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F));
	}

	/** Flammeus blood under a roof of oak and stone bricks, caught alight. */
	private static void flameCeiling(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int z = 2; z <= 10; z++) {
				level.setBlock(cell(x, 2, z), (x < 0 ? Blocks.OAK_PLANKS : Blocks.STONE_BRICKS).defaultBlockState(), 2);
			}
		}
		turn(level, player, flammeus(level, player, at(new Vec3(-2.0, 2.0, 5.0)), Direction.DOWN, 100.0F));
		turn(level, player, flammeus(level, player, at(new Vec3(2.2, 2.0, 6.0)), Direction.DOWN, 40.0F));
	}

	/** A middling Flammeus pool spurting at two husks, one ahead and one to the side. */
	private static void spurt(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 3.0D, 5.5D);
		husk(level, -1.0D, 7.0D);
		wake(level, player, flammeus(level, player, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 40.0F), FlammeusWaking.SPURT, 5L);
	}

	/** A wide Flammeus pool bursting among four husks: its flash and bloom, and an orb leaving for each. */
	private static void burst(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 3.5D, 3.5D);
		husk(level, -2.0D, 6.5D);
		husk(level, 3.0D, 7.5D);
		husk(level, 4.0D, 6.0D);
		wake(level, player, flammeus(level, player, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 80.0F), FlammeusWaking.BURST, 7L);
	}

	/** Napalm stuck to two husks, one standing in a walled cell of water. */
	private static void cling(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int[] rim : new int[][] {{2, 4}, {2, 6}, {1, 5}, {3, 5}}) {
			level.setBlock(cell(rim[0], 0, rim[1]), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 2);
		}
		level.setBlock(cell(2, 0, 5), Blocks.WATER.defaultBlockState(), 2);
		Napalm.stick(player, level, husk(level, -1.0D, 4.5D), 64.0F);
		Napalm.stick(player, level, husk(level, 2.5D, 5.5D), 64.0F);
	}

	/**
	 * Blood of the opposite of the player's strongest Temper (they lean wholly Flammeus) before them: it draws back from
	 * them as one visit finds them within reach.
	 */
	private static void recoil(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_STONE);
		lean(player, 100.0F);
		BloodPools.spill(level, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 60.0F,
				BloodPool.mask(List.of(EnumBloodTemper.FLAMMEUS.opposite())), ResourceLocation.withDefaultNamespace("pig"),
				player);
		SympathyService.visit(player, RandomSource.create(11L));
	}

	// ── Stage 3: Animus blood woken ──

	/** Three Animus pools of the player's beating, small, middling and wide, with a husk pressed in the wide one. */
	private static void animusBeat(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		Husk pressed = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), AnimusWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), AnimusWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, AnimusWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> AnimusWaking.touch(level, player, pool, pressed));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Animus blood up a wall of stone bricks and deepslate, beating. */
	private static void animusWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), AnimusWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), AnimusWaking.TURN, 3L);
	}

	/** A middling Animus pool seizing two husks either side of it and reeling them into each other. */
	private static void animusTendons(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		mover(level, -2.5D, 5.5D);
		mover(level, 3.5D, 6.0D);
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 40.0F), AnimusWaking.SEIZE, 5L);
	}

	/** A wide Animus pool tearing loose as four hearts among four husks, two of them under Pressure. */
	private static void animusHearts(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk a = husk(level, 3.5D, 3.0D);
		husk(level, -2.5D, 6.5D);
		Husk c = husk(level, 3.0D, 7.5D);
		husk(level, 0.5D, 8.0D);
		for (int i = 0; i < 2; i++) {
			SchoolStates.apply(player, a, SchoolState.PRESSURE, 400);
			SchoolStates.apply(player, c, SchoolState.PRESSURE, 400);
		}
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 80.0F), AnimusWaking.HEART, 7L);
	}

	/** One heart close up, crawling a short way to a husk under three levels of Pressure and rupturing in it. */
	private static void animusRupture(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk husk = husk(level, 0.5D, 5.5D);
		for (int i = 0; i < 3; i++) SchoolStates.apply(player, husk, SchoolState.PRESSURE, 400);
		wake(level, player, school(level, player, EnumBloodTemper.ANIMUS, at(new Vec3(0.5, 0.0, 4.2)), Direction.UP, 30.0F), AnimusWaking.HEART, 9L);
	}

	// ── Stage 3: Ferric blood woken ──

	/** Three Ferric pools of the player's stood up as filings, small, middling and wide, with a husk burred in the wide one. */
	private static void ferricBed(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		Husk burred = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), FerricWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), FerricWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, FerricWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> FerricWaking.touch(level, player, pool, burred));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Ferric blood up a wall of stone bricks and deepslate, stood up as filings. */
	private static void ferricWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), FerricWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), FerricWaking.TURN, 3L);
	}

	/** A middling Ferric pool snapping two marked husks either side of it into each other. */
	private static void ferricSnap(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		LodgedNeedles.lodge(player, mover(level, -2.5D, 5.5D), null);
		LodgedNeedles.lodge(player, mover(level, 3.5D, 6.0D), null);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 40.0F), FerricWaking.SNAP, 5L);
	}

	/** A middling Ferric pool marking a lone husk and snapping it into the pool. */
	private static void ferricSnapPool(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		mover(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(0.0, 0.0, 4.0)), Direction.UP, 40.0F), FerricWaking.SNAP, 5L);
	}

	/** A wide Ferric pool closing plates on four husks, two of them marked. */
	private static void ferricPlates(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		LodgedNeedles.lodge(player, husk(level, 3.5D, 3.0D), null);
		husk(level, -2.5D, 6.5D);
		LodgedNeedles.lodge(player, husk(level, 3.0D, 7.5D), null);
		husk(level, 0.5D, 8.0D);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 80.0F), FerricWaking.PLATES, 7L);
	}

	/** Plates close up, folding on one marked husk and crushing it. */
	private static void ferricCrush(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		LodgedNeedles.lodge(player, husk(level, 0.5D, 5.5D), null);
		wake(level, player, school(level, player, EnumBloodTemper.FERRIC, at(new Vec3(0.5, 0.0, 4.0)), Direction.UP, 30.0F), FerricWaking.PLATES, 9L);
	}

	// ── Stage 3: Mortem blood woken ──

	/** Three Mortem pools of the player's rotting, small, middling and wide, with a husk touched in the wide one. */
	private static void mortemRot(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		Husk touched = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), MortemWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), MortemWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, MortemWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> MortemWaking.touch(level, player, pool, touched));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Mortem blood up a wall of stone bricks and deepslate, rotting. */
	private static void mortemWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), MortemWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), MortemWaking.TURN, 3L);
	}

	/** A middling Mortem pool sending mold over the nearer of two husks. */
	private static void mortemMold(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.5D, 6.0D);
		husk(level, -2.0D, 7.5D);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(0.0, 0.0, 4.5)), Direction.UP, 40.0F), MortemWaking.MOLD, 5L);
	}

	/** Mold close up on a husk, struck by the player at tick 30 of the shot: the wound reopens the tick after. */
	private static void mortemReopen(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk husk = husk(level, 0.5D, 5.5D);
		REOPENED.add(husk);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(-0.5, 0.0, 4.0)), Direction.UP, 30.0F), MortemWaking.MOLD, 5L);
	}

	/** The player strikes the molded husk; the blow opens its wound. */
	private static void reopenStrike(ServerPlayer player) {
		for (Husk husk : REOPENED) {
			husk.invulnerableTime = 0;
			husk.hurt(player.damageSources().playerAttack(player), 2.0F);
		}
	}

	/** A wide Mortem pool sending a fruiting body up a husk; it pulses at ticks 20, 40 and 60 of the shot. */
	private static void mortemFruit(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 1.0D, 6.0D);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(-0.5, 0.0, 4.5)), Direction.UP, 80.0F), MortemWaking.FRUIT, 7L);
	}

	/** A fruiting body on a husk near death among three more: the first pulse kills it, and its spores seed two of them. */
	private static void mortemSeed(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk host = husk(level, 1.0D, 5.5D);
		host.setHealth(1.0F);
		husk(level, 3.5D, 6.0D);
		husk(level, -1.5D, 7.0D);
		husk(level, 1.5D, 8.5D);
		wake(level, player, school(level, player, EnumBloodTemper.MORTEM, at(new Vec3(0.0, 0.0, 4.0)), Direction.UP, 30.0F), MortemWaking.FRUIT, 7L);
	}

	// ── Stage 3: Congeatio blood woken ──

	/**
	 * Three Congeatio pools of the player's glazed, small, middling and wide, with a husk sent sliding across the wide one
	 * (pushed as the shot starts, it keeps going over the slick).
	 */
	private static void congeatioGlaze(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
		Husk sliding = mover(level, 2.0D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), CongeatioWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), CongeatioWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F), CongeatioWaking.TURN, 3L);
		sliding.setDeltaMovement(0.3D, 0.0D, 0.0D);
		sliding.hurtMarked = true;
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Congeatio blood up a wall of stone bricks and deepslate, glazed. */
	private static void congeatioWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), CongeatioWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), CongeatioWaking.TURN, 3L);
	}

	/** A middling Congeatio pool sending frost up the two husks nearest it. */
	private static void congeatioClimb(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.5D, 6.0D);
		husk(level, -1.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 40.0F), CongeatioWaking.CLIMB, 5L);
	}

	/** A wide Congeatio pool sending a frost front out among four husks, one already at two levels of Rime. */
	private static void congeatioFront(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.0D, 3.5D);
		husk(level, -2.0D, 6.5D);
		Husk rimed = husk(level, 3.0D, 7.5D);
		SchoolStates.apply(player, rimed, SchoolState.RIME, 400, 2);
		husk(level, 0.5D, 7.8D);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 80.0F), CongeatioWaking.FRONT, 7L);
	}

	/** A front close up, reaching a husk at two levels of Rime and setting it solid. */
	private static void congeatioSet(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk rimed = husk(level, 0.5D, 6.2D);
		SchoolStates.apply(player, rimed, SchoolState.RIME, 400, 2);
		wake(level, player, school(level, player, EnumBloodTemper.CONGEATIO, at(new Vec3(0.5, 0.0, 3.5)), Direction.UP, 30.0F), CongeatioWaking.FRONT, 9L);
	}

	// ── Stage 3: Ductilis blood woken ──

	/** Three Ductilis pools of the player's gone live, small, middling and wide, a husk shocked where it stands in the wide one. */
	private static void ductilisNet(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
		Husk shocked = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), DuctilisWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), DuctilisWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, DuctilisWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> DuctilisWaking.touch(level, player, pool, shocked));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Ductilis blood up a wall of stone bricks and deepslate, gone live. */
	private static void ductilisWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), DuctilisWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), DuctilisWaking.TURN, 3L);
	}

	/** A middling Ductilis pool arcing to three husks, the first carrying Lodestone so it passes the arc one jump further. */
	private static void ductilisArc(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk first = husk(level, 2.0D, 5.5D);
		SchoolStates.apply(player, first, SchoolState.LODESTONE, 400, 1);
		husk(level, 3.5D, 7.5D);
		husk(level, 0.5D, 9.0D);
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(0.0, 0.0, 4.5)), Direction.UP, 40.0F), DuctilisWaking.ARC, 5L);
	}

	/** A wide Ductilis pool sending an impulse through three of four husks, the second at a full stack of Disrupted. */
	private static void ductilisImpulse(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.5D, 5.0D);
		Husk stacked = husk(level, 4.0D, 7.0D);
		SchoolHitHelper.charge(player, stacked, 1);
		SchoolStates.setLevels(stacked, SchoolState.DISRUPTED, SchoolStates.cap(player, SchoolState.DISRUPTED));
		husk(level, 1.0D, 9.0D);
		husk(level, -2.5D, 7.5D);
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(0.5, 0.0, 4.0)), Direction.UP, 80.0F), DuctilisWaking.IMPULSE, 7L);
	}

	/** An impulse close up, landing in a husk at a full stack of Disrupted and seizing it. */
	private static void ductilisSeize(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		Husk stacked = husk(level, 0.5D, 6.0D);
		SchoolHitHelper.charge(player, stacked, 1);
		SchoolStates.setLevels(stacked, SchoolState.DISRUPTED, SchoolStates.cap(player, SchoolState.DISRUPTED));
		wake(level, player, school(level, player, EnumBloodTemper.DUCTILIS, at(new Vec3(-0.5, 0.0, 3.5)), Direction.UP, 30.0F), DuctilisWaking.IMPULSE, 9L);
	}

	// ── Stage 3: Lux blood woken ──

	/** Three Lux pools of the player's turned to light, small, middling and wide, a husk lit where it stands in the wide one. */
	private static void luxLens(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
		Husk lit = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.LUX, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), LuxWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.LUX, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), LuxWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.LUX, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, LuxWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> LuxWaking.touch(level, player, pool, lit));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Lux blood up a wall of stone bricks and deepslate, turned to light. */
	private static void luxWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.STONE_BRICKS : Blocks.DEEPSLATE_TILES).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.LUX, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), LuxWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.LUX, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), LuxWaking.TURN, 3L);
	}

	/** A middling Lux pool's prism sweeping three husks, one of them invisible until the light finds it. */
	private static void luxPrism(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.5D, 6.0D);
		husk(level, -1.5D, 7.0D).addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400));
		husk(level, 1.0D, 8.0D);
		wake(level, player, school(level, player, EnumBloodTemper.LUX, at(new Vec3(0.5, 0.0, 5.0)), Direction.UP, 40.0F), LuxWaking.SWEEP, 5L);
	}

	/** A wide Lux pool's eye over three husks, and a skeleton out of reach that looses an arrow at it at tick 28 of the shot. */
	private static void luxEye(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, 2.0D, 6.0D);
		husk(level, -1.0D, 7.0D);
		husk(level, 0.5D, 3.0D);
		SHOOTERS.add(skeleton(level, 9.0D, 9.0D));
		BloodPool pool = school(level, player, EnumBloodTemper.LUX, at(new Vec3(0.5, 0.0, 5.0)), Direction.UP, 80.0F);
		if (pool != null) shotAt = pool.anchor().add(0.0D, 1.6D, 0.0D);
		wake(level, player, pool, LuxWaking.EYE, 7L);
	}

	/** An eye close up, answering a skeleton's arrow with a beam. */
	private static void luxAnswer(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.STONE);
		husk(level, -1.0D, 5.0D);
		SHOOTERS.add(skeleton(level, 5.0D, 9.5D));
		BloodPool pool = school(level, player, EnumBloodTemper.LUX, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 30.0F);
		if (pool != null) shotAt = pool.anchor().add(0.0D, 1.6D, 0.0D);
		wake(level, player, pool, LuxWaking.EYE, 9L);
	}

	// ── Stage 3: Tenebris blood woken ──

	/**
	 * Three Tenebris pools of the player's gone to shade, small, middling and wide, a husk Obscured where it stands in the
	 * wide one; on pale quartz in daylight, so the ink reads.
	 */
	private static void tenebrisShade(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		for (int x = -6; x <= 7; x++) for (int z = 5; z <= 10; z++) level.setBlock(cell(x, -1, z), Blocks.CALCITE.defaultBlockState(), 2);
		Husk obscured = husk(level, 3.5D, 6.5D);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(-3.0, 0.0, 3.5)), Direction.UP, 6.0F), TenebrisWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(0.2, 0.0, 3.0)), Direction.UP, 40.0F), TenebrisWaking.TURN, 3L);
		BloodPool wide = school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(3.5, 0.0, 6.5)), Direction.UP, 160.0F);
		wake(level, player, wide, TenebrisWaking.TURN, 3L);
		if (wide != null) BloodPools.current(level, wide).ifPresent(pool -> TenebrisWaking.touch(level, player, pool, obscured));
		floorPool(level, -3.0D, 7.0D, 40.0F, 0L, "pig");
	}

	/** Tenebris blood up a pale wall of quartz bricks and white concrete, gone to shade. */
	private static void tenebrisWall(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 5; y++) {
				level.setBlock(cell(x, y, 6), (x < 0 ? Blocks.QUARTZ_BRICKS : Blocks.WHITE_CONCRETE).defaultBlockState(), 2);
			}
		}
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(-2.0, 1.6, 6.0)), Direction.NORTH, 90.0F), TenebrisWaking.TURN, 3L);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(2.3, 2.4, 6.0)), Direction.NORTH, 30.0F), TenebrisWaking.TURN, 3L);
	}

	/**
	 * The player standing in their own wide pool gone to shade, seen from behind: its Veil hides them (they see themself
	 * through it, as a teammate would), held by a visit twice a second.
	 */
	private static void tenebrisHost(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		level.getServer().getCommands().performPrefixedCommand(source, "team add tenebris_review");
		level.getServer().getCommands().performPrefixedCommand(source, "team join tenebris_review @s");
		husk(level, -1.5D, 9.0D);
		BloodPool pool = school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(0.5, 0.0, 4.5)), Direction.UP, 120.0F);
		wake(level, player, pool, TenebrisWaking.TURN, 3L);
		SympathyService.visit(player, RandomSource.create(1L));
	}

	/** A middling Tenebris pool raising its dark field among three husks; the field takes all three. */
	private static void tenebrisField(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		husk(level, 2.5D, 6.0D);
		husk(level, -1.5D, 7.0D);
		husk(level, 1.0D, 8.0D);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(0.5, 0.0, 5.0)), Direction.UP, 40.0F), TenebrisWaking.FIELD, 5L);
	}

	/** A field close up, its ink climbing a husk and knotting across its eyes. */
	private static void tenebrisBlind(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		husk(level, 0.5D, 5.5D);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(1.8, 0.0, 6.5)), Direction.UP, 30.0F), TenebrisWaking.FIELD, 5L);
	}

	/** A wide Tenebris pool tearing shadows loose for the four husks round it; they pulse at ticks 20, 40 and 60 of the shot. */
	private static void tenebrisShadow(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		husk(level, 2.5D, 4.0D);
		husk(level, -1.5D, 6.5D);
		husk(level, 3.0D, 7.5D);
		husk(level, 0.5D, 8.0D);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(0.5, 0.0, 5.5)), Direction.UP, 80.0F), TenebrisWaking.SHADOW, 7L);
	}

	/** One shadow close up, leaping to a husk's face and clinging over its eyes; it pulses at ticks 20, 40 and 60. */
	private static void tenebrisEyes(ServerLevel level, ServerPlayer player) {
		clear(level, Blocks.SMOOTH_QUARTZ);
		husk(level, 0.5D, 5.5D);
		wake(level, player, school(level, player, EnumBloodTemper.TENEBRIS, at(new Vec3(1.5, 0.0, 4.5)), Direction.UP, 30.0F), TenebrisWaking.SHADOW, 9L);
	}

	/** Each staged skeleton looses an arrow at the eye. */
	private static void loose() {
		if (shotAt == null) return;
		for (Skeleton skeleton : SHOOTERS) {
			Vec3 from = skeleton.getEyePosition();
			Arrow arrow = new Arrow(EntityType.ARROW, skeleton.level());
			arrow.setOwner(skeleton);
			arrow.setPos(from.x, from.y, from.z);
			arrow.setDeltaMovement(shotAt.subtract(from).normalize().scale(1.6D));
			skeleton.level().addFreshEntity(arrow);
		}
	}

	/** A still skeleton holding a bow, standing at (x, z) on the floor. */
	private static Skeleton skeleton(ServerLevel level, double x, double z) {
		Skeleton skeleton = EntityType.SKELETON.create(level);
		if (skeleton == null) throw new IllegalStateException("no skeleton");
		skeleton.moveTo(row.getX() + x, row.getY(), row.getZ() + z, 135.0F, 0.0F);
		skeleton.setNoAi(true);
		skeleton.setPersistenceRequired();
		skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
		level.addFreshEntity(skeleton);
		return skeleton;
	}

	/** A still husk that is moved when it is pulled: its AI kept, every goal taken away. */
	private static Husk mover(ServerLevel level, double x, double z) {
		Husk husk = husk(level, x, z);
		husk.setNoAi(false);
		husk.goalSelector.removeAllGoals(goal -> true);
		husk.targetSelector.removeAllGoals(goal -> true);
		return husk;
	}

	/** {@code temper}'s blood credited to the player at {@code point}; null when no pool could lie there. */
	private static BloodPool school(ServerLevel level, ServerPlayer player, EnumBloodTemper temper, Vec3 point, Direction face, float ml) {
		var laid = BloodPools.spill(level, point, face, ml, BloodPool.mask(List.of(temper)), ResourceLocation.withDefaultNamespace("pig"), player);
		if (laid.isEmpty()) Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW refused a {} pool at {} facing {}", temper, point, face);
		return laid.orElse(null);
	}

	/** Sets the player's Temperament: wholly Flammeus at {@code flammeus}, nothing else. */
	private static void lean(ServerPlayer player, float flammeus) {
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper temper : EnumBloodTemper.values()) temperament.setTemperAlignment(temper, 0.0F);
		temperament.setTemperAlignment(EnumBloodTemper.FLAMMEUS, flammeus);
	}

	/** Flammeus blood credited to the player at {@code point}; null when no pool could lie there. */
	private static BloodPool flammeus(ServerLevel level, ServerPlayer player, Vec3 point, Direction face, float ml) {
		var laid = BloodPools.spill(level, point, face, ml, BloodPool.mask(List.of(EnumBloodTemper.FLAMMEUS)),
				ResourceLocation.withDefaultNamespace("pig"), player);
		if (laid.isEmpty()) Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW refused a Flammeus pool at {} facing {}", point, face);
		return laid.orElse(null);
	}

	private static void turn(ServerLevel level, ServerPlayer player, BloodPool pool) {
		wake(level, player, pool, FlammeusWaking.TURN, 3L);
	}

	/** Wakes {@code pool} as {@code reaction} for the player, as the engine would, and takes what it spent. */
	private static void wake(ServerLevel level, ServerPlayer player, BloodPool pool, WokenReaction reaction, long seed) {
		if (pool == null) return;
		var enemies = SympathyService.enemies(player, pool.anchor(), SympathyRules.REACH, SympathyRules.MAX_TARGETS);
		float spent = reaction.wake(new WokenReaction.Waking(level, player, pool, enemies, RandomSource.create(seed)));
		if (spent > 0.0F) BloodPools.take(level, pool, spent, BloodPools.Removal.WOKEN);
		Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW woke a {} mL pool for {} enemies, spent {}", pool.amount(), enemies.size(), spent);
	}

	/** A still husk standing at (x, z) on the floor. */
	private static Husk husk(ServerLevel level, double x, double z) {
		Husk husk = EntityType.HUSK.create(level);
		if (husk == null) throw new IllegalStateException("no husk");
		husk.moveTo(row.getX() + x, row.getY(), row.getZ() + z, 180.0F, 0.0F);
		// Facing the camera head and body, as it is sent at spawn: looks that sit on the face read the head's turn.
		husk.setYHeadRot(180.0F);
		husk.setYBodyRot(180.0F);
		husk.setNoAi(true);
		husk.setPersistenceRequired();
		level.addFreshEntity(husk);
		return husk;
	}

	// ── Laying pools ──

	private static void floorPool(ServerLevel level, double x, double z, float ml, long ageTicks, String kind) {
		pool(level, new Vec3(row.getX() + x, row.getY(), row.getZ() + z), Direction.UP, ml, ageTicks, kind);
	}

	private static void wallPool(ServerLevel level, double x, double y, float ml) {
		pool(level, new Vec3(row.getX() + x, row.getY() + y, row.getZ() + 6.0D), Direction.NORTH, ml, 0L, "pig");
	}

	private static void ceilingPool(ServerLevel level, double x, double z, float ml) {
		pool(level, new Vec3(row.getX() + x, row.getY() + 2.0D, row.getZ() + z), Direction.DOWN, ml, 0L, "pig");
	}

	private static void pool(ServerLevel level, Vec3 point, Direction face, float ml, long ageTicks, String kind) {
		ResourceLocation source = ResourceLocation.withDefaultNamespace(kind);
		var laid = BloodPools.spill(level, point, face, ml, 0, source, null);
		if (laid.isEmpty()) {
			Hemomancy.LOGGER.info("GROUND_BLOOD_REVIEW refused a pool at {} facing {}", point, face);
			return;
		}
		if (ageTicks > 0L) BloodPools.rewet(level, laid.get(), level.getGameTime() - ageTicks);
	}

	private static BlockPos cell(int x, int y, int z) {
		return row.offset(x, y, z);
	}

	private static Vec3 at(Vec3 offset) {
		return new Vec3(row.getX() + offset.x, row.getY() + offset.y, row.getZ() + offset.z);
	}
}
