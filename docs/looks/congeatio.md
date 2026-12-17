# Congeatio look brief

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-congeatio.md`, `check-congeatio.md`) and the code. Every builder
of a Congeatio look follows this page, and the Congeatio reviewer judges by it. Where it and the appendix disagree, this
page wins (section 6 lists why). Line numbers are those of the working tree on 2026-12-07; a builder re-reads the line
before relying on it.

Congeatio is in the **pilot** (Cryogenic Pulse, Absolute Stillness, Glacial Rampart with the Frozen Cruor blocks) and in
**wave 2** for everything else.

## 1. Identity and must-not

**Identity: frozen blood.** (owner, corrected 2026-12-07 after seeing the first pilot stills: "congeatio is looking
too much like basic 'snow/ice'; while I like the cracking and overall changes it's lost a lot of its 'frozen blood'
aesthetic".) Congeatio is the caster's own blood caught as it froze. The blood is the body of every look: deep crimson
and oxblood, seen through and set inside a glaze of clear ice, with frost on its surface and white cracks running through
it. Keep what the owner liked: the cracking, the creeping frost, the glaze, the way a look sets, locks, holds still and
then cracks, sublimes or melts. The lore says the same: "Congeatio arrests it as dark cruor under pale frost; structures
raised by cold memories are Frozen Cruor, temporary blood-ice rather than ordinary winter ice"
(`docs/LORE_REFERENCE.md` §4). Nothing in it flows or burns.

**Read at a glance as:** red frozen solid. At 16 blocks a Congeatio look is a crimson-to-oxblood mass with a cold glassy
skin and white crack lines, not a white or pale-blue mass with a little red in it.

**It must not read as:**
- plain snow, white ice, packed ice or a pale-blue ice block with no blood in it (owner, 2026-12-07);
- dark clot lumps: opaque, matte, shapeless red-black blobs with no glaze, no frost and no cracks;
- raspberry or candy red: a bright pink-red that reads as jelly or sweets rather than frozen blood.

The writer adds, from the survey and the other schools:
- not dithered grain: no look in scope draws on the cruor shader's shape 0 at an alpha under 1;
- not Lux: Congeatio's frost white is cool and matte, matter with edges; it has no glow halo, no beam and no bloom;
- not Velorum's Saint ice: his blades are leaning dark oxblood blades with frost on the tips. The school's frozen blood is
  crimson under a clear glaze, cracked white, in the school's own shapes. Never draw a school look as leaning dark blades;
- not Flammeus's sanguine glass: glass is thin, amber-red and sharp; frozen blood is thick, crimson inside, glazed,
  frosted at its edges and cracked white;
- not Ferric plate: no thin floating plates; crust lies on a surface or a body, never in the air beside it;
- not a sky-blue glow: the flail's `ICE_BLUE` (95, 205, 255) is the one off-palette blue in the school and goes;
- not a ring: no circle drawn as a boundary or a shockwave. An edge of frost is ragged and lies on the ground.

Looks to read unlike, by name: the woken glaze, frost climb and frost front (`GlazeGeometry`, `FrostClimbGeometry`,
`FrostFrontGeometry`), Crystalline Bloom, the ice hand, Velorum's Endless Hour blades (`EndlessHourGeometry` on
`VelorumIceGeometry`), Ferric's Hematic plate, Flammeus's vitric shards (`ThermalGeometry.shard` on GLASS) and the Lux
moveset. Two Congeatio looks must also not read alike: the Pulse is shrapnel thrown from a body, the frost front is a
crest running on the ground, the Stillness is ice hanging motionless in the air.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=congeatio` or `=<id>`) stages every Congeatio shot the same way.

- **Light.** Day at `/time set 6000` and night at `/time set 18000`, clear weather, no rain (rain makes bodies wet and
  changes Glacial Grasp and the javelin's Rime). Wet shots stand their bodies in water instead.
- **Floor.** Congeatio is a pale school, so it is shot on a **dark floor**: a 24 by 24 pad of `polished_deepslate`. Each
  look also takes one extra still at 16 blocks by day on a `calcite` pad, the check that nothing reads as dark lumps on a
  pale floor.
- **Water.** Looks that freeze water (Glacial Grasp's R cast and its freeze, the rime string's freeze, the rime bridge,
  the course over a pond) get a 5 by 7 pool of still water sources, one block deep, set into the pad with air above,
  6 blocks in front of the caster.
- **A gap.** The rime bridge and the course's paving get a 3-wide, 8-long trench 3 deep, starting 2 blocks in front of
  the caster.
- **Bodies.** Three husks with no AI, `Silent`, in an arc 5 blocks in front of the caster, 2 blocks apart, each turned to
  face the caster. Rime is laid by command where a shot needs it (the Bloom shots: one husk at 1, one at 2, one at 3
  levels; the Set shots: three levels). The wet shot stands one husk in the pool. The Stillness shot adds an arrow
  fired across the field from 10 blocks to its side 2 ticks after the cast (a skeleton with no AI does not shoot, so
  the scene spawns the arrow on the integrated server with a husk as its owner: a client-only arrow is never slowed by
  the server and would show a frosting the mechanic does not back).
- **Caster.** The `LooksReview` player, Staff in hand, the memory learned and equipped, Cradle Temper set to Congeatio
  for moveset shots.
- **Cameras.** Third person: from behind the caster's right shoulder, 30 degrees off the line to the middle husk, at
  eye height plus 2, at **8 and 16 blocks** from the look's centre (the caster for the Pulse and Stillness, the struck
  body or the wall for the rest). First person: from the caster's eye, looking at the middle husk or the aim point.
- **Moments.** Each look lists its moments in section 5; each moment is a still in both views, day and night, at 8 and
  16 blocks, named `<id>-<moment>-<1p|3p>-<day|night>-<8|16>.png` under
  `build/looks-review-client/screenshots/congeatio/`.
- **Another player's view.** Once the school is built, the strand and moveset looks (the ice hand, the drawn javelin,
  the rime string, the course, the rampart guard) are taken once from a second client with
  `tools/review/review-onlooker.ps1` (Task F1).

## 3. Materials

### Today

| Thing | What it is |
| --- | --- |
| Material `CRUOR` | `LuxUmbraBatch.Material.CRUOR` to `ThermalRenderTypes.CRUOR` ("thermal_cruor", translucent) and `ThermalRenderTypes.CORE` ("thermal_cruor_core", solid: opaque, writes depth). Shader `ShaderInit.MANIPULATION_CRUOR`, files `assets/hemomancy/shaders/core/world/manipulation_cruor.{json,vsh,fsh}`; noise from `include/noise/value_hash`, `material_noise`, `material_fbm`. |
| Material `RIME` | `ThermalRenderTypes.RIME` ("velorum_rime"), `manipulation_rime.fsh`: the cruor shader word for word with Velorum's navy and ice-blue palette. It is the Saint's. |
| Body skin | `ThermalRenderTypes.SKIN`, `manipulation_skin.fsh`, drawn by `client/render/layer/ThermalSkinLayer` under `FROZEN_VEINS`, `RIMEBOUND`, `BONE` (and Flammeus's `CAUTERIZE`). |
| Textured fallback | `ManipulationMaterials.CONGEATIO` (`textures/effect/manipulation/congeatio.png`); no Congeatio form reaches it. |
| Block | `frozen_cruor`: `IceBlock` (`BlockInit` line 253), `cube_all`, translucent, `textures/block/frozen_cruor.png` (16 by 16, raspberry red). Only the `CRUOR_SURFACE` cards make it read as frozen blood. |

Shapes the cruor and rime shaders read today (shape is `floor(U / 2)`, `manipulation_cruor.vsh`):

| Id | Today | Used by |
| --- | --- | --- |
| 0 | a lit solid **dithered** by `hash(gl_FragCoord) > alpha` (line 35): a fading clot turns to grain | every `ThermalGeometry.clot` core, `RIBBON` on `CRUOR` |
| 1 | a soft powder card, mauve-pink to frost on `CRUOR` | `WISP`, `ThermalGeometry.powder` |
| 2 | a frost spread revealed by alpha, oxblood to frost on `CRUOR` | `POOL`, `cracks`, crust plates |
| 3 | a lit opaque solid, oxblood under frost | `SOLID`, `blockFaces` |
| 4 and up | a translucent frosted shell (alpha .18 to .78) | `FROST_STRAND` 4, `FOCUS` 4, `FROST_SURFACE` 5 (telegraphs), `RIPPLE` 6, and every other id up to 15 that any writer passes |

Writers to `CRUOR`, `CORE` and `RIME` today: `ThermalGeometry`, `CruorJavelinGeometry`, `CrystallineBloomGeometry`,
`RimeFlurryGeometry`, `GlacialCourseGeometry`, `GlazeGeometry`, `FrostClimbGeometry`, `FrostFrontGeometry`,
`StrandRenderer`, `SchoolStateVisuals`, `WeaponConjureGeometry`, `CastImpactGeometry`, `CanonGiftDraw`,
`HemorathReliquaryGeometry`, `ParoxysmSurgeGeometry`, `TelegraphCanvas`, `VelorumTelegraphPass`, `VelorumRimeGeometry`,
`ThermalParticles`. The accepted waking, Saint, boss and impact looks are among them, which is why the shader is
add-only.

Why the school reads dark today: its clots sit on shape 0 (grain), its crust plates on shape 2 tinted `0x7A1020` (red),
its shards and fingers on shape 3 or `RIBBON` (oxblood), and the RIME pale layers are navy (shape 3 on RIME is near
black, which is why the woken frost front's shards read dark). There is no clear-ice shape and no white frost shape.

### New shapes (add-only)

Added to `manipulation_cruor.fsh` only, as new branches for ids 16 to 23 placed before the shell fallthrough. No branch
for ids 0 to 15 changes by a character. `manipulation_rime.fsh` and `manipulation_skin.fsh` are not edited (RIME is
Velorum's). Before adding them the builder greps every writer listed above and confirms that no id of 16 or more reaches
`CRUOR` or `CORE` today. The shader code uses only the constructs the file already uses (`fissure`, `fbm`, `noise`,
`hash`, `smoothstep`, `dFdx`/`dFdy`, `mix`, `pow`), never a new GLSL feature, and a client launch proves it compiles.
None of the new shapes discards by hash, so none of them grains.

| Id | Name (constant in `looks/congeatio/CongeatioShapes`) | Pass | What it draws |
| --- | --- | --- | --- |
| 16 | `CLEAR_ICE` | `CRUOR` | Clear ice: a near-transparent body (alpha about .22) with a bright cool rim where the face turns from the eye (`pow(1 - facing, 3)`), faint white fissures inside, a slate shadow on the faces away from the light. Spars, shards, shackles, shafts, block panes. |
| 17 | `HOARFROST` | `CRUOR` | White feathered frost crust: fbm feathering, a ragged noisy edge (never a disc outline), hoarfrost white to slate in the grain. Crust on bodies and ground, frost on block edges and upper faces. |
| 18 | `GLAZE` | `CRUOR` | A glassy sheet: almost clear, with one soft specular streak that slides across it on `HemoTime` and the seed. Flat glaze: the course's road, a rampart's face, the Set sheath. |
| 19 | `CRUOR_HEART` | `CRUOR` | Arrested blood seen through ice: a soft-edged deep oxblood core fading to clear at the quad's edge, never dithered. Small, inside ice only. |
| 20 | `FROST_FERN` | `CRUOR` | Dendritic frost growing along U: white feathered branches (two `fissure` scales) shown from U 0 up to the vertex alpha, so alpha is the growth front. Frost creeping on a floor, a wall or a body. |
| 21 | `MELT` | `CRUOR` | A thaw film: a clear wet sheen with beads (a noise threshold) and drip streaks down V, its wetness by vertex alpha. Thaw, recall, a melting cell. |
| 22 | `PACKED_ICE` | `CORE` | An opaque lit solid in pale ice: shape 3's lighting with a hoarfrost-to-slate palette and slate cracks. The undithered replacement for a clot core wherever a pale look needs a solid that reads at 16 blocks. |
| 23 | `RIME_GLINT` | `CRUOR` | A small four-point catch-light: a thin cool-white star with a short soft falloff. A few per look, on corners and tips, so ice catches the eye at 16 blocks. Never a halo, never larger than 0.2 blocks. |

Note for night: these shaders take no lightmap, so pale shapes are as bright at night as by day. The builder checks the
night stills for a "glowing" read (the Lux must-not) and lowers `CLEAR_ICE` rim and `RIME_GLINT` strength rather than
adding a light uniform.

Rules for using them:
- A Congeatio look in scope draws on `CRUOR` and `CORE` with the shapes above, plus shapes 1 (powder) and 4 (frosted
  shell) where they serve. It may use `RIME` only for its `WISP` (1), the cold breath, as the waking does.
- Shape 0 is not used by any new look. Shape 2 on `CRUOR` is not tinted red.
- Render types stay the ones in `ThermalRenderTypes` (built once). No new render type is needed; if one is, it is a
  static constant there.
- Vertices go through `MaterialQuads` with `seedTile`. Time comes from `AnimationTime` and the shared clock; every look
  freezes under `/tick freeze`.

### Reserved forms

The groundwork appends `CONGEATIO_LOOK_1` to `CONGEATIO_LOOK_8` to `ManipulationVisuals.Form` (Task G1). Congeatio uses
them as follows; `looks/congeatio/CongeatioLooks` registers each, and nothing else edits the enum.

| Form | Name in this brief | Sent by (the only `common/` change: a cue swapped or added, never a mechanic number; a cue's own life, radius, `to` and count are visual and may be set) |
| --- | --- | --- |
| `CONGEATIO_LOOK_1` | THAW | `TemporaryIceManager.thaw` line 108 and the expiry at line 164 (in place of `CRUOR_BREAK`), `GlacialThawSculpting.thaw` line 91; the Loom echo's rampart melt (`ThermalEchoCasts` line 126, client code). Cue life 16 ticks. The expiry sends `to` the cell's centre, as today; the two held-thaw sends set `to` the thawing player's hand (`StrandCue.hand`), which is how W3's stream knows where the palm is (`TemporaryIceManager.thaw` has the player; the cue carries no caster otherwise). |
| `CONGEATIO_LOOK_2` | SQUEEZE | `GlacialGraspSculpting.accent` line 218 (in place of `CRUOR_BREAK`), keyed to the held body, count the grip ticks. |
| `CONGEATIO_LOOK_3` | RECALL | `CruorJavelinLight.recall` line 102, before `javelin.shatter`: from the javelin, to the caster's hand (`StrandCue.hand`), keyed to the caster, life 10 ticks. |
| `CONGEATIO_LOOK_4` | FULL_GRIP | `GlacialGraspSculpting.hold`, once, on the tick `grip.held` reaches `GlacialGraspGestures.fullGrip()`, keyed to the held body, life 12 ticks. |
| `CONGEATIO_LOOK_5` | RAMPART_RISE | `GlacialRampartSculpting.pulse` once per raised column (after line 117), `GlacialRampartManip` once per wall column and per bastion column, `EntityCasts.glacialRampart` once per column, `DrudgeActions.glacialRampart` once per column, the Loom echo's rampart once per column (client code). From the column's base, radius its cells, life 14 ticks. Vesper's `glacial_rampart` variant also attaches it to himself (section 6): keyed, radius 2, 60 ticks. |
| `CONGEATIO_LOOK_6` | BRIDGE_LAY | `GlacialCourseManip.getAction` once when `laid > 0`: from the first cell, to the last, radius 1.5, life 12 ticks. |
| `CONGEATIO_LOOK_7` | PIERCE | `CruorJavelinEntity.onHitEntity` line 187 (in place of `CRUOR_BREAK`; radius 0.5 and 10 ticks as today). |
| `CONGEATIO_LOOK_8` | SHACKLES | `RimeboundSentenceManip.getAction` beside the `RIMEBOUND` send at line 93 (keyed to the body, radius 0.7, the same `duration`); Vesper's `rimebound_sentence` variant's form (in place of `RIMEBOUND`, section 6); the Loom echo's `RIMEBOUND` burst (`ThermalEchoCasts` line 146, client code). Why: see W5. `RIMEBOUND` itself is still sent, for the skin layer and `ThermalVisualGameTests`. |

Two more cue changes that need no reserved form:
- `CruorJavelinEntity.shatter` (line 266) sends its `CRUOR_BREAK` with count 2 through the seven-argument `burst`, so the
  shatter look (W10, W17) can tell a javelin's shaft from a Rime-spent burst. Every other `CRUOR_BREAK` sender keeps
  count 1.
- `EntityCasts.applyColdControl` (line 546) stops sending `BONE`: the entity Glacial Grasp sends `FROZEN_VEINS` beside it
  (line 353), as the player's does, and `BONE` is now the Pulse's lodged daggers (W16).

## 4. Accent pair, and where blood shows

The Riposte rule's single pair (`0xFFD2C4`, `0x7A1020`) does not apply to Congeatio. Its colours (corrected 2026-12-07,
owner: frozen blood):

| Role | Hex | Name |
| --- | --- | --- |
| Body (the frozen blood itself) | `0x8E1524` | frozen crimson, deep and slightly cool, never pink |
| Depth (the heart, shadow faces, the far side of the mass) | `0x4A0B16` | oxblood |
| Highlight (cracks, frost, rims, the glaze's catch-light) | `0xE6F2F5` | hoarfrost, a cool matte white |

**Where blood shows: everywhere the look has a body.** Blood is the body of every Congeatio look, not a minority inside
ice. As a guide, at 16 blocks frozen crimson and oxblood are most of a look's visible area (about two thirds), and clear
glaze, frost and white cracks are its skin, edges and lines (about a third). Ice is drawn as a glaze over the blood, a
thin clear layer with a cool rim and a catch-light, never as an opaque white or pale-blue body. White is for cracks,
frost feathers, rims and tips. Glacial slate (`0x5A7A8C`) may shade the glaze's far faces only. A thaw leaves meltwater
stained red, not clear water.

The new shapes of section 3 keep their ids; their use changes: `CLEAR_ICE` (16) is the glaze over a blood body, not the
body; `CRUOR_HEART` (19) is the main body shape, at full presence; `HOARFROST` (17), `FROST_FERN` (20) and the cracks
carry the white. If a shape cannot show crimson through its glaze, add a new shape for it (add-only).

## 5. The looks

Every look is its own class under `client/render/world/looks/congeatio/`, named below, registered in `CongeatioLooks`,
drawing at full opacity until its cue retires, ending by cracking, subliming or melting (never popping), with each
repeated part on its own seeded flicker. Pure timing goes in a `<Name>Timeline` class in the same package with no
Minecraft types and a JVM test. Each gets a source-contract test of its hook. Peak at most about 1,500 quads.

Build order: the pilot looks in the order P1, P2, P3; then wave 2 in the order W1 to W17, so each builder learns from
the last.

### P1. Cryogenic Pulse (PILOT)

**Id and kind:** `cryogenic_pulse`, R cast; the Glacial Grasp family's quick release (L1); also the Living Flail's
impact. Forms `CRYOGENIC_PULSE` (the burst) and `BONE` (each struck body).

**Moments.**
- Release, tick 0: `CryogenicPulseManip.getAction` hurts every body the caster may harm within 5 blocks (`RADIUS`,
  line 43) at once, 3 freeze damage with one Rime level for 60 ticks (lines 44, 45), sends `BONE` on each struck body
  (radius half its width, 24 ticks, line 66) and one `CRYOGENIC_PULSE` burst at the caster's feet (radius 5, 28 ticks,
  line 76). The burst is unkeyed (entity id -1): the cue does not name the caster. `BONE` is tracked by
  `ThermalStatusVisuals` (lines 29, 42): it is retired early if the body's Rime effect ends first, and replayed to a
  late observer.
- As the quick release: `GlacialGraspSculpting.end` line 236 calls `gesture` when the heavy is let go inside the quick
  window, 6 ticks from the press (`MovesetTuning.DEFAULT`, line 26).
- As the flail's impact: `LivingFlailImpactEffects.emitImpact` line 129 sends the same burst at the head's landing,
  radius the impact radius, 20 plus 12 times the charge ticks.
- Entity casts: `EntityCasts.cryogenicPulse` line 341 (radius 5, 28 ticks; it sends no `BONE` on the bodies it hurts);
  the Loom echo `ThermalEchoCasts` line 113 (and `BONE` as unkeyed bursts on two struck points, line 114). The drudge's
  `DrudgeActions.cryogenicPulse` (line 325) only lays Rime and sends no cue; W16 adds one.
- The burst is visual only from tick 0 on: the server has already struck. No timing gates play.

**Today.** The shared `ThermalGeometry` case `STILLNESS, ICE, CRYOGENIC_PULSE` (lines 174 to 192): sixteen golden-angle
dark hex clots on the dithered shape, spread by `1 - exp(-age * .1)`, a crack web laid by `ThermalSurface` and seven
hairline `frostFingers` (widths .1 to .012). `BONE` (lines 203 to 215) is eight dithered clots round the body plus the
skin layer. In the still `moveset-19-congeatio-grasp-pulse-third-person-1.png`: big dark lumps round the caster and
dithered dark rings on the husks.

**Must become.** Cold bursting out of the caster's body as shrapnel of clear ice: in ticks 0 to 2 a hoarfrost flash
cracks at chest height over the cue point (anchored to the chest of a living body standing on the point when there is
one, the caster; else 1.1 blocks above it), and twenty to thirty thick `CLEAR_ICE` daggers (0.12 to 0.2 wide, 0.5 to
0.9 long, each with a `PACKED_ICE` spine and a `RIME_GLINT` tip) fly out flat at waist to chest height, reaching the
5-block radius by tick 7 on an ease-out, each on its own seeded speed, height and reach so their front never reads as
an expanding ring. Under them a `FROST_FERN` skin runs out over the ground to the same radius, ragged at its edge, and
stays as a glinting white crust through tick 14; from tick 14 to 28 the daggers drop, crack and sublime upward as
powder and the crust fades from its edge in. Each struck body (`BONE`) takes two or three daggers lodged in its torso
with a `HOARFROST` splash round each, grown by tick 4, held, then cracking away with the burst; the `BONE` cue carries
no caster position, so the daggers are spread round the torso, angled inward and a little downward, not aimed. An
unkeyed `BONE` (the Loom echo's) lodges them at a standing body's height above its point. At 16 blocks it reads as a
white starburst at body height over a ragged white patch of frost; the flail's impact is the same at its own radius,
from the head's landing point, with the flash low at the head.

**First person.** Draw no dagger closer than 1.2 blocks to the eye, and no chest flash; the ground frost and the far
daggers carry it.

**Replaces.** `ThermalGeometry` case `CRYOGENIC_PULSE` (from the shared case), `frostFingers`, and the `BONE` branch of
case `BONE, FROZEN_VEINS, FROST_CONJURE`; the pulse's use of `cracks`. Class `CryogenicPulseLook` (registered for
`CRYOGENIC_PULSE` and `BONE`), timeline `CryogenicPulseTimeline`.

### P2. Absolute Stillness (PILOT)

**Id and kind:** `absolute_stillness`, continuous R cast, Perfectus capstone. Form `STILLNESS`, keyed to the caster.

**Moments.**
- Start, tick 0: `ManipulationChannelManager.start` pulses at once; each pulse (`AbsoluteStillnessManip.getAction`,
  lines 41 to 50) lays one Rime level for 25 ticks and `FROZEN_VEINS` (25 ticks) on every hostile within 6 blocks,
  deals 1.5 freeze damage (`FREEZE_DAMAGE`, line 26) to any already at three levels (read before this pulse's level is
  laid), puts out fire on them and on the caster, and sends `STILLNESS` on the caster (radius 6, 25 ticks, line 50).
  "Within 6 blocks" is a box 6 blocks out from the caster's bounds (`ManipulationCombatHelper.hostileTargets`), not a
  sphere.
- Hold: a pulse every 20 ticks (`ManipulationChannelManager.PULSE_TICKS`, line 21), each refreshing the keyed cue, so
  the cue lives as long as the channel. Every tick, `tickContinuousAction` (lines 55 to 60) multiplies the velocity of
  each hostile projectile in the same 6-block box by 0.75 (compounding, so a projectile that stays in the field all
  but stops). "Hostile" is `ManipulationCombatHelper.hostileProjectile`: not the caster's own, and either ownerless or
  owned by a body the caster may harm.
- End: `ManipulationVisuals.endChannel` (the `absolute_stillness` case) sends `STILLNESS` with zero life, which
  retires the cue; a 160-tick cooldown follows (`ManipulationInit` line 1013). The `FROZEN_VEINS` it sends each pulse
  is retired by the server at once in play (see W14).
- Entity casts: Vesper's variant attaches `STILLNESS` to the player he freezes (radius 1.2, 40 ticks,
  `VesperManipulationCaster` line 113); the Loom echo draws it as an aura of radius 2 (`ThermalEchoCasts` line 34).

**Today.** `ThermalGeometry` case `STILLNESS` (lines 174 to 190): eleven clots on the dithered shape hanging round the
caster and joined by 0.03-wide `lattice` strands, plus `ManipulationBoundaryStyle` line 10, a flat `0xB6DBE8` rite
boundary ring drawn by `BloodCraftRingRenderer.drawBoundary` (renderer lines 1147 to 1154). In the still
`visceral-roster-stillness-26.png`: grainy black lumps and a pale ring.

**Must become.** The air itself stops. Within the cue's radius, forty to sixty small ice crystals (hexagonal
`CLEAR_ICE` plates and needles, 0.06 to 0.18 across) hang motionless between knee and head height, filling in over
ticks 0 to 8; they do not drift or bob, and each catches a `RIME_GLINT` in turn on its own seeded clock, so at 16
blocks the field reads as a still, glittering volume of cold. The floor under it frosts with `HOARFROST` and
`FROST_FERN` out to a ragged edge at the radius, never a drawn circle; on each 20-tick pulse a white crack (at least
0.08 wide, never a hairline) runs across that floor from the caster and fades. Each projectile inside the field (read
client-side from the level by the server's own rule, `hostileProjectile`, where the client can answer it; when it
cannot, leave the projectile bare rather than frost one the server does not slow) grows a `HOARFROST` crust and drags
a short frost wake, so the slowing is seen. When the cue retires, the crystals drop, shatter on the floor and sublime
over 12 ticks. It is a field, not a dome and not a ring: nothing outlines it. Vesper's variant (radius 1.2 on the
player) and the Loom echo (radius 2, unkeyed) draw the same field at their radius.

**First person.** Skip crystals within 1.5 blocks of the eye; the floor frost and the far crystals carry the field.

**Replaces.** `ThermalGeometry` case `STILLNESS` and `lattice`; the `STILLNESS` entry in `ManipulationBoundaryStyle`
(the ring goes) and in `ManipulationUndulation`. Class `AbsoluteStillnessLook`, timeline `AbsoluteStillnessTimeline`.

### P3. Glacial Rampart, and the Frozen Cruor blocks (PILOT)

**Id and kind:** `glacial_rampart`, R cast (an aimed wall, or a crouched bastion) and the school GUARD (held Projection
Sculpting); its entity cast. The Frozen Cruor block's look is built here because every Congeatio structure uses it
(grasp's ice, the Sentence's cage, the course's paving, the rime bridge, the rime string's frozen water, drudge and
entity walls). Forms `CRUOR_FORM`, `CRUOR_SURFACE`, THAW (`CONGEATIO_LOOK_1`) and RAMPART_RISE (`CONGEATIO_LOOK_5`),
and the block texture.

**Moments.**
- R cast, tick 0: `GlacialRampartManip.getAction` places up to nine cells at once, three wide and three high in front
  of the aimed face (lines 81 to 89; range 20 times the Sanguine Reach multiplier, line 32), or, sneaking, the bastion:
  the cells two to three steps out (Manhattan distance) round the caster, three high, the top course at distance 3
  gapped at random (lines 99 to 113). Every cell stands 240 ticks (`LIFETIME_TICKS`, line 36).
- Guard: `GlacialRampartSculpting` opens at once on the press (`opensAtOnce`, line 168) and pulses every 5 ticks
  (`CADENCE`, line 44), raising a column three high from the cell before the struck face, joined back across up to
  three cells (`JOIN`, line 48), so one pulse may raise several columns, each cell living a scaled 240 ticks (line
  104). A cell any living body stands in, the caster's included, is left open (lines 114, 150 to 154). A raised column
  chills every harmable body within 1.5 blocks with one Rime level for 120 ticks (lines 53, 54, 139 to 147). Held on
  its own ice it only extends the stretch (line 106). It joins no `DamageStages` guard band; it blocks with blocks.
- Each cell placed: `TemporaryIceManager.placeOwned` or `placeFor` (lines 58 and 78) sends `CRUOR_FORM` (12 ticks) and
  `CRUOR_SURFACE` (life the ticks left, line 174).
- Standing: the surface cue is resent every 40 ticks (`SURFACE_INTERVAL_TICKS`, line 33; line 160) with the ticks left;
  the client keeps it alive only while the cell is still `frozen_cruor` and works out the exposed faces itself
  (`ManipulationVisualRenderer` lines 104 to 111).
- End: on the tick the cell's time is up (line 159) it is set to water or air and, today, `CRUOR_BREAK` (8 ticks) is
  sent (line 164). From now on THAW, 16 ticks. The block is already gone on THAW's first tick, so the melt is drawn
  where the block was, not over it. Ice lifted by other means melts with no cue and is left so: Flammeus's Furnace
  Veins (`FurnaceVeinsManip` line 46, Flammeus's), and the owner and arena clears (`clearOwned`,
  `clearEncounterOwned`).
- Entity cast: `EntityCasts.glacialRampart` (lines 390 to 409), a 3 by 3 wall living 420 to 539 ticks; drudge
  `DrudgeActions.glacialRampart` (line 335), a 3 by 3 wall living 500. Vesper's variant attaches `ICE` to himself (see
  section 6). The Loom echo (`ThermalEchoCasts` lines 118 to 129) places no blocks: it draws five columns of two
  `CRUOR_FORM` cues and breaks them 40 ticks later.

**Today.** The block is a raspberry-red translucent cube; `CRUOR_FORM` (lines 216 to 228) is seven dithered clots
puffing in; `CRUOR_SURFACE` (`blockFaces`, lines 427 to 435) lays one shape-3 card on each exposed face, oxblood under
frost; the melt is the same seven-clot scatter as every break. In the still
`moveset-17-congeatio-guard-wall-third-person-1.png`: a plain red pillar. Nothing rises, nothing frosts.

**Must become.**
- **The block.** A new `frozen_cruor.png` at 16 pixels a block: frozen crimson blood, deep red to oxblood in its depth,
  under a glassy skin with fine white fracture lines, frost feathering at the outer pixels; it reads as blood frozen solid,
  never as pale ice or packed ice
  in the body and 0.85 at the frost. It reads as ice from across a field and as blood-ice up close. The old texture goes
  to `removed_assets/2026-12-07-manipulation-looks/` with a manifest line.
- **The surface (`CRUOR_SURFACE`).** On each exposed face a `CLEAR_ICE` pane a hair proud of the block with its rim
  light, `HOARFROST` along the face's upper edge and on top faces, and a `GLAZE` streak on side faces; a small
  `CRUOR_HEART` sits inside only on faces that see the sky. For the last 30 ticks of the cell's life the frost recedes,
  the pane turns to `MELT` and drips run down it. The time left is the ticks the last resend carried minus the ticks
  since it arrived: resends fall on game ticks divisible by 40, not on the cell's own clock, and a held freeze or
  rampart extends a cell (`TemporaryIceManager.extend`) without a resend until the next one, so the melt reads the
  newest cue and backs off if it grows.
- **The cell setting (`CRUOR_FORM`).** Over 6 ticks a `FROST_FERN` sheath climbs the cell's faces from its foot to its
  top while a short `HOARFROST` puff rolls off its base; no clots.
- **The rise (RAMPART_RISE).** Once per column, a crest of short `CLEAR_ICE` spikes breaks up along the column's top
  edge in ticks 0 to 4 (with an overshoot) and settles, a `RIME_GLINT` runs up the column's face, and a low breath of
  cold (`RIME` `WISP`) rolls out 1.5 blocks to each side, the chill's reach. A guard sweep reads as a wall growing
  column by column at the guard's 5-tick beat. Keyed to a body with no column under it (Vesper's variant, radius 2, 60
  ticks), the same crest breaks up out of the ground at the body's feet in two or three broken stretches (never a
  closed circle), settles into a frost crust on its legs, and cracks away as the cue ends.
- **The melt (THAW).** Over 16 ticks the cell's outline slumps: `MELT` sheets slide down its faces, a few clear drops
  fall and a thin `HOARFROST` dust lifts and sublimes. Never a scatter of clots.

**First person.** A wall at arm's length is fine as blocks; the RISE breath is skipped within 1.5 blocks of the eye.

**Replaces.** `ThermalGeometry` cases `CRUOR_FORM`, `CRUOR_SURFACE` and `blockFaces`, and the `CRUOR_BREAK` use for
melting; the block texture. Classes `CruorFormLook`, `CruorSurfaceLook`, `CruorThawLook`, `GlacialRampartLook` (for
RAMPART_RISE), timeline `GlacialRampartTimeline`.

### W1. Glacial Grasp, the R cast (WAVE 2)

**Id and kind:** `glacial_grasp`, R cast. Forms `ICE` and `FROST_ADVANCE` (and the cells' block looks from P3).

**Moments.**
- Tick 0: `GlacialGraspManip.getAction` clips the look 10 blocks out (line 39, times the Sanguine Reach multiplier)
  and acts on every hostile body whose eyes lie within 2 blocks of that line (`PATH_WIDTH`, line 40: a corridor 4
  wide): each wet body on it takes Rime (2 if in water or rain, else 1, line 82) and `FROZEN_VEINS` for 100 ticks (line
  83); each dry body takes 2 freeze damage and a Rime level (lines 75 to 80) and today no visual. Water sources with
  air above, in a disc of radius 2 round the aim one block up and down (lines 41, 87 to 92), and under the path from
  the caster's feet (lines 93 to 101), freeze for 60 to 99 ticks (line 130).
- Each frozen cell: `FROST_ADVANCE` from the cell to the caster, 36 ticks (lines 104 and 105); the look waits
  `min(16, distance * 1.4)` ticks before it shows (`ThermalGeometry` line 218) and grows over 8 (line 220).
- If anything froze or was hit: one `ICE` burst at the aim, radius 2, 24 ticks (line 106).
- Entity casts: `EntityCasts.glacialGrasp` (lines 348 to 387): one preferred target takes Rime for 120 ticks and
  `FROZEN_VEINS` (and today `BONE`, which section 3 removes); water round the target's block freezes, and `ICE` (radius
  2.2, at the target's block) is sent only if ice was placed. The Loom echo (`ThermalEchoCasts` lines 101 to 109);
  Vesper's castable copy. The drudge's `DrudgeActions.glacialGrasp` (line 232) only hurts with freeze damage and a
  Rime level and sends no cue, like the player's dry hit; it is left so.

**Today.** `ICE` is the same shared clot scatter as the Pulse (sixteen dithered clots, hairline `frostFingers`, a crack
web); `FROST_ADVANCE` is seven clots puffing in at each cell after its delay.

**Must become.** The ground clenches. At the aim, over ticks 0 to 3, `FROST_FERN` races across the radius-2 disc
(ragged at its edge, never a drawn circle) and five thick `CLEAR_ICE` claws (each 0.25 wide at the root with a
`PACKED_ICE` knuckle and a `CRUOR_HEART` palm bed at the centre) burst up at unevenly spaced points near its edge; in
ticks 3 to 6 they snap shut over the centre with an overshoot and a `RIME_GLINT`;
they hold to tick 12, then crack at the knuckles and sink into the frost, which fades by tick 24. It must read as a
snapping trap in the ground, not as the moveset's slow hand round one body. `FROST_ADVANCE` becomes a `FROST_FERN` line
that runs along the ground from the caster toward the cell, arriving after its delay, and then frosts the cell's top.

**Replaces.** `ThermalGeometry` case `ICE` (from the shared case) and the `FROST_ADVANCE` branch of case
`CRUOR_FORM, CRUOR_BREAK, FROST_ADVANCE`. Classes `GlacialGraspCastLook` (for `ICE`), `FrostAdvanceLook`.

### W2. Glacial Grasp, the freeze (WAVE 2)

**Id and kind:** `glacial_grasp` under held Projection on open water (`GlacialFreezeSculpting`, the narrow Sculpting
tried first). Forms `FROST_ADVANCE` and the cells' block looks.

**Moments.** A pulse every 10 ticks (`CADENCE`, line 37) freezes up to five open water sources (scaled by the
pulse's work; line 42) in the 3 by 3 round the aim at its level (`RADIUS` 1, lines 112 to 120), nearest first, each
standing 200 ticks after the stream last held it (line 44), with `FROST_ADVANCE` from the cell to the caster for 30
ticks (lines 105 and 106). Held on its own ice beside open water it extends the ice in that 3 by 3 (line 97) and walks
on.

**Today.** The generic seven-clot puff per cell, then a red block under its frost cards.

**Must become.** Nothing of its own beyond W1's `FrostAdvanceLook` and P3's block looks: the frost line runs to each new
cell and the cell sets as clear ice. The builder checks one still of a held sweep across the pool: a path of pale ice
must read, cell by cell.

**Replaces.** Covered by W1 and P3.

### W3. Glacial Grasp, the thaw (WAVE 2)

**Id and kind:** `glacial_grasp` under held Absorption on ice (`GlacialThawSculpting`). Form THAW (`CONGEATIO_LOOK_1`).

**Moments.** A pulse every 10 ticks (line 38) thaws up to three cells (scaled by the pulse's work; line 42) within one
block of the aimed ice in every direction (a 3 by 3 by 3, lines 96 to 104), nearest first: Frozen Cruor through
`TemporaryIceManager.thaw` (line 86, the cue at line 108), vanilla ice and frosted ice to water, or to air in an
ultrawarm dimension (lines 88 to 92, the cue at line 91).

**Today.** The same seven-clot break as every shatter: no melt, no drip.

**Must become.** P3's `CruorThawLook`, with one addition only for the held thaw: a `MELT` stream of meltwater and cold
(at least 0.06 wide, never a hairline) lifts from each thawing cell toward the caster's palm over the 16 ticks, so the
drawing-out is seen. The look knows the palm from the cue's `to`, which the held-thaw sends set to the caster's hand
(section 3); it draws the stream only when `to` lies more than 1.5 blocks from the cell, so the expiry melt (whose
`to` is the cell's centre) never grows one. Vanilla ice gets the same slump.

**Replaces.** The `CRUOR_BREAK` sends named in section 3. Uses `CruorThawLook`.

### W4. Glacial Grasp, the ice hand (WAVE 2)

**Id and kind:** `glacial_grasp`, moveset heavy (held Projection, `GlacialGraspSculpting`), with its squeeze and its
two gestures. Form `STRAND_ACCENT` with `Accent.GRASP`, keyed to the held body; SQUEEZE (`CONGEATIO_LOOK_2`);
FULL_GRIP (`CONGEATIO_LOOK_4`).

**Moments.**
- Press: the quick window is the first 6 ticks; a release inside it is the Pulse (P1), not the hand
  (`GlacialGraspGestures.release`, lines 53 to 57).
- Form: the hand closes over 20 ticks (`GlacialGraspRules.FORM_TICKS`, line 9; `formed`, line 38); on a Set body it is
  formed at once (`GlacialGraspGestures.startGrip`, line 40). The grip counter runs from the moment the hand takes its
  body, but the client has no grip counter: today's drawing closes by the cue's own age
  (`StrandRenderer` line 627), so on a Set body the drawn hand still closes over 20 ticks while the server's is formed.
  The look keeps that (it cannot know better from the cue) and shortens nothing.
- Hold: each pulse (every 10 ticks) outside the quick window resends the keyed cue for 18 ticks (`show`, lines 254 to
  257; `CUE_TICKS`, line 76), so the hand's cue first arrives on the first pulse after the window. Once formed
  (`holds`), each pulse also lays a Rime level for 120 ticks and `FROZEN_VEINS`, and slows (Slowness X for 16 ticks, a
  boss Slowness II, lines 196 to 200); once formed the body is held in place each tick, a boss excepted (lines 180 to
  187).
- Full grip: 60 ticks after forming (`FULL_GRIP_TICKS`, line 11), 80 from the start (`fullGrip`, line 45). From now on
  a release passes the Sentence (W5). FULL_GRIP marks the tick.
- Squeeze: the attack button, any time after forming (`accent`, lines 204 to 225): 4 to 14 damage by how long it held,
  two Rime levels, then the hand is spent for 20 ticks (`SPENT_TICKS`, line 25). SQUEEZE replaces `CRUOR_BREAK` at
  line 218 (life 18 ticks, radius the body's width but at least 0.8). The session ends on the same tick (line 223), so
  the hand's cue is retired (line 232) as SQUEEZE starts: the squeeze look draws the whole clench and burst itself.
- End: the cue is retired with zero life (line 232).

**Today.** `StrandRenderer.grasp` (lines 620 to 665): four fingers and a thumb in dark `CRUOR` `RIBBON` (shape 0,
dithered) under a `RIME` `WISP` sheath, with `RIME` cores and `FOCUS` knuckles on `RIME`, rising from a palm of
`POOL` and `RIPPLE` ground cards on `RIME`. A real silhouette, but dark, living in the
strand renderer, with no squeeze of its own and nothing marking full grip. Still
`moveset-11-heavy-ice-hand-third-person-1.png`.

**Must become.** Keep the hand's silhouette, timeline and widths (0.36 to 0.44), and change its matter: each finger in
three passes, a broad `CLEAR_ICE` body, a `PACKED_ICE` spine and a `HOARFROST` edge, with a `CRUOR_HEART` bed only in
the palm under the body; frost runs up the fingers as they close. On FULL_GRIP a `RIME_GLINT` runs from the palm up
every finger to the knuckles and the knuckles whiten, so the player sees the Sentence is ready. On SQUEEZE (whose cue
outlives the hand's, which retires the same tick) the look redraws the closed hand from the body, clenches it a
further 20 percent in 2 ticks and bursts it outward into thick `CLEAR_ICE` shards that fall and sublime over 16 ticks,
with a `HOARFROST` flash on the body; the dark scatter is gone. The palm's `RIPPLE` card (a ring shape) goes: the palm
is a `HOARFROST` and `FROST_FERN` patch, ragged at its edge. At 16 blocks: a pale hand gripping a body.

**Replaces.** `StrandRenderer.grasp` (the `GRASP` branch calls the new class), and the squeeze's `CRUOR_BREAK`.
Class `GlacialHandLook` (registered for the GRASP accent, SQUEEZE and FULL_GRIP), timeline `GlacialHandTimeline`.

### W5. Rimebound Sentence (WAVE 2)

**Id and kind:** `rimebound_sentence`, charged R cast, and the Glacial Grasp family's full-grip gesture (L4). Forms
`ICE_CHARGE` (the charge), `RIMEBOUND` (the shackles, keyed to the body) and the cage's block looks.

**Moments.**
- Charge: up to 70 ticks (`CHARGE_TICKS`, line 31). The client sends the charge every 4 ticks and the server answers
  with `ICE_CHARGE` from the eye toward the aim, radius the charge fraction, life 10
  (`ManipulationChargeVisualPacket` lines 56 to 60).
- Release, tick 0: the aimed body (range 20, line 51) takes 4 plus 8 by the charge (lines 33, 34, 90), Rime 1, or 3 at
  full charge (line 92); only if that hurt lands, `RIMEBOUND` on the body (radius 0.7) for 20 to 120 ticks by the
  charge (lines 89, 93) and, round a body less than a boss, five Frozen Cruor cells for the same time: north, south,
  east and west of its feet, and one cell two above its feet, over its head (lines 94 to 98). From now on SHACKLES
  (`CONGEATIO_LOOK_8`) is sent beside `RIMEBOUND` with the same radius and life.
- Gesture: let go at full grip with no squeeze (W4), the held body takes the Sentence at full charge with no charge cue:
  8 damage, three Rime levels, 120 ticks of shackles and cage (lines 36, 37, 59 to 69).
- **The `RIMEBOUND` cue is retired at once in play.** `ManipulationVisuals.attached` hands it to
  `ThermalStatusVisuals.track`, whose server tick (lines 35 to 55) retires `FROZEN_VEINS` and `RIMEBOUND` with a
  zero-life cue as soon as the body's vanilla `getTicksFrozen()` is 0. No Congeatio hit sets that counter (only powder
  snow and a few others do), so the shackles and their skin show for one tick and fade over the 8-tick retire
  (`ManipulationLifecycle` line 46). This is why the still shows only the cage. `ThermalStatusVisuals` is not changed
  (`ThermalVisualGameTests` pins its thaw rule, and Velorum's mark shares it); the shackles draw from SHACKLES, which
  nothing retires early, and `RIMEBOUND` keeps only its skin layer.
- End: SHACKLES' life runs out and the cage melts (THAW) on the same tick, both set from the same `duration`.
- Entity casts: Vesper's variant attaches `RIMEBOUND` to the player (radius 1.2, 40 ticks); the Loom echo
  (`ThermalEchoCasts` lines 142 to 149).

**Today.** `ICE_CHARGE` (`ThermalGeometry` lines 193 to 201) is seven dithered clots orbiting a point ahead of the eye.
`RIMEBOUND` (`shackles`, lines 270 to 295) is two rings of clot beads (0.035 to 0.06 wide) at 0.36 and 0.44 radius and
three bead chains: in play the red cage hides them (still `moveset-21-congeatio-grasp-sentence-third-person-1.png`).
No lock moment, no release.

**Must become.** The charge (`ICE_CHARGE` is keyed to the caster): on the real casting palm, never floating free ahead
of it, a shackle assembles out of the cold round the hand and wrist, its links of `CLEAR_ICE` closing one by one as
the charge fills, frost thickening on them, so a full charge shows a whole shackle in the hand. In first person it is
small, at the hand's edge. The lock, ticks 0 to 4 of SHACKLES: two thick ice bands (0.12 wide, `CLEAR_ICE` over a
`PACKED_ICE` core, a `CRUOR_HEART` in each link) snap shut at the ankles and the wrists with an overshoot, a
`RIME_GLINT` and a `HOARFROST` burst. The bands are cuffs fitted to the limbs (sized from the body's width), never a
hoop round the whole body as today's 0.36 and 0.44 rings are. Three chains of heavy links drop from the ankle band
into frost anchors on the floor. They hold, frost creeping on them, readable through the cage's now-clear ice. The
release, the last 10 ticks: the bands crack along their links and fall, the chains break link by link from the
anchors, and frost sublimes; this meets the cage's THAW on the same tick. On the gesture, the shackles start from the
hand's grip: they form where the fingers were. An unkeyed SHACKLES (the Loom echo's burst) cuffs a standing figure's
height at its point.

**Replaces.** `ThermalGeometry` case `ICE_CHARGE` and case `RIMEBOUND` (`shackles`). Class `RimeboundSentenceLook`
(registered for `ICE_CHARGE` and SHACKLES; `RIMEBOUND` keeps only `ThermalSkinLayer`'s skin), timeline
`RimeboundSentenceTimeline`.

### W6. Glacial Course, the slide (WAVE 2)

**Id and kind:** `glacial_course`, the school MOVE (`GlacialCourseMove`). Form `GLACIAL_COURSE`, keyed to the caster,
count 1 slide, 2 paving, 3 kick (`GlacialCourseMove` line 69), and the paved cells' block looks.

**Moments.** Press: `GLACIAL_COURSE` for 20 ticks (`VISUAL_TICKS`, line 67; cue at line 160). The look's own timeline
(`GlacialCourseTimeline`, line 12): bloom 0 to 3, glide 3 to 16 (`GlacialCourseRules.GLIDE_TICKS` 16, line 27); held up
to 100 ticks (line 29) with a paving pulse every 5 (line 37) laying ice that stands 60 ticks (line 41), over water and
up to 16 air cells (line 43), each paving pulse resending the cue with count 2 (line 382); the slide freezes the
water it crosses and gives each body it passes a Rime level for 120 ticks and a shove (lines 45 to 48); a kick off a
Set body (2 damage, a push, line 50) resends the cue with count 3 (line 367) and flares for 10 ticks; the end sends a
zero-life cue (line 132) and the look frays for 8.

**Today.** A good timeline and silhouette (`GlacialCourseGeometry`): track, heel spray, sinew, knot, kick flare, dent.
But the track's base is shape 3 tinted `CLOT` (red), the knot and paving ahead are `POOL` on `CRUOR` (oxblood), and the
paved blocks are raspberry red. Still `moveset-13-congeatio-course-paving-third-person-1.png`: red cells and a dark
strip.

**Must become.** The same timeline and layout, rematerialed to glaze: the track is a `GLAZE` sheet over a `CLEAR_ICE`
underside with a `HOARFROST` lip at both edges and its streak sliding with the caster; the knot and the ice ahead are
`FROST_FERN` growing to `CLEAR_ICE`; the heel spray is `HOARFROST` cards; the sinew strands (today 0.016 to 0.03
wide, hairlines) become a `FROST_FERN` creep up the shin from ankle to knee at least 0.06 wide, keeping the heartbeat
swell as the Animus secondary's small accent; the kick dent is a `HOARFROST` plate over `CLEAR_ICE` (today a `POOL`
card tinted `CLOT`). The paved cells take P3's block look. At 16 blocks it must read as a glassy white road under a
sliding figure.

**Replaces.** `GlacialCourseGeometry`'s material and tints (its timeline class is kept). Class `GlacialCourseLook`.

### W7. Glacial Course, the rime bridge (WAVE 2)

**Id and kind:** `glacial_course`, R cast (`GlacialCourseManip`). BRIDGE_LAY (`CONGEATIO_LOOK_6`) and the cells' block
looks.

**Moments.** Tick 0: up to thirty-six cells, three wide and up to twelve along the look's heading, in the floor's layer
one block below the feet (`GlacialCourseRules.bridge`, lines 245 to 262: `y` is the feet block's minus one), over air
and water sources only, all at once (`GlacialCourseRules` line 57; `GlacialCourseManip` lines 47 to 51), each standing
600 ticks. The cast is refused unless the first cell is air or water (lines 34 to 40): a bridge starts from an edge.

**Today.** Nothing but the blocks popping in, each with its clot puff.

**Must become.** In ticks 0 to 8 a white `FROST_FERN` run races from the caster's feet to the bridge's far end, a step
ahead of a `GLAZE` sheen that sweeps the bridge's top, with a crest of short ice needles at the running front that
sinks as it passes; the cells' own `CRUOR_FORM` sets are drawn staggered by their distance along the run (the BRIDGE_LAY
cue carries both ends, so `CruorFormLook` delays a cell inside a live bridge by its share of the run). Afterwards the
bridge is P3's block look.

**Replaces.** Nothing old (new cue). Class `RimeBridgeLook`.

### W8. Crystalline Bloom (WAVE 2)

**Id and kind:** `osseous_bloom` ("Crystalline Bloom"), R cast, the Rime spender. Form `CRYSTALLINE_BLOOM`, keyed to
each spent body, count the levels spent. Also the Living Flail finisher (`LivingFormFinishers` line 127).

**Moments.** Tick 0: every body the caster may harm within 6 blocks (`CrystallineBloomRules.RADIUS`) carrying Rime
takes a share of its current health by its levels (capped for bosses and large bodies) and has its Rime cleared;
`CRYSTALLINE_BLOOM` on each for 24 ticks, count the levels spent (`OsseousBloomManip` lines 37, 83, 84). With no rimed
body in reach the cast is refused before payment (lines 58 to 63). The look's timeline
(`CrystallineBloomTimeline` line 12): cracks 0 to 4, erupt 4 to 8, hold 8 to 12, fall 12 to 24; two spars a level, at
most ten.

**Today.** The school's strongest look, but its spar root and crack seams are shape 3 tinted `CLOT` (dark red), its
spars are 0.17 wide (thin at 16 blocks), and its knot is a dithered clot. Still
`moveset-23-congeatio-bloom-third-person-1.png`: pale spars, dark red cracks.

**Must become.** The same timeline and composition, thicker and paler: spars 0.26 wide at the root in layered passes
(`CLEAR_ICE` body, a short `CRUOR_HEART` root where it leaves the body, a `HOARFROST` core line at least 0.06 wide
at the root, never today's 0.008 taper, and a `RIME_GLINT` tip); the cracks white `HOARFROST` over a slate seam (today
the seam is 0.035 wide `CLOT`, so it widens with the recolour); the knot a `PACKED_ICE` chunk. The fall keeps its
downward fray. It must still read as spars of frozen blood erupting from a body, and must not read as Velorum's dark
blades. Unkeyed (Vesper's variant, section 6, and the Loom echo) the Bloom draws at its point with a standing body's
height and width (1.8 and 0.6, `ManipulationVisualRenderer` line 512); Vesper's point is the target's mid-height
(`VesperManipulationCaster` line 43), so an unkeyed Bloom uses the body whose box holds its point when there is one,
else drops its point to the ground below.

**Replaces.** `CrystallineBloomGeometry`'s materials and widths (timeline kept). Class `CrystallineBloomLook`.

### W9. Cruor Javelin, the R cast (WAVE 2)

**Id and kind:** `cruor_javelin`, R cast (`CruorJavelinManip`). Form `CRUOR_JAVELIN`, a burst from the hand to the
body.

**Moments.** Tick 0: the aimed body (range 16 times the Sanguine Reach multiplier, lines 26, 70 to 73) takes 4 damage
and two Rime levels (three if wet) and, on a hit, `FROZEN_VEINS` for 120 ticks (lines 57 to 60). The burst is sent
first (lines 54 to 56), from 0.4 ahead of and 0.4 below the eye to the body at 0.55 of its height, and lives 18 ticks;
the server has already struck when the look's flight starts, so the drawn impact at ticks 4 to 7 is visual only. Vesper's
`cruor_javelin` variant sends the same form eye to target (radius 1, 16 ticks). The look's timeline
(`CruorJavelinRules` lines 10 to 13): form 0 to 2, flight 2 to 4, impact 4 to 7, shatter 7 to 18.

**Today.** `CruorJavelinGeometry`: three frost strands 0.035 wide twisting round three clots 0.045 to 0.105 on the
dithered shape. A hairline at play distance; the roster still shows nothing.

**Must become.** A real spear of ice in flight, as thick as the drawn javelin (W10) at stage 1: a `CLEAR_ICE` shaft
0.2 wide at its thickest, a `CRUOR_HEART` thread down its core, a `HOARFROST` head and a `RIME_GLINT` point, forming at
the hand in 2 ticks, flying with a short frost wake, then lodging in the body with `FROST_FERN` racing out over it from
the wound and a `HOARFROST` burst (ticks 4 to 7), and cracking in two and subliming from tick 7. At 16 blocks: a white
streak and a white bloom on the body.

**Replaces.** `CruorJavelinGeometry` (its `CruorJavelinRules` timeline is kept). Class `CruorJavelinCastLook`.

### W10. Cruor Javelin, drawn and thrown (WAVE 2)

**Id and kind:** `cruor_javelin`, moveset heavy (held Projection, `CruorJavelinThrowSculpting`), the javelin in flight
and stuck (`CruorJavelinEntity`), its pierce and its shatter. Form `STRAND_ACCENT` with `Accent.JAVELIN` (keyed to the
caster while drawn, to the entity after), PIERCE (`CONGEATIO_LOOK_7`), `CRUOR_BREAK`.

**Moments.**
- Draw: a stage every 15 ticks, three stages, at least 5 ticks to throw (`CruorJavelinThrowRules` line 12); the cue is
  resent on each stage and each pulse for 18 ticks with the stage's length 1.4, 1.9 or 2.4 (lines 18, 44, 111 to 115).
  The look grows the shaft over 8 ticks (`StrandRenderer` line 558).
- Throw: release ends the cue (line 121) and spawns the javelin at 1.6, 2.2 or 2.8 blocks a tick (line 15), whose own
  keyed cue lives 400 ticks (`CruorJavelinEntity` line 67).
- Hit a body: 4, 7 or 10 damage and 1 to 3 Rime (one more if wet), then it breaks: `CRUOR_BREAK` radius 0.8, 18 ticks
  (`shatter`, lines 264 to 266), from the break point to 0.5 along its flight; from now on count 2 (section 3). Through
  a Set body (read before this hit's Rime) it goes on at 0.7 of its speed (line 185) and PIERCE (in place of
  `CRUOR_BREAK`, line 187) marks the body, 10 ticks, from the hit point to 0.5 along the flight.
- Stuck in a block: up to 200 ticks (`STUCK_TICKS`, line 22; line 260), then the same shatter. A recall (W12) shatters
  it the same way.

**Today.** `StrandRenderer.javelin` (lines 543 to 600): a RIME `WISP` sheath, two `CRUOR` `RIBBON` bodies (dithered,
dark) and a RIME core; dark and small against a body, like a held item (still
`strand-1-javelin-throw-third-person-50.png`). The shatter is the generic seven-clot scatter.

**Must become.** Keep the spear profile (thickest a third of the way up, 0.2 at its widest) and the eye-ward layering,
and make it ice: a `HOARFROST` sheath, a `CLEAR_ICE` body, a `PACKED_ICE` spine and a `CRUOR_HEART` core thread, with
frost climbing the shaft as each stage sets and a `RIME_GLINT` on the point at each stage. In flight a white frost wake;
stuck, frost spreads 0.5 blocks over the block face round it and the shaft glints every few seconds so it can be found
for the recall. PIERCE: the shaft passes through, leaving a spray of `CLEAR_ICE` splinters bursting out of the far
side of the body along the flight line (a spray, never a ring) and a `HOARFROST` crust on both faces. The shatter
(`CRUOR_BREAK` with count 2, the javelin's own) is the shaft cracking into four or five thick `CLEAR_ICE` lengths that
tumble along `to - from` and sublime. `CRUOR_BREAK` with count 1 is not the javelin's: it is the Rime-spent burst of
W17, drawn by the same class. The Ferric second Temper shows only as a short slate filings glint at the point on the
release tick, drawn in Congeatio's own shapes and palette (no look class names another school's material), nothing
more.

**Replaces.** `StrandRenderer.javelin` (the `JAVELIN` branch calls the new class); the `CRUOR_BREAK` branch of
`ThermalGeometry` and `ThermalFragments` for this cue. Classes `DrawnJavelinLook`, `JavelinPierceLook`,
`CruorShatterLook` (for `CRUOR_BREAK`, both counts; W17).

### W11. Cruor Javelin, the rime string (WAVE 2)

**Id and kind:** `cruor_javelin`, moveset light (the school LIGHT, `CruorJavelinLight`). The flurry in flight
(`CruorJavelinEntity` of kind `FLURRY`, drawn by `RimeFlurryGeometry.collect`) and `RIME_SPLASH`.

**Moments.** A beat may follow the last after 10 to 18 ticks (`RimeStringRules` lines 14 to 16); the third is a fan of
three at 25 degrees (line 25). A flurry flies 1.4 blocks a tick for up to 4 ticks (lines 18, 19) and bursts on a body,
a block or at the end; its splash (radius 1.75, or 1.0 for each of the fan's) lays a Rime level and 1 damage (lines 23,
27 to 30) and `FROZEN_VEINS` on each body struck (`RimeSplash` line 57), freezes up to nine water sources open to the
sky within a block of the burst for 60 ticks (line 32), and sends `RIME_SPLASH` for 14 ticks (`RimeSplash` lines 32 and
61). The look's timeline (`RimeFlurryTimeline` line 24): crack 0 to 2, settle 2 to 7, flake 7 to 14.

**Today.** Flight: five shards on the frosted shell with a dithered clot at each base. Burst: crust plates laid with
shape 2 tinted `0x7A1020` and a `CORE`-tinted centre, so in third person they read as red hairline crust (still
`moveset-3-congeatio-flurry-burst-third-person-1.png`). The timeline and the never-a-ring layout are good.

**Must become.** The same timeline and layout. The shards become `CLEAR_ICE` slivers with a `HOARFROST` slit and a
`RIME_GLINT` tip; the dark base clot goes. The burst's spray cards become `CLEAR_ICE` diamonds; the crust plates on the
ground and on bodies become `HOARFROST` over a `CLEAR_ICE` base, whitening into flakes as now. At 16 blocks a beat reads
as a white splash on the ground and a white crust on the bodies, and the fan as three of them.

**Replaces.** `RimeFlurryGeometry`'s materials and tints (its timeline class is kept). Class `RimeStringLook`.

### W12. Cruor Javelin, the recall (WAVE 2)

**Id and kind:** `cruor_javelin`, moveset light, first claim: a click on the caster's own stuck javelin within
Absorption's reach (`CruorJavelinLight`, lines 62 to 66 and 96 to 103). RECALL (`CONGEATIO_LOOK_3`).

**Moments.** Tick 0: half the blood drawn into the javelin returns to the caster (line 97) and the javelin shatters
(line 102). RECALL lives 10 ticks.

**Today.** Only the shatter. The refund is invisible.

**Must become.** As the shaft cracks, its cruor heart thaws out of it as a short `MELT` stream with a dark thread that
runs back through the air to the caster's palm in ticks 0 to 6 (an ease-in, the stream thinning as it arrives but
never below 0.05 wide) and
sinks into the hand with a small `HOARFROST` puff; the shaft's ice lengths fall and sublime as in W10. This is the one
Congeatio look where blood visibly moves, because the mechanic returns blood.

**Replaces.** Nothing old (new cue). Class `JavelinRecallLook`.

### W13. Rime and Set marks (WAVE 2)

**Id and kind:** school state, passive: Rime levels on a body (`SchoolStateMarks.rime`, through `SchoolStateVisuals`
line 83), and Set, three levels (`RimeSet.LEVELS`), which every Congeatio move reads.

**Moments.** A level is stamped when it is laid and grows in (`SchoolStateVisuals` lines 121 to 125); levels last 25 to
120 ticks by their source; Set is reached at three (`SchoolStateRules.BASE_CAP`), and a raised cap allows a fourth and
fifth (`RAISED_CAP` 5), so a Set body may carry up to five bands. Each band sits at `.13 + .18 × level` of the body's
height (`SchoolStateVisualRules.rimeHeight`, line 46: ankles, shins, hips, chest, shoulders), with two, four or five
facets by the body's width (line 50). The client reads the levels from the synced school-state icons.

**Today.** `ThermalGeometry.crust` chunks on the solid core (dithered shape 0) and the RIME shell, in a band per level:
dark dotted rings round the legs (visible in `moveset-19-congeatio-grasp-pulse-third-person-1.png`). Set has no look of
its own.

**Must become.** An overlay, so it stays subtle and partly clear, with no thick strands. Each level lays a band of small
`HOARFROST` crust facets with `CLEAR_ICE` edges on the body's skin, from the feet up, at today's band heights (above).
Set adds one thing that reads at 16 blocks: a thin `GLAZE` sheath closes over the legs up to the third band with a
single slow `RIME_GLINT` sliding up it; a fourth and fifth level add bands above it and do not grow the sheath. No dark
facets.

**Shared file.** `SchoolStateMarks` and `SchoolStateVisuals` serve all eight schools. The only edit outside Congeatio's
package is the one line in `SchoolStateVisuals` that sends the `RIME` case to the new class; the builder makes it under
the build lock.

**Replaces.** `SchoolStateMarks.rime`. Class `RimeMarkLook`.

### W14. The struck body's frost, `FROZEN_VEINS` (WAVE 2; added, see section 6)

**Id and kind:** the frost on a body struck by Glacial Grasp, the javelin, the rime string, the Stillness and the
hand. Form `FROZEN_VEINS`, keyed to the body, sent for 25 to 120 ticks by its source, but in play retired by the
server on the tick it is sent (W5: `ThermalStatusVisuals` retires it while the body's vanilla frozen ticks are 0,
which no Congeatio hit sets), so it shows only through the 8-tick retire fade. Velorum's mark also sends it
(`VelorumEffects` lines 202, 220), and the Loom echo's javelin sends it as an unkeyed burst (`ThermalEchoCasts` line
156, 40 ticks).

**Today.** The `BONE, FROZEN_VEINS, FROST_CONJURE` case draws no geometry for it, only four powder cards when particles
are on (`ThermalGeometry` lines 203 to 215), on cruor shape 1, which is mauve-pink at low powder. The body skin
(`ThermalSkinLayer`, which the same retire ends) is the rest and is kept.

**Must become.** The skin stays. The powder cards become a few `HOARFROST` flecks lifting off the body on the cue's
first tick and drifting for 8 ticks, which is all the retire leaves, then nothing: the Rime marks (W13) carry the
standing state. Unkeyed, the flecks lift from the point. Velorum's mark loses only its four powder cards to the same
flecks; the reviewer takes one still of his mark to confirm nothing else of it moved.

**Replaces.** The `FROZEN_VEINS` branch of `ThermalGeometry`. Class `FrozenVeinsLook`.

### W15. The Living Flail's palette (WAVE 2)

**Id and kind:** `conjure_flail`, weapon form. Only its manipulation-side glows are in scope: the weapon art, the item
model and the conjure are not (section 7).

**Today.** `HemoParticleData.glow(ICE_BLUE)` (95, 205, 255) on the head's trail, its impact and the full charge
(`LivingFlailImpactEffects` lines 32, 69, 125; `LivingFlailItem` lines 29, 93), and HutosLib tendrils coloured
`0xE060D8FF` and `0xB0D8FAFF` (`LivingFlailImpactEffects` line 142): sky blue, off the school's palette.

**Must become.** A palette fix and nothing else: the two `ICE_BLUE` constants become the hoarfrost highlight
(`0xE6F2F5`), `PALE_ICE` the glacial slate (`0x5A7A8C`), and the tendril colours the same pair, at the same alphas.
The impact's `CRYOGENIC_PULSE` (P1), the finisher's `CRUOR_BREAK` (count 1, feet to chest, radius the shatter's: W17)
and its `CRYSTALLINE_BLOOM` (W8) take their new looks without any change here. HutosLib is not edited.

**Replaces.** Four colour constants. No class.

### W16. Entity casts (WAVE 2)

**Id and kind:** Glacial Grasp, Cryogenic Pulse and Glacial Rampart cast by Wills and Vesper (`EntityCasts`), the
drudges (`DrudgeActions`), Vesper's Congeatio variants (`VesperManipulationCoverage` lines 85, 100 to 102, 133, 134,
141), and the Loom echoes (`ThermalEchoCasts` lines 29 to 38 and 98 to 171).

**Must become.** They send the same cues as the players' casts, so they take the new looks with no class of their own.
These cue fixes make that true (section 6):
- Vesper's `glacial_rampart` variant (`ICE` to RAMPART_RISE), `osseous_bloom` variant (`BONE` to
  `CRYSTALLINE_BLOOM`) and `rimebound_sentence` variant (`RIMEBOUND` to SHACKLES) change their `Form` constants in
  `VesperManipulationCoverage`.
- `EntityCasts.applyColdControl` drops its `BONE` send (section 3); `EntityCasts.glacialRampart` sends RAMPART_RISE
  per column.
- `DrudgeActions.glacialRampart` sends RAMPART_RISE per column; `DrudgeActions.cryogenicPulse` sends one
  `CRYOGENIC_PULSE` burst at its `centre`, radius its `radius`, 28 ticks, when it finds monsters (today it sends
  nothing).
- The Loom echo (client code): the rampart sends RAMPART_RISE per column beside its `CRUOR_FORM` cues and THAW in
  place of its `CRUOR_BREAK` (line 126); the Sentence's `RIMEBOUND` burst (line 146) becomes SHACKLES.

Most echo cues are unkeyed bursts (`BONE` at line 114, `FROZEN_VEINS` at 156, SHACKLES, the 2-block Stillness aura at
34): every look above that is keyed in play also draws unkeyed, at a standing body's height over its point, as each
section says. The echoes live in `ThermalEchoCasts`, which Flammeus shares (its `aura` helper, line 76, draws the
Stillness echo too): the Congeatio builder edits only the Congeatio block of it (lines 29 to 38, and 98 to 171) under
the build lock.

**Replaces.** The old drawings, once the player looks land. No class.

### W17. Rime spent: the Ferric shatter and the Congeatio reaction (WAVE 2; added, see section 6)

**Id and kind:** school-state payoffs that spend Rime or burst Congeatio, drawn today with `CRUOR_BREAK` count 1:
- the Ferric shatter of Rime: a direct Ferric hit on a body whose Rime is finisher-ready spends it for bonus damage
  (`SchoolCombatEvents` lines 158 to 163) and, with no weapon finisher claiming the hit, sends `CRUOR_BREAK` at the
  body's feet, radius 1, 16 ticks (lines 252 and 259);
- the Congeatio reaction: a Congeatio hit on a body carrying Searing, Flammeus's state, spends it and bursts
  (`SchoolReactions.burst`, `form(CONGEATIO)` line 99), `CRUOR_BREAK` at the body's mid-height, radius 3
  (`SchoolReactionRules.BURST_RADIUS`), 16 ticks; every enemy within 3 blocks takes half;
- the Living Flail's finisher (`LivingFormFinishers` line 125, feet to chest, radius the shatter's), drawn beside its
  `CRYSTALLINE_BLOOM` (W8).

Ferric's and Animus's briefs rebuild their own payoffs (`FERRIC_IMPACT`, `ANIMUS_IMPACT`); the Rime one is Congeatio's
state and so this brief's.

**Today.** The generic seven-clot scatter (`ThermalGeometry` lines 216 to 228, `ThermalFragments`), the same as the
javelin's break and every melt.

**Must become.** Ice bursting off the body: in ticks 0 to 2 a `HOARFROST` flash cracks over the body's skin where the
Rime bands were, and a dozen thick `CLEAR_ICE` shards (0.12 to 0.2 wide, each with a `RIME_GLINT` tip) burst off it
outward and a little upward, out to the cue's radius (1 for the shatter, 3 for the reaction, so the reaction's half-
damage reach is seen), each on its own seeded speed so no front reads as a ring; they fall, crack and sublime by tick
16. The Ferric shatter adds the slate filings glint of W10 at the body on its first tick, as Ferric's small accent.
The flail's finisher draws the same burst from chest height. Never the javelin's lengths, which are count 2 only.

**Replaces.** The `CRUOR_BREAK` branch of `ThermalGeometry` for count 1. Drawn by `CruorShatterLook` (W10).

## 6. Corrections to the appendix

The appendix lists 25 Congeatio looks in scope and none at the bar. This brief builds 20 sections (P1 to P3 and W1 to
W17): W2 is a check only, W15 a palette fix and W16 cue fixes only.

**Dropped.**
- **Woken glaze, frost climb and frost front.** The spec's non-goals put every ground-blood waking look out of scope:
  they are the bar. Their weak spots stay play row GB-13. The new shapes are add-only, so these looks cannot change.
- **`endless_hour`.** It is Velorum's Saint gift drawn by `EndlessHourGeometry` on Velorum's own ice shader and
  render types, and the same `HOUR_PRESERVE` geometry sets the waking's bodies solid. The survey read it as on identity
  ("Velorum's frozen cruor", bodies set in oxblood-glass blades with white tips) and its only gap is that it was never
  re-graded. It is judged at the bar and left as built; the reviewer takes one still of it for the record. The
  groundwork's `ManipulationLookGuardrailTest` lists its forms (`HOUR_FIELD`, `HOUR_PRESERVE`, `HOUR_STILL`) as
  Congeatio's, so `CongeatioLooks` registers them with a look whose body calls `EndlessHourGeometry` unchanged; no
  Congeatio author edits that drawing.
- **Vesper's glacial flail (`FLAIL_ORBIT`, `FLAIL_SHATTER_SLAM`).** These are boss weapon moves of the Vesper fight
  (`VesperWeaponAction`, `VesperLivingWeaponLayer`), not manipulation cues; Saint and boss fights are out of scope.
- **`conjure_flail`'s conjure.** The weapon conjures are RV-23 basics, kept as built; the check also found the flail's
  conjure is its own Cruor finish (`WeaponConjureGeometry` line 53, line 349), not Animus's. Only the palette fix (W15)
  stays.

**Changed.**
- **`cryogenic_pulse`.** The appendix's corrected gap stands: it does expand. The rebuild also changes the Living
  Flail's impact, which sends the same burst; that is intended (one school, one nova).
- **`glacial_rampart (guard)`.** It joins no `DamageStages` guard band, so there is no hit moment to draw; the brief
  does not invent one. Its guard moments are the rise of each column and its chill.
- **`glacial_grasp (freeze water)`.** Needs nothing of its own once W1 and P3 land; kept as a check, not a build.
- **`glacial_rampart (entity cast)`.** Folded into P3 and W16: it places the same blocks.
- **Entity casts.** Cue changes so they share the new looks rather than drawing the wrong one or none (W16):
  - Vesper's `glacial_rampart` variant attaches `ICE` to himself (`VesperManipulationCaster` lines 102 and 103). Once
    `ICE` is the Grasp's snapping claws (W1) that would draw a trap on Vesper; it changes to RAMPART_RISE, which P3
    draws round a keyed body.
  - Vesper's `osseous_bloom` variant sends `BONE`, the Pulse's struck-body mark; it changes to `CRYSTALLINE_BLOOM`.
    The AREA burst (`VesperManipulationCaster` line 55) sends count 1, which draws two spars, and the Bloom already
    draws at a point when no body is keyed (height 1.8, width 0.6); its point is the target's mid-height, which W8's
    unkeyed rule handles, so nothing else in Vesper's code changes.
  - Vesper's `rimebound_sentence` variant attaches `RIMEBOUND`, which the server retires at once (W5); it changes to
    SHACKLES.
  - `EntityCasts.applyColdControl` sends `BONE` on the entity Grasp's target; the send goes (`FROZEN_VEINS` is sent
    beside it).
  - The drudge's Pulse sends no cue at all; it gains one `CRYOGENIC_PULSE` burst. The entity and drudge ramparts and
    the Loom echo's rampart add RAMPART_RISE; the echo's melt becomes THAW and its Sentence SHACKLES.
- **The Frozen Cruor block** is built in the pilot with the rampart, since every Congeatio structure shows it.
- **`rimebound_sentence`.** The appendix blames the cage for hiding the shackles. The code shows the larger cause:
  `ThermalStatusVisuals` retires `RIMEBOUND` (and `FROZEN_VEINS`) the tick it is sent unless the body's vanilla frozen
  ticks are above 0, which no Congeatio hit sets. The brief does not change that rule (a GameTest pins it and the Saint
  shares it) and draws the shackles from the spare reserved form, SHACKLES, instead. The owner's play row should
  record that every `FROZEN_VEINS` and `RIMEBOUND` skin in the school shows for only the 8-tick retire fade today.

**Added.**
- **The struck body's frost (`FROZEN_VEINS`, W14).** Not in the appendix. Its powder sits on the mauve-pink end of
  cruor shape 1 and lives in the shared thermal switch the groundwork empties, so it needs a home and a colour.
- **Rime spent (W17).** Not in the appendix. The Ferric shatter of Rime (`SchoolCombatEvents` line 252) and the
  Congeatio reaction (`SchoolReactions` line 99) both send `CRUOR_BREAK`; they are Congeatio's school-state payoffs,
  which the spec puts in scope, and every other school's brief rebuilds its own.
- **The THAW, SQUEEZE, FULL_GRIP, RAMPART_RISE, BRIDGE_LAY, PIERCE, RECALL and SHACKLES cues** (section 3):
  `CRUOR_BREAK` today serves eight different moments (a melt at expiry, a held thaw, a squeeze, a pierce, a javelin's
  shatter, the flail's finisher, the Ferric shatter of Rime and the Congeatio reaction) and reads the same at every
  one. The brief gives the melts, the squeeze and the pierce their own forms from the reserved block, tells the
  javelin's shatter apart by its count, and leaves `CRUOR_BREAK` count 1 as the one Rime-spent burst (W17).

**Not missed.** Other senders and drawings checked and left alone:
- `HemomancyTendrilEffects.osseousBloom` and `.glacialGrasp` send `BONE` and `FROST_ADVANCE` but have no callers.
- Mortem's Carrion draw sends `BONE` at remains (`CarrionDrawSculpting` line 138); the Mortem brief replaces that send
  with its own form, so P1's `BONE` look never lands on remains.
- `StrandRenderer`'s `CONGEATIO` branches of the crack and eruption accents (lines 898, 958) and its `cardMaterial`
  Lux cards for Congeatio (line 68) serve strand cues no Congeatio memory sends; they are left as they are.
- Velorum's Cruor Javelins move (`VelorumMove.CRUOR_JAVELINS`, not a manipulation cue) is the Saint's and keeps its
  own drawing.

## 7. Out of scope, for this school

- **The ground-blood waking** (`GlazeGeometry`, `FrostClimbGeometry`, `FrostFrontGeometry`, the woken set body): the
  bar, untouched. The new shapes are add-only, so they cannot change.
- **The cast impacts** (`CAST_IMPACT`, `CastImpactGeometry`: a LUX flash and four GLASS shards on a landed Congeatio
  hit) and **the cast outpouring** (frozen drops on `Mat.CRUOR`, the hidden first-person frost `ICE_CLEAR_SELF`): ruled
  to stay as built (RV-23, D-20), even where they use the GLASS and LUX materials.
- **The RV-23 basics:** the weapon conjures, the Living Flail's conjure included (`WeaponConjureGeometry`,
  `FROST_CONJURE` in the Loom echo), stay as built.
- **Casting animations** (`CastPresentation` styles: TARGETED, PROJECTILE, CONSTRUCTION, CONJURATION,
  `ABSOLUTE_STILLNESS`, `ENDLESS_HOUR`) and **sounds**: unchanged.
- **Saint and boss fights:** Velorum's ice, telegraphs and `VelorumRenderTypes` (`velorum_ice`, `manipulation_rime`)
  are not edited; Vesper's own weapon moves are not touched. `manipulation_rime.fsh` stays the Saint's.
- **Entity casts share the look:** Wills, Vesper, drudges and Loom echoes send the same cues and draw the new looks
  (W16); no entity cast keeps an old drawing.
- **Item and weapon models:** the Living Flail's model, item renderer and motions, and the `frozen_cruor` item icon
  beyond the shared texture, are not changed.
- **Mechanics:** no number, timing, range, cooldown, price, damage, Rime, input or block placement changes. The only
  `common/` edits are the cue sends in section 3 and W16 (forms swapped or added, a cue's own life, radius, `to` or
  count), the Vesper form constants and the flail colours (W15). `ThermalStatusVisuals` is not edited. Every existing
  JVM test and GameTest that asserts a mechanic or a cue send stays green unchanged (`CongeatioMovesetGameTests`,
  `ThermalVisualGameTests`, which needs `BONE` on the Pulse's bodies and the `FROZEN_VEINS` thaw retire,
  `SecondSculptingsGameTests`, `ThermalCuePacketTest` and the rest).
- **Tests that pin the old drawing** move with it, never weakened: `CongeatioLooksGuardrailTest` (its no-`RIPPLE`,
  no-`CRUOR_BREAK`, no-render-type and no-vanilla-particle rules for `RimeFlurryGeometry`, `GlacialCourseGeometry` and
  `CrystallineBloomGeometry` carry over to `RimeStringLook`, `GlacialCourseLook` and `CrystallineBloomLook`),
  `CongeatioStructureTest` (finite, quad-aligned, bounded and distinct silhouettes for the grasp, Pulse, Stillness and
  shackles move to the new looks), `ManipulationBoundaryStyleTest` and `ManipulationUndulationTest` (they name
  `STILLNESS`, whose ring and undulation entry go by P2), and `ThermalGeometryTest` and `ThermalMotionTest` where they
  draw the removed cases. Each change is a move or a rule carried to the new class, listed in the builder's report.
- **HutosLib** is frozen; the flail's tendrils change colour at the Hemomancy call site only.

## 8. Stills record

Filled in by the builder as each look is done: the final stills' paths, both views, day and night, 8 and 16 blocks,
plus what still reads weak (those lines go to the owner's play row).

| Look | Final stills | Still reads weak |
| --- | --- | --- |
| P1 Cryogenic Pulse | | |
| P2 Absolute Stillness | | |
| P3 Glacial Rampart and the blocks | | |
| W1 to W17 | | |
