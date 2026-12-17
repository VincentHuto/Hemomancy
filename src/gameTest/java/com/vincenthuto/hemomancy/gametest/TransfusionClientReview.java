package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperamentEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.DonorBloodRules;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.EngorgedTickItem;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionBlood;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Optional;

/**
 * With hemomancy.transfusionReview, sets out a row of Transfusion Chairs in a disposable world and seats a Degree 3
 * Mortem body in the last one: the chair bare; a full sac and a clotted (bloodless) sac hung, each with a cannula on
 * the arm board; a full Engorged Tick and a slack one hung; the chair's screen open; the sitter mid-drip in third
 * person from the front, on the stand's side and on the far side; and the same in first person. Shots land in
 * build/transfusion-client/screenshots; the log ends with TRANSFUSION_REVIEW captured 7 and the client stops.
 * Run with transfusionReviewClient and drop {"op":"create","name":"TransfusionReview","seed":"1"} into operator/inbox
 * after startup. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class TransfusionClientReview {
	private static final ResourceLocation COW = ResourceLocation.withDefaultNamespace("cow");
	/** Chairs along +x, three blocks apart (each stand is a block west of its chair); all face south. */
	private static final int BARE = 0, SAC = 3, CLOTTED = 6, TICK = 9, SLACK = 12, SITTER = 16;
	private static final int SHOTS = 7;

	private static int ticks;
	private static int shot;
	private static BlockPos row;
	private static TransfusionChairBlockEntity sitterChair;

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean("hemomancy.transfusionReview")) return;
		var mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("transfusion-client")) return;
		if (mc.screen instanceof AccessibilityOnboardingScreen) {
			mc.options.onboardAccessibility = false;
			mc.options.save();
			mc.setScreen(new TitleScreen());
			return;
		}
		if (mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		var server = mc.getSingleplayerServer();
		var uuid = mc.player.getUUID();
		if (++ticks == 40) {
			mc.options.hideGui = true;
			mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
			server.execute(() -> setUp(server.getPlayerList().getPlayer(uuid)));
		}
		if (ticks < 100 || row == null) return;
		int local = (ticks - 100) % 60;
		if (local == 0) {
			if (shot == SHOTS) {
				mc.stop();
				return;
			}
			frame(mc, server, uuid);
		}
		if (local == 40) mc.getToasts().clear();
		if (local == 45) {
			Screenshot.grab(mc.gameDirectory, "transfusion-" + shot + "-" + NAMES[shot] + ".png", mc.getMainRenderTarget(), message -> {});
			shot++;
			Hemomancy.LOGGER.info("TRANSFUSION_REVIEW captured {}", shot);
		}
	}

	private static final String[] NAMES = {"bare", "sacs", "ticks", "screen", "third_stand_side", "third_far_side", "first_person"};

	/** Clears a floor, sets the chairs out and dresses them, and makes the player a Degree 3 Mortem body who has read cows. */
	private static void setUp(ServerPlayer player) {
		var server = player.server;
		ServerLevel level = player.serverLevel();
		var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
		for (String cmd : new String[]{"gamemode creative", "time set 6000", "gamerule doDaylightCycle false",
				"weather clear", "gamerule doMobSpawning false"})
			server.getCommands().performPrefixedCommand(source, cmd);
		row = player.blockPosition().offset(0, 0, 6);
		for (BlockPos pos : BlockPos.betweenClosed(row.offset(-5, -1, -8), row.offset(SITTER + 5, 5, 5)))
			level.setBlock(pos, pos.getY() < row.getY() ? BlockInit.polished_venous_stone_bricks.get().defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);

		HemoCapabilityAccess.getBloodVolume(player).setActive(true);
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(3);
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temperament.setTemperAlignment(school, 0.0F);
		temperament.setTemperAlignment(EnumBloodTemper.MORTEM, 200.0F);
		BloodTemperamentEvents.syncTemperament(player, temperament);
		HemoCapabilityAccess.clinicalBlood(player).recordExamination(COW.toString());

		long now = level.getGameTime();
		place(player, BARE);
		dress(player, place(player, SAC), VellumTransfusionSacItem.filled(COW, DonorBloodRules.SAC_ML, now));
		// Fresh for five minutes, then clotting: a sac stamped two days ago has clotted through and is bloodless again.
		dress(player, place(player, CLOTTED), VellumTransfusionSacItem.filled(COW, DonorBloodRules.SAC_ML, now - 48_000L));
		dress(player, place(player, TICK), tick(level, DonorBloodRules.TICK_ML, now));
		dress(player, place(player, SLACK), tick(level, 1.0D, now));
		sitterChair = place(player, SITTER);
		dress(player, sitterChair, VellumTransfusionSacItem.filled(COW, DonorBloodRules.SAC_ML, now));
		Hemomancy.LOGGER.info("TRANSFUSION_REVIEW placed the chairs at {}", row);
	}

	/** A chair at {@code dx} along the row, placed as the item places it by a player looking north, so it faces south. */
	private static TransfusionChairBlockEntity place(ServerPlayer player, int dx) {
		BlockPos pos = row.offset(dx, 0, 0);
		float yaw = player.getYRot();
		player.setYRot(180.0F);
		ItemStack item = new ItemStack(BlockInit.transfusion_chair.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, item);
		((BlockItem) item.getItem()).place(new BlockPlaceContext(player.level(), player, InteractionHand.MAIN_HAND, item,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setYRot(yaw);
		return (TransfusionChairBlockEntity) player.level().getBlockEntity(pos);
	}

	private static void dress(ServerPlayer player, TransfusionChairBlockEntity chair, ItemStack donor) {
		chair.fit(player, new ItemStack(ItemInit.titration_cannula.get()));
		chair.hang(player, donor);
	}

	/** A vat-born Lantern Tick carrying {@code ml} of cow blood. */
	private static ItemStack tick(ServerLevel level, double ml, long now) {
		Mob tick = EntityInit.lantern_tick.get().create(level);
		HemoCapabilityAccess.markVatBorn(tick);
		ItemStack stack = EngorgedTickItem.tether(SpecimenJarData.captureEntity(tick), now);
		tick.discard();
		stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(Optional.of(COW), ml, now));
		return stack;
	}

	/** Moves the camera for the next shot; the seated shots sit the player down, open the line and turn the view. */
	private static void frame(Minecraft mc, net.minecraft.server.MinecraftServer server, java.util.UUID uuid) {
		switch (shot) {
			case 0 -> look(server, uuid, BARE - 0.6, 1.9, 2.6, BARE - 0.4, 0.6, 0.5);
			case 1 -> look(server, uuid, (SAC + CLOTTED) / 2.0 - 1.0, 2.1, 3.6, (SAC + CLOTTED) / 2.0 - 0.6, 1.0, 0.5);
			case 2 -> look(server, uuid, (TICK + SLACK) / 2.0 - 1.0, 2.1, 3.6, (TICK + SLACK) / 2.0 - 0.6, 1.0, 0.5);
			case 3 -> server.execute(() -> {
				ServerPlayer player = server.getPlayerList().getPlayer(uuid);
				server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
						"gamemode creative");
				player.teleportTo(player.serverLevel(), row.getX() + SITTER + 0.5, row.getY(), row.getZ() + 1.8, 180.0F, 0.0F);
				sitterChair.sit(player);
				mc.execute(() -> mc.options.hideGui = false);
			});
			case 4 -> {
				server.execute(() -> {
					ServerPlayer player = server.getPlayerList().getPlayer(uuid);
					player.closeContainer();
					var answer = sitterChair.start(player);
					Hemomancy.LOGGER.info("TRANSFUSION_REVIEW the line opened: {}", answer);
				});
				mc.options.hideGui = true;
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				turn(mc, 30.0F, -35.0F);
			}
			case 5 -> {
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				turn(mc, -45.0F, -35.0F);
			}
			case 6 -> {
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				mc.options.hideGui = false;
				turn(mc, 45.0F, 40.0F);
			}
			default -> { }
		}
	}

	private static void turn(Minecraft mc, float yaw, float pitch) {
		if (mc.player == null) return;
		mc.player.setYRot(yaw);
		mc.player.setXRot(pitch);
		mc.player.yRotO = yaw;
		mc.player.xRotO = pitch;
		mc.player.setYHeadRot(yaw);
	}

	/** Puts the (spectating) player's eye at the row offset given and looks at the second point. */
	private static void look(net.minecraft.server.MinecraftServer server, java.util.UUID uuid,
			double ex, double ey, double ez, double fx, double fy, double fz) {
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (!player.isSpectator()) {
				server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
						"gamemode spectator");
			}
			double x = row.getX() + ex, y = row.getY() + ey, z = row.getZ() + ez;
			double tx = row.getX() + fx, ty = row.getY() + fy, tz = row.getZ() + fz;
			float yaw = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
			float pitch = (float) -Math.toDegrees(Math.atan2(ty - y, Math.hypot(tx - x, tz - z)));
			player.teleportTo(player.serverLevel(), x, y - player.getEyeHeight(), z, yaw, pitch);
		});
	}
}
