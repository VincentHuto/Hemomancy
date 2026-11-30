package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.HematicArmatureBlock;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.ResonantForgeBlock;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.StationTierProperty;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.HematicArmatureBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.ResonantForgeBlockEntity;
import com.vincenthuto.hemomancy.common.util.BlockEntitySync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With hemomancy.forgeArmatureReview, places the Resonant Forge and the Hematic Armature at all three stages in a
 * disposable world (the owner's 2026-11-28 art) and captures fixed poses into build/forge-armature-review/screenshots:
 * the forges at rest with cylinders, items and a half-full quench; hammering (helve, head, crank, pitman, treadle and
 * the base spring pole); grinding (wheel, base stylus, Precision carriage and governor); the Masterwork heart and horn
 * from behind; the Armatures with part-filled vials, reagents over the bowls and swaying banners from the subject's
 * front and from behind; and the Monolithic heart. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class ForgeArmatureClientReview {
    private static int ticks;
    private static int shot;
    private static BlockPos row;
    private static final int FORGE_GAP = 4, ARMATURE_GAP = 6, ARMATURE_Z = -8;
    /** Eye offset from the row origin, the point looked at, and the scene action fired before the capture. */
    private static final Object[][] SHOTS = {
            {new double[]{4.5, 3.6, 7.5, 4.5, .8, .5}, "rest"},
            {new double[]{4.5, 3.6, 7.5, 4.5, .8, .5}, "apply"},
            {new double[]{-1.0, 2.2, 3.4, -.6, 1.0, .7}, "apply"},
            {new double[]{4.5, 3.6, 7.5, 4.5, .8, .5}, "grind"},
            {new double[]{5.6, 2.3, 3.2, 5.1, 1.1, .6}, "grind"},
            {new double[]{8.5, 2.6, -2.6, 8.5, .8, .5}, "grind"},
            {new double[]{6.5, 3.0, -16.5, 6.5, 2.2, -7.5}, "armature"},
            {new double[]{6.5, 3.6, -2.4, 6.5, 2.4, -8.0}, "armature"},
            {new double[]{12.5, 4.6, -11.2, 12.5, 4.5, -7.5}, "armature"}};

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("hemomancy.forgeArmatureReview")) return;
        var mc = Minecraft.getInstance();
        if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("forge-armature-review")) return;
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        mc.options.pauseOnLostFocus = false;
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (++ticks == 40) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                row = player.blockPosition().offset(0, 0, 10);
                var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
                for (String cmd : new String[]{"gamemode spectator", "time set 6000", "gamerule doDaylightCycle false",
                        "weather clear", "gamerule doMobSpawning false"})
                    server.getCommands().performPrefixedCommand(source, cmd);
                for (BlockPos pos : BlockPos.betweenClosed(row.offset(-5, -1, -18), row.offset(17, 7, 9)))
                    level.setBlock(pos, pos.getY() < row.getY() ? Blocks.SMOOTH_STONE.defaultBlockState()
                            : Blocks.AIR.defaultBlockState(), 2);
                for (int stage = 0; stage < 3; stage++) {
                    placeForge(level, row.offset(stage * FORGE_GAP, 0, 0), stage);
                    placeArmature(level, row.offset(stage * ARMATURE_GAP, 0, ARMATURE_Z), stage);
                }
                Hemomancy.LOGGER.info("FORGE_ARMATURE_REVIEW placed three forges and three armatures");
            });
        }
        if (ticks < 80 || row == null) return;
        int local = (ticks - 80) % 60;
        if (local == 0) {
            if (shot == SHOTS.length) { mc.stop(); return; }
            double[] at = (double[]) SHOTS[shot][0];
            String action = (String) SHOTS[shot][1];
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (action.equals("apply")) operate(player.serverLevel(), ResonantForgeBlockEntity.Operation.APPLY);
                if (action.equals("grind")) operate(player.serverLevel(), ResonantForgeBlockEntity.Operation.GRIND);
                double x = row.getX() + .5 + at[0], y = row.getY() + at[1], z = row.getZ() + .5 + at[2];
                double fx = row.getX() + at[3], fy = row.getY() + at[4], fz = row.getZ() + at[5];
                float yaw = (float) Math.toDegrees(Math.atan2(-(fx - x), fz - z));
                float pitch = (float) -Math.toDegrees(Math.atan2(fy - y, Math.hypot(fx - x, fz - z)));
                player.teleportTo(player.serverLevel(), x, y - player.getEyeHeight(), z, yaw, pitch);
            });
        }
        if (local == 40 && shot < SHOTS.length) {
            Screenshot.grab(mc.gameDirectory, "forge-armature-" + shot + "-" + SHOTS[shot][1] + ".png",
                    mc.getMainRenderTarget(), message -> {});
            Hemomancy.LOGGER.info("FORGE_ARMATURE_REVIEW captured {}", shot);
            shot++;
        }
    }

    private static void placeForge(ServerLevel level, BlockPos pos, int stage) {
        var forge = BlockInit.resonant_forge.get();
        var state = forge.defaultBlockState().setValue(ResonantForgeBlock.FACING, Direction.NORTH)
                .setValue(StationTierProperty.STAGE, stage);
        level.setBlockAndUpdate(pos, state);
        forge.setPlacedBy(level, pos, state, null, new ItemStack(forge));
        if (!(level.getBlockEntity(pos) instanceof ResonantForgeBlockEntity entity)) return;
        entity.setItem(ResonantForgeBlockEntity.APPLICATION_ITEM, new ItemStack(Items.IRON_SWORD));
        entity.setItem(ResonantForgeBlockEntity.APPLICATION_CYLINDER, new ItemStack(ItemInit.wax_cylinder.get()));
        entity.setItem(ResonantForgeBlockEntity.GRINDING_ITEM, new ItemStack(Items.DIAMOND_PICKAXE));
        entity.setItem(ResonantForgeBlockEntity.GRINDING_CYLINDER, new ItemStack(stage == 2
                ? ItemInit.ambergris_cylinder.get() : ItemInit.wax_cylinder.get()));
        fill(entity, .5);
    }

    private static void placeArmature(ServerLevel level, BlockPos pos, int stage) {
        var armature = BlockInit.hematic_armature.get();
        var state = armature.defaultBlockState().setValue(HematicArmatureBlock.FACING, Direction.NORTH)
                .setValue(StationTierProperty.STAGE, stage);
        level.setBlockAndUpdate(pos, state);
        armature.setPlacedBy(level, pos, state, null, new ItemStack(armature));
        if (!(level.getBlockEntity(pos) instanceof HematicArmatureBlockEntity entity)) return;
        ItemStack[] reagents = {new ItemStack(Items.REDSTONE), new ItemStack(Items.BONE),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.ROTTEN_FLESH)};
        for (int slot = HematicArmatureBlockEntity.SLOT_HEAD_REAGENT; slot <= HematicArmatureBlockEntity.SLOT_FEET_REAGENT; slot++)
            entity.setItem(slot, reagents[slot - HematicArmatureBlockEntity.SLOT_HEAD_REAGENT]);
        fill(entity, .6);
    }

    private static void fill(net.minecraft.world.level.block.entity.BlockEntity entity, double share) {
        HemoCapabilityAccess.getBloodVolume(entity).ifPresent(volume -> volume.setBloodVolume(volume.getMaxBloodVolume() * share));
        BlockEntitySync.markAndSync(entity);
    }

    /** Puts every forge into a long-running operation through its saved state, a quarter of the way through. */
    private static void operate(ServerLevel level, ResonantForgeBlockEntity.Operation operation) {
        for (int stage = 0; stage < 3; stage++) {
            if (!(level.getBlockEntity(row.offset(stage * FORGE_GAP, 0, 0)) instanceof ResonantForgeBlockEntity entity)) continue;
            CompoundTag tag = entity.saveWithoutMetadata(level.registryAccess());
            tag.putInt("Operation", operation.ordinal());
            tag.putInt("TotalTicks", 1_000_000);
            tag.putInt("Progress", 250_000);
            entity.loadWithComponents(tag, level.registryAccess());
            BlockEntitySync.markAndSync(entity);
        }
    }
}
