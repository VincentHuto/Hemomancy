package com.vincenthuto.hemomancy.gametest;

import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarType;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.ScarsContainer;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.EnumSkillStates;
import com.vincenthuto.hemomancy.common.encounter.ChamberExpansionRules;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.encounter.carve.ChamberCrackRules;
import com.vincenthuto.hemomancy.common.encounter.carve.MindSpikePlanting;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.entity.utility.ArborOfWillEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.RecipeInit;
import com.vincenthuto.hemomancy.common.init.ScarInit;
import com.vincenthuto.hemomancy.common.init.SkillPointInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.network.scar.ScarCarveStatePacket;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Scar carving in the Chamber of Will (2026-11-29): the four standing Braziers every room gets once, the Mind Spike
 * that cracks its owner's sky, and the carve itself, driven by setting the carver's look and calling the session's
 * cut and tick (a test player is never ticked). Tests that enter the Chamber run in their own batch, since the dimension and its visits
 * are server-wide; each builds and uses its own owner's room.
 */
@GameTestHolder("scar_carving_validation")
@PrefixGameTestTemplate(false)
public final class ScarCarvingGameTests {
    static final String NAMESPACE = "scar_carving_validation";
    static final String ROOM = "open_room";
    private static final String CHAMBER_BATCH = "scar_carving_chamber";
    private static final String VISIT_MODE = "hemomancy:chamber_visit_mode";

    private static ChamberOfWillManager manager(GameTestHelper h) {
        return ChamberOfWillManager.get(h.getLevel().getServer());
    }

    // ── Braziers ─────────────────────────────────────────────────────────────

    private static int braziers(ServerLevel level, BlockPos cell) {
        int count = 0;
        int span = ChamberOfWillManager.MAX_ROOM_RADIUS + 1;
        for (int x = -span; x <= span; x++) {
            for (int z = -span; z <= span; z++) {
                if (level.getBlockState(cell.offset(x, 1, z)).is(BlockInit.iron_brazier.get())) count++;
            }
        }
        return count;
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void newRoomHasFourBraziers(GameTestHelper h) {
        ServerLevel chamber = ChamberFixtures.require(h);
        UUID owner = UUID.randomUUID();
        manager(h).buildRoom(chamber, owner, null, 5);
        BlockPos cell = manager(h).cellPos(manager(h).idFor(owner));
        h.assertTrue(braziers(chamber, cell) == 4, "four Braziers, found " + braziers(chamber, cell));
        for (int[] offset : ChamberExpansionRules.brazierOffsets(5)) {
            BlockPos pos = cell.offset(offset[0], 1, offset[1]);
            h.assertTrue(chamber.getBlockState(pos).is(BlockInit.iron_brazier.get()), "a Brazier at " + offset[0] + "," + offset[1]);
            h.assertTrue(chamber.getBlockState(pos.below()).is(BlockInit.blood_wood_planks.get()), "standing on the floor");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void roomBuiltBeforeBraziersGetsThemOnce(GameTestHelper h) {
        ServerLevel chamber = ChamberFixtures.require(h);
        UUID owner = UUID.randomUUID();
        manager(h).buildRoom(chamber, owner, null, 4);
        BlockPos cell = manager(h).cellPos(manager(h).idFor(owner));
        // A room from before the Braziers: none stand, and its save does not know them.
        for (int[] offset : ChamberExpansionRules.brazierOffsets(4)) {
            chamber.setBlock(cell.offset(offset[0], 1, offset[1]), Blocks.AIR.defaultBlockState(), 3);
        }
        CompoundTag saved = manager(h).save(new CompoundTag(), chamber.registryAccess());
        saved.remove("brazierRooms");
        ChamberOfWillManager reloaded = ChamberOfWillManager.load(saved, chamber.registryAccess());
        reloaded.buildRoom(chamber, owner, null, 4);
        h.assertTrue(braziers(chamber, cell) == 4, "the old room gets its four, found " + braziers(chamber, cell));
        int[] first = ChamberExpansionRules.brazierOffsets(4).get(0);
        chamber.setBlock(cell.offset(first[0], 1, first[1]), Blocks.AIR.defaultBlockState(), 3);
        reloaded.buildRoom(chamber, owner, null, 4);
        h.assertTrue(braziers(chamber, cell) == 3, "and only once, found " + braziers(chamber, cell));
        ChamberOfWillManager again = ChamberOfWillManager.load(reloaded.save(new CompoundTag(), chamber.registryAccess()),
                chamber.registryAccess());
        again.buildRoom(chamber, owner, null, 4);
        h.assertTrue(braziers(chamber, cell) == 3, "nor after a reload, found " + braziers(chamber, cell));
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void brokenBrazierIsNotReplaced(GameTestHelper h) {
        ServerLevel chamber = ChamberFixtures.require(h);
        UUID owner = UUID.randomUUID();
        manager(h).buildRoom(chamber, owner, null, 4);
        BlockPos cell = manager(h).cellPos(manager(h).idFor(owner));
        int[] first = ChamberExpansionRules.brazierOffsets(4).get(0);
        chamber.destroyBlock(cell.offset(first[0], 1, first[1]), false);
        var growth = manager(h).buildRoom(chamber, owner, null, 7);
        h.assertTrue(growth.expandedFromExistingRoom(), "the room grew");
        h.assertTrue(braziers(chamber, cell) == 3, "the broken one stays broken, found " + braziers(chamber, cell));
        h.succeed();
    }

    // ── The Mind Spike ───────────────────────────────────────────────────────

    /** A D4 Harbinger with active blood, on an admin visit to their own room, the Spike in hand. */
    private static ServerPlayer visitor(GameTestHelper h) {
        ChamberFixtures.require(h);
        ServerPlayer player = DuctilisGameTests.player(h);
        HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(MindSpikePlanting.DEGREE);
        HemoCapabilityAccess.getBloodVolume(player).setActive(true);
        h.assertTrue(ChamberVisitService.beginAdminVisit(player), "the visit starts");
        ChamberFixtures.arrived(player);
        h.assertTrue(player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL), "in the Chamber");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.mind_spike.get()));
        return player;
    }

    /** The owner's Arbor, bound to them: a test player is not on the server's list, so the room's pass cannot bind it. */
    private static ArborOfWillEntity arbor(ServerPlayer owner) {
        ServerLevel chamber = owner.serverLevel();
        ChamberOfWillManager manager = ChamberOfWillManager.get(owner.getServer());
        BlockPos cell = manager.cellPos(manager.idFor(owner.getUUID()));
        Vec3 centre = Vec3.atBottomCenterOf(cell.above());
        List<ArborOfWillEntity> found = chamber.getEntitiesOfClass(ArborOfWillEntity.class, new AABB(centre, centre).inflate(1.0D));
        ArborOfWillEntity arbor = found.isEmpty() ? manager.ensureArborOfWill(chamber, owner.getUUID()) : found.get(0);
        arbor.configure(owner, ChamberOfWillManager.BASE_ROOM_RADIUS, 0);
        return arbor;
    }

    private static void leave(ServerPlayer player) {
        MindSpikePlanting.logout(player);
        if (ChamberVisitService.isActive(player)) ChamberVisitService.returnFromVisit(player);
        player.discard();
    }

    private static String reason(Optional<Component> refusal) {
        return refusal.map(c -> c.getContents() instanceof TranslatableContents t ? t.getKey() : "?").orElse(null);
    }

    private static String refusalKey(String name) {
        return "message.hemomancy.mind_spike.refusal." + name;
    }

    private static int spikes(ServerPlayer player) {
        return player.getInventory().countItem(ItemInit.mind_spike.get());
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void spikeCracksTheSkyOnceAndIsConsumed(GameTestHelper h) {
        ServerPlayer player = visitor(h);
        ArborOfWillEntity arbor = arbor(player);
        h.assertTrue(reason(MindSpikePlanting.refusal(player)) == null, "nothing refuses: " + reason(MindSpikePlanting.refusal(player)));
        h.assertTrue(arbor.interact(player, InteractionHand.MAIN_HAND) == InteractionResult.CONSUME, "the Spike goes in");
        h.assertTrue(MindSpikePlanting.isPlanting(player), "the planting runs");
        h.assertFalse(manager(h).skyCracked(player.getUUID()), "not before its impact");
        h.startSequence()
                .thenWaitUntil(() -> {
                    MindSpikePlanting.tick(player);
                    h.assertTrue(manager(h).skyCracked(player.getUUID()), "the sky cracks at the impact");
                })
                .thenExecute(() -> {
                    h.assertTrue(spikes(player) == 0, "the Spike is spent");
                    h.assertTrue(arbor.spiked(), "and lodged in the Arbor");
                    h.assertTrue(refusalKey("already_cracked").equals(reason(MindSpikePlanting.refusal(player))),
                            "a second Spike is refused: " + reason(MindSpikePlanting.refusal(player)));
                    h.assertFalse(manager(h).crackSky(player.getUUID()), "the crack happens once");
                    leave(player);
                })
                .thenSucceed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void secondSpikeIsRefusedAndKept(GameTestHelper h) {
        ServerPlayer player = visitor(h);
        ArborOfWillEntity arbor = arbor(player);
        manager(h).crackSky(player.getUUID());
        h.assertTrue(refusalKey("already_cracked").equals(reason(MindSpikePlanting.refusal(player))), "already cracked");
        h.assertTrue(arbor.interact(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "refused");
        h.assertFalse(MindSpikePlanting.isPlanting(player), "no planting starts");
        h.assertTrue(spikes(player) == 1, "the Spike is kept");
        leave(player);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void spikeRefusedDuringAnObservationalVisit(GameTestHelper h) {
        ServerPlayer player = visitor(h);
        ArborOfWillEntity arbor = arbor(player);
        player.getPersistentData().putString(VISIT_MODE, "DREAM");
        h.assertTrue(ChamberVisitService.isObservational(player), "the fixture is a dream");
        h.assertTrue(refusalKey("observational").equals(reason(MindSpikePlanting.refusal(player))),
                "a dream cannot crack it: " + reason(MindSpikePlanting.refusal(player)));
        h.assertTrue(arbor.interact(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "refused");
        h.assertTrue(spikes(player) == 1 && !manager(h).skyCracked(player.getUUID()), "nothing changes");
        player.getPersistentData().putString(VISIT_MODE, "ADMIN");
        leave(player);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void spikeRefusedInAnotherPlayersRoom(GameTestHelper h) {
        ServerPlayer owner = visitor(h);
        ServerPlayer stranger = visitor(h);
        ArborOfWillEntity ownersArbor = arbor(owner);
        stranger.teleportTo(ownersArbor.getX(), ownersArbor.getY(), ownersArbor.getZ() + 2.5D);
        h.assertTrue(stranger.distanceToSqr(ownersArbor) < 16.0D, "the stranger stands at the owner's Arbor");
        h.assertTrue(refusalKey("not_own_room").equals(reason(MindSpikePlanting.refusal(stranger))),
                "not their room: " + reason(MindSpikePlanting.refusal(stranger)));
        h.assertTrue(ownersArbor.interact(stranger, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "refused");
        h.assertTrue(spikes(stranger) == 1, "the stranger keeps their Spike");
        h.assertFalse(manager(h).skyCracked(owner.getUUID()) || manager(h).skyCracked(stranger.getUUID()), "no sky cracks");
        h.assertFalse(ownersArbor.spiked(), "the owner's Arbor is untouched");
        h.assertTrue(reason(MindSpikePlanting.refusal(owner)) == null, "and the owner may still");
        leave(stranger);
        leave(owner);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = "scar_carving")
    public static void crackedSkySurvivesSaveAndLoad(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ChamberOfWillManager manager = new ChamberOfWillManager();
        UUID cracked = UUID.randomUUID();
        UUID whole = UUID.randomUUID();
        h.assertTrue(manager.crackSky(cracked), "the first crack");
        h.assertFalse(manager.crackSky(cracked), "no second");
        ChamberOfWillManager reloaded = ChamberOfWillManager.load(manager.save(new CompoundTag(), level.registryAccess()),
                level.registryAccess());
        h.assertTrue(reloaded.skyCracked(cracked), "kept through a save and load");
        h.assertFalse(reloaded.skyCracked(whole), "and no one else's");
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = "scar_carving")
    public static void hidingTheCrackTogglesAndSurvivesSaveAndLoad(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ChamberOfWillManager manager = new ChamberOfWillManager();
        UUID cracked = UUID.randomUUID();
        UUID whole = UUID.randomUUID();
        manager.crackSky(cracked);
        h.assertFalse(manager.toggleCrackHidden(whole), "a whole sky has nothing to hide");
        h.assertFalse(manager.crackHidden(whole) || manager.crackShown(whole), "and stays whole");
        h.assertTrue(manager.crackShown(cracked), "a fresh crack shows");
        h.assertTrue(manager.toggleCrackHidden(cracked), "the first toggle hides it");
        h.assertTrue(manager.skyCracked(cracked) && !manager.crackShown(cracked), "hidden, still cracked");
        ChamberOfWillManager reloaded = ChamberOfWillManager.load(manager.save(new CompoundTag(), level.registryAccess()),
                level.registryAccess());
        h.assertTrue(reloaded.crackHidden(cracked), "hidden through a save and load");
        h.assertFalse(reloaded.toggleCrackHidden(cracked), "the second toggle shows it");
        h.assertTrue(reloaded.crackShown(cracked), "shown again");
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void spikeAbandonedBeforeImpactChangesNothing(GameTestHelper h) {
        ServerPlayer player = visitor(h);
        ArborOfWillEntity arbor = arbor(player);
        h.assertTrue(MindSpikePlanting.start(player, arbor, InteractionHand.MAIN_HAND), "the planting starts");
        // Down the corridor, 8.5 blocks from the Arbor and still inside the room, so nothing rescues them back.
        player.teleportTo(arbor.getX(), arbor.getY(), arbor.getZ() + 8.5D);
        h.startSequence()
                .thenWaitUntil(() -> {
                    MindSpikePlanting.tick(player);
                    h.assertFalse(MindSpikePlanting.isPlanting(player), "the planting has ended");
                })
                .thenExecute(() -> {
                    h.assertFalse(manager(h).skyCracked(player.getUUID()), "the sky is whole");
                    h.assertTrue(spikes(player) == 1, "the Spike is kept");
                    h.assertFalse(arbor.spiked(), "nothing lodged");
                    leave(player);
                })
                .thenSucceed();
    }

    // ── The carve (Task 7) ───────────────────────────────────────────────────

    private static final String MYCOPHANT_ACTIVE = "hemomancy:mycophant_active";

    /** A carver, what their client was sent (payloads and chat lines), and the scar they carve. */
    private record Carver(ServerPlayer player, List<Object> sent, ResourceLocation scar, ScarRecipe recipe) {
        double blood() {
            return HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
        }

        int kept() {
            return HemoCapabilityAccess.getScarState(player).carvedLayers(scar);
        }

        int wear() {
            return player.getMainHandItem().getDamageValue();
        }

        boolean knows() {
            return HemoCapabilityAccess.getScarState(player).knowsCerebralScar(scar);
        }

        ScarCarveStatePacket state() {
            return ScarCarving.state(player).orElseThrow(() -> new GameTestAssertException("no carve is open"));
        }

        Optional<ScarCarveStatePacket> lastSent() {
            for (int i = sent.size() - 1; i >= 0; i--) {
                if (sent.get(i) instanceof ScarCarveStatePacket packet) return Optional.of(packet);
            }
            return Optional.empty();
        }

        Optional<Component> told(String key) {
            for (Object o : sent) {
                if (o instanceof Component c && c.getContents() instanceof TranslatableContents t && t.getKey().equals(key))
                    return Optional.of(c);
            }
            return Optional.empty();
        }
    }

    /** The Cerebral Scar recipes of a tier, by id, so every run takes the same ones. */
    private static List<ScarRecipe> scarRecipes(GameTestHelper h, int tier) {
        List<ScarRecipe> found = new ArrayList<>();
        h.getLevel().getRecipeManager().getAllRecipesFor(RecipeInit.chisel_recipe.get()).stream()
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .forEach(holder -> {
                    ScarRecipe recipe = holder.value();
                    var definition = ScarInit.getByName(scarOf(recipe).toString());
                    if (recipe.getTier() == tier && definition != null && definition.getScarType() == ScarType.CEREBRAL)
                        found.add(recipe);
                });
        h.assertFalse(found.isEmpty(), "a tier-" + tier + " Cerebral Scar recipe");
        return found;
    }

    private static ResourceLocation scarOf(ScarRecipe recipe) {
        return BuiltInRegistries.ITEM.getKey(recipe.getResultItem().getItem());
    }

    /**
     * A D4 Harbinger with active blood (1000 of 5000 mL), on an admin visit to their own room, its sky cracked when
     * {@code cracked}, the scalpel in the main hand and the scar's paper in the off hand. No Brazier is lit.
     */
    private static Carver carver(GameTestHelper h, ScarRecipe recipe, boolean cracked) {
        List<Object> sent = new ArrayList<>();
        ChamberFixtures.require(h);
        ServerPlayer player = capturing(h, packet -> {
            if (packet instanceof ClientboundCustomPayloadPacket custom) sent.add(custom.payload());
            if (packet instanceof ClientboundSystemChatPacket chat) sent.add(chat.content());
        });
        HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(ScarCarvingRules.DEGREE);
        var blood = HemoCapabilityAccess.getBloodVolume(player);
        blood.setMaxBloodVolume(5000.0D);
        blood.setBloodVolume(1000.0D);
        blood.setActive(true);
        h.assertTrue(ChamberVisitService.beginAdminVisit(player), "the visit starts");
        ChamberFixtures.arrived(player);
        h.assertTrue(player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL), "in the Chamber");
        if (cracked) manager(h).crackSky(player.getUUID());
        ResourceLocation scar = scarOf(recipe);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vivianite_scalpel.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemScarPattern.createTemplatePattern(scar));
        h.assertTrue(ChamberOfWillManager.inOwnRoom(player), "in their own room");
        return new Carver(player, sent, scar, recipe);
    }

    /**
     * A test player in the level, as {@code DuctilisGameTests.player} builds one, whose every outgoing packet (chat
     * lines included, which go through the listener's two-argument send) reaches {@code sink}.
     */
    private static ServerPlayer capturing(GameTestHelper h, Consumer<Packet<?>> sink) {
        var cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "carve_" + UUID.randomUUID().toString().substring(0, 8)), false);
        var player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(h.getLevel().getServer(), connection, player, cookie) {
            @Override public void send(Packet<?> packet) { sink.accept(packet); }
            @Override public void send(Packet<?> packet, @Nullable PacketSendListener listener) { sink.accept(packet); }
        };
        player.setPos(h.absoluteVec(new Vec3(2, 2, 2)));
        h.getLevel().addNewPlayer(player);
        return player;
    }

    private static Carver carver(GameTestHelper h, int tier) {
        return carver(h, scarRecipes(h, tier).get(0), true);
    }

    /** The owner's room's Braziers, in a fixed order. */
    private static List<BlockPos> roomBraziers(ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        ChamberOfWillManager manager = ChamberOfWillManager.get(owner.getServer());
        BlockPos cell = manager.cellPos(manager.idFor(owner.getUUID()));
        List<BlockPos> found = new ArrayList<>();
        int span = ChamberOfWillManager.MAX_ROOM_RADIUS + 1;
        for (int x = -span; x <= span; x++) {
            for (int z = -span; z <= span; z++) {
                BlockPos pos = cell.offset(x, 1, z);
                if (level.getBlockState(pos).is(BlockInit.iron_brazier.get())) found.add(pos);
            }
        }
        return found;
    }

    private static IronBrazierBlockEntity brazier(ServerPlayer owner, BlockPos pos) {
        return (IronBrazierBlockEntity) owner.serverLevel().getBlockEntity(pos);
    }

    private static ItemStack offering(Carver c, int layer) {
        return c.recipe().offering(layer).getItems()[0].copyWithCount(1);
    }

    /** Lights the room's {@code index}th Brazier and seats the layer's offering in it, as a player would. */
    private static BlockPos offer(Carver c, int index, int layer) {
        List<BlockPos> braziers = roomBraziers(c.player());
        if (braziers.size() <= index) throw new GameTestAssertException("the room has " + braziers.size() + " Braziers");
        BlockPos pos = braziers.get(index);
        ServerLevel level = c.player().serverLevel();
        level.setBlock(pos, level.getBlockState(pos).setValue(BrazierBlock.RITUAL_PHASE, 1), 3);
        if (!brazier(c.player(), pos).insertOffering(null, offering(c, layer)))
            throw new GameTestAssertException("the offering goes in");
        return pos;
    }

    /** Lights a Brazier for every layer of the scar. */
    private static List<BlockPos> offerAll(Carver c) {
        List<BlockPos> lit = new ArrayList<>();
        for (int layer = 1; layer <= c.recipe().layers().count(); layer++) lit.add(offer(c, layer - 1, layer));
        return lit;
    }

    /** Opens the cut on the crack and lifts the blade, as releasing the opening hold does. */
    private static void open(GameTestHelper h, Carver c) {
        c.player().setYRot(ChamberCrackRules.YAW);
        c.player().setXRot(ChamberCrackRules.PITCH);
        h.assertTrue(ScarCarving.begin(c.player()), "the cut opens: " + ScarCarving.check(c.player()));
        h.assertTrue(ScarCarving.active(c.player()), "the carve is open");
        ScarCarving.lift(c.player());
    }

    /** Turns the player's look onto the centre of a grid cell of the open carve's window. */
    private static void lookAt(Carver c, int cell) {
        ScarCarveStatePacket state = c.state();
        float u = (cell % 8 + 0.5F) / 8.0F;
        float v = (cell / 8 + 0.5F) / 8.0F;
        c.player().setYRot(state.yaw0() + (u - 0.5F) * ScarCarvingRules.YAW_SPAN);
        c.player().setXRot(state.pitch0() + (v - 0.5F) * ScarCarvingRules.PITCH_SPAN);
    }

    /** One press on one cell: blade down, cut, blade up. */
    private static void tap(Carver c, int cell) {
        lookAt(c, cell);
        ScarCarving.cut(c.player());
        ScarCarving.lift(c.player());
    }

    /** Cuts the cells of the mask, one press each, so nothing strays between them. */
    private static void tapAll(Carver c, long mask) {
        for (int cell = 0; cell < 64; cell++) {
            if ((mask & (1L << cell)) != 0L) tap(c, cell);
        }
    }

    private static void carveLayer(Carver c, int layer) {
        tapAll(c, c.recipe().layers().mask(layer));
    }

    private static int lastCell(Carver c, int layer) {
        return 63 - Long.numberOfLeadingZeros(c.recipe().layers().mask(layer));
    }

    private static void carveAllButLast(Carver c, int layer) {
        tapAll(c, c.recipe().layers().mask(layer) & ~(1L << lastCell(c, layer)));
    }

    /** A cell of uncut ground. */
    private static int ground(Carver c) {
        for (int cell = 0; cell < 64; cell++) {
            if (c.recipe().layers().layerAt(cell) == 0) return cell;
        }
        throw new GameTestAssertException("the pattern has no uncut ground");
    }

    private static boolean litWithOffering(Carver c, BlockPos pos) {
        return BrazierBlock.isLit(c.player().serverLevel().getBlockState(pos)) && brazier(c.player(), pos).hasOffering();
    }

    private static void endCarver(Carver c) {
        ScarCarving.logout(c.player());
        c.player().getPersistentData().remove(MYCOPHANT_ACTIVE);
        c.player().getPersistentData().putString(VISIT_MODE, "ADMIN");
        leave(c.player());
    }

    private static void assertRefused(GameTestHelper h, Carver c, ScarCarving.Refusal expected) {
        Optional<ScarCarving.Refusal> found = ScarCarving.check(c.player());
        h.assertTrue(found.equals(Optional.of(expected)), "expected " + expected + ", found " + found);
        h.assertFalse(ScarCarving.begin(c.player()), "no cut opens");
        h.assertFalse(ScarCarving.active(c.player()), "no carve is open");
        h.assertTrue(c.told(expected.key()).isPresent(), "the player is told " + expected.key());
    }

    // ── Refusals, one each, in check's order ─────────────────────────────────

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWhileTheSkyIsWhole(GameTestHelper h) {
        Carver c = carver(h, scarRecipes(h, 1).get(0), false);
        offer(c, 0, 1);
        assertRefused(h, c, ScarCarving.Refusal.SKY_UNCRACKED);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWhileTheCrackIsHidden(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        h.assertTrue(manager(h).toggleCrackHidden(c.player().getUUID()), "the crack is hidden");
        assertRefused(h, c, ScarCarving.Refusal.CRACK_HIDDEN);
        h.assertFalse(manager(h).toggleCrackHidden(c.player().getUUID()), "shown again");
        h.assertTrue(ScarCarving.check(c.player()).isEmpty(), "and the cut may open");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void sneakUseOnTheLodgedSpikeHidesAndShowsTheCrack(GameTestHelper h) {
        Carver c = carver(h, 1);
        ServerPlayer player = c.player();
        ArborOfWillEntity arbor = arbor(player);
        arbor.setSpiked(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Vec3 onSpike = new Vec3(0.0D, ArborOfWillEntity.SPIKE_HEIGHT, 0.8D);
        h.assertTrue(arbor.interactAt(player, onSpike, InteractionHand.MAIN_HAND) == InteractionResult.PASS,
                "standing, a use on the Spike is the Arbor's ordinary use");
        h.assertTrue(manager(h).crackShown(player.getUUID()), "and hides nothing");
        player.setShiftKeyDown(true);
        h.assertTrue(arbor.interactAt(player, new Vec3(0.0D, 4.0D, 0.8D), InteractionHand.MAIN_HAND)
                == InteractionResult.PASS, "sneaking, a use high on the trunk is not on the Spike");
        h.assertTrue(arbor.interactAt(player, onSpike, InteractionHand.MAIN_HAND).consumesAction(), "on the Spike it is taken");
        h.assertTrue(manager(h).crackHidden(player.getUUID()), "and the crack is hidden");
        h.assertTrue(c.told("message.hemomancy.mind_spike.crack_hidden").isPresent(), "the player is told");
        h.assertTrue(arbor.interactAt(player, onSpike, InteractionHand.MAIN_HAND).consumesAction(), "again");
        h.assertTrue(manager(h).crackShown(player.getUUID()), "and it shows");
        player.setShiftKeyDown(false);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedDuringAnObservationalVisit(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        c.player().getPersistentData().putString(VISIT_MODE, "DREAM");
        assertRefused(h, c, ScarCarving.Refusal.OBSERVATIONAL);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedOutsideTheirOwnRoom(GameTestHelper h) {
        Carver owner = carver(h, 1);
        Carver stranger = carver(h, 1);
        offer(stranger, 0, 1);
        ArborOfWillEntity arbor = arbor(owner.player());
        stranger.player().teleportTo(arbor.getX(), arbor.getY(), arbor.getZ() + 2.5D);
        assertRefused(h, stranger, ScarCarving.Refusal.NOT_OWN_ROOM);
        endCarver(stranger);
        endCarver(owner);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWhileAFightRuns(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        c.player().getPersistentData().putBoolean(MYCOPHANT_ACTIVE, true);
        assertRefused(h, c, ScarCarving.Refusal.ENCOUNTER);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedBelowTheFourthDegree(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        HemoCapabilityAccess.getInitiatoryDegree(c.player()).setDegreeNumber(ScarCarvingRules.DEGREE - 1);
        assertRefused(h, c, ScarCarving.Refusal.DEGREE);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWithDormantBlood(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        HemoCapabilityAccess.getBloodVolume(c.player()).setActive(false);
        assertRefused(h, c, ScarCarving.Refusal.INACTIVE_BLOOD);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWithoutAPaperForOneScar(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        c.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        assertRefused(h, c, ScarCarving.Refusal.NO_PAPER);
        c.player().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ItemInit.scar_pattern.get()));
        h.assertTrue(ScarCarving.check(c.player()).equals(Optional.of(ScarCarving.Refusal.NO_PAPER)), "a blank paper");
        ResourceLocation other = scarOf(scarRecipes(h, 1).get(1));
        c.player().setItemInHand(InteractionHand.OFF_HAND, ItemScarPattern.createPreparedPattern(List.of(c.scar(), other)));
        h.assertTrue(ScarCarving.check(c.player()).equals(Optional.of(ScarCarving.Refusal.NO_PAPER)), "a paper for two");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedForAScarAlreadyKnown(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        HemoCapabilityAccess.getScarState(c.player()).addKnownCerebralScar(c.scar());
        assertRefused(h, c, ScarCarving.Refusal.KNOWN);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedForATierThreeScarWithoutDeepInscription(GameTestHelper h) {
        Carver c = carver(h, 3);
        offer(c, 0, 1);
        assertRefused(h, c, ScarCarving.Refusal.DEEP_INSCRIPTION);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWhileTheFirstOfferingIsUnlit(GameTestHelper h) {
        Carver c = carver(h, 1);
        // The second layer's offering lit does not stand in for the first's.
        offer(c, 1, 2);
        assertRefused(h, c, ScarCarving.Refusal.OFFERING_UNLIT);
        Component told = c.told(ScarCarving.Refusal.OFFERING_UNLIT.key()).orElseThrow();
        Object[] args = ((TranslatableContents) told.getContents()).getArgs();
        String expected = offering(c, 1).getHoverName().getString();
        h.assertTrue(args.length == 1 && args[0] instanceof Component name && name.getString().equals(expected),
                "the refusal names " + expected);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void refusedWhenTheLayerCannotBePaid(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        HemoCapabilityAccess.getBloodVolume(c.player()).setBloodVolume(ScarCarvingRules.LAYER_BLOOD - 1.0D);
        assertRefused(h, c, ScarCarving.Refusal.BLOOD);
        endCarver(c);
        h.succeed();
    }

    // ── Whole carves ─────────────────────────────────────────────────────────

    /** Carves every layer in order and checks the scar is learned at the tier's price. */
    private static void carveWhole(GameTestHelper h, Carver c) {
        int count = c.recipe().layers().count();
        h.assertTrue(count == c.recipe().getTier() + 1, "a tier-" + c.recipe().getTier() + " scar has " + count + " layers");
        List<BlockPos> lit = offerAll(c);
        open(h, c);
        for (int layer = 1; layer <= count; layer++) {
            h.assertTrue(c.state().layer() == layer, "cutting layer " + layer);
            carveLayer(c, layer);
            ItemStack paidOffering = offering(c, layer);
            h.assertTrue(c.lastSent().map(state -> ItemStack.isSameItemSameComponents(
                    state.consumedOffering(), paidOffering)).orElse(false), "layer " + layer + " sends its consumed item");
            if (layer < count) h.assertTrue(c.kept() == layer, "layer " + layer + " is kept, found " + c.kept());
        }
        h.assertTrue(c.knows(), "the scar is known");
        h.assertFalse(ScarCarving.active(c.player()), "the carve has closed");
        h.assertTrue(c.kept() == 0, "kept layers are let go once learned");
        h.assertTrue(HarbingerAdvancementGranter.hasAdvancement(c.player(),
                HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED), "the first-scar lesson is recorded");
        for (BlockPos pos : lit) h.assertFalse(litWithOffering(c, pos), "every offering burned and its Brazier out");
        h.assertTrue(lit.stream().noneMatch(pos -> BrazierBlock.isLit(c.player().serverLevel().getBlockState(pos))),
                "every Brazier is out");
        double paid = 1000.0D - c.blood();
        h.assertTrue(Math.abs(paid - count * ScarCarvingRules.LAYER_BLOOD) < 1.0E-6, "paid " + paid);
        h.assertTrue(c.wear() == count * ScarCarvingRules.LAYER_DURABILITY, "scalpel wear " + c.wear());
        h.assertTrue(c.lastSent().map(state -> !state.open()).orElse(false), "the client is told the carve closed");
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void tierOneCarveLearnsTheScar(GameTestHelper h) {
        Carver c = carver(h, 1);
        carveWhole(h, c);
        h.assertTrue(c.wear() == 4 && Math.abs(1000.0D - c.blood() - 50.0D) < 1.0E-6, "2 x 25 mL and 4 wear");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void tierTwoCarve(GameTestHelper h) {
        Carver c = carver(h, 2);
        carveWhole(h, c);
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void tierThreeCarveNeedsDeepInscription(GameTestHelper h) {
        Carver c = carver(h, 3);
        offer(c, 0, 1);
        h.assertTrue(ScarCarving.check(c.player()).equals(Optional.of(ScarCarving.Refusal.DEEP_INSCRIPTION)),
                "refused without Deep Inscription");
        brazier(c.player(), roomBraziers(c.player()).get(0)).extractOffering();
        HemoCapabilityAccess.getSkillProgress(c.player()).setSkill(SkillPointInit.skill_deep_inscription,
                EnumSkillStates.UNLOCKED, 1);
        carveWhole(h, c);
        endCarver(c);
        h.succeed();
    }

    // ── The blade ────────────────────────────────────────────────────────────

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void strayCostsBloodAndDurabilityAndClosesNothing(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        open(h, c);
        int stray = ground(c);
        tap(c, stray);
        h.assertTrue(Math.abs(1000.0D - c.blood() - ScarCarvingRules.STRAY_BLOOD) < 1.0E-6, "a stray bleeds, left " + c.blood());
        h.assertTrue(c.wear() == ScarCarvingRules.STRAY_DURABILITY, "and wears the scalpel, " + c.wear());
        h.assertTrue((c.state().strays() & (1L << stray)) != 0L, "the stray shows");
        h.assertTrue(c.state().opened() == 0L && c.state().layer() == 1, "and opens nothing");
        tap(c, stray);
        h.assertTrue(c.wear() == ScarCarvingRules.STRAY_DURABILITY, "a stray still showing is not paid twice");
        for (int tick = 0; tick < ScarCarvingRules.STRAY_CLOSE_TICKS; tick++) ScarCarving.tick(c.player());
        h.assertTrue(c.state().strays() == 0L, "the stray closes over");
        h.assertTrue(c.kept() == 0 && !c.knows(), "nothing is kept or learned");
        h.assertTrue(litWithOffering(c, roomBraziers(c.player()).get(0)), "the offering is untouched");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void strayAtTheReserveFloorCostsDurabilityOnly(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        HemoCapabilityAccess.getSkillProgress(c.player()).setSkill(SkillPointInit.skill_sanguine_reserve,
                EnumSkillStates.UNLOCKED, 1);
        double floor = 5000.0D * 0.15D;
        HemoCapabilityAccess.getBloodVolume(c.player()).setBloodVolume(floor);
        open(h, c);
        tap(c, ground(c));
        h.assertTrue(c.blood() == floor, "the reserve holds, left " + c.blood());
        h.assertTrue(c.wear() == ScarCarvingRules.STRAY_DURABILITY, "the scalpel still wears, " + c.wear());
        endCarver(c);
        h.succeed();
    }

    /** Three cells of one layer in a straight row or column, the middle between the ends; null when none. */
    private static int[] straightRun(ScarRecipe recipe, int layer) {
        var layers = recipe.layers();
        for (int cell = 0; cell < 64; cell++) {
            int row = cell / 8, col = cell % 8;
            if (col <= 5 && layers.layerAt(cell) == layer && layers.layerAt(cell + 1) == layer
                    && layers.layerAt(cell + 2) == layer) return new int[] {cell, cell + 1, cell + 2};
            if (row <= 5 && layers.layerAt(cell) == layer && layers.layerAt(cell + 8) == layer
                    && layers.layerAt(cell + 16) == layer) return new int[] {cell, cell + 8, cell + 16};
        }
        return null;
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void fastStrokeLeavesNoGaps(GameTestHelper h) {
        ScarRecipe chosen = null;
        int[] run = null;
        for (int tier = 1; tier <= 2 && chosen == null; tier++) {
            for (ScarRecipe recipe : scarRecipes(h, tier)) {
                run = straightRun(recipe, 1);
                if (run != null && Long.bitCount(recipe.layers().mask(1)) > 3) {
                    chosen = recipe;
                    break;
                }
            }
        }
        h.assertTrue(chosen != null, "a first layer with three cells in a line");
        Carver c = carver(h, chosen, true);
        offer(c, 0, 1);
        open(h, c);
        // Blade down on one end, then the next tick on the other: the cell between is cut too.
        lookAt(c, run[0]);
        ScarCarving.cut(c.player());
        lookAt(c, run[2]);
        ScarCarving.cut(c.player());
        ScarCarving.lift(c.player());
        long opened = c.state().opened();
        for (int cell : run) h.assertTrue((opened & (1L << cell)) != 0L, "cell " + cell + " is cut");
        h.assertTrue(c.state().strays() == 0L && c.wear() == 0, "no stray along the line");
        endCarver(c);
        h.succeed();
    }

    // ── Waiting on a layer ───────────────────────────────────────────────────

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void nextLayerWaitsForItsOffering(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        open(h, c);
        carveLayer(c, 1);
        h.assertTrue(c.kept() == 1 && c.state().layer() == 2, "layer one closed");
        h.assertTrue(c.told(ScarCarving.Refusal.OFFERING_UNLIT.key()).isPresent(), "the next offering is named");
        carveLayer(c, 2);
        h.assertTrue(c.kept() == 1 && !c.knows(), "the last layer waits for its offering");
        h.assertTrue(ScarCarving.active(c.player()), "and the carve stays open");
        double before = c.blood();
        BlockPos second = offer(c, 1, 2);
        h.startSequence()
                .thenWaitUntil(() -> {
                    ScarCarving.tick(c.player());
                    h.assertTrue(c.knows(), "the lit offering closes the waiting layer");
                })
                .thenExecute(() -> {
                    h.assertFalse(litWithOffering(c, second), "its offering burned");
                    h.assertTrue(Math.abs(before - c.blood() - ScarCarvingRules.LAYER_BLOOD) < 1.0E-6, "paid once");
                    endCarver(c);
                })
                .thenSucceed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void offeringTakenBackMidLayerBlocksTheClose(GameTestHelper h) {
        Carver c = carver(h, 1);
        BlockPos first = offer(c, 0, 1);
        open(h, c);
        carveAllButLast(c, 1);
        ItemStack taken = brazier(c.player(), first).extractOffering();
        h.assertFalse(taken.isEmpty(), "the offering is taken back");
        tap(c, lastCell(c, 1));
        h.assertTrue(c.kept() == 0 && c.state().layer() == 1, "the layer cannot close");
        h.assertTrue(c.blood() == 1000.0D && c.wear() == 0, "nothing is paid");
        h.assertTrue(c.told(ScarCarving.Refusal.OFFERING_UNLIT.key()).isPresent(), "the missing offering is named");
        h.assertTrue(brazier(c.player(), first).insertOffering(null, taken), "it goes back in");
        h.startSequence()
                .thenWaitUntil(() -> {
                    ScarCarving.tick(c.player());
                    h.assertTrue(c.kept() == 1, "the layer closes once its offering is back");
                })
                .thenExecute(() -> {
                    h.assertFalse(brazier(c.player(), first).hasOffering(), "burned once");
                    h.assertTrue(Math.abs(1000.0D - c.blood() - ScarCarvingRules.LAYER_BLOOD) < 1.0E-6, "paid once");
                    h.assertTrue(c.wear() == ScarCarvingRules.LAYER_DURABILITY, "worn once");
                    endCarver(c);
                })
                .thenSucceed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void layerWaitsWhenBloodIsShort(GameTestHelper h) {
        Carver c = carver(h, 1);
        BlockPos first = offer(c, 0, 1);
        open(h, c);
        HemoCapabilityAccess.getBloodVolume(c.player()).setBloodVolume(10.0D);
        carveLayer(c, 1);
        h.assertTrue(c.kept() == 0 && litWithOffering(c, first), "the layer waits and its offering stays");
        h.assertTrue(c.blood() == 10.0D, "nothing is drawn short");
        h.assertTrue(c.told(ScarCarving.Refusal.BLOOD.key()).isPresent(), "the player is told");
        HemoCapabilityAccess.getBloodVolume(c.player()).setBloodVolume(1000.0D);
        h.startSequence()
                .thenWaitUntil(() -> {
                    ScarCarving.tick(c.player());
                    h.assertTrue(c.kept() == 1, "the layer closes once the blood is there");
                })
                .thenExecute(() -> {
                    h.assertFalse(litWithOffering(c, first), "its offering burned");
                    endCarver(c);
                })
                .thenSucceed();
    }

    // ── Leaving and keeping ──────────────────────────────────────────────────

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void withdrawKeepsFinishedLayers(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        BlockPos second = offer(c, 1, 2);
        open(h, c);
        carveLayer(c, 1);
        carveAllButLast(c, 2);
        ScarCarving.withdraw(c.player());
        h.assertFalse(ScarCarving.active(c.player()), "the carve is closed");
        h.assertTrue(c.kept() == 1, "the finished layer is kept");
        h.assertTrue(litWithOffering(c, second), "the unfinished layer's offering stays");
        h.assertTrue(c.lastSent().map(state -> !state.open() && state.carvedLayers() == 1 && state.consumedOffering().isEmpty()).orElse(false),
                "the client is told it closed with one layer kept and no new offering consumed");
        open(h, c);
        h.assertTrue(c.state().layer() == 2 && c.state().opened() == 0L, "the return starts the next layer afresh");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void keptLayersSurviveRelog(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        open(h, c);
        carveLayer(c, 1);
        ScarCarving.logout(c.player());
        var provider = c.player().registryAccess();
        CompoundTag saved = HemoCapabilityAccess.getScarState(c.player()).serializeNBT(provider);
        ScarsContainer reloaded = new ScarsContainer();
        reloaded.deserializeNBT(provider, saved);
        h.assertTrue(reloaded.carvedLayers(c.scar()) == 1, "the kept layer is saved, found " + reloaded.carvedLayers(c.scar()));
        HemoCapabilityAccess.getScarState(c.player()).setCarvedLayers(c.scar(), 0);
        HemoCapabilityAccess.getScarState(c.player()).deserializeNBT(provider, saved);
        h.assertTrue(c.kept() == 1, "and loaded back");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void keptLayersBeyondTheRecipeAreClamped(GameTestHelper h) {
        Carver c = carver(h, 1);
        HemoCapabilityAccess.getScarState(c.player()).setCarvedLayers(c.scar(), 9);
        h.assertTrue(ScarCarving.check(c.player()).isEmpty(), "every layer kept asks no offering: " + ScarCarving.check(c.player()));
        c.player().setYRot(ChamberCrackRules.YAW);
        c.player().setXRot(ChamberCrackRules.PITCH);
        h.assertTrue(ScarCarving.begin(c.player()), "the cut answers");
        h.assertTrue(c.knows() && !ScarCarving.active(c.player()), "the scar is learned with nothing left to cut");
        h.assertTrue(c.blood() == 1000.0D && c.wear() == 0, "and nothing is paid again");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void scalpelBreakingEndsTheCarve(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        open(h, c);
        ItemStack scalpel = c.player().getMainHandItem();
        scalpel.setDamageValue(scalpel.getMaxDamage() - 1);
        tap(c, ground(c));
        h.assertTrue(c.player().getMainHandItem().isEmpty(), "the scalpel breaks");
        ScarCarving.tick(c.player());
        h.assertFalse(ScarCarving.active(c.player()), "the carve ends");
        h.assertTrue(c.kept() == 0 && litWithOffering(c, roomBraziers(c.player()).get(0)), "nothing is kept or burned");
        h.assertTrue(c.lastSent().map(state -> !state.open()).orElse(false), "the client is told");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void paperLeavingTheOffHandEndsTheCarve(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        offer(c, 1, 2);
        open(h, c);
        carveLayer(c, 1);
        ItemStack paper = c.player().getOffhandItem();
        c.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        ScarCarving.tick(c.player());
        h.assertFalse(ScarCarving.active(c.player()), "the carve ends");
        h.assertTrue(c.kept() == 1, "the finished layer is kept");
        c.player().setItemInHand(InteractionHand.OFF_HAND, paper);
        // The scalpel leaving the main hand ends it the same way.
        open(h, c);
        ItemStack scalpel = c.player().getMainHandItem();
        c.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ScarCarving.tick(c.player());
        h.assertFalse(ScarCarving.active(c.player()), "a scalpel put away ends it");
        h.assertFalse(scalpel.isEmpty(), "and is not spent");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void visitorCannotCarveInTheOwnersRoom(GameTestHelper h) {
        Carver owner = carver(h, 1);
        offer(owner, 0, 1);
        open(h, owner);
        tap(owner, Long.numberOfTrailingZeros(owner.recipe().layers().mask(1)));
        long ownersCells = owner.state().opened();
        int ownersKept = owner.kept();
        Carver stranger = carver(h, 1);
        ArborOfWillEntity arbor = arbor(owner.player());
        stranger.player().teleportTo(arbor.getX(), arbor.getY(), arbor.getZ() + 2.5D);
        stranger.player().setYRot(ChamberCrackRules.YAW);
        stranger.player().setXRot(ChamberCrackRules.PITCH);
        h.assertTrue(ScarCarving.check(stranger.player()).equals(Optional.of(ScarCarving.Refusal.NOT_OWN_ROOM)),
                "not their room");
        h.assertFalse(ScarCarving.begin(stranger.player()), "refused");
        ScarCarving.cut(stranger.player());
        ScarCarving.tick(stranger.player());
        h.assertFalse(ScarCarving.active(stranger.player()), "no carve opens for the stranger");
        h.assertTrue(ScarCarving.active(owner.player()) && owner.state().opened() == ownersCells,
                "the owner's carve is untouched");
        h.assertTrue(owner.kept() == ownersKept, "and so are the owner's kept layers");
        endCarver(stranger);
        endCarver(owner);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void logoutMidCarveClearsTheSession(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        open(h, c);
        carveLayer(c, 1);
        tap(c, Long.numberOfTrailingZeros(c.recipe().layers().mask(2)));
        ScarCarving.logout(c.player());
        h.assertFalse(ScarCarving.active(c.player()), "the session is gone");
        h.assertTrue(ScarCarving.state(c.player()).isEmpty(), "with nothing left of it");
        h.assertTrue(c.kept() == 1, "the finished layer is kept");
        endCarver(c);
        h.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = ROOM, batch = CHAMBER_BATCH)
    public static void encounterStartingEndsTheCarve(GameTestHelper h) {
        Carver c = carver(h, 1);
        offer(c, 0, 1);
        BlockPos second = offer(c, 1, 2);
        open(h, c);
        carveLayer(c, 1);
        c.player().getPersistentData().putBoolean(MYCOPHANT_ACTIVE, true);
        ScarCarving.tick(c.player());
        c.player().getPersistentData().remove(MYCOPHANT_ACTIVE);
        h.assertFalse(ScarCarving.active(c.player()), "the fight ends the carve");
        h.assertTrue(c.kept() == 1, "the finished layer is kept");
        h.assertTrue(litWithOffering(c, second), "the next offering is not burned");
        h.assertTrue(c.lastSent().map(state -> !state.open() && state.carvedLayers() == 1).orElse(false),
                "a closing state is sent");
        endCarver(c);
        h.succeed();
    }
}
