package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronPillar;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.WeakHashMap;

import static com.vincenthuto.hemomancy.client.render.world.SchoolStateVisualRules.*;

/** Draws the body marks from the existing school-state sync. */
final class SchoolStateVisuals {
    private static final WeakHashMap<LivingEntity, EnumMap<SchoolState, Arrival>> ARRIVALS = new WeakHashMap<>();
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private SchoolStateVisuals() {}

    static void collect(PoseStack poses, LuxUmbraBatch batch, VertexConsumer iron, VertexConsumer cruorCore, Vec3 camera,
                        double time, float partial, boolean solids) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive()
                    || living.position().distanceToSqr(camera) > 48 * 48
                    || living == mc.player && mc.options.getCameraType().isFirstPerson()
                    || living.isInvisible() && living != mc.player) continue;
            var entries = SchoolStates.data(living).entries();
            var arrivals = ARRIVALS.get(living);
            if (arrivals != null) arrivals.keySet().retainAll(entries.keySet());
            if (entries.isEmpty() || solids && !entries.containsKey(SchoolState.LODESTONE)) continue;

            Vec3 position = living.getPosition(partial);
            float yaw = Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot);
            Body body = Body.of(living, camera.subtract(position).yRot(yaw * Mth.DEG_TO_RAD), yaw, partial);
            if (arrivals == null) {
                arrivals = new EnumMap<>(SchoolState.class);
                ARRIVALS.put(living, arrivals);
            }
            poses.pushPose();
            Vec3 at = position.subtract(camera);
            poses.translate(at.x, at.y, at.z);
            poses.mulPose(Axis.YP.rotationDegrees(-yaw));
            for (var entry : entries.entrySet()) {
                SchoolState state = entry.getKey();
                var meter = entry.getValue();
                double left = meter.expires - time;
                // Lodged needles draw their blood in the flow pass too (blood moveset, stage 3).
                boolean needled = state == SchoolState.LODESTONE && LodgedNeedles.count(living) > 0;
                if (left <= 0 || solids != (state == SchoolState.LODESTONE) && !needled) continue;
                int count = switch (state) {
                    case PRESSURE, RIME -> levelMarks(meter.levels);
                    case NECROSIS -> rotMarks(meter.stored);
                    case SEARING -> burnMarks(left);
                    default -> 1;
                };
                Arrival phase = arrivals.computeIfAbsent(state, ignored -> new Arrival());
                phase.observe(state, meter, count, time);
                Mark mark = new Mark(body, phase, time, left, fray(left), count);
                switch (state) {
                    case PRESSURE -> SchoolStateMarks.pressure(poses, batch.vertices(LuxUmbraBatch.Material.ANIMUS), mark);
                    case NECROSIS -> SchoolStateMarks.necrosis(poses, batch.vertices(LuxUmbraBatch.Material.MORTEM), mark, meter.stored);
                    case LODESTONE -> {
                        // Needles lodged in the body are drawn in place of the bare mark, so one body never wears two looks.
                        int needles = LodgedNeedles.count(living);
                        if (needles > 0) LodgedNeedleMarks.draw(poses, solids ? iron : FerricDuctilisGeometry.DISCARD,
                                solids ? FerricDuctilisGeometry.DISCARD : batch.vertices(LuxUmbraBatch.Material.DUCTILIS), living, mark, needles);
                        else SchoolStateMarks.lodestone(poses, iron, mark, field(living, meter, position, yaw, partial));
                    }
                    case SEARING -> SchoolStateMarks.searing(poses, batch.vertices(LuxUmbraBatch.Material.MOLTEN),
                            batch.vertices(LuxUmbraBatch.Material.FLAME), mark);
                    case RIME -> SchoolStateMarks.rime(poses, cruorCore, batch.vertices(LuxUmbraBatch.Material.RIME), mark);
                    case DISRUPTED -> SchoolStateMarks.disrupted(poses, batch.vertices(LuxUmbraBatch.Material.DUCTILIS), mark);
                    case ILLUMINATED -> SchoolStateMarks.illuminated(poses, batch.vertices(LuxUmbraBatch.Material.LUX), mark);
                    case OBSCURED -> SchoolStateMarks.obscured(poses, batch.vertices(LuxUmbraBatch.Material.UMBRA), mark);
                    case VEILED -> SchoolStateMarks.veiled(poses, batch.vertices(LuxUmbraBatch.Material.UMBRA), mark);
                }
            }
            poses.popPose();
        }
    }

    private static Vec3 field(LivingEntity living, SchoolCombatState.Entry meter, Vec3 at, float yaw, float partial) {
        var owner = meter.origin.owner();
        if (owner == null) return UP.scale(-1);
        EntityIronPillar closest = null;
        double nearest = 64;
        for (var pillar : living.level().getEntitiesOfClass(EntityIronPillar.class, living.getBoundingBox().inflate(8),
                candidate -> candidate.isAlive() && candidate.ownerId().filter(owner::equals).isPresent())) {
            double distance = pillar.distanceToSqr(living);
            if (distance >= nearest) continue;
            nearest = distance;
            closest = pillar;
        }
        if (closest == null) return UP.scale(-1);
        return closest.getPosition(partial).add(0, closest.getBbHeight() * .45, 0)
                .subtract(at.add(0, living.getBbHeight() * SHOULDER_HEIGHT, 0))
                .yRot(yaw * Mth.DEG_TO_RAD).normalize();
    }

    /** Only Rime and Disrupted supply a build timestamp for subsequent levels. Observe other meter changes on this client. */
    static final class Arrival {
        private final double[] born = new double[5];
        private int count;
        private long expires = Long.MIN_VALUE;

        void observe(SchoolState state, SchoolCombatState.Entry meter, int next, double now) {
            if (now >= expires && meter.expires != expires)
                count = 0;
            for (int i = count; i < next; i++) {
                born[i] = count == 0 ? meter.lastBuild + 10 : now;
                // Rime and Disrupted stamp each new level, so a rising stack grows in level by level.
                if (state == SchoolState.RIME || state == SchoolState.DISRUPTED)
                    born[i] = i == next - 1 ? meter.lastBuild : now - 8;
                if (state == SchoolState.NECROSIS && i > 0 && count == 0)
                    born[i] = now;
            }
            count = next;
            expires = meter.expires;
        }

        double growth(int slot, double time) {
            return arrival(time - born[slot]);
        }
    }

    record Mark(Body body, Arrival arrival, double time, double left, double leaving, int count) {
        double growth(int slot) { return arrival.growth(slot, time); }
        double frayedWidth() { return 1 + leaving * .55; }
        float alpha() { return (float) (1 - leaving); }
        int seed(int slot) { return body.seed * 31 + slot; }

        double flicker(int slot) {
            return .9 + .1 * Math.sin(time * .36 + seed(slot) * 1.71);
        }

        Vec3 drift(Vec3 point, Vec3 outward, int slot) {
            double travel = body.width * leaving * flicker(slot);
            return point.add(outward.scale(travel * .13)).add(0, travel * .16, 0);
        }
    }

    /** Local anchors approximate the silhouette without changing any entity model. */
    record Body(double width, double height, double flank, double length, double headForward, double headRadius,
                boolean fourLegged, boolean chicken, float headYaw, Vec3 camera, int seed) {
        static Body of(LivingEntity living, Vec3 camera, float yaw, float partial) {
            var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(living);
            boolean quadruped = renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> models
                    && models.getModel() instanceof net.minecraft.client.model.QuadrupedModel<?>;
            boolean horse = living instanceof AbstractHorse;
            boolean chicken = living instanceof Chicken;
            float headYaw = (yaw - Mth.rotLerp(partial, living.yHeadRotO, living.yHeadRot)) * Mth.DEG_TO_RAD;
            return new Body(living.getBbWidth(), living.getBbHeight(), chicken ? .65 : quadruped || horse ? .46 : .43,
                    horse ? .79 : quadruped ? .67 : chicken ? .49 : .29,
                    horse ? .61 : quadruped ? .65 : chicken ? .47 : 0,
                    horse ? .30 : quadruped ? .34 : chicken ? .36 : .28,
                    quadruped || horse, chicken, headYaw, camera, living.getId());
        }

        Vec3 skin(double angle, double zone) {
            return new Vec3(Math.cos(angle) * flank * width, height * zone, Math.sin(angle) * length * width);
        }

        Vec3 head(double x, double zone, double z) {
            return new Vec3(x * width, zone * height * (chicken ? 1.27 : 1), z * width).yRot(headYaw).add(0, 0, headForward * width);
        }

        Vec3 right(Vec3 point) {
            Vec3 right = UP.cross(camera.subtract(point)).normalize();
            return right.lengthSqr() == 0 ? new Vec3(1, 0, 0) : right;
        }
    }
}
