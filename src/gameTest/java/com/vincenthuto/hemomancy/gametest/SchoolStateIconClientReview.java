package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * With hemomancy.schoolStateIconReview=true, stands five mobs on a stone floor in the sky carrying one to seven school states and takes
 * three icon stills, then takes body-overlay stills in a second scene. Run with
 * schoolStateIconReviewClient; drop {"op":"create","name":"StateIconReview","seed":"1"} after startup. Excluded from
 * release jars.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class SchoolStateIconClientReview {
    private static final int SETTLE = 60;
    private static final double X = 0.5, Y = 200, Z = 0.5;
    private static final double BODY_Z = Z - 22.5;
    private static final List<Mob> MOBS = new ArrayList<>();
    private static int ticks;

    private static int step, held, bodyShot;
    private static boolean requested;
    private static volatile Scene scene;
    private static Disruption disruption;
    private static final List<BodyShot> BODY_SHOTS = bodyShots();

    private record BodyShot(String name, EntityType<? extends Mob> type, List<SchoolState> states,
                            int[] values, ParticleStatus particles) {
        boolean disrupted() { return states.contains(SchoolState.DISRUPTED); }
    }

    private record Scene(List<Integer> subjects, int expectedStates, Vec3 camera) {}
    private record Disruption(ServerPlayer source, List<Mob> targets, int next) {}

    private static List<BodyShot> bodyShots() {
        var shots = new ArrayList<BodyShot>();
        for (SchoolState state : SchoolState.values()) {
            shots.add(new BodyShot(state.name().toLowerCase(java.util.Locale.ROOT), EntityType.COW, List.of(state),
                    new int[]{state == SchoolState.NECROSIS ? 6 : 1}, ParticleStatus.MINIMAL));
        }
        shots.add(new BodyShot("pressure-levels", EntityType.COW, List.of(SchoolState.PRESSURE),
                new int[]{1, 3, 5}, ParticleStatus.MINIMAL));
        shots.add(new BodyShot("rime-levels", EntityType.COW, List.of(SchoolState.RIME),
                new int[]{1, 3, 5}, ParticleStatus.MINIMAL));
        shots.add(new BodyShot("necrosis-debt", EntityType.COW, List.of(SchoolState.NECROSIS),
                new int[]{0, 3, 6}, ParticleStatus.MINIMAL));
        shots.add(new BodyShot("searing-time", EntityType.COW, List.of(SchoolState.SEARING),
                new int[]{20, 45, 80}, ParticleStatus.MINIMAL));
        shots.add(stack("cow-stacked", EntityType.COW, SchoolState.SEARING, ParticleStatus.ALL));
        shots.add(stack("cow-stacked-minimal", EntityType.COW, SchoolState.SEARING, ParticleStatus.MINIMAL));
        shots.add(stack("cow-stacked-rime", EntityType.COW, SchoolState.RIME, ParticleStatus.MINIMAL));
        shots.add(stack("chicken-stacked-minimal", EntityType.CHICKEN, SchoolState.SEARING, ParticleStatus.MINIMAL));
        shots.add(stack("chicken-stacked-rime", EntityType.CHICKEN, SchoolState.RIME, ParticleStatus.MINIMAL));
        shots.add(stack("golem-stacked-minimal", EntityType.IRON_GOLEM, SchoolState.SEARING, ParticleStatus.MINIMAL));
        shots.add(stack("golem-stacked-rime", EntityType.IRON_GOLEM, SchoolState.RIME, ParticleStatus.MINIMAL));
        return List.copyOf(shots);
    }

    private static BodyShot stack(String name, EntityType<? extends Mob> type, SchoolState thermal, ParticleStatus particles) {
        var states = new ArrayList<>(List.of(SchoolState.NECROSIS, SchoolState.LODESTONE, thermal,
                SchoolState.DISRUPTED, SchoolState.ILLUMINATED, SchoolState.OBSCURED, SchoolState.VEILED));
        if (type != EntityType.IRON_GOLEM) states.add(SchoolState.PRESSURE);
        return new BodyShot(name, type, List.copyOf(states), new int[]{3}, particles);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("hemomancy.schoolStateIconReview")) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        mc.options.pauseOnLostFocus = false;
        mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
        mc.getToasts().clear();
        var server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks++ < SETTLE) return;
        // Each step waits for what it needs to be on this client, then holds a second before the still: a fresh
        // world's server runs well behind the client's tick count.
        switch (step) {
            case 0 -> { server.execute(() -> stage(server, uuid)); step++; }
            case 1 -> { if (carriers(mc) >= 5 && at(mc, X, Z + 4.5) && held++ >= 30) shot(mc, "state-icons-line.png"); }
            case 2 -> { server.execute(() -> look(server, uuid, X - 6, Y, Z + 0.7)); step++; }
            case 3 -> { if (at(mc, X - 6, Z + 0.7) && held++ >= 30) shot(mc, "state-icons-close.png"); }
            case 4 -> {
                server.execute(() -> {
                    look(server, uuid, X + 6, Y, Z + 1.5);
                    ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                    // Disrupted lasts half a second, so it is laid as the camera arrives.
                    if (!MOBS.isEmpty()) SchoolStates.apply(player, MOBS.get(MOBS.size() - 1), SchoolState.DISRUPTED, 10);
                });
                step++;
            }
            case 5 -> { if (at(mc, X + 6, Z + 1.5) && held++ >= 5) shot(mc, "state-icons-widest.png"); }
            case 6 -> {
                mc.options.hideGui = true;
                reviewBody(mc, server, uuid);
            }
            case 7 -> {
                server.execute(() -> veilCameraWearer(server, uuid));
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                step++;
            }
            case 8 -> {
                if (SchoolStates.has(mc.player, SchoolState.VEILED) && held++ >= 10)
                    shot(mc, "body-veiled-caster.png");
            }
            case 9 -> {
                if (held++ < 10) return;
                Hemomancy.LOGGER.info("SCHOOL_STATE_ICON_REVIEW captured {} (3 icon stills)", 4 + BODY_SHOTS.size());
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.stop();
                step++;
            }
            default -> { }
        }
    }

    private static void reviewBody(Minecraft mc, MinecraftServer server, UUID uuid) {
        if (bodyShot >= BODY_SHOTS.size()) {
            step++;
            return;
        }
        BodyShot shot = BODY_SHOTS.get(bodyShot);
        if (!requested) {
            mc.options.particles().set(shot.particles());
            server.execute(() -> stageBody(server, uuid, shot));
            requested = true;
            held = 0;
            return;
        }
        Scene visible = scene;
        if (visible == null || mc.player.position().distanceToSqr(visible.camera()) > .09) return;
        for (int id : visible.subjects()) {
            if (!(mc.level.getEntity(id) instanceof Mob mob)) return;
            var entries = SchoolStates.data(mob).entries();
            if (entries.size() < visible.expectedStates()) return;
            if (shot.disrupted()) {
                var arc = entries.get(SchoolState.DISRUPTED);
                if (arc == null || arc.expires - mc.level.getGameTime() > 8 || arc.expires - mc.level.getGameTime() < 4)
                    return;
            }
        }
        if (!shot.disrupted() && held++ < 10) return;
        grab(mc, "body-" + shot.name() + ".png");
        Hemomancy.LOGGER.info("SCHOOL_STATE_ICON_REVIEW body {}", shot.name());
        scene = null;
        bodyShot++;
        requested = false;
        held = 0;
    }

    private static void stageBody(MinecraftServer server, UUID uuid, BodyShot shot) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        ServerLevel level = player.serverLevel();
        MOBS.forEach(Mob::discard);
        MOBS.clear();

        boolean lineup = shot.values().length > 1;
        double cameraHeight = shot.type() == EntityType.CHICKEN ? -.48 : shot.type() == EntityType.IRON_GOLEM ? .62 : 0;
        Vec3 aim = new Vec3(X, Y + (shot.type() == EntityType.CHICKEN ? .43 : shot.type() == EntityType.IRON_GOLEM ? 1.51 : .79), BODY_Z);
        Vec3 camera = lineup ? new Vec3(X, Y, BODY_Z + 4.6)
                : new Vec3(X + (shot.type() == EntityType.CHICKEN ? 1.55 : 2.28), Y + cameraHeight, BODY_Z + 1.65);
        Vec3 look = aim.subtract(camera.add(0, player.getEyeHeight(), 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) Math.toDegrees(Math.atan2(-look.y, look.horizontalDistance()));
        player.teleportTo(level, camera.x, camera.y, camera.z, Set.of(), yaw, pitch);

        for (int i = 0; i < shot.values().length; i++) {
            int value = shot.values()[i];
            double offset = lineup ? (i - 1) * 1.9 : 0;
            float facing = lineup ? -78 + (float) Math.toDegrees(Math.atan2(offset, camera.z - BODY_Z)) : 0;
            Mob subject = hang(level, shot.type(), offset, BODY_Z, facing);
            for (SchoolState state : shot.states()) {
                if (state == SchoolState.DISRUPTED) continue;
                // Use a long burn fixture to hold the solo and stacked visual at maximum depth.
                int duration = state == SchoolState.SEARING && lineup ? value + 14 : 1200;
                if (state == SchoolState.PRESSURE) {
                    for (int unit = 0; unit < value; unit++) SchoolStates.apply(player, subject, state, duration);
                } else if (state == SchoolState.RIME) {
                    rime(player, subject, value);
                } else {
                    SchoolStates.apply(state == SchoolState.VEILED ? subject : player, subject, state, duration);
                    if (state == SchoolState.NECROSIS) {
                        var meter = SchoolStates.data(subject).get(state);
                        if (meter != null) meter.stored = value;
                    }
                }
            }
        }
        List<Mob> subjects = List.copyOf(MOBS);
        scene = new Scene(subjects.stream().map(Mob::getId).toList(), shot.states().size(), camera);
        disruption = shot.disrupted() ? new Disruption(player, subjects, server.getTickCount() + 12) : null;
        player.setGameMode(GameType.SPECTATOR);
    }

    @SubscribeEvent
    public static void tickServer(ServerTickEvent.Post event) {
        if (disruption == null || event.getServer().getTickCount() < disruption.next()) return;
        var cue = disruption;
        cue.targets().forEach(mob -> SchoolStates.apply(cue.source(), mob, SchoolState.DISRUPTED, 10));
        // Keep re-cueing until the client has captured a visible flash and moved to the next fixture.
        disruption = new Disruption(cue.source(), cue.targets(), event.getServer().getTickCount() + 16);
    }
    private static void veilCameraWearer(MinecraftServer server, UUID uuid) {
        MOBS.forEach(Mob::discard);
        MOBS.clear();
        disruption = null;
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
                EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND))
            player.setItemSlot(slot, ItemStack.EMPTY);
        player.teleportTo(player.serverLevel(), X, Y, BODY_Z, Set.of(), -28, 11);
        SchoolStates.apply(player, player, SchoolState.VEILED, 1200);
    }
    private static void shot(Minecraft mc, String name) {
        grab(mc, name);
        step++;
        held = 0;
    }

    private static boolean at(Minecraft mc, double x, double z) {
        return Math.abs(mc.player.getX() - x) < 0.3 && Math.abs(mc.player.getZ() - z) < 0.3;
    }

    /** How many bodies this client sees carrying a school state. */
    private static int carriers(Minecraft mc) {
        int count = 0;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof net.minecraft.world.entity.LivingEntity living && living != mc.player
                    && !SchoolStates.data(living).entries().isEmpty()) count++;
        }
        return count;
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> {});
    }

    private static void look(MinecraftServer server, UUID uuid, double x, double y, double z) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        player.teleportTo(player.serverLevel(), x, y, z, Set.of(), 180, 0);
    }

    private static void stage(MinecraftServer server, UUID uuid) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        ServerLevel level = server.overworld();
        level.setDayTime(6000);
        level.setWeatherParameters(20000, 0, false, false);
        player.setGameMode(GameType.CREATIVE);
        // A floor under the whole scene: a camera left hanging in the air falls out of its shot.
        for (int x = -12; x <= 12; x++) {
            for (int z = -28; z <= 8; z++) {
                level.setBlock(net.minecraft.core.BlockPos.containing(X + x, Y - 1, Z + z),
                        net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            }
        }
        // A full Edacious set, so Pressure and Rime build to five and the row shows a V.
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ItemInit.edacious_blood_lust_helm.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ItemInit.edacious_blood_lust_chest.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ItemInit.edacious_blood_lust_legs.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ItemInit.edacious_blood_lust_boots.get()));
        player.teleportTo(level, X, Y, Z + 4.5, Set.of(), 180, 0);
        MOBS.clear();

        Mob pressed = hang(level, EntityType.COW, -6);
        for (int i = 0; i < 5; i++) SchoolStates.apply(player, pressed, SchoolState.PRESSURE, 1200);
        SchoolStates.apply(player, pressed, SchoolState.NECROSIS, 1200);
        SchoolStates.apply(player, pressed, SchoolState.LODESTONE, 1200);
        SchoolStates.apply(player, pressed, SchoolState.ILLUMINATED, 1200);

        Mob frozen = hang(level, EntityType.HUSK, -3);
        rime(player, frozen, 5);
        SchoolStates.apply(player, frozen, SchoolState.OBSCURED, 1200);

        Mob burning = hang(level, EntityType.PIG, 0);
        SchoolStates.apply(player, burning, SchoolState.SEARING, 1200);

        Mob named = hang(level, EntityType.VILLAGER, 3);
        named.setCustomName(Component.literal("Named"));
        named.setCustomNameVisible(true);
        rime(player, named, 2);
        SchoolStates.apply(player, named, SchoolState.ILLUMINATED, 1200);

        // Everything that can stand together: heat and cold cancel, so Rime is the one left out.
        Mob all = hang(level, EntityType.HORSE, 6);
        for (int i = 0; i < 3; i++) SchoolStates.apply(player, all, SchoolState.PRESSURE, 1200);
        SchoolStates.apply(player, all, SchoolState.NECROSIS, 1200);
        SchoolStates.apply(player, all, SchoolState.LODESTONE, 1200);
        SchoolStates.apply(player, all, SchoolState.SEARING, 1200);
        SchoolStates.apply(player, all, SchoolState.ILLUMINATED, 1200);
        SchoolStates.apply(player, all, SchoolState.OBSCURED, 1200);
        for (Mob mob : MOBS)
            Hemomancy.LOGGER.info("SCHOOL_STATE_ICON_REVIEW {} carries {}", mob.getType().toShortString(),
                    SchoolStates.depths(mob));
    }

    private static void rime(ServerPlayer player, Mob target, int levels) {
        SchoolStates.apply(SchoolHitContext.direct(Hemomancy.rloc("review_rime"), EnumBloodTemper.CONGEATIO, null, player),
                player, target, SchoolState.RIME, 1200, levels);
    }

    private static <T extends Mob> T hang(ServerLevel level, EntityType<T> type, double dx) {
        return hang(level, type, dx, Z - 2.5, 0);
    }

    private static <T extends Mob> T hang(ServerLevel level, EntityType<T> type, double dx, double z, float yaw) {
        T mob = type.create(level);
        mob.moveTo(X + dx, Y, z, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.yHeadRotO = yaw;
        mob.yBodyRot = yaw;
        mob.yBodyRotO = yaw;
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setInvulnerable(true);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        MOBS.add(mob);
        return mob;
    }
}



