# Manipulation looks pass: the looks in scope

Appendix to `2026-12-07-manipulation-looks-design.md`. Generated 2026-12-07 from the eight-school survey (`.superpowers/sdd/2026-12-07-manipulation-visuals/school-*.md` and `check-*.md`), each inventory checked by a second reader. A row is in scope when the survey found a gap; rows it judged at the bar are listed at the end of each school and are not rebuilt. The survey is a starting point: each school's brief (groundwork) re-reads the code and may correct a row.
In scope: 191 looks across eight schools.


## Animus (35 in scope, 1 at the bar)

Today: Vessel and tendon are well covered (Aneurysm, the vein nets, the Tendon Line, the bindings, the heave cord, Riposte's sinew), but no look shows muscle. The Animus material also serves as the mod's plain-blood material, so only looks with named anatomy (hearts, sacs, tendon bundles) read as Animus and no other school; the cloud family and the shared-tier bursts read as generic red mist and spray.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| blood_shot | R cast; heavy family base (volley) | A (2026-11-11 audit) | 2026-10-22 | Small at play distance and reads as blood rather than tendon; no still exists. |
| guided_blood_shot | family form (L1, volley quick release) | A (audit) | 2026-10-22 | Same body as Blood Shot. |
| hematic_mortar | family form (L3, full charge) | A (audit) | 2026-11-16 (tier) / 2026-10-22 | The charge is flat billboard cards: a sheath, a core, four evenly spaced inflow streams and four orbiting clots. It is not golden-angle; in flight it is only Blood Shot's body at a larger size with orbiting clots and drips. (corrected: In AnimusMortemGeometry, MORTAR_CHARGE spaces its streams at i*PI/2. The golden angle 2.39996 appears only in CLOUD, WOUND and the RUPTURE/ANIMUS_IMPACT tier.) |
| sanguine_halo | family form (L4, accent) | B (audit) | 2026-10-22 | There is no halo body; the audit asked for a ring. |
| blood_binding | R cast; heavy family | B (audit) | 2026-10-22 | No sheath, heartbeat sinew or clot knot; Vesper's version draws Ductilis THREAD. |
| lingering_blood_binding | variant | B (audit) | 2026-10-22 | Nothing shows the lingering mode. |
| chain_blood_binding | variant | B (audit) | 2026-10-22 | The chain has no signature of its own. |
| blood_lattice | variant | B (audit) | 2026-10-22 | No lattice web is drawn. |
| blood_binding (heave) | moveset heavy accent | none | 2026-11-28 | The cords read as flat lines and the orb reads as a glow. |
| tendon_line | moveset move (plain hold) | B (2026-11-15 regrade, was C) | 2026-11-16 | Thin, with no knot at the hand. |
| blood_lash | moveset light + heavy (plain blood) | B (2026-11-15 regrade, was A) | ~2026-11-16 (the 12-07 commit only deleted the cut kits) | A thin red stroke at play distance, on the most-seen Animus attack. |
| living_land | moveset heavy; held Projection | B (audit) | 2026-11-16 | The strike burst is the shared golden-angle tier. |
| venous_cling | moveset move (plain hold) | B (audit) | 2026-11-16 | Subtle by design; low priority. |
| hematic_tide | moveset heavy family | none | 2026-11-28 | The silhouette reads as a water wave, with no muscle in it. |
| hematic_slab | moveset guard (school GUARD) | none | 2026-11-28 | Washed out and very translucent in daylight. |
| summon_avatar | passive (family base) | A (audit) | 2026-10-21 | The shell reads as red mist, not flesh or muscle. |
| summon_avatar_arms | family form (stage 2) | A (audit) | 2026-10-21 | Same shell. |
| summon_avatar_armor | family form (stage 3) | A (audit) | 2026-10-21 | Same shell. |
| summon_avatar_legs | family form (stage 4) | A (audit) | 2026-10-21 | Same shell. |
| summon_avatar_complete | family form (stage 5) | A (audit) | 2026-10-21 | Same shell. |
| blood_cloud | R cast; heavy family base | B (audit) | 2026-11-16 (shared tier) | The R cast first throws a BloodCloudCarrierEntity that is invisible for 50 ticks as it rises (empty BloodCloudCarrierRenderer, null trail particle, nothing in tick); after that the cloud is the golden-angle CLOUD card scatter. (corrected: BloodCloudManip spawns the carrier with power (0,1,0); the carrier's renderer has no render override and the entity draws nothing.) |
| expansive_blood_cloud | family form (L1) | B (audit) | 2026-11-16 | No look of its own. |
| pursuing_blood_cloud | family form (L2) | B (audit) | 2026-11-16 | No wake toward its target. |
| sanguine_tempest | family form (L4, accent) | B (audit) | 2026-11-16 | A Magister capstone that looks like Blood Cloud. |
| blood_cloud (condense) | moveset heavy hold | none | 2026-11-28 | The cloud it feeds is still the old puff. |
| blood_rush | moveset move press (plain); R cast | A (audit) | 2026-10-21 | Reads as a dash, and the heel flame borrows Flammeus. |
| blood_aneurysm | R cast (charged); entity cast | A (audit) | 2026-10-22 | No readable still, and its rupture beats are now repeated by the crawling heart. |
| vital_effusion | R cast + held Projection | B (audit) | 2026-11-16 (tier; the case is unchanged since October) | About 15 lines, with no shell, pulse or bloom. |
| conjure_blade | weapon form (Living Blade) | A (audit, for the conjure only) | 2026-11-28 (blade) / 2026-10-21 (conjure) | The finisher is the shared golden-angle burst. |
| crimson_coronation | R cast (charged) | A (audit) | 2026-11-03 | Never seen in game; the roster stills are blank. |
| crimson_tithe | Saint gift (R cast, continuous) | C (audit, written before the D-1 rebuild; never regraded) | 2026-11-16 | Iron dominates the look; the audit grade is stale. |
| vesper/will boss versions | entity-only | none | unknown | The wrong school's look on the bindings. |
| animus_waking (ground blood TURN/SEIZE/HEART) | other | none | 2026-12-07 | Only the beating bed has stills; SEIZE and HEART are unseen, and the heart rupture repeats Blood Aneurysm's beats. |
| pressure (Animus school state and payoff) | other | none | 2026-11-28 (marks), 2026-11-16 (burst) | The payoff burst is the shared golden-angle tier, also used for Living Land's strike and the Blade finisher. |
| animus loom echoes | other | none | 2026-11-28 | A second, particle-only look for all 32 Animus entries that no audit graded. |

At the bar: hematic_riposte.

## Flammeus (24 in scope, 0 at the bar)

Today: Only the newest looks fully read as crimson flame burning out of blood: the woken pools, the sear, Cautery and the Updraft move. The older R casts still draw ThermalGeometry's 2026-10-11 card rings, set over orange molten pools that read as vanilla lava, so half the school reads as generic fire on lava rather than blood that burns.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| crimson_flame_conjuration (R) | R cast | B (2026-11-11 audit) | 2026-10-11 | No signature or phases; a golden-angle tongue scatter. |
| crimson_flame_conjuration (Flame Kindle) | held Sculpting | none | 2026-10-11 | No look of its own. |
| crimson_flame_conjuration (Flame Paint) | moveset heavy | B (2026-11-15 addendum) | 2026-11-29 | Cells reuse the body-wreath branch; the flare is the plain shared ring. |
| pyretic_forge (R) | R cast | B (2026-11-11 audit) | 2026-10-11 (scaled 2026-11-16) | Too small: one crimson-red molten cube like a lava block, with no pour or hammer moment. (corrected: Still visceral-roster-forge-8.png shows a red lava cube, not an orange one.) |
| pyretic_forge (held) | held Sculpting | B (2026-11-11 audit row for the whole manipulation; 2026-11-15 addendum flags PyreticForgeSculpting for recheck) (corrected: The audit never graded the Sculpting on its own, and the addendum lists that class as touched since the audit.) | 2026-10-11 | Same as the R cast. |
| sanguine_ignition | R cast | B (2026-11-11 audit) | 2026-10-11 | Shares IGNITION with reactions, finishers and two other casts; no flare or gutter phase. |
| vitric_combustion (R) | R cast | B (2026-11-11 audit) | 2026-10-11 | No molten core cracking before the burst; panes are flat. |
| vitric_combustion (seed) | moveset heavy | none | 2026-11-28 | Tether is hairline; the bead reads as loose panes. |
| cauterizing_rebuke (R) | R cast | B (2026-11-11 audit) | 2026-10-11 | No hand-press or hiss moment; far too faint. |
| cauterizing_rebuke (Cautery) | moveset guard | none | 2026-11-28 | The vent splash reads as red lava patches; tongues small. (corrected: Still moveset-8-flammeus-cautery-vent-third-person-1.png shows red molten with dark cracks, not orange.) |
| scalding_updraft (R) | R cast | B (2026-11-11 audit) | 2026-10-11 | Card column with no per-mode shape. |
| scalding_updraft (Updraft move) | moveset move | none | 2026-11-28 | The jet reads as a soft red blob; the scorch is a red lava splat. (corrected: Still moveset-9-flammeus-updraft-scalding-third-person-1.png (flammeus-run9) shows a red scorch, not an orange one.) |
| soaring_updraft | family form | B (2026-11-11 audit) | 2026-10-11 / 2026-11-28 | The R cast is the shared card column. |
| suspended_updraft | family form | B (2026-11-11 audit) | 2026-10-11 / 2026-11-28 | The R cast is the shared card column. |
| expulsive_updraft | family form | B (2026-11-11 audit) | 2026-10-11 / 2026-11-28 | The R cast reuses the shared IGNITION. |
| searing_lash (R) | R cast | A (2026-11-11 audit; R cast kept A in the 2026-11-15 addendum) | 2026-10-11 | Thin widths (sheath 0.09); its roster stills (visceral-roster-searing_lash-*.png, 2026-11-15) exist but are empty frames; no CueSeed. (corrected: Stills exist but draw nothing, so it is still unseen in practice. It is not true that no still was taken.) |
| searing_lash (sear) | moveset light | none | 2026-11-28 | A flat, bright red rod while it burns; the clot darkening (lerpColor TINT->CLOT) shows only while it frays. (corrected: StrandRenderer.sear:786 darkens only by the fray. Still moveset-1-flammeus-sear-third-person-1.png shows a neon-red rod.) |
| searing_lash (lash) | moveset heavy (corrected: lashKit (ManipulationInit:1190) puts LashTapStrike (the sear) in the light slot and the lash only in the heavy.) | B (2026-11-15 addendum, lash half) | 2026-12-07 | Same lash body recoloured. |
| conjure_torch | weapon form | A (2026-11-11 audit, marked Verify) | 2026-10-23 (model 2026-11-28, art 2026-11-30) | The head reads cold until the breath. |
| furnace_veins (channel) | R cast | B (2026-11-11 audit) | 2026-10-11 | A crimson-red lava pool with tongues; no veins running out from the feet. (corrected: Still visceral-roster-furnace-16.png shows red molten, not orange.) |
| furnace_veins (held) | held Sculpting | B (2026-11-11 audit row for the whole manipulation; 2026-11-15 addendum flags FurnaceVeinsSculpting for recheck) (corrected: Same as Pyretic Forge: the grade is inherited from the row, and the addendum marks the Sculpting stale.) | 2026-10-11 | Same as the channel. |
| phoenix_debt | passive | A (2026-11-11 audit, marked Verify) | 2026-10-22 | Its roster stills (visceral-roster-phoenix*-*.png) are empty frames, so it is unseen; wings clash with the outpouring rule. (corrected: The stills exist but show only the stand. Fired from ManipulationReactiveEvents:332,374.) |
| flammeus_woken (ground blood) | other | none | 2026-12-07 | Builders called the ceiling flame clumpy and the orbs small. |
| school impact / outpouring / reaction | other | none | 2026-11-16 (impact), 2026-11-28 (outpouring) | The impact flourish is three thin tongues. |

## Ductilis (22 in scope, 4 at the bar)

Today: The 2026-12-07 waking looks (LiveNetGeometry, NerveArcGeometry, WokenImpulseGeometry) read clearly as nerve and live current, and the Command, the puppet strings and the Ward lattice are nervous structures in their own classes. Most of the rest of the school is HutosLib hairline bolts over 0.02 to 0.045 wide ribbons from the shared FerricDuctilisGeometry tier. That reads as generic yellow lightning and washes out in daylight. Sovereign Instinct is drawn wholly in Animus.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| synaptic_jolt | R cast | B (2026-11-11 audit) | 2026-11-28 | A hairline bolt with no layered body and nothing at the hand. |
| synaptic_jolt (held conductor) | held Sculpting | C (2026-11-15 re-grade; NQ-09-2 asks for a fresh design) | 2026-11-28 | No geometry at all; faint in a still and to an onlooker. |
| synaptic_arc_light (arc tap) | moveset light | none | 2026-11-28 | Reuses the R cast's bolt with no geometry or width of its own. |
| synaptic_jolt (the Current) | moveset heavy | none | 2026-11-28 | Trunk is SynapticWebRules.TRUNK_WIDTH 0.2 with a 0.24 glow shell, at the floor of the 0.2-0.3 lesson, not below; only the links are thinner. The trunk reads plainly in the daylight still. (corrected: SynapticCurrentGeometry 107-110; still moveset-15-ductilis-current-web-third-person-0.png.) |
| activation_potential | R cast; family form (Current accent) | B (2026-11-11 audit) | 2026-11-16 | Charge ribbons are 0.025 wide, there is no charged-body state, and the release is plain bolts. |
| synaptic_storm | R cast; family form (Current full release) | B (2026-11-11 audit, capstone row 6) | 2026-11-16 | A Perfectus capstone with no bespoke class; the audit asked for SynapticStormGeometry. |
| sanguine_marionette | R cast; family form (Command hold) | D (2026-11-11 audit, stale) | 2026-11-28 | Strings are ribbonPath 0.1-0.085 under a 0.12 cross-bar on DUCTILIS (not hairlines) but read thin and pale gold in the still; the legacy VisceralMesh MARIONETTE_TETHER/ORDER branch still draws the menagerie leash and Vesper's threads, so the audit's delete-the-legacy-branch step is undone. (corrected: MarionetteTetherGeometry 126-156; ManipulationVisualRenderer 1172-1209; still build/moveset-stage3-stills/ductilis/moveset-21-ductilis-command-strings-third-person-0.png.) |
| deadly_gaze | R cast; moveset heavy (the Stare) | A (2026-11-11 audit) | 2026-11-03 | Half the look is Umbra ink, and the Stare's half-charge line is a hairline in third person. |
| conductive_mark | R cast | B (2026-11-11 audit; 2026-11-15 keeps B) | 2026-11-16 | Ribbons are 0.032 wide, with no sigil and no pulse along the paths. |
| sanguine_ward | R cast | A (2026-11-11 audit) | 2026-10-21 | The oldest A row, and it shares one look with the guard. |
| sanguine_ward (the sheath) | moveset guard | none | 2026-11-28 | No guard look of its own, and the struck moment is a hairline bolt. |
| hemolymphal_pulse | R cast | B (2026-11-11 audit) | 2026-11-16 | A single 0.1 loop; the audit asked for a fraying second ring and ground crackle. |
| saltatory_conduction | moveset move | none | 2026-11-28 | The myelin is on the blood shape, so the run reads as a red wavy blood ribbon. |
| conjure_crossbow | weapon form | A (2026-11-11 audit, conjure only) | 2026-10-21 (conjure); 2026-11-28 (chain) | Shared all-forms conjure; the chain finisher adds CAST_IMPACT, NERVE_HIT and NERVE_PULSE under the conductedArc/conductiveArc/discharge bolts, all shared cues with no crossbow geometry (not bolt-only). (corrected: LivingCrossbowChain 83-144.) |
| living_circuit | R cast | B (2026-11-11 audit) | 2026-11-16 | No glow core or current beads; a Magister drawn at Humilis weight. |
| thread_ripper | R cast | C (2026-11-11 audit) | 2026-11-16 | No severing moment; the audit's batch 2 asks for a bespoke class. |
| sovereign_instinct | passive | B (2026-11-11 audit) | 2026-11-16 | No nerve geometry and no caster-side moment. |
| axonal_transduction | passive | C (2026-11-11 audit) | 2026-10-23 | No departure or arrival in the world. |
| woken_impulse (ground blood) | other | none (GB-14) | 2026-12-07 | The builder called the crossing line thin in daylight. |
| Ductilis entity casts (Wills, Vesper) | entity-only | none | unknown | Entity casts do not use the nerve-command or puppet-string looks. |
| cast outpouring and impact | other | none (rated by the cast-outpouring work, not per row) | 2026-11-28 (outpouring); 2026-11-16 (impact) | Shared with Ferric's impacts on the same material. |
| Disrupted / Paralysis status | other | none | 2026-11-28 | The charge crown is about 0.09 wide on a 0.6-wide body, not 0.03; the 0.03 paths are Conductive Mark's. What it lacks is a readable step per level. (corrected: SchoolStateMarks.disrupted widths are scaled by body width; the 0.032 ribbons are the MARK case.) |

At the bar: hematic_rebuke, hematic_impressment, woken_current (ground blood), nerve_arc (ground blood).

## Lux (21 in scope, 1 at the bar)

Today: Only the ground-blood waking looks from 2026-12-07 (prism sweep, lens pool, faceted eye) read as light, lens and prism. The older R casts are glows, thin beams and wisps, and the 2026-11-26/28 moveset moves read as red-cored lasers because their clot thread dominates in daylight. So as a whole the school reads as generic white light with a crimson tint, not as Lux.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| hematic_flare (R: the Reveal) | R cast | none (the old point FLARE was B in the 11-11 audit) | 2026-11-28 | In a still it cannot be told from the glint, and it is thin. |
| hematic_flare (light: the glint) | moveset light | none | 2026-11-28 | The needle is a hairline and the red clot thread dominates it. |
| hematic_flare (heavy: searchlight and flash) | held Sculpting | B (11-15 addendum, held form) | 2026-12-07 for the file; primed look 2026-11-28 | The Lux material thins the cone to a filament and the near half reads red when heated; the flash is the shared strand pierce. (corrected: StrandRenderer.beam ribbons are camera-facing, so they do not go flat side-on. The thinness comes from the Lux flow material (a fifth of the quad width), and the primed or heated FLAME ribbon reads red near the hand (moveset-11 still).) |
| white_verdict | R cast, and a family form (Flare level 4, loosed from the searchlight's release) (corrected: ManipulationFamilyRegistry:32 registers form("white_verdict", 4) under hematic_flare, and FlareBeamSculpting.judge looses it on release.) | B (11-11 audit) | 2026-09-11 for the beam | Has a small gathering charge and an afterglow, but no scorch, ash or crimson after-image, and nothing prismatic. (corrected: VERDICT_CHARGE draws a focus card with five converging streams (LuxUmbraGeometry 63-73), and ManipulationVisualRenderer:82 gives WHITE_VERDICT an afterglow lifecycle.) |
| prismatic_reproof | R cast | B (11-15 addendum, R cast) | 2026-09-11 | The prism-spray art that NQ-09-2 meant to reuse no longer exists in the code. |
| hematic_beacon | R cast | B (11-11 audit) | 2026-10-11 | Cards and a ripple with no standing body of light. |
| hematic_beacon (held: Lux trace) | held Sculpting | none | 2026-11-16 for the block | Thin pale-gold glowing lines with only a faint travelling brightness wave (0.85-1.0 alpha); no refraction or sparkle. (corrected: GroundRunRenderer.draw modulates Lux alpha with a sine wave, so it is not without shimmer, but the wave is too weak to read. The inventory's 'flat pale texture' is wrong.) |
| lumen_suture | R cast | C (11-11 audit) | 2026-10-11 | No stitches. The SUTURE form is never sent. |
| specular_pane | moveset guard | none | 2026-11-28 | It reads as a red glass shard, and the membrane is nearly clear in daylight. |
| radiant_wake (R channel) | R cast | A (11-11 audit) | 2026-11-29 | The wings are fine filaments and barely show in daylight. |
| radiant_wake (move: the glide) | moveset move | none | 2026-11-28 | The clot threads read crimson and the light barely shows. |
| conjure_spear | weapon form | A (11-11 audit, for the conjure) | 2026-11-30 (spear renderer) | Its lunge bursts reuse the old point FLARE, and its Loom echo shows Ferric's iron conjure, not Lux. (corrected: LuxUmbraEchoCasts:20 registers conjure_spear with Form.FERRIC_CONJURE. LivingSpearLunge also sends a WHITE_VERDICT line, not only the point FLARE.) |
| unclosing_eye | R cast (corrected: It is a Charged Perfectus memory cast with R (Saint gift, D8 floor, ManipulationInit 1152-1158), not 'other'.) | C (11-11 audit; stale, it was graded as one EYE card before the rebuild) | 2026-11-16 | Ungraded since the rebuild, and faint side-on. |
| Lux school reaction (Illuminated spent) | passive | none | 2026-09-15 | The oldest Lux look, still firing on every payoff. |
| Lux cast impact | other | none | 2026-11-16 | Nearly invisible on a pale floor. |
| Lux cast outpouring | other | none | 2026-11-09 | A soft glow by design. |
| LuxWaking turn and touch (WOKEN_LENS) | entity-only | none (GB-15 play row) | 2026-12-07 | The shaft is thin. |
| LuxWaking faceted eye and answer | entity-only | none (GB-15) | 2026-12-07 | Faint from a distance (the builder's own note). |
| Lux Loom echo casts (all nine Lux memories) | other | none | 2026-11-28 | The spear echo uses the Ferric conjure and the Flare echo predates the Reveal, so two echoes misrepresent their memories. |
| Lux entity casts (Vesper, Wills: hematic_flare, prismatic_reproof, hematic_beacon) | entity-only | none | 2026-11-28 | The entity Beacon draws nothing at all, and the entity Flare still uses the oldest Lux look. |
| Lux cue expiry mist (LUX_MIST) | passive | none | 2026-11-04 | A generic soft puff shared by every older Lux cue, with nothing prismatic. |

At the bar: LuxWaking prism sweep.

## Mortem (21 in scope, 3 at the bar)

Today: Today Mortem reads as dark blood with some dust. Its R casts and stage-3 moveset are red drips, red threads and red crescents, and most put their sharpest part on the Animus material. Only the ground-blood waking looks (RotBed, MoldMantle, FruitingBody) and Bloom of Rot read as rot, mold and fruiting fungus, and only the newest three classes use the shader's mold and cap shapes.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| hemorrhage | R cast | B (2026-11-15 addendum, R cast) | 2026-11-16 (look 2026-10-11) | Wet red drips on scattered cards; nothing rots or molds. |
| hemorrhage (reaping cut) | moveset light | none | 2026-11-28 | The edge is blood; only the reap's seam withers. |
| lignum_mortis | held Sculpting (Projection), R cast | C (2026-11-11 audit) | 2026-09-11 | The rot crawl through the wood is not drawn at all. |
| canopy_mortis | family form | C (2026-11-11 audit) | 2026-09-11 | Same as Lignum Mortis. |
| worked_lignum | family form | C (2026-11-11 audit) | 2026-09-11 | Same as Lignum Mortis. |
| exsanguinate | R cast; family form of the Hunger (wrench) | C (2026-11-11 audit, R cast); wrench none | burst 2026-11-16 (look 10-11); wrench 2026-11-28 | The R cast is a recoloured Animus burst with no drain of its own. |
| insatiable_hunger | R cast | B (2026-11-15 addendum, R cast) | 2026-11-16 (look 2026-10-11) | Four low-alpha ribbons: a status marker, not a look. |
| insatiable_hunger (the Hunger) | moveset heavy | none | 2026-11-28 | Too thin in a still, and the blood tint wins over rot. |
| grave_debt | R cast | B (2026-11-15 addendum, R cast) | 2026-11-16 (look 2026-10-11) | A hairline outline at alpha .45, and no refund look in play. |
| blackhearted | passive | B (2026-11-11 audit) | 2026-11-16 (look 2026-10-21) | The rupture is the generic burst, and there is no rot on the heart. |
| funeral_bell | R cast (charged) | A (2026-11-11 audit, marked verify) | 2026-10-22 (look 2026-10-11) | The shell is a camera-facing card (shape 7), not a solid; an unreachable lathed bell sits in ManipulationSignatureEffects; no still has verified the A (corrected: Adds the dormant asset and notes the A rests on code only) |
| carrion_communion | R channel; held Sculpting (Absorption); Hunger kit offer | C (2026-11-11 audit; addendum says recheck) | flows 2026-09-11, AnimusMortem 2026-11-16 | A Congeatio bone look on the remains, and nothing of carrion or rot. |
| fruiting_contagion | R cast; Hunger open accent | A (2026-11-11 audit, marked verify) | 2026-10-11 | Hairline stalks and dark caps, well behind the waking's pale caps. |
| dead_pledge | moveset guard; R pledge | none | 2026-11-28 | The knots read as a smear at play distance. |
| gravewalk | moveset move; R walk | none | 2026-11-28 | The rise reads muddled, with few blood-red fingers. |
| bloom_of_rot | R cast | C (2026-11-11 audit, stale: rebuilt 2026-11-15, not re-graded) | 2026-11-16 | Drawn in Putriciel's materials, not the Mortem material. |
| conjure_sickle | weapon form | A (2026-11-11 audit) belongs to the retired WeaponConjureGeometry conjure cast; the FormFlick out, the blade and the drain are ungraded (corrected: The flick came on 2026-11-28 and the weapon-art remodel on 2026-11-30, both after the audit) | motions 2026-11-30, renderer 2026-11-28, model 2026-10-11 | No rot on the blade or its cuts. |
| entity casts (Wills, Vesper) | entity-only | none | flows 2026-09-11 | An entity's Hemorrhage and Exsanguinate draw no Mortem form at all. |
| Mortem cast impact and outpouring | other (shared) | none | impact 2026-11-16, outpouring 2026-10-19 | Too small to read, with no mold or spores. |
| somatic_loom_echo (all Mortem memories) | other | none | 2026-11-28 (69693eb2f) | Inherits every weak cast form, and the Sickle echo still calls the retired MORTEM_CONJURE. |
| funeral_bell dormant solid bell | other | none | unknown | Dead code, but a ready solid bell body for the funeral_bell upgrade. |

At the bar: mortem waking: rot bed, mortem waking: mold, mortem waking: fruiting body.

## Congeatio (25 in scope, 0 at the bar)

Today: The newer looks read as glaze, frost and ice and as no other school: the stage-3 moveset (2026-11-26) and the woken pools (2026-12-07). Those are Crystalline Bloom, the rime string, the Glacial Course, glaze, frost climb and frost front. The older R casts from 2026-10-11 are golden-angle dark clot scatters in shared ThermalGeometry cases, and the Frozen Cruor blocks show raspberry red, so the school as a whole reads as "dark red lumps" about as often as it reads as ice.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| glacial_grasp | R cast | B (2026-11-11 audit) | 2026-10-11 | It shares one switch case with two other memories and has no silhouette of its own. |
| glacial_grasp (freeze water) | held Sculpting | none | 2026-11-16 | The cell-forming puff is the generic clot scatter. |
| glacial_grasp (thaw) | held Sculpting | none | 2026-11-16 | No melt, drip or steam; it is the same as every break. |
| glacial_grasp (ice hand) | moveset heavy | B (2026-11-15 addendum) | 2026-11-16 | The squeeze has no shatter moment of its own, and the hand lives in the strand renderer, not its own class. |
| cryogenic_pulse | R cast; family form L1 (quick release) | C (2026-11-11 audit) | 2026-10-11 | It is the grasp's ICE scatter (clots, crack web, frost fingers) with no shape and no timeline of its own; it already expands outward and reads boldly. (corrected: ThermalGeometry's CRYOGENIC_PULSE branch scales clots by 1-exp(-age*.1) and grows frostFingers by the same curve; ThermalSurface lays cracks to the radius; still moveset-19-congeatio-grasp-pulse-third-person-1.png shows a wide ring of big clots and a crack web.) |
| rimebound_sentence | charged R cast; family form L4 (full grip) | B (2026-11-11 audit) | 2026-10-11 | The frozen_cruor cage blocks hide the shackles; there is no lock moment or release fray, and the full-grip gesture sends no ICE_CHARGE. (corrected: Still moveset-21-congeatio-grasp-sentence-third-person-1.png shows the cage dominating; the shackle rings are 0.36 to 0.44 radius, body-sized rather than tiny; gesture() passes CHARGE_TICKS with no charge cue.) |
| glacial_rampart | R cast (wall/bastion) | C (2026-11-11 audit) | 2026-11-16 | There is no rising or frosting growth, and the block texture is not ice. |
| glacial_rampart (guard) | moveset guard | none (the audit's C is the R cast's; the guard Sculpting postdates it) (corrected: manipulation-visuals.md row 167 grades only the R cast wall; the guard slot came in blood moveset stage 3.) | 2026-11-16 | A plain red pillar with no growth or guard moment; it joins no DamageStages guard band, so it blocks only with blocks. (corrected: GlacialRampartSculpting has no DamageStages/GuardService call; still moveset-17-congeatio-guard-wall-third-person-1.png shows a flat red pillar.) |
| glacial_course | moveset move | none | 2026-11-28 | The paved cells read red and the strip is dark rather than glassy. |
| glacial_course (rime bridge) | R cast | none | 2026-11-16 | Nothing marks the cast beyond the blocks being placed. |
| osseous_bloom (Crystalline Bloom) | R cast (Rime spender) | C (2026-11-11 audit) on the old BONE look; stale, new look ungraded | 2026-11-28 | It has never been graded, and the spars are a little thin at distance. |
| absolute_stillness | continuous R cast (capstone) | B (2026-11-11 audit) | 2026-10-11 | A capstone with a generic body; the dithered clots read as noise and the ring is a rite boundary. |
| cruor_javelin | R cast | A (2026-11-11 audit) | 2026-10-11 | Strand widths of 0.035 make it a hairline at play distance; the A grade predates every newer look. |
| cruor_javelin (draw and throw) | moveset heavy | B (2026-11-15 addendum) | 2026-11-29 | It is dark and small against a body; held, it looks like a held item. |
| cruor_javelin (rime string) | moveset light | none | 2026-11-28 | In third person the burst reads as red hairline crust. |
| conjure_flail (Living Flail) | weapon form | A (2026-11-11 audit, conjure only, 'verify') | 2026-11-30 | The ICE_BLUE (95,205,255) glow particles in LivingFlailImpactEffects and LivingFlailItem sit off the oxblood-and-frost palette; the conjure itself is a Cruor finish. (corrected: The claim that the conjure is Animus's shared look is wrong per WeaponConjureGeometry.) |
| woken glaze (TURN) | other (ground-blood slight) | none (play row GB-13) | 2026-12-07 | The builder called it the quietest school (GB-13). |
| woken frost climb (CLIMB) | other (ground-blood middle) | none (GB-13) | 2026-12-07 | Small at distance. |
| woken frost front (FRONT) | other (ground-blood major) | none (GB-13) | 2026-12-07 | The shards read dark, as the builder noted. |
| endless_hour | R cast (Saint gift) | B (2026-11-11 audit) on the old clock look; stale, new look ungraded | 2026-11-16 | Never re-graded since the rebuild; it is the Saint's kit, not the school's. |
| entity casts (Will/Vesper/Drudge) | entity-only | as the player rows (B/C) | 2026-10-11 | Vesper's Congeatio variants still draw the oldest looks, including Osseous Bloom as BONE. |
| cruor_javelin (recall) | moveset light | none | 2026-11-29 (382302db2) | No thaw-into-the-hand stream; the refund is invisible. |
| Rime / Set marks | passive | none | 2026-11-28 (69693eb2f) | Set, which every Congeatio move keys on, is not marked distinctly. |
| glacial_rampart (entity cast) | entity-only | as R cast: C (2026-11-11 audit) | unknown | Left out of the inventory's entity row; shares every rampart gap. |
| Vesper glacial flail (FLAIL_ORBIT, FLAIL_SHATTER_SLAM) | entity-only | none | 2026-11-09 (c2323f8af) | Not inventoried or graded. |

## Ferric (30 in scope, 4 at the bar)

Today: Mixed. The 2026-11-28 moveset classes and the 2026-12-07 waking classes read clearly as filings, lodestone and plate: standing filings, needles seated in a hide, folding slabs and a spike run. The 2026-09/10 casts are small plates on a shared switch, or blood streams that read as Animus. A one-shape plate shader plus a borrowed Ductilis translucent pass also means Ferric blood and glow look the same as Ductilis's.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| blood_needle | R cast | A (11-11 audit) | 2026-10-22 | Small at play distance; field lines thin. |
| blood_needle#heavy | moveset heavy | C (11-15, held lance volley) | 2026-11-29 | Needle iron is drawn translucent on the Ductilis shader, not on the plate. |
| blood_needle_fan | family form | A (11-15, R cast) | 2026-10-22 | Held spray cut; only the R cast is graded. |
| blood_needle_lance | family form | A R cast / C held (11-15) | 2026-10-22 | Held form is below the bar. |
| iron_retort | R cast | B (11-11 audit) | 2026-11-16 | Six lines of drawing: no timeline, no blood, no slam. |
| iron_retort#guard | moveset guard | none | 2026-11-28 | Collar too small to read at play distance. |
| ironhearted | R cast | B (11-11 audit) | 2026-11-16 (attachment 2026-09-11) | A capstone drawn as three 0.1-block plates. |
| sanguine_magnetism | R cast | B (11-11 audit; vanilla particles since removed) | 2026-11-16 | The field is a hairline loop. |
| sanguine_magnetism#heavy | moveset heavy | none (ferric_spikes held B, 11-15) | 2026-11-29 | Blood already wells at each spike root over an Animus pool; the real gaps are the caster-only placement ghost and no onlooker view of the run. (corrected: StrandRenderer eruption (line 968) draws blood at every Ferric spike root, and still moveset-13-ferric-run-accent-1.png shows red streaks on bold spikes.) |
| sanguine_magnetism#absorption | held Sculpting | none | 2026-12-07 | No geometry at all. |
| ferric_rampart | family form | B (11-11 audit) | 2026-11-16 | A blood gather plays while it rises and fails, but the standing plates have no blood seam between them. (corrected: FerricDuctilisGeometry.construct calls gather() (six BLOOD ribbons, radius 2.5 for WALL) while forming or failing.) |
| ferric_spikes | family form | B (11-15) | 2026-11-16 | No eruption story on the R cast. |
| ferric_recoil | moveset move | none | 2026-11-28 | Possibly stale: the plates were scaled 1.5x and the ribbon is 0.24 wide after the only stills were taken; it needs a fresh still. (corrected: FerricRecoilGeometry PLATE_SCALE=1.5 (commented as the fix for plates too small in the client proof) and RIBBON_WIDTH=0.24; the stills date from 2026-11-26, before the 2026-11-28 commit.) |
| iron_choir | R cast | B (11-11 audit) | 2026-11-16 | No tethers, no pulse, no sequence. |
| lodestone_collapse | R cast | A (11-11 audit) | 2026-11-03 | 95 lines; reads small for a Perfectus. |
| sanguine_mending | R cast (continuous) + held Sculpting (corrected: SanguineMendingManip:55 sends MENDING (SanguineMendingGeometry) as an R cast; the Sculpting only adds FERRIC_IMPACT, FERRIC_CONJURE and BloodFlowVisuals LIVING.) | A (11-11 audit) | 2026-10-21 | Mostly blood on the Ductilis shader. |
| vascular_dowsing | R cast | D (11-11 audit) | 2026-09-16 | The audit accepts it as UI. |
| lode_draw | held Sculpting | B (11-11 audit) | 2026-11-28 | No iron seam or filings along the lode. |
| hematic_hewing | held Sculpting | C (11-11 audit) | 2026-11-29 | No cut preview and no blade. |
| conjure_axe | weapon form | A (11-11 audit, conjure) | 2026-10-21 conjure; item 2026-11-30 | The item reads Animus pink, not plate. |
| conjure_staff | R cast | A (11-11 audit) | 2026-10-21 | Fine as is; not a Ferric look. |
| blood_projection / blood_absorption | other | A (11-11 audit) | 2026-10-21 / 2026-11-16 | Registered as Ferric, but these are the verbs; leave out. |
| woken_ferric_snap | other | none (its builder called the lines thin) | 2026-12-07 | Lines are thin at distance. |
| ferric_cast_impact | other | none | 2026-11-16 | The sparks borrow Flammeus's molten material. |
| ferric_outpouring_and_tracks | other | none | 2026-11-28 / 2026-10-19 | Not judged here. |
| vesper_ferric_moves | entity-only | none | 2026-11-09 | No Ferric geometry of its own found. |
| vascular_dowsing#projection (gouge cutting) | held Sculpting | D (11-11 audit, folded into the vascular_dowsing row) | unknown | No geometry at the cut; nothing says iron or forging. |
| lodestone_mark | passive | none | 2026-11-28 | The filings are small; lodged needles replace the mark once a body carries one; no still. |
| ferric_loom_echo | other | none | 2026-11-28 | It inherits every cast's gaps; lode_draw and hewing echo only as ORE boxes and impact plates. |
| ferric_paroxysm | other | none | 2026-12-05 | Borrows Flammeus's molten material; humoral rather than a manipulation, so it may be left out on purpose. |

At the bar: blood_needle#light, lodged_needles, woken_ferric_bed, woken_ferric_plates.

## Tenebris (13 in scope, 1 at the bar)

Today: As a whole the school reads today as void holes, dark smoke and violet hairlines, not as ink. Only the 2026-12-07 waking looks and, in design, the stage 3 seam, slip and step are wet ink; every R cast predates them and looks well behind.

| Id | Kind | Grade | Last look work | Gap |
| --- | --- | --- | --- | --- |
| gloam_laceration | moveset heavy | B, 2026-11-15 regrade | 2026-11-16 | Invisible at play distance, and the crack is edged in Lux white. |
| void_shroud | moveset guard | none | 2026-11-28 | The contact knot reads as a black hole, and the drawn sheath is faint. |
| umbral_step | moveset move | none | 2026-11-28 | Small and dark on dark floors, weak at play distance. |
| umbral_reversal | family form | A, 2026-11-11 audit | 2026-10-11 | No look of its own: no link drawn across the swap. |
| blood_eclipse | moveset heavy | B, 2026-11-15 regrade (dome) | 2026-11-16 | Wire cage on Lux rims, a field unseen from outside, a generic flash with a red pool. |
| black_veil_covenant | R cast | C, 2026-11-11 audit | 2026-10-23 (authored 2026-06-10) | A September golden-angle smoke cloud over a pool with a grey rite ring, never rebuilt since. (corrected: git: fa30de5ae (2026-09-11) replaced the June dome with today's pool, wisps and ring; the class is from June, the look is not.) |
| penumbral_drift | R cast | B, 2026-11-11 audit | 2026-10-11 | No drift wake behind the feet; the same cue as Void Shroud. |
| eclipse_well | family form | B, 2026-11-11 audit | 2026-11-28 | The same flat well as the R cast. |
| umbral_rend | moveset heavy | none | 2026-11-28 | Threads read thin and small at play distance. |
| conjure_claws | weapon form | A, 2026-11-11 audit (conjure) | 2026-11-30 (hits); conjure 2026-10-21 | The everyday hit uses the school's weakest cut. |
| entity casts | entity-only | none | unknown | Inherits every gap above. |
| shared cast layers | other | none | 2026-11-09 (outpouring); impact 2026-10-21 | The fog and the impact are smoke, and the expiry motes use Mortem's mauve. |
| umbral_step / void_shroud / gloam_laceration / blood_eclipse (Drudge) | entity-only | none | unknown | Invisible: not even the player looks are reused, unlike EntityCasts and Vesper. |

At the bar: tenebris waking (reference).
