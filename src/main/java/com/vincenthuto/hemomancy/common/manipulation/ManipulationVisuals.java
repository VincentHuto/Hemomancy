package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Server-authored geometry and lifetime; these cues never apply gameplay. */
public final class ManipulationVisuals {
    private ManipulationVisuals() {}

    public enum Form {
        VERDICT, GLASS, THREAD, CROWN, SWORD_IMPACT, WELL, STILLNESS, BEACON,
        PHOENIX, BELL, DRAIN, SUTURE, WARD, CHOIR, FURNACE, MARK, WOUND,
        FORGE, MENDING, GROWTH, UPDRAFT, TELEPORT, BONE, ICE, FLARE, VEIL,
        VERDICT_CHARGE, GLASS_CHARGE, CROWN_CHARGE, BELL_CHARGE, THREAD_CHARGE, ORE,
        CLOUD, MAGNET, RETORT, HUNGER, GRAVE, COMMAND, CIRCUIT, CAUTERIZE, RUSH, IRON_HEART, BLACK_HEART, PHOENIX_READY, RUPTURE,
        NEEDLE_CHARGE, FAN_CHARGE, LANCE_CHARGE, MORTAR_CHARGE, GAZE_CHARGE,
        ANEURYSM_CHARGE, ICE_CHARGE, WELL_CHARGE, LIGHTNING_CHARGE, IRON_CHARGE,
        LUX_MENDING, UMBRA_SLASH, LUX_MIST, UMBRA_MIST, UMBRA_ARRIVAL, WHITE_VERDICT,
        IGNITION, CRYOGENIC_PULSE, CRUOR_FORM, CRUOR_BREAK, FROZEN_VEINS, RIMEBOUND,
        FLAME_CONJURE, FROST_CONJURE, CRUOR_SURFACE, FROST_ADVANCE,
        FERRIC_IMPACT, FERRIC_CONJURE, NERVE_PULSE, NERVE_HIT, PARALYSIS,
        ANIMUS_IMPACT, ANIMUS_CONJURE, MORTEM_CONJURE, MORTEM_BURST, GRAVE_REFUND, HUNGER_COLLAPSE,
        BLACKHEART_RUPTURE, ROT_INFECTION, COMMUNION, MARIONETTE_TETHER, MARIONETTE_ORDER,
        BOMBARDIER_SWEEP, MNEMONIC_REPLAY, RIPOSTE, RIPOSTE_STRIKE, BLOOD_SPLASH, GAZE_GRIP, GAZE_SLAM,
        ANEURYSM_RUPTURE, SOVEREIGN_LASH,
        // Encoded by ordinal: append new forms here.
        PUPPET_DESCEND, PUPPET_UNSPOOL, UMBRAL_REND, LODESTONE_COLLAPSE,
        SEARING_LASH, CRUOR_JAVELIN, RADIANT_WAKE, CONTAGION, NERVE_COMMAND, LODESTONE_FIELD,
        VESPER_RECALL, CAST_IMPACT, WEAPON_CONJURE, CELL_HAND, AVATAR_MANIFEST,
        SERAPHAE_RELIQUARY, HEMORATH_RELIQUARY, PUTRICIEL_OFFERING, VELORUM_RIME,
        // Core-loop Track 7: chum blooming across a water surface; a drop falling from a fed scab spike.
        CHUM_BLOOM, SCAB_DRIP,
        // Core-loop Track 12: a strand held out of the hand (keyed to the caster, refreshed each pulse) and its accents.
        STRAND, STRAND_ACCENT,
        // Core-loop round two P8: Blood Eclipse's field of dark, keyed to its centre and resent while it hangs.
        UMBRAL_FIELD,
        // D-1 Saint gifts. Crimson Tithe: a chain keyed to the chained body (count carries the caster's id), the vessel
        // in the caster's chest (radius the fill, count 1 + iron, + 8 while Brimming) and the Vessel Empties' lanes.
        TITHE_CHAIN, TITHE_VESSEL, TITHE_RELEASE,
        // Unclosing Eye: the aperture opening over the charge, the swept beam (to its end), the aperture's Lapse and
        // slit (count 1 or 2) and the growth on a struck body (radius the growth, count the stage, 9 for a Burst).
        EYE_CHARGE, EYE_BEAM, EYE_APERTURE, EYE_GROWTH,
        // Bloom of Rot: the field keyed to its caster (to the sown centre, radius the Kindling 0 to 1), the Ignition's
        // ring, char and ash at the centre (radius the field's reach, count 2 at full Kindling) and the colonisation on a
        // body (radius the colonisation 0 to 1, count 1 + its stage).
        BLOOM_FIELD, BLOOM_IGNITION, BLOOM_COLONY,
        // Endless Hour: the planted field keyed to its caster (to the planted point; count 1 holding, 2 closing, 3 broken
        // by the Bow), a body set in its own cruor (radius the body's height; count 1 a preservation, 2 the caster's own
        // set) and the stillness climbing a body (radius the stillness 0 to 1).
        HOUR_FIELD, HOUR_PRESERVE, HOUR_STILL,
        // Blood moveset stage 3, Animus: Blood Binding's heave, keyed to each heaved body at the heave (to: its landing
        // point, or the caster's feet for a tugged body; radius 1 reeled, 0 tugged; count: the caster's entity id).
        BINDING_HEAVE,
        // Blood moveset stage 3, Flammeus. Cautery: the raised guard on the caster (count 1 + heat, 0 to 12), the drink
        // of aimed fire (from the struck point to the palm) and the vent (from the palm to where the slug stops; count
        // 1 + heat, 1 alone with radius 0 is the smoke of heat lost). The vitric seed: the held seed (to = its point,
        // radius its swell 0 to 1, count 1 + whole pulses), the annealed seed (the same, count + 8) and the blast or
        // gutter (radius the blast's reach; count 1 + pulses, + 8 when it spent the burn, + 16 when it guttered unblown).
        // The Updraft: the launch (radius the form's ordinal, count 1 + it), the hang and plunge (radius the stoke, count
        // 1 + stoke, + 8 plunging) and the slam (radius its reach, count 1 + stoke).
        CAUTERY_GUARD, CAUTERY_DRINK, CAUTERY_VENT, VITRIC_SEED, VITRIC_SEED_ANNEALED, VITRIC_SEED_BURST,
        UPDRAFT_LAUNCH, UPDRAFT_HANG, UPDRAFT_SLAM,
        // Blood moveset stage 3, Congeatio. The rime string's burst (burst at the splash's centre, radius the splash,
        // 14 ticks; the fan's three bursts are three cues); the Glacial Course keyed to its caster (radius the slide's
        // speed, count 1 the slide, 2 a paving pulse, 3 a kick-off; a zero life retires it); Crystalline Bloom's spend on
        // each body (keyed to the body, count the Rime levels spent, at least 1).
        RIME_SPLASH, GLACIAL_COURSE, CRYSTALLINE_BLOOM,
        // Blood moveset, stage 3 (Ferric): the flick at the Staff's head (attached, radius 0, count 0); the Retort's collar
        // (attached; count 0 raised and held, 1 a turned hit, 2 a repel, 3 lowered; `to` the striker or aim, radius the
        // striker's needles); a repel's burst at the striker (radius its needles, count its id); Recoil's print (radius
        // the kind 1 shove, 2 wall, 3 floor, 4 ceiling; count the shoved body's id or the face's 3D data value); needles
        // ripping out of a body (attached to the body; radius how many, count how many stay); a run's fork (from the
        // bitten body's feet or the fork's head, to its target; radius 0 launch, 1 bite, 2 sink; count the target's id).
        NEEDLE_FLICK, RETORT_GUARD, RETORT_REPEL, FERRIC_RECOIL, NEEDLE_SPENT, IRON_FORK,
        // Blood moveset, stage 3 (Ductilis). The signal run's leg, one burst a leg (from the caster's chest at the press,
        // to the node's chest; radius the overrun's length, cut short by a wall; count the caster's entity id shifted
        // left one, the low bit set when the node was airborne, so the overrun is not flattened). The Current's web, one
        // set a pulse: the trunk keyed to the caster (to the root's chest, radius 0, count the root's id) and a burst for
        // each link (from the root's chest to the link's; radius its index from 1; count the link's id).
        SALTATORY_STEP, SYNAPTIC_WEB,
        // Blood moveset, stage 3 (Lux). The glint: one burst a leg (from the Staff's head or the bank point to the leg's
        // end; radius the needle's half-width, 0 for a fizzle; count FlareGlintRules.cue: bit 1 the banked leg, bit 2 a
        // needle that banked, the outcome above them, 0 miss, 1 unlit, 2 lit, 3 fizzle). The Specular Pane keyed to the
        // caster (to: the pane's centre plus its facing, or the contact on a glare; radius 1; count 1 raised, 2 fresh, 3
        // struck; a zero life retires it). A return's two legs as bursts (count 1 incoming to the contact, 2 outgoing from
        // it, + 4 fresh, + 8 aimed back at a lit shooter). The Wake glide keyed to the caster (radius its horizontal speed;
        // count 1 cruise, 2 stoop, 3 pull-up; a zero life retires it) and keyed to each body its pulse lit (count 4).
        FLARE_GLINT, SPECULAR_PANE, PANE_RETURN, WAKE_GLIDE,
        // Blood moveset stage 3, Mortem. The reaping cut keyed to the caster (to: the first body cut, or where the swing
        // ends; radius 1 a swing from the right, 2 from the left; count the cut on that body, 3 the reap, + 8 a swing that
        // cut nothing; replayed each cut). The Hunger's draw keyed to the caster (to: the drunk body; radius its
        // afflictions; count the body's entity id; refreshed each pulse, retired with a zero life when the tether lets
        // go); a burst of HUNGER_DRAW from body to body is a communion fork (radius the forked body's afflictions, count
        // its id). The bite (burst from the Staff's head to the body, count its id). The wrench (burst at the body toward
        // the Staff's head, radius the body's height, count 1 the execute, 2 the tear). The pledge keyed to the caster
        // (radius what is pledged, count its knots; retired when it closes); a burst of PLEDGE is a knot forming where a
        // blow struck (from there to the caster, radius the points, count the knots). What is owed keyed to the caster
        // (PLEDGE_OWED: radius owed, count knots); a burst of PLEDGE_OWED with count 1 is an instalment sinking in, count
        // 2 a knot redeemed (from the caster to the struck body, radius the points dealt). The walk keyed to the walker
        // (to: where the passage would end; radius its length; count 1 under, 2 lying; retired at the rise) and the rise
        // (burst at the exit toward the heading, radius its reach, count the ticks lain).
        REAPING_CUT, HUNGER_DRAW, HUNGER_BITE, HUNGER_WRENCH, PLEDGE, PLEDGE_OWED, GRAVEWALK, GRAVE_RISE,
        // Blood moveset stage 3, Tenebris. The slip, keyed to the caster: count 1 drawn (the sheath whole, refreshed while
        // it holds), count 2 a blow slipped (to = a point one block from the caster's chest toward where the blow came
        // from; the shed shade, the cut, then the sheath re-forming over the cue's 60-tick life); a zero life retires it.
        // The shade step: a burst from the origin (from, the feet) to the landing (to, the feet); radius the distance;
        // count ShadeStepRules.encode(side, crossed): 1 + a seeded side (0/1) + 2 when a body was crossed.
        VEIL_SLIP, SHADE_STEP,
        // Crimson Flame Conjuration's held paint, keyed to the caster (radius 1, count 1): a ball of flame at the Staff's
        // head while the channel is open, refreshed each pulse; a zero life retires it (2026-11-29).
        FLAME_PAINT_HELD,
        // The humoral constitution's paroxysm, keyed to the caster (radius 1, count the dominant schools as a mask of
        // EnumBloodTemper ordinals): the veins surging in those schools' colours; a zero life retires it (2026-12-01).
        PAROXYSM_SURGE
    }

    public static void burst(ServerLevel level, Form form, Vec3 from, Vec3 to, double radius, int ticks) {
        // For UMBRA_SLASH, the form-specific count field carries the shared roll in degrees.
        int count = form == Form.UMBRA_SLASH ? level.random.nextInt(360) : 1;
        send(level, new ManipulationVisualPacket(form, -1, from, to, (float) radius, ticks, count));
    }

    /** A burst whose form-specific {@code count} carries extra detail, such as RIPOSTE_STRIKE's melee/projectile variant. */
    public static void burst(ServerLevel level, Form form, Vec3 from, Vec3 to, double radius, int ticks, int count) {
        send(level, new ManipulationVisualPacket(form, -1, from, to, (float) radius, ticks, count));
    }

    /** An attached cue that also carries a world point, such as the eyes a gaze tether runs back to. */
    public static void attached(Entity entity, Form form, Vec3 to, double radius, int ticks, int count) {
        if (entity.level() instanceof ServerLevel level)
            send(level, new ManipulationVisualPacket(form, entity.getId(), entity.position(), to, (float) radius, ticks, count));
    }

    public static void attached(Entity entity, Form form, double radius, int ticks, int count) {
        if (entity.level() instanceof ServerLevel level) {
            ThermalStatusVisuals.track(entity, form, radius, ticks, count);
            FerricDuctilisStatusVisuals.track(entity, form, radius, ticks, count);
            send(level, new ManipulationVisualPacket(form, entity.getId(), entity.position(),
                    entity.position(), (float) radius, ticks, count));
        }
    }

    /** Restarts an entity's keyed cue, so a recast replays its whole timeline instead of refreshing a dying one. */
    public static void replay(Entity entity, Form form, double radius, int ticks, int count) {
        attached(entity, form, 0, 0, 0);
        attached(entity, form, radius, ticks, count);
    }

    private static void send(ServerLevel level, ManipulationVisualPacket packet) {
        // Include observers at the far end of long beams, not only near the caster.
        Vec3 center = packet.from().lerp(packet.to(), .5);
        PacketHandler.sendNear(level, center.x, center.y, center.z,
                64 + packet.from().distanceTo(packet.to()) / 2, packet);
    }

    public static Vec3 swordOffset(double time, int slot) {
        double angle = time * .025 + slot * Math.PI / 4;
        return new Vec3(Math.cos(angle) * 1.15, 3.05 + Math.sin(time * .07 + slot) * .08,
                Math.sin(angle) * 1.15);
    }

    public static Form chargeForm(String name) {
        return switch (name) {
            case "white_verdict" -> Form.VERDICT_CHARGE;
            case "vitric_combustion" -> Form.GLASS_CHARGE;
            case "crimson_coronation" -> Form.CROWN_CHARGE;
            case "funeral_bell" -> Form.BELL_CHARGE;
            case "thread_ripper" -> Form.THREAD_CHARGE;
            case "blood_needle" -> Form.NEEDLE_CHARGE;
            case "blood_needle_fan" -> Form.FAN_CHARGE;
            case "blood_needle_lance" -> Form.LANCE_CHARGE;
            case "hematic_mortar" -> Form.MORTAR_CHARGE;
            case "deadly_gaze" -> Form.GAZE_CHARGE;
            case "blood_aneurysm" -> Form.ANEURYSM_CHARGE;
            case "rimebound_sentence" -> Form.ICE_CHARGE;
            case "eclipse_well" -> Form.WELL_CHARGE;
            case "activation_potential", "synaptic_storm" -> Form.LIGHTNING_CHARGE;
            case "ironhearted", "lodestone_collapse" -> Form.IRON_CHARGE;
            case "unclosing_eye" -> Form.EYE_CHARGE;
            default -> null;
        };
    }

    public static void endChannel(Entity player, String name) {
        if (player instanceof net.minecraft.world.entity.LivingEntity living && name.equals("carrion_communion"))
            BloodFlowVisuals.stop(living, com.vincenthuto.hemomancy.common.network.particle.BloodFlowPacket.Style.COMMUNION);
        Form form = switch (name) {
            case "absolute_stillness" -> Form.STILLNESS;
            case "furnace_veins" -> Form.FURNACE;
            case "iron_choir" -> Form.CHOIR;
            case "sanguine_ward" -> Form.WARD;
            case "penumbral_drift" -> Form.VEIL;
            case "radiant_wake" -> Form.RADIANT_WAKE;
            default -> null;
        };
        if (form != null) attached(player, form, 0, 0, 0);
    }
}
