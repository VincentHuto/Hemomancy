# Ductilis look brief

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-ductilis.md`, `check-ductilis.md`) and a fresh read of the
code. This brief is the instruction every Ductilis builder follows and the yardstick the Ductilis reviewer judges by.
Where it and the appendix disagree, this brief holds (section 7 says why). Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/main/resources`, `docs/` or `build/`. Line
numbers are from the tree of 2026-12-07; the groundwork (Task G1) may move a few, so find the named method.

## 1. Identity

**Ductilis is nerve and live current.** (owner, 2026-12-07)

The blood becomes nerve tissue and carries a signal. A Ductilis look has anatomy: an axon with a myelin sheath, the
nodes between its segments where the signal jumps, cell bodies (somas) as bright knots, dendrites and terminal arbors
where a nerve meets what it acts on. Current is what runs in that tissue: beads racing along a fibre, a crack of
discharge leaping a gap, a surface gone live. Ductilis is the wet point of the humoral compass
(`docs/LORE_REFERENCE.md` 4.2), so its current runs through bodies, water and metal, never through empty sky as weather.

**It must not read as:**
- hairline yellow lightning: a thin jagged white or yellow line with nothing round it (the HutosLib bolts of today);
- weather: a bolt from the sky, a storm cloud, a flat electric ring on the floor;
- Lux: white beams, lenses, prisms, warm bile gold or ochre (the Lux brief takes those; Lux must not fork);
- Ferric, which shares this school's shader: no plates, filings, needles or rust;
- Animus or plain blood: no red ribbons, no clot-red sheath, no crown spiral of sinew;
- Tenebris: ink is at most a small accent where Deadly Gaze and Thread Ripper carry it as their secondary Temper.

**The bar** is the ground-blood waking of 2026-12-07 (`docs/GROUND_BLOOD.md`, "The Ductilis ladder"):
`client/render/world/LiveNetGeometry.java`, `NerveArcGeometry.java` and `WokenImpulseGeometry.java`. Read all three
before building. They read in daylight on stone because every thread is wide (LINE ribbons at half-widths of 0.2 to
0.45) inside a GLOW sheath, and because each has structure: somas, dendrites, nodes, a timeline in named ticks.

**Read unlike what is built.** Each new look must not repeat these finished looks, by name:
- `LiveNetGeometry`: a net of somas and dendrites lying over a pool;
- `NerveArcGeometry`: two braided strands from a hillock to a body (no new look braids two strands);
- `WokenImpulseGeometry`: beads leaping node to node with three rings at the struck body and a jagged cage (no new look
  uses three stacked rings or the jagged cage);
- `NerveCommandGeometry` (Hematic Rebuke and Impressment, at the bar): a net over the skull, pulses down the spine, a
  sigil at the nape (no new look draws on the skull or the nape that way).

Within the school, two looks must never read alike. Section 5 gives each look one silhouette; keep to it.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=ductilis`, Task G2) stages every Ductilis shot this way.

- **Time and light.** Day at 6000 (noon, clear). Night at 18000 (midnight, clear). No torches in frame.
- **Floor.** Ductilis is a light school; its hard case is pale yellow on a pale floor at noon, where the old looks washed
  out.
  - Day: a 32 x 32 floor of `minecraft:smooth_stone`.
  - Night: the same floor in `minecraft:polished_deepslate`.
- **Props.** The held conductor needs a 5 x 5 water pool one block deep 5 blocks ahead of the caster, and beside it a
  row of six iron blocks. Axonal Transduction needs a run of `hemomancy:nerve_fiber` 14 blocks long on the floor with a
  `hemomancy:synaptic_node` at each end, the caster standing on the near node.
- **Bodies.** Husks with NoAI, Silent and PersistenceRequired, facing the caster (several looks sit on the head and
  chest). Re-summon them for every shot.
  - Line looks (Synaptic Jolt, the arc tap, Thread Ripper, Deadly Gaze, Conductive Mark): one body at 5 blocks on the
    aim, two more at 6.5 and 8 blocks, 1.5 blocks either side of the line, for the arcs that follow.
  - Area looks (Activation Potential, Hemolymphal Pulse): six bodies on a ring 3 to 5 blocks round the caster; for the
    Pulse, three more at 10, 15 and 20 blocks.
  - Chain looks (Synaptic Storm, the charge arc, the Living Crossbow): six bodies in a loose zig-zag, 3 to 4 blocks
    apart, starting 5 blocks ahead. For the charge arc and the crossbow's conducted hops, lay Disrupted on them first
    (two levels each, through `SchoolHitHelper.charge`).
  - Thread Ripper: a bound Puppeteer summon at 6 blocks whose owner (the review client's second body, or a husk set as
    its owner) stands 3 blocks to its side, so the controller's thread has an origin. The puppet is at about 25
    percent health for the UNRAVEL shot and at full health for the DISRUPT shot.
  - Living Circuit: the caster alone (the loop through the caster's own hands); the allied case is captured once with
    the onlooker harness in Task F1.
  - Sanguine Ward's sheath: one body strikes the caster from the front in melee, and a skeleton at 10 blocks shoots.
- **Cameras.** Each moment is captured in both views:
  - first person, from the caster's eyes (the source hand or Staff head in frame);
  - third person, from 8 and from 16 blocks off the middle of the look, 45 degrees to the right of the aim, 2 blocks
    above the floor;
  - for the strikes along a line (Synaptic Jolt, the arc tap, Thread Ripper, the Stare) one more third-person shot at 16
    blocks, 90 degrees off the line (side-on), where the old bolts vanished.
- **Names.** `build/looks-review-client/screenshots/ductilis/<id>-<moment>-<view>-<light>-<dist>.png`, as Task G2 fixes.
  The moments for each look are the ticks listed under "Stills at" in its section.
- **The budget scene** (Task F2) casts Synaptic Storm and Activation Potential among its four casters; both must stay
  under the per-look quad cap (section 5).

## 3. Materials

### Today

- **Render type:** `client/render/world/FerricDuctilisRenderTypes.NERVES` (`"ductilis_impulse"`), built once by
  `SchoolRenderTypes.create` with its own `Clock`: translucent, no depth write, no cull, no lightmap. It is reached as
  `LuxUmbraBatch.Material.DUCTILIS` through `ThermalRenderTypes.material`. Ductilis adds no render type in this pass.
- **Shader:** `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_ductilis.{json,vsh,fsh}`, with the
  `noise/value_hash` and `noise/material_noise` includes. Vertices go through `client/render/world/MaterialQuads` with
  `seedTile` (U = shape tile, V = seed tile, alpha times 255). The fragment colour mixes toward `(1, .98, .87)` by
  `core * .65`.
- **Shapes today:**

  | id | name | what it draws |
  | --- | --- | --- |
  | 0 | `LINE` | a filament: a hot core about a twentieth of the quad's width (half-width 0.028 in V, wavering 0.045 either side), a soft halo, a pulse travelling along U |
  | 1 | `GLOW` | a soft noisy haze disc, no core, alpha at most 0.28 |
  | 2 | `CRACKLE` | three wavering jagged vertical bands that flicker |
  | 3 | `SPARK` | a point with a hot core |
  | 4 and every id above | `STREAK` / `BLOOD` | a soft flowing band (`FerricDuctilisGeometry.ribbon` picks 4 for the blood colour) |

- **The shader is shared.** Ferric's flows (needles, Retort, Recoil, lodestone, Sanguine Mending), the plain kit's
  sinews (`OutpouringBrushes.sinew`), the cast impact (Ductilis and Ferric), Seraphae's radiance and telegraphs, the
  paroxysm surge and the waking all draw on it. The cast impact sends id 7 (`SLASH`) here, and the shared
  `LuxUmbraGeometry` primitives may send any Lux sprite id up to 15; all of those fall into the last branch and draw
  `STREAK` today. So ids 5 to 15 are in use as `STREAK` and must keep drawing it.

### New shapes (add-only)

Add these branches to `manipulation_ductilis.fsh` ahead of the final `else`, each matching its exact id (for example
`shape > 15.5 && shape < 16.5`), and nothing else in that file. Ids 0 to 15 are not touched. Ductilis owns ids 16 to 23
on this shader; Ferric adds nothing to it (Ferric's own pass is in its brief). Before adding, grep every caller that
draws on `Material.DUCTILIS` for a shape id of 16 or more; there is none today. Name the ids as constants in one class
under `client/render/world/looks/ductilis/` (for example `DuctilisShapes`), not in `FerricDuctilisGeometry`. Use only
GLSL the existing school shaders already use, and prove the shader with a client launch (glslang misses NVIDIA errors).

| id | name | what it draws |
| --- | --- | --- |
| 16 | `MYELIN` | a sheathed nerve band: opaque pale segments filling about seven tenths of the quad's width, cut by narrow darker node gaps every quarter of the quad's length along U, and one bright bead that jumps from gap to gap (saltatory, a step a gap, not a smooth slide) |
| 17 | `AXON` | the daylight nerve line: a solid core across about a third of the quad's width (about six times `LINE`'s), a thin darker rim on both edges (the vertex colour times about 0.45), and a travelling brightening of the core along U |
| 18 | `SHEATH` | a glow sheath for a path: a soft band with a brighter edge on both sides and no noise holes, alpha up to about 0.5 at the edges, so the halo survives noon (`GLOW` is a noisy disc that tops out at 0.28) |
| 19 | `SOMA` | a cell body on a card: a round nucleus with a bright nucleolus off centre, a thin membrane rim, and a slow throb of the nucleus with time; a knot that still reads at 16 blocks (`SPARK` is a point that vanishes there) |
| 20 | `ARBOR` | a terminal arbor on a card: five to seven dendrites branching out from the card's centre, each forking once or twice, thin bright cores, seeded by the seed tile; for where a nerve meets what it acts on |
| 21 | `DISCHARGE` | a crack of current along a band: a wide zig-zag core with one or two short forks inside the quad, re-jagged three times a second from time, a white-hot centre; for current leaping a gap, never for a nerve |

Lessons that hold for every Ductilis builder:
- `LINE` draws a core a twentieth of its quad. A line that carries a look on its own at 16 blocks is `AXON` or `MYELIN`
  at a half-width of 0.18 or more, inside a `SHEATH` of 1.4 to 1.6 times that half-width. Thinner lines (0.1 to 0.16)
  read at 16 blocks only as part of a structure with lit knots and their own sheath (the strings, the Mark's paths, the
  Circuit's loop). Nothing in a Ductilis look is thinner than a half-width of 0.1, except a core line laid over a wider
  band.
- `GLOW` is for haze only, never for a sheath along a path. `SPARK` is for small flecks, never for a knot.
- The blend is translucent, so contrast comes from the depth accent (rims, node gaps) and from structure, not from
  more yellow.
- In first person, drop `SHEATH` and `GLOW` cards within 0.6 blocks of the palm or Staff head (magnified, they turn
  blocky; `docs/MANIPULATION_VISUALS.md` "Anchoring").

## 4. Colour

- **Body colours stay those of the bar:** nerve fibre `0xFFE8A0` (`FerricDuctilisGeometry.NERVE`) and the lemon sheath
  `0xFFE84A` (`LiveNetGeometry.BOLT`). Base tint for `MYELIN` and `SOMA` may be white `0xFFFFFF` where the shape writes
  its own shading.
- **Accent pair:**
  - **hot core `0xF4FFD0`**, a lemon white: for cores, node beads, nucleoli and the centre of a discharge. It is cooler
    than Lux's bile gold, which keeps the two schools apart.
  - **depth accent `0x5E5A16`**, a dark nerve olive: for the rims of `AXON`, the node gaps of `MYELIN`, the shadow side
    of a soma and the underside of a sheath on the floor, so a look keeps an edge on smooth stone at noon. It is a dark
    yellow-olive (hue about 58 degrees): never brown-red (Ferric's rust), never green (Unstained), never ochre (Lux).
    It is a shadow on a translucent rim or gap, never a band of its own with a sheen or a hard edge, so it cannot read
    as brass or bronze.
- `CORE 0xFFD2C4`, the Riposte rule's peach, leaves the Ductilis looks this pass touches; `CLOT 0x7A1020` and
  `BLOOD 0x9C263B` leave them too (the signal run's sheath is the main offender).
- **Plain blood** shows only where the mechanic is blood, on the plain-blood material from Task G1, never on Animus:
  - the heartbeat Hemolymphal Pulse feels in each body it tags (a small red bead beating inside that body's soma,
    section 5.12), because the Pulse is a blood-sense;
  - where a live conductor run passes through a turned Ductilis pool (`ConductionManager.isConductor` asks
    `BloodPools.turnedCovers`), the pool keeps its own waking look; the run's look does not cover the pool's cells.
  Nowhere else.
- **Secondary Tempers** show only as a minor accent at the mechanic's moment, never as the body of a look:
  - Deadly Gaze (Tenebris): an ink slit in the retina's pupil while the grip seizes, and an ink splash at most 0.6
    blocks across under the slam, gone by tick 8 of the slam;
  - Thread Ripper (Tenebris): one small ink bead at each severed end, ticks 2 to 8 of the cut;
  - Conductive Mark (Ferric): four to six iron filings standing up on the mark's band for the stamp only, drawn on Ferric's own material (ticks 0 to 6);
  - Hemolymphal Pulse (Animus): the felt heartbeat above;
  - the others (Sanguine Ward's sheath, the Command's strings, the signal run, Sovereign Instinct, the Living Crossbow)
    draw no secondary.

## 5. The looks

Each section gives the id and kind and its round; the mechanic's moments in ticks read from the code (class and line);
what it looks like today; what it must become; the classes it replaces; and the moments its stills take. Class names
under `client/render/world/looks/ductilis/` are this brief's; where Task G1 already named a class, G1's name holds.
Every look:
- draws on `Material.DUCTILIS` (the accents of section 4 on their own materials), registered through the
  `looks/ductilis/DuctilisLooks` registrar only, with its timing in a pure rules class (no Minecraft types) covered
  by a JVM test, and a source-contract test of its registration;
- keeps the server's timing: visual phases are decorative and never gate play;
- ends by fraying (widths grow, alpha falls, it drifts up), never by popping;
- roots hand looks on the real palm (`CasterFrame.hand`) and Staff looks on the Staff's drawn head
  (`HeldWeaponPose.top`), drops the near 40 percent of a strike in first person, and hides when its source is invisible;
- reads `AnimationTime` and freezes under `/tick freeze`;
- stays under about 1,500 quads at its peak (the reviewer flags more); the one exception is the live conductor run
  (5.9), which keeps today's 2,048-quad cap because a run's size is the player's;
- still draws when the cue has no keyed player (an entity cast, a Loom echo), rooted on the cue's own points.

### Forms

**Existing forms this school owns** (re-registered to the new look, same payload): `SYNAPTIC_WEB`, `LIGHTNING_CHARGE`,
`THREAD_CHARGE`, `THREAD`, `MARK`, `CIRCUIT`, `NERVE_PULSE`, `PARALYSIS`, `SALTATORY_STEP`, `MARIONETTE_TETHER`,
`MARIONETTE_ORDER`, `GAZE_CHARGE`, `GAZE_GRIP`, `GAZE_SLAM`, `COMMAND`, `SOVEREIGN_LASH`. `COMMAND` and
`SOVEREIGN_LASH` are drawn today in `AnimusMortemGeometry` on the Animus material, but only Sovereign Instinct (and
Vesper's and the echoes' copies of it) sends them; they move to Ductilis. The Animus builder must not rebuild them.

**Forms this school must not change:** `NERVE_HIT` (the waking's arc and impulse land with it through
`DuctilisLightningEffects.conductorDischarge` and `nervousImpact`, and the Sanguine Ward R cast uses it), `WARD`,
`NERVE_COMMAND`, `WOKEN_CURRENT`, `NERVE_ARC`, `WOKEN_IMPULSE`, `CAST_IMPACT`, `WEAPON_CONJURE`. No in-scope look
sends `NERVE_HIT` after this pass; each draws its own contact.

**Reserved forms.** Task G1 appends `DUCTILIS_LOOK_1` to `DUCTILIS_LOOK_8`. Today several Ductilis moments are HutosLib
bolts (`LightningTesterSpawner`) or a shared burst; the anti-goals forbid both. Each moves to its own form by changing
only what the server sends (new helpers in `common/manipulation/ductilis/DuctilisLightningEffects`, positions and
timings as today, no bolt spawned):

| form | look | count carries | sent from today |
| --- | --- | --- | --- |
| `DUCTILIS_LOOK_1` | the arc tap (5.2) | 1 tap, 2 circuit closed, 3 fizzle, 4 conductor | `SynapticArcLight:91`, `:115`, `:124` |
| `DUCTILIS_LOOK_2` | Synaptic Storm's leaps (5.7) | the hop's index; 100 for the ground strike with no hop | `conductiveArc` from `SynapticStormManip:88`; the ground strike through `energizeAimed` from `SynapticStormManip:103` |
| `DUCTILIS_LOOK_3` | the Living Crossbow's conducted hop and discharge (5.19) | the hop: the levels spent (1 to 5); the discharge: 10 plus the levels | `DuctilisLightningEffects.conductedArc` (line 135) and `discharge` (line 161) from `LivingCrossbowChain:83`, `:138` (`conductCue`, which also runs for the bolt's own body from `:62`) |
| `DUCTILIS_LOOK_4` | Synaptic Jolt's strike (5.1) and a live run's discharge (5.9) | 1 body, 2 conductor, 3 run discharge into a body | `DuctilisLightningEffects.synapticJolt` (line 63) from `SynapticJoltManip:49`, `EntityCasts:225`, `DrudgeActions:156`; `conductorStrike` (line 29) from `ConductionManager:216`, `SynapticLiveSculpting:136`; `conductorDischarge` (line 35) from `ConductionManager:256`; an energized Ferric relay's pulse arc (`conductiveArc` from `ConductionManager:182`, count 3 from the relay's body); an aimed relay struck by `energizeAimed` (`synapticJolt` from `ConductionManager:213`, count 2 ending on the relay) |
| `DUCTILIS_LOOK_5` | Activation Potential's release (5.6) | the body's index | `DuctilisLightningEffects.activationPotential` (line 43) from `ActivationPotentialManip:54`; `EntityCasts:204` |
| `DUCTILIS_LOOK_6` | the charge arc, the school payoff (5.8) | the hop's index | `conductiveArc` from `SchoolHitHelper:123`; the Living Crossbow's plain hop, `LivingCrossbowChain:86` |
| `DUCTILIS_LOOK_7` | Sanguine Ward's sheath (5.13) | the pool's points while held; 99 for a struck burst | `refreshSanguineWard` while sheathed (`ManipulationReactiveEvents:171`), the absorbed hit's pool update (`:213`) and burst (`:215`, `:221`) and `SanguineSheathSculpting:123`, `:178` |
| `DUCTILIS_LOOK_8` | Axonal Transduction's departure and arrival (5.4) | 1 depart, 2 arrive | `AxonalTransductionManager.transition` (line 235) |

`ConductionManager.energizeAimed` gains a parameter for which look its strike draws, used by both its branches (an
aimed Ferric relay at line 213 and a conductor block at line 216): the R cast's conductor variant from
`SynapticJoltManip:43`, the tap's conductor variant from `SynapticArcLight:84`, and Storm's ground strike from
`SynapticStormManip:103`. Every cue a client must tell apart rides its own form or count; two attached cues of one form
on one body replace each other on the client (`ManipulationVisualRenderer` line 147), so no look may need two. The old helpers stay for the callers this pass does not touch (section 8), so the HutosLib
bolts are left only where the look is out of scope. No payload is added or re-laid, so `PROTOCOL_VERSION` is not bumped
by this school.

**The groundwork's registrations** (`client/render/world/looks/ductilis/DuctilisLooks`, as Task G1 left them on
2026-12-07) agree with this table for `DUCTILIS_LOOK_1` to `_3` and for every existing form above, with one exception:
G1 registered `NERVE_HIT` to `SynapticJoltLook`. That cannot stay once the Jolt is rebuilt, because the waking lands
with `NERVE_HIT`. The Ductilis author registers `NERVE_HIT` to a class that keeps today's drawing for good
(`NerveHitLook`, never rebuilt in this pass) and moves `SynapticJoltLook` to `DUCTILIS_LOOK_4`. G1's
`ActivationPotentialLook` on `LIGHTNING_CHARGE` holds: it draws the family charge (5.5), and the same class draws the
release on `DUCTILIS_LOOK_5` (5.6). The author registers `DUCTILIS_LOOK_4` to `_8` and adds the classes G1 did not make:
`NerveHitLook`, `ChargeArcLook`, `LiveConductorLook`, `SanguineSheathLook`, `DisruptedCrownLook` and
`AxonalTransductionLook`.

### PILOT

### 5.1 Synaptic Jolt, the R cast (`synaptic_jolt`, R cast) (PILOT)

- **Kind:** Humilis quick R cast; also cast by Vesper (`VesperManipulationCoverage:71`), the Wills and Drudges
  (`EntityCasts.synapticJolt`, `DrudgeActions.synapticJolt`).
- **Moments (`SynapticJoltManip.getAction`, lines 35 to 58):** no charge. Release and contact are the same tick (0):
  the nearest harmable body in a 7-block cone (cosine 0.72, line 25) times Sanguine Reach is struck for 3. Today's
  presentation (`DuctilisLightningEffects.synapticJolt`, lines 63 to 77): a bolt that lives 6 ticks, a fork off the body
  that lives 4, a restrike at tick 3 (`restrike`, line 261, scheduled `getGameTime()+3`) living 3 ticks, a nerve link
  for 10 ticks (line 71) and a `NERVE_HIT` burst for 12. End: tick 12. Cooldown 25 ticks (`ManipulationInit:370`). With
  no body in the cone, an aimed conductor is energized (count 2) or only a sound plays.
- **Today:** a HutosLib hairline bolt (size 0.014) from 0.4 blocks in front of the eyes, a 0.055 link ribbon and a
  small crackle of 0.035 ribbons on the chest. Nothing at the hand. It vanishes side-on at 16 blocks.
- **Must become:** one myelinated axon struck from the casting palm to the body's chest: a `SHEATH` band (half-width
  0.32) under an `AXON` core (0.22) with `MYELIN` banding (0.16) over it, kinked once or twice and never zig-zagged.
  Ticks 0 to 2 it throws out of a `SOMA` hillock on the palm (0.3) and its node gaps light one after another toward the
  body; on contact an `ARBOR` (0.8 across) closes round the chest with a `SOMA` flash. At tick 3 one hot bead runs back
  along the nodes (the restrike); it holds to tick 6 and frays 6 to 12. At 16 blocks it reads as one thick pale-yellow
  nerve (never Lux's bile gold) with a lit knot at each end, not a crack of lightning. The conductor variant ends in an `ARBOR` spread flat over the
  struck block's face instead of the chest.
- **Replaces:** for these callers, the bolt, fork, restrike, link and `NERVE_HIT` of `DuctilisLightningEffects.synapticJolt`
  and `conductorStrike`. Class `looks/ductilis/SynapticJoltLook` with `SynapticJoltLookRules`.
- **Stills at:** ticks 0, 1, 3, 6 and 10; the conductor variant at 1 and 6.

### 5.2 The arc tap (`synaptic_jolt`, moveset light, `SynapticArcLight`) (PILOT)

- **Kind:** Ductilis's school light in the weapon grip, on Synaptic Jolt's kit (`ManipulationInit:374`).
- **Moments (`SynapticArcLight.strike`, lines 67 to 109; `SynapticArcRules`):** a click strikes at tick 0 the nearest
  body in a 7-block cone (cosine 0.72) for 1.5 and Disrupts it 10 ticks (line 118). The next tap may land at tick 12
  (`COOLDOWN_TICKS`, line 15). A second tap on the same body within 20 ticks (`CIRCUIT_WINDOW_TICKS`, line 17) closes
  the circuit: 2.5 damage and a level of charge (line 102; the charge at most once in 40 ticks per body,
  `REMARK_WAIT_TICKS`, but the closing look shows on every closing tap). With no body: an aimed conductor is energized (line 84), or a
  free bolt runs to the cone's end (the fizzle, lines 88 to 94). Today the burst is `NERVE_HIT` for 10 ticks, count 1
  or 2 (line 124), over the Jolt's bolt (line 115).
- **Today:** the R cast's hairline bolt, kinked, from in front of the eyes to the body, and a white crackle on the body.
  The third-person still shows no arc at all.
- **Must become:** a short crack of live current from the Staff's drawn head: one `DISCHARGE` band (half-width 0.26) in
  a `SHEATH` (0.36), forking once near the body into two fingers that grip the shoulder, and a `CRACKLE` crown (0.5) on
  the body. Strike 0 to 1, hold 1 to 3, fray 3 to 9, so it is gone before the next tap. The closing tap draws a second
  band back from the body to the Staff head, so the two make a closed loop with a `SOMA` knot (0.3) where they meet on
  the body: it reads as a circuit closing. The fizzle runs to the cone's end and splits into three dying fingers in the
  air. It is current, not nerve: no myelin and no arbor, so it never reads as the R cast.
- **Replaces:** the tap's use of `synapticJolt`, `conductorStrike` and `NERVE_HIT`. Class
  `looks/ductilis/SynapticArcLightLook` with `SynapticArcLightLookRules`.
- **Stills at:** tap 0, 1, 3 and 6; circuit 0, 2 and 5; fizzle 0 and 2.

### 5.3 Thread Ripper (`thread_ripper`, R cast, charged) (PILOT)

- **Kind:** Summa charged R cast (`ManipulationInit:1135`), Tenebris secondary.
- **Moments (`ThreadRipperManip`):** the charge must be full: 30 ticks (`CHARGE_TICKS`, line 36; a release below it is
  refused, lines 50 to 57). `THREAD_CHARGE` draws while held (`ManipulationVisuals.chargeForm`). Release, tick 0: a
  24-block ray (line 65) picks the body; `ThreadRipperRules.outcome` gives DISRUPT (a quarter of its maximum health as
  damage and its commands silenced for 100 ticks, lines 73 to 75), UNRAVEL (a bound puppet at 30 percent health or
  less, or a foreign summon: the body is discarded at tick 0, lines 76 to 79) or nothing (a message, no cue). The
  `THREAD` burst lives 24 ticks from the controller's eyes (or the caster's) to the target's eyes (lines 87 to 88).
  Cooldown 240.
- **Today:** the charge is two short parallel 0.026 ribbons in front of the caster; the release is three parallel 0.026
  ribbons whose middle parts by `age * .028` up to 0.4, with a flash card for 7 ticks. Invisible at stand distance.
  An unravelled body simply disappears.
- **Must become:**
  - **Charge:** a short taut nerve cord stretched between the caster's hands (`CasterFrame.hand` to its mirror across
    the body, since the frame gives only the main hand; in first person the main hand to a point 0.7 blocks to its
    side): `MYELIN` 0.14 in a `SHEATH` 0.22,
    a `SOMA` at each end, its banding running faster and its sheath tightening as the charge nears 30. Never two
    parallel lines.
  - **Release:** the controlling thread appears whole from the controller's eyes to the puppet's nape, a thick nerve
    cord (`AXON` 0.2, `SHEATH` 0.3) carrying the controller's beads toward the puppet for 2 ticks. At tick 2 it is cut
    at its middle with a white `DISCHARGE` flash (0.8 across); the two cut ends recoil toward their owners, curl and spit
    current, and fray from the cut outward by tick 16.
  - **UNRAVEL:** the puppet's own nerve net, seven to nine `AXON` lines (0.12) laid through a silhouette of its height,
    comes apart from the cut down to the feet over ticks 2 to 14, each strand peeling away and drifting up as fibre, so
    the vanished body is seen to unthread where it stood.
  - **DISRUPT:** the cut end whips back into the puppet and its net flickers dark twice (the silence), ticks 2 to 10.
  - **Tenebris accent:** one small ink bead at each severed end, ticks 2 to 8 only.
  - At 16 blocks the cord, the cut flash and the unthreading silhouette read.
- **Cue change:** the `THREAD` burst carries the outcome in its count (1 DISRUPT, 2 UNRAVEL) and the target's height in
  its radius, so the look can draw a body that is already gone.
- **Replaces:** `FerricDuctilisGeometry` cases `THREAD` and `THREAD_CHARGE` (lines 143 to 158) and the
  `ManipulationSignatureEffects` `THREAD` branch (lines 68 onward). Class `looks/ductilis/ThreadRipperLook` with
  `ThreadRipperLookRules`. Vesper's four Blood Binding variants also send `THREAD` today
  (`VesperManipulationCoverage:40`, `:41`, `:42`, `:51`), and so do the Loom echoes of three Animus memories
  (`AnimusEchoCasts:105`, `:112`, `:132`); they are Animus's to move to its own looks (`docs/looks/animus.md` 5.20 lists
  them), and until they move they draw the cut. Record it here if it is not done. Vesper's own Thread Ripper
  (`VesperManipulationCaster`, the `UNRAVEL` kind) hauls the player's puppet away with `PuppetStrings.unspool` rather
  than discarding it, so it sends count 1 (the cut and the whip back, no unthreading) with the puppet's height as its
  radius in place of 1; the Loom echo (`DuctilisEchoCasts:198`) sends count 1 as it does.
- **Stills at:** charge at 10 and 30; release at 1, 3, 8 and 14 for each outcome.

### 5.4 Axonal Transduction (`axonal_transduction`, passive) (PILOT)

- **Kind:** Perfectus passive (`AxonalTransductionManip`).
- **Moments (`common/manipulation/ductilis/AxonalTransductionManager`):** departure, tick 0: touching a
  `synaptic_node` while eligible starts the session (`begin`, lines 102 to 125; `transition` at line 125). Travel: the
  traveller moves along `nerve_fiber`/`nerve_bundle` blocks at 1.6 blocks a tick (`AxonalTravelPath.SPEED`, line 11; 0.3
  in precise mode, line 12). Every 4 ticks the server sends two glow motes (line 176) and every 6 ticks while moving a
  HutosLib arc behind (lines 178 to 179). Arrival: on reaching a node the traveller is set on a safe landing and the
  session ends (`end`, `transition` at line 227). The same `end` also runs when a session is lost or the traveller
  stops being eligible, after the recovery teleport home, so the arrival look plays there too. Neither end lasts any
  time on the server.
- **Today:** ten gold glow motes at each end, motes along the way, and for onlookers a 0.1-block box in
  `RenderType.lightning()` at the traveller's eyes (`client/screen/overlay/AxonalTravelView.renderWorld`, line 63).
  Nothing shows a body leaving or arriving.
- **Must become:**
  - **Departure** (count 1, at the node, ticks 0 to 10): the traveller's outline, from feet to its height (sent in the
    radius), is traced in `AXON` fibres (0.12) that peel away from the head downward and run down the legs into the
    node, their node gaps lighting in sequence toward it; a `SOMA` flare (0.6) at the node at tick 6 as the last fibre
    goes in; fray 6 to 10. It reads as a body becoming nerve and entering the block, never as streams sucked into a
    point (no funnel, no vacuum shape). The server has already moved the player onto the fibre path at tick 0
    (`begin`, line 121), so the look draws the outline where the cue says, not where the body now is.
  - **Travel** (every frame, from each traveller the client sees, no cue): a hot `SOMA` bead (0.35) at the traveller's
    eyes, trailing a `MYELIN` wake (0.18) along its last 3 blocks of positions, with a `SHEATH` round the wake; the bead
    reads at 16 blocks at 1.6 blocks a tick.
  - **Arrival** (count 2, ticks 0 to 10): the reverse: fibres throw up out of the node and weave the body from the feet
    upward, a `SHEATH` flash round the whole body at tick 4.
  - The traveller's own screen view (the rest of `AxonalTravelView`) is not touched.
- **Cue change:** `transition` sends `DUCTILIS_LOOK_8` (count 1 or 2, radius the player's height) in place of the ten
  glow motes; `tick` stops sending the motes and the HutosLib arc. The sound stays.
- **Replaces:** the glow motes and `ARC` in `AxonalTransductionManager` and the box in `AxonalTravelView.renderWorld`
  (the travel draw moves to `looks/ductilis/AxonalTransductionLook.collect`, called from the renderer's per-frame
  pass). Class `looks/ductilis/AxonalTransductionLook` with `AxonalTransductionLookRules`.
- **Stills at:** departure 2, 6 and 9; travel mid-run (third person only, 8 and 16 blocks side-on); arrival 2, 4 and 9.

### WAVE 2

### 5.5 The family charge (`LIGHTNING_CHARGE`: Activation Potential's and Synaptic Storm's R charge, the Current's hold) (wave 2)

- **Kind:** charge cue of the Synaptic Jolt family.
- **Moments:** Activation Potential charges 30 ticks (`ActivationPotentialManip:16`), Synaptic Storm 60
  (`SynapticStormManip:19`); both show `LIGHTNING_CHARGE` while held (`ManipulationVisuals.chargeForm`). The
  Current sends it each pulse, every 10 ticks, life 14, its radius the storm strength `charge / 60` (lines 149 to 150);
  it retires at the hold's end (lines 213, 233). Full is radius 1 (`packet.radius() >= .999`). On the Current the
  radius is not the accent's measure: the accent opens at 15 ticks of hold (radius 0.25, `ACCENT_FULL_TICKS` 30 times
  `ACCENT_MIN_STRENGTH` 0.5) and the Storm at 30 (radius 0.5, `STORM_MIN_TICKS`).
- **Today:** seven 0.025 ribbons converging on a ball in front of the caster, a spark and a haze card, a crackle and a
  0.05 ring. On the stand the charge is invisible; it is also a detached ball beside the caster.
- **Must become:** the charge builds in the casting arm, not in the air: a `SOMA` on the palm (0.15 growing to 0.35)
  sends `AXON` dendrites (0.1 to 0.16) up the forearm to the elbow, their node gaps filling one by one with the charge,
  a `SHEATH` round the forearm that brightens with it. At radius 0.5 (half the R casts' charge; on the Current, 30
  ticks, where a release throws the Storm) the upper arm lights too; at full a `CRACKLE` (0.4) flickers over the palm
  and the sheath flares each 5 ticks. On the Current a radius of 0.25 or more (the accent is open) lights the palm's
  `SOMA` hot core. It is hand-anchored (add the form to `ManipulationVisualRenderer.bodyAnchored`, section 6); in first
  person it shows on the drawn hand only.
- **Replaces:** `FerricDuctilisGeometry` case `LIGHTNING_CHARGE` (lines 125 to 142). Class
  `looks/ductilis/ActivationPotentialLook`.
- **Stills at:** charge 25, 50 and 100 percent (Storm R cast), and the Current at 15 and 30 ticks of hold.

### 5.6 Activation Potential (`activation_potential`, R cast charged; the Current's accent) (wave 2)

- **Kind:** Mediocritas charged R cast; the Current's accent form (`SynapticCurrentSculpting.accent`, lines 193 to 205,
  at half strength or more: 15 of 30 ticks). Entity cast by Vesper (`VesperManipulationCoverage:70`) and the Wills (`EntityCasts.activationPotential`,
  lines 197 to 216); the Drudge action draws nothing (`DrudgeActions:140` to `:150`).
- **Moments (`ActivationPotentialManip.getAction`, lines 38 to 63):** release tick 0: every harmable visible body within
  5 blocks, in UUID order, is struck for `5 * strength` at once (line 48). Today each takes a bolt (7 ticks) and a
  `NERVE_HIT` burst (12 ticks), and the
  first six a restrike at tick 3 and a fork (`DuctilisLightningEffects.activationPotential`, lines 43 to 61). End about
  tick 10. Cooldown 30.
- **Today:** a burst of thin bolts to up to six bodies; no charged-body state at the moment of release.
- **Must become:** the potential fires out of the caster's whole body at once: from the chest, one `AXON` (0.2) to each
  body in reach, straight and unkinked, node gaps lighting outward from the caster over ticks 0 to 2, an `ARBOR` (0.6)
  on each chest; under the caster a starburst of short `AXON` roots (0.14) running out 2.5 blocks over the floor and
  stopping, lit in the same tick. Restrike at 3 on the first six; fray 6 to 12. It reads as a body firing all its nerves
  outward, never as the Pulse's travelling wave (5.12) or the Storm's leaps (5.7).
- **Replaces:** `DuctilisLightningEffects.activationPotential`'s bolts for this caller; `EntityCasts:204`'s use of the
  Jolt; the Drudge action gets the same cue. Class `looks/ductilis/ActivationPotentialLook`.
- **Stills at:** 0, 2, 4 and 8.

### 5.7 Synaptic Storm (`synaptic_storm`, R cast charged; the Current's full release) (wave 2)

- **Kind:** Perfectus charged R cast (`ManipulationInit:989`); the Current's release at 30 ticks of hold or more
  (`SynapticCurrentSculpting.end`, lines 209 to 221). Vesper's variant sends `NERVE_PULSE` today
  (`VesperManipulationCoverage:129`).
- **Moments (`SynapticStormManip.getAction`, from line 47):** 60-tick charge. Release tick 0: a chain from the caster
  hops body to body within 18 blocks, up to `scaledCount(1, 8)` bodies by charge, through energized Ferric relays, all
  in the same server tick (`conductiveArc` at line 88). A relay hop does not count against the bodies, so a chain through
  relays can run to `DuctilisRules.MAX_TRAVERSAL` (32) hops. Each struck body is paralysed 10 to 60 ticks by charge
  (line 99, held to 20 on a player; drawn by 5.17). With no hop, the aim is energized (line 103). Cooldown 100.
- **Today:** hairline zig-zag bolts hopping body to body, busy rather than bold; no body of a storm.
- **Must become:** a capstone you can follow at 16 blocks. Shown one hop every 2 ticks (presentation only, through
  `DuctilisLightningEffects.later` as the crossbow chain does; the hits stay at tick 0). Each leap is a long `DISCHARGE`
  (0.3) in a `SHEATH` (0.45) arching 1 to 2 blocks above the line between bodies, with a `SOMA` flare (0.5) and an
  `ARBOR` (0.9) on each body it lands on. The first leap rises out of the caster's raised hand. After the last hop the
  whole chain stays lit as one connected web, dimming, for 10 ticks, so the player sees every body it took at once;
  then it frays over 8. Budget: about 150 quads a leap for the first eight; a leap past the eighth (only a chain through
  relays gets there) drops its arch and sheath and draws as a bare `DISCHARGE`, so the whole storm stays near the
  1,500-quad mark. The ground strike (count 100, no hop) is one leap from the raised hand to the struck face, landing
  in an `ARBOR` (0.9) spread over the face. A cue whose `from` equals its `to` (Vesper's `AREA` variant below, radius 3)
  draws a storm knot there: a `SOMA` flare and four short leaps from it to the floor at its radius.
- **Replaces:** `conductiveArc` bolts and links for this caller. Vesper's variant sends `DUCTILIS_LOOK_2` in place of
  `NERVE_PULSE` (one line in `VesperManipulationCoverage`; his `AREA` kind sends it as a burst at the target with `from`
  equal to `to`). Class `looks/ductilis/SynapticStormLook`.
- **Stills at:** hops 1, 3 and 6 shown; the whole web held (2 ticks after the last hop); the fray.

### 5.8 The charge arc (school payoff, `SchoolHitHelper.arc`) (wave 2, added)

- **Kind:** the Disrupted payoff: fires on every Ductilis hit on a charged body, so it is among the school's most-seen
  looks. Also the Conductive Mark's own arc (`markArc`, line 81) and the Living Crossbow's plain hop
  (`LivingCrossbowChain:86`, shown 3 ticks a hop, `LivingCrossbowChainRules.HOP_CUE_TICKS`).
- **Moments (`SchoolHitHelper.arc`, lines 94 to 130; `DuctilisChargeRules`):** tick 0: from the charged body to up to
  three bodies within 5 blocks (four from a full conductor), nearest first, all struck together for 2 (4 for the Mark's)
  and laid one level of Disrupted each (lines 125 to 129). The cue is sent as one charge travelling body to body
  (line 123: from the body before to the next, nearest first), though each is reached from the charged body. One body
  arcs no sooner than 15 ticks after its last (`ARC_PACE_TICKS`). A body under Ferric's Lodestone arcs too (line 96).
- **Today:** `conductiveArc`: a hairline bolt and a 0.055 link per hop, a restrike at 3.
- **Must become:** short, low, quick jumps of current along the path the cue gives: from the charged body's chest a
  `DISCHARGE` (0.22) in a `SHEATH` (0.32) to the nearest body, then on from each to the next, kept low (no arch), shown
  one after another 1 tick apart by the hop index (the delay is the look's, client side), each landing as a small
  `SOMA` (0.3) on the chest; the source body's Disrupted crown (5.16) flashes as the charge leaves it. Strike 0 to 2,
  fray 2 to 10, so it is gone before the body may arc again. It reads as charge jumping between bodies, smaller and
  lower than the Storm's leaps.
- **Replaces:** `conductiveArc` for these callers. Class `looks/ductilis/ChargeArcLook`.
- **Stills at:** 0, 2 and 6.

### 5.9 The held conductor (`synaptic_jolt`, held Projection Sculpting, `SynapticLiveSculpting`) (wave 2)

- **Kind:** Synaptic Jolt's tool work on open-grip Projection (`Sculptings.synapticJoltConductor`, line 292; only the
  conductor half is registered).
- **Moments:** each paid pulse (every 10 ticks: 20 mL a pulse at 40 mL a second, `BLOOD_PER_PULSE` line 43) strikes the
  conductor in the aim (`SynapticLiveSculpting.pulse`, lines 120 to 141; strike at line 136). Every Ductilis hit on a
  body touching a conductor makes a run live too (`energizeTouching` from the Jolt, the tap, the Current, Activation
  Potential, the Storm and the Wills' casts), so this run look serves them all. The run it makes live
  stays energized 40 ticks (`ConductionManager.ENERGIZED_TICKS`, line 40) and pulses every 10 (`PULSE_TICKS`, line 41),
  shocking up to three bodies touching it (`conductorDischarge` at line 256). The client draws the run's block faces
  from `ConductionPathPacket` (`FerricDuctilisEffects.render`, lines 67 to 95), fading over its last 8 ticks.
- **Today:** a hairline bolt from in front of the eyes to the block; the run's faces flicker with `CRACKLE` quads
  (`0xFFE4A0`); each shock is a hairline bolt and a `NERVE_HIT`. Faint in a still and to an onlooker.
- **Must become:** the strike is the Jolt's conductor variant (5.1) from the palm, renewed each pulse. The live run is a
  surface gone live: on each exposed face of a conductor block a crawling net of `AXON` lines (0.08 to 0.12, never a
  ring) re-strung every 3 ticks, with a `SOMA` bead (0.2) at each block's centre that pulses on the run's 10-tick beat;
  on water, the same net skates over the surface. A shock into a body is the Jolt's run-discharge variant: an `AXON`
  (0.18) from the touched face to the body's chest with an `ARBOR` there. The run keeps today's cap of 2,048 quads in
  all: the net is drawn on the faces nearest the camera until the cap would be passed, and every further face takes
  one `SHEATH` quad.
- **Relays:** an owned Ferric construct on the run, or aimed at, is a conductor too. Struck by `energizeAimed` (line
  213) it takes the variant's conductor strike ending on the construct; energized, it pulses every 10 ticks into up to
  three bodies touching it (`tickFerric`, line 182), drawn as the run-discharge variant from the construct's body. The
  construct itself is Ferric's look.
- **Replaces:** the `CRACKLE` face quads in `FerricDuctilisEffects.render` (moved into
  `looks/ductilis/LiveConductorLook`, called from there), and the `conductorStrike`/`conductorDischarge` bolts and the
  relay's `synapticJolt` and `conductiveArc` for these callers.
- **Stills at:** the first pulse at 1 and 6; the run held at 20; a shock at 1 and 5; the fade at 36.

### 5.10 The Current (`synaptic_jolt`, moveset heavy, `SynapticCurrentSculpting`) (wave 2, narrowed)

- **Kind:** the Synaptic Jolt family's heavy (`Sculptings.synapticJoltCreature`, line 287), an accepted 2026-11-28 look.
  Its forms are 5.6 (accent) and 5.7 (release).
- **Moments (`SynapticCurrentSculpting.pulse`, lines 142 to 178; `SynapticWebRules`):** a pulse every 10 ticks
  (`CADENCE`). Per pulse: the trunk strikes hand to root 0 to 1, the links run out 1 to 2, the beads flare 1 to 4, the
  web holds dim 4 to 8 and frays 8 to 10. A struck body keeps a live bead 20 ticks.
- **Today:** the trunk is at the lesson's floor (half-width 0.2 with a 0.24 `GLOW` shell at alpha 0.2) and reads in
  daylight; the links are 0.15, 0.115 and 0.094 (`linkShare`) and read as fine gold wire; beads are `SPARK`s.
- **Must become:** keep the structure, timeline and trunk width. The trunk takes `MYELIN` banding over its `LINE`, and
  its shell becomes a `SHEATH` (0.3, alpha 0.4). Links still thin by index, but from a wider start: 0.2, 0.18
  and 0.16 (never below 0.16, which is above today's first link of 0.15), each in its own
  `SHEATH`; their fork stays. Beads become `SOMA` (0.22 struck, 0.14 live). Nothing new at the feet.
- **Replaces:** the drawing inside `SynapticCurrentGeometry` (moved to `looks/ductilis/SynapticCurrentLook`; rules stay in
  `SynapticWebRules`, which is not edited: `SynapticWebRulesTest` pins `linkShare`, so the link widths are set in the
  look's own rules class and tested there).
- **Stills at:** pulse ticks 1, 3 and 7 with three links.

### 5.11 Conductive Mark (`conductive_mark`, R cast) (wave 2)

- **Kind:** Mediocritas quick R cast, Ferric secondary. Entity casts: Vesper (`VesperManipulationCoverage:72`), the Wills (`EntityCasts.conductiveMark`,
  lines 234 to 246), the Drudges (`DrudgeActions:161` to `:169`, no `MARK` cue today).
- **Moments (`ConductiveMarkManip.getAction`, lines 44 to 63):** tick 0: the nearest harmable body in a 14-block cone
  (cosine 0.86) takes two levels (line 55), Glowing for 120 ticks, five HutosLib ring bolts (line 57), the `MARK` cue for
  120 ticks radius 0.6 (line 58), and its own arc at once (line 59, drawn by 5.8). The mark's cue retires when the charge
  ends (`ManipulationStatusVisuals.queue`, line 36). Cooldown 50.
- **Today:** five 0.032 gold paths up the body and a small ring of bolts at the chest; barely visible on the stand.
- **Must become:** a stamped sigil of nerve on the body: at tick 0 to 4 a closed band of `MYELIN` (0.14) snaps shut
  tight round the chest (1.1 times the body's width, pressed to it, never floating clear of it), with six `SOMA` knots
  (0.18) on it and a `CRACKLE` (0.6) as it closes; from
  the knots `AXON` paths (0.1) climb to the shoulders and down to the hips. It holds for the charge's life, a bead
  running up each path on a 20-tick beat; it frays over 8 ticks when the cue retires. Ferric accent at the stamp only.
  It reads at 16 blocks as a lit band round the chest.
- **Replaces:** `FerricDuctilisGeometry` case `MARK` (shared case at lines 111 to 124) and the five ring bolts. The
  Drudge action sends `MARK`. Class `looks/ductilis/ConductiveMarkLook`.
- **Stills at:** 0, 3, 30 and the retire fray.

### 5.12 Hemolymphal Pulse (`hemolymphal_pulse`, R cast) (wave 2)

- **Kind:** Humilis quick R cast, Animus secondary. Entity casts: Vesper (`VesperManipulationCoverage:75`), the Wills (`EntityCasts.hemolymphalPulse`,
  lines 177 to 195: `NERVE_PULSE` radius 7); the Drudge action draws nothing (`DrudgeActions:182` to `:190`).
- **Moments (`HemolymphalPulseManip.getAction`, lines 42 to 66):** tick 0: every harmable body with blood within 24
  blocks is Glowing for 300 ticks, charged one level if at half health or less (line 53), and tagged
  (`sensoryResponse`, line 55: `NERVE_HIT` attached, radius 0.4, 18 ticks). The caster sends `NERVE_PULSE` radius 24 for
  32 ticks and twelve radial HutosLib bolts (`DuctilisLightningEffects.hemolymphalPulse`, lines 186 to 204). The drawn
  ring grows 0.85 blocks a tick (`FerricDuctilisGeometry`, line 160), so it reaches 24 blocks by tick 28. Cooldown 200.
- **Today:** one thin pale ring (0.1) on the floor and a star of short bolts.
- **Must become:** the caster's own pulse thrown out as a wave of depolarisation over the ground: a doubled front, an
  outer `MYELIN` front (0.22) broken into short forked dendritic segments with a `SHEATH` (0.32), and a second fraying
  front 1.5 blocks behind it, both growing at 0.85 blocks a tick to the cue's radius. The gaps between segments are at
  least as long as the segments, so neither front ever reads as a ring on the floor (the identity's "flat electric
  ring"). From the caster's chest eight short `AXON` spines (0.16) at tick 0 to 3. Each tagged body (the tag variant,
  attached to the body) shows a `SOMA` (0.35) at its chest that flashes as the front passes it, with a small
  plain-blood bead beating inside it on the plain-blood material (the felt heartbeat). It reads at 16 blocks as a wave
  you see cross the ground and the bodies answer.
- **Cue change:**
  - The caster's wave is `NERVE_PULSE` count 3 from a new helper; the twelve radial bolts go. Count 1 is left to the
    old helper `hemolymphalPulse(Player)`, which the Naeglerophaeon still calls (section 8): the look keeps today's
    ring for count 1, moved unchanged, so that boss's burst does not change.
  - `sensoryResponse` sends `NERVE_PULSE` attached to the body (count 2) in place of `NERVE_HIT`, with `to` the
    caster's position and a life of 18 ticks plus the ticks the front needs to reach the body (its distance over 0.85,
    at most 29), so a body at 20 blocks still answers when the front arrives (today's tag dies at 18 ticks, before a
    front at 0.85 a tick passes 15 blocks). It gains the caster as a parameter; its callers are
    `HemolymphalPulseManip:55` and `EntityCasts:182`.
  - The Wills' wave (`EntityCasts:185`, radius 7) sends count 3. The Drudge action sends the same cues.
- **Replaces:** `FerricDuctilisGeometry` case `NERVE_PULSE` (lines 159 to 166, kept only as the count-1 ring) and the
  radial bolts for the player and entity casts. Class `looks/ductilis/HemolymphalPulseLook`.
- **Stills at:** 2, 8, 16 and 28; a tagged body at the front's passing.

### 5.13 Sanguine Ward's sheath (`sanguine_ward`, moveset guard, `SanguineSheathSculpting`) (wave 2)

- **Kind:** Ductilis's school guard (`ManipulationInit:393`). The Sanguine Ward R cast is out of scope (section 7).
- **Moments:** opens at once (`opensAtOnce`, line 95); `begin` (line 121) throws six HutosLib bolts round the body
  (line 123). A paid pulse every 20 ticks (`SanguineSheathRules.CADENCE`) raises or refills the pool
  (`refreshSanguineWard`, lines 156 to 172: up to six points, the `WARD` cue for 25 ticks). Walking pace 0.6. An
  absorbed hit: the `WARD` cue refreshed with the pool left (`ManipulationReactiveEvents:213`), `NERVE_HIT` at the chest
  for 10 ticks (`:215`), a jolt at a melee striker (`:221`), and a level of charge on the striker or on a shooter within
  24 blocks (`SHOOTER_RANGE`), the shooter also jolted (`SanguineSheathSculpting.struck`, lines 169 to 181).
- **Today:** the R cast's diamond lattice while held, a hairline bolt to the striker; in the stills the hurt flash buries
  the lattice.
- **Must become:** a sheath of myelin wound round the body: broad spiral bands of `MYELIN` (0.2) from shins to
  shoulders, one band a pool point (up to six), turning slowly, their node gaps glowing; a `SHEATH` (0.3) round each
  band. A band dims and unwinds as its point is spent. Struck: the bands on the struck side flash and a `DISCHARGE`
  (0.24) leaps from the struck point to the striker (or the shooter), landing as a `SOMA` (0.3) there, over ticks 0 to
  6. It reads at 16 blocks as a wound coil of nerve, never as the R cast's lattice.
- **Cue change:** while the sheath is held, `refreshSanguineWard` (line 171) and the absorbed hit's pool update (line
  213) send `DUCTILIS_LOOK_7` attached to the player (count the pool's points) in place of `WARD`, and the absorbed hit
  and the struck jolts send its struck burst (count 99) in place of `NERVE_HIT` and the bolt. Without the sheath both keep `WARD`, `NERVE_HIT` and the bolt (the R cast's look). `begin` stops throwing
  the six bolts.
- **Replaces:** for the sheath only, `SanguineWardGeometry` and the bolts. Class `looks/ductilis/SanguineSheathLook`.
- **Stills at:** held at 20 (six bands) and after three points spent; struck from the front at 1 and 4; a shot at 2.

### 5.14 Saltatory Conduction, the signal run (`saltatory_conduction`, moveset move) (wave 2)

- **Kind:** Ductilis's school movement on the movement key (`SaltatoryRun`).
- **Moments (`SaltatoryRun`, `SaltatoryRules`, `SaltatoryTrailRules`):** a leg rides at 1.4 blocks a tick (`SPEED`), at
  most 14 ticks (`LEG_LIMIT_TICKS`), overrunning the node by 2.5; up to three nodes chained, each within a 12-tick window.
  The `SALTATORY_STEP` cue lives 22 ticks (`CUE_TICKS`, line 70), sent at line 203. Nodes every 1.4 blocks flare 4 ticks
  as the rider crosses; the contact flares 5; the laid sheath frays over 8. At contact a `NERVE_HIT` is sent for 10
  ticks (line 334). Cooldown 30.
- **Today:** the laid sheath is the blood shape in `CLOT 0x7A1020` at half-width 0.15 under a 0.55-alpha nerve line
  (`SaltatoryStepGeometry`, line 221), so the run reads as a red wavy blood ribbon between bodies.
- **Must become:** a myelinated tube laid along the arc the rider takes: `MYELIN` (0.24) in a `SHEATH` (0.34), continuous
  behind the rider with a node gap every 1.4 blocks, each gap a `SOMA` (0.22) that flares as the chest crosses it; the
  road ahead stays faint. The contact splits the tube round the body with its own flare. No red anywhere. It must read
  unlike the waking impulse: a continuous tube that carries the rider, never isolated beads leaping.
- **Cue change:** the contact no longer sends `NERVE_HIT` (the leg cue draws its contact; the arc it fires is 5.8).
- **Replaces:** the sheath and node drawing in `SaltatoryStepGeometry` (moved to `looks/ductilis/SaltatoryConductionLook`; the
  cage and wake may stay, widened to at least 0.12). `SaltatoryTrailRules` keeps its numbers.
- **Stills at:** mid-leg at 4, contact at the crossing tick, the chain's second leg, the fray at 18.

### 5.15 Sanguine Marionette, the Command's strings (`sanguine_marionette`, R cast continuous; the Command's hold) (wave 2)

- **Kind:** Humilis continuous R cast and the Command's held form (`NerveCommandSculpting`).
- **Moments (`HematicCommandManager.visual`, lines 456 to 471; `MarionetteTetherRules`; `SanguineMarionetteRules`):** the
  `MARIONETTE_TETHER` cue is refreshed while held, each life at most 10 ticks; strings emerge 0 to 4 (`EMERGE_TICKS`),
  an order (`MARIONETTE_ORDER`) snaps the strings that move the limbs 0 to 6 (`SNAP_TICKS`), the sprig flares 0 to 2.
  The hold lasts at most 160 ticks and 16 blocks (`MAX_TICKS`, `maintain`); cooldown 120.
- **Today:** a floating cross-bar (0.12) over the hand and four strings at 0.1 to 0.085 on `LINE`; they read thin and
  pale gold. The ambient motes are Animus (`ManipulationMaterials:51`).
- **Must become:** keep the structure and every timing. The bar becomes a short myelinated rod (`MYELIN` 0.16) with a
  `SOMA` (0.22) at each end; the four strings become `MYELIN` (0.14) in a `SHEATH` (0.22), sagging as the rules say; each
  string ends on the puppet's joint in a small `ARBOR` (0.35); on an order the taut strings flash with a bead running
  bar to joint. At 16 blocks the four strings and the bar read.
- **Keep:** the legacy `VisceralMesh` path for Vesper's borrowed Crossbar threads (boss moves), which share the two
  forms when no puppet resolves (`ManipulationVisualRenderer` lines 1216 onward since the groundwork; 1172 to 1209
  before it). The menagerie leash also falls to that path today, but the plain brief moves it off `MARIONETTE_TETHER` to
  its own plain and Animus forms (`docs/looks/plain.md` 5.7, `TendonLeashLook`), so do not build for it here. Do not
  change `ManipulationMaterials.forForm` for `MARIONETTE_*` while the leash still shares it; the new look draws no
  ambient motes of its own colour.
- **Replaces:** the drawing in `MarionetteTetherGeometry` (moved to `looks/ductilis/SanguineMarionetteLook`).
- **Stills at:** emerge 2, held 30, an order at 1 and 4, the release.

### 5.16 Disrupted, the school's charge (`SchoolState.DISRUPTED` mark) (wave 2)

- **Kind:** status mark, drawn every frame from the school state (`SchoolStateVisuals:84` to
  `SchoolStateMarks.disrupted`, lines 184 to 203).
- **Moments (`DuctilisChargeRules`):** each new level stamps a 10-tick animation; levels stack to the caster's cap
  (`SchoolStateRules.BASE_CAP` 3, or `RAISED_CAP` 5 for a caster in a full Edacious set; the client knows the levels,
  `SchoolCombatState.Entry.levels`, but not the cap); the state lasts 120 ticks, refreshed by each level; each level
  interrupts 10 ticks; reaching the cap paralyses a non-boss for 30 ticks (5.17), at most once in 100.
- **Today:** four flickering crackle arcs crowning the head (about 0.09 wide on a 0.6-wide body) that rebuild on every
  stamp; nothing shows how many levels the body carries.
- **Must become:** a crown of knots at brow height: one `SOMA` (0.16) for each level, spaced round the head, lit; the
  unlit places up to three (the base cap) show as faint dots, and a fourth and fifth appear only when lit, since the
  client cannot see a raised cap; a short `DISCHARGE` (0.1) crackles between neighbouring lit knots, never closing round
  the head. Each stamp lights the next knot with a flash (ticks 0 to 3). At five levels, or while the full stack's
  paralysis is on the body, all the knots flare together every 10 ticks; they never join into a band (no ring round the
  head, no crown spiral, which is Animus's). Subtle as an overlay (alpha at most 0.7, no thick strands), but the count
  reads at 8 blocks.
- **Shared file:** the one call at `SchoolStateVisuals:84` changes to the new class and passes `meter.levels` (the
  `Mark` carries a count of 1 for Disrupted, line 66); nothing else in that file.
- **Replaces:** `SchoolStateMarks.disrupted`. Class `looks/ductilis/DisruptedCrownLook`.
- **Stills at:** one, three and five levels; a stamp at 1.

### 5.17 Paralysis (`PARALYSIS` status) (wave 2)

- **Kind:** status cue on the paralysis effect (`FerricDuctilisStatusVisuals.added`, lines 66 to 70, and on tracking).
- **Moments:** attached for the effect's duration: 10 to 60 ticks from Synaptic Storm by charge, 30 from a full stack (20
  on a player, `DuctilisRules.paralysisDuration`); retired on removal (`ManipulationStatusVisuals.queue`). The cue rides
  the effect, not the school, so Hematic Riposte's stun (`HematicRiposteEvents:177`) and the Congeatio waking's set
  (`CongeatioWakingSession:178`) wear it too, as they do today; the look stays the effect's look for all of them.
- **Today:** seven 0.042 paths up the body and a spark at the head.
- **Must become:** the body's nerves seized still: a frozen net of `AXON` lines (0.12) down the limbs and trunk, dim and
  unmoving (no travelling pulse), and at the neck a bright `SOMA` (0.3) where one signal after another arrives from the
  head and stops, a failed pulse every 8 ticks. It reads at 16 blocks as a body held by its own wiring, never as the
  waking's jagged cage.
- **Replaces:** `FerricDuctilisGeometry` case `PARALYSIS` (shared case at lines 111 to 124). Class
  `looks/ductilis/ParalysisLook`.
- **Stills at:** 2, 15 and the end.

### 5.18 Living Circuit (`living_circuit`, R cast continuous) (wave 2)

- **Kind:** Magister continuous R cast.
- **Moments (`LivingCircuitManip.getAction`, lines 50 to 70):** a pulse every 20 ticks (`ManipulationChannelManager`,
  `PULSE_TICKS` line 21). Each pulse, for the nearest three allies within 10 (or the caster alone): Speed II and Haste II
  for 25 ticks, armed for 40 (`armLivingCircuit`, `ManipulationReactiveEvents:82` to `:85`, `CIRCUIT` cue 40 ticks), a
  25-tick link from the caster (`DuctilisLightningEffects.livingCircuit`, line 241), and an arc from the ally to the
  nearest hostile within 4 for 2 (line 66). The armed ally's next direct melee hit (`circuitLanded`, lines 348 to 362)
  retires `CIRCUIT`, charges the target one level, attaches Conductive Mark's `MARK` to it and arcs to it. Cooldown 80.
- **Today:** thin gold paths up the caster, a 0.055 link, an arc to the hit body; a Magister drawn at Humilis weight.
- **Must become:** a closed conduit: from the caster to each ally a loop of two parallel `AXON` strands (0.14) 0.3 apart,
  current beads running out along one and back along the other; each armed ally's forearms wrapped in a `SHEATH` (0.2)
  with `MYELIN` cuffs while armed. The pulse's arc is a `DISCHARGE` (0.2) from the ally's hand to the hostile. The armed
  hit closes the loop: the cuff runs down the striking arm into the target as a `SOMA` (0.3) and an `ARBOR` (0.6). Alone,
  the loop closes through the caster's own body: out of one palm, up that arm, across the chest and down the other arm
  to the other palm, two strands on the skin with the beads running round, never a cord stretched in the air between
  the hands (that is Thread Ripper's charge, 5.3). Distinct from the Mark: no band round the chest.
- **Cue change:** the loop and the armed cuffs ride one cue, because two attached `CIRCUIT` cues on one body would replace
  each other on the client: `armLivingCircuit` (`ManipulationReactiveEvents:82` to `:85`, given the caster by
  `LivingCircuitManip:60`) sends its attached `CIRCUIT` (40 ticks, count 1) with `to` the caster's eyes, and the look
  draws the loop for the first 25 ticks of each pulse's cue and the cuffs for all 40; `livingCircuit` sends nothing in
  place of the generic link. The pulse's arc and the armed hit send `CIRCUIT` bursts (count 2 and 3) in place of
  `conductiveArc` and `MARK`. A `CIRCUIT` burst with no entity whose `from` equals its `to` (Vesper's `STRIKE` variant,
  `VesperManipulationCaster`, radius 1.5, count 1) draws the armed hit's landing at that point.
- **Replaces:** `FerricDuctilisGeometry` case `CIRCUIT` (shared case at lines 111 to 124) and the link and arcs for this
  memory. Class `looks/ductilis/LivingCircuitLook`.
- **Stills at:** the loop at 5 and 15; an arc at 1; the armed hit at 1 and 4.

### 5.19 The Living Crossbow's finisher (`conjure_crossbow`, weapon form chain) (wave 2)

- **Kind:** the weapon form's chain finisher (`LivingCrossbowChain.run`); the conjure itself is out of scope.
- **Moments (`LivingCrossbowChain`, `LivingCrossbowChainRules`):** a hop is shown every 3 ticks (`HOP_CUE_TICKS`); a hop
  onto a Disrupted body spends its charge (line 83, `conductedArc`: bolts living 16 and 14 ticks, a restrike, a fork, an
  earthing bolt, a link for 16 plus the delay) and discharges it (`conductCue`, lines 130 to 149: a bolt from 5.5 blocks
  above, a star of six plus two per level bolts, the cast impact at its heaviest, `NERVE_HIT` 18 ticks, `NERVE_PULSE` 16
  ticks). A plain hop is 5.8.
- **Today:** twin-stranded bolts, a sky bolt that reads as weather, and two shared bursts with no crossbow geometry.
- **Must become:** the conducted hop is one thick myelinated cord (`MYELIN` 0.22 in `SHEATH` 0.34), heavier than any
  other Ductilis hop; the spent body discharges by earthing: current drains down its legs into the ground as `ARBOR` roots
  (1.2 to 2 blocks by levels) spreading over the floor, and six to ten short `AXON` spines (0.16) stand out of the chest
  for 4 ticks. No sky bolt. The cast impact stays.
- **Cue change:** `conductedArc` sends the hop as `DUCTILIS_LOOK_3` (count the levels spent, 1 to 5) in place of its
  bolts and link; `conductCue` sends the discharge as `DUCTILIS_LOOK_3` (count 10 plus the levels) in place of the
  discharge bolts, `NERVE_HIT` and `NERVE_PULSE`. `conductCue` also runs for the body the bolt struck (line 62, no hop
  before it), so that discharge draws with no hop.
- **Replaces:** `conductedArc` and `discharge`. Class `looks/ductilis/LivingCrossbowLook`.
- **Stills at:** a conducted hop at 1 and 4; the discharge at 2 and 8.

### 5.20 Deadly Gaze and the Stare (`deadly_gaze`, R cast charged; moveset heavy) (wave 2)

- **Kind:** Humilis charged R cast, Tenebris secondary; the Stare (`DeadlyGazeSculpting`), a heavy family of one. Entity
  casts: Vesper (`VesperManipulationCoverage:52`), the Wills (`EntityCasts.deadlyGaze`, lines 164 to 175: a red glow burst only), the Drudges
  (`DrudgeActions:68` to `:77`, which already send the grip).
- **Moments:** R charge 40 ticks (`DeadlyGazeManip:24`). Release: a ray of `12 + 20 * charge` blocks; the hit body is
  pushed up and gripped (`GAZE_GRIP` 14 ticks, `DeadlyGazeManip.grip`, lines 55 to 58); at full charge a slam 12 ticks
  later (`GAZE_SLAM` 16 ticks, `ManipulationReactiveEvents:402`). The Stare: `GAZE_CHARGE` every 5 ticks (life 7,
  `DeadlyGazeSculpting:116` to `:117`); from half charge (20 ticks) the first body on the line is stared down and gripped
  (line 137), stalled 60 ticks (20 on a player), pulses every 10 ticks. Geometry phases: grip seize 0 to 3, hold 3 to 12,
  release 12 to 14; slam 16 (`DeadlyGazeGeometry`, line 30). Cooldown 20.
- **Today:** a nerve eye along the aim fed by ink-sheathed optic nerves; tendrils over the head; an ink pool slam. Half
  the look is Umbra ink, and the Stare's line is a hairline (0.02) in third person.
- **Must become:** an optic nerve, Ductilis throughout. The charge: a retina opens along the aim, an `ARBOR` disc (0.5
  growing to 0.9) of radiating fibres round a `SOMA` pupil, fed from the caster's eyes by an `AXON` cord (0.12, dropped in
  first person). The Stare and the cast's line: an `AXON` (0.18) in a `SHEATH` (0.28) from the caster's eyes to the
  stared body's eyes, a bead running along it every 5 ticks. The grip: `AXON` tendrils (0.12) close over the head into a
  `SOMA` knot above it. The slam: the grip's tendrils yank the body down; on impact they splay flat over the floor round
  it as an `ARBOR` (1.4) pressed from the body's outline outward, and the knot bursts. No spike or bolt from above (that
  reads as weather), and no roots draining down the legs (the crossbow's earthing, 5.19). Tenebris accent only as
  section 4 says.
- **Cue change:** `EntityCasts.deadlyGaze` sends the grip (`DeadlyGazeManip.grip`) in place of the red glow burst.
- **Replaces:** `DeadlyGazeGeometry` (moved to `looks/ductilis/DeadlyGazeLook`); the Umbra draws shrink to the accent.
- **Stills at:** charge at 50 and 100 percent; the Stare's line held; grip 2 and 10; slam 2 and 10.

### 5.21 Sovereign Instinct (`sovereign_instinct`, passive) (wave 2)

- **Kind:** Magister passive, Animus secondary.
- **Moments (`ManipulationReactiveEvents`):** while active and off cooldown, the caster carries the `COMMAND` cue
  (radius 1.8, 25 ticks, count 3) re-sent every 20 ticks (line 371). It triggers when four or more mobs within 10
  target the caster, once in 600 ticks (`sovereignInstinct`, lines 460 to 480): each turned mob takes a `SOVEREIGN_LASH`
  burst from the caster's chest to its head for 14 ticks (line 472) and is redirected for 100 ticks onto the next
  (`HematicCommandManager.redirect`; its `COMMAND` cue attached to the mob with `to` the sovereign's eyes, count the
  mode plus 1, which for `REDIRECTED` is 3, the same count as the ready state, re-sent each at most 10 ticks,
  `HematicCommandManager:479`, retired at `:503`). A boss only takes Pressure. The look tells the two apart by `to`:
  the ready state's is the caster's own position, the redirect's the sovereign's eyes.
- **Today:** a red crown spiral and an Animus whip of sinew, wholly on the Animus material; at the caster a few dark
  shards. Nothing reads as nerve.
- **Must become:** the ready state is subtle, an overlay: two small `SOMA`s (0.12) at the caster's temples pulsing
  slowly, hidden in first person. The trigger: from the caster's head a thick `AXON` lash (0.2) in a `SHEATH` (0.3)
  cracks out to each turned mob's head (strike 0 to 4, slack and fray 4 to 14), landing in an `ARBOR` (0.5) over the
  brow. A redirected mob wears a nerve rein: an `AXON` (0.1) from its brow back toward the sovereign, its far end fading
  after 1.5 blocks, with a `SOMA` at the brow, for the redirect's life. No crown spiral; no skull net (that is the
  Command's).
- **Replaces:** `AnimusMortemGeometry` cases `COMMAND` (line 83) and `SOVEREIGN_LASH` (line 230), which move here.
  `ManipulationMaterials` maps `COMMAND` and `SOVEREIGN_LASH` to Ductilis (lines 48, 52). Class
  `looks/ductilis/SovereignInstinctLook`.
- **Stills at:** ready; the trigger at 2 and 8 with four mobs; a redirected mob at 30.

### 5.22 Entity casts and Loom echoes of the Ductilis memories (wave 2)

The new looks reach every caster through the same cues. What changes outside the player's casts:
- **Vesper** (`common/entity/boss/endgame/VesperManipulationCoverage`): the castables (lines 52, 70 to 72, 75) use the
  entity casts below. His variants are drawn by `VesperManipulationCaster.variant` by kind, so each new look must draw
  from the payload that kind sends:
  - `hematic_rebuke` (line 53, `PUSH`) sends `COMMAND`, which is now Sovereign Instinct's look. It moves to
    `NERVE_COMMAND`, the Rebuke's own look at the bar, but changing the table alone is not enough: the `PUSH` kind
    bursts from Vesper's feet to the target with no entity and radius 3, and `NerveCommandGeometry` reads `from` as the
    commanded body, `radius` as its height and the entity id as its seed, so it would draw the net on Vesper. For that
    form only (the Updraft's `PUSH` variant is untouched) the `PUSH` case sends `NERVE_COMMAND` as
    `HematicCommandManager.visual` does: attached to the target, `to` Vesper's
    eyes, radius the target's height, count `NerveCommandRules.REBUKE`, 18 ticks.
  - `synaptic_storm` (line 129, `AREA`) sends `DUCTILIS_LOOK_2`; the `AREA` burst has `from` equal to `to`, drawn as the
    storm knot (5.7).
  - `sovereign_instinct` (line 126, `LINE`) keeps `SOVEREIGN_LASH`, a burst from his eyes to the target, drawn as the
    trigger's lash with no redirect rein.
  - `living_circuit` (line 128, `STRIKE`) keeps `CIRCUIT`, drawn as the armed hit's landing (5.18).
  - `thread_ripper` (line 148, `UNRAVEL`) keeps `THREAD`, count 1, with the puppet's height as radius (5.3).
  - `sanguine_ward` keeps `WARD` (out of scope).
- **The Wills** (`WillCombatRules:22`: deadly_gaze, hemolymphal_pulse, activation_potential) and other entity casts:
  `EntityCasts` as listed in 5.1, 5.6, 5.11, 5.12 and 5.20.
- **The Drudges** (`DrudgeActions`): the Jolt (5.1), the Mark (5.11, now with `MARK`), Activation Potential (5.6, a cue
  where none was) and the Pulse (5.12, a cue where none was).
- **The Loom echoes** (`client/render/tile/harbinger/crafting/echo/DuctilisEchoCasts`, registrations at lines 20 to 35)
  replay each memory with `EchoFx.bolt` HutosLib bolts and the old forms. Each echo replays the new cue of its memory
  (`EchoFx.cue` / `burst` with the reserved forms and counts above) and drops its `EchoFx.bolt` calls; `conjure_crossbow`
  keeps its conjure echo; `saltatory_conduction` keeps `SALTATORY_STEP`. The echoes of looks out of scope keep theirs:
  `sanguine_ward` (the R cast), `hematic_rebuke` and `hematic_impressment` (`NERVE_COMMAND`, at the bar). The echoes'
  shared `nervousImpact` (`NERVE_HIT`) stays only where the memory's own look still lands with it.
- **Stills at:** one Will Jolt and one Drudge Pulse; one Loom echo of Synaptic Storm.

### Stills (filled by the builder)

For each look above, the builder records here the final stills (one line each: file and what it shows) and what still
reads weak. Those lines go to the Ductilis play row in `docs/OPEN_QUESTIONS.md`. Task F1 captures from a second client
the looks other clients rebuild from cues: the arc tap, the Current, the sheath, the signal run, the Command's strings,
the Stare, the Storm and the charge arc.

## 6. Shared files this school edits

The authors write only under `client/render/world/looks/ductilis/`, the shader branches, the Ductilis cue helpers and
senders under `common/manipulation/ductilis/`, and the school's tests and scenes. These one-call edits outside that
folder are made by the builder under the build lock, each limited to which form or helper a sender uses:
- `common/manipulation/ManipulationReactiveEvents`: lines 171, 213, 215 and 221 (the sheath's cues, chosen by whether
  the sheath is held) and lines 82 to 85 and 359 to 362 (Living Circuit's cues; `armLivingCircuit` gains the caster);
  lines 371 and 472 keep their forms;
- `common/manipulation/SchoolHitHelper` (line 123), `EntityCasts` (including the Pulse's lines 182 and 185),
  `DrudgeActions`;
- `common/item/harbinger/tool/living/LivingCrossbowChain` (lines 83, 86, 137 to 145);
- `common/entity/boss/endgame/VesperManipulationCoverage` (lines 53, 129) and `VesperManipulationCaster` (the `PUSH`
  case for `NERVE_COMMAND` only, and the `UNRAVEL` case's radius);
- `client/render/world/SchoolStateVisuals` (line 84, passing the levels), `FerricDuctilisEffects` (the face loop, lines
  67 to 95), `ManipulationMaterials` (lines 48, 52), `ManipulationVisualRenderer.bodyAnchored` (gains
  `LIGHTNING_CHARGE`), `client/screen/overlay/AxonalTravelView` (line 63),
  `client/render/tile/harbinger/crafting/echo/DuctilisEchoCasts`;
- `AnimusMortemGeometry` loses its `COMMAND` and `SOVEREIGN_LASH` cases, and `FerricDuctilisGeometry` its Ductilis
  cases (`MARK`, `PARALYSIS`, `CIRCUIT`, `LIGHTNING_CHARGE`, `THREAD`, `THREAD_CHARGE`, `NERVE_PULSE`), each deleted
  drawing stored in `removed_assets/2026-12-07-manipulation-looks/` with a manifest line. `NERVE_PULSE`'s ring moves
  unchanged into `HemolymphalPulseLook` for count 1 (the Naeglerophaeon's burst, 5.12) rather than being deleted.
  `NERVE_HIT` and the Ferric cases stay.
- Inside `common/manipulation/ductilis/` (the authors' own): `ConductionManager` (lines 182, 213, 216 and
  `energizeAimed`'s new parameter), `LivingCircuitManip:60` and `:61`, `HemolymphalPulseManip:55` and `:59`, and the
  senders named in section 5.

## 7. Corrections to the appendix

**Dropped (not rebuilt):**
- *sanguine_ward, the R cast:* out of scope as an RV-23 basic (the spec's "Calls made after the builder check"), not
  because it is at the bar. Its lattice (`SanguineWardGeometry`), its six HutosLib bolts and its `NERVE_HIT` stay; only
  the sheath gets its own look (5.13).
- *woken_impulse (ground blood):* the waking is the bar and out of scope; its thin crossing line is play row GB-14.
- *cast outpouring and impact:* out of scope (RV-23, D-20), including the crossbow finisher's `CAST_IMPACT`.
- *conjure_crossbow, the conjure:* an RV-23 conjure. Only the chain finisher is rebuilt (5.19).

**Changed:**
- *synaptic_jolt (the Current):* the check is right that the trunk sits at the lesson's floor and reads; the look is
  narrowed to its links, sheath and beads (5.10).
- *sanguine_marionette:* the appendix's D is stale; the strings are a 2026-11-28 class with the right structure, thinned.
  The legacy branch is not deleted: it still draws Vesper's borrowed Crossbar threads, and the menagerie leash until
  the plain brief moves it to its own forms; neither is a Ductilis memory (5.15).
- *Disrupted / Paralysis status:* split in two (5.16, 5.17). Disrupted is `SchoolStateMarks.disrupted`, not the `MARK`
  case, as the check says.
- *Ductilis entity casts:* one section with the Drudges and Vesper's variants (5.22); Vesper's Rebuke moves to its own
  `NERVE_COMMAND`, not to a new look.
- *sovereign_instinct:* also covers its ready crown on the caster and the redirect crown on mobs, which use `COMMAND`.

**Added (missed by the appendix):**
- *The charge arc* (`SchoolHitHelper.arc`, line 123): the school's payoff on every Ductilis hit on a charged body, the
  Mark's own arc and the crossbow's plain hop; HutosLib hairlines today (5.8).
- *The live conductor run* (`FerricDuctilisEffects` faces and `ConductionManager`'s 10-tick shocks): part of the held
  conductor's look the appendix did not name (5.9).
- *The family charge* (`LIGHTNING_CHARGE`) as its own look, since three casts share it and it is a detached ball today
  (5.5).
- *Ductilis Loom echoes* (`DuctilisEchoCasts`): no appendix row; they replay the old forms and HutosLib bolts (5.22).
- *Living Circuit's armed hit* draws Conductive Mark's `MARK` today; it gets its own moment (5.18).
- *Thread Ripper's UNRAVEL* discards the body at tick 0, so the cue now carries the outcome and the body's height (5.3).
- *`NERVE_HIT`* serves six Ductilis moments today as a shared burst; it stays as drawn for the waking and the ward, and
  every in-scope look draws its own contact instead.
- *Ferric relays on a live run* (`ConductionManager:182` and `:213`): an owned construct struck by an aimed Jolt and its
  10-tick pulse into the bodies touching it are Ductilis moments drawn with HutosLib bolts today; they join the live
  run's look (5.9).

**Checked against the code on 2026-12-07 (second reader):**
- *Activation Potential:* each bolt lives 7 ticks, not 6 (`DuctilisLightningEffects:52`).
- *The charge arc* is sent as one charge travelling body to body (`SchoolHitHelper:122` to `:124`), not as a star
  from the charged body; the look follows the path it is sent.
- *The Pulse's tag* lived 18 ticks while the front takes up to 28 to arrive; its life now covers the front (5.12).
- *Disrupted:* the client sees the levels but not the caster's cap (3, or 5 with a full Edacious set); the crown shows
  three places and adds the rest only as they light, and closes no band round the head (5.16).
- *Living Circuit* and *Sovereign Instinct:* the circuit's loop and armed cuffs must share one attached cue, and the
  redirect and ready state share a count of 3; both are now spelled out (5.18, 5.21).
- *Vesper's variants* are drawn from the payload their kind sends; the Rebuke's move to `NERVE_COMMAND` needs the
  `PUSH` case to send it attached to the target, and the Storm, Circuit and Thread variants are drawn from their bursts
  as they come (5.22).
- *The Living Crossbow:* the hop and the discharge share `DUCTILIS_LOOK_3`, so their counts now differ (5.19); a third
  `conductCue` call, for the bolt's own body, was missing.
- *The Current:* `linkShare` is pinned by `SynapticWebRulesTest`, so the wider links are set in the look (5.10).

## 8. Out of scope, for this school

- **The ground-blood waking** (`LiveNetGeometry`, `NerveArcGeometry`, `WokenImpulseGeometry`, `DuctilisWaking`,
  `DuctilisWakingSession`): the bar, not touched. They land through `DuctilisLightningEffects.conductorDischarge` and
  `conductiveArc` (`DuctilisWaking:86`, `:140`, `:141`; `DuctilisWakingSession:148`, `:149`) and `NERVE_HIT`; those
  helpers keep their HutosLib bolts for these callers.
- **The cast impact and the outpouring:** `CastImpactGeometry` (its Ductilis bolts and the crossbow's AREA impact),
  `OutpouringAccents.lightning`, `OutpouringSim`, `DuctilisTracks`.
- **The RV-23 basics:** the Sanguine Ward R cast (lattice, bolts, `WARD`), Blood Rush, Sanguine Mending (which draws on
  this shader), the conjures (`WEAPON_CONJURE`, the crossbow's included) and the avatar's manifest.
- **At the bar:** Hematic Rebuke and Hematic Impressment (`NerveCommandGeometry`); their calls to `synapticJolt` and
  `conductiveMark` in `HematicCommandManager:283` and `:284` keep the old helpers.
- **Saint and boss fights:** Seraphae's nerve looks on this shader; Vesper's boss moves (the lightning circle's
  `synapticJolt`, `VesperPhaseTwoCombat:1143`; the borrowed Crossbar threads, `VesperBorrowedAttacks`); the
  Naeglerophaeon's release burst (`NaeglerophaeonEffects:84`, which calls `hemolymphalPulse`: give the Pulse a new
  helper and leave that method, its bolts and its `NERVE_PULSE` count 1, to this caller; the Pulse's look keeps the
  old ring for count 1, so the boss draws as today).
- **Items and weapon looks:** the Living Crossbow's model and art.
- **Casting animations and poses** (`DuctilisMovesetPlayerPose`) and **sounds**.
- **Mechanics:** no number, timing, input, cooldown, price, damage, reach or target changes. The only common-side edits
  are which form or helper a sender uses, the counts, radii, `to` points and cue lives named in sections 5 and 6, a
  helper's extra parameter that carries only what its cue needs (the caster, the look to draw), and cues added where an
  entity cast drew nothing.
- **HutosLib is frozen.** Its bolts leave the Ductilis looks by being replaced in Hemomancy; `LightningTesterSpawner` and
  `DuctilisLightningEffects`' old helpers stay for the callers listed above.
- **Entity casts share the new looks** (Vesper, the Wills, the Drudges, the Loom echoes): build each look so a cue with
  no keyed player still draws, rooted on the cue's points.
