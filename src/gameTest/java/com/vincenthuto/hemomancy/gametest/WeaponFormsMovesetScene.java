package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleMode;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Input;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Shot;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Target;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Weapon forms in the moveset (the owner's design of 2026-11-28): for each Temper the Staff flicked into its form with G
 * mid-fight, the form cell on the HUD, each form's finisher landing on a body that carries its Temper's state, the form
 * cell dimmed with its reason (no form learned; Mortem before the Sickle, unnamed), the radial's inner ring opening the
 * grip and taking the weapon grip back, a cell hand conjured, turned and let go from the inner ring, and Hematic Hewing
 * at Degree 1. Every flick is a real G press and every finisher the form's own heavy use, pressed as a hand would.
 * {@code -PmovesetOnly=forms} runs only these.
 */
public final class WeaponFormsMovesetScene implements MovesetTuningScene {
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 CLOSE = new Vec3(0.5, 0, 3.0);
	private static final Vec3 CLOSE_CHEST = CLOSE.add(0, 1.2, 0);
	private static final Vec3 MID = new Vec3(0.5, 0, 6.5);
	private static final Vec3 MID_CHEST = MID.add(0, 1.2, 0);
	/** The Temper each form belongs to, by its conjure memory, in the order the eight are shown. */
	private static final List<String> FORMS = List.of("conjure_blade", "conjure_torch", "conjure_flail", "conjure_axe",
			"conjure_crossbow", "conjure_spear", "conjure_sickle", "conjure_claws");
	/** The finisher's body, set by its scene on the server; and whether the finisher has spent its state (latched). */
	private static volatile int body = -1;
	private static volatile boolean spent;
	private static volatile float bodyHealth;

	@Override
	public String name() {
		return "forms";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// ── Each Temper's form flicked out with G mid-fight, a swing on the way, from the side with the HUD's form cell ──
		for (String form : FORMS) {
			String word = form.substring("conjure_".length());
			shots.add(new Shot("forms-flick-" + word + "-third-person", form, StaffGrip.WEAPON, true, STAND, CLOSE_CHEST, Input.NONE,
					mc -> formIs(mc, form) && MovesetTuningClient.waited(9), 0, 2, (level, player) -> {
						fight(level, player, form);
						MovesetTuningClient.sideViewAt(7);
						MovesetTuningClient.script((mc, tick) -> {
							if (tick == 1) MovesetTuningClient.pressFlick();
							if (tick == 5) MovesetTuningClient.clickAttack(mc);
						});
					}));
		}
		// The HUD with a form out, in first person: the weapon in the form cell, the finisher named under the heavy.
		shots.add(new Shot("forms-hud-out-blade", "conjure_blade", StaffGrip.WEAPON, false, STAND, CLOSE_CHEST, Input.NONE,
				mc -> formIs(mc, "conjure_blade") && MovesetTuningClient.waited(16), 0, 1, (level, player) -> {
					fight(level, player, "conjure_blade");
					MovesetTuningClient.script((mc, tick) -> {
						if (tick == 1) MovesetTuningClient.pressFlick();
					});
				}));
		shots.add(new Shot("forms-hud-out-spear", "conjure_spear", StaffGrip.WEAPON, false, STAND, CLOSE_CHEST, Input.NONE,
				mc -> formIs(mc, "conjure_spear") && MovesetTuningClient.waited(16), 0, 1, (level, player) -> {
					fight(level, player, "conjure_spear");
					MovesetTuningClient.script((mc, tick) -> {
						if (tick == 1) MovesetTuningClient.pressFlick();
					});
				}));
		// ── The form cell dimmed with its reason ──
		shots.add(hud("forms-hud-unlearned-blade", "conjure_blade", "flick_graft_blade"));
		// Two and three reasons at once, each read in full (BM-154): a form out names its finisher under the heavy beside
		// the movement's own reason; caught in the flick's lockout, the form's "reshaping" joins the guard's and the heavy's.
		shots.add(new Shot("forms-hud-two-reasons-crossbow", "conjure_crossbow", StaffGrip.WEAPON, false, STAND, CLOSE_CHEST,
				Input.NONE, mc -> formIs(mc, "conjure_crossbow") && !FormFlick.readiness(mc.player).cooling()
						&& MovesetTuningClient.waited(16), 0, 1, (level, player) -> {
					fight(level, player, "conjure_crossbow");
					MovesetTuningClient.script((mc, tick) -> {
						if (tick == 1) MovesetTuningClient.pressFlick();
					});
				}));
		for (String form : List.of("conjure_blade", "conjure_axe", "conjure_spear")) {
			shots.add(new Shot("forms-hud-three-reasons-" + form.substring("conjure_".length()), form, StaffGrip.WEAPON, false,
					STAND, CLOSE_CHEST, Input.NONE, mc -> formIs(mc, form) && FormFlick.readiness(mc.player).cooling()
							&& MovesetTuningClient.waited(15), 0, 1, (level, player) -> {
						fight(level, player, form);
						// G waits out the last shot's lockout, so this flick is the one the cell is caught cooling from.
						MovesetTuningClient.script((mc, tick) -> {
							if (tick == 12) MovesetTuningClient.pressFlick();
						});
					}));
		}
		shots.add(hud("forms-hud-mortem-veiled", "conjure_sickle", FormFlickRules.VEILED));
		shots.add(hud("forms-hud-plain-no-temper", null, FormFlickRules.NO_TEMPER));
		// The lockout swept on the cell just after a flick back.
		shots.add(new Shot("forms-hud-lockout", "conjure_axe", StaffGrip.WEAPON, false, STAND, CLOSE_CHEST, Input.NONE,
				mc -> !Moveset.formOut(mc.player) && FormFlick.readiness(mc.player).cooling() && MovesetTuningClient.waited(16), 0, 1,
				(level, player) -> {
					fight(level, player, "conjure_axe");
					MovesetTuningClient.script((mc, tick) -> {
						if (tick == 1) MovesetTuningClient.pressFlick();
						if (tick == 15) MovesetTuningClient.pressFlick();
					});
				}));
		// ── The finishers ──
		// G waits out the last shot's flick lockout before it presses.
		shots.add(finisher("forms-finisher-blade-rupture", "conjure_blade", CLOSE_CHEST, 42, (level, player) -> {
			Husk husk = body(level, CLOSE, 180.0F);
			if (husk == null) return;
			SchoolStates.apply(player, husk, SchoolState.PRESSURE, SchoolState.PRESSURE.duration);
			SchoolStates.setLevels(husk, SchoolState.PRESSURE, SchoolStateRules.FINISHER_LEVELS);
			watch(husk, b -> !SchoolStates.has(b, SchoolState.PRESSURE));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 12) MovesetTuningClient.pressFlick();
				// The unleash (the heavy), then the full-charge hit: the rupture is the unleash's finisher (BM-151).
				if (tick == 18) MovesetTuningClient.use(mc, true);
				if (tick == 20) MovesetTuningClient.use(mc, false);
				if (tick == 40) MovesetTuningClient.clickAttack(mc);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.PRESSURE));
			});
		}));
		shots.add(finisher("forms-finisher-torch-flare", "conjure_torch", CLOSE_CHEST, 8, (level, player) -> {
			Husk husk = body(level, new Vec3(0.5, 0, 3.5), 180.0F);
			if (husk == null) return;
			SchoolStates.apply(player, husk, SchoolState.SEARING, 80);
			watch(husk, b -> !SchoolStates.has(b, SchoolState.SEARING));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 5) MovesetTuningClient.use(mc, true);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.SEARING));
			});
		}));
		shots.add(finisher("forms-finisher-flail-shatter", "conjure_flail", MID_CHEST, 8, (level, player) -> {
			Husk husk = body(level, MID, 180.0F);
			if (husk == null) return;
			SchoolStates.apply(player, husk, SchoolState.RIME, SchoolState.RIME.duration);
			SchoolStates.setLevels(husk, SchoolState.RIME, SchoolStateRules.FINISHER_LEVELS);
			watch(husk, b -> !SchoolStates.has(b, SchoolState.RIME));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 5) MovesetTuningClient.use(mc, true);
				if (tick == 70) MovesetTuningClient.use(mc, false);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.RIME));
			});
		}));
		shots.add(finisher("forms-finisher-axe-rip", "conjure_axe", CLOSE_CHEST, 30, (level, player) -> {
			Husk husk = body(level, CLOSE, 180.0F);
			if (husk == null) return;
			for (int i = 0; i < 3; i++) LodgedNeedles.lodge(player, husk, null);
			watch(husk, b -> LodgedNeedles.count(b) == 0);
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 5) MovesetTuningClient.use(mc, true);
				if (tick == 7) MovesetTuningClient.use(mc, false);
				if (tick == 28) MovesetTuningClient.clickAttack(mc);
				poll(mc, b -> LodgedNeedles.count(b) == 0);
			});
		}));
		shots.add(finisher("forms-finisher-crossbow-chain", "conjure_crossbow", MID_CHEST, 8, (level, player) -> {
			Husk primary = body(level, MID, 180.0F);
			if (primary == null) return;
			SchoolStates.apply(player, primary, SchoolState.DISRUPTED, 0, 2);
			// Two charged bodies to run on along and two plain ones beyond them.
			Husk left = body(level, new Vec3(-3.0, 0, 7.5), 180.0F), right = body(level, new Vec3(4.0, 0, 7.5), 180.0F);
			Husk farLeft = body(level, new Vec3(-6.5, 0, 8.5), 180.0F), farRight = body(level, new Vec3(7.5, 0, 8.5), 180.0F);
			if (left != null) SchoolStates.apply(player, left, SchoolState.DISRUPTED, 0, 1);
			if (right != null) SchoolStates.apply(player, right, SchoolState.DISRUPTED, 0, 1);
			MovesetTuningClient.sceneMobs(ids(primary, left, right, farLeft, farRight));
			watch(primary, b -> !SchoolStates.has(b, SchoolState.DISRUPTED));
			// From behind the caster's left and above, so the bolt's line and every hop are in one frame.
			MovesetTuningClient.camera(new Vec3(-4.5, 4.0, -2.5), new Vec3(1.0, 0.4, 6.5));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 5) MovesetTuningClient.use(mc, true);
				if (tick == 36) MovesetTuningClient.use(mc, false);
				if (tick == 40) {
					MovesetTuningClient.use(mc, true);
				}
				if (tick == 42) MovesetTuningClient.use(mc, false);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.DISRUPTED));
			});
		}));
		// A lunge from standing carries about three blocks, so the lit bodies stand inside that and the plain one past it.
		shots.add(finisher("forms-finisher-spear-pierce", "conjure_spear", new Vec3(0.5, 1.4, 7.0), 8, (level, player) -> {
			Husk lit = body(level, new Vec3(0.5, 0, 2.2), 180.0F);
			Husk second = body(level, new Vec3(0.5, 0, 3.6), 180.0F);
			Husk plain = body(level, new Vec3(0.5, 0, 5.6), 180.0F);
			if (lit == null) return;
			SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, 200);
			if (second != null) SchoolStates.apply(player, second, SchoolState.ILLUMINATED, 200);
			MovesetTuningClient.sceneMobs(ids(lit, second, plain));
			watch(lit, b -> !SchoolStates.has(b, SchoolState.ILLUMINATED));
			MovesetTuningClient.frame(new Vec3(0.5, 0.8, 3.0), 6.0D);
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 5) MovesetTuningClient.use(mc, true);
				if (tick == 22) MovesetTuningClient.use(mc, false);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.ILLUMINATED));
			});
		}));
		shots.add(finisher("forms-finisher-sickle-drain", "conjure_sickle", MID_CHEST, 10, (level, player) -> {
			Husk husk = body(level, MID, 180.0F);
			if (husk == null) return;
			SchoolStates.apply(player, husk, SchoolState.NECROSIS, 200);
			if (SchoolStates.has(husk, SchoolState.NECROSIS)) SchoolStates.data(husk).get(SchoolState.NECROSIS).stored = 5.0F;
			watch(husk, b -> !SchoolStates.has(b, SchoolState.NECROSIS));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 3) MovesetTuningClient.onServer(mc, WeaponFormsMovesetScene::hookMode);
				if (tick == 8) MovesetTuningClient.use(mc, true);
				if (tick == 10) MovesetTuningClient.use(mc, false);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.NECROSIS));
			});
		}));
		// The claws from behind: the body turned away, Obscured, raked in the back.
		shots.add(finisher("forms-finisher-claws-blindside", "conjure_claws", new Vec3(0.5, 1.2, 2.6), 26, (level, player) -> {
			Husk husk = body(level, new Vec3(0.5, 0, 2.6), 0.0F);
			if (husk == null) return;
			SchoolStates.apply(player, husk, SchoolState.OBSCURED, 200);
			watch(husk, b -> !SchoolStates.has(b, SchoolState.OBSCURED));
			MovesetTuningClient.script((mc, tick) -> {
				if (tick == 1) MovesetTuningClient.pressFlick();
				if (tick == 24) MovesetTuningClient.clickAttack(mc);
				poll(mc, b -> !SchoolStates.has(b, SchoolState.OBSCURED));
			});
		}));
		// ── The radial's inner ring: open grip and back; a cell hand conjured, turned and let go ──
		shots.add(radial("forms-radial-projection-hover", StaffGrip.WEAPON, null, false, Input.RADIAL, "blood_projection",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-radial-projection-picked", StaffGrip.WEAPON, null, false, Input.RADIAL_PICK, "blood_projection",
				mc -> mc.screen == null && Moveset.focused(mc.player) && Moveset.grip(mc.player) == StaffGrip.OPEN
						&& MovesetTuningClient.waited(20)));
		shots.add(radial("forms-radial-staff-hover-open", StaffGrip.OPEN, null, false, Input.RADIAL, "conjure_staff",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-radial-staff-picked-weapon", StaffGrip.OPEN, null, false, Input.RADIAL_PICK, "conjure_staff",
				mc -> mc.screen == null && Moveset.focused(mc.player) && Moveset.grip(mc.player) == StaffGrip.WEAPON
						&& MovesetTuningClient.waited(20)));
		shots.add(radial("forms-radial-staff-hover-weapon", StaffGrip.WEAPON, null, false, Input.RADIAL, "conjure_staff",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-radial-staff-picked-dismissed", StaffGrip.WEAPON, null, false, Input.RADIAL_PICK, "conjure_staff",
				mc -> mc.screen == null && mc.player.getMainHandItem().isEmpty() && MovesetTuningClient.waited(20)));
		shots.add(radial("forms-cell-hover-empty", StaffGrip.WEAPON, null, true, Input.RADIAL, "blood_projection",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-cell-conjured", StaffGrip.WEAPON, null, true, Input.RADIAL_PICK, "blood_projection",
				mc -> mc.screen == null && mc.player.getMainHandItem().is(ItemInit.blood_projection.get()) && MovesetTuningClient.waited(20)));
		shots.add(radial("forms-cell-hover-swap", StaffGrip.WEAPON, Verb.PROJECT, true, Input.RADIAL, "blood_absorption",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-cell-swapped", StaffGrip.WEAPON, Verb.PROJECT, true, Input.RADIAL_PICK, "blood_absorption",
				mc -> mc.screen == null && mc.player.getMainHandItem().is(ItemInit.blood_absorption.get()) && MovesetTuningClient.waited(20)));
		shots.add(radial("forms-cell-hover-dismiss", StaffGrip.WEAPON, Verb.ABSORB, true, Input.RADIAL, "blood_absorption",
				mc -> MovesetTuningClient.pointedFor(3) && MovesetTuningClient.radialHovering(mc)));
		shots.add(radial("forms-cell-dismissed", StaffGrip.WEAPON, Verb.ABSORB, true, Input.RADIAL_PICK, "blood_absorption",
				mc -> mc.screen == null && mc.player.getMainHandItem().isEmpty() && MovesetTuningClient.waited(20)));
		// ── Hematic Hewing at Degree 1: the Staff open, Hewing selected, Projection held on a stone wall ──
		BiConsumer<ServerLevel, ServerPlayer> hewWall = WeaponFormsMovesetScene::hewScene;
		shots.add(new Shot("forms-hewing-degree-one", null, StaffGrip.OPEN, false, STAND, new Vec3(0.5, 1.2, 3.0), Input.HOLD_USE,
				mc -> MovesetTuningClient.channelling(mc, Verb.PROJECT, 30), 0, 2, hewWall));
		shots.add(new Shot("forms-hewing-degree-one-third-person", null, StaffGrip.OPEN, true, STAND, new Vec3(0.5, 1.2, 3.0),
				Input.HOLD_USE, mc -> MovesetTuningClient.channelling(mc, Verb.PROJECT, 40), 0, 2, hewWall));
		return List.copyOf(shots);
	}

	// ── Shots ──

	private static Shot hud(String name, String family, String reason) {
		return new Shot(name, family, StaffGrip.WEAPON, false, STAND, CLOSE_CHEST, Input.NONE, mc -> {
			MoveReadiness readiness = FormFlick.readiness(mc.player);
			return !readiness.ready() && reason.equals(readiness.reason()) && MovesetTuningClient.waited(10);
		}, 2, 1, (level, player) -> {
			fight(level, player, null);
			if (family != null) forget(player, family);
			Hemomancy.LOGGER.info("MOVESET_REVIEW {} expects the form cell's reason {}", name, reason);
		});
	}

	private static Shot finisher(String name, String form, Vec3 aim, int sideView, BiConsumer<ServerLevel, ServerPlayer> scene) {
		return new Shot(name + "-third-person", form, StaffGrip.WEAPON, true, STAND, aim, Input.NONE, mc -> spent, 0, 3,
				(level, player) -> {
					spent = false;
					body = -1;
					MovesetTuningClient.learnAll(player, List.of(form));
					MovesetTuningClient.sideViewAt(sideView);
					scene.accept(level, player);
				});
	}

	private static Shot radial(String name, StaffGrip grip, Verb cellHand, boolean bare, Input input, String slice,
			Predicate<Minecraft> ready) {
		return new Shot(name, null, grip, false, STAND, CLOSE_CHEST, input, ready, 0, 1, (level, player) -> {
			MovesetTuningClient.learnAll(player, List.of("conjure_staff"));
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
			if (!equipped.contains("conjure_staff")) equipped.add("conjure_staff");
			known.setEquippedManipNames(equipped);
			if (bare) MovesetTuningClient.bareHand(cellHand);
		}, Target.inner(slice));
	}

	// ── Scenes, on the server ──

	/** A still husk to strike close ahead, one that wanders on the right, and {@code form} known. */
	private static void fight(ServerLevel level, ServerPlayer player, String form) {
		Husk still = MovesetTuningClient.husk(level, CLOSE, true);
		Husk wanderer = MovesetTuningClient.husk(level, new Vec3(4.5, 0, 6.5), false);
		if (wanderer != null) wanderer.setTarget(player);
		MovesetTuningClient.sceneMobs(ids(still, wanderer));
		if (form != null) MovesetTuningClient.learnAll(player, List.of(form));
	}

	/** A still husk at {@code offset} facing {@code yaw} (180 faces the player), the finisher's watched body. */
	private static Husk body(ServerLevel level, Vec3 offset, float yaw) {
		Husk husk = MovesetTuningClient.husk(level, offset, true);
		if (husk == null) return null;
		husk.setYRot(yaw);
		husk.setYHeadRot(yaw);
		husk.setYBodyRot(yaw);
		husk.yRotO = yaw;
		husk.yBodyRotO = yaw;
		husk.yHeadRotO = yaw;
		MovesetTuningClient.sceneMobs(husk.getId());
		return husk;
	}

	private static void watch(Husk husk, Predicate<LivingEntity> spentNow) {
		body = husk.getId();
		bodyHealth = husk.getHealth();
		Hemomancy.LOGGER.info("MOVESET_REVIEW forms finisher body {} spent={} before the use", husk.getId(), spentNow.test(husk));
	}

	/** Latches {@link #spent} once the watched body no longer carries what the finisher spends (read on the server). */
	private static void poll(Minecraft mc, Predicate<LivingEntity> spentNow) {
		if (spent || body < 0) return;
		int id = body;
		MovesetTuningClient.onServer(mc, player -> {
			if (spent || !(player.serverLevel().getEntity(id) instanceof LivingEntity watched)) return;
			if (!spentNow.test(watched)) return;
			spent = true;
			Hemomancy.LOGGER.info("MOVESET_REVIEW forms finisher spent on body {}: health {} -> {}, caster health {}", id,
					bodyHealth, watched.getHealth(), player.getHealth());
		});
	}

	/** The Sickle in hand turned to its Blood Hook, and the caster hurt so the drain shows on the hearts. */
	private static void hookMode(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		if (!(held.getItem() instanceof LivingSickleItem)) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW forms the Sickle was not in hand: {}", held);
			return;
		}
		CompoundTag tag = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		tag.putString(LivingSickleItem.MODE_KEY, LivingSickleMode.BLOOD_HOOK.name());
		held.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.setHealth(8.0F);
	}

	/** {@code id} no longer known (an unlearned form). */
	private static void forget(ServerPlayer player, String id) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().keySet().removeIf(had -> had != null && id.equals(had.getName()));
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	/** A stone wall three ahead, Hewing known and selected, and the player at Degree 1. */
	private static void hewScene(ServerLevel level, ServerPlayer player) {
		for (int x = -2; x <= 2; x++)
			for (int y = 0; y <= 3; y++)
				for (int z = 3; z <= 6; z++)
					level.setBlock(BlockPos.containing(MovesetTuningClient.at(new Vec3(x + 0.5, y, z))), Blocks.STONE.defaultBlockState(), 2);
		MovesetTuningClient.learnAll(player, List.of("hematic_hewing"));
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(1);
		MovesetTuningClient.select("hematic_hewing");
		Hemomancy.LOGGER.info("MOVESET_REVIEW forms hewing at Degree {}",
				HemoCapabilityAccess.getInitiatoryDegree(player).getDegreeNumber());
	}

	// ── What a shot waits on ──

	private static boolean formIs(Minecraft mc, String form) {
		return Moveset.formOut(mc.player) && form.equals(LivingStaffWeaponFormHelper.currentFormName(mc.player.getMainHandItem()));
	}

	private static int[] ids(LivingEntity... entities) {
		return java.util.Arrays.stream(entities).filter(java.util.Objects::nonNull).mapToInt(LivingEntity::getId).toArray();
	}
}
