package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * With hemomancy.livingBladeMorphReview, stands Living Blades on display entities held at fixed moments of the morph
 * (each client tick re-stamps their toggle time, so a blade stays that far into its recurve): one row recurving tame to untamed, one back, and armour stands holding each form. Shots go to
 * build/living-blade-morph-review/screenshots. Run with livingBladeMorphReviewClient. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class LivingBladeMorphClientReview {
	/** Seconds after the toggle, per blade in a row; the last is settled. */
	private static final float[] MOMENTS = {0F, 0.4F, 0.6F, 0.75F, 0.9F, 1.1F, 1.4F, 2.1F, 4F};
	private static final double SPACING = 1.1;
	private static final int ROW = 8;
	private static final int SHOT = 30, SETTLE = 22;
	private static final String MOMENT = "review_moment";
	private static final List<Shot> SHOTS = new ArrayList<>();
	private static int ticks;
	private static BlockPos origin;

	private record Shot(String name, double[] eye, double[] at) {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		if (!Boolean.getBoolean("hemomancy.livingBladeMorphReview")) return;
		var mc = Minecraft.getInstance();
		if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("living-blade-morph-review")) return;
		if (mc.player == null || mc.getSingleplayerServer() == null) return;
		mc.options.pauseOnLostFocus = false;
		var server = mc.getSingleplayerServer();
		if (++ticks == 40) server.execute(() -> build(server, mc.player.getUUID()));
		if (ticks < 100 || origin == null) return;
		holdMoments(mc);
		mc.options.hideGui = true;
		int t = ticks - 100, index = t / SHOT, local = t % SHOT;
		if (index >= SHOTS.size()) {
			if (local == 0) {
				Hemomancy.LOGGER.info("BLADE_MORPH_REVIEW captured {}", SHOTS.size());
				mc.stop();
			}
			return;
		}
		Shot shot = SHOTS.get(index);
		if (local == 0) look(server, mc, shot.eye(), shot.at());
		if (local == SETTLE) {
			Screenshot.grab(mc.gameDirectory, "blade-" + String.format("%02d", index) + "-" + shot.name() + ".png",
					mc.getMainRenderTarget(), message -> {});
			Hemomancy.LOGGER.info("BLADE_MORPH_REVIEW captured {}", shot.name());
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
		player.setGameMode(GameType.SPECTATOR);
		for (BlockPos pos : BlockPos.betweenClosed(base.offset(-10, -1, -8), base.offset(10, 8, ROW * 3 + 2)))
			level.setBlock(pos, pos.getY() < base.getY() ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()
					: Blocks.AIR.defaultBlockState(), 2);
		for (int row = 0; row < 3; row++)
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-9, 0, row * ROW + 2), base.offset(9, 4, row * ROW + 2)))
				level.setBlock(pos, Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
		row(level, base, 0, "to-untamed", true);
		row(level, base, ROW, "to-tame", false);

		double z = base.getZ() + .5 + ROW * 2, y = base.getY();
		stand(level, base.getX() - 0.6, y, z, blade(false, LivingBladeItem.NEVER_TOGGLED));
		stand(level, base.getX() + 1.6, y, z, blade(true, LivingBladeItem.NEVER_TOGGLED));
		SHOTS.add(new Shot("held-front", new double[]{base.getX() + .5, y + 1.5, z - 3.2},
				new double[]{base.getX() + .5, y + 1.1, z}));
		SHOTS.add(new Shot("held-side", new double[]{base.getX() + 4.0, y + 1.4, z - 0.4},
				new double[]{base.getX() + .5, y + 1.1, z}));
		SHOTS.add(new Shot("held-tame-close", new double[]{base.getX() - 2.4, y + 1.3, z - 1.2},
				new double[]{base.getX() - 0.9, y + 0.9, z}));
		SHOTS.add(new Shot("held-untamed-close", new double[]{base.getX() + 3.6, y + 1.3, z - 1.2},
				new double[]{base.getX() + 1.3, y + 0.9, z}));
		origin = base;
		Hemomancy.LOGGER.info("BLADE_MORPH_REVIEW placed {} shots at {}", SHOTS.size(), base);
	}

	private static void row(ServerLevel level, BlockPos base, int dz, String name, boolean untamed) {
		double z = base.getZ() + .5 + dz, y = base.getY() + 0.2;
		double first = base.getX() + .5 - (MOMENTS.length - 1) * SPACING / 2;
		for (int i = 0; i < MOMENTS.length; i++) {
			var tag = new CompoundTag();
			tag.putString("id", "minecraft:item_display");
			ItemStack blade = blade(untamed, 0L);
			CompoundTag data = blade.get(DataComponents.CUSTOM_DATA).copyTag();
			data.putFloat(MOMENT, MOMENTS[i]);
			blade.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
			tag.put("item", blade.save(level.registryAccess()));
			tag.putString("item_display", "none");
			spawn(level, tag, first + i * SPACING, y, z);
		}
		SHOTS.add(new Shot(name, new double[]{base.getX() + .5, y + 1.0, z - 4.6}, new double[]{base.getX() + .5, y + 0.8, z}));
		SHOTS.add(new Shot(name + "-left", new double[]{first + 1.5 * SPACING, y + .9, z - 2.8},
				new double[]{first + 1.5 * SPACING, y + .8, z}));
		SHOTS.add(new Shot(name + "-right", new double[]{first + 6.5 * SPACING, y + .9, z - 2.8},
				new double[]{first + 6.5 * SPACING, y + .8, z}));
	}

	/** Keeps each displayed blade (the client's copy) the same number of seconds past its toggle. */
	private static void holdMoments(Minecraft mc) {
		if (mc.level == null) return;
		long now = mc.level.getGameTime();
		for (var entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof net.minecraft.world.entity.Display.ItemDisplay display)) continue;
			ItemStack shown = display.getSlot(0).get();
			CustomData custom = shown.get(DataComponents.CUSTOM_DATA);
			if (custom == null || !custom.contains(MOMENT)) continue;
			CompoundTag data = custom.copyTag();
			data.putLong(LivingBladeItem.TAG_TOGGLED_AT, now - Math.round(data.getFloat(MOMENT) * 20));
			shown.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		}
	}

	private static ItemStack blade(boolean untamed, long toggledAt) {
		var stack = new ItemStack(ItemInit.living_blade.get());
		var data = new CompoundTag();
		data.putBoolean(LivingBladeItem.TAG_STATE, untamed);
		if (toggledAt != LivingBladeItem.NEVER_TOGGLED) data.putLong(LivingBladeItem.TAG_TOGGLED_AT, toggledAt);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		return stack;
	}

	private static void stand(ServerLevel level, double x, double y, double z, ItemStack held) {
		var stand = new ArmorStand(EntityType.ARMOR_STAND, level);
		stand.moveTo(x, y, z, 180F, 0F);
		var tag = new CompoundTag();
		stand.addAdditionalSaveData(tag);
		tag.putBoolean("ShowArms", true);
		tag.putBoolean("NoBasePlate", true);
		stand.readAdditionalSaveData(tag);
		stand.setItemSlot(EquipmentSlot.MAINHAND, held);
		level.addFreshEntity(stand);
	}

	private static void spawn(ServerLevel level, CompoundTag tag, double x, double y, double z) {
		var transformation = new CompoundTag();
		transformation.put("translation", floats(0, 0, 0));
		transformation.put("left_rotation", floats(0, 0, 0, 1));
		transformation.put("scale", floats(0.9F, 0.9F, 0.9F));
		transformation.put("right_rotation", floats(0, 0, 0, 1));
		tag.put("transformation", transformation);
		var entity = EntityType.loadEntityRecursive(tag, level, e -> {
			e.moveTo(x, y, z, 90F, 0F); // flat side to the camera
			return e;
		});
		if (entity != null) level.addFreshEntity(entity);
	}

	private static ListTag floats(float... values) {
		var list = new ListTag();
		for (float value : values) list.add(FloatTag.valueOf(value));
		return list;
	}

	private static void look(MinecraftServer server, Minecraft mc, double[] eye, double[] at) {
		var uuid = mc.player.getUUID();
		server.execute(() -> {
			var player = server.getPlayerList().getPlayer(uuid);
			float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - eye[0]), at[2] - eye[2]));
			float pitch = (float) -Math.toDegrees(Math.atan2(at[1] - eye[1], Math.hypot(at[0] - eye[0], at[2] - eye[2])));
			player.teleportTo(player.serverLevel(), eye[0], eye[1] - player.getEyeHeight(), eye[2], yaw, pitch);
		});
	}
}
