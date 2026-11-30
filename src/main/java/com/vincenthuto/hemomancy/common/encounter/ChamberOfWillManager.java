package com.vincenthuto.hemomancy.common.encounter;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.WarpChairBlock;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.WarpChairStructureRules;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.EnumArchonPath;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.HarbingerPathPermissions;
import com.vincenthuto.hemomancy.common.entity.utility.ArborOfWillEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.mission.shared.HarbingerChapterProgression;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncChamberOfWill;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncVesperFightScene;
import com.vincenthuto.hemomancy.common.rite.harbinger.QliphothBloomSavedData;
import com.vincenthuto.hemomancy.common.util.LastSent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;

/**
 * Manages The Chamber of Will as one shared void dimension sliced into far-apart
 * per-player cells. Each chamber keeps saved owner state so size and sky theme
 * can grow with Harbinger progression without changing the dimension layout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class ChamberOfWillManager extends SavedData {
    private record ChamberSnapshot(ResourceLocation skyTheme, int tier, int radius, int pomes, boolean skyCracked,
            PacketSyncVesperFightScene scene) {
    }

    /** What each player last had of their Chamber, so the 40-tick pass sends only a change. */
    private static final LastSent<ChamberSnapshot> SENT = new LastSent<>();

    public static final ResourceKey<Level> CHAMBER_OF_WILL = ResourceKey.create(
            Registries.DIMENSION, Hemomancy.rloc("chamber_of_will"));

    public static final ResourceLocation THEME_WILL_DEFAULT = Hemomancy.rloc("will_default");
    public static final ResourceLocation THEME_MNEMONIC_LOWTIDE = Hemomancy.rloc("mnemonic_lowtide");
    public static final ResourceLocation THEME_ARCHON_REVELATION = Hemomancy.rloc("archon_revelation");
    public static final ResourceLocation THEME_QLIPHOTH_COMMUNION = Hemomancy.rloc("qliphoth_communion");
    public static final ResourceLocation THEME_SILENT_ARCHON = Hemomancy.rloc("silent_archon");
    public static final ResourceLocation THEME_APOTHEOS = Hemomancy.rloc("apotheos");
    public static final ResourceLocation THEME_VESPER_FIGHT = Hemomancy.rloc("vesper_fight");
    public static final ResourceLocation THEME_MYCOPHANT_NURSERY = Hemomancy.rloc("mycophant_nursery");
    /** The Ringmaster's finale: the copied tent's sky, the overworld's as it was at the crossing (2026-11-18). */
    public static final ResourceLocation THEME_RINGMASTER_MASK = Hemomancy.rloc("ringmaster_mask");
    /** The Ringmaster's own mind, seen past the finale's merge. */
    public static final ResourceLocation THEME_RINGMASTER = Hemomancy.rloc("ringmaster");
    private static final List<ResourceLocation> ORDERED_SKY_THEMES = List.of(
            THEME_WILL_DEFAULT,
            THEME_MNEMONIC_LOWTIDE,
            THEME_ARCHON_REVELATION,
            THEME_QLIPHOTH_COMMUNION,
            THEME_SILENT_ARCHON,
            THEME_APOTHEOS);
    private static final List<ResourceLocation> COMMAND_SKY_THEMES = List.of(
            THEME_WILL_DEFAULT,
            THEME_MNEMONIC_LOWTIDE,
            THEME_ARCHON_REVELATION,
            THEME_QLIPHOTH_COMMUNION,
            THEME_SILENT_ARCHON,
            THEME_APOTHEOS,
            THEME_VESPER_FIGHT,
            THEME_MYCOPHANT_NURSERY);

    public static final int CHAMBER_SPACING = 256;
    public static final int FLOOR_Y = 2;
    public static final int BASE_ROOM_RADIUS = 3;
    public static final int MAX_ROOM_RADIUS = 10;
    public static final int MAX_ROOM_TIER = 3;

    private static final String DATA_NAME = "chamber_of_will_data";
    private int nextId = 0;
    private final Map<UUID, Integer> ids = new HashMap<>();
    private final Map<UUID, ReturnPoint> returnPoints = new HashMap<>();
    private final Map<UUID, ChamberState> chamberStates = new HashMap<>();
    private final Map<UUID, ResourceLocation> skyThemeOverrides = new HashMap<>();
    private final Set<UUID> unrestrictedSkyThemeOverrides = new HashSet<>();
    private final Map<UUID, Integer> chamberRadiusOverrides = new HashMap<>();
    private final Map<UUID, Integer> builtRadii = new HashMap<>();
    /** The husk each owner's corridor gate leads back to. */
    private final Map<UUID, GatewayLink> gateways = new HashMap<>();
    /** The overworld around each owner's husk, for the walk back; taken with the room. */
    private final Map<UUID, HuskOutsideSnapshot> outside = new HashMap<>();
    /** Rooms already laid out as a keyhole; one from before the keyhole is converted once. */
    private final java.util.Set<UUID> keyholeRooms = new java.util.HashSet<>();
    /** Rooms whose four standing Braziers have been set down; never set again, so a broken one stays broken. */
    private final Set<UUID> brazierRooms = new HashSet<>();
    /** Owners whose Mind Spike has cracked their Chamber's sky; for good. */
    private final Set<UUID> crackedSkies = new HashSet<>();
    /** Owners who closed their crack over from view (sneak-use on the lodged Spike); their sky stays cracked. */
    private final Set<UUID> hiddenCracks = new HashSet<>();

    public ChamberOfWillManager() {
    }

    public static ChamberOfWillManager get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(ChamberOfWillManager::new, ChamberOfWillManager::load, null),
                DATA_NAME);
    }

    public static void teleport(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        if (player.level().dimension().equals(CHAMBER_OF_WILL)) {
            ChamberVisitService.returnFromVisit(player);
        } else {
            ChamberVisitService.beginAdminVisit(player);
        }
    }

    public void enterChamber(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        ServerLevel chamberLevel = server.getLevel(CHAMBER_OF_WILL);
        if (chamberLevel == null) {
            Hemomancy.LOGGER.error("Chamber of Will dimension '{}' is not loaded; check the dimension json.",
                    CHAMBER_OF_WILL.location());
            return;
        }

		rememberReturnPoint(player);
        refreshProgressionState(player);

        BlockPos cell = cellPos(idFor(player.getUUID()));
        ensureRoom(chamberLevel, player.getUUID());

        Vec3 dest = arborEntryDestination(cell);
        player.stopRiding();
        player.changeDimension(new DimensionTransition(chamberLevel, dest, Vec3.ZERO,
                player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
        syncTo(player);
        setDirty();
    }

    /**
     * The gateway's way in: the player arrives at the corridor's far end, facing the arbor, and will come back to
     * {@code returnTo} beside the husk however they leave.
     */
    public void enterAtGate(ServerPlayer player, Vec3 returnTo, float returnYaw) {
        ServerLevel chamberLevel = player.getServer().getLevel(CHAMBER_OF_WILL);
        if (chamberLevel == null) return;
        setReturnPoint(player.getUUID(), player.level().dimension().location(), returnTo, returnYaw);
        refreshProgressionState(player);
        BlockPos cell = cellPos(idFor(player.getUUID()));
        ensureRoom(chamberLevel, player.getUUID());
        int reach = ChamberRoomShape.reach(builtRadii.getOrDefault(player.getUUID(), BASE_ROOM_RADIUS));
        Vec3 dest = new Vec3(cell.getX() + 0.5D, cell.getY() + 1.0D, cell.getZ() + reach - 2.0D + 0.5D);
        player.stopRiding();
        player.changeDimension(new DimensionTransition(chamberLevel, dest, Vec3.ZERO,
                180.0F, 0.0F, DimensionTransition.DO_NOTHING));
        syncTo(player);
        setDirty();
    }

    public void setReturnPoint(UUID owner, ResourceLocation dimension, Vec3 at, float yaw) {
        returnPoints.put(owner, new ReturnPoint(dimension, at.x, at.y, at.z, yaw));
        setDirty();
    }

    public void linkGateway(UUID owner, ResourceLocation dimension, BlockPos husk) {
        gateways.put(owner, new GatewayLink(dimension, husk.immutable()));
        setDirty();
    }

    /** Forgets this husk as the owner's gateway; a link to another husk stands. */
    public void clearGateway(UUID owner, ResourceLocation dimension, BlockPos husk) {
        GatewayLink link = gateways.get(owner);
        if (link != null && link.dimension().equals(dimension) && link.husk().equals(husk)) {
            gateways.remove(owner);
            setDirty();
        }
    }

    public boolean hasGateway(UUID owner) {
        return gateways.containsKey(owner);
    }

    /** Keeps the overworld around the owner's husk and hands it to their gate, if its room is loaded. */
    public void storeOutside(UUID owner, HuskOutsideSnapshot snapshot, MinecraftServer server) {
        outside.put(owner, snapshot);
        setDirty();
        ServerLevel chamber = server.getLevel(CHAMBER_OF_WILL);
        if (chamber == null) return;
        BlockPos gate = cellPos(idFor(owner)).offset(0, 1, ChamberRoomShape.reach(builtRadiusFor(owner)));
        if (chamber.hasChunkAt(gate) && chamber.getBlockEntity(gate) instanceof com.vincenthuto.hemomancy.common.tile.shared.ChamberGateBlockEntity gateEntity) {
            com.vincenthuto.hemomancy.common.util.BlockEntitySync.markAndSync(gateEntity);
        }
    }

    @javax.annotation.Nullable
    public HuskOutsideSnapshot outside(UUID owner) {
        return outside.get(owner);
    }

    @javax.annotation.Nullable
    public GatewayLink gateway(UUID owner) {
        return gateways.get(owner);
    }

	public void rememberReturnPoint(ServerPlayer player) {
		returnPoints.put(player.getUUID(), new ReturnPoint(
				player.level().dimension().location(),
				player.getX(), player.getY(), player.getZ(), player.getYRot()));
		setDirty();
	}

    public void exitChamber(ServerPlayer player) {
        MinecraftServer server = player.getServer();
		VesperOrdealManager.abandonAttempt(player);
        if (ChamberVisitService.isAttuned(player)) {
            HarbingerAdvancementGranter.grantIfNotDone(player,
                    HarbingerAdvancementGranter.ADV_CHAMBER_RETURNED);
            HarbingerChapterProgression.tryCompleteLivingCovenant(player);
        }
        ReturnPoint rp = returnPoints.get(player.getUUID());
        if (rp != null) {
            ServerLevel dest = server.getLevel(ResourceKey.create(Registries.DIMENSION, rp.dimension));
            if (dest != null) {
                player.stopRiding();
                player.changeDimension(new DimensionTransition(dest, new Vec3(rp.x, rp.y, rp.z), Vec3.ZERO,
                        rp.yRot, player.getXRot(), DimensionTransition.DO_NOTHING));
                return;
            }
        }

        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.stopRiding();
        player.changeDimension(new DimensionTransition(overworld,
                new Vec3(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5),
                Vec3.ZERO, 0f, player.getXRot(), DimensionTransition.DO_NOTHING));
    }

    public int idFor(UUID uuid) {
        Integer id = ids.get(uuid);
        if (id == null) {
            id = nextId++;
            ids.put(uuid, id);
            setDirty();
        }
        return id;
    }

    public BlockPos cellPos(int id) {
        return new BlockPos(0, FLOOR_Y, CHAMBER_SPACING * id);
    }

    public ChamberState getChamberState(UUID owner) {
        return chamberStates.computeIfAbsent(owner,
                ignored -> new ChamberState(0, THEME_WILL_DEFAULT));
    }

    /** The owner's current Chamber sky theme, read without creating a Chamber record; the default when they have none. */
    public ResourceLocation skyThemeOf(UUID owner) {
        ChamberState state = chamberStates.get(owner);
        return state == null ? THEME_WILL_DEFAULT : state.skyTheme();
    }

    /** The radius a player is bound by: an operator's override, else the floor that has actually been built for them. */
    public int radiusFor(UUID owner) {
        Integer override = chamberRadiusOverrides.get(owner);
        if (override != null) return override;
        return builtRadii.getOrDefault(owner, radiusForTier(getChamberState(owner).tier()));
    }

    public static int radiusForTier(int tier) {
        return ChamberProgressionRules.radiusForTier(tier);
    }

    public static List<ResourceLocation> commandSkyThemes() {
        return COMMAND_SKY_THEMES;
    }

    public static boolean isKnownSkyTheme(ResourceLocation theme) {
        return COMMAND_SKY_THEMES.contains(theme);
    }

    public int setChamberRadiusOverride(ServerPlayer player, int radius) {
        int normalized = Math.max(BASE_ROOM_RADIUS, Math.min(MAX_ROOM_RADIUS, radius));
        chamberRadiusOverrides.put(player.getUUID(), normalized);
        setDirty();
        refreshRoomAfterRadiusChange(player);
        return normalized;
    }

    public int clearChamberRadiusOverride(ServerPlayer player) {
        chamberRadiusOverrides.remove(player.getUUID());
        refreshProgressionState(player);
        setDirty();
        refreshRoomAfterRadiusChange(player);
        return radiusFor(player.getUUID());
    }

    private void refreshRoomAfterRadiusChange(ServerPlayer player) {
        if (player.level() instanceof ServerLevel chamberLevel
                && chamberLevel.dimension().equals(CHAMBER_OF_WILL)) {
            RoomGrowth growth = ensureRoom(chamberLevel, player.getUUID());
            if (growth.expandedFromExistingRoom()) {
                playExpansionEffects(chamberLevel,
                        cellPos(idFor(player.getUUID())), growth);
            }
        }
        syncTo(player);
    }

    public ResourceLocation setSkyThemeOverride(ServerPlayer player, ResourceLocation skyTheme) {
        if (!isKnownSkyTheme(skyTheme)) {
            return null;
        }
        skyThemeOverrides.put(player.getUUID(), skyTheme);
        unrestrictedSkyThemeOverrides.add(player.getUUID());
        refreshProgressionState(player);
        syncTo(player);
        setDirty();
        return skyTheme;
    }

    public ResourceLocation cycleSkyThemeOverride(ServerPlayer player, int direction) {
        ResourceLocation current = skyThemeOverrides.getOrDefault(
                player.getUUID(), getChamberState(player.getUUID()).skyTheme());
        int currentIndex = ORDERED_SKY_THEMES.indexOf(current);
        if (currentIndex < 0) {
            currentIndex = 0;
        }
        int nextIndex = Math.floorMod(currentIndex + direction, ORDERED_SKY_THEMES.size());
        return setSkyThemeOverride(player, ORDERED_SKY_THEMES.get(nextIndex));
    }

    public ResourceLocation clearSkyThemeOverride(ServerPlayer player) {
        skyThemeOverrides.remove(player.getUUID());
        unrestrictedSkyThemeOverrides.remove(player.getUUID());
        refreshProgressionState(player);
        syncTo(player);
        setDirty();
        return getChamberState(player.getUUID()).skyTheme();
    }

    public ProgressionRefresh refreshProgressionState(ServerPlayer player) {
        ChamberState current = getChamberState(player.getUUID());
        ChamberState next = applySkyThemeOverride(player, progressionState(player));
        ChamberProgressionRules.Refresh comparison = ChamberProgressionRules.compare(
                toRuleState(current), toRuleState(next));
        if (!current.equals(next)) {
            chamberStates.put(player.getUUID(), next);
            setDirty();
        }
        return new ProgressionRefresh(comparison.tierChanged(), comparison.radiusIncreased(),
                comparison.themeChanged());
    }

    private ChamberState applySkyThemeOverride(ServerPlayer player, ChamberState state) {
        ResourceLocation override = skyThemeOverrides.get(player.getUUID());
        if (override != null && isKnownSkyTheme(override)
                && (unrestrictedSkyThemeOverrides.contains(player.getUUID())
                || availableSkyThemes(player).contains(override))) {
            return new ChamberState(state.tier(), override);
        }
        if (override != null) {
            skyThemeOverrides.remove(player.getUUID());
            unrestrictedSkyThemeOverrides.remove(player.getUUID());
            setDirty();
        }
        return state;
    }

    private static ChamberState progressionState(ServerPlayer player) {
        ChamberProgressionRules.State state = ChamberProgressionRules.stateFor(progressionFacts(player));
        return new ChamberState(state.tier(), Hemomancy.rloc(state.theme()));
    }

    private static ChamberProgressionRules.Facts progressionFacts(ServerPlayer player) {
        int degree = HemoCapabilityAccess.getPlayerDegreeNumber(player);
        boolean qliphothDone = HemoCapabilityAccess.getInitiatoryDegree(player).isQliphothCommunionDone() || HemoCapabilityAccess.getInitiatoryDegree(player).getTotalPomesConsumed() >= 9;
        boolean qliphothStarted = qliphothDone
                || qliphothPomeCount(player) > 0
                || hasActiveQliphothBloom(player);
        EnumArchonPath archonPath = HemoCapabilityAccess.getInitiatoryDegree(player).getArchonPath();

		return new ChamberProgressionRules.Facts(degree,
				HarbingerAdvancementGranter.isVeinMasonFirstScarLearned(player), qliphothStarted,
                HarbingerPathPermissions.isSilentium(degree, archonPath),
                HarbingerPathPermissions.isApotheos(degree, archonPath));
    }

    public List<ResourceLocation> availableSkyThemes(ServerPlayer player) {
        return ChamberProgressionRules.availableThemes(progressionFacts(player)).stream()
                .map(Hemomancy::rloc)
                .toList();
    }

    public ResourceLocation cycleAvailableSkyTheme(ServerPlayer player) {
        List<ResourceLocation> available = availableSkyThemes(player);
        if (available.size() <= 1) return null;
        ResourceLocation current = getChamberState(player.getUUID()).skyTheme();
        int nextIndex = com.vincenthuto.hemomancy.common.event.worldevent.OrbOfPerspectiveRules
                .nextThemeIndex(available.indexOf(current), available.size());
        ResourceLocation next = available.get(nextIndex);
        skyThemeOverrides.put(player.getUUID(), next);
        unrestrictedSkyThemeOverrides.remove(player.getUUID());
        refreshProgressionState(player);
        syncTo(player);
        setDirty();
        return next;
    }

    private static ChamberProgressionRules.State toRuleState(ChamberState state) {
        return new ChamberProgressionRules.State(state.tier(), state.skyTheme().getPath());
    }

    /** The radius of the floor actually built for this owner. */
    public int builtRadiusFor(UUID owner) {
        return builtRadii.getOrDefault(owner, BASE_ROOM_RADIUS);
    }

    public static int pomeCountFor(ServerPlayer player) {
        return qliphothPomeCount(player);
    }

    private static int qliphothPomeCount(ServerPlayer player) {
        return HemoCapabilityAccess.getInitiatoryDegree(player).isQliphothCommunionDone() ? 9 : HemoCapabilityAccess.getInitiatoryDegree(player).getTotalPomesConsumed();
    }

    private static boolean hasActiveQliphothBloom(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        QliphothBloomSavedData data = QliphothBloomSavedData.get(server.overworld());
        UUID owner = player.getUUID();
        for (QliphothBloomSavedData.BloomEntry bloom : data.getBlooms()) {
            if (owner.equals(bloom.ownerUUID())) {
                return true;
            }
        }
        return false;
    }

    public RoomGrowth ensureRoom(ServerLevel level, UUID owner) {
        BlockPos center = cellPos(idFor(owner));
        ServerPlayer onlineOwner = level.getServer().getPlayerList().getPlayer(owner);
        int requestedRadius = onlineOwner == null
                ? Math.max(BASE_ROOM_RADIUS, builtRadii.getOrDefault(owner, BASE_ROOM_RADIUS))
                : chamberRadiusOverrides.getOrDefault(owner,
                        ChamberVisitRules.radiusForDegree(HemoCapabilityAccess.getPlayerDegreeNumber(onlineOwner)));
        return buildRoom(level, owner, onlineOwner, requestedRadius);
    }

    /** Builds out the owner's room to {@code requestedRadius}: outward only, and never over anything already there. */
    public RoomGrowth buildRoom(ServerLevel level, UUID owner, @javax.annotation.Nullable ServerPlayer onlineOwner, int requestedRadius) {
        BlockPos center = cellPos(idFor(owner));
        int previousRadius = builtRadii.getOrDefault(owner, -1);
        if (previousRadius >= 0 && keyholeRooms.add(owner)) convertToKeyhole(level, center, previousRadius);
        else keyholeRooms.add(owner);
        int radius = ChamberExpansionRules.nextBuiltRadius(previousRadius, requestedRadius);

        ensureArborOfWill(level, owner);
        if (radius <= previousRadius) {
            ensurePairedWarpChair(level, owner, center, onlineOwner);
            ensureGate(level, owner, center, previousRadius, radius);
            ensureBraziers(level, owner, center, previousRadius);
            return RoomGrowth.NONE;
        }

        BlockState floor = BlockInit.blood_wood_planks.get().defaultBlockState();
        BlockState light = BlockInit.sporite_crystal.get().defaultBlockState();

        if (previousRadius >= BASE_ROOM_RADIUS) {
            for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.markerOffsets(previousRadius)) {
                BlockPos marker = center.offset(offset.x(), 0, offset.z());
                BlockState state = level.getBlockState(marker);
                if (state.is(BlockInit.sporite_crystal.get())) {
                    level.setBlockAndUpdate(marker, floor);
                }
            }
        } else {
            for (int migratedRadius = BASE_ROOM_RADIUS; migratedRadius < radius; migratedRadius++) {
                for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.markerOffsets(migratedRadius)) {
                    BlockPos marker = center.offset(offset.x(), 0, offset.z());
                    BlockState state = level.getBlockState(marker);
                    if (state.is(BlockInit.sporite_crystal.get())) {
                        level.setBlockAndUpdate(marker, floor);
                    }
                }
            }
        }

        for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.floorBand(previousRadius, radius)) {
            BlockPos floorPos = center.offset(offset.x(), 0, offset.z());
            BlockState existing = level.getBlockState(floorPos);
            if (existing.isAir()) {
                level.setBlockAndUpdate(floorPos, floor);
            }
        }

        for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.markerOffsets(radius)) {
            setLightIfReplaceable(level, center.offset(offset.x(), 0, offset.z()), light);
        }
        builtRadii.put(owner, radius);
        ensurePairedWarpChair(level, owner, center, onlineOwner);
        ensureGate(level, owner, center, previousRadius, radius);
        ensureBraziers(level, owner, center, radius);
        setDirty();
        return new RoomGrowth(previousRadius, radius);
    }

    /**
     * Sets the room's four standing Braziers down once, one block above the floor and only into air, facing the Arbor.
     * A room built before they existed gets them on its next build; one that has had them never gets them again.
     */
    private void ensureBraziers(ServerLevel level, UUID owner, BlockPos center, int radius) {
        if (!brazierRooms.add(owner)) return;
        for (int[] offset : ChamberExpansionRules.brazierOffsets(radius)) {
            BlockPos pos = center.offset(offset[0], 1, offset[1]);
            if (!level.getBlockState(pos).isAir()) continue;
            Direction facing = Direction.getNearest(-offset[0], 0, -offset[1]);
            level.setBlockAndUpdate(pos, BlockInit.iron_brazier.get().defaultBlockState()
                    .setValue(com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock.FACING, facing));
        }
        setDirty();
    }

    /** Whether this owner's Mind Spike has cracked their Chamber's sky. */
    public boolean skyCracked(UUID owner) {
        return crackedSkies.contains(owner);
    }

    /** Cracks the owner's sky for good; false when it was already cracked. */
    public boolean crackSky(UUID owner) {
        if (!crackedSkies.add(owner)) return false;
        setDirty();
        return true;
    }

    /** Whether the owner has closed their crack over from view. */
    public boolean crackHidden(UUID owner) {
        return hiddenCracks.contains(owner);
    }

    /** Whether the crack is in the owner's sky to be seen and cut: cracked and not hidden. */
    public boolean crackShown(UUID owner) {
        return skyCracked(owner) && !crackHidden(owner);
    }

    /** Hides a shown crack or shows a hidden one; returns whether it is hidden now. A whole sky has nothing to hide. */
    public boolean toggleCrackHidden(UUID owner) {
        if (!skyCracked(owner)) return false;
        if (!hiddenCracks.remove(owner)) hiddenCracks.add(owner);
        setDirty();
        return hiddenCracks.contains(owner);
    }

    /**
     * Whether the player stands in their own room of the Chamber: in the dimension, and over their own cell's built
     * floor (circle or corridor) or within a block and a half of its edge.
     */
    public static boolean inOwnRoom(ServerPlayer player) {
        if (!player.level().dimension().equals(CHAMBER_OF_WILL) || player.getServer() == null) return false;
        ChamberOfWillManager manager = get(player.getServer());
        if (!manager.ids.containsKey(player.getUUID())) return false;
        BlockPos cell = manager.cellPos(manager.idFor(player.getUUID()));
        if (player.getY() < cell.getY() - 2) return false;
        return ChamberRoomShape.near(player.getX() - (cell.getX() + 0.5D), player.getZ() - (cell.getZ() + 0.5D),
                manager.builtRadiusFor(player.getUUID()), 1.5D);
    }

    /**
     * Whether a fight, ordeal or finale holds the player: a professor's stage or the Ringmaster's finale, as block
     * placement already refuses, and the Vesper and Mycophant fights.
     */
    public static boolean encounterRunning(ServerPlayer player) {
        return com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.isInOrdeal(player)
                || com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.isInFinale(player)
                || VesperOrdealManager.isActive(player)
                || MycophantEncounterManager.isActive(player);
    }

    /** A room built as a square before the keyhole: its corners go if still bare floor, and the keyhole's floor goes in. */
    private void convertToKeyhole(ServerLevel level, BlockPos center, int radius) {
        BlockState floor = BlockInit.blood_wood_planks.get().defaultBlockState();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (ChamberRoomShape.contains(x, z, radius)) continue;
                BlockPos pos = center.offset(x, 0, z);
                BlockState state = level.getBlockState(pos);
                if (state.is(BlockInit.blood_wood_planks.get()) || state.is(BlockInit.sporite_crystal.get())) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.floorBand(-1, radius)) {
            BlockPos pos = center.offset(offset.x(), 0, offset.z());
            if (level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, floor);
        }
        // Its old lights sat at the square's corners; the keyhole's go on the circle.
        BlockState light = BlockInit.sporite_crystal.get().defaultBlockState();
        for (ChamberExpansionRules.Offset offset : ChamberExpansionRules.markerOffsets(radius)) {
            setLightIfReplaceable(level, center.offset(offset.x(), 0, offset.z()), light);
        }
        setDirty();
    }

    /** Keeps the gate on the corridor's last row, moving it when the room has grown. */
    private static void ensureGate(ServerLevel level, UUID owner, BlockPos center, int previousRadius, int radius) {
        if (previousRadius >= BASE_ROOM_RADIUS && previousRadius != radius) {
            BlockPos old = center.offset(0, 1, ChamberRoomShape.reach(previousRadius));
            if (level.getBlockState(old).is(BlockInit.chamber_gate.get())) level.removeBlock(old, false);
        }
        BlockPos gatePos = center.offset(0, 1, ChamberRoomShape.reach(radius));
        if (!level.getBlockState(gatePos).is(BlockInit.chamber_gate.get())) {
            level.destroyBlock(gatePos, true);
            level.setBlockAndUpdate(gatePos, BlockInit.chamber_gate.get().defaultBlockState());
        }
        if (level.getBlockEntity(gatePos) instanceof com.vincenthuto.hemomancy.common.tile.shared.ChamberGateBlockEntity gate) {
            gate.configure(owner, radius);
        }
    }

    private static void ensurePairedWarpChair(ServerLevel level, UUID owner, BlockPos center,
            ServerPlayer onlineOwner) {
        if (onlineOwner == null || !ChamberVisitService.isChairBound(onlineOwner)) return;
        removeLegacyPairedWarpChair(level, owner, center);
        BlockPos chairPos = WarpChairStructureRules.pairedChairPos(center);
        Direction facing = WarpChairStructureRules.facingAwayFrom(center, chairPos);
        WarpChairBlock.placePaired(level, chairPos, facing, owner);
    }

    private static void removeLegacyPairedWarpChair(ServerLevel level, UUID owner, BlockPos center) {
        BlockPos legacyPos = WarpChairStructureRules.legacyPairedChairPos(center);
        if (level.getBlockEntity(legacyPos) instanceof com.vincenthuto.hemomancy.common.tile.harbinger.functional.WarpChairBlockEntity chair
                && chair.isPaired() && chair.owner().filter(owner::equals).isPresent()) {
            level.removeBlock(legacyPos, false);
        }
    }

    /** Reconciles the owner's single persistent presentation anchor at the exact cell centre. */
    public ArborOfWillEntity ensureArborOfWill(ServerLevel level, UUID owner) {
        BlockPos center = cellPos(idFor(owner));
        Vec3 position = new Vec3(center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D);
        AABB search = new AABB(position, position).inflate(3.0D, 2.0D, 3.0D);
        List<ArborOfWillEntity> owned = level.getEntitiesOfClass(ArborOfWillEntity.class, search,
                arbor -> arbor.ownerId().filter(owner::equals).isPresent());
        ArborOfWillEntity arbor = owned.stream().findFirst().orElse(null);
        for (int i = 1; i < owned.size(); i++) owned.get(i).discard();
        if (arbor == null) {
            arbor = EntityInit.arbor_of_will.get().create(level);
            if (arbor == null) throw new IllegalStateException("Unable to create Arbor of Will anchor");
            arbor.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
            level.addFreshEntity(arbor);
        } else if (arbor.position().distanceToSqr(position) > 0.01D) {
            arbor.teleportTo(position.x, position.y, position.z);
        }
        arbor.setSpiked(skyCracked(owner));
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) arbor.configure(player,
                ChamberVisitRules.radiusForDegree(HemoCapabilityAccess.getPlayerDegreeNumber(player)),
                qliphothPomeCount(player));
        return arbor;
    }

    private static Vec3 arborEntryDestination(BlockPos cell) {
        return new Vec3(cell.getX() + 0.5D, cell.getY() + 1.0D, cell.getZ() + 3.0D);
    }

    private static void setLightIfReplaceable(ServerLevel level, BlockPos pos, BlockState light) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(BlockInit.blood_wood_planks.get())) {
            level.setBlockAndUpdate(pos, light);
        }
    }

    // HIGH keeps the Chamber ahead of the other level tick handlers, as when the mod constructor
    // registered it.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLevelTick(LevelTickEvent.Post event) {
        tick(event.getLevel());
    }

    public static void tick(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!serverLevel.dimension().equals(CHAMBER_OF_WILL)) {
            return;
        }
        if (serverLevel.getGameTime() % 40 != 0) {
            return;
        }

        MinecraftServer server = serverLevel.getServer();
        ChamberOfWillManager manager = get(server);
        for (ServerPlayer player : serverLevel.players()) {
			if (MycophantEncounterManager.tickArenaPlayer(player, serverLevel)) {
				continue;
			}
			if (VesperOrdealManager.tickArenaPlayer(player, serverLevel)) {
				continue;
			}
			if (com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.tickArenaPlayer(player, serverLevel)) {
				continue;
			}
			if (com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.tickArenaPlayer(player, serverLevel)) {
				continue;
			}
            ProgressionRefresh refresh = manager.refreshProgressionState(player);
            RoomGrowth growth = manager.ensureRoom(serverLevel, player.getUUID());
            if (refresh.radiusIncreased() && growth.expandedFromExistingRoom()) {
                playExpansionEffects(serverLevel, manager.cellPos(manager.idFor(player.getUUID())), growth);
            }
            manager.syncIfChanged(player);

            if (player.isCreative() || player.isSpectator()) {
                continue;
            }
            BlockPos cell = manager.cellPos(manager.idFor(player.getUUID()));
            boolean outOfBounds = !ChamberRoomShape.near(player.getX() - (cell.getX() + 0.5D),
                    player.getZ() - (cell.getZ() + 0.5D), manager.radiusFor(player.getUUID()), 1.5D)
                    || player.getY() < cell.getY() - 8;
            if (outOfBounds && !com.vincenthuto.hemomancy.common.block.shared.LidlessPassageService.isCrossing(player)) {
                rescuePlayerToCell(player, serverLevel, cell, manager.radiusFor(player.getUUID()));
            }
        }
    }

    public void syncTo(ServerPlayer player) {
        ChamberSnapshot snapshot = snapshot(player);
        SENT.changed(player, snapshot);
        send(player, snapshot);
    }

    /** The 40-tick pass: sends the Chamber state only when it changed since the player last had it (FX-14). */
    public void syncIfChanged(ServerPlayer player) {
        ChamberSnapshot snapshot = snapshot(player);
        if (SENT.changed(player, snapshot)) send(player, snapshot);
    }

    private ChamberSnapshot snapshot(ServerPlayer player) {
        ChamberState state = getChamberState(player.getUUID());
        PacketSyncVesperFightScene scene;
        if (VesperOrdealManager.isActive(player)) {
            scene = PacketSyncVesperFightScene.activate(VesperOrdealManager.arenaCenter(player));
        } else if (THEME_VESPER_FIGHT.equals(state.skyTheme())) {
            scene = PacketSyncVesperFightScene.activate(cellPos(idFor(player.getUUID())));
        } else {
            scene = PacketSyncVesperFightScene.clearScene();
        }
        return new ChamberSnapshot(state.skyTheme(), state.tier(), radiusFor(player.getUUID()),
                // the client is told the crack as it shows: a hidden crack reads as a whole sky there
                qliphothPomeCount(player), crackShown(player.getUUID()), scene);
    }

    private static void send(ServerPlayer player, ChamberSnapshot snapshot) {
        PacketHandler.sendToPlayer(player, new PacketSyncChamberOfWill(
                snapshot.skyTheme(), snapshot.tier(), snapshot.radius(), snapshot.pomes(), snapshot.skyCracked()));
        PacketHandler.sendToPlayer(player, snapshot.scene());
    }

    /**
     * Sends a Vesper fight scene outside the 40-tick pass (entering, leaving or ending the ordeal) and forgets what
     * the pass last sent, so its next run resends the whole Chamber state and the two cannot disagree (FX-14).
     */
    public static void sendScene(ServerPlayer player, PacketSyncVesperFightScene scene) {
        PacketHandler.sendToPlayer(player, scene);
        SENT.forget(player);
    }

    public static void logout(net.minecraft.world.entity.player.Player player) {
        SENT.forget(player);
    }

    public static void clearSessionState() {
        SENT.clear();
    }

    public static void syncFor(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server != null) {
            ChamberOfWillManager manager = get(server);
            ProgressionRefresh refresh = manager.refreshProgressionState(player);
            if (player.level() instanceof ServerLevel chamberLevel
                    && chamberLevel.dimension().equals(CHAMBER_OF_WILL)) {
                RoomGrowth growth = manager.ensureRoom(chamberLevel, player.getUUID());
                if (refresh.radiusIncreased() && growth.expandedFromExistingRoom()) {
                    playExpansionEffects(chamberLevel,
                            manager.cellPos(manager.idFor(player.getUUID())), growth);
                }
            }
            manager.syncTo(player);
        }
    }

    public static ProgressionRefresh refreshProgressionNow(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return ProgressionRefresh.NONE;
        ChamberOfWillManager manager = get(server);
        ProgressionRefresh refresh = manager.refreshProgressionState(player);
        if (!refresh.changed()) return refresh;

        if (refresh.radiusIncreased() && player.level() instanceof ServerLevel chamberLevel
                && chamberLevel.dimension().equals(CHAMBER_OF_WILL)) {
            RoomGrowth growth = manager.ensureRoom(chamberLevel, player.getUUID());
            if (growth.expandedFromExistingRoom()) {
                playExpansionEffects(chamberLevel,
                        manager.cellPos(manager.idFor(player.getUUID())), growth);
            }
        }
        manager.syncTo(player);
        return refresh;
    }

    private static void playExpansionEffects(ServerLevel level, BlockPos center, RoomGrowth growth) {
        int radius = growth.currentRadius();
        List<ChamberRoomShape.Point> edge = ChamberRoomShape.outline(radius, Math.max(16, radius * 4));
        for (int i = 0; i < edge.size(); i++) {
            ChamberRoomShape.Point point = edge.get(i);
            double x = center.getX() + 0.5D + point.dx();
            double z = center.getZ() + 0.5D + point.dz();
            if (i % 2 == 0) {
                level.sendParticles(HemoParticleData.bloodCell(new ParticleColor(131, 0, 0)),
                        x, center.getY() + 0.25D, z, 1, 0.08D, 0.06D, 0.08D, 0.01D);
            } else {
                level.sendParticles(HemoParticleData.serpent(new ParticleColor(70, 0, 12)),
                        x, center.getY() + 0.2D, z, 1, 0.05D, 0.03D, 0.05D, 0.005D);
            }
        }
        level.playSound(null, center, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.65F, 0.7F);
        level.playSound(null, center, SoundEvents.TUFF_PLACE, SoundSource.BLOCKS, 0.45F, 0.8F);
    }

    public static void rescuePlayerToCell(ServerPlayer player, ServerLevel level, BlockPos cell, int radius) {
        Vec3 destination = findSafeCellDestination(level, cell, radius);
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(destination.x, destination.y, destination.z);
    }

    private static Vec3 findSafeCellDestination(ServerLevel level, BlockPos cell, int maxRadius) {
        for (int radius = 0; radius <= maxRadius; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) {
                        continue;
                    }
                    BlockPos floor = cell.offset(x, 0, z);
                    if (isSafeLanding(level, floor)) {
                        return new Vec3(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 0.5);
                    }
                }
            }
        }

        level.setBlockAndUpdate(cell, Blocks.BONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(cell.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(cell.above(2), Blocks.AIR.defaultBlockState());
        return new Vec3(cell.getX() + 0.5, cell.getY() + 1, cell.getZ() + 0.5);
    }

    private static boolean isSafeLanding(ServerLevel level, BlockPos floor) {
        BlockPos feet = floor.above();
        BlockPos head = floor.above(2);
        return level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("nextId", nextId);

        ListTag idList = new ListTag();
        ids.forEach((uuid, id) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putInt("id", id);
            idList.add(entry);
        });
        tag.put("ids", idList);

        ListTag returnList = new ListTag();
        returnPoints.forEach((uuid, rp) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("dim", rp.dimension.toString());
            entry.putDouble("x", rp.x);
            entry.putDouble("y", rp.y);
            entry.putDouble("z", rp.z);
            entry.putFloat("yRot", rp.yRot);
            returnList.add(entry);
        });
        tag.put("returns", returnList);

        ListTag stateList = new ListTag();
        chamberStates.forEach((uuid, state) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putInt("tier", state.tier());
            entry.putString("skyTheme", state.skyTheme().toString());
            stateList.add(entry);
        });
        tag.put("states", stateList);

        ListTag overrideList = new ListTag();
        skyThemeOverrides.forEach((uuid, theme) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("skyTheme", theme.toString());
            overrideList.add(entry);
        });
        tag.put("skyThemeOverrides", overrideList);

        ListTag unrestrictedOverrideList = new ListTag();
        for (UUID uuid : unrestrictedSkyThemeOverrides) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            unrestrictedOverrideList.add(entry);
        }
        tag.put("unrestrictedSkyThemeOverrides", unrestrictedOverrideList);

        ListTag gatewayList = new ListTag();
        gateways.forEach((uuid, link) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putString("dimension", link.dimension().toString());
            entry.putLong("pos", link.husk().asLong());
            gatewayList.add(entry);
        });
        tag.put("gateways", gatewayList);

        ListTag outsideList = new ListTag();
        outside.forEach((uuid, snapshot) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            snapshot.write(entry);
            outsideList.add(entry);
        });
        tag.put("outside", outsideList);

        ListTag keyholeList = new ListTag();
        for (UUID uuid : keyholeRooms) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            keyholeList.add(entry);
        }
        tag.put("keyholeRooms", keyholeList);
        tag.put("brazierRooms", uuidList(brazierRooms));
        tag.put("crackedSkies", uuidList(crackedSkies));
        tag.put("hiddenCracks", uuidList(hiddenCracks));

        ListTag radiusOverrideList = new ListTag();
        chamberRadiusOverrides.forEach((uuid, radius) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putInt("radius", radius);
            radiusOverrideList.add(entry);
        });
        tag.put("chamberRadiusOverrides", radiusOverrideList);

        ListTag builtRadiusList = new ListTag();
        builtRadii.forEach((uuid, radius) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            entry.putInt("radius", radius);
            builtRadiusList.add(entry);
        });
        tag.put("builtRadii", builtRadiusList);

        return tag;
    }

    public static ChamberOfWillManager load(CompoundTag tag, HolderLookup.Provider registries) {
        ChamberOfWillManager manager = new ChamberOfWillManager();
        manager.nextId = tag.getInt("nextId");

        for (Tag t : tag.getList("ids", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            manager.ids.put(entry.getUUID("uuid"), entry.getInt("id"));
        }

        for (Tag t : tag.getList("returns", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            manager.returnPoints.put(entry.getUUID("uuid"), new ReturnPoint(
                    ResourceLocation.parse(entry.getString("dim")),
                    entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z"), entry.getFloat("yRot")));
        }

        for (Tag t : tag.getList("states", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            ResourceLocation theme = entry.contains("skyTheme")
                    ? ResourceLocation.parse(entry.getString("skyTheme"))
                    : THEME_WILL_DEFAULT;
            manager.chamberStates.put(entry.getUUID("uuid"),
                    new ChamberState(entry.getInt("tier"), theme));
        }

        for (Tag t : tag.getList("skyThemeOverrides", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            try {
                ResourceLocation theme = ResourceLocation.parse(entry.getString("skyTheme"));
                if (isKnownSkyTheme(theme)) {
                    manager.skyThemeOverrides.put(entry.getUUID("uuid"), theme);
                }
            } catch (RuntimeException ignored) {
            }
        }

        for (Tag t : tag.getList("unrestrictedSkyThemeOverrides", Tag.TAG_COMPOUND)) {
            manager.unrestrictedSkyThemeOverrides.add(((CompoundTag) t).getUUID("uuid"));
        }

        for (Tag t : tag.getList("chamberRadiusOverrides", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            manager.chamberRadiusOverrides.put(entry.getUUID("uuid"),
                    Math.max(BASE_ROOM_RADIUS, Math.min(MAX_ROOM_RADIUS, entry.getInt("radius"))));
        }

        for (Tag t : tag.getList("gateways", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            manager.gateways.put(entry.getUUID("uuid"), new GatewayLink(
                    ResourceLocation.parse(entry.getString("dimension")), BlockPos.of(entry.getLong("pos"))));
        }

        for (Tag t : tag.getList("outside", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            HuskOutsideSnapshot snapshot = HuskOutsideSnapshot.read(entry);
            if (snapshot != null) manager.outside.put(entry.getUUID("uuid"), snapshot);
        }

        for (Tag t : tag.getList("keyholeRooms", Tag.TAG_COMPOUND)) {
            manager.keyholeRooms.add(((CompoundTag) t).getUUID("uuid"));
        }
        for (Tag t : tag.getList("brazierRooms", Tag.TAG_COMPOUND)) {
            manager.brazierRooms.add(((CompoundTag) t).getUUID("uuid"));
        }
        for (Tag t : tag.getList("crackedSkies", Tag.TAG_COMPOUND)) {
            manager.crackedSkies.add(((CompoundTag) t).getUUID("uuid"));
        }
        for (Tag t : tag.getList("hiddenCracks", Tag.TAG_COMPOUND)) {
            manager.hiddenCracks.add(((CompoundTag) t).getUUID("uuid"));
        }

        for (Tag t : tag.getList("builtRadii", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            manager.builtRadii.put(entry.getUUID("uuid"),
                    Math.max(BASE_ROOM_RADIUS, entry.getInt("radius")));
        }

        return manager;
    }

    /** A set of owners in the keyholeRooms layout: one compound per owner holding its "uuid". */
    private static ListTag uuidList(Set<UUID> owners) {
        ListTag list = new ListTag();
        for (UUID uuid : owners) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("uuid", uuid);
            list.add(entry);
        }
        return list;
    }

    public record ChamberState(int tier, ResourceLocation skyTheme) {
        public ChamberState {
            tier = Math.max(0, Math.min(MAX_ROOM_TIER, tier));
            if (skyTheme == null) {
                skyTheme = THEME_WILL_DEFAULT;
            }
        }
    }

    public record ProgressionRefresh(boolean tierChanged, boolean radiusIncreased, boolean themeChanged) {
        public static final ProgressionRefresh NONE = new ProgressionRefresh(false, false, false);

        public boolean changed() {
            return tierChanged || themeChanged;
        }
    }

    public record RoomGrowth(int previousRadius, int currentRadius) {
        public static final RoomGrowth NONE = new RoomGrowth(BASE_ROOM_RADIUS, BASE_ROOM_RADIUS);

        public boolean expandedFromExistingRoom() {
            return previousRadius >= BASE_ROOM_RADIUS && currentRadius > previousRadius;
        }
    }

    /** The husk an owner's corridor gate leads back to. */
    public record GatewayLink(ResourceLocation dimension, BlockPos husk) {
    }

    private record ReturnPoint(ResourceLocation dimension, double x, double y, double z, float yRot) {
    }
}
