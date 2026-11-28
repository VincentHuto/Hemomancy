package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * With hemomancy.livingAxeReview, shows the long Living Axe held by armour stands (bare and with a Barbed Fitting), in an
 * item frame, dropped on the ground, in the hotbar and in first person. Shots go to build/living-axe-review/screenshots.
 * Run with livingAxeReviewClient. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class LivingAxeClientReview {
	private static final int SHOT = 30, SETTLE = 22;
	private static final List<Shot> SHOTS = new ArrayList<>();
	private static int ticks;
	private static BlockPos origin;

	private record Shot(String name, double[] eye, double[] at, boolean firstPerson) {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean("hemomancy.livingAxeReview")) return;
		var mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("living-axe-review")) return;
		if (mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		var server = mc.getSingleplayerServer();
		if (++ticks == 40) server.execute(() -> build(server, mc.player.getUUID()));
		if (ticks < 100 || origin == null) return;
		int t = ticks - 100, index = t / SHOT, local = t % SHOT;
		if (index >= SHOTS.size()) {
			if (local == 0) {
				Hemomancy.LOGGER.info("LIVING_AXE_REVIEW captured {}", SHOTS.size());
				mc.stop();
			}
			return;
		}
		Shot shot = SHOTS.get(index);
		if (local == 0) {
			mc.options.hideGui = !shot.firstPerson();
			look(server, mc, shot);
		}
		if (local == SETTLE) {
			Screenshot.grab(mc.gameDirectory, "axe-" + String.format("%02d", index) + "-" + shot.name() + ".png",
					mc.getMainRenderTarget(), message -> {});
			Hemomancy.LOGGER.info("LIVING_AXE_REVIEW captured {}", shot.name());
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
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, -1, -8), base.offset(8, 8, 6)))
			level.setBlock(pos, pos.getY() < base.getY() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, 0, 3), base.offset(8, 5, 3)))
			level.setBlock(pos, Blocks.WHITE_CONCRETE.defaultBlockState(), 2);

		double y = base.getY(), z = base.getZ() + 1.5;
		stand(level, base.getX() - 0.5, y, z, axe(false));
		stand(level, base.getX() + 2.5, y, z, axe(true));
		var frame = new ItemFrame(level, base.offset(-4, 2, 2), Direction.NORTH);
		frame.setItem(axe(false), false);
		level.addFreshEntity(frame);
		var dropped = new ItemEntity(level, base.getX() - 4.5, y + 0.1, z - 1.5, axe(false));
		dropped.setNoPickUpDelay();
		dropped.setNeverPickUp();
		dropped.setUnlimitedLifetime();
		dropped.setDeltaMovement(0, 0, 0);
		level.addFreshEntity(dropped);

		SHOTS.add(new Shot("held-front", new double[]{base.getX() + 1.0, y + 1.6, z - 4.2},
				new double[]{base.getX() + 1.0, y + 1.3, z}, false));
		SHOTS.add(new Shot("held-side", new double[]{base.getX() + 5.0, y + 1.6, z - 1.2},
				new double[]{base.getX() + 1.0, y + 1.3, z}, false));
		SHOTS.add(new Shot("held-close", new double[]{base.getX() - 2.2, y + 2.2, z - 2.0},
				new double[]{base.getX() - 0.3, y + 1.8, z}, false));
		SHOTS.add(new Shot("fitted-close", new double[]{base.getX() + 4.6, y + 1.4, z - 2.2},
				new double[]{base.getX() + 2.7, y + 1.2, z}, false));
		SHOTS.add(new Shot("frame-and-ground", new double[]{base.getX() - 4.0, y + 2.2, z - 3.6},
				new double[]{base.getX() - 4.0, y + 1.0, z}, false));
		SHOTS.add(new Shot("first-person", new double[]{base.getX() + 1.0, y + 1.62, z - 4.6},
				new double[]{base.getX() + 1.0, y + 1.4, z}, true));
		origin = base;
		Hemomancy.LOGGER.info("LIVING_AXE_REVIEW placed {} shots at {}", SHOTS.size(), base);
	}

	private static ItemStack axe(boolean fitted) {
		var stack = new ItemStack(ItemInit.living_axe.get());
		if (fitted) LivingStaffFittingHelper.fit(stack, new ItemStack(ItemInit.barbed_fitting.get()));
		return stack;
	}

	private static void stand(ServerLevel level, double x, double y, double z, ItemStack held) {
		var stand = new ArmorStand(EntityType.ARMOR_STAND, level);
		stand.moveTo(x, y, z, 180F, 0F);
		var tag = new net.minecraft.nbt.CompoundTag();
		stand.addAdditionalSaveData(tag);
		tag.putBoolean("ShowArms", true);
		tag.putBoolean("NoBasePlate", true);
		stand.readAdditionalSaveData(tag);
		stand.setItemSlot(EquipmentSlot.MAINHAND, held);
		level.addFreshEntity(stand);
	}

	private static void look(MinecraftServer server, Minecraft mc, Shot shot) {
		var uuid = mc.player.getUUID();
		double[] eye = shot.eye(), at = shot.at();
		server.execute(() -> {
			var player = server.getPlayerList().getPlayer(uuid);
			if (shot.firstPerson()) {
				player.setGameMode(GameType.CREATIVE);
				player.getInventory().selected = 0;
				player.getInventory().setItem(0, axe(false));
				player.getInventory().setItem(1, axe(true));
			} else {
				player.setGameMode(GameType.SPECTATOR);
			}
			float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - eye[0]), at[2] - eye[2]));
			float pitch = (float) -Math.toDegrees(Math.atan2(at[1] - eye[1], Math.hypot(at[0] - eye[0], at[2] - eye[2])));
			player.teleportTo(player.serverLevel(), eye[0], eye[1] - player.getEyeHeight(), eye[2], yaw, pitch);
		});
	}
}
