package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * With hemomancy.stationArtReview, places every station of the 2026-11-28 art pass (each upgrade stage, each Iron
 * Brazier mount in its cold, lit and sanguine phase) in a disposable world, photographs each from the front quarter,
 * then the station items in item frames and the hotbar, then the Hematic Microscope's viewing pose right- and
 * left-handed in third person. Shots land in build/station-art-review/screenshots. Excluded from release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class StationArtClientReview {
    private record Entry(String label, Supplier<Block> block, String[] props, double distance, double height) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final int COLUMNS = 8;
    private static final int SPACING = 14;

    static {
        add("scarlet_vanity", BlockInit.scarlet_vanity, 3.2, 1.6);
        add("harbinger_escritoire", BlockInit.harbinger_escritoire, 3.6, 1.6);
        add("somnolent_seat", BlockInit.somnolent_seat, 3.0, 1.4);
        add("phlebotomists_cabinet", BlockInit.phlebotomists_cabinet, 2.6, 1.0);
        add("phlebotomists_field_case", BlockInit.phlebotomists_field_case, 2.2, .8);
        add("clairaudiograph", BlockInit.clairaudiograph, 2.4, 1.0);
        add("staff_cradle", BlockInit.staff_cradle, 2.4, 1.0);
        add("mnemonic_reliquary", BlockInit.mnemonic_reliquary, 2.4, 1.0);
        add("mnemonic_candle", BlockInit.mnemonic_candle, 2.0, .8);
        add("specimen_jar", BlockInit.specimen_jar, 2.2, .9);
        add("specimen_vat", BlockInit.specimen_vat, 3.4, 1.5);
        add("mason_effigy", BlockInit.mason_effigy, 3.4, 1.6);
        add("morphling_incubator", BlockInit.morphling_incubator, 3.2, 1.5);
        add("mycelial_lantern", BlockInit.mycelial_lantern, 3.2, 1.5);
        add("mycelial_crucible", BlockInit.mycelial_crucible, 4.6, 1.8);
        add("scrying_podium", BlockInit.scrying_podium, 2.4, 1.3);
        for (int stage = 0; stage < 3; stage++) {
            String s = "stage=" + stage;
            add("somatic_loom_" + stage, BlockInit.somatic_loom, 4.6, 2.0, s);
            add("enzymatic_scriptorium_" + stage, BlockInit.enzymatic_scriptorium, 3.4, 1.6, s);
            add("resonant_forge_" + stage, BlockInit.resonant_forge, 5.6, 2.2, s);
            add("ghastly_alembic_" + stage, BlockInit.ghastly_alembic, 4.0, 1.8, s, "lit=true");
            add("vial_centrifuge_" + stage, BlockInit.vial_centrifuge, 3.0, 1.3, s);
            add("hematic_armature_" + stage, BlockInit.hematic_armature, 7.0, 2.6, s);
        }
        add("ghastly_alembic_cold", BlockInit.ghastly_alembic, 4.0, 1.8, "stage=0", "lit=false");
        for (String face : new String[]{"floor", "wall", "ceiling"})
            for (int phase = 0; phase < 3; phase++)
                add("iron_brazier_" + face + "_" + phase, BlockInit.iron_brazier, 2.6, 1.0,
                        "face=" + face, "ritual_phase=" + phase);
        // Moving and lit states: doors and lids open, the candle lit, a Staff seated, the rotor spinning.
        add("phlebotomists_cabinet_open", BlockInit.phlebotomists_cabinet, 2.6, 1.0, "open=true");
        add("phlebotomists_cabinet_glazed_open", BlockInit.phlebotomists_cabinet, 2.6, 1.0, "open=true", "glazed=true");
        add("phlebotomists_field_case_open", BlockInit.phlebotomists_field_case, 2.2, .8, "open=true");
        add("mnemonic_reliquary_open", BlockInit.mnemonic_reliquary, 2.4, 1.0);
        add("mnemonic_candle_lit", BlockInit.mnemonic_candle, 2.0, .8, "lit=true");
        add("staff_cradle_seated", BlockInit.staff_cradle, 3.0, 1.6);
        for (int stage = 0; stage < 3; stage++)
            add("vial_centrifuge_spin_" + stage, BlockInit.vial_centrifuge, 3.0, 1.3, "stage=" + stage);
        // Joined Specimen vessels, width x width vats and one or two vats high, each with blood in its buffer.
        for (int[] size : new int[][]{{1, 2}, {2, 1}, {2, 2}, {3, 1}, {3, 2}})
            add("specimen_vessel_" + size[0] + "x" + size[1], BlockInit.specimen_vat, 3.0 + 2.2 * size[0],
                    1.4 + 1.6 * size[1], "facing=north");
    }

    private static void add(String label, Supplier<Block> block, double distance, double height, String... props) {
        ENTRIES.add(new Entry(label, block, props, distance, height));
    }

    private static int ticks;
    private static int shot;
    private static BlockPos origin;
    private static boolean placed;

    private static BlockPos cell(int i) {
        return origin.offset((i % COLUMNS) * SPACING, 0, (i / COLUMNS) * SPACING);
    }

    private static int shots() { return ENTRIES.size() + 5; }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("hemomancy.stationArtReview")) return;
        var mc = Minecraft.getInstance();
        if (!mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("station-art-review")) return;
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        mc.options.pauseOnLostFocus = false;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (++ticks == 40) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                place(player);
            });
        }
        if (ticks < 100 || !placed) return;
        hold(mc);
        int local = (ticks - 100) % 70;
        int items = ENTRIES.size();
        if (local == 0) {
            if (shot == shots()) { mc.options.keyUse.setDown(false); mc.stop(); return; }
            int s = shot;
            mc.options.hideGui = s < items + 1 || s >= items + 3;
            mc.options.setCameraType(s >= items + 3 ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            if (s == items + 4) {
                mc.options.mainHand().set(HumanoidArm.LEFT);
                mc.options.broadcastOptions();
            }
            mc.options.keyUse.setDown(false);
            server.execute(() -> pose(server.getPlayerList().getPlayer(uuid), s));
        }
        if (local == 8 && shot >= items + 1 && shot < items + 3) mc.player.getInventory().selected = shot == items + 1 ? 0 : 4;
        if (local == 12 && shot >= items + 3) mc.options.keyUse.setDown(true);
        if (local == 50) {
            String name = shot < items ? ENTRIES.get(shot).label()
                    : new String[]{"item-frames", "hotbar-a", "hotbar-b", "microscope-right", "microscope-left"}[shot - items];
            Screenshot.grab(mc.gameDirectory, "station-art-" + String.format("%02d", shot) + "-" + name + ".png",
                    mc.getMainRenderTarget(), message -> {});
            Hemomancy.LOGGER.info("STATION_ART_REVIEW captured {} {} eye {} look {} cell {} state {}", shot, name,
                    mc.player.getEyePosition(), mc.player.getLookAngle(), shot < items ? cell(shot) : null,
                    shot < items ? mc.level.getBlockState(cell(shot)) : null);
            shot++;
        }
    }

    private static void place(ServerPlayer player) {
        var level = player.serverLevel();
        var server = level.getServer();
        origin = player.blockPosition().offset(0, 0, 12);
        var source = player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        for (String cmd : new String[]{"gamemode spectator", "time set 6000", "gamerule doDaylightCycle false",
                "weather clear", "gamerule doMobSpawning false", "gamerule doTileDrops false"})
            server.getCommands().performPrefixedCommand(source, cmd);
        int rows = (ENTRIES.size() + COLUMNS - 1) / COLUMNS + 1;
        var floor = BlockInit.polished_venous_stone_bricks.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-10, -1, -10),
                origin.offset(COLUMNS * SPACING, 7, rows * SPACING)))
            level.setBlock(pos, pos.getY() < origin.getY() ? floor : Blocks.AIR.defaultBlockState(), 2);
        for (int i = 0; i < ENTRIES.size(); i++) placeEntry(level, player, ENTRIES.get(i), cell(i));
        // Item frames: every station item on a wall, three rows of nine.
        var wallBase = cell(ENTRIES.size()).offset(0, 0, 4);
        var items = stationItems();
        for (int i = 0; i < items.size(); i++) {
            var pos = wallBase.offset(i % 9, 1 + 2 - i / 9, 0);
            level.setBlock(pos.south(), floor, 2);
            var frame = new ItemFrame(level, pos, Direction.NORTH);
            frame.setItem(items.get(i).copy(), false);
            level.addFreshEntity(frame);
        }
        placed = true;
        Hemomancy.LOGGER.info("STATION_ART_REVIEW placed {} entries", ENTRIES.size());
    }

    private static List<ItemStack> stationItems() {
        var out = new ArrayList<ItemStack>();
        for (var block : List.of(BlockInit.scarlet_vanity, BlockInit.harbinger_escritoire, BlockInit.somnolent_seat,
                BlockInit.phlebotomists_cabinet, BlockInit.phlebotomists_field_case, BlockInit.clairaudiograph,
                BlockInit.staff_cradle, BlockInit.mnemonic_reliquary, BlockInit.mnemonic_candle, BlockInit.specimen_jar,
                BlockInit.specimen_vat, BlockInit.somatic_loom, BlockInit.enzymatic_scriptorium,
                BlockInit.resonant_forge, BlockInit.morphling_incubator, BlockInit.ghastly_alembic,
                BlockInit.vial_centrifuge, BlockInit.mycelial_lantern, BlockInit.mycelial_crucible,
                BlockInit.iron_brazier, BlockInit.mason_effigy, BlockInit.hematic_armature, BlockInit.scrying_podium))
            out.add(new ItemStack(block.get()));
        out.add(new ItemStack(ItemInit.hematic_microscope.get()));
        return out;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void placeEntry(ServerLevel level, ServerPlayer player, Entry entry, BlockPos pos) {
        var block = entry.block().get();
        BlockState state = block.defaultBlockState();
        Property facing = block.getStateDefinition().getProperty("facing");
        if (facing != null) state = state.setValue(facing, Direction.NORTH);
        for (String prop : entry.props()) {
            String[] kv = prop.split("=");
            Property property = block.getStateDefinition().getProperty(kv[0]);
            if (property == null) continue;
            var value = property.getValue(kv[1]);
            if (value.isPresent()) state = state.setValue(property, (Comparable) value.get());
        }
        if (entry.label().contains("_wall_")) level.setBlock(pos.south(), BlockInit.polished_venous_stone_bricks.get().defaultBlockState(), 2);
        if (entry.label().contains("_ceiling_")) level.setBlock(pos.above(), BlockInit.polished_venous_stone_bricks.get().defaultBlockState(), 2);
        level.setBlock(pos, state, 3);
        try {
            block.setPlacedBy(level, pos, state, player, new ItemStack(block));
        } catch (RuntimeException e) {
            Hemomancy.LOGGER.warn("STATION_ART_REVIEW setPlacedBy failed for {}: {}", entry.label(), e.toString());
        }
        // setPlacedBy may rewrite the state (fillers, defaults): put the reviewed properties back on the main block.
        if (level.getBlockState(pos).getBlock() == block && level.getBlockState(pos) != state) level.setBlock(pos, state, 3);
        if (block instanceof com.vincenthuto.hemomancy.common.block.harbinger.crafting.GhastlyAlembicBlock alembic)
            alembic.placeFillers(level, pos, state);
        animate(level, player, entry, pos);
    }

    private static void animate(ServerLevel level, ServerPlayer player, Entry entry, BlockPos pos) {
        if (entry.label().startsWith("specimen_vessel_")) vessel(level, player, entry, pos);
        var be = level.getBlockEntity(pos);
        if (entry.label().equals("mnemonic_reliquary_open"))
            level.blockEvent(pos, entry.block().get(), 1, 1);
    }

    /** Grows the vat at `pos` into a joined vessel the label names, like MenagerieClientReview's joined vats. */
    private static void vessel(ServerLevel level, ServerPlayer player, Entry entry, BlockPos pos) {
        String[] size = entry.label().substring("specimen_vessel_".length()).split("x");
        int width = Integer.parseInt(size[0]), layers = Integer.parseInt(size[1]);
        var lower = BlockInit.specimen_vat.get().defaultBlockState()
                .setValue(com.vincenthuto.hemomancy.common.block.harbinger.functional.SpecimenVatBlock.FACING, Direction.NORTH);
        for (int y = 0; y < layers; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++) {
                    var base = pos.offset(x, 2 * y, z);
                    level.setBlock(base, lower, 3);
                    level.setBlock(base.above(), lower.setValue(com.vincenthuto.hemomancy.common.block.harbinger.functional.SpecimenVatBlock.HALF,
                            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
                    var vat = (com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity) level.getBlockEntity(base);
                    vat.buffer().setOwner(player.getUUID());
                    com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.VatAssembly.placed(level, base);
                }
        var runner = ((com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity) level.getBlockEntity(pos)).runner();
        runner.buffer().fill(600.0D * width * width * layers);
        runner.sendUpdates();
        Hemomancy.LOGGER.info("STATION_ART_REVIEW vessel {} is {}x{}", entry.label(), runner.width(), runner.layers());
    }

    /** Spins a centrifuge up as its camera arrives, so the shot lands mid-spin rather than after the batch. */
    private static void spinUp(ServerLevel level, Entry entry, BlockPos pos) {
        if (entry.label().startsWith("vial_centrifuge_spin")
                && level.getBlockEntity(pos) instanceof com.vincenthuto.hemomancy.common.tile.harbinger.crafting.VialCentrifugeBlockEntity rotor) {
            for (int slot = 2; slot <= 9; slot++) rotor.setItem(slot, sample());
            Hemomancy.LOGGER.info("STATION_ART_REVIEW centrifuge {} startup {}", entry.label(), rotor.attemptStartup(null));
        }
    }

    /**
     * A cabinet or case shuts once no one has its menu open, and a Cradle hands its Staff back when its menu closes, so
     * the review holds them: OPEN is put back every server tick, and the seated Staff is shown on the client only.
     */
    private static void hold(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        for (int i = 0; i < ENTRIES.size(); i++) {
            var e = ENTRIES.get(i);
            var pos = cell(i);
            if (e.label().endsWith("_open") && !e.label().startsWith("mnemonic")) {
                server.execute(() -> {
                    var level = server.overworld();
                    var state = level.getBlockState(pos);
                    var open = state.getBlock().getStateDefinition().getProperty("open");
                    if (open instanceof net.minecraft.world.level.block.state.properties.BooleanProperty flag && !state.getValue(flag))
                        level.setBlock(pos, state.setValue(flag, true), 2);
                });
            }
            if (e.label().equals("staff_cradle_seated")
                    && mc.level.getBlockEntity(pos) instanceof com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity cradle) {
                try {
                    var field = cradle.getClass().getDeclaredField("seated");
                    field.setAccessible(true);
                    if (((ItemStack) field.get(cradle)).isEmpty()) field.set(cradle, new ItemStack(ItemInit.living_staff.get()));
                } catch (ReflectiveOperationException ex) {
                    Hemomancy.LOGGER.warn("STATION_ART_REVIEW cannot show the seated Staff: {}", ex.toString());
                }
            }
        }
    }

    private static ItemStack sample() {
        var vial = new ItemStack(ItemInit.bloody_vial.get());
        var tag = new CompoundTag();
        tag.putString("entity_type", "minecraft:cow");
        vial.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return vial;
    }

    private static void pose(ServerPlayer player, int s) {
        int items = ENTRIES.size();
        if (s < items) {
            var e = ENTRIES.get(s);
            var c = cell(s);
            double across = e.label().startsWith("specimen_vessel_")
                    ? (Integer.parseInt(e.label().substring("specimen_vessel_".length(), "specimen_vessel_".length() + 1)) - 1) / 2.0 : 0;
            double fx = c.getX() + .5 + across, fy = c.getY() + e.height() * .6, fz = c.getZ() + .5 + across;
            double x = fx - e.distance() * .45, y = c.getY() + e.height() * .9 + .3, z = fz - e.distance() * .8;
            look(player, x, y, z, fx, fy, fz);
            spinUp(player.serverLevel(), e, c);
            return;
        }
        var wall = cell(items).offset(0, 0, 4);
        player.getInventory().clearContent();
        if (s == items) {
            look(player, wall.getX() + 4.5, wall.getY() + 2.5, wall.getZ() - 4.2, wall.getX() + 4.5, wall.getY() + 2.2, wall.getZ() + 1);
        } else if (s < items + 3) {
            player.setGameMode(GameType.CREATIVE);
            var stacks = stationItems();
            int from = s == items + 1 ? 0 : 9;
            for (int i = 0; i < 9 && from + i < stacks.size(); i++) player.getInventory().setItem(i, stacks.get(from + i));
            if (s == items + 2) for (int i = 0; i < 9 && 18 + i < stacks.size(); i++) player.getInventory().setItem(27 + i, stacks.get(18 + i));
            look(player, wall.getX() + 4.5, wall.getY() + 1.6, wall.getZ() - 3, wall.getX() + 4.5, wall.getY() + 1, wall.getZ());
        } else {
            player.setGameMode(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.hematic_microscope.get()));
            player.setItemInHand(InteractionHand.OFF_HAND, sample());
            look(player, wall.getX() + 4.5, wall.getY() + 1.62, wall.getZ() - 6, wall.getX() + 4.5, wall.getY() + 1.62, wall.getZ() - 12);
        }
    }

    private static void look(ServerPlayer player, double x, double y, double z, double fx, double fy, double fz) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(fx - x), fz - z));
        float pitch = (float) -Math.toDegrees(Math.atan2(fy - y, Math.hypot(fx - x, fz - z)));
        player.teleportTo(player.serverLevel(), x, y - player.getEyeHeight(), z, yaw, pitch);
    }
}
