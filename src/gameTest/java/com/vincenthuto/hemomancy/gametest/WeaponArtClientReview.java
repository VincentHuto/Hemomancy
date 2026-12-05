package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleFlame;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleForm;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * With hemomancy.weaponArtReview, stills of weapon arts (2026-11-30): the People's Steeple on large item displays as a
 * greatsword, half drawn out, as a sword-spear and burning; a patch of its ground flame; the Living Axe tame, half
 * unleashed and unleashed; then the player itself in third person mid-swing (the trail) and two-handed, and in first
 * person. Shots go to build/weapon-art-review/screenshots. Run with weaponArtReviewClient; drop
 * {"op":"create","name":"WeaponArtReview","seed":"1"} after startup. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WeaponArtClientReview {
	private static final int SHOT = 40, SETTLE = 30;
	private static final float DISPLAY_SCALE = 1.6F;
	private static final float BODY_TURN = 40F;
	private static final List<Shot> SHOTS = new ArrayList<>();
	/** Shots whose move is cued straight onto the client (as the server's cue would), so any link of a chain is shown. */
	private static final java.util.Map<String, com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove> CUED =
			new java.util.HashMap<>();
	private static int ticks;
	private static BlockPos origin;

	/** A still: where the camera stands and looks, the camera mode, and what to do to the player first. */
	private record Shot(String name, double[] eye, double[] at, CameraType camera, Consumer<ServerPlayer> setUp,
			int pressAt) {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean("hemomancy.weaponArtReview")) return;
		var mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("weapon-art-review")) return;
		if (mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		var server = mc.getSingleplayerServer();
		if (++ticks == 40) server.execute(() -> build(server, mc.player.getUUID()));
		if (ticks < 100 || origin == null) return;
		int t = ticks - 100, index = t / SHOT, local = t % SHOT;
		if (index >= SHOTS.size()) {
			if (local == 0) {
				Hemomancy.LOGGER.info("WEAPON_ART_REVIEW captured {}", SHOTS.size());
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.stop();
			}
			return;
		}
		Shot shot = SHOTS.get(index);
		if (shot.name().endsWith("three-quarter") || shot.name().endsWith("-side")) {
			// The body turned a little from the camera, the head still on it, so the near side shows; a side shot turns it
			// square to the camera.
			mc.player.yBodyRot = mc.player.getYRot() + (shot.name().endsWith("-side") ? 90F : BODY_TURN);
			mc.player.yBodyRotO = mc.player.yBodyRot;
		}
		if (local == 0) {
			mc.options.hideGui = shot.camera() != CameraType.FIRST_PERSON;
			mc.options.setCameraType(shot.camera());
			look(server, mc, shot);
		}
		if (shot.name().contains("heavy-held")) {
			// The heavy's wind-up held on the use key, as a player holds it, filled most of the way at the still.
			if (local == SETTLE - 25) mc.options.keyUse.setDown(true);
			if (local == SETTLE + 1) mc.options.keyUse.setDown(false);
		}
		if (shot.name().endsWith("heavy-auto")) {
			// Held past full charge from tick 3, so the cleave fires by itself near tick 33; a frame every tick round
			// it shows whether the pose carries from the hold into the strike without a drop.
			if (local == 3) mc.options.keyUse.setDown(true);
			if (local == SHOT - 1) mc.options.keyUse.setDown(false);
			if (local >= 29 && local <= SHOT - 1) {
				Screenshot.grab(mc.gameDirectory, "weapon-art-" + String.format("%02d", index) + "-" + shot.name() + "-t"
						+ local + ".png", mc.getMainRenderTarget(), message -> {});
			}
		}
		if (shot.name().contains("-burst")) {
			// A move frame by frame: the spin follows three pokes, each pressed as the last one ends; the charge is a
			// full heavy released at tick 26.
			var uuid = mc.player.getUUID();
			boolean spin = shot.name().contains("spin");
			boolean charge = shot.name().contains("charge");
			if (!charge && (spin ? local == 2 || local == 11 || local == 20 || local == 29 : local == 26)) {
				server.execute(() -> WeaponArtService.press(server.getPlayerList().getPlayer(uuid)));
			}
			if (charge && local == 26) {
				server.execute(() -> {
					var player = server.getPlayerList().getPlayer(uuid);
					WeaponArtService.beginHold(player, false);
					WeaponArtService.releaseHold(player, 25);
				});
			}
			if (local >= 26 && local <= SHOT - 1 && local != SETTLE) {
				Screenshot.grab(mc.gameDirectory, "weapon-art-" + String.format("%02d", index) + "-" + shot.name() + "-t"
						+ local + ".png", mc.getMainRenderTarget(), message -> {});
			}
		}
		if (shot.name().endsWith("heavy-strike") && local == SETTLE - 5) {
			var uuid = mc.player.getUUID();
			server.execute(() -> {
				var player = server.getPlayerList().getPlayer(uuid);
				WeaponArtService.beginHold(player, false);
				WeaponArtService.releaseHold(player, 30);
			});
		}
		if (shot.name().contains("off-rake") && local == shot.pressAt() + 8) {
			var uuid = mc.player.getUUID();
			server.execute(() -> WeaponArtService.press(server.getPlayerList().getPlayer(uuid)));
		}
		var cued = CUED.get(shot.name());
		if (cued != null && local == SETTLE - cued.windup() - 1 && mc.level != null) {
			// Started this tick, so the still lands a tick past the move's contact.
			com.vincenthuto.hemomancy.client.player.WeaponArtClientState.accept(
					new com.vincenthuto.hemomancy.common.network.weaponart.WeaponArtCuePacket(mc.player.getId(), cued.id(),
							mc.level.getGameTime(), 0, 1.0F));
		}
		if (shot.pressAt() >= 0 && local == shot.pressAt()) {
			var uuid = mc.player.getUUID();
			server.execute(() -> WeaponArtService.press(server.getPlayerList().getPlayer(uuid)));
		}
		if (local == SETTLE) {
			Screenshot.grab(mc.gameDirectory, "weapon-art-" + String.format("%02d", index) + "-" + shot.name() + ".png",
					mc.getMainRenderTarget(), message -> {});
			Hemomancy.LOGGER.info("WEAPON_ART_REVIEW captured {}", shot.name());
		}
	}

	private static void build(MinecraftServer server, java.util.UUID uuid) {
		var player = server.getPlayerList().getPlayer(uuid);
		var level = player.serverLevel();
		BlockPos base = player.blockPosition().offset(0, 0, 6);
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear",
				"gamerule doMobSpawning false"})
			server.getCommands().performPrefixedCommand(source, cmd);
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-12, -1, -8), base.offset(12, 8, 8)))
			level.setBlock(pos, pos.getY() < base.getY() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-12, 0, 4), base.offset(12, 6, 4)))
			level.setBlock(pos, Blocks.GRAY_CONCRETE.defaultBlockState(), 2);

		double y = base.getY(), z = base.getZ() + 2.5, x = base.getX();
		long now = level.getGameTime();
		stand(level, x - 7.5, y, z, steeple(SteepleForm.GREATSWORD));
		stand(level, x - 5.0, y, z, steeple(SteepleForm.SPEAR));
		stand(level, x - 2.5, y, z, steeple(SteepleForm.SPEAR));
		stand(level, x, y, z, lit(steeple(SteepleForm.GREATSWORD), now));
		stand(level, x + 3.0, y, z, axe(false));
		stand(level, x + 5.5, y, z, axe(true));
		stand(level, x + 8.0, y, z, axe(true));
		double eyeZ = z - 4.6;

		SHOTS.add(new Shot("steeple-greatsword", new double[]{x - 7.5, y + 1.7, eyeZ}, new double[]{x - 7.5, y + 1.6, z},
				CameraType.FIRST_PERSON, p -> spectate(p), -1));
		// The second stand's hilt is stamped as having started to draw out half a change before the still.
		SHOTS.add(new Shot("steeple-mid-extend", new double[]{x - 5.0, y + 1.5, eyeZ}, new double[]{x - 5.0, y + 1.2, z},
				CameraType.FIRST_PERSON, p -> {
					spectate(p);
					restamp(p.serverLevel(), x - 5.0, z, 6);
				}, -1));
		SHOTS.add(new Shot("steeple-spear", new double[]{x - 2.5, y + 1.5, eyeZ}, new double[]{x - 2.5, y + 1.2, z},
				CameraType.FIRST_PERSON, p -> spectate(p), -1));
		SHOTS.add(new Shot("steeple-lit", new double[]{x, y + 1.7, eyeZ + 1.2}, new double[]{x, y + 1.7, z},
				CameraType.FIRST_PERSON, p -> spectate(p), -1));
		SHOTS.add(new Shot("ground-flame", new double[]{x - 1.5, y + 2.2, z - 4.0}, new double[]{x - 1.5, y + 0.2, z - 1.0},
				CameraType.FIRST_PERSON, p -> {
					spectate(p);
					PurifyingFlameEntity flame = EntityInit.purifying_flame.get().create(p.serverLevel());
					flame.moveTo(x - 1.5, y, z - 1.0);
					p.serverLevel().addFreshEntity(flame);
				}, -1));
		SHOTS.add(new Shot("axe-tame", new double[]{x + 3.0, y + 1.5, eyeZ}, new double[]{x + 3.0, y + 1.3, z},
				CameraType.FIRST_PERSON, p -> spectate(p), -1));
		SHOTS.add(new Shot("axe-mid-unleash", new double[]{x + 5.5, y + 1.5, eyeZ}, new double[]{x + 5.5, y + 1.3, z},
				CameraType.FIRST_PERSON, p -> {
					spectate(p);
					restamp(p.serverLevel(), x + 5.5, z, 5);
				}, -1));
		SHOTS.add(new Shot("axe-unleashed", new double[]{x + 8.0, y + 1.5, eyeZ}, new double[]{x + 8.0, y + 1.3, z},
				CameraType.FIRST_PERSON, p -> spectate(p), -1));

		// The player in the open, seen from the front: the spear held two-handed, then a burning greatsword mid-cut.
		double[] spot = {x, y, z - 3.0};
		SHOTS.add(new Shot("player-spear-two-handed", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, steeple(SteepleForm.SPEAR), new ItemStack(Items.SHIELD)), -1));
		SHOTS.add(new Shot("player-spear-three-quarter", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-axe-three-quarter", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, axe(true), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-axe-two-handed", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, axe(true), new ItemStack(Items.SHIELD)), -1));
		SHOTS.add(new Shot("player-spear-poke", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), SETTLE - 4));
		SHOTS.add(new Shot("player-greatsword-shield", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, steeple(SteepleForm.GREATSWORD), new ItemStack(Items.SHIELD)), -1));
		SHOTS.add(new Shot("player-greatsword-heavy-held", spot, new double[]{x, y + 1.0, z - 6.0},
				CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.GREATSWORD), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-greatsword-heavy-held-three-quarter", spot, new double[]{x, y + 1.0, z - 6.0},
				CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.GREATSWORD), ItemStack.EMPTY), -1));
		// Facing the stands so the camera behind stands in the open.
		SHOTS.add(new Shot("player-greatsword-heavy-held-back", spot, new double[]{x, y + 1.0, z + 3.0},
				CameraType.THIRD_PERSON_BACK, p -> hold(p, steeple(SteepleForm.GREATSWORD), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-greatsword-heavy-auto", spot, new double[]{x + 6.0, y + 1.0, z - 3.0},
				CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.GREATSWORD), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-greatsword-heavy-strike", spot, new double[]{x, y + 1.0, z - 6.0},
				CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.GREATSWORD), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("player-lit-cut-trail", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, lit(steeple(SteepleForm.GREATSWORD), p.level().getGameTime()), ItemStack.EMPTY), SETTLE - 9));
		SHOTS.add(new Shot("player-axe-sweep-trail", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, axe(true), ItemStack.EMPTY), SETTLE - 9));
		SHOTS.add(new Shot("first-person-greatsword", spot, new double[]{x, y + 1.4, z - 8.0}, CameraType.FIRST_PERSON,
				p -> hold(p, lit(steeple(SteepleForm.GREATSWORD), p.level().getGameTime()), new ItemStack(Items.SHIELD)), -1));
		SHOTS.add(new Shot("first-person-spear", spot, new double[]{x, y + 1.4, z - 8.0}, CameraType.FIRST_PERSON,
				p -> hold(p, steeple(SteepleForm.SPEAR), new ItemStack(Items.SHIELD)), -1));
		SHOTS.add(new Shot("first-person-axe-tame", spot, new double[]{x, y + 1.4, z - 8.0}, CameraType.FIRST_PERSON,
				p -> hold(p, axe(false), ItemStack.EMPTY), -1));
		SHOTS.add(new Shot("first-person-axe-unleashed", spot, new double[]{x, y + 1.4, z - 8.0}, CameraType.FIRST_PERSON,
				p -> hold(p, axe(true), ItemStack.EMPTY), -1));
		// The sword-spear's moves in third person, frame by frame, from the front and from a three-quarter turn.
		for (String move : new String[]{"poke", "spin", "charge"}) {
			SHOTS.add(new Shot("spear-" + move + "-burst", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
					p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), -1));
			SHOTS.add(new Shot("spear-" + move + "-burst-three-quarter", spot, new double[]{x, y + 1.0, z - 6.0},
					CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), -1));
			SHOTS.add(new Shot("spear-" + move + "-burst-side", spot, new double[]{x, y + 1.0, z - 6.0},
					CameraType.THIRD_PERSON_FRONT, p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), -1));
			// From straight above (the player looks down, the camera behind sits over the head): which way the point lies.
			SHOTS.add(new Shot("spear-" + move + "-burst-top", spot, new double[]{x, y + 1.0, z - 6.0},
					CameraType.THIRD_PERSON_BACK, p -> hold(p, steeple(SteepleForm.SPEAR), ItemStack.EMPTY), -1));
		}
		// Stage 2 (2026-11-30): every Living form at rest, mid-swing and in first person; the Claws over a shield.
		String[] forms = {"living_blade", "living_spear", "living_torch", "living_flail", "living_sickle", "living_baghnakh"};
		for (String form : forms) {
			var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Hemomancy.rloc(form));
			ItemStack off = form.equals("living_baghnakh") || form.equals("living_spear") ? new ItemStack(Items.SHIELD)
					: ItemStack.EMPTY;
			SHOTS.add(new Shot("form-" + form + "-rest", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
					p -> hold(p, new ItemStack(item), off.copy()), -1));
			SHOTS.add(new Shot("form-" + form + "-swing", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
					p -> hold(p, new ItemStack(item), off.copy()), SETTLE - 4));
			SHOTS.add(new Shot("form-" + form + "-first-person", spot, new double[]{x, y + 1.4, z - 8.0}, CameraType.FIRST_PERSON,
					p -> hold(p, new ItemStack(item), off.copy()), -1));
			SHOTS.add(new Shot("form-" + form + "-first-person-swing", spot, new double[]{x, y + 1.4, z - 8.0},
					CameraType.FIRST_PERSON, p -> hold(p, new ItemStack(item), off.copy()), SETTLE - 3));
		}
		// Stage 3 (2026-12-04): the Unstained dagger, still taken a tick past its contact; since 2026-12-05 the glaive and
		// warhammer two-handed, at rest and every move of theirs cued straight onto the client mid-strike.
		var dagger = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Hemomancy.rloc("absolution_dagger"));
		int daggerContact = SETTLE - com.vincenthuto.hemomancy.common.item.unstained.tool.AbsolutionDaggerArtRules.THRUST.windup() - 1;
		SHOTS.add(new Shot("unstained-absolution_dagger-swing", spot, new double[]{x, y + 1.0, z - 6.0},
				CameraType.THIRD_PERSON_FRONT, p -> hold(p, new ItemStack(dagger), ItemStack.EMPTY), daggerContact));
		SHOTS.add(new Shot("unstained-absolution_dagger-first-person-swing", spot, new double[]{x, y + 1.4, z - 8.0},
				CameraType.FIRST_PERSON, p -> hold(p, new ItemStack(dagger), ItemStack.EMPTY), daggerContact));
		var twoHanded = new java.util.LinkedHashMap<String, com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset>();
		twoHanded.put("silthmere_glaive", com.vincenthuto.hemomancy.common.item.unstained.tool.SilthmereGlaiveArtRules.MOVESET);
		twoHanded.put("unstained_warhammer", com.vincenthuto.hemomancy.common.item.unstained.tool.UnstainedWarhammerArtRules.MOVESET);
		for (var weapon : twoHanded.entrySet()) {
			var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Hemomancy.rloc(weapon.getKey()));
			// A torch in the off hand: it stays in its slot, hidden, while both hands hold the weapon.
			SHOTS.add(new Shot("unstained-" + weapon.getKey() + "-rest", spot, new double[]{x, y + 1.0, z - 6.0},
					CameraType.THIRD_PERSON_FRONT, p -> hold(p, new ItemStack(item), new ItemStack(Items.TORCH)), -1));
			SHOTS.add(new Shot("unstained-" + weapon.getKey() + "-rest-three-quarter", spot, new double[]{x, y + 1.0, z - 6.0},
					CameraType.THIRD_PERSON_FRONT, p -> hold(p, new ItemStack(item), new ItemStack(Items.TORCH)), -1));
			SHOTS.add(new Shot("unstained-" + weapon.getKey() + "-first-person-rest", spot, new double[]{x, y + 1.4, z - 8.0},
					CameraType.FIRST_PERSON, p -> hold(p, new ItemStack(item), new ItemStack(Items.TORCH)), -1));
			var moves = new java.util.ArrayList<>(weapon.getValue().lights());
			weapon.getValue().heavy().ifPresent(held -> moves.add(held.move()));
			for (var move : moves) {
				String name = move.id().substring(move.id().indexOf('/') + 1);
				for (boolean first : new boolean[]{false, true}) {
					String shot = "unstained-" + weapon.getKey() + "-" + name + (first ? "-first-person" : "");
					CUED.put(shot, move);
					SHOTS.add(new Shot(shot, spot, new double[]{x, y + (first ? 1.4 : 1.0), z - (first ? 8.0 : 6.0)},
							first ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT,
							p -> hold(p, new ItemStack(item), ItemStack.EMPTY), -1));
				}
			}
		}
		// The Claws' second rake is struck by the off hand.
		var claws = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(Hemomancy.rloc("living_baghnakh"));
		SHOTS.add(new Shot("form-living_baghnakh-off-rake", spot, new double[]{x, y + 1.0, z - 6.0}, CameraType.THIRD_PERSON_FRONT,
				p -> hold(p, new ItemStack(claws), new ItemStack(Items.SHIELD)), SETTLE - 12));
		SHOTS.add(new Shot("form-living_baghnakh-off-rake-first-person", spot, new double[]{x, y + 1.4, z - 8.0},
				CameraType.FIRST_PERSON, p -> hold(p, new ItemStack(claws), new ItemStack(Items.SHIELD)), SETTLE - 12));
		String only = System.getProperty("hemomancy.weaponArtReviewOnly", "");
		if (!only.isEmpty()) SHOTS.removeIf(shot -> !shot.name().contains(only));
		origin = base;
		Hemomancy.LOGGER.info("WEAPON_ART_REVIEW placed {} shots at {}", SHOTS.size(), base);
	}

	private static ItemStack steeple(SteepleForm form) {
		ItemStack stack = new ItemStack(ItemInit.peoples_steeple.get());
		stack.set(DataComponentInit.STEEPLE_FORM.get(), form);
		return stack;
	}

	private static ItemStack lit(ItemStack stack, long now) {
		SteepleFlame.ignite(stack, now + 100_000L);
		return stack;
	}

	private static ItemStack axe(boolean unleashed) {
		ItemStack stack = new ItemStack(ItemInit.living_axe.get());
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(LivingAxeItem.TAG_STATE, unleashed);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	/** A large item display, side-on to the camera, in the item-frame pose, so the hilt and haft read whole. */
	private static void stand(ServerLevel level, double x, double y, double z, ItemStack held) {
		var display = EntityType.ITEM_DISPLAY.create(level);
		var tag = new CompoundTag();
		display.saveWithoutId(tag);
		tag.putString("item_display", "fixed");
		var transformation = new CompoundTag();
		transformation.put("left_rotation", floats(0, 0, 0, 1));
		transformation.put("right_rotation", floats(0, 0, 0, 1));
		transformation.put("translation", floats(0, 0, 0));
		transformation.put("scale", floats(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE));
		tag.put("transformation", transformation);
		display.load(tag);
		display.moveTo(x, y + 1.6, z, 180F, 0F);
		display.getSlot(0).set(held);
		level.addFreshEntity(display);
	}

	private static net.minecraft.nbt.ListTag floats(float... values) {
		var list = new net.minecraft.nbt.ListTag();
		for (float value : values) list.add(net.minecraft.nbt.FloatTag.valueOf(value));
		return list;
	}

	/** Stamps the stand's weapon as having changed state so it is {@code into} ticks into its change at the still. */
	private static void restamp(ServerLevel level, double x, double z, int into) {
		for (var display : level.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class,
				new net.minecraft.world.phys.AABB(x - .5, origin.getY() - 1, z - .5, x + .5, origin.getY() + 4, z + .5))) {
			ItemStack held = display.getSlot(0).get().copy();
			held.set(DataComponentInit.WEAPON_STATE_CHANGED.get(), level.getGameTime() + SETTLE - into);
			display.getSlot(0).set(held);
		}
	}

	private static void spectate(ServerPlayer player) {
		player.setGameMode(GameType.SPECTATOR);
	}

	private static void hold(ServerPlayer player, ItemStack main, ItemStack off) {
		player.setGameMode(GameType.CREATIVE);
		player.getInventory().selected = 0;
		player.getInventory().setItem(0, main);
		player.setItemInHand(InteractionHand.OFF_HAND, off);
	}

	private static void look(MinecraftServer server, Minecraft mc, Shot shot) {
		var uuid = mc.player.getUUID();
		double[] eye = shot.eye(), at = shot.at();
		server.execute(() -> {
			var player = server.getPlayerList().getPlayer(uuid);
			shot.setUp().accept(player);
			float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - eye[0]), at[2] - eye[2]));
			float pitch = shot.name().endsWith("-top") ? 90F : shot.camera() == CameraType.FIRST_PERSON
					? (float) -Math.toDegrees(Math.atan2(at[1] - eye[1], Math.hypot(at[0] - eye[0], at[2] - eye[2]))) : 0;
			double feet = shot.camera() == CameraType.FIRST_PERSON && player.isSpectator() ? eye[1] - player.getEyeHeight() : eye[1];
			player.teleportTo(player.serverLevel(), eye[0], feet, eye[2], yaw, pitch);
		});
	}
}
