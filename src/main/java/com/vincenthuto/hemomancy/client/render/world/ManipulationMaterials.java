package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** Textured, depth-tested surfaces; school identity is independent of particle settings. */
public enum ManipulationMaterials {
    ANIMUS, MORTEM, DUCTILIS, FERRIC, FLAMMEUS, CONGEATIO, LUX, TENEBRIS;

    private RenderType renderType;

    public RenderType renderType() {
        if (renderType == null) {
            String name = name().toLowerCase(java.util.Locale.ROOT);
            renderType = RenderType.create("manipulation_" + name,
                    DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 8192, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                            .setTextureState(new RenderStateShard.TextureStateShard(
                                    Hemomancy.rloc("textures/effect/manipulation/" + name + ".png"), false, false))
                            .setTransparencyState(RenderType.TRANSLUCENT_TRANSPARENCY)
                            .setDepthTestState(RenderType.LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(RenderType.COLOR_WRITE).setCullState(RenderType.NO_CULL)
                            .createCompositeState(false));
        }
        return renderType;
    }

    public static ManipulationMaterials forForm(Form form) {
        return switch (form) {
            case BELL, BELL_CHARGE, DRAIN, WOUND, HUNGER, GRAVE, BLACK_HEART,
                    MORTEM_CONJURE, MORTEM_BURST, GRAVE_REFUND, HUNGER_COLLAPSE, BLACKHEART_RUPTURE,
                    ROT_INFECTION, COMMUNION, CONTAGION -> MORTEM;
            case THREAD, THREAD_CHARGE, MARK, CIRCUIT, LIGHTNING_CHARGE, WARD, NERVE_PULSE, NERVE_HIT, PARALYSIS,
                    GAZE_CHARGE, GAZE_GRIP, GAZE_SLAM, NERVE_COMMAND -> DUCTILIS;
            case CHOIR, RETORT, MENDING, MAGNET, ORE, IRON_HEART, IRON_CHARGE, FERRIC_IMPACT, FERRIC_CONJURE, LODESTONE_COLLAPSE, LODESTONE_FIELD -> FERRIC;
            case GLASS, GLASS_CHARGE, FURNACE, FORGE, PHOENIX, PHOENIX_READY, CAUTERIZE, UPDRAFT,
                    IGNITION, FLAME_CONJURE, BOMBARDIER_SWEEP, SEARING_LASH -> FLAMMEUS;
            case STILLNESS, BONE, ICE, ICE_CHARGE, CRYOGENIC_PULSE,CRUOR_FORM,CRUOR_BREAK,
                    FROZEN_VEINS,RIMEBOUND,FROST_CONJURE,CRUOR_SURFACE,FROST_ADVANCE,CRUOR_JAVELIN -> CONGEATIO;
            case VERDICT, WHITE_VERDICT, VERDICT_CHARGE, BEACON, SUTURE, FLARE, LUX_MENDING, LUX_MIST, RADIANT_WAKE, SERAPHAE_RELIQUARY -> LUX;
            case WELL, WELL_CHARGE, VEIL, TELEPORT, UMBRA_ARRIVAL, UMBRA_SLASH, UMBRA_MIST, UMBRAL_REND, UMBRAL_FIELD -> TENEBRIS;
            case CROWN, CROWN_CHARGE, SWORD_IMPACT, CLOUD, GROWTH, COMMAND, RUSH, RUPTURE,
                    NEEDLE_CHARGE, FAN_CHARGE, LANCE_CHARGE, MORTAR_CHARGE,
                    ANEURYSM_CHARGE, ANIMUS_IMPACT, ANIMUS_CONJURE,
                    MARIONETTE_TETHER, MARIONETTE_ORDER, MNEMONIC_REPLAY, RIPOSTE, RIPOSTE_STRIKE -> ANIMUS;
            case BLOOD_SPLASH, ANEURYSM_RUPTURE, SOVEREIGN_LASH, PUPPET_DESCEND, PUPPET_UNSPOOL -> ANIMUS;
            case CHUM_BLOOM, SCAB_DRIP -> ANIMUS;
            case STRAND, STRAND_ACCENT -> ANIMUS;
            case VESPER_RECALL, CAST_IMPACT, WEAPON_CONJURE, CELL_HAND, AVATAR_MANIFEST, PAROXYSM_SURGE -> ANIMUS;
            case HEMORATH_RELIQUARY, PUTRICIEL_OFFERING -> MORTEM;
            case VELORUM_RIME -> CONGEATIO;
            case TITHE_CHAIN, TITHE_VESSEL, TITHE_RELEASE -> ANIMUS;
            case EYE_CHARGE, EYE_BEAM, EYE_APERTURE, EYE_GROWTH -> LUX;
            case BLOOM_FIELD, BLOOM_IGNITION, BLOOM_COLONY -> MORTEM;
            case HOUR_FIELD, HOUR_PRESERVE, HOUR_STILL -> CONGEATIO;
            // Blood moveset stage 3, Animus: Blood Binding's heave.
            case BINDING_HEAVE -> ANIMUS;
            // Blood moveset stage 3, Flammeus: Cautery, the vitric seed and the Updraft.
            case CAUTERY_GUARD, CAUTERY_DRINK, CAUTERY_VENT, VITRIC_SEED, VITRIC_SEED_ANNEALED, VITRIC_SEED_BURST,
                 UPDRAFT_LAUNCH, UPDRAFT_HANG, UPDRAFT_SLAM, FLAME_PAINT_HELD,
                 WOKEN_FLAME, FLAME_SPURT, NAPALM_BURST, NAPALM_ORB, NAPALM_CLING -> FLAMMEUS;
            // Blood moveset stage 3, Congeatio: the rime string's burst, the Glacial Course, Crystalline Bloom's spend.
            case RIME_SPLASH, GLACIAL_COURSE, CRYSTALLINE_BLOOM -> CONGEATIO;
            // Blood moveset stage 3, Ferric: the flick, the Retort, Recoil, spent needles and a run's fork.
            case NEEDLE_FLICK, RETORT_GUARD, RETORT_REPEL, FERRIC_RECOIL, NEEDLE_SPENT, IRON_FORK -> FERRIC;
            // Blood moveset stage 3, Ductilis: the signal run's leg and the Current's web.
            case SALTATORY_STEP, SYNAPTIC_WEB -> DUCTILIS;
            // Blood moveset stage 3, Lux: the glint, the Specular Pane and its returns, the Wake glide.
            case FLARE_GLINT, SPECULAR_PANE, PANE_RETURN, WAKE_GLIDE -> LUX;
            // Blood moveset stage 3, Mortem: the cut, the Hunger's draw, bite and wrench, the pledge, the walk and the rise.
            case REAPING_CUT, HUNGER_DRAW, HUNGER_BITE, HUNGER_WRENCH, PLEDGE, PLEDGE_OWED, GRAVEWALK, GRAVE_RISE -> MORTEM;
            // Blood moveset stage 3, Tenebris: the slip and the shade step.
            case VEIL_SLIP, SHADE_STEP -> TENEBRIS;
            // Ground blood, stage 2: a pool drawing back from its spiller.
            case BLOOD_RECOIL -> ANIMUS;
            // Ground blood, stage 3: Animus woken (the beat, the tendons, a crawling heart and its rupture).
            case WOKEN_PULSE, WOKEN_TENDON, CRAWLING_HEART, HEART_RUPTURE -> ANIMUS;
            // Ground blood, stage 3: Ferric woken (the filings, the snap and its clash, the plates and their crush).
            case LODESTONE_BED, FILING_SNAP, FILING_CLASH, CLOSING_PLATES, PLATE_CRUSH -> FERRIC;
            // Ground blood, stage 3: Mortem woken (the rot, the mould and its reopening, the fruiting body and its seeding).
            case WOKEN_ROT, MOLD_MANTLE, MOLD_REOPEN, FRUITING_BODY, FRUIT_SEED -> MORTEM;
            // Ground blood, stage 3: Congeatio woken (the glaze, climbing frost and the frost front).
            case WOKEN_GLAZE, FROST_CLIMB, FROST_FRONT -> CONGEATIO;
            // Ground blood, stage 3: Ductilis woken (the live pool and its shocks, the arc, the impulse).
            case WOKEN_CURRENT, NERVE_ARC, WOKEN_IMPULSE -> DUCTILIS;
            // Ground blood, stage 3: Lux woken (the lens and its light, the prism sweep, the faceted eye and its answers).
            case WOKEN_LENS, PRISM_SWEEP, FACETED_EYE, EYE_ANSWER -> LUX;
            // Ground blood, stage 3: Tenebris woken (the shade, the dark field and the bodies it holds, the shadow on the eyes).
            case WOKEN_SHADE, SHADE_FIELD, SHADE_BLIND, EYE_SHADOW -> TENEBRIS;
        };
    }
}
