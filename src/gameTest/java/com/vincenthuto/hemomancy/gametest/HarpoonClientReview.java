package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.mob.aquatic.MnemonicWhaleEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.component.AncientRecordings;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * With hemomancy.harpoonReview, stills of the Whale Song and the Living Harpoon (2026-12-10): the Staff with the Whalesong
 * Scrimshaw seated (on a display, third and first person), the harpoon on a display, held and mid-stroke (all four
 * strokes), drawn back to throw and just thrown; the head in flight with its chain, lodged in a wall on a slack chain and
 * hauling a zombie under water on a taut one, a close look at the chain leaving the body, a whale by night and by day with
 * the recording motes, and the icons (the harpoon, the scrimshaw and the Mnemonic Drowning effect). Heads are staged on
 * this client only, so nothing drags anyone; side views look from a client-side witness. Shots go to
 * build/harpoon-client/screenshots. Run with harpoonReviewClient; drop {"op":"create","name":"HarpoonReview","seed":"1"}
 * after startup. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class HarpoonClientReview {
	private static final int SHOT = 40, SETTLE = 30;
	private static final List<Shot> SHOTS = new ArrayList<>();
	private static final List<Entity> STAGED = new ArrayList<>();
	private static int ticks;
	private static BlockPos origin;
	private static ArmorStand witness;

	/** How a still is framed: from the player's own camera, or from a witness standing at {@code eye} looking at {@code at}. */
	private enum View { FIRST, FRONT, WITNESS }

	/** A still: where the player stands and faces, the view, the camera spot (witness only), and what to stage. */
	private record Shot(String name, double[] stand, double[] face, View view, double[] eye, double[] at,
			Consumer<ServerPlayer> server, Consumer<Minecraft> client, WeaponMove cue, boolean gui) {
	}

	/** With hemomancy.harpoonReviewOnly set (comma-separated name parts), only the stills whose names hold one of them. */
	private static boolean wanted(String name) {
		String only = System.getProperty("hemomancy.harpoonReviewOnly", "");
		if (only.isBlank()) return true;
		for (String part : only.split(",")) if (!part.isBlank() && name.contains(part.trim())) return true;
		return false;
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean("hemomancy.harpoonReview")) return;
		var mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("harpoon-client")) return;
		if (mc.player == null || mc.getSingleplayerServer() == null || mc.level == null) return;
		mc.options.pauseOnLostFocus = false;
		mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
		var server = mc.getSingleplayerServer();
		if (++ticks == 40) server.execute(() -> build(server, mc.player.getUUID()));
		if (ticks < 100 || origin == null) return;
		int t = ticks - 100, index = t / SHOT, local = t % SHOT;
		if (index >= SHOTS.size()) {
			if (local == 0) {
				clearStaged(mc);
				Hemomancy.LOGGER.info("HARPOON_REVIEW captured {}", SHOTS.size());
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.stop();
			}
			return;
		}
		Shot shot = SHOTS.get(index);
		if (local == 0) {
			clearStaged(mc);
			if (mc.screen != null) mc.setScreen(null);
			mc.options.keyUse.setDown(false);
			// First person keeps the hand (the HUD with it); the rest hide both.
			mc.options.hideGui = !shot.gui() && shot.view() != View.FIRST;
			mc.options.setCameraType(shot.view() == View.FRONT ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
			setUp(server, mc, shot);
		}
		if (shot.view() == View.WITNESS && local >= 2) watch(mc, shot);
		else if (local >= 2 && mc.getCameraEntity() != mc.player) mc.setCameraEntity(mc.player);
		if (shot.client() != null && local == 4) shot.client().accept(mc);
		if (shot.name().contains("-draw") && local == SETTLE - 14) mc.options.keyUse.setDown(true);
		// A "-late" still is caught just after the strike, in the follow-through.
		int lead = shot.cue() == null ? 0 : shot.cue().windup() + 1 + (shot.name().endsWith("-late") ? shot.cue().strike() + 3 : 0);
		if (shot.cue() != null && local == SETTLE - lead) {
			com.vincenthuto.hemomancy.client.player.WeaponArtClientState.accept(
					new com.vincenthuto.hemomancy.common.network.weaponart.WeaponArtCuePacket(mc.player.getId(), shot.cue().id(),
							mc.level.getGameTime(), 0, 1.0F));
		}
		if (local == SETTLE - 1) mc.getToasts().clear();
		if (local == SETTLE) {
			Screenshot.grab(mc.gameDirectory, "harpoon-" + String.format("%02d", index) + "-" + shot.name() + ".png",
					mc.getMainRenderTarget(), message -> {});
			Hemomancy.LOGGER.info("HARPOON_REVIEW captured {} (heads {}, whales {})", shot.name(),
					mc.level.getEntitiesOfClass(HarpoonHeadEntity.class, mc.player.getBoundingBox().inflate(40)).size(),
					mc.level.getEntitiesOfClass(MnemonicWhaleEntity.class, mc.player.getBoundingBox().inflate(40)).size());
		}
		if (local == SETTLE + 2) mc.options.keyUse.setDown(false);
	}

	private static void build(MinecraftServer server, UUID uuid) {
		ServerPlayer player = server.getPlayerList().getPlayer(uuid);
		ServerLevel level = player.serverLevel();
		BlockPos base = player.blockPosition().offset(0, 0, 6);
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String cmd : new String[]{"time set 6000", "gamerule doDaylightCycle false", "weather clear",
				"gamerule doMobSpawning false", "gamerule doImmediateRespawn true", "gamerule announceAdvancements false"})
			server.getCommands().performPrefixedCommand(source, cmd);
		// A pale floor and back wall in the open, and a glass-sided tank of water beside it.
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-16, -1, -14), base.offset(30, 14, 14)))
			level.setBlock(pos, pos.getY() < base.getY() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-16, 0, 8), base.offset(12, 10, 8)))
			level.setBlock(pos, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
		// A second plain wall ahead, so first-person stills look onto it and not the horizon.
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-16, 0, -13), base.offset(12, 10, -13)))
			level.setBlock(pos, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
		BlockPos tank = base.offset(16, 0, -6);
		for (BlockPos pos : BlockPos.betweenClosed(tank.offset(-1, -1, -1), tank.offset(13, 7, 13))) {
			boolean wall = pos.getX() == tank.getX() - 1 || pos.getX() == tank.getX() + 13 || pos.getZ() == tank.getZ() - 1
					|| pos.getZ() == tank.getZ() + 13 || pos.getY() == tank.getY() - 1;
			// The floor is smooth sandstone, not sand: falling sand gave the hauled player a different footing each run.
			level.setBlock(pos, wall ? (pos.getY() == tank.getY() - 1 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
					: Blocks.GLASS.defaultBlockState()) : pos.getY() <= tank.getY() + 6 ? Blocks.WATER.defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);
		}
		double x = base.getX() + 0.5, y = base.getY(), z = base.getZ() + 0.5;
		ItemStack staff = charmedStaff();
		ItemStack harpoon = new ItemStack(ItemInit.living_harpoon.get());

		// Displays: the Staff's head and the harpoon side-on, large.
		display(level, x - 9.0, y + 1.8, z + 6.0, staff, "fixed", 2.2F, 0F);
		display(level, x - 12.0, y + 1.8, z + 6.0, staff, "fixed", 2.2F, 55F);
		display(level, x - 4.0, y + 2.2, z + 6.0, harpoon, "fixed", 2.6F, 0F);
		display(level, x + 3.0, y + 1.6, z + 6.0, new ItemStack(ItemInit.whalesong_scrimshaw.get()), "gui", 1.4F, 0F);
		display(level, x + 5.0, y + 1.6, z + 6.0, harpoon.copy(), "gui", 1.4F, 0F);
		display(level, x + 7.0, y + 1.6, z + 6.0, AncientRecordings.cylinder(AncientRecordings.WHALE_SONG), "gui", 1.4F, 0F);
		// The whale beside two other fittings' heads and the plain crook, for scale and finish, high on the back wall.
		display(level, x - 14.0, y + 4.6, z + 6.0, fitted(null), "fixed", 1.3F, 0F);
		display(level, x - 12.0, y + 4.6, z + 6.0, fitted(ItemInit.barbed_fitting.get()), "fixed", 1.3F, 0F);
		display(level, x - 10.0, y + 4.6, z + 6.0, charmedStaff(), "fixed", 1.3F, 0F);
		display(level, x - 8.0, y + 4.6, z + 6.0, fitted(ItemInit.chitinite_fitting.get()), "fixed", 1.3F, 0F);

		double[] spot = {x, y, z};
		double[] ahead = {x, y + 1.0, z - 6.0};
		SHOTS.add(new Shot("staff-charm-display", spot, ahead, View.WITNESS, new double[]{x - 9.0, y + 3.0, z + 4.4},
				new double[]{x - 9.0, y + 3.0, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("staff-charm-display-turned", spot, ahead, View.WITNESS, new double[]{x - 12.0, y + 3.0, z + 4.4},
				new double[]{x - 12.0, y + 3.0, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("staff-charm-third", spot, ahead, View.WITNESS, new double[]{x + 1.6, y + 2.1, z - 2.2},
				new double[]{x + 0.2, y + 1.6, z}, p -> hold(p, staff.copy()), null, null, false));
		SHOTS.add(new Shot("staff-charm-third-side", spot, ahead, View.WITNESS, new double[]{x + 2.6, y + 1.9, z + 0.2},
				new double[]{x, y + 1.7, z}, p -> hold(p, staff.copy()), null, null, false));
		SHOTS.add(new Shot("staff-charm-first", spot, ahead, View.FIRST, null, null, p -> hold(p, staff.copy()), null, null,
				false));
		SHOTS.add(new Shot("harpoon-display", spot, ahead, View.WITNESS, new double[]{x - 4.0, y + 2.2, z + 2.8},
				new double[]{x - 4.0, y + 2.2, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("harpoon-display-head", spot, ahead, View.WITNESS, new double[]{x - 2.95, y + 3.25, z + 4.7},
				new double[]{x - 2.95, y + 3.25, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("harpoon-held-front", spot, ahead, View.FRONT, null, null, p -> hold(p, harpoon.copy()), null,
				null, false));
		SHOTS.add(new Shot("harpoon-held-three-quarter", spot, ahead, View.WITNESS, new double[]{x - 2.4, y + 1.6, z - 2.2},
				new double[]{x, y + 1.1, z}, p -> hold(p, harpoon.copy()), null, null, false));
		SHOTS.add(new Shot("harpoon-held-first", spot, ahead, View.FIRST, null, null, p -> hold(p, harpoon.copy()), null,
				null, false));
		for (WeaponMove move : LivingHarpoonArtRules.MOVESET.lights()) {
			String name = move.id().substring(move.id().indexOf('/') + 1).replace('_', '-');
			SHOTS.add(new Shot("stroke-" + name, spot, ahead, View.WITNESS, new double[]{x - 2.8, y + 1.5, z - 2.6},
					new double[]{x, y + 1.1, z - 0.4}, p -> hold(p, harpoon.copy()), null, move, false));
			SHOTS.add(new Shot("stroke-" + name + "-first", spot, ahead, View.FIRST, null, null, p -> hold(p, harpoon.copy()),
					null, move, false));
		}
		SHOTS.add(new Shot("throw-draw", spot, ahead, View.WITNESS, new double[]{x - 3.0, y + 1.6, z - 1.0},
				new double[]{x, y + 1.4, z}, p -> hold(p, harpoon.copy()), null, null, false));
		SHOTS.add(new Shot("throw-draw-first", spot, ahead, View.FIRST, null, null, p -> hold(p, harpoon.copy()), null, null,
				false));
		// The head just thrown, six blocks out and a little up, the arm coming through: side view, in the air, by day.
		SHOTS.add(new Shot("head-flight-side", spot, ahead, View.WITNESS, new double[]{x - 4.6, y + 2.2, z - 3.4},
				new double[]{x, y + 2.0, z - 3.4}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x, y + 2.6, z - 6.5), HarpoonHeadEntity.State.FLYING, -1, 4), null, false));
		SHOTS.add(new Shot("head-flight-behind", spot, ahead, View.WITNESS, new double[]{x + 1.2, y + 2.3, z + 2.6},
				new double[]{x, y + 2.0, z - 6.5}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x, y + 2.6, z - 8.5), HarpoonHeadEntity.State.FLYING, -1, 40), null, false));
		// Lodged in the back wall seven blocks off, the chain hanging slack: the player has turned to face it.
		double[] facingWall = {x, y + 1.4, z + 8.0};
		SHOTS.add(new Shot("head-wall-slack", spot, facingWall, View.WITNESS, new double[]{x + 5.6, y + 2.5, z + 0.4},
				new double[]{x - 0.8, y + 1.6, z + 4.2}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x - 1.6, y + 2.3, z + 7.45), HarpoonHeadEntity.State.LODGED_BLOCK, -1, 40), null,
				false));
		// A zombie under water five blocks off, hauled in: the chain taut, the player braced. Seen through the tank's side.
		double tx = tank.getX() + 3.5, ty = tank.getY(), tz = tank.getZ() + 6.5;
		SHOTS.add(new Shot("head-underwater-haul", new double[]{tx, ty, tz}, new double[]{tx + 6.0, ty + 1.0, tz}, View.WITNESS,
				new double[]{tx + 2.8, ty + 1.7, tank.getZ() + 1.2}, new double[]{tx + 2.8, ty + 1.1, tz},
				p -> {
					hold(p, harpoon.copy());
					zombie(p.serverLevel(), tx + 5.5, ty, tz);
				}, mc -> stageHauled(mc), null, false));
		// The chain's first blocks leaving the body, close and from the side.
		SHOTS.add(new Shot("chain-closeup", spot, ahead, View.WITNESS, new double[]{x - 1.5, y + 1.45, z - 1.2},
				new double[]{x, y + 1.25, z - 1.0}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x, y + 1.6, z - 7.0), HarpoonHeadEntity.State.LODGED_BLOCK, -1, 40), null, false));
		SHOTS.add(new Shot("chain-first-person", spot, ahead, View.FIRST, null, null, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x + 0.6, y + 1.2, z - 7.0), HarpoonHeadEntity.State.LODGED_BLOCK, -1, 40), null,
				false));
		// The whale by night, then by day with the recording motes running to a blank cylinder in the player's hand.
		double wx = tank.getX() + 8.0, wz = tank.getZ() + 6.5;
		SHOTS.add(new Shot("whale-night", new double[]{tank.getX() + 1.5, ty, wz}, new double[]{wx, ty + 1.0, wz}, View.WITNESS,
				new double[]{wx - 0.5, ty + 2.2, tank.getZ() + 2.0}, new double[]{wx, ty + 1.8, wz},
				p -> {
					hold(p, ItemStack.EMPTY);
					run(p, "time set 18000");
					whale(p.serverLevel(), wx, ty + 1.5, wz);
				}, null, null, false));
		SHOTS.add(new Shot("whale-recording-motes", new double[]{tank.getX() + 2.5, ty, wz}, new double[]{wx, ty + 1.0, wz},
				View.WITNESS, new double[]{tank.getX() + 4.5, ty + 2.4, tank.getZ() + 1.0}, new double[]{tank.getX() + 5.0, ty + 1.5, wz},
				p -> {
					run(p, "time set 13000");
					hold(p, new ItemStack(ItemInit.ambergris_cylinder.get()));
					HemoCapabilityAccess.whaleSong(p).setAccepted(true);
					whale(p.serverLevel(), wx, ty + 1.5, wz);
					for (int i = 0; i < 4; i++) {
						int delay = 6 + i * 6;
						p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount() + delay,
								() -> com.vincenthuto.hemomancy.common.mission.voyager.LongDive.recordStep(p)));
					}
				}, null, null, false));
		// The icons: the hotbar and the effect in the corner, and the large gui-mode displays.
		SHOTS.add(new Shot("icons-hotbar", spot, new double[]{x + 5.0, y + 1.6, z + 6.0}, View.FIRST, null, null, p -> {
			run(p, "time set 6000");
			hold(p, harpoon.copy());
			p.getInventory().setItem(1, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
			// No Staff beside the held harpoon: LivingArsenalInventoryGuard keeps one living weapon and clears the rest.
			p.getInventory().setItem(3, AncientRecordings.cylinder(AncientRecordings.WHALE_SONG));
			// Marked, so the once-a-second keeper holds the effect on instead of clearing it.
			HemoCapabilityAccess.whaleSong(p).setDrowning(true);
			p.addEffect(new MobEffectInstance(EffectInit.mnemonic_drowning, -1, 0, false, false, true));
		}, HarpoonClientReview::iconNeighbours, null, true));
		SHOTS.add(new Shot("icons-displays", spot, ahead, View.WITNESS, new double[]{x + 5.0, y + 2.1, z + 3.6},
				new double[]{x + 5.0, y + 2.1, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("staff-fittings-compare", spot, ahead, View.WITNESS, new double[]{x - 11.0, y + 5.4, z + 2.2},
				new double[]{x - 11.0, y + 5.2, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("staff-charm-display-high", spot, ahead, View.WITNESS, new double[]{x - 10.0, y + 6.6, z + 4.2},
				new double[]{x - 10.0, y + 5.5, z + 6.0}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		// Follow-up D (2026-12-10): the icon in an inventory slot, the head close from the side, edge-on, behind and below,
		// and the head lodged in a small, a normal and a large body and in a wall, close.
		SHOTS.add(new Shot("icons-inventory", spot, ahead, View.FIRST, null, null, p -> {
			hold(p, harpoon.copy());
			p.setGameMode(GameType.SURVIVAL);
			p.getInventory().setItem(1, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
			p.getInventory().setItem(9, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
		}, mc -> {
			iconNeighbours(mc);
			mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
		}, null, true));
		double hx = x - 2.95, hy = y + 3.25, hz = z + 6.0;
		SHOTS.add(new Shot("head-display-side", spot, ahead, View.WITNESS, new double[]{hx - 1.1, hy + 0.1, hz - 0.75},
				new double[]{hx, hy, hz}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("head-display-edge", spot, ahead, View.WITNESS, new double[]{hx - 1.45, hy + 0.05, hz - 0.12},
				new double[]{hx, hy, hz}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("head-display-behind", spot, ahead, View.WITNESS, new double[]{hx + 0.7, hy + 0.15, hz + 1.1},
				new double[]{hx, hy, hz}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		SHOTS.add(new Shot("head-display-below", spot, ahead, View.WITNESS, new double[]{hx + 0.2, hy - 1.0, hz - 0.9},
				new double[]{hx, hy, hz}, p -> hold(p, ItemStack.EMPTY), null, null, false));
		double bz = z - 4.0;
		lodged("lodged-chicken", EntityType.CHICKEN, spot, ahead, x, y, bz, harpoon);
		lodged("lodged-husk", EntityType.HUSK, spot, ahead, x, y, bz, harpoon);
		lodged("lodged-iron-golem", EntityType.IRON_GOLEM, spot, ahead, x, y, bz - 0.4, harpoon);
		SHOTS.add(new Shot("head-wall-close", spot, facingWall, View.WITNESS, new double[]{x - 0.2, y + 2.6, z + 6.2},
				new double[]{x - 1.6, y + 2.3, z + 7.6}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x - 1.6, y + 2.3, z + 7.45), HarpoonHeadEntity.State.LODGED_BLOCK, -1, 40), null,
				false));
		SHOTS.add(new Shot("head-wall-side", spot, facingWall, View.WITNESS, new double[]{x - 3.6, y + 2.5, z + 6.6},
				new double[]{x - 1.6, y + 2.3, z + 7.6}, p -> hold(p, harpoon.copy()),
				mc -> stageHead(mc, new Vec3(x - 1.6, y + 2.3, z + 7.45), HarpoonHeadEntity.State.LODGED_BLOCK, -1, 40), null,
				false));
		// Followup G (2026-12-11): the first-person hold beside the two-handed spear family's, same scene and framing, with
		// the blood HUD and the moveset HUD on; the harpoon as a real form out of the charmed Staff so its HUD shows; then
		// the line held in flight and the haul, first person.
		SHOTS.add(new Shot("fp-compare-spear", spot, ahead, View.FIRST, null, null,
				p -> hudHold(p, new ItemStack(ItemInit.living_spear.get())), null, null, true));
		SHOTS.add(new Shot("fp-compare-steeple", spot, ahead, View.FIRST, null, null,
				p -> {
					// The two-handed sword-spear, its hilt drawn out.
					ItemStack steeple = new ItemStack(ItemInit.peoples_steeple.get());
					steeple.set(com.vincenthuto.hemomancy.common.init.DataComponentInit.STEEPLE_FORM.get(),
							com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleForm.SPEAR);
					hudHold(p, steeple);
				}, null, null, true));
		SHOTS.add(new Shot("fp-compare-harpoon", spot, ahead, View.FIRST, null, null, HarpoonClientReview::formHold, null,
				null, true));
		for (WeaponMove move : LivingHarpoonArtRules.MOVESET.lights()) {
			String name = move.id().substring(move.id().indexOf('/') + 1).replace('_', '-');
			SHOTS.add(new Shot("fp-stroke-" + name + "-late", spot, ahead, View.FIRST, null, null, HarpoonClientReview::formHold,
					null, move, true));
		}
		SHOTS.add(new Shot("fp-line-flying", spot, ahead, View.FIRST, null, null, HarpoonClientReview::formHold,
				mc -> stageHead(mc, new Vec3(x + 0.4, y + 2.2, z - 7.0), HarpoonHeadEntity.State.FLYING, -1, 40), null, true));
		SHOTS.add(new Shot("fp-haul", new double[]{tx, ty, tz}, new double[]{tx + 5.5, ty + 0.9, tz}, View.FIRST, null, null,
				p -> {
					formHold(p);
					zombie(p.serverLevel(), tx + 5.5, ty, tz);
				}, mc -> stageHauled(mc), null, true));
		SHOTS.removeIf(shot -> !wanted(shot.name()));
		origin = base;
		Hemomancy.LOGGER.info("HARPOON_REVIEW placed {} shots at {}", SHOTS.size(), base);
	}

	/**
	 * Followup F (2026-12-10): the harpoon's slot icon among the other Living forms, on this client only (the arsenal guard
	 * keeps one living weapon on the server). Hotbar: scrimshaw, Spear, harpoon, Sickle, Axe, record, the hand empty; the
	 * grid: the harpoon with the Blade above, the Spear and the Flail beside it and the Torch below.
	 */
	private static void iconNeighbours(Minecraft mc) {
		var inventory = mc.player.getInventory();
		inventory.setItem(0, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
		inventory.setItem(1, new ItemStack(ItemInit.living_spear.get()));
		inventory.setItem(2, new ItemStack(ItemInit.living_harpoon.get()));
		inventory.setItem(3, new ItemStack(ItemInit.living_sickle.get()));
		inventory.setItem(4, new ItemStack(ItemInit.living_axe.get()));
		inventory.setItem(5, AncientRecordings.cylinder(AncientRecordings.WHALE_SONG));
		inventory.selected = 7;
		inventory.setItem(11, new ItemStack(ItemInit.living_blade.get()));
		inventory.setItem(19, new ItemStack(ItemInit.living_spear.get()));
		inventory.setItem(20, new ItemStack(ItemInit.living_harpoon.get()));
		inventory.setItem(21, new ItemStack(ItemInit.living_flail.get()));
		inventory.setItem(29, new ItemStack(ItemInit.living_torch.get()));
	}

	private static ItemStack fitted(net.minecraft.world.item.Item fitting) {
		ItemStack staff = new ItemStack(ItemInit.living_staff.get());
		if (fitting != null) LivingStaffFittingHelper.fit(staff, new ItemStack(fitting));
		return staff;
	}

	private static ItemStack charmedStaff() {
		ItemStack staff = new ItemStack(ItemInit.living_staff.get());
		LivingStaffFittingHelper.fit(staff, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
		return staff;
	}

	private static void run(ServerPlayer player, String command) {
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		player.server.getCommands().performPrefixedCommand(source, command);
	}

	private static void hold(ServerPlayer player, ItemStack main) {
		player.setGameMode(GameType.CREATIVE);
		player.getAbilities().flying = false;
		player.getInventory().clearContent();
		player.getInventory().selected = 0;
		player.getInventory().setItem(0, main);
		if (HemoCapabilityAccess.hasWhaleSong(player)) HemoCapabilityAccess.whaleSong(player).setDrowning(false);
		player.removeEffect(EffectInit.mnemonic_drowning);
	}

	/** {@link #hold} with blood magic on, so the blood HUD and (for a Staff or form) the moveset HUD draw. */
	private static void hudHold(ServerPlayer player, ItemStack main) {
		hold(player, main);
		// The icon stills before these filled and picked slots on the client only: resend the whole inventory and slot 0.
		player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
		player.inventoryMenu.sendAllDataToRemote();
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents.syncVolume(player, volume);
	}

	/** The harpoon as the game holds it: flicked out of the charmed Staff, a real form, its moveset HUD showing. */
	private static void formHold(ServerPlayer player) {
		hudHold(player, charmedStaff());
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper.takeForm(player,
				"conjure_harpoon");
		if (!(player.getMainHandItem().getItem() instanceof com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem))
			Hemomancy.LOGGER.warn("HARPOON_REVIEW the Staff did not take the harpoon form: {}", player.getMainHandItem());
	}

	private static void setUp(MinecraftServer server, Minecraft mc, Shot shot) {
		UUID uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			for (Entity old : player.serverLevel().getEntitiesOfClass(Entity.class,
					new net.minecraft.world.phys.AABB(origin).inflate(40), e -> e instanceof Mob)) old.discard();
			shot.server().accept(player);
			double[] s = shot.stand(), f = shot.face();
			float yaw = (float) Math.toDegrees(Math.atan2(-(f[0] - s[0]), f[2] - s[2]));
			float pitch = shot.view() == View.FIRST
					? (float) -Math.toDegrees(Math.atan2(f[1] - (s[1] + player.getEyeHeight()), Math.hypot(f[0] - s[0], f[2] - s[2])))
					: 0F;
			player.teleportTo(player.serverLevel(), s[0], s[1], s[2], yaw, pitch);
			player.setYHeadRot(yaw);
		});
	}

	/** Puts the client's camera on a witness at the shot's eye, looking at its mark. */
	private static void watch(Minecraft mc, Shot shot) {
		if (witness == null || witness.level() != mc.level) {
			witness = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
			witness.setInvisible(true);
			witness.setId(-424_242);
		}
		double[] eye = shot.eye(), at = shot.at();
		float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - eye[0]), at[2] - eye[2]));
		float pitch = (float) -Math.toDegrees(Math.atan2(at[1] - eye[1], Math.hypot(at[0] - eye[0], at[2] - eye[2])));
		witness.moveTo(eye[0], eye[1] - witness.getEyeHeight(), eye[2], yaw, pitch);
		witness.xo = witness.getX();
		witness.yo = witness.getY();
		witness.zo = witness.getZ();
		witness.yRotO = yaw;
		witness.xRotO = pitch;
		witness.setYHeadRot(yaw);
		witness.yHeadRotO = yaw;
		if (mc.getCameraEntity() != witness) mc.setCameraEntity(witness);
	}

	/** A head staged on this client only: owned by the local player, in {@code state}, {@code age} ticks old. */
	private static HarpoonHeadEntity stageHead(Minecraft mc, Vec3 at, HarpoonHeadEntity.State state, int lodgedIn, int age) {
		HarpoonHeadEntity head = new HarpoonHeadEntity(EntityInit.harpoon_head.get(), mc.level);
		head.setId(-500_000 - STAGED.size());
		head.setNoPhysics(true);
		head.setNoGravity(true);
		Vec3 from = mc.player.position().add(0, 1.3, 0);
		Vec3 d = at.subtract(from).normalize();
		float yaw = (float) Math.toDegrees(Math.atan2(d.x, d.z));
		float pitch = (float) Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		head.moveTo(at.x, at.y, at.z, yaw, pitch);
		head.yRotO = yaw;
		head.xRotO = pitch;
		set(head, "OWNER", mc.player.getId());
		set(head, "LODGED_IN", lodgedIn);
		set(head, "STATE", (byte) state.ordinal());
		head.tickCount = age;
		mc.level.addEntity(head);
		STAGED.add(head);
		return head;
	}

	private static void stageHauled(Minecraft mc) {
		Zombie body = mc.level.getEntitiesOfClass(Zombie.class, mc.player.getBoundingBox().inflate(12)).stream().findFirst()
				.orElse(null);
		if (body == null) {
			Hemomancy.LOGGER.warn("HARPOON_REVIEW no zombie to haul");
			return;
		}
		stageHead(mc, body.position().add(0, body.getBbHeight() * 0.5, 0), HarpoonHeadEntity.State.HAULING, body.getId(), 40);
	}

	/** Two stills of a head lodged in a {@code type} body standing at {@code bz}: from by the thrower, and from the side. */
	private static void lodged(String name, EntityType<? extends Mob> type, double[] spot, double[] ahead, double x, double y,
			double bz, ItemStack harpoon) {
		Consumer<ServerPlayer> server = p -> {
			hold(p, harpoon.copy());
			Mob body = type.create(p.serverLevel());
			body.moveTo(x, y, bz, 0F, 0F);
			body.setNoAi(true);
			body.setYHeadRot(0F);
			body.setYBodyRot(0F);
			p.serverLevel().addFreshEntity(body);
		};
		Consumer<Minecraft> client = mc -> stageLodged(mc, type);
		SHOTS.add(new Shot(name, spot, ahead, View.WITNESS, new double[]{x + 1.3, y + 1.75, bz + 2.0},
				new double[]{x, y + 0.8, bz}, server, client, null, false));
		SHOTS.add(new Shot(name + "-side", spot, ahead, View.WITNESS, new double[]{x + 2.6, y + 1.2, bz + 0.6},
				new double[]{x, y + 0.8, bz}, server, client, null, false));
	}

	private static void stageLodged(Minecraft mc, EntityType<?> type) {
		Entity body = mc.level.getEntitiesOfClass(Mob.class, mc.player.getBoundingBox().inflate(12), e -> e.getType() == type)
				.stream().findFirst().orElse(null);
		if (body == null) {
			Hemomancy.LOGGER.warn("HARPOON_REVIEW no {} to lodge in", type);
			return;
		}
		stageHead(mc, body.position().add(0, body.getBbHeight() * 0.5, 0), HarpoonHeadEntity.State.LODGED_BODY, body.getId(), 40);
	}

	private static void zombie(ServerLevel level, double x, double y, double z) {
		Zombie zombie = EntityType.ZOMBIE.create(level);
		zombie.moveTo(x, y, z, 90F, 0F);
		zombie.setNoAi(true);
		zombie.setYHeadRot(90F);
		zombie.setYBodyRot(90F);
		level.addFreshEntity(zombie);
	}

	private static void whale(ServerLevel level, double x, double y, double z) {
		MnemonicWhaleEntity whale = EntityInit.mnemonic_whale.get().create(level);
		whale.moveTo(x, y, z, 90F, 0F);
		whale.setYBodyRot(90F);
		whale.setYHeadRot(90F);
		whale.setNoAi(true);
		level.addFreshEntity(whale);
	}

	@SuppressWarnings("unchecked")
	private static <T> void set(HarpoonHeadEntity head, String field, T value) {
		try {
			var accessor = HarpoonHeadEntity.class.getDeclaredField(field);
			accessor.setAccessible(true);
			head.getEntityData().set((EntityDataAccessor<T>) accessor.get(null), value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void clearStaged(Minecraft mc) {
		for (Entity staged : STAGED) staged.discard();
		STAGED.clear();
	}

	/** A large item display, turned {@code yaw}, in the given display mode, so the piece reads whole. */
	private static void display(ServerLevel level, double x, double y, double z, ItemStack held, String mode, float scale,
			float yaw) {
		var display = EntityType.ITEM_DISPLAY.create(level);
		var tag = new CompoundTag();
		display.saveWithoutId(tag);
		tag.putString("item_display", mode);
		var transformation = new CompoundTag();
		transformation.put("left_rotation", floats(0, 0, 0, 1));
		transformation.put("right_rotation", floats(0, 0, 0, 1));
		transformation.put("translation", floats(0, 0, 0));
		transformation.put("scale", floats(scale, scale, scale));
		tag.put("transformation", transformation);
		display.load(tag);
		display.moveTo(x, y, z, 180F + yaw, 0F);
		display.getSlot(0).set(held);
		level.addFreshEntity(display);
	}

	private static ListTag floats(float... values) {
		var list = new ListTag();
		for (float value : values) list.add(FloatTag.valueOf(value));
		return list;
	}
}
