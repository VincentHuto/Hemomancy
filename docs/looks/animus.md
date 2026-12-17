# Animus look brief

Task G3 of the [manipulation looks plan](../superpowers/plans/2026-12-07-manipulation-looks.md). Written 2026-12-07,
read-only against the code on `neo-1.21.1`. Sources: the [design](../superpowers/specs/2026-12-07-manipulation-looks-design.md)
(identity table, sections 1 to 4, "Calls made after the builder check"), the Animus rows of the
[appendix](../superpowers/specs/2026-12-07-manipulation-looks-appendix.md), the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-animus.md`, `check-animus.md`), the
[Riposte standard](../MANIPULATION_VISUALS.md) and the Animus ground-blood waking looks, which are the bar. Line numbers
are the code as read on 2026-12-07; if a line has moved, the named constant wins.

## 1. Identity and must-not

**Animus is muscle, vessel and tendon.** Every Animus look shows the body's working parts. Muscle is striated fibre that bunches and
releases. A vessel is a tube with a wall and a lumen, and a bolus runs along it on the beat. A tendon is a dense pale cord
with crimp banding that stretches under load.

**It must not read as:**
- red smoke or a red mist (today's cloud family and avatar shell);
- generic red spray (today's golden-angle `RUPTURE` / `ANIMUS_IMPACT` / `ANIMUS_CONJURE` tier);
- plain liquid blood (wet, glossy, red, with no anatomy), which from this pass is the plain kit's look with no Temper set.

It must also not read as another school:
- no lightning or bolts, which read as Ductilis (the Tempest today);
- no iron, plates or spikes, which read as Ferric;
- no water wave (the Tide today);
- no vines, leaves or flowers (Vital Effusion today);
- no rite ring;
- no rot, mold or green, grey or mauve tint, which read as Mortem;
- no grey or metallic sheen on a tendon (no silver on Harbinger looks).

**It must read unlike what is already built.** Name these looks while building, and differ from them:
- `WokenTendonGeometry`: three sheathed tendons lash up from a pool mouth, wrap a body at three heights, and clots run back down them.
- `CrawlingHeartGeometry`: a heart on vessel legs. Its rupture blows chambers out, whips torn vessels, throws a spray sphere and runs a ring of blood round the body.
- `WokenPulseGeometry`: a beating vessel bed on a pool, with a sac heaving at its middle.
- `HematicRiposteGeometry`: the sinew-wound clawed arm. It is the reference and stays as built.
- The plain-blood looks of the plain kit (see [plain.md](plain.md)).

**Liquid is allowed only where the mechanic is blood.** That means drops, spray, splash, rain, a gush from a wound, and a
pool where blood lands. Those moments use the liquid shapes (0 to 15) with the plain accent pair. Anything that holds, grips, carries,
walls off, hangs or beats is fibrous and uses the new shapes in section 3.

## 2. Staging for stills

Animus is a red school, not a dark one. Shoot it on a pale floor so the maroon and pale tendon read against grey.

- **Floor:** a 32 by 32 pad of smooth stone with open sky above. Never use netherrack, red sand, crimson nylium, deepslate or
  blackstone. Vital Effusion gets a 5 by 5 patch of farmland with wheat at age 0, two saplings and a melon stem, set into the pad.
- **Time:** day at `/time set 6000`, night at `/time set 18000`, clear weather. One set at each.
- **Bodies:** husks, as in every review client. Their facing:
  - Side-on to the camera for anything that runs from the caster to a body (bindings, heave, lash, Tempest lash, aneurysm vessel), so the cords read in profile.
  - Facing the camera for anything on a body (Pressure rupture, reaction, avatar shell, coronation crown).
  - Counts: three husks 3 blocks apart for Chain Blood Binding; one hub husk with five others within 4 blocks for Blood Lattice.
  - One iron golem with `NoAI` for the heave's tug on a body the mass cannot move. It is 2.7 tall, over
    `AnimusMassRules.MAX_HEIGHT` (2.5). A Ravager will not do: at 2.2 tall and 100 health it is movable, so it is
    reeled, not tugged.
- **Distances:**
  - A look cast at a target is shot with the caster 8 and 16 blocks from it.
  - A look worn by the caster (avatar shell, halo, crown, slab, tide gather, mortar charge) is shot with the third-person camera pulled back to 8 and 16 blocks, framed 30 degrees off the caster's front.
  - The cloud is shot from 8 blocks, looking 30 degrees up at it, and level from 16.
- **Views:** first person (the caster's eye) and third person, for every moment, by day and by night: `1p|3p`, `day|night`, `8|16`.
  A Temper-dependent plain-kit shot is taken twice, with no Temper and with Animus set at the Cradle.
- **Onlooker:** once the school is built, the cord, cloud, tide, slab and heave looks are also captured from a second client
  (`tools/review/review-onlooker.ps1`).
- **Before stills:** G2's "before" set. Each section below names the moments to capture as `<id>-<moment>`.

## 3. Materials and shapes

### Today

- **Flow material:** `LuxUmbraBatch.Material.ANIMUS`, flushed through `ThermalRenderTypes` (case `ANIMUS`) into
  `AnimusMortemRenderTypes.ANIMUS` ("living_blood", shader holder `ShaderInit.MANIPULATION_ANIMUS`). Code outside the
  package uses `OutpouringBrushes.Mat.ANIMUS` (the Tendon Line).
- **Other render types:**
  - `AnimusMortemRenderTypes.ANIMUS_DEPTH` ("living_blood_depth": `BloodStreams`, `LivingSyringeDrawRenderer`).
  - `AnimusMortemRenderTypes.AVATAR` ("living_blood_avatar", holder `MANIPULATION_ANIMUS_MODEL`): the avatar shell, through `BloodSurfaceVertices`, which writes shape 9.
  - The clock is `AnimusMortemRenderTypes.begin(time)`.
  - G1 splits this holder into plain, Animus and Mortem holders; use the Animus one.
- **Shader files:** `assets/hemomancy/shaders/core/world/manipulation_animus.{json,vsh,fsh}` and
  `manipulation_animus_model.json`, which runs the same programs for the entity vertex format. The `.fsh` imports
  `noise/value_hash` and `noise/flow_noise`. Its colour ramp runs from dark (0.20, 0.012, 0.042) to crimson (0.78, 0.045, 0.13),
  with a pink shine (1.0, 0.38, 0.43).
- **Shapes it draws now:**
  - 0 `RIBBON`: a bent tapering strip with a shine line.
  - 1 `WISP`: a noisy density puff.
  - 2 `POOL`: a spinning liquid disc.
  - 6 `RIPPLE`: a thin ring.
  - 9 `LUX_SHELL`: a full quad with shine and no edge mask.
  - 12 `ANIMUS_FOCUS`: a hot core in a halo.
  - 13 `ANIMUS_SLASH`: a tapered bright cut.
  - **Every other id falls through to the glossy droplet**, including 4 `FOCUS` and 7 `SLASH`, which Riposte draws with.
- **Not ours, left alone:** `blood_infusion_veins` (the Living Land and cling vein nets, kept as built by RV-23),
  `ground_blood` (the woken pools), the outpouring's own types.
- **After G1:** today's shader is copied byte for byte to `manipulation_plain.*` for the plain material (`PLAIN`). The
  `manipulation_animus.*` files stay Animus's and are add-only from then. Shapes 0 to 15 draw on Animus exactly as on plain,
  so liquid moments in an Animus look are drawn on the Animus material with the liquid shapes (one flush, same pixels).

### New shapes (add-only)

Add these as new `else if` branches in `manipulation_animus.fsh`, before the final droplet `else`. The shader's branches
today are 0, 1, 2, 6, 9, 12 and 13, and the Java constants run to 15 (`UMBRA_FOCUS`), so the new ids start at 16. No branch
for 0 to 15 changes, and ids 22 and up still fall to the droplet. No code draws a shape id of 16 or more on any material today
(checked 2026-12-07). None of these ids may be sent to the `PLAIN` material: there they fall to the droplet. Use only GLSL
constructs the current school shaders already use. Every new shape has its own colour ramp inside its branch, so the material
gives the hue and the vertex colour is white or one of the accents in section 4.

Today the shader computes one shared `blood` colour after the branches. The new branches set their own colour and skip that tail
(for example with a flag set only in branches 16 to 21). The tail stays as it is, so ids 0 to 15 compute the same pixels.
`ManipulationLookGuardrailTest` pins today's `manipulation_animus.*` hashes. When the Animus build adds these shapes, it moves
that pin to `manipulation_plain.*`, which must stay byte for byte today's file. It also adds a test that the
`manipulation_animus.fsh` text for branches 0 to 15 and the shared tail still matches the plain shader.

16. **`MUSCLE`** (ribbon, U along the path): five to seven lengthwise fascicles across V. Darker grooves run between them, and fine
    cross-striations along U drift slowly with `HemoTime`. One edge carries a pale fascia sheen. The branch is matte, with shine at most 0.25,
    and the ends taper like `RIBBON`. The ramp runs from groove (0.30, 0.03, 0.08) to fibre (0.70, 0.07, 0.14).
17. **`MUSCLE_SHEET`** (full quad): the same fibre and striation across a broad surface, with a soft mask about 8% in from
    every edge, so a card never draws a hard square (the Lux lesson on shape 9). It serves the tide face, the slab, the cloud's
    muscle bands and broad shreds.
18. **`MUSCLE_SKIN`** (model surfaces): `MUSCLE_SHEET` with no edge mask, for model UVs written by a sibling of
    `BloodSurfaceVertices`. A mask would seam every model face. It serves the avatar shell.
19. **`VESSEL`** (ribbon, U along the path): a tube seen side-on. Darker wall bands run along both edges (|p.y| about 0.65 to 1)
    with a brighter lumen down the middle. A bolus, a brighter swelling about 0.12 of the tile long, runs along U at a rate from
    `HemoTime` and the seed, so neighbouring vessels never pulse in step. The ends taper. The wall is (0.36, 0.02, 0.10), the lumen
    (0.85, 0.10, 0.16) and the bolus highlight (1.0, 0.45, 0.45).
20. **`TENDON`** (ribbon, U along the path): a dense cord with a crisp edge. Pale crimp bands sit diagonally across it, about 14 a tile,
    with a slight wave. The ramp runs from (0.62, 0.16, 0.20) to (0.96, 0.80, 0.74). Red always stays at least 0.12 above green, so it is
    pale pink-white and never grey or metallic. The branch is opaque, with alpha 1 inside the edge.
21. **`MEMBRANE`** (card): a sac seen face-on. It has a darker translucent rim, a thin centre (alpha 0.35 to 0.5), two or three dark veins
    forking in from one side by seed, and one glossy highlight. It serves the cloud's lobes, the halo's sacs, the mortar's payload,
    the Effusion bud and webbing between crossed cords.

`ribbonPath` runs U from 0 to 1 over a whole path, so the striation and crimp counts per tile must be fixed constants. Build
a long cord as several shorter runs, as `BloodCloudCondenseGeometry.threadRun` does, or its banding reads coarse.

## 4. Accent pair and where plain blood may show

- **Fascia (highlight):** `0xF2C4B4`. Use it on tendon crimp, fascia sheen, the knot's top light and a vessel's bolus.
  It is warmer and less white than plain's hot core.
- **Muscle groove (depth):** `0x4A0A1C`. Use it on fibre grooves, a clenched knot, a shell's underside and a Tempest's
  darkening. It is darker and more purple than plain's clot.
- Base tint stays white (`0xFFFFFF`), and the material gives the hue.
- **Plain blood shows only where the mechanic is blood.** Drops, spray, splash, rain, a gush from a seam, a landing stain and a
  shot's liquid core are drawn with the liquid shapes and the plain pair, `0xFFD2C4` (core) and `0x7A1020` (clot). Nothing
  structural in an Animus look uses the plain pair.
- **A secondary Temper** shows only as a minor accent at its own moment, never as the body. An example is the lash's wound thread
  for a secondary school (`StrandRenderer.dress`), which stays as built.

## 5. The looks

The pilot (design section 8) for Animus is **the Blood Cloud family with the Sanguine Tempest, Blood Binding and its
variants, and Vital Effusion**. Plain blood's pilot covers Blood Lash and the Riposte parry under Animus (section 5.16, owned by
[plain.md](plain.md)). Everything else is **wave 2** (Animus with plain blood).

The reserved forms (`ANIMUS_LOOK_1` to `ANIMUS_LOOK_8`) are used as below. G1 has already registered 1 to 4 in
`looks/animus/AnimusLooks` (`ExpansiveBloodCloudLook`, `PursuingBloodCloudLook`, `SanguineTempestLook`,
`LivingBladeLook`), and this brief keeps those. A form that belongs to a manipulation whose look already has a class is
registered to that same class (one manipulation's forms share its look). None stay spare. The echoes in section 5.20 drive
their look classes directly.

| Reserved form | Used for | Look class | Sent from |
| --- | --- | --- | --- |
| `ANIMUS_LOOK_1` | Expansive Blood Cloud's cloud (G1) | `ExpansiveBloodCloudLook` | `CloudEntityBlood.tick`, for a `STATIC` cloud of radius 4.0 or more (only Expansive's cast makes one) |
| `ANIMUS_LOOK_2` | Pursuing Blood Cloud's cloud (G1) | `PursuingBloodCloudLook` | `CloudEntityBlood.tick`, mode `PURSUING` |
| `ANIMUS_LOOK_3` | Sanguine Tempest's cloud (G1) | `SanguineTempestLook` | `CloudEntityBlood.tick`, mode `TEMPEST`, including a Tempest broken from a condensed cloud |
| `ANIMUS_LOOK_4` | the Living Blade's finisher (G1) | `LivingBladeLook` | `SchoolCombatEvents` line 258, when Pressure is spent by `living_blade` |
| `ANIMUS_LOOK_5` | the Pressure rupture: Aneurysm (count 1) and the Tithe (count 3) | `PressureLook` (moved off `RUPTURE`) | `SchoolCombatEvents` line 258, when Pressure is spent by `blood_aneurysm` or `crimson_tithe` |
| `ANIMUS_LOOK_6` | a coronation sword's hit (count 1) and its residue (count 0) | `CrimsonCoronationLook` | `BloodNeedleEntity.onHit` (line 79) and `ManipulationVisualRenderer.projectileRemoved` (line 1308) |
| `ANIMUS_LOOK_7` | the Tempest's lash | `SanguineTempestLook` | `CloudEntityBlood.strikeTarget`, in place of the HutosLib bolt |
| `ANIMUS_LOOK_8` | Vesper's Sanguine Halo fan | `SanguineHaloLook` (new) | `VesperManipulationCoverage` `sanguine_halo`, in place of `ANIMUS_CONJURE` |

`CloudEntityBlood.tick` keeps the count as the mode plus 1, and `CLOUD` stays the form for the base and condensed clouds.
Choosing the form is a cue swap: no field is added and nothing the cloud does changes.

Forms only Animus sends keep their form and get a new drawing through `SchoolLooks`: `CLOUD`, `GROWTH`, `MORTAR_CHARGE`,
`BINDING_HEAVE`, `ANEURYSM_CHARGE`, `ANEURYSM_RUPTURE`, `CROWN`, `CROWN_CHARGE` and the `TITHE_*` forms. Also `RUPTURE`:
its only server sender is the Animus reaction (section 5.18). It is the default of `SchoolReactions.form`, and only Animus
reaches it, because Ductilis's and Ferric's rows are arcs and never burst. G1 registered `PressureLook` on `RUPTURE`, but
Pressure never sends `RUPTURE`. The reaction takes `RUPTURE` with its own class, and `PressureLook` moves to
`ANIMUS_LOOK_5`.

`ANIMUS_IMPACT` and `ANIMUS_CONJURE` keep drawing as today for their other users, which G1 registered under plain:
- `ANIMUS_IMPACT`: `SpecimenBrood`, `WorldAnswer`, Living Land's raise and strike, and the fallback at `SchoolCombatEvents`
  line 258 for a payoff that consumed no state. White Verdict on a Veiled or invisible body is that case. It is Lux's, so
  leave it alone.
- `ANIMUS_CONJURE`: `ClingService.root` and Living Land's patch.

No Animus manipulation sends either form after this pass.

### 5.1 Blood Cloud family: the cloud body (PILOT)

Ids: `blood_cloud`, `expansive_blood_cloud`, `pursuing_blood_cloud`, `sanguine_tempest`. Kind: R cast, the heavy family
base and three family forms. One look with a signature per mode.

**Moments (code):**
- R cast `BloodCloudManip` 41 to 57 throws a carrier (section 5.2), then the cloud forms.
- Mode set at 45 to 49:
  - base: radius 1.25, 100 ticks;
  - Expansive: 4.0, 120 ticks, static;
  - Pursuing: 2.0, 160 ticks;
  - Tempest: 3.0, 160 ticks.
- `CloudEntityBlood.tick` 325 to 329 keys a `CLOUD` cue to the cloud on tick 1 and every 20 ticks after. Its life is `min(25, ticks left)` and its count is the mode plus 1: 1 static, 2 pursuing, 3 tempest, 4 condensed. Expansive is `STATIC` too (count 1); only its radius of 4.0 tells it apart. From this pass the three family forms send their own reserved form (section 5 table).
- So two cues of one cloud overlap for 5 ticks after every re-send, and each new cue starts at age 0. Draw the body once per cloud, keyed to the source entity. Key every beat and unfold to game time and the cloud's own age, never to the cue's age.
- Contact: every tick, bodies in a column from 11 blocks below the cloud to 1 above, inside the radius, take a hit (`aiStep` 288 to 303: a 10-block box inflated by 1 at each end). A condensed cloud skips this and only rains.
- Pursuing moves 0.08 blocks a tick, level, toward the nearest harmable body within 12 (343 to 354).
- Tempest strikes every 20 ticks (305; section 5.3).
- End: removed at its duration (338 to 340).
- A cloud whose carrier hit a block forms at the hit point, so it can sit at foot height against a face. One that hit a body forms 3 blocks above it.

**Today:** `AnimusMortemGeometry` case `CLOUD` (65 to 82). Eight golden-angle `WISP` cards and a beating `ANIMUS_FOCUS`
sit in the cloud, with ten thin rain streaks of 0.005 to 0.02 width. Tempest only drifts faster. In stills it is a red smoke smudge
(`moveset-23`, `moveset-29`). `ManipulationBoundaryStyle` draws a rite-boundary ring 9.945 below it (section 5.4).

**Must become:** a hanging mass of veined `MEMBRANE` lobes:
- Three to four lobes for the base cloud. Each beats on the cloud's own heart, once every 30 ticks, so it never matches the woken bed's 20.
- Under it, a canopy of six to twelve `VESSEL` runs branches out from a central knot to the radius. Each vessel ends in a hanging bead, and the rain falls from those beads as liquid drops (blood falls, so liquid is right) in thicker streaks, at least 0.03 wide.
- Mode signatures:
  - **Expansive** spreads the lobes into a wide, low canopy, with vessels reaching the 4-block edge.
  - **Pursuing** stretches its lobes along its frame-to-frame heading. One thick feeler vessel hangs ahead and down, swaying.
  - **Tempest** darkens toward the groove accent. `MUSCLE` bands clench across its underside between lobes on every beat, and its lobes churn.
- At 16 blocks it reads as a dark veined mass hanging over the bodies, with rain under it, never as smoke.

- A cloud cue that arrives as a burst, with no entity, is a cloud hanging 3 blocks above the cue's `from`. Vesper's cloud
  variants send that kind (section 5.20).

**Replaces:** the `CLOUD` case in `AnimusMortemGeometry`. `BloodCloudLook` (`CLOUD`) and the three G1 family looks
(`ANIMUS_LOOK_1` to `_3`) share one cloud-body builder in `looks/animus/`, and each adds its own mode signature.
`BloodCloudRenderer` stays an empty entity renderer.

**Stills:** `blood_cloud-form`, `-hold`, `-rain`, `expansive_blood_cloud-hold`, `pursuing_blood_cloud-chase`,
`sanguine_tempest-hold`, `-end`.

### 5.2 Blood Cloud carrier (PILOT, added)

Kind: the R cast's travel (the appendix misread it; see section 6).

**Moments:** `BloodCloudManip` 51 to 55 sets the carrier moving along the look at 0.3 blocks a tick. The vanilla
`AbstractHurtingProjectile` adds 0.1 a tick along its heading with inertia 1 (`BloodCloudCarrierEntity.getInertia`, 84).
It becomes the cloud:
- on a block hit, at the hit (127 to 139);
- on a body hit, 3 blocks above it (140 to 148);
- or at tick 51 (258 to 266).

The entity cast (`EntityCasts.bloodCloud`) starts it at 0.45 a tick from eye height. It configures nothing, so its cloud is
the base cloud: radius 1.25, 100 ticks, static.

**Today:** `BloodCloudCarrierRenderer` draws nothing and `getTrailParticle` is null. But `BloodProjectileEffects` tracks the
carrier (`tick`, line 35), and its fallback in `render` draws a 0.07-wide tapering trail ribbon and a 0.22 card of shape 4,
stretched along the flight. On the Animus material shape 4 is the glossy droplet, so the carrier reads as a plain blood drop.

**Must become:** a clotted bolus about 0.3 across, wrapped in two `MUSCLE` bands, trailing a short `VESSEL` tail along its
real path. It is drawn from the trail `BloodProjectileEffects` already keeps for the carrier. When the cloud's first cue
arrives, the lobes unfold out of that point over the cloud entity's first 8 ticks.

**Replaces:** the carrier's part of the fallback in `BloodProjectileEffects.render`: the trail and the droplet cards for a
`BloodCloudCarrierEntity`. The coronation sword's fallback trail stays (section 5.15). Keep the empty entity renderer.

**Stills:** `blood_cloud-carrier`, `blood_cloud-unfold`.

### 5.3 Sanguine Tempest: the strike (PILOT, added)

Kind: the Tempest's periodic hit.

**Moments:** `CloudEntityBlood.strikeTarget` (356 to 373) runs every 20 ticks of a Tempest. It strikes the nearest harmable body within
the radius at once for 4 times mastery. Today it spawns a HutosLib `LightningTesterSpawner` BOLT from the cloud (+0.4) to
the body's eyes.

**Today:** a crimson HutosLib lightning bolt, which reads as Ductilis.

**Must become:** `ANIMUS_LOOK_7`, sent in place of the bolt with the same from, to and target, and a life of 10 ticks (the
bolt's `maxAge`). It is drawn by `SanguineTempestLook`.
- 0 to 3: a `TENDON` lash whips down out of the cloud's belly, its head running ahead on an ease-out.
- 3 to 5: it throws a two-turn coil round the body's shoulders, closing with an overshoot, and a clotted head bursts into liquid drops on contact.
- 5 to 10: the cord yanks once and snaps back up into the belly, fraying.

It reads at 16 blocks as a pale cord striking from a dark mass. The damage, cadence, target choice and sounds stay as they are.

**Replaces:** the `LightningTesterSpawner.spawn` call in `CloudEntityBlood.strikeTarget` (the cue only).

**Stills:** `sanguine_tempest-lash`, `-grip`.

### 5.4 Blood Cloud: the ground mark (PILOT, added)

**Moments:** while any cloud cue lives (`CLOUD` or `ANIMUS_LOOK_1` to `_3`).

**Today:** `ManipulationBoundaryStyle` case `CLOUD` draws a rite-boundary ring (`0xD73750`) 9.945 blocks below the cloud.

**Must become:** no ring. Where the rain lands inside the radius on the first solid surface below, clipped once a second, up to
eight liquid stains (`POOL`, plain pair) spread and fade over about 20 ticks. The stains mark the footprint.

**Replaces:** the `CLOUD` case in `ManipulationBoundaryStyle`.

**Stills:** `blood_cloud-ground`.

### 5.5 Blood Cloud: condensed (PILOT)

Id: `blood_cloud`, the moveset heavy hold. Kind: held heavy (stage 3).

**Moments (`BloodCloudCondenseRules`):**
- The cloud forms on the first tick past the shared quick window (`formsAt`, 76 to 78). It forms 3 blocks above the aimed block or 8 blocks along the look (38 to 41, `formPoint`).
- Feeding pulses come every 10 ticks (17). The radius grows from 1.25 by 0.25 a paid pulse to 2.5 (42 to 44).
- With Expansive, at 40 fed ticks it swells to 4.0 over 10 ticks (46 to 48).
- Rain falls every 30 ticks, then every 20 from 20 fed ticks and every 15 from 40 (50 to 54).
- Its life is 100 fed ticks, or 120 swollen (58 to 59). On release, death or the end of its life it rains out over 20 ticks at half the interval (61). Unfed for more than 3 ticks, it rains out (63; `CloudEntityBlood.tick` 332).
- The accent breaks it into a Tempest: radius 3, 160 ticks (29 to 30; `CloudEntityBlood.becomeTempest`). From then it sends the Tempest's form (`ANIMUS_LOOK_3`).
- Look timeline (`AnimusMovesetLookRules` 59 to 65): the thread forms over 6 ticks and snaps over 10. Its half-width grows from 0.06 to 0.15 by 40 fed ticks.

**Today:** `BloodCloudCondenseGeometry` draws a good sagging thread from the Staff head to the cloud's belly. The belly is
`WISP` clot cards, and the cloud itself is still the old puff.

**Must become:** the cloud body of section 5.1 in its condensed mode (count 4). Its lobes hang lower as it is fed, and a puckered
`MEMBRANE` hilum sits where the thread enters. The thread becomes a `VESSEL`: wall and lumen, a bolus climbing from the Staff to
the hilum on every feeding pulse, and the existing sag, thickness and snap timeline kept. Rain-out keeps today's thick rain. The lobes
empty and collapse, rather than thinning to mist.

**Replaces:** the shell cards (section 1) and burst billows of `BloodCloudCondenseGeometry.draw`. The thread's three-layer run becomes the
vessel run.

**Stills:** `blood_cloud-condense-form`, `-fed`, `-swell`, `-rainout`.

### 5.6 Blood Binding and its variants (PILOT)

Ids: `blood_binding`, `lingering_blood_binding`, `chain_blood_binding`, `blood_lattice`. Kind: R cast and held Projection
(heavy family).

**Moments:**
- R cast, `BloodBindingManip`:
  - Range 8 (31).
  - Durations (108 to 115): 120 base, 240 lingering, 80 chain, 160 lattice, halved for a boss.
  - Chain jumps up to three times, each to the nearest body within 5 (159 to 168).
  - Lattice adds up to seven bodies within 4 of the first (176 to 179).
  - One `SyncBloodBindingTendrilS2CPacket` goes out per bound pair (72). The caster is the player, then the previous body (chain) or the first body (lattice).
- Held, `BloodBindingSculpting`: it pulses every 10 ticks. Each pulse re-sends the pair's tendril for 26 ticks with a seed per caster and body (153 to 157), so the tendril holds while Projection flows.
- Client timeline (`BloodBindingTendrilGeometry` 12 to 14): the ground run forms over 0 to 8, the coil over 8 to 16, and retraction takes 16 ticks.
- `BloodBindingTendrilClientState.start` keeps one tendril per caster and body. A re-send with the same seed only extends it, so its age runs on through a held bind. Retraction starts when the body loses `blood_binding` or dies. For a chain or a lattice, the "caster" end is the previous body or the hub body, not the player.

**Today:** `BloodBindingTendrilRenderer` / `BloodBindingTendrilGeometry` draw three to five thin `RIBBON` strands
(half width 0.065 to 0.016) through `SanguineTendrilRibbonRenderer`. They run along the ground and coil up the body. All four modes look the
same, and there is no sheath, pulse or knot.

**Must become:** three to five `TENDON` cords from the caster's feet, pressed flat along the ground, spiralling up the body in a
tightening wrap.
- Each cord has a translucent `RIBBON` sheath and crimp that stretches as the wrap closes.
- A clenched muscle knot (`MUSCLE` card, groove accent) bites at the ankles.
- Every 20 ticks a constriction squeeze runs up the coil.
- On retraction the coil unwinds down the body and slithers back to the caster's feet, fraying.
- It must differ from the woken tendons: these run along the ground from the caster and wrap from the ankles up in one spiral. No clots run back along them.
- Mode signatures:
  - **Lingering:** after 40 ticks the wrap scabs over. The coil thickens and darkens into a clotted cast, and the knots grow.
  - **Chain:** each hop is one thick tendon, taut at waist height between bodies, with a knot at each body. A contraction pulse runs from the caster down the chain every 10 ticks.
  - **Lattice:** cords fan from the first body as a hub with a larger knot. Where two cords pass within 0.5 blocks, a `MEMBRANE` web spans them.
- At 16 blocks the cords read as pale bands on the floor and round the legs.
- The client cannot tell the modes apart today (section 6). Carry the mode in bits 62 and 63 of the packet's existing seed, as `(seed & ~(3L << 62)) | ((long) mode << 62)`: 0 base, 1 lingering, 2 chain, 3 lattice. Set it in `BloodBindingManip` and `BloodBindingSculpting`. The rest of the held seed stays caster id and body id, so it is still one seed per pair. This changes no layout, and the seed drives nothing on the server.

**Replaces:** `BloodBindingTendrilGeometry` and `BloodBindingTendrilRenderer`. `SanguineTendrilRibbonRenderer` stays: the rite staff, earthen
vein, sigil and cocoon tendrils use it.

**Stills:** `blood_binding-ground`, `-coil`, `-hold`, `-retract`, `lingering_blood_binding-set`,
`chain_blood_binding-hold`, `blood_lattice-hold`.

### 5.7 Vital Effusion (PILOT)

Id: `vital_effusion`. Kind: R cast and held Projection.

**Moments:**
- R cast, `VitalEffusionManip` 94: one `GROWTH` burst, 24 ticks and radius 0.35, at each plant it grew, in a 5 by 3 by 5 box (34 to 35). That can be dozens of cues on one tick over a field.
- Held, `VitalEffusionSculpting`: it pulses every 20 ticks (40), with one `GROWTH` of 20 ticks on the grown plant (98).
- From is the bottom centre of the block above the plant, which is the top of the plant's own block. To is the plant
  block's centre. So the plant's foot, the soil top, is half a block below `to`.
- The R cast's box does not skip ground cover. A cue can land on a grass or moss block, whose "plant" is the ground itself:
  its top is `from`. The look must read there too, with the vessels spread on that top face and no stem climb.
- The Drudge's `vitalEffusion` grows the same 5 by 3 by 5 box and sends nothing today (section 5.20).

**Today:** `AnimusMortemGeometry` case `GROWTH` (97 to 112), about 15 lines: four thin roots twisting 1.4 radians as they climb,
each with a bud. It reads as vines, and nothing shows in the roster stills.

**Must become:** blood soaking into the soil and feeding the plant.
- 0 to 6: four to six flat `VESSEL` runs spread from the plant's foot across the soil top, forking once at right angles. A liquid bead sinks at the middle.
- 6 to 14: one or two straight `VESSEL`s climb the stem, 0.05 off its axis, to the plant's height, with the bolus visibly pulsing up.
- 14 to 24: a small `MEMBRANE` sac at the top beats twice and is drawn into the plant, and the vessels pale and sink back into the soil.

No leaves, flowers, curls or spirals. Seed each cue's start up to 3 ticks late so a field never pulses in step. Keep each cue
under 40 quads, because an R cast over a field fires dozens at once.

**Replaces:** the `GROWTH` case in `AnimusMortemGeometry`.

**Stills:** `vital_effusion-soak`, `-climb`, `-feed` (R cast over the farmland) and `vital_effusion-held`.

### 5.8 Blood Shot, Guided Blood Shot, Hematic Mortar (wave 2)

Ids: `blood_shot`, `guided_blood_shot`, `hematic_mortar`. Kind: R cast and heavy family (the volley).

**Moments:**
- `BloodShotManip`: the shot flies at 4.5 (76) and the Mortar at 2.2 with +0.35 lift (74). Guided homes for 60 ticks on an aimed body within 24 (70).
- The Mortar needs 40 ticks of charge (47; volley `BloodShotVolleyRules` 18).
- The R charge sends `MORTAR_CHARGE` through `ManipulationChargeVisualPacket`. The weapon-grip hold sends nothing (section 6).
- On a hit the Mortar bursts with radius 4 and sends `BLOOD_SPLASH` count 3, radius 2, for 16 ticks (`BloodShotEntity` 323 to 347).
- The splash runs flash 0 to 3, crown to 7 and settle to 16 (`BloodShotGeometry` 25).
- The flight is drawn from the entity by `BloodProjectileEffects` (145 to 148).

**Today:** `BloodShotGeometry.shot`. A glossy droplet (head 0.13, Mortar 0.32) sits in a sheath with two or three fluid strands twisting off the
tail. Guided has two feelers and the Mortar has orbiting clots and drips. It is small at play distance and reads as blood, not tendon.
`AnimusMortemGeometry` case `MORTAR_CHARGE` (43 to 64) is flat cards with four inflowing streams.

**Must become:**
- **Shot:** the liquid core stays (a thrown drop of blood is blood), wrapped in a `MUSCLE` sleeve. The sleeve squeezes once at launch (age 0 to 3) and stays clenched. The tail is a `TENDON`-banded sinew pair, not fluid strands. Draw the head 1.6 times its present size (0.21) so it reads at 16 blocks. The hitbox does not change.
- **Guided:** the two feelers become `VESSEL` tendrils with a bolus each, at least 0.03 wide to their tips' last third.
  Today's are 0.012 tapering to 0.002, a hairline.
- **Mortar flight:** a `MEMBRANE` payload sac held in three clenched `MUSCLE` bands, with the orbiting clots and drips kept.
- **Mortar charge:** a muscular sac gathers at the focus over the 40 ticks.
  - Four `MUSCLE` bands close round it one at a time, one every 10 ticks, like fingers.
  - `TENDON` cords anchor it to the wrist.
  - It darkens toward the groove accent as it fills, and at full charge it trembles.
- **Mortar splash:** keep the liquid crown. Add `MUSCLE` shreds flung with it and up to eight liquid landing stains. Drop both rings (section 6).

`BLOOD_SPLASH` counts 1, 2 and 4 stay as built. They are spilled blood and are shared with Ferric's needles.

**Replaces:**
- `BloodShotGeometry.shot` for forms 0 to 2 (form 3 is section 5.9) and its `drips`.
- The `MORTAR_CHARGE` case in `AnimusMortemGeometry`.
- The `MORTAR` branch of `BloodShotGeometry.splash` (the `RIPPLE` ring).
- The `BLOOD_SPLASH` case of `ManipulationBoundaryStyle`.

**Stills:** `blood_shot-flight`, `-splash`, `guided_blood_shot-flight`, `hematic_mortar-charge`, `-full`, `-flight`,
`-splash`.

### 5.9 Sanguine Halo (wave 2)

Id: `sanguine_halo`. Kind: family form (level 4, accent).

**Moments:**
- Five shots orbit the caster at radius 1.25 and height 1.55, turning 0.08 radians a tick (`BloodShotOrbit` 9 to 12).
- Slot `i` fires first at tick `10i + 1`, then every 50, if a hostile within 16 is in sight (`BloodShotEntity` 286 to 298; a player's halo looses only at hostiles). Once loosed, the shot becomes a plain shot.
- The halo lasts 200 ticks (275).
- The tether anchors at 0.62 of the owner's height (`BloodProjectileEffects` 145 to 146).

**Today:** `BloodShotGeometry.shot` form 3: five small shots, each on a faint slack tether. There is no halo body.

**Must become:**
- Each orbiting shot is a small beating `MEMBRANE` sac wrapped in `MUSCLE`.
- Each hangs on its own `VESSEL` stalk rooted at the caster's upper back. The stalk sags, and a bolus runs out to the sac on the beat.
- When a shot is loosed, its stalk snaps back into the back over 4 ticks, and the shot flies as section 5.8.
- No ring is drawn between the sacs (no rings on blood). The five stalks fanned from the back are the halo's silhouette at 16 blocks.

**Replaces:** the form-3 branch of `BloodShotGeometry.shot`.

**Stills:** `sanguine_halo-orbit`, `-loose`.

### 5.10 Blood Binding: the heave (wave 2)

Id: `blood_binding`, the moveset heavy accent. Kind: moveset (stage 3).

**Moments:**
- `BloodBindingHeaveRules`: the hold must have bound for 10 ticks (13). Cooldown 40 (17).
- The reel moves 0.8 blocks a tick (19) and every body arrives by tick 12 (25).
- A body the mass may not move is hit where it stands and tugged once (`BloodBindingHeaves` 139 to 143): 0.7, or 0.35 for a boss (31 to 32). That is a boss, a player, or anything taller than 2.5 or above 100 health (`AnimusMassRules.movable`).
- The snap lasts 4 ticks (34). A reeled body's cue lives 16 ticks with radius 1; a tugged body's lives 4 with radius 0.
- Look timeline (`AnimusMovesetLookRules` 45 to 52): the tear runs 0 to 2, the knot squeezes 0.045 a tick down to 0.45, and drips fade over 20.
- One `BINDING_HEAVE` cue per body (`BloodBindingHeaves` 137 to 142).

**Today:** `BloodBindingHeaveGeometry`. Thick straight red cords run from the Staff head to each waist with a knot, and a crimson orb sits at the
head. In the stills the cords read as flat lines and the orb as a glow (`moveset-33`).

**Must become:**
- One thick `TENDON` cord per body. A `MUSCLE` belly in its middle third bunches toward the Staff as the body is reeled, and the crimp visibly stretches.
- The waist knot is a clenched muscle knot that squeezes on the existing curve.
- In place of the orb, a knot of tendon fibres wraps the Staff head.
- On the snap the belly releases and the cord recoils into the Staff. The clot drips along the path stay liquid.
- Build it on the pilot's binding cord, so the heave reads as the same tendons pulled taut.

**Replaces:** `BloodBindingHeaveGeometry`.

**Stills:** `blood_binding-heave-tear`, `-reel`, `-snap`, `-tug` (iron golem).

### 5.11 Hematic Tide (wave 2)

Id: `hematic_tide`. Kind: moveset heavy family (Magister).

**Moments (`HematicTideRules`):**
- Gather pulses come every 10 ticks (11). Stage 2 arrives at the third pulse and stage 3 at the fifth (19 to 21), and each new stage swells over 8 ticks (`AnimusMovesetLookRules` 16).
- It rolls by itself at 100 ticks (24).
- Width 3, 5 or 7, height 1, 1.5 or 2.2, speed 0.55 to 0.65 blocks a tick, travel 8, 12 or 16 blocks (57 to 60). The lip curls once a block.
- The break takes 16 ticks (47): the lip falls over 0 to 6 with an overshoot, then frays to 16.
- It is drawn from the synced `HematicTideEntity` (no cue).

**Today:** `HematicTideGeometry`. A tall, curling, translucent wall of blood with three sinew strands at the lip, knots, droplets, a wake and
spray. It is bold, but it reads as a water wave (`moveset-5`).

**Must become:**
- The crest is a wall of muscle: `MUSCLE_SHEET` columns whose fibres run up the face and over the lip, so the curl reads as a flexing muscle, not water.
- The face is at least 0.6 opaque, with the groove accent on the underside.
- The lip is a thick `TENDON` band.
- A peristaltic contraction ripples across the width on each heartbeat.
- At the foot, short `TENDON` roots tear out of the ground as it rolls, in place of the water wake.
- Liquid only in the spray off the lip and the drips off the underside.
- At 16 blocks: a dark striated wall with a pale lip.

**Replaces:** `HematicTideGeometry`. Its tracks and timeline in `AnimusMovesetLookRules` stay.

**Stills:** `hematic_tide-gather-1`, `-gather-3`, `-roll`, `-carry`, `-break`.

### 5.12 Hematic Slab (wave 2)

Id: `hematic_slab`. Kind: school guard (Summa).

**Moments (`HematicSlabRules`):**
- It rises over 6 ticks (31) and holds up to 200 (33), with upkeep pulses every 10 (19).
- It is 3 wide, 2.5 tall and 0.5 thick, set 2 to 6 blocks out (13 to 15, 41 to 43).
- A struck dent snaps in over 4 ticks and heals by 10 (`AnimusMovesetLookRules` 33 to 35).
- It topples over 8 ticks (35) and splashes over 8 (36).
- It is drawn from the synced `HematicSlabEntity`.

**Today:** `HematicSlabGeometry`. A pale, very translucent pink membrane with a ragged top, three thin sinew columns, a vein web and a feed
stream from the Staff. It is washed out in daylight (`moveset-11`).

**Must become:**
- A sheet of muscle: `MUSCLE_SHEET` at 0.65 to 0.8 alpha at the foot, thinning with the pool toward `SLAB_THINNEST`.
- Three `TENDON` columns root it in the floor.
- A `VESSEL` web over it carries a bolus on each beat.
- A struck blow bunches the fibres round the dent and tears a few that hang until the dimple heals.
- The feed from the Staff is a `VESSEL`, and the near 40% is skipped in first person, as today.
- The topple splash stays liquid.
- At 16 blocks in daylight: a dark crimson striated panel on pale posts.

**Replaces:** `HematicSlabGeometry`.

**Stills:** `hematic_slab-raise`, `-hold`, `-struck`, `-topple`, `-burst`.

### 5.13 Summon Avatar: the shell (wave 2)

Ids: `summon_avatar`, `summon_avatar_arms`, `summon_avatar_armor`, `summon_avatar_legs`, `summon_avatar_complete`. Kind:
passive family. One look; the family counts as one.

**Moments:**
- The summoning and dismissing transition lasts 20 ticks (`AvatarManifestationTransition` 9). It is out of scope, with the manifest.
- After it, the shell is worn steadily at the form's stage (1 to 5; `AvatarManifestationRules.Stats.stage`).

**Today:** `BloodAvatarLayer` and `AvatarFirstPersonRenderer` render `BloodAvatarModel` on `AnimusMortemRenderTypes.AVATAR`
through `BloodSurfaceVertices` (shape 9). The tint is grey 0.5 at alpha 0.3. It reads as red fluff or mist.

**Must become:**
- The shell is drawn with `MUSCLE_SKIN` through a sibling of `BloodSurfaceVertices` that writes shape 18, at about 0.55 alpha. The body reads as flayed muscle over the player, with fibres along each model part.
- The fascia sheen brightens on the beat.
- Each stage's new parts (arms, ribcage, legs, hood) get `TENDON`-banded edges at the joints.
- First person keeps the arms below 0.4 alpha so they never wall off the view.

**Replaces:** the use of `BloodSurfaceVertices` in the two avatar renderers (the coronation swords keep it).
`AvatarManifestGeometry` and the melt transition stay (RV-23).

**Stills:** `summon_avatar-stage-1` to `-stage-5`, facing the camera.

### 5.14 Blood Aneurysm (wave 2)

Id: `blood_aneurysm`. Kind: charged R cast and entity cast.

**Moments:**
- Charge 40 ticks (`BloodAneurysmManip` 33). The knot's beat speeds up from 0.18 to 0.6 (`BloodAneurysmGeometry.beatRate`).
- Release: the nearest hostile within 10 takes the hit and is launched at 1.2 times the strength (39, 94). Bodies within 4 take splash damage.
- `ANEURYSM_RUPTURE` goes out from the body's middle to the caster's chest, with radius 4, for 28 ticks (99 to 100). The swell runs 0 to 4 and the tear 4 to 6 (`BloodAneurysmGeometry` 23).
- On a Pressured body it also fires the Pressure rupture (section 5.17).

**Today:** `BloodAneurysmGeometry`. The vessel knot is on identity. The rupture repeats the crawling heart's beats (flash, torn vessels,
spray sphere, haze), and `ManipulationBoundaryStyle` adds a rite ring. No still reads.

**Must become:**
- Keep the charge knot. The vessel that reaches the victim becomes a `VESSEL` with a lumen.
- The rupture runs along that vessel's line:
  - 0 to 4: a berry swelling on the vessel inside the body;
  - 4 to 8: a directional jet of liquid out of the far side along the caster-to-body line;
  - 6 to 20: the severed vessel recoils back toward the caster, limp and whipping, its torn end fraying;
  - 20 to 28: a few drips.
- No spray sphere, no haze cloud and no ground ring.

**Replaces:** the rupture half of `BloodAneurysmGeometry`, and the `RUPTURE, ANEURYSM_RUPTURE` case of
`ManipulationBoundaryStyle`. Both forms are Animus's, so the whole case goes (the `RUPTURE` half is section 5.18).

**Stills:** `blood_aneurysm-charge`, `-full`, `-swell`, `-jet`, `-recoil`.

### 5.15 Crimson Coronation (wave 2)

Id: `crimson_coronation`. Kind: charged R cast (Perfectus).

**Moments:**
- Charge 80 ticks (`CrimsonCoronationManip` 12). `CROWN_CHARGE` condenses the swords in order.
- Armed with 1 to 8 swords by charge for 400 ticks (`ManipulationReactiveEvents` 75 to 80). `CROWN` is re-sent every 20 ticks (380 to 385).
- Each time the wearer is struck, one sword launches at the attacker at 2.4 plus the strength, and `CROWN` is re-sent with one fewer (270 to 287). The last launch re-sends `CROWN` with count 0, so `CROWN`'s count cannot carry the hit.
- The sword's hit sends `ANIMUS_IMPACT` for 16 ticks (`BloodNeedleEntity.onHit` 76 to 83). Its removal leaves a client-made `RUPTURE` residue: radius 0.3, 8 ticks, count 1 (`ManipulationVisualRenderer.projectileRemoved` 1291 to 1309). In flight the sword also draws `BloodProjectileEffects`' fallback trail ribbon.

**Today:** `CrimsonCoronationGeometry`. A crown ring of blood with one spike per sword, and swords (`VisceralMesh.sword` on shape 9) hung on
twisted sinew. It was never seen in a still.

**Must become:**
- Capture it first. The swords stay as modelled.
- The flat crown ring becomes a braided `TENDON` band of three strands, bound tight round the brow like a headband. It is
  worn on the head: never a hoop floating above it, and never a ring spreading on the ground.
- Each spike is a `MUSCLE` stalk, and each hanger a `TENDON` with a bolus running down to the pommel.
- At launch the hanger snaps and whips back into the circlet.
- The hit is `ANIMUS_LOOK_6` count 1: the sword bursts into a liquid jet along its line, and its tendon core whips back limp. The residue is count 0, a short drip.
- The sword's fallback trail in `BloodProjectileEffects` becomes a short `TENDON` wake.

**Replaces:** `CrimsonCoronationGeometry`'s crown and hangers. Also the dead `CROWN` and `SWORD_IMPACT` cases in
`ManipulationSignatureEffects` (section 6), the `ANIMUS_IMPACT` / `RUPTURE` sends named above, and the coronation sword's
fallback trail.

**Stills:** `crimson_coronation-charge`, `-crown`, `-launch`, `-hit`.

### 5.16 The plain kit under Animus (owner: [plain.md](plain.md))

The plain kit draws Animus when Animus is set at the Staff Cradle (design section 2). Plain.md owns each class, its plain case
and its moments. This section fixes only what the Animus case adds. The plain bit decides which case a client draws.

- **Blood Lash (PILOT, light and heavy).**
  - Moments: `LashTuning.DEFAULT` (32): the throw crosses its 60 degree arc in 4 ticks, a lash rests 6 ticks before fading, and fades over 30.
  - Today: `StrandRenderer.lash` and `dress` (180, 297 to 326), one thin red ribbon.
  - Animus case: a `TENDON` core in a `MUSCLE` sheath whose fibres run along it. The crimp stretches at the crack. The charging orb is a muscle-wrapped sac.
- **Hematic Riposte parry (PILOT).**
  - Moments: `HematicRiposteRules` (16 to 23): parry 0 to 8; visual emerge 0 to 2, sweep to 6, strike to 8, dissolve to 16.
  - Animus case: the `RIPOSTE` sinew arm as built (the reference). The guard hold's forearm is wrapped in `MUSCLE` bands with `TENDON` straps.
- **Tendon Line (wave 2).**
  - Moments: `TendonLineRules`: a throw costs 10 mL at most once a second (17 to 18), and the haul pulls every tick (20 to 21).
  - Today: `TendonLineRenderer`. It draws from the synced `TendonAnchor`, not a cue, so G1 must give it the plain bit too.
  - Animus case: the cord is a `TENDON` with crimp, and a `MUSCLE` belly near the hand bunches on the haul. A knot sits at the palm (the appendix's missing hand knot) and another at the root.
- **Venous Cling (wave 2, low priority).**
  - Moments: `ClingService.root` (55 to 65): a 10-tick burst at rooting, then held.
  - Animus case: the short sinew roots in `ClingVeinRenderer` become `TENDON` straps. The vein patch stays (infusion shader, RV-23).
- **Living Land (wave 2).**
  - Moments: `LivingLandTerrainRules`: charge 20 (39), pulses every 10 (41), strike out at 0.7 and back at 0.6 blocks a tick (57 to 58), turn back by 50 (60), linger 8 (64).
  - Sends: the patch's `ANIMUS_CONJURE` for 20 ticks (`LivingLandSculpting` 147), the raise's `ANIMUS_IMPACT` for 10 (267), and the strike's `ANIMUS_IMPACT` for 12 (`LivingLandStrikeEntity` 214).
  - Animus case: the cord along the column is a `TENDON`. The strike burst (plain.md's own form) adds torn tendon roots. The vein net stays.
- **Blood Rush:** out of scope (section 7).

**Stills:** taken by plain.md's builder, twice (no Temper, Animus).

### 5.17 The Pressure rupture and the Living Blade finisher (wave 2)

Ids: the Animus school state's payoff, and `conjure_blade` (its finisher only). Kind: school-state payoff.

**Moments:**
- `SchoolCombatEvents` 93 to 110: a direct hit spends Pressure in three cases:
  - Blood Aneurysm (scaled by charge);
  - the unleashed Living Blade at full charge on ready Pressure;
  - Crimson Tithe's release.
- The payoff burst is `ANIMUS_IMPACT` at the body's feet, radius 1, for 16 ticks (245 to 259). It is the fallback of the
  form chain at 252 to 258, so it also fires for a payoff that consumed no state (White Verdict on a Veiled or invisible
  body). The Blade's Pressure spend goes through the same branch as the Aneurysm (97 to 106), not through
  `LivingFormFinishers`, so its finisher is this same cue.

**Today:** `AnimusMortemGeometry` case `RUPTURE, ANIMUS_IMPACT...` (219 to 229): a hot flash and eight golden-angle streaks and beads.
It is the same layout Mortem uses.

**Must become:** sent in place of `ANIMUS_IMPACT` only when `prepared.consumed == SchoolState.PRESSURE`, choosing the form
by `hit.ability()`, and keyed to the body so it can read its width and height:
- `ANIMUS_LOOK_5` (`PressureLook`): count 1 for `blood_aneurysm`, count 3 for `crimson_tithe`.
- `ANIMUS_LOOK_4` (G1's `LivingBladeLook`): for `living_blade`. Its `to` is `from` plus the wielder's flattened look, the
  Blade's cut direction (the server cue's `to` is the same point today).
- Radius: the Pressure levels spent.

Every other payoff keeps today's form.
- 0 to 3: `MUSCLE` bands round the torso clench.
- 3 to 7: they split lengthwise at the Pressure beads' places on the flanks. Liquid blood gushes from the seams, and `MUSCLE` shreds fling out and hang.
- 7 to 16: the shreds fray and the drips fall.

Variants:
- The Blade tears one long slit along its cut direction (the cue's `to`).
- The aneurysm splits along its vessel's line.
- The Tithe's seams pour down toward its trenches.

The Pressure marks (`SchoolStateMarks.pressure`) stay as built.

**Replaces:** the `ANIMUS_IMPACT` send in `SchoolCombatEvents` for a Pressure spend (cue only). The shared case stays for its
other users. Re-register G1's `PressureLook` from `RUPTURE` to `ANIMUS_LOOK_5` (section 5.18 takes `RUPTURE`).

**Stills:** `pressure-rupture-aneurysm`, `-blade`, `-tithe`, bodies facing the camera.

### 5.18 The Animus reaction (wave 2, added)

Kind: school-state payoff (an Animus hit on a body carrying Necrosis, Mortem's state; `SchoolReactionRules.rows`).

**Moments:** `SchoolReactions.burst` (76) sends `form(ANIMUS)`, which falls to the default `RUPTURE` (95 to 104), at the body's
middle, with radius `SchoolReactionRules.BURST_RADIUS` (3.0), for 16 ticks. Only Animus reaches that default: `find` returns
only `BURST` rows (51), and Ductilis's and Ferric's rows are arcs. A body bursts at most once every 60 ticks
(`GAP_TICKS`).

**Today:** the shared golden-angle burst and a growing ground ring (`ManipulationBoundaryStyle` `RUPTURE`).

**Must become:** the reaction's own look on `RUPTURE`, which stays its form, so the server is not touched.
- 0 to 5: bright `VESSEL`s flush up through the body from the feet to the shoulders.
- 5 to 12: the necrotic crust cracks off in dark clot flakes (groove accent; no Mortem rot, mold or green).
- 12 to 16: the vessels pale.

No ring.

**Replaces:** G1's `RUPTURE` registration (`PressureLook`, which moves to `ANIMUS_LOOK_5`) with a new
`AnimusReactionLook`. Also the `RUPTURE` half of the `ManipulationBoundaryStyle` ring case. The coronation residue leaves
`RUPTURE` for `ANIMUS_LOOK_6` (section 5.15), so the reaction is `RUPTURE`'s only user.

**Stills:** `reaction-flush`, `-crack`.

### 5.19 Crimson Tithe (wave 2, narrowed)

Id: `crimson_tithe`. Kind: Saint gift (continuous R cast, Perfectus).

**Moments:**
- `CrimsonTitheRules`: 150 to open, 40 mL a second, a pulse every 5 ticks, up to 160 ticks, at most 5 chains in reach 10 (12 to 25).
- The release timeline, in `CrimsonTitheRules` (61) and drawn by `CrimsonTitheGeometry`: emerge 0 to 3, spikes 3 to 10, flood 10 to 30, close 30 to 50.

**Today:** `CrimsonTitheGeometry`, rebuilt 2026-11-16 to the D-1 spec "as Hemorath's power made the caster's, on his own iron and
blood". Iron dominates by design. The audit's C grade is stale.

**Must become:** the iron stays Hemorath's (D-1). Only two Animus parts change:
- The Vessel (`TITHE_VESSEL`) on the caster's chest reads as swelling muscle and vessel: `MUSCLE` ribs pressing out when Brimming, and `VESSEL`s filling up the chest.
- The release's Pressure payoff is section 5.17's count 3.

Capture the rest for a regrade, and change nothing else.

**Replaces:** the vessel branch of `CrimsonTitheGeometry` only.

**Stills:** `crimson_tithe-chain`, `-brimming`, `-release`.

### 5.20 Entity casts and the Loom echoes (wave 2)

**Moments:** as each player look above.

**Today:**
- Wills use `EntityCasts.bloodShot` and `bloodCloud`, which share the player looks.
- `EntityCasts.bloodAneurysm` (65 to 81) draws only custom particles (`sendParticles`, colour 210, 0, 0).
- `DrudgeActions` `bloodShot`, `bloodCloud`, `bloodAneurysm` and `vitalEffusion` (58 to 135) draw nothing at all.
- Vesper's boss versions (`VesperManipulationCoverage` 37 to 42, 51, 64 to 66, 125) are drawn by `VesperManipulationCaster.variant`:
  - Guided is a `STRIKE`: an `ANIMUS_IMPACT` burst at the body's middle, radius 1.5, 20 ticks.
  - The Mortar and the Expansive and Tempest clouds are `AREA`: a burst of their form at the body's middle, radius 3, 24 ticks. The Mortar's form is `ANIMUS_IMPACT`; the clouds send `CLOUD`.
  - Pursuing is `POISON`: a `CLOUD` burst at the body's middle, radius 2, 24 ticks.
  - The Halo is `PROJECTILE_FAN`: an `ANIMUS_CONJURE` attached to him for 10 ticks, and five needles.
  - The bindings are `DEBUFF` (an attached `THREAD`, 60 ticks), and the chain is `PULL` (a `THREAD` burst from the body to his eye).
  - The coronation is `SELF_BUFF` `CROWN`. `selfBuff` switches on the form, so `CROWN` must stay its form.
- `AnimusEchoCasts`:
  - Ductilis `THREAD` for the Tendon Line, the Lash and the Cling (105, 112, 132);
  - `ANIMUS_IMPACT` for the Tide (144), Living Land (124) and the coronation sword's hit (241);
  - `ANIMUS_CONJURE` for the Slab, the avatar and the Blade (46, 154, 174);
  - `BloodFlowPacket` `TEAR` flows for the bindings (90, 95);
  - `CLOUD` for all four clouds (196), counting 1 to 4 as base, Expansive, Pursuing and Tempest, which is not `CloudEntityBlood`'s count;
  - claw and `bloodCell` particles for the Lash (115) and the avatar (186). The Riposte's (165 to 166) are at the bar and stay.

**Must become:** the same cue as the player look, so the old drawing can be deleted. Kinds, powers and effects stay.
- `EntityCasts.bloodAneurysm`: send `ANEURYSM_RUPTURE` from the body's middle to the caster's chest, radius 4, for 28 ticks, and delete the particle call.
- Drudges:
  - `bloodShot` sends `BLOOD_SPLASH` count 1 at the target.
  - `bloodCloud` sends a 40-tick `CLOUD` (count 1) over its area.
  - `bloodAneurysm` sends `ANEURYSM_RUPTURE` at each body.
  - `vitalEffusion` sends `GROWTH` at each plant it grew.
- Vesper (cue only; every `Kind`, power and effect stays):
  - The bindings send `sendBloodBindingTendril(boss, target, ticks, seed)` with the mode bits, in place of the `THREAD` cue. The chain's `PULL` keeps its push and hit.
  - Guided sends `BLOOD_SPLASH` count 1 and the Mortar `BLOOD_SPLASH` count 3. `Spec` carries no count today, so add one to it; this is a cue field only.
  - The Halo keeps its five needles (a mechanic). In place of its `ANIMUS_CONJURE` it sends `ANIMUS_LOOK_8`, attached for 10 ticks: five `VESSEL` stalks fan from his upper back and whip forward as the needles leave, which is section 5.9's loose.
  - Expansive sends `ANIMUS_LOOK_1`, Pursuing `ANIMUS_LOOK_2` and the Tempest `ANIMUS_LOOK_3` in place of `CLOUD`. Each is drawn as a cloud hanging over the body (section 5.1's burst rule).
  - The crown keeps `CROWN` and gets the new look unchanged.
- Echoes: each echo replays its memory's new look.
  - The bindings drive a local tendril with the mode bits.
  - The Tendon Line, Lash and Cling cue plain.md's forms in their Animus case.
  - The clouds send their mode's form (`CLOUD`, or `ANIMUS_LOOK_1` to `_3`), with `CloudEntityBlood`'s count.
  - The coronation hit sends `ANIMUS_LOOK_6` count 1.
  - The Tide, Slab and avatar have no cue: they drive their look classes with a synthetic frame. No reserved form is left for them. Never `ANIMUS_IMPACT`, `ANIMUS_CONJURE` or `THREAD`.
  - Drop the claw and `bloodCell` particle calls for the Lash and the avatar.

**Replaces:** the named calls (cues only).

**Stills:** one Will Blood Shot, one Vesper binding, the Animus Loom echoes for the pilot memories.

## 6. Corrections to the appendix

**Dropped or narrowed:**
- **`blood_rush` dropped.** It is an RV-23 body-anchored basic. The plain split only re-materials it, and the design's builder check
  took it out of the pilot. The heel flame stays as the example of a secondary accent.
- **`animus_waking` dropped.** The woken looks are the bar (design non-goals). Their weak spots are play rows GB-8 to GB-16.
- **`summon_avatar` family narrowed to the shell.** `AvatarManifestGeometry` and the 20-tick melt transition are the "avatar's
  manifest" RV-23 keeps.
- **`conjure_blade` narrowed to its finisher**, and the finisher is the Pressure payoff: `SchoolCombatEvents` 258 sends one
  `ANIMUS_IMPACT` for any hit that spends Pressure. Aneurysm and the Tithe release send the same cue. After this pass they
  are two looks (section 5.17): the Blade's slit on G1's `ANIMUS_LOOK_4`, and the Pressure rupture on `ANIMUS_LOOK_5` with a
  count for the Aneurysm and the Tithe. Both are built from the same clenched-band rupture.
- **`crimson_tithe` narrowed.** Its iron is the D-1 design (Hemorath's power, on his iron), not a fault. Only the chest Vessel
  and the payoff change.
- **`pressure`:** only the payoff burst is rebuilt. The marks were not flagged.
- **`sanguine_halo`:** the audit's request for a ring is overruled by "no rings on blood". The halo's body is the five stalks.

**Corrected:**
- **`blood_cloud` carrier.** The appendix and the check say it "flies straight up (0, 1, 0) for 50 ticks" and is invisible.
  Neither holds.
  - `BloodCloudCarrierEntity(level, shooter, 0, 1, 0)` calls `AbstractHurtingProjectile`'s position constructor (1.21.1
    source, line 30 to 34). The cast then sets the position and a look-aligned motion of 0.3 a tick. The carrier flies along
    the look, gaining 0.1 a tick, and becomes the cloud at the first block it hits, 3 above the first body, or at tick 51.
  - It is not invisible. Its own renderer is empty, but `BloodProjectileEffects` tracks it and draws the generic fallback, a
    thin trail and a glossy droplet (section 5.2).
- **The reserved forms.** G1 already registered `ANIMUS_LOOK_1` to `_4` to the three cloud forms and the Living Blade's
  finisher. This brief keeps them and puts its own needs on `_5` to `_8` (section 5 table).
- **The heave's tug.** It is for any body the mass may not move, not only a boss or a player. Its staging body is an iron
  golem, because a Ravager is movable.
- **Blood Binding variants** cannot be drawn apart today. `SyncBloodBindingTendrilS2CPacket` carries caster, target, ticks and
  seed, but no mode. The fix is section 5.6's two seed bits. No layout changes.

**Added:**
- **The cloud's rite ring** (`ManipulationBoundaryStyle` `CLOUD`), section 5.4.
- **The Tempest's HutosLib bolt** (`CloudEntityBlood.strikeTarget` 363 to 367), which reads as Ductilis. Section 5.3.
- **Rings on blood** in the Mortar splash (`BloodShotGeometry.splash` `RIPPLE` and `ManipulationBoundaryStyle` `BLOOD_SPLASH`
  count 3) and the aneurysm rupture (`ManipulationBoundaryStyle` `ANEURYSM_RUPTURE`). Sections 5.8 and 5.14.
- **The Animus reaction** (`SchoolReactions.form` default `RUPTURE`), section 5.18. It keeps `RUPTURE` as its form.
- **The Halo has no Vesper look of its own** (`ANIMUS_CONJURE` today). Section 5.20 gives it `ANIMUS_LOOK_8`.
- **Entity and Drudge gaps.** The entity aneurysm draws only particles, and four Drudge actions draw nothing. Section 5.20.
- **The coronation sword's hit and residue**, which use the shared `ANIMUS_IMPACT` and `RUPTURE`. Section 5.15.
- **The weapon-grip Blood Shot heavy's 40-tick charge sends no cue** (`BloodShotVolleySculpting`), so neither the caster nor an
  onlooker sees the Mortar gather. Fix it look-only. Send one keyed `MORTAR_CHARGE` at the hold's first pulse, but only when
  the Mortar form is unlocked, since only then can the release fire it. Refresh it every 10 ticks with the charge fraction in
  `radius`, the same value today's `MORTAR_CHARGE` drawing reads, and retire it on release. The charge itself does not change.
- **The Loom echoes' Ductilis `THREAD`** for three Animus memories. Section 5.20.
- **Dead code:** the `CROWN` case in `ManipulationSignatureEffects` is never reached, because `CrimsonCoronationGeometry` claims `CROWN`
  first at `ManipulationVisualRenderer` 881. `SWORD_IMPACT` has no sender. Delete both with the coronation rebuild, into
  `removed_assets/2026-12-07-manipulation-looks/`.
- **Vesper's Halo** fires Ferric `BloodNeedleEntity` needles. That is a mechanic and stays.

## 7. Out of scope for Animus

- **The ground-blood waking** (`WokenPulseGeometry`, `WokenTendonGeometry`, `CrawlingHeartGeometry`): the bar. Only learn
  from them and differ from them.
- **The cast impacts** (`CAST_IMPACT`, `CastImpactGeometry.clots`) and **the cast outpouring** (the Animus flow in
  `client/render/outpouring`): kept as built (RV-23, D-20).
- **The RV-23 basics:** Blood Rush (re-materialed only by the plain split), Sanguine Ward, Sanguine Mending, the conjures
  (`WeaponConjureGeometry`, Living Blade's flick out and back), the cell hands, the avatar's manifest. Also the infusion veins
  (`blood_infusion_veins`) that Living Land and the cling lay.
- **Hematic Riposte** as an R cast and the Animus parry arm: at the bar, the reference.
- **Saint and boss fights:** Hemorath's own looks, Vesper's fight looks. Only Vesper's Animus manipulation cues change, so they
  share the player looks (section 5.20).
- **Items and weapon models:** the Living Blade model, the Staff, the coronation sword mesh.
- **Casting animations and sounds.**
- **HutosLib is frozen.** The Tempest's bolt is replaced from Hemomancy's side.
- **Entity casts share the look:** Vesper, the Wills, the Drudges and the Loom echoes send the same cues (section 5.20). No
  Animus look may keep a second drawing for an entity.
- **No mechanic changes:** every number, window, target rule, price and sound above stays. The only `common/` edits are the cue
  swaps, the binding seed bits and the cue-only count on Vesper's `Spec`, all named in this brief. Choosing a cloud's form
  reads only its mode and radius; it adds no field.

## 8. Budget

Each look stays under about 1,500 quads at its peak. Working caps:
- the cloud body, 700 (a Tempest with its lash, 900);
- one bound pair, 160 (a full lattice of eight, 1,280);
- one Effusion cue, 40;
- one shot, 120 (the halo's five with stalks, 600);
- the Tide at stage 3, 1,200;
- the Slab, 600;
- the Pressure rupture, 300.

The four-caster, twelve-body budget scene must hold 100 frames a second with clouds, bindings and tides live.

## 9. Final stills

Recorded by the builder per look, once each look reads (design section 10).
