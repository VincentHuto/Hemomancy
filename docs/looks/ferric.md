# Look brief: Ferric

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the Ferric survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-ferric.md`, `check-ferric.md`) and a fresh read of the code.
This brief is the instructions every builder of a Ferric look follows and the yardstick its reviewer judges by. Where it
and the appendix disagree, this brief wins; section 6 says why for each row. Line numbers are as of 2026-12-07 and may
drift; the named constant or method is the authority.

## 1. Identity and must-not

**Identity (owner, 2026-12-07):** iron that rusts, scales and crusts dry. The old line "filings, lodestone and plate"
stays: rust is added to filings, lodestone and plate, never put in their place (owner, "Calls made after the builder
check"). Ferric is the dry humor (`docs/LORE_REFERENCE.md` 4.2, Siccum): where Animus is wet and alive, Ferric has set.
Blood that a Ferric look uses has gone, or is going, to iron, scale and dried crust.

**Rust (owner):** dark oxblood-brown, the colour of dried blood. Never orange (that is Flammeus). Never copper green or
verdigris (that is Unstained). No bell, brass, bronze, copper or silver anywhere on a Ferric look.

**Must not read as:**
- **Animus blood streams.** A ribbon of red liquid running from hand to target is Animus or plain blood, not Ferric. Wet
  blood appears in a Ferric look only for the moment it sets, or where the mechanic is a wound (section 4).
- **Ductilis glow.** No pale-yellow `NERVE` card (`0xFFE8A0`), no travelling nerve-pulse line, no current. Ferric's
  light is a hard cold steel glint, never a soft warm glow.
- **Thin floating plates.** No plate under 0.06 blocks thick, and no plate hanging in the air beside a body. Iron on a
  body is seated on it (within 0.02 blocks of its surface) or rooted in it with crust; iron in the world is rooted in
  the ground or in flight.
- **Detached constructs beside a caster** (`docs/MANIPULATION_VISUALS.md`): nothing orbits a caster unattached.

**The bar:** the 2026-12-07 waking plates (`ClosingPlatesGeometry`): six tall gunmetal slabs with blood seams folding
round each body on a timeline, then a crush with shards. That is the boldest Ferric look and the one each rebuilt look
is measured against. The woken bed (`LodestoneBedGeometry`), the lodged needles (`LodgedNeedleMarks`) and the
Magnetism blade run (`StrandSchoolGeometry.ironSpikes` with `IronForkGeometry`) are the other finished Ferric looks.
A rebuilt look must read as Ferric beside them and must not copy any of them (each section names what it must differ
from).

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=ferric`, Task G2) stages every Ferric shot the same way. Ferric
is dark iron and dark rust, so it is shot on a pale floor.

- **Floor:** a 24 by 24 pad of `minecraft:smooth_quartz`, so gunmetal and oxblood-brown read against near white.
- **Walls and faces:**
  - Ferric Recoil (bank) and the gouge cut: a `minecraft:smooth_stone` wall 6 wide and 4 tall, 3 blocks ahead of the
    caster.
  - Hematic Hewing: a `minecraft:stone` face 6 wide and 4 tall, 2 blocks ahead.
  - Lode Draw: the same stone face with a lode of 6 `minecraft:iron_ore` blocks running in from the face, the first one
    exposed at eye height.
  - Sanguine Mending's Sculpting: a damaged `minecraft:iron_pickaxe` dropped 2 blocks ahead, and a `minecraft:damaged_anvil`
    3 blocks ahead (separate shots).
  - Item draw: eight dropped `minecraft:cobblestone` stacks scattered 3 to 7 blocks ahead.
- **Time and weather:** day at 6000 and night at 18000, clear weather, no torches or other block light within 16
  blocks. Every shot is taken at both.
- **Target bodies:** husks with no AI (`NoAI`, `Silent`, `PersistenceRequired`, max health 1024 so they survive the
  scene), facing the caster.
  - Default row: three husks at 5 blocks straight ahead, 1.5 blocks apart.
  - Lodestone Collapse: six husks in a ring of radius 5 round the aimed point, 12 blocks ahead.
  - Sanguine Magnetism: four husks at 5 to 7 blocks round the pillar, which is raised 8 blocks ahead.
  - Iron Retort (the reflect moment): one husk at 1.5 blocks; at the armed moment the scene makes it strike the caster
    once on the server (`Mob.doHurtTarget`).
  - Ironhearted (the spend moment): the scene hurts the caster once on the server for 3 with a direct mob attack from
    the husk at 1.5 blocks.
  - Iron Choir: one skeleton with no AI 7 blocks ahead; the scene spawns an arrow owned by it, aimed at the caster's
    chest, every 10 ticks while the choir is held (the intercept moment), and the default husk row is the needle target.
  - Lodestone mark: the default row with Lodestone laid on all three by the scene; one of them also carries 2 lodged
    needles (it must show the needles, not the mark).
- **The caster:** at the pad's centre facing +Z. R casts and Sculptings are cast as a player casts them (the radial
  selection and R, or the held verb in the open grip); moveset looks in the weapon grip with the Living Staff and the
  Cradle Temper set to Ferric. For the Iron Retort reflect, the Ironhearted spend and the Choir intercepts the caster
  is in Survival with full health: a Creative player takes no damage, so the reflect (`ironRetortLanded` needs health
  or absorption damage) and the spend (`onHeartDamage` on `LivingIncomingDamageEvent`) would never fire.
- **Cameras:** first person (the caster's own eyes, looking at the target point), and third person from 8 and from 16
  blocks, 45 degrees off the caster's right, 2 blocks above the caster's eyes, looking at the point between the caster
  and the target. Looks on the caster's own body (Ironhearted, Iron Retort, the Retort guard, Iron Choir) also get a
  third-person shot from the caster's front at 8 blocks, the caster turned to face the camera. First person for those
  is pitched 40 degrees down so the chest is in view.
- **Onlooker:** once the school is built, the volley crown, the Retort guard and Ferric Recoil are taken again from a
  second client (`tools/review/review-onlooker.ps1`, Task F1).
- **Freeze:** one still per look is taken under `/tick freeze`.
- **Budget:** the reviewer flags any look over about 1,500 quads at its peak. The quad counts given below are targets.

Moments to capture are named per look in section 5, in ticks after the cue is first drawn (or after the input, where
said). Still names follow Task G2: `build/looks-review-client/screenshots/ferric/<id>-<moment>-<view>-<light>-<dist>.png`.

## 3. Materials

### What there is today

| Pass | Render type | Shader | Shapes |
| --- | --- | --- | --- |
| Solid iron | `FerricDuctilisRenderTypes.IRON` (`FerricDuctilisRenderTypes.java` line 10: "ferric_plate", solid, writes depth, `POSITION_TEX_COLOR`, the shared `SchoolRenderTypes.Clock` begun by `FerricDuctilisRenderTypes.begin`) | `ShaderInit.MANIPULATION_FERRIC` (`ShaderInit.java` line 174, `thermal("ferric")`), files `assets/hemomancy/shaders/core/world/manipulation_ferric.{json,vsh,fsh}`; noise `noise/value_hash`, `noise/material_noise` | **None read.** `shape` is declared (`manipulation_ferric.fsh` line 12) and never used. Every quad draws the same gunmetal plate: grain, faint scratches, a rust rim at the quad edge, a dark seam down U = 0.5, a wet-blood formation front driven by vertex alpha, and a fixed key light. Every caller writes shape 0. |
| Translucent "blood and field" | `FerricDuctilisRenderTypes.NERVES` (line 11, "ductilis_impulse") through `LuxUmbraBatch.Material.DUCTILIS` (`ThermalRenderTypes.java` line 31) | `ShaderInit.MANIPULATION_DUCTILIS`, `manipulation_ductilis.fsh`: **Ductilis's shader** | 0 nerve line with a travelling pulse, 1 noise mist, 2 jagged arc, 3 point spark, 4 and up blood band. `FerricDuctilisGeometry.ribbon` (line 322) picks 4 for the `BLOOD` tint `0x9C263B`, else 0. |
| Textured fallback | `ManipulationMaterials.FERRIC` (`textures/effect/manipulation/ferric.png`) | vanilla position-tex-colour | Classification and ambient motes only (`ManipulationMotes` FRAGMENT, `0xAB8982`). |

Ferric has no translucent material of its own: every field line, blood ribbon, glow card and spark it draws is on the
Ductilis shader, so Ferric blood and glow look the same as Ductilis's. The plate shader is also the only iron shader in
the mod that ignores `shape`; Saint Hemorath's iron (`HemorathRenderTypes.IRON`, `hemorath_iron.fsh`) is richer, but it
is the Saint's and is not borrowed.

Shared Ferric primitives today: `FerricDuctilisGeometry.plate` (chamfered, riveted), `spike`, `shard`, `field`,
`gather`, `ribbon`, `card`, `quad`; `ForgedNeedleGeometry.flechette`; `LodgedNeedleMarks.shaft`;
`LodestoneBedGeometry.needle` and `burr`; `StrandSchoolGeometry.ironSpikes`. A new look may call any of them; where one
is package-private in `client/render/world`, the builder makes it reachable from `looks/ferric/` without changing what it
draws. That includes the iron render type itself: `FerricDuctilisRenderTypes` and its `IRON` are package-private today
(`FerricDuctilisRenderTypes.java` lines 8 to 10).

### What the school adds (groundwork, before the pilot's first look)

Spec section 4 gives Ferric "rust, scale and dried crust, and its own glow pass". The pieces below are appended in the
groundwork (Task G1) if it has not made them already; otherwise the builder appends them under the build lock at the
start of the Ferric pilot, touching no other line of those files.

1. **A Ferric flow material:** `LuxUmbraBatch.Material.FERRIC` (enum append), mapped in `ThermalRenderTypes.material`
   to `FerricRenderTypes.FLOW` (new holder `client/render/world/looks/ferric/FerricRenderTypes.java`, translucent, built
   once as a static constant with its own `SchoolRenderTypes.Clock`, begun beside the others at
   `ManipulationVisualRenderer` lines 191 to 195, next to `FerricDuctilisRenderTypes.begin`). Shader `ShaderInit.MANIPULATION_FERRIC_FLOW` (one holder and one
   `registerShader` line), files `manipulation_ferric_flow.{json,vsh,fsh}`; the `.vsh` is a copy of
   `manipulation_ferric.vsh` (same shape and seed decode).
2. **New solid shapes on `manipulation_ferric.fsh`.** The whole of today's `main` body moves verbatim into a
   `if (shape < .5) { ... }` branch, so shape 0 draws exactly as it does now for every caller (the waking plates and
   bed, the moveset needles, spikes and prints, the outpouring's iron, the Saint telegraph canvas). A source-contract
   test pins that branch's text against `HEAD`. Because the shader ignores `shape` today, a caller that writes a
   non-zero shape into `FerricDuctilisRenderTypes.IRON` draws the plate now and would stop drawing it after the split.
   Before the split the builder greps every writer of that buffer (`FerricDuctilisRenderTypes.IRON`,
   `OutpouringBrushes.iron`, `TelegraphCanvas.iron()` and every `VertexConsumer iron` parameter in
   `client/render/world` and `client/render/outpouring`) and confirms each writes shape 0; any id found in use is left
   out of the table below and the new shapes take the next free ids. New ids:

| Id | Name | What it draws |
| --- | --- | --- |
| 1 | `RUST_PLATE` | Gunmetal with rust eaten in from the edges and in blooms across the face: matte oxblood-brown patches with darker pitting and a fine flaked boundary where rust meets bare metal; a cold steel highlight survives on the chamfer. Vertex alpha below 1 reveals rust over the face (the formation threshold reused as "how far it has rusted"). Reads as a dark plate with a brown blotched face from 16 blocks. |
| 2 | `SCALE` | Mill scale and shed flakes: a thin flake, near black at its centre, its edge lifted and curled with a single bright rim highlight on one side; good on small quads (0.05 to 0.2 blocks). |
| 3 | `CRUST` | Dried blood crust: matte, no specular, very dark oxblood-brown broken into polygonal cracks (craquelure) that are darker still; a faint lighter dust in the crack edges. For seams, roots, stains on iron and welds. |
| 4 | `LODESTONE` | Magnetite: near black, glassy faceted faces with a hard cold-grey specular on each facet edge and a fine bristle grain; no blue, no green. For the lodestone knot, the pillar courses and the heart's core. |
| 5 | `FILING` | A needle or filing seen along its length (U along the shaft): rusted and matte at the root, darkening to bare iron toward the tip, a bright steel point (the last 15 percent of U) that catches light even when the shaft is small on screen. |

3. **Shapes on the new `manipulation_ferric_flow.fsh`** (a new file, so it has no old ids to keep; ids start at 0):

| Id | Name | What it draws |
| --- | --- | --- |
| 0 | `FIELD_LINE` | A magnetic field line as a band 0.1 to 0.25 blocks wide: a translucent cold-grey sheath (alpha about 0.3) with dark filing beads strung along its centre that creep along U over time. The beads are nearly opaque, so the line reads in daylight as a dotted dark arc, never as a glowing wire. |
| 1 | `RUST_DUST` | Dry rust grit on a card: hard-edged specks thresholded from noise (no soft smoke gradient), oxblood-brown, drifting down and out over time; alpha about 0.5 at the centre, broken edge. |
| 2 | `DRY_SEEP` | Blood drying on a band: a wet dark-red centre line narrowing over time (vertex alpha is the wetness) inside crusted brown edges that crack; for a seam of blood setting between plates or along a channel. |
| 3 | `GLINT` | A hard cold steel glint: a four-point star with a tiny white centre and short sharp rays, no halo larger than the star. Ferric's only light. |
| 4 | `RUST_STAIN` | A flat decal of rust bleeding into a surface: blotchy oxblood-brown, a darker tide line at its edge, broken outline; laid flat on a floor or face. |

All new shader code uses only constructs the existing school shaders already use (`#version 150`, the `noise/`
includes already imported, no new GLSL features), and is proven by a client launch before any look relies on it.

4. **The plain material** for wet blood: `LuxUmbraBatch.Material.PLAIN` from Task G1, with the plain brief's shapes
   `PLAIN_ROPE` (16), `PLAIN_DROP` (17) and `PLAIN_SPLASH` (18) (`docs/looks/plain.md` section 3). Ferric never draws
   blood on `DUCTILIS` or `ANIMUS` once a look is rebuilt.

**Light rule (as the plain brief's):** the Ferric shaders are unlit by the world. Each rebuilt look reads the packed
light at its anchor once a frame and scales the tint of its iron, crust and rust layers by that brightness, never below
0.6, so iron is dark at night and still reads at 16 blocks. `GLINT` is never scaled.

**Invisible casters:** a body-anchored Ferric look hides while its source is invisible, as Riposte does.

## 4. The accent pair, and where blood may show

The Riposte rule's one pair for all schools ends with this pass. Ferric's pair, as vertex tints:

- **Steel `0xCFCBC4`:** the cold highlight: glints, the bright tip of a filing, a plate's chamfer catching light. It is
  a warm-neutral pale grey, never blue-white and never silver.
- **Rust `0x4E2219`:** the depth: crust, stains, rusted roots, the dark of a seam. Dried blood, hue about 11 degrees, low
  value. Never brighter or more saturated than this; anything that drifts toward `0x8A3A12` or brighter is orange and
  is wrong.

Iron and flow bodies take the white tint (`0xFFFFFF`) and let the shader give the colour. The old Ferric tints are
retired in every rebuilt look: `NERVE` `0xFFE8A0` (Ductilis yellow), the field tan `0xBE8C73` (`FerricDuctilisGeometry`
line 249, `ForgedNeedleGeometry` line 24), the generic `CORE` `0xFFD2C4` and `CLOT` `0x7A1020` (the Riposte pair).

**Where plain blood may show (on `Material.PLAIN`, plain accent tints):**
- blood leaving a body for the instant before it sets to iron (a charge drawing blood from the wrist or chest, a bead at
  a root before the iron rises), and never for longer than the look's formation phase;
- a wound: where iron enters or tears out of a body (a reflected lance biting, needles ripped out, a pulled body);
- blood forced out by a crush.

Everywhere else blood has already set: it is `DRY_SEEP`, `CRUST` or `RUST_STAIN`, not liquid. No field line, glint,
rust, iron face or lodestone is ever red.

**A secondary Temper** may show only as one minor accent at its moment, never as the body of the look. Ferric's
secondaries are Animus (needles, Ironhearted, Recoil, Mending), Ductilis (Retort, Magnetism, the constructs, Hewing) and
Lux (Dowsing, Lode Draw). None is required. If used, it is one accent per look, on that school's own material.

## 5. The looks

### 5.0 Cues the looks need (common-side edits, cues only)

No mechanic changes. Every edit below changes only which cue is sent and its payload (form, `count`, life), or removes
a mod-particle send that a new cue replaces (`ItemDrawSculpting` line 81, `GougeCuttingSculpting` line 90, and Iron
Retort's glow motes if 5.2's builder drops them); new constants are cue constants only (`FerricImpactCue`,
`FerricCues`, `LodestoneCollapseRules.PILLAR_CRUSH`). The builder
applies them under the lock and the F4 diff of `common/` must show nothing else: no position, timing, target, damage,
price or sound changes.

**Variants of `FERRIC_IMPACT`, in `count`.** Today every sender uses the six-argument `ManipulationVisuals.burst`, so
`count` is 1. A pure class `common/manipulation/ferric/FerricImpactCue` names the variants and the senders below pass
them with the seven-argument `burst`:

| Count | Variant | Sender (one line each) |
| --- | --- | --- |
| 1 | `PAYOFF` (unchanged senders) | `damage/SchoolCombatEvents.java` line 257 (Lodestone spent), `damage/SchoolReactions.java` line 76 (Ferric reaction; the form is picked at line 102), `item/harbinger/tool/living/LivingFormFinishers.java` line 134 (the Axe's rip; radius carries its size), Vesper's spikes variant (`VesperManipulationCoverage` line 93). No Loom echo sends it once 5.18 lands. |
| 2 | `REFLECT` | `manipulation/ManipulationStatusEvents.java` line 94 (Iron Retort's reflect) |
| 3 | `INTERCEPT` | `manipulation/ferric/IronChoirManip.java` line 81 |
| 4 | `PULL` | `manipulation/ferric/LodestoneCollapseManip.java` line 85 |
| 5 | `ANVIL` | `manipulation/ferric/SanguineMendingSculpting.java` line 184 |
| 6 | `LODE_BREAK` | `manipulation/ferric/LodeDrawSculpting.java` line 175 |

Hematic Hewing's cut is not a `FERRIC_IMPACT` variant: the groundwork already holds it on `FERRIC_LOOK_1`
(`HewingSculpting` line 125 moves to that form, see the next table). Today `FERRIC_IMPACT` is registered in
`FerricLooks` to the groundwork placeholder `LodeDrawLook`; the router `FerricImpactLook` (5.17) takes that
registration over.

**`IRON_CHARGE` count.** Ironhearted and Lodestone Collapse both charge with `IRON_CHARGE`
(`ManipulationVisuals.chargeForm`, line 256), so an onlooker cannot tell them apart. A new
`ManipulationVisuals.chargeVariant(String name)` returns 2 for `lodestone_collapse` and 1 otherwise, and
`ManipulationChargeVisualPacket` line 60 sends it as `count` (today 1). The owner's own preview (renderer lines 262 to
280) keeps the packet's count. A reserved form cannot be used here: the charge path keys on the form name ending in
`_CHARGE` (renderer lines 247 and 258).

**The pillar's crush.** `EntityIronPillar` line 203 sends `LODESTONE_COLLAPSE` with count `1 + random(97)`, the same as
the Collapse itself. It sends `LodestoneCollapseRules.PILLAR_CRUSH + random(97)` instead (a new constant, 128), so count
128 and above is the pillar's crush and below it the Collapse; the seed is `count mod 128`.

**Reserved forms.** Task G1 appended `FERRIC_LOOK_1` to `FERRIC_LOOK_8` and already registers `FERRIC_LOOK_1` to the
placeholder `HematicHewingLook` (Hewing's cut, waiting on its sender; `SchoolLooksTest` pins that `FERRIC_LOOK_1` has a
look that draws in the solid pass). A Ferric class `common/manipulation/ferric/FerricCues` names them:

| Form | Name | Sent from | Payload |
| --- | --- | --- | --- |
| `FERRIC_LOOK_1` | `HEW_CUT` | `HewingSculpting.pulse` (line 125), in place of its `FERRIC_IMPACT` burst | `burst` from the struck block's centre to 0.9 out along the face (0.2 up), radius 1.4 for a face and 0.8 otherwise, life 12 (all as today), count the `StaffMiningRules.HewShape` ordinal, so the look knows tunnel, face or stair |
| `FERRIC_LOOK_2` | `ITEM_DRAW` | `ItemDrawSculpting.pulse`, once a pulse; the glow motes at line 81 are removed | `attached` to the caster: radius the reach, life `CADENCE + 3` (8), count 1 |
| `FERRIC_LOOK_3` | `LODE_SEAM` | `LodeDrawSculpting.pulse` (line 128), for each claimed block | `burst` from the last claimed block's centre to the new one, radius 0.5, life 200 (a draw holds for many 10-tick pulses; a 40-tick seam would leave only the last four pulses' blocks drawn). The look draws a seam only while its block still stands in the client level, so the broken lode clears it |
| `FERRIC_LOOK_4` | `GOUGE_SCORE` | `GougeCuttingSculpting.pulse`, in place of the `bloodCell` particles at line 90 | `burst` from the centre of the last cut cell's face (the session keeps the cell, `LAST`, not a point; the hit point when there is none or it lay on another face) to the hit point, radius 0.3, life 10, count the face's 3D data value |
| `FERRIC_LOOK_5` | `CHOIR_SING` | `IronChoirManip.fireVolleyNeedle`, when a needle is fired | `burst` from the caster's chest (1.1 up) to the target's eyes, life 10 |
| `FERRIC_LOOK_6` | `VOLLEY_LOOSE` | `NeedleVolleySculpting.gesture` (line 202) and `loose` (line 256) | `burst` along the aim, life 8, count the needles loosed. A gesture (burst or Fan) goes from the Staff head (`NeedleFlickStrike.head`, where its needles start, line 219) with radius the burst cone (6) or the Fan arc (50) in degrees; a loose (the held volley or the accent's one needle) goes from the eye, where its needles start (a ring beside the head, `loose` line 273), with radius 0 |
| `FERRIC_LOOK_7` | `CONSTRUCT_RISE` | the Ferric Loom echoes only (5.18) | `burst` at a point, radius the scale, life the echo's, count the `FerricConstructShapes.Kind` ordinal (`PILLAR` 1, `WALL` 2, `SPIKE` 3) |
| `FERRIC_LOOK_8` | `HEART_SPENT` | `IronheartedEvents.absorb` (line 20), when `IronheartedRules.removedIronHeartSlots` is above 0 | `replay` on the player: radius the iron-heart health left, life 14, count the hearts lost |

**Shared-file redirects:** `FerricDuctilisEffects.render` (line 63) draws player constructs through
`FerricDuctilisGeometry.construct`. It calls the Ferric construct looks instead (the pillar 5.7, the rampart 5.9, the spikes 5.10). `SchoolStateVisuals`
line 79 calls the new Lodestone mark look (5.16). `STRAND_ACCENT` is one form for every school's accents, so
`SchoolLooks` cannot key the volley on it: `StrandRenderer.drawAccent` (line 365) calls `NeedleVolleyLook` for a decoded
`Accent.VOLLEY` in place of `volley`, in both passes (today it returns in the solid pass, and the new crown is solid
iron; `STRAND_ACCENT` already draws in the solid pass, `drawsSolid` line 1013). The volley accent is sent only by
`NeedleVolleySculpting.show`, always with a Ferric primary. If Task G1's dispatch already routes these, nothing more
is needed.

### Conventions for every look

Classes named `<Name>Look` live in `client/render/world/looks/ferric/` and register through `FerricLooks` (Task G1).
Each keeps its timing in a pure rules class beside it, with no Minecraft types, covered by a JVM test, and gets a
source-contract test of its hook. Every look draws back to front, ends by fraying (rust and scale falling away, never a
pop), takes time from `AnimationTime`, freezes under `/tick freeze`, draws iron only in the solid pass and flow only in
the translucent pass, and multiplies every size by the body's scale. Old drawings are stored in
`removed_assets/2026-12-07-manipulation-looks/` with a manifest line.

Order: the pilot (spec section 8: Ironhearted, Iron Retort's R cast, Iron Choir) first, then the rest in wave 2.

### 5.1 Ironhearted (`ironhearted`, R cast, charged, then a held state; PILOT)

**Moments, from the code:**
- **Charge:** 40 ticks (`IronheartedRules.IRON_HEART_CHARGE_TICKS`, line 12); a release short of full is refused, and
  so is a cast while the hearts are already full (`IronheartedManip.canPerformAction`, line 27). The cue is `IRON_CHARGE` count 1, resent at most every 4 ticks with a
  10-tick life, radius the progress 0 to 1 (`ManipulationChargeVisualPacket` line 60), drawn 1.1 blocks ahead of the
  eyes along the aim (`ChargeVisualGeometry` line 11).
- **Release:** adds 4 health of iron hearts a full cast (`IRON_HEART_HEALTH_PER_CAST`, line 9) up to 10 plus the scar
  bonus (line 8, `maxIronHeartHealth`), for 12,000 ticks (line 11) (`IronheartedManip` lines 56 to 60). The held cue is
  `IRON_HEART` attached to the player, radius the iron-heart health (two health a heart), life the ticks left
  (`ManipulationReactiveEvents.syncHearts`, line 255); it is anchored on the chest by `IronHeartAttachment` today.
- **Hold:** the hearts beat on the HUD 4 ticks in every 20 (`IronheartedRules.ironHeartPulse`, line 36).
- **Contact:** a hit is absorbed by the hearts before health (`IronheartedEvents.absorb` line 20, called at
  `ManipulationReactiveEvents` line 247), and the cue is resent with less health (line 249). The resend refreshes the
  live cue in place (an entity-attached cue is keyed, `ManipulationVisualRenderer.accept` lines 64 to 77), so the seat
  does not replay on a hit. With the new cue, each hit that takes whole hearts sends `HEART_SPENT` (`FERRIC_LOOK_8`,
  section 5.0's table).
- **End:** health 0 or expiry clears the hearts (`IronheartedEvents` line 37) and the cue is resent with life 0; it
  retires over 8 ticks.

**Today:** `FerricDuctilisGeometry` lines 51 to 64: three plates 0.11 wide and one 0.026-wide ribbon at the chest, the
same three plates at the charge focus. Nothing reads at 16 blocks (`visceral-roster-iron_heart-16`: a speck).

**Must become:** The charge draws blood out of the sternum in three plain-blood ropes into a fist-sized heart 1.1 blocks
ahead, which sets into iron from the bottom up (two `LODESTONE` lobes and a short aorta stub of `RUST_PLATE`, about 0.3
blocks tall) and, once full, thuds every 20 ticks with a steel glint. The ropes dry from the heart end back toward the
chest as the fill rises (`DRY_SEEP`, then gone), so wet blood shows only where the iron has not yet set and no wet rope
is left at full charge (section 4). On release the heart drives back into the
sternum (ticks 0 to 3) and a breastplate of overlapping iron lames seats over the chest course by course from the
sternum outward (ticks 3 to 10): one lame per heart stored, each 0.06 thick, curved to the torso and edged in crust,
with the heart's `LODESTONE` boss at the centre that swells for the 4 beat ticks of every 20. While held, rust creeps
over the lames (`RUST_PLATE` alpha falls from 1 to 0.4 over the first 2,400 ticks), so a long-worn heart looks old. At
16 blocks it reads as a dark iron cuirass with a pale steel rim covering the chest from shoulder to shoulder, a
silhouette change on the body, not a speck.

**Spend (`HEART_SPENT`, 14 ticks):** the outermost lame cracks along a crust seam (0 to 2), snaps away and falls
tumbling, shedding `SCALE` flakes and `RUST_DUST` to the feet (2 to 14). The refreshed `IRON_HEART` then draws one lame
fewer. **End:** every lame rusts through and crumbles down the body over the 8-tick residue.

**First person:** the lames within 0.5 blocks of the camera are skipped; the charge heart at its focus is drawn. About
250 quads at peak.

**Must differ from:** the waking plates (no tall slabs closing; these are seated on the wearer's own chest) and the
Retort (5.2), which is scale mail over the whole torso.

**Replaces:** `FerricDuctilisGeometry` cases `IRON_HEART` and `IRON_CHARGE` (count 1). `IronHeartAttachment` stays as the
anchor if the look wants it. Classes: `IronheartedLook` (`IRON_HEART`; the groundwork class, today registered for both
`IRON_HEART` and `IRON_CHARGE`), new `IronChargeLook` (`IRON_CHARGE`, routing count 1 here and count 2 to 5.12), new
`HeartSpentLook` (`FERRIC_LOOK_8`).

**Stills:** `charge-half` (tick 20 of the hold), `charge-full` (tick 44), `seat` (6 after release), `held` (40 after),
`spent` (4 after the hit), all in both views, day and night, 8 and 16 blocks, and the front shot.

### 5.2 Iron Retort, R cast (`iron_retort`, R cast and status; PILOT)

**Moments, from the code:**
- **Release:** the cast gives `iron_retort` for 60 ticks (`IronRetortManip.DURATION_TICKS`, line 22;
  `ManipulationStatusRules.IRON_RETORT_TICKS` line 21). The `RETORT` cue is attached to the bearer with life 60
  (`IronRetortManip` line 35); every entity that gains the effect (a Will, a Drudge, Vesper) gets the same cue through
  `FerricDuctilisStatusVisuals.added` and late observers through `tracking`.
- **Hold:** armed for up to 60 ticks. A direct melee hit lands at half (`IRON_RETORT_DAMAGE_MULTIPLIER`,
  `ManipulationStatusEvents` line 72).
- **Contact:** the first direct melee hit that lands is reflected for 4 (`IRON_RETORT_DAMAGE`): the effect is removed
  (line 84), which retires `RETORT` over 8 ticks, and a 14-tick burst goes from the bearer's chest (0.6 of its height)
  to the attacker's (line 94), now `FERRIC_IMPACT` `REFLECT`.
- **End:** with no hit, the effect expires at 60 and the cue retires.

**Today:** `FerricDuctilisGeometry` lines 75 to 80: three flat plates 0.32 by 0.52 hanging off the chest on body yaw;
the reflect is the generic flying plate (`FERRIC_IMPACT`, lines 81 to 93) with four 0.022 blood ribbons. Glow motes from
`IronRetortManip` line 37 and `ManipulationStatusEvents.sendIronRetortParticles`.

**Must become:** On cast, blood beads out over the torso and upper arms (plain drops, ticks 0 to 2) and sets into
lamellar scale mail (ticks 2 to 4): rows of overlapping `SCALE` plates about 0.12 by 0.16, seated on the body and
raised 25 degrees like hackles, with a ridge of eight longer `FILING` bristles (0.3 long) along the shoulders. Armed,
the scales rise and settle on a 10-tick breath and their edges darken with crust. On the reflect, the scales on the
struck side slam flat (0 to 1), a lance of iron (`FILING`, 0.08 wide) shoots from the chest into the attacker's chest
(1 to 3), bites with a plain-blood splash at the attacker's end and a `CRUST` splash on its hide (3 to 6), then
shatters into `SCALE` flakes and `RUST_DUST` that fall (6 to 14) while the mail sheds as flakes. At 16 blocks it reads
as a bristled dark hide over the whole upper body, and the reflect as a straight iron bar between two bodies.

**Entity bearers:** sized from the bearer's box, so a Drudge or a Will wears it too. **Expiry:** the scales slough off as
rust flakes over the 8-tick exit. About 400 quads armed, 600 at the reflect.

**Must differ from:** the Retort guard's collar (5.6: spine buds aimed at strikers, chest and shoulders only) and
Ironhearted's breastplate (front only, lames).

**Replaces:** `FerricDuctilisGeometry` case `RETORT`; the `FERRIC_IMPACT` drawing for this moment. The glow motes may
stay as accents; the builder removes them if they wash the stills. New classes: `IronRetortLook` (`RETORT`),
`RetortReflectLook` (`FERRIC_IMPACT` count 2).

**Stills:** `cast` (tick 3), `armed` (30), `reflect-bite` (4 after the strike), `reflect-shed` (10 after), front shot
at `armed`.

### 5.3 Iron Choir (`iron_choir`, R cast, continuous; PILOT)

**Moments, from the code:**
- **Release and each pulse:** the channel pulses every 20 ticks (`ManipulationChannelManager.PULSE_TICKS`, line 21). Each
  pulse (`IronChoirManip.getAction`) gives 25 ticks of Resistance (line 43), sets three intercepts (line 44), fires one
  forged needle at the nearest visible hostile within 10 blocks (line 45, `VOLLEY_RANGE` line 29), and sends `CHOIR`
  attached, radius 5, life 25, count the intercepts left (line 47). With the new cue, the fired needle sends
  `CHOIR_SING`.
- **Hold:** every tick (`tickContinuousAction`), hostile projectiles within 5 blocks (line 77) are struck down, nearest
  first, while intercepts last: a 12-tick `FERRIC_IMPACT` (now `INTERCEPT`) from the chest (1.1 up) to the projectile
  (line 81), 4 damage to its owner, and `CHOIR` is resent with the count one lower (line 89).
- **All three spent:** a `CHOIR` resend with count 0 retires the cue (`ManipulationVisualRenderer.emptyCount`, lines 90
  to 93), and the next pulse's count-3 cue opens a fresh one, born anew.
- **End:** letting go retires `CHOIR` (`ManipulationVisuals.endChannel`, line 278).
- **Vesper:** his boss variant sends one `CHOIR` burst at the player's middle, radius 3, life 24, no entity
  (`VesperManipulationCaster` line 55).

**Today:** `FerricDuctilisGeometry` lines 65 to 74: up to three boxes of riveted plates orbiting the body at 1.05
blocks: detached plates round a caster, a box at play distance (`visceral-roster-choir-16`). Nothing sings or tethers.

**Must become:** Three iron reeds rise out of the caster's back between the shoulder blades (ticks 0 to 6): tall
hollow-mouthed spines like organ pipes, 0.6 to 0.9 blocks above the shoulders, rooted in a `CRUST` knot on the spine and
riveted to it, `RUST_PLATE` at the root and `FILING` steel at the mouth, one reed for each intercept left. They thrum: a
steady shiver of a few hundredths of a block that spikes on every event. On `CHOIR_SING` all reeds shiver hard (0 to
4), the reed nearest the target's bearing puffs `RUST_DUST` from its mouth, and a `FIELD_LINE` runs from that mouth
along the needle's path for 6 ticks. On an intercept, the nearest reed fires a dart (`FILING`) from its mouth to the
projectile (0 to 2), strikes with a `GLINT` and `SCALE` flakes (2 to 3), and the spent reed cracks and crumbles to its
root (3 to 12); at the next pulse it regrows from a plain-blood bead at the root (0 to 2, iron rising 2 to 6). When the
third is spent the cue retires, so the last reed crumbles in the 8-tick residue and the next pulse plays the full rise
(0 to 6) on a new cue rather than a regrow. At 16
blocks it reads as three dark vertical spires above the shoulders whose number visibly drops as shots are taken down.

**Vesper's burst (no entity):** the reeds rise from the ground at the point instead, and fold inward and crumble over
its 24 ticks. **End:** the reeds rust and crumble to their roots over the 8-tick residue. About 300 quads at peak.

**Must differ from:** wings (the reeds are vertical, close together, no lateral span), Hemorath's spikes (no ground
eruption on the player's cast), the Retort's bristles (5.2).

**Replaces:** `FerricDuctilisGeometry` case `CHOIR` (the `CHOIR` half of the `CHOIR, WARD` case at `ManipulationSignatureEffects` line 87 is dead code, since
`FerricDuctilisGeometry` claims `CHOIR` first; the builder drops `CHOIR` from that case and leaves `WARD`, an RV-23
basic, exactly as it is); the `FERRIC_IMPACT` drawing for intercepts. New classes: `IronChoirLook` (`CHOIR`), `ChoirInterceptLook`
(`FERRIC_IMPACT` count 3), `ChoirSingLook` (`FERRIC_LOOK_5`).

**Stills:** `open` (tick 6), `sing` (2 after a pulse), `intercept` (2 after an arrow is struck), `two-left`, front shot
and back shot at `open`.

### 5.4 Blood Needle, R casts (`blood_needle`, `blood_needle_fan`, `blood_needle_lance`; R casts, charged; wave 2)

The family counts as one look.

**Moments, from the code:**
- **Charge:** 20 ticks (`BloodNeedleManip.CHARGE_TICKS`, line 20), the Lance 30 and full only (line 49 and
  `canPerformAction`). Cues `NEEDLE_CHARGE`, `FAN_CHARGE`, `LANCE_CHARGE` (`ManipulationVisuals.chargeForm`), radius the
  progress.
- **Release:** the plain volley looses ceil(10 to 20 times the charge) needles at 4 to 8 speed and up to 20 degrees
  spread (line 63); the Fan ceil(24 times the charge) at 6 speed over 22 degrees (line 61); the Lance three piercing
  needles at 8 speed (lines 81 to 82). Each is a forged `BloodNeedleEntity`.
- **Travel:** arrow flight, drawn every frame by `BloodProjectileEffects` (iron in the solid pass, lines 182 to 193; wake
  in the flow pass, line 153).
- **Contact:** a body takes at most one lodged needle a volley (`LodgedNeedles.tag`); lodged needles are
  `LodgedNeedleMarks` (at the bar, not rebuilt).

**Today:** `ForgedNeedleGeometry.charge` (lines 118 to 167) forges 4, 7 or 3 flechettes from blood ribbons at the
focus, with tan field lines 0.016 wide at full charge; flight is a flechette 0.8 long and 0.032 wide with a 0.02 blood
wake and a pale glint. Tiny at roster distance (`visceral-roster-needle_charge-26`: a few dark diamonds).

**Must become:** The charge keeps its forge but reads at 16 blocks: filings (`FILING`, 0.15 long) bristle out of the
bundle itself, rooted in it like filings on a magnet's pole (never a loose ring floating round it), splayed wide at the
start and drawn in tight as it fills; wide `FIELD_LINE` bands (0.12) curl in from the forearm, and
each hardened needle gets a `GLINT` at its point. The blood drawn to it is plain and only until each needle hardens. In
flight each needle is half again as wide (0.048, the Lance 0.068) with a short `RUST_DUST` trail (0.12 wide, 6 samples)
in place of the blood wake and a `GLINT` at the point, so a volley reads as a spray of dark darts with bright points.

**Note:** the flight change reaches every forged needle: the flick, the burst and fan releases, the volley, the choir's
needle, and Will, Drudge and Vesper needle casts. The flick's forge at the Staff head (`NeedleFlickGeometry`) is not
changed.

**Must differ from:** the volley crown (5.5) and the lodged needles (no change to them).

**Replaces:** `ForgedNeedleGeometry.charge`, `flightIron`, `flightFlow` (the flechette builder stays). New classes:
`NeedleChargeLook` (the three charge forms), `ForgedNeedleFlightLook` (called from `BloodProjectileEffects` lines 153 and
193). Also set `ManipulationMaterials.forForm` for the three charge forms to `FERRIC` (they are classed `ANIMUS` today).

**Stills:** `charge-half`, `charge-full`, `flight` (3 after release), for each of the three forms.

### 5.5 Blood Needle, held volley (`blood_needle#heavy`, moveset heavy, including the Lance hold; wave 2)

**Moments, from the code:**
- **Hold:** the first needle forms at tick 6 (the quick-release window, `MovesetTuning.DEFAULT` `quickReleaseTicks` 6),
  then one every 10 ticks (`NeedleVolleyGestureRules.HOLD_CADENCE`, line 32) up to 6 (`MAX_NEEDLES`, line 33), the sixth
  at tick 56. Each sends the keyed `STRAND_ACCENT` attached to the caster, radius the needles hovering, count the
  encoded accent (`StrandCue.encodeAccent(VOLLEY, FERRIC, ANIMUS)`), life 18 (`CUE_TICKS`, line 81; `show`, lines 155,
  159 and 170); `StrandRenderer.volley` reads the needle count from the radius.
- **Release:** inside 6 ticks, the burst (5 needles, 6 degree cone, line 21) or the chosen Fan (7 over 50 degrees,
  line 25), on a 40-tick cooldown (line 29). Past it, every hovering needle is loosed and homes for up to 40 ticks
  (`HOMING_TICKS` line 66; cone 8, range 24, turn 6 a tick, line 44); a full Lance volley pins. The burst and Fan
  leave the Staff head; the loosed volley leaves a small ring beside the eye (`loose`, line 273). Both now send
  `VOLLEY_LOOSE`.
- **Accent:** the attack button looses one needle early (`accent`, line 166, through `loose`).

**Today:** `StrandRenderer.volley` (lines 457 to 491) draws each hovering needle as translucent ribbons 0.04 wide on the
Ductilis shader, in a crown ahead of the face: glass-thin (grade C, `moveset-8-ferric-needle-volley-gathered`). The
releases have no look of their own.

**Must become:** Each hovering needle is solid iron in the solid pass (`ForgedNeedleGeometry.flechette`, 0.8 long and
0.05 wide, the Lance 1.4 and barbed), held point-forward in the same crown, each tied back to the Staff head by a thin
`FIELD_LINE` (0.1, the shape's narrowest; section 3) whose beads creep toward the head; a forming needle condenses from a plain-blood bead in 4 ticks.
`VOLLEY_LOOSE` blows a ring of filings and `RUST_DUST` out of its origin (the Staff head for a gesture, the crown
beside the eye for a loose) along the aim with a `GLINT` per needle (0 to 8). At 16 blocks the crown reads as a dark
ring of iron spokes round the caster's head.

**Must differ from:** the R cast's charge (5.4: a bundle at the hand) and the flick (`NeedleFlickGeometry`: one needle at
the head).

**Replaces:** `StrandRenderer.volley`. New classes: `NeedleVolleyLook` (called from `StrandRenderer.drawAccent` for
`Accent.VOLLEY`, in both passes; see 5.0), `VolleyLooseLook` (`FERRIC_LOOK_6`).

**Stills:** `two` (tick 20), `six` (60), `loose` (2 after release), `burst` (2 after a quick release); onlooker.

### 5.6 Iron Retort, guard (`iron_retort#guard`, moveset guard; wave 2)

**Moments, from the code:** raise 0 to 4 (`IronRetortGuardRules.RAISE_TICKS`, line 25), held while refreshed each pulse
(10-tick cadence, `IronRetortGuardSculpting` lines 82 to 89); a turned melee hit 0 to 6 (`TURN_TICKS`), a repel at the
cap 0 to 8 (`REPEL_TICKS`) with `RETORT_REPEL` at the striker (`IronRetortGuard` lines 98 and 130 to 132); lowered 0 to 6
(`LOWER_TICKS`, count 3). Raised only on a creature within 6 blocks (line 10); spines aim at needled strikers within 4.

**Today:** `IronRetortGuardGeometry`: nine buds 0.2 long and 0.055 wide, spines 0.3 plus 0.14 a needle, 0.045 wide; the
collar is almost invisible at play distance (`moveset-19-ferric-retort-raised`).

**Must become:** The same timeline and the same collar, made bold: buds 0.38 long and 0.09 wide in `FILING` (rusted
root, steel tip), seated on a `CRUST` band that crosses the chest and both shoulders so nothing floats; spines 0.5 plus
0.2 a needle and 0.07 wide; the turned-hit spine fires as a `FILING` streak with a `GLINT`, and the regrowing bud
condenses from crust, not blood. The lowered spines rust through from the root and fall as `SCALE` flakes and
`RUST_DUST` over the 6 lowering ticks (no wet blood: lowering is neither a formation nor a wound, section 4). At 16
blocks it reads as a spiked dark collar standing off the chest and shoulders.

**Must differ from:** the Retort R cast's scale mail (5.2).

**Replaces:** the drawing in `IronRetortGuardGeometry` (its `observe` timing state is kept). New class:
`RetortGuardLook` (`RETORT_GUARD`, `RETORT_REPEL`).

**Stills:** `raised` (tick 6), `turn` (3 after a hit), `repel` (4 after), `lowered` (3 after release); onlooker.

### 5.7 Sanguine Magnetism, R cast (`sanguine_magnetism`, R cast; wave 2)

**Moments, from the code:**
- **Release:** a pillar is raised up to 18 blocks off (`SanguineMagnetismManip` lines 22 and 45), lasting 120 ticks
  (`DURATION_TICKS` line 23). The heavy's quick release raises the same pillar (`FerricRunRules.PILLAR_TICKS` 120).
- **Hold:** every tick it pulls valid targets within 8 blocks (`EntityIronPillar.MAGNETIC_RADIUS`, line 29) toward a
  point 0.45 of its height up; needled bodies drawn in are pinned (`pullTowardPillar`). The player's pillar is drawn
  from the entity by `FerricDuctilisGeometry.construct` (formation over ticks 0 to 8, fade over the last 9, lines 196 to
  197). A non-player pillar (Will, Drudge, Vesper) instead sends `MAGNET` every 20 ticks with radius 8 (line 81).
- **End:** at expiry (line 100), every body it pulled within 3 blocks is crushed for 4 (6 on Lodestone)
  (`onExpire`), with a `LODESTONE_COLLAPSE` burst, radius 3, life 30 (line 203), now count 128 and up.

**Today:** the pillar reads boldly (four plate courses, a three-spike crown,
`moveset-17-ferric-pillar-pin`); the field is ten radial ribbons 0.023 wide on the Ductilis shader (line 244) that do
not show (`visceral-roster-magnet-16`); the crush borrows the Collapse.

**Must become:** The pillar keeps its courses and crown but becomes a lodestone: the course faces draw `LODESTONE`, the
joints between them `CRUST`, and rust stains bleed out from its foot (`RUST_STAIN`, radius 1.5). The field is drawn as a
bar magnet's: twelve `FIELD_LINE` arcs 0.15 wide that rise off the ground at the field's edge and curve in to the crown,
their beads creeping inward, with a scatter of filings (`LodestoneBedGeometry.needle`, 0.15 to 0.25 long) standing on
the ground along each arc and leaning toward the pillar. The crush (count 128 and up) clamps: each course's plates snap
in to the axis (0 to 3), filings are slapped flat in a ring (3 to 6) and plain blood is forced out from the crushed
bodies' side, then the rust ring fades (6 to 30). At 16 blocks the field reads as a dotted dark web on the floor
converging on a black pillar.

**Non-player pillars and the echo:** `MAGNET` draws the same field at its source (the entity path draws the field only
for player pillars; non-player pillars keep their entity renderer, which is a model and out of scope).

**Must differ from:** the woken bed (filings standing in a pool, no pillar) and the Collapse (5.12).

**Replaces:** `FerricDuctilisGeometry.construct` case `PILLAR` and `field`; case `MAGNET`; the `LODESTONE_COLLAPSE`
drawing for count 128 and up. New classes: `MagnetPillarLook` (entity and `CONSTRUCT_RISE` with Kind `PILLAR`),
`MagnetFieldLook` (`MAGNET`), `PillarCrushLook`.

**Stills:** `rise` (tick 4), `field` (40), `crush` (3 after expiry).

### 5.8 Sanguine Magnetism, item draw (`sanguine_magnetism#absorption`, held Sculpting; wave 2)

**Moments, from the code:** a pulse every 5 ticks (`ItemDrawSculpting.CADENCE`, line 37) at 2 mL; every dropped item
within the reach (twice the verb's) is set sliding at 0.3 blocks a tick toward a point 0.4 above the caster's feet,
once a pulse (times the pulse's work share, doubled over a wet floor pool or a lit pulling gouge, lines 76 to 78), and
is picked up within 1.4. The new cue `ITEM_DRAW` is attached to the caster each pulse (life 8, refreshed in place).

**Today:** one red glow mote on an item now and then (`ItemDrawSculpting` line 81). No geometry.

**Must become:** While the cue lives, the client finds the dropped items within its radius of the caster and draws a
`FIELD_LINE` (0.1 wide) from each item to the caster's palm, beads creeping toward the hand, and a crust of filings
standing on each item as it slides (four small `FILING` needles leaning toward the palm). At the palm, a small knot of
`LODESTONE` sits in the hand. At 16 blocks it reads as dark dotted lines converging on the hand from the floor.

**Replaces:** the glow motes. New class: `ItemDrawLook` (`FERRIC_LOOK_2`).

**Stills:** `draw` (pulse 2), in both views.

### 5.9 Ferric Rampart (`ferric_rampart`, family form and R cast; wave 2)

**Moments, from the code:** placed up to 18 blocks off (`FerricBarrierManip` lines 36 and 44), a wall 5 wide and 3 tall
(`FerricConstructShapes.bounds`), lasting 200 ticks (`RAMPART_DURATION_TICKS`); formation over 8 ticks, fade over the
last 9, shatter as it fails (`FerricDuctilisGeometry.construct` lines 196 to 205). A `SEGMENT` is one block of the same
wall.

**Today:** fifteen riveted plates rising wet, a blood gather of six `BLOOD` ribbons on the Ductilis shader while forming
or failing, no seam between the plates once standing.

**Must become:** Plain blood wells up along a line on the ground under the wall (ticks 0 to 3) and the plates stack up
course by course out of it (0 to 8), each joint welded with a `CRUST` seam and a `DRY_SEEP` run that dries over 40 ticks.
While it stands, rust spreads over the faces (`RUST_PLATE`, alpha falling from 1 to 0.3 over the 200 ticks), so an old
wall looks old. Failing, the plates tumble apart as today and break into `SCALE` chips and `RUST_DUST`. At 16 blocks:
a dark riveted wall with brown weld lines and a blotched face.

**Must differ from:** the waking plates (they fold round a body; this is a straight wall).

**Replaces:** `FerricDuctilisGeometry.construct` cases `WALL`, `SEGMENT` and their `gather`. New class: `FerricRampartLook`.

**Stills:** `rise` (4), `stand` (100), `fail` (4 before expiry).

### 5.10 Ferric Spikes (`ferric_spikes`, family form and R cast; wave 2)

**Moments, from the code:** five blades across the aim line (`FerricPlacement.aimed`, the `SPIKE` branch), each 1.5
tall, lasting 120 ticks (`SPIKES_DURATION_TICKS`); a body touching a blade is hurt at most once every 10 ticks
(`FerricConstructShapes.canContact`, `FerricContacts`). Each blade is its own `EntityIronSpike`, all five spawned on
the same tick (`FerricBarrierManip.getAction`), and each is drawn alone by `construct`: no blade knows its place in the
row. Every blade can hurt from its first tick.

**Today:** one four-sided spike per blade (`FerricDuctilisGeometry.spike`) with a small gather; it only dissolves.

**Must become:** The ground cracks under each blade in a `CRUST` seam that runs across the line (0 to 2), then the
blades drive up with a 10 percent overshoot (2 to 7), each starting up to 2 ticks late by its seed so the row reads as
a ragged eruption (no later than today's 8-tick formation, since a blade already hurts from its first tick): broad
shark-tooth blades of `RUST_PLATE` with a `FILING`
steel edge, each rooted in a crust collar and a `RUST_STAIN`. While they stand, rust climbs each blade from the root. At
the end they shear at the root and topple, breaking into `SCALE` chips. At 16 blocks: a palisade of five dark leaning
teeth.

**Must differ from:** the Magnetism run's eruption (a ring of leaning spikes under a body), which is at the bar.

**Replaces:** `FerricDuctilisGeometry.construct` case `SPIKE`. New class: `FerricSpikesLook`.

**Stills:** `erupt` (4), `stand` (60), `shear` (4 before expiry).

### 5.11 Ferric Recoil (`ferric_recoil`, moveset movement; wave 2; verify first)

**Moments, from the code:** the movement key's press shoves off a needled body within 8 blocks or kicks off a face
within 4 (`FerricRecoilRules` lines 32 to 34), 16-tick cooldown (line 49); the look is a `FERRIC_RECOIL` burst: strike 0
to 2, push 2 to 6, fray 6 to 14 (line 52).

**Today:** `FerricRecoilGeometry`: a print of nine plates (scaled 1.5 since the last stills), a blood ribbon 0.24 wide
on the Ductilis shader. The only stills (`moveset-25-ferric-recoil-bank`, 2026-11-26) predate that fix.

**Verify first:** the builder takes a fresh still of the bank shot at 8 and 16 blocks before writing anything. If the
print reads as iron plates, the print is kept and only the ribbon below is rebuilt; this is recorded here.

**The ribbon, in every case:** today it is a 0.24-wide wet blood band on Ductilis's shader for all 14 ticks, which is
both Ferric blood on Ductilis's material (section 3) and a red liquid rope from a face to a body (section 1). It moves
off `DUCTILIS`: wet plain blood (`PLAIN_ROPE`, same width) only for the strike (0 to 2), drying as it stretches through
the push (`DRY_SEEP` narrowing, 2 to 6) and cracking into `SCALE` flakes as it parts in the fray (6 to 14).

**Must become (if the print does not read):** the print draws `RUST_PLATE` plates seated flat on the face with a `CRUST`
outline, and the crack throws `SCALE` chips and a puff of `RUST_DUST` off the face. At 16 blocks: a dark star of plates
on the wall with a cord to the caster's soles that goes from red to brown as they part.

**Replaces:** the drawing in `FerricRecoilGeometry`. New class: `FerricRecoilLook`.

**Stills:** `strike` (1), `push` (4), `fray` (10), for the wall bank and the needled-body shove; onlooker.

### 5.12 Lodestone Collapse (`lodestone_collapse`, R cast, charged; wave 2)

**Moments, from the code:**
- **Charge:** 70 ticks (`LodestoneCollapseManip.CHARGE_TICKS`, line 33), `IRON_CHARGE` count 2.
- **Release:** at a point up to 16 blocks along the look, radius 3 to 7 by charge (lines 35 to 36, 63), damage applied
  at once; a `LODESTONE_COLLAPSE` burst, life 30 (line 69); phases field 0 to 5, draw 5 to 13, crush 13 to 17, sink 17 to
  30 (`LodestoneCollapseRules` `FIELD_END`, `DRAW_END`, `CRUSH_END`, `VISUAL_TICKS`), ten shards (`SHARDS`).
- **Contact:** each body caught is pulled in, its needles spent, and gets a 14-tick burst from its middle to the point
  (line 85), now `FERRIC_IMPACT` `PULL`.
- **Vesper:** his variant sends the burst at the player with life 18 (`VesperManipulationCaster` line 68); the look
  scales its phases by `ticks / VISUAL_TICKS` so a short cue plays the whole story faster.

**Today:** `LodestoneCollapseGeometry` (95 lines): shards spiral in, knot, flash, sink; it reads as a few small shards
and dots at roster distance. The charge is Ironhearted's three plates.

**Must become:** A Perfectus at the scale of its radius. Field (0 to 5): the ground inside the radius rusts outward from
the point (`RUST_STAIN`, growing to the full radius) and twelve `FIELD_LINE` arcs rise at the rim and bend in. Draw (5 to
13): a black `LODESTONE` knot grows at the point from 0.3 to 0.9 blocks while the ten shards (`SHARDS`, flown by
`LodestoneCollapseRules.draw`; `RUST_PLATE`, 0.3 to 0.5 blocks, scaled with the radius) tear up out of the rusted ground
along the spiral and fly in. Crush (13 to 17): the knot clenches with the rules' 1.25 overshoot, ragged `CRUST`
splashes are thrown out across the stain (broken fingers, never a closed ring: it is dried blood) and every shard's
`GLINT` flares once. Sink (17
to 30): the knot sinks into a crusted crater stain that fades. The `PULL` burst runs a `FIELD_LINE` from the point into
the body, with plain blood beading out where it enters and one shard torn from the body flying in. The charge draws a
smaller knot before the chest with field lines curling in from both forearms and filings standing round the caster's
feet, leaning toward the aim. At 16 blocks: a rust-brown disc the size of the radius with a black knot at its centre and
shards in the air.

**Must differ from:** the pillar's crush (5.7) and the woken bed.

**Replaces:** `LodestoneCollapseGeometry` (its rules class stays); the `IRON_CHARGE` drawing for count 2; the
`FERRIC_IMPACT` drawing for pulls. New classes: `LodestoneCollapseLook`, `CollapseChargeLook` (routed from
`IronChargeLook`), `CollapsePullLook` (`FERRIC_IMPACT` count 4). About 900 quads at peak at radius 7.

**Stills:** `charge-full` (tick 74), `field` (3), `draw` (10), `crush` (15), `sink` (24), at radius 3 and at radius 7.

### 5.13 Sanguine Mending, held Sculpting (`sanguine_mending#projection`, held Sculpting; wave 2)

**Moments, from the code:** a pulse every 10 ticks (`SanguineMendingSculpting.CADENCE`, line 50) at 20 mL: a dropped
tool regains 10 durability, a construct heals 3, an anvil counts a pulse (line 162 on). Each pulse sends a plain-blood
stream from the hand (`BloodFlowVisuals` `LIVING`, line 196: blood, out of this brief) and a `FERRIC_CONJURE` burst at the
work, radius 0.45, life 14 (line 197). Every eighth pulse on an anvil mends it a stage and sends `FERRIC_IMPACT`, life
16 (line 184), now `ANVIL`.

**Today:** `FerricDuctilisGeometry` case `FERRIC_CONJURE` (lines 94 to 109): four blood ribbons, a pale-yellow
`NERVE` card and three small plates at the point: Ductilis glow on a Ferric look.

**Must become:** At the work, rust flakes lift off its surface and drift up (`SCALE`, 0 to 5), the blood arriving from
the stream spreads into the cracks as a `DRY_SEEP` film, and three small patches of bright iron set over it with a
`GLINT` each (5 to 10), their edges crusting (10 to 14). The `ANVIL` burst sheds a ring of rust scale off the anvil's
top and runs a `GLINT` across the face (0 to 16). At 16 blocks: a brown puff rising off the work and a steel flash.

**Note:** `FERRIC_CONJURE` is also sent by the Loom echoes and by Vesper's rampart variant (5.18).

**Replaces:** `FerricDuctilisGeometry` case `FERRIC_CONJURE`. New classes: `MendingSetLook` (`FERRIC_CONJURE`),
`MendAnvilLook` (`FERRIC_IMPACT` count 5).

**Stills:** `set` (7), on the pickaxe and on the anvil; `anvil-stage` (4 after the eighth pulse).

### 5.14 Lode Draw (`lode_draw`, held Sculpting; wave 2)

**Moments, from the code:** a pulse every 10 ticks (`StaffMiningRules.LODE_CADENCE`, line 17) crawls the lode by one or
more blocks (`LodeDrawSculpting.pulse`, line 128); a plain-blood stream runs to the newest block (line 208, blood, out
of this brief) and the claimed blocks wear the infusion veins (`PacketBloodStructureFeed`, out of scope). Completion
(line 146) or letting go (lines 152 and 231) breaks the lode (`breakLode`, burst at line 175 from the lode's origin
block, life 14, only when something broke, now `LODE_BREAK`); a draw left idle past `DANGLE_TICKS`, or dropped by death
or a dimension change, is discarded unbroken and sends nothing, so its seams fade out at the end of their life. Each
claimed block now sends `LODE_SEAM`.

**Today:** the infusion tint and a blood stream; the break is the generic plate. No iron (`staffmining-6-lode-draw-held`).

**Must become:** `LODE_SEAM` lays an iron seam from block to block: where a claimed block has a face open to air
(read from the client level), filings stand out of that face (`FILING`, 0.2 long, a dozen a face) leaning toward the
next block, with a `CRUST` line along the face edge; the seam between exposed faces is a `FIELD_LINE` 0.1 wide that
crawls on as each block is claimed. `LODE_BREAK` throws filings up off the origin block's faces with `RUST_DUST` and
`GLINT`s as the ore breaks (it carries only the origin; the seams themselves go with their blocks). At 16 blocks: a dark
bristling line tracing the lode across the stone.

**Replaces:** the `FERRIC_IMPACT` drawing for this moment. New classes: `LodeSeamLook` (`FERRIC_LOOK_3`), `LodeBreakLook`
(`FERRIC_IMPACT` count 6).

**Stills:** `crawl` (pulse 3), `break` (2 after release).

### 5.15 Hematic Hewing (`hematic_hewing`, held Sculpting; wave 2)

**Moments, from the code:** a pulse every 20 ticks (`StaffMiningRules.HEW_CADENCE`, line 23) cuts a tunnel (1 by 2), a 3
by 3 face while sneaking, or a stair column (`StaffMiningRules.shapeFor`); when anything is cut, a 12-tick burst from the
struck block's centre to 0.9 out along the face (and 0.2 up), radius 0.8 (tunnel and stair alike) or 1.4 for a face
(`HewingSculpting` line 125), now `HEW_CUT` on `FERRIC_LOOK_1` with the shape's ordinal in `count`.

**Today:** a blood stream from the Staff to the face and one dark plate (`staffmining-8-hewing-tunnel`): Animus.

**Must become:** A broad iron cleaver plate (`RUST_PLATE`, as wide as twice the radius, a `FILING` steel edge) slams
into the face from the out point (0 to 2) and the cut's outline is scored on the surrounding stone in `CRUST` lines for
the shape cut (tunnel, face or stair, read from `count`) (2 to 8); `RUST_DUST` and `SCALE` chips blow out along the
face's normal (2 to 12). At 16 blocks: a dark slab striking the wall and a brown puff.

**Replaces:** the `FERRIC_IMPACT` drawing for this moment. Class: the groundwork's `HematicHewingLook`
(`FERRIC_LOOK_1`), whose body today draws the old `FERRIC_IMPACT`; it stays a solid-pass look (`SchoolLooksTest`).

**Stills:** `strike` (1), `score` (5), tunnel and face.

### 5.16 Lodestone, the bare mark (`lodestone_mark`, passive school state; wave 2)

**Moments, from the code:** `SchoolState.LODESTONE` lasts 160 ticks by default (`SchoolState.java` line 8; the run's
bite lays 120, `FerricRunRules.LODESTONE_TICKS`). The mark is drawn in the solid pass by `SchoolStateVisuals` (line 79),
leaning toward the caster's nearest pillar (`field`); a body that carries lodged needles draws the needles instead
(lines 76 to 78; at the bar, unchanged).

**Today:** `SchoolStateMarks.lodestone` (line 90): fifteen small chamfered plates over the shoulders and back, about a
quarter of their length wide.

**Must become:** Fifteen to twenty filings (`FILING`, the needle body, about 0.2 to 0.3 of the body's width long)
bristling out of the shoulders and back and leaning along the field, with a `CRUST` patch at each cluster's root; they
shiver as the field breathes and lie down over the last 20 ticks. This is an overlay on a body: subtle, partly clear,
never a wall. At 16 blocks: a dark bristle on the shoulders, with bright points.

**Replaces:** `SchoolStateMarks.lodestone`. New class: `LodestoneMarkLook`.

**Stills:** `mark` on the default row (the needled husk must show its needles, not this).

### 5.17 The Lodestone payoff (`FERRIC_IMPACT` count 1; added, see section 6; wave 2)

**Moments, from the code:** a 16-tick burst at a body when a hit spends its Lodestone (`SchoolCombatEvents` line 259,
radius 1, at the body's feet: `from` and `to` are both `target.position()`) or a Ferric reaction lands
(`SchoolReactions` line 76, radius 3 (`SchoolReactionRules.BURST_RADIUS`), at the body's middle); the Axe's rip
finisher sends it from the feet to the chest with its own radius and life (`LivingFormFinishers` line 134,
`LivingAxeRipRules`). A burst carries no body, so when `from` and `to` are the same point the look finds the living body
whose box holds that point (a feet-level point is inside the box's floor) and throws from the middle of that box; the
radius alone cannot tell the Lodestone payoff's feet from a reaction's middle. With no body found it throws from `from`.

**Today:** the generic tier burst (`FerricDuctilisGeometry` lines 81 to 93): one plate flying to `to` and spinning,
four 0.022 blood ribbons.

**Must become:** The iron in the body bursts out of it: eight to twelve rusted shards (`RUST_PLATE`, 0.15 to 0.3)
thrown out from the body's middle and falling (0 to 16), a plain-blood splash where they tear out (0 to 4), and a
`RUST_DUST` puff. The size follows `radius`, so the Axe's rip at full needles is the largest. At 16 blocks: a dark
spray of shards off the body.

**Replaces:** the `FERRIC_IMPACT` default drawing. New class: `LodestonePayoffLook`, inside `FerricImpactLook`, which
reads `count` and routes each variant to its own class (5.2, 5.3, 5.12, 5.13, 5.14, this one; Hewing's cut is on
`FERRIC_LOOK_1`, 5.15). `FerricImpactLook` replaces the groundwork placeholder `LodeDrawLook` on `FERRIC_IMPACT` in
`FerricLooks`, and draws in both passes (`solidPass` true).

**Stills:** `burst` (3), on a husk carrying Lodestone.

### 5.18 Ferric Loom echoes, and entity casts (`ferric_loom_echo`, other; wave 2, after every other Ferric look)

**What it is:** `FerricEchoCasts` (`client/render/tile/harbinger/crafting/echo/`) replays each Ferric memory's cues in
miniature at the Somatic Loom. Entity casts (Vesper, Wills, Drudges) send the same cues as the player's casts.

**Must become:** each echo sends the cue its memory now uses, so the echo is the new look:
- `retort`: the reflect sends `FERRIC_IMPACT` count 2;
- `ironheart`: after the heart, one `HEART_SPENT` (`FERRIC_LOOK_8`);
- `lodestone`: its charge carries count 2, and its three pulls (`FerricEchoCasts` line 176) send `FERRIC_IMPACT`
  count 4. `EchoFx.charge` and `chargeThen` always send count 1 (`EchoFx` lines 73 to 84), so the builder adds an
  overload with a count beside them in `EchoFx`, leaving every other school's call as it is;
- `magnetism`: the collapse at its end becomes the pillar's crush (count 128 plus 41); the pillar is `CONSTRUCT_RISE`
  with Kind `PILLAR`, not `FERRIC_CONJURE`;
- `rampart` and `spikes`: `CONSTRUCT_RISE` with Kind `WALL` and `SPIKE`, drawn by the construct looks at a point (5.9,
  5.10), in place of the `FERRIC_CONJURE` and `FERRIC_IMPACT` stand-ins;
- `lodeDraw`: `LODE_SEAM` in place of the `ORE` boxes, then `LODE_BREAK`;
- `hewing`: `FERRIC_LOOK_1` (`HEW_CUT`) with the `TUNNEL` ordinal, in place of its three `FERRIC_IMPACT` blows;
- `choir`: the `CHOIR` cues stay, one `CHOIR_SING` is added, and its three intercepts (line 164) send `FERRIC_IMPACT`
  count 3;
- left as they are: the needle echoes (their charge forms and forged needles reach 5.4's looks unchanged), `recoil`
  (`FERRIC_RECOIL`, 5.11), `mending` (`MENDING`, the R cast RV-23 keeps) and `dowsing` (`ORE`, dropped in section 6);
- `conjured` (the Living Staff and the two verbs, which are not Ferric looks): keeps `FERRIC_CONJURE` only if the
  builder finds the new set look reads as blood hardening at the hand; otherwise it sends the plain-blood gather the
  plain brief names. The builder records which.

**Entity casts:** Iron Retort reaches Wills, Drudges and Vesper through the effect hook (5.2) with no change. Sanguine
Magnetism's non-player pillars draw the `MAGNET` field (5.7). Vesper's boss variants are a boss fight and keep their
forms; the builder checks the Vesper scene once after the school lands and records any mismatch. His rampart variant
(`VesperManipulationCoverage` line 92, kind `WALL`) sends `FERRIC_CONJURE` attached to Vesper himself, radius 2, life
60, count 1 (`VesperManipulationCaster` line 103), so it will draw the Mending set riding his body; his spikes variant
(line 93, kind `SPIKES`) sends a `FERRIC_IMPACT` payoff at the target and spawns five real `EntityIronSpike`s
(`VesperManipulationCaster` lines 91 to 100). Neither can be pointed at `CONSTRUCT_RISE` by changing the form alone:
the `WALL` case is entity-attached with count 1, which would read as Kind `PILLAR` (ordinal 1), and a spike look would
double the spike entities' own drawing. Both stay as they are and the mismatch is recorded for the boss rows.

**Replaces:** the forms named in `FerricEchoCasts`. No new class.

**Stills:** one echo still per memory at the Loom (`loomEchoReviewClient` if it covers Ferric, else the looks client's
echo scene).

### 5.19 Vascular Dowsing, gouge cutting (`vascular_dowsing#projection`, held Sculpting; wave 2)

**Moments, from the code:** a pulse every 4 ticks (`GougeCuttingSculpting.CADENCE`, line 46) at 3 mL cuts a gouge into
each face it passes over, joining a fast sweep across up to 3 cells; three `bloodCell` particles at the hit point
(line 90), now `GOUGE_SCORE`. The gouges are `GroundMarkBlock` marks of the ground network, whose look is out of scope.

**Today:** blood-cell motes spat at the face; no geometry; nothing says iron.

**Must become:** An iron scribe point (`FILING`, 0.25 long, steel tip) scores the face from the last cut to this one
(0 to 3), leaving a `CRUST` groove line that fades as the gouge block takes over (3 to 10), with fine `RUST_DUST` grit
thrown off the point. At 16 blocks: a dark scratch line drawn across the wall with a bright point.

**Replaces:** the `bloodCell` particles at line 90. New class: `GougeScoreLook` (`FERRIC_LOOK_4`).

**Stills:** `score` (2), sweeping across the smooth stone wall.

## 6. Corrections to the appendix

**Dropped (not built):**
- `sanguine_mending` R cast (`MENDING`, `SanguineMendingGeometry`): a body-anchored basic kept as built by RV-23
  (`docs/MANIPULATIONS_AND_CASTING.md` line 61). Only its Sculpting's set look is rebuilt (5.13).
- `vascular_dowsing` R cast (`ORE` locator boxes and ore-coloured motes): a locator sent only to its caster
  (`VascularDowsingManip` line 72, `sendToPlayer`); the audit accepts it as UI. Its gouge Sculpting is rebuilt (5.19).
- `conjure_axe`: its item model is out of scope (spec, "Calls made after the builder check"), and its flick conjure is
  the Living Arsenal conjure RV-23 keeps. Its Lodestone field (`LodestoneFieldGeometry`, graded A) is not flagged. The
  Axe's rip finisher is the Lodestone payoff and is rebuilt there (5.17).
- `conjure_staff`, `blood_projection`, `blood_absorption`: registered as Ferric, but they are the Staff conjure and the
  verbs (RV-23 basics and the cell hands); not Ferric looks.
- `sanguine_magnetism#heavy` (the blade run, fork and pillar ghost): at the bar. `check-ferric.md` item 1 shows the
  spikes already well blood at their roots (`StrandRenderer` line 968, still `moveset-13-ferric-run-accent-1`); the
  placement ghost is the caster's own by design (`MagnetismPillarGhost` javadoc); the onlooker view is Task F1's capture,
  not a rebuild. Its pillar shares 5.7's look.
- `woken_ferric_snap`: a ground-blood waking look, out of scope (spec non-goals); its thin lines stay play row GB-11.
- `ferric_cast_impact` and `ferric_outpouring_and_tracks`: kept as built (RV-23, D-20). The molten sparks on the Ferric
  cast impact (`CastImpactGeometry` line 219) remain, and so do the waking classes on the Ductilis material.
- `vesper_ferric_moves`: Vesper's own weapon actions are a boss fight (out of scope); his casts inherit the new looks
  through their cues (5.18).
- `ferric_paroxysm`: the humoral surge is one shared class for every school (`ParoxysmSurgeGeometry`), not a
  manipulation. Changing only Ferric's case would leave it unlike the other seven, so it is left as is; the molten
  borrow is noted for the humoral rows (HC/HD).
- `blood_needle_fan` and `blood_needle_lance` are folded into 5.4 (R casts) and 5.5 (the Lance hold): a family counts
  as one.

**Added (missed by the appendix):**
- **The Lodestone payoff** (5.17): `FERRIC_IMPACT` is a shared burst that stands in for six manipulations' own moments
  and for the school-state payoff. Spec section 1 puts shared bursts in scope; each manipulation's moment gets its own
  variant and class (section 5's table), and the payoff itself is restyled.
- **The Ironhearted spend** (part of 5.1): the moment a hit takes a heart had no look at all; `HEART_SPENT` is new.
- **The volley's releases** (part of 5.5): the burst, the Fan and the full release had no look of their own;
  `VOLLEY_LOOSE` is new.
- **The Iron Choir's sing** (part of 5.3): each pulse's needle had no moment on the caster; `CHOIR_SING` is new.
- **The pillar's crush** (part of 5.7): it borrowed the Collapse's whole look; it gets its own.
- **The Collapse charge** (part of 5.12): it borrowed Ironhearted's; `IRON_CHARGE` count 2 splits them.

**Corrected rows:**
- `sanguine_magnetism` R cast: the field is ten radial ribbons, not a hairline loop (`FerricDuctilisGeometry` line 244);
  the pillar itself reads (`check-ferric.md` item 2). The rebuild is the field and the crush, and rust on the pillar.
- `iron_retort`: `FerricDuctilisStatusVisuals` draws nothing; it is the server's resend of the cue to late observers
  (`check-ferric.md` item 4).
- `ferric_rampart`: a blood gather already plays while it forms or fails; the gap is the standing seams.
- `ferric_recoil`: the print is probably already fixed in code; verify it before building (5.11). Its ribbon is
  rebuilt either way: it is wet blood on Ductilis's shader for its whole life.

## 7. Out of scope for Ferric (do not touch)

- **The ground-blood waking:** `LodestoneBedGeometry`, `FilingSnapGeometry`, `ClosingPlatesGeometry`, the turned-iron
  bed, `FerricWaking` and its session. They are the bar; their weak spots are play row GB-11. They stay on the Ductilis
  material and on shape 0 of the plate shader, which must keep drawing exactly as now.
- **The cast impacts** (`CastImpactGeometry`, including Ferric's splinters and molten sparks) and **the cast
  outpouring** (`OutpouringRenderer`'s iron plate, forged spike and `ironMark`; `FerricTracks`): kept as built (RV-23,
  D-20).
- **The RV-23 basics:** Blood Rush, Sanguine Ward, Sanguine Mending's R cast, the Living Arsenal conjure (`WEAPON_CONJURE`,
  including the Axe's flick) and the cell hands; also the infusion veins (Lode Draw's tint).
- **Casting animations and poses** (`FerricTracks`, `ChannelTracks` `IRON_CHOIR`, `FerricMovesetPlayerPose`) and sounds.
- **Saint and boss fights:** Hemorath's iron (`HemorathRenderTypes`, `hemorath_iron.fsh`) is the Saint's and is neither
  borrowed nor changed; Vesper's own moves are out. Entity casts share the new looks through their cues (5.18).
- **At the bar, not rebuilt:** the needle flick's forge (`NeedleFlickGeometry`), the lodged needles
  (`LodgedNeedleMarks`, `NEEDLE_SPENT`), the Magnetism blade run and fork (`StrandSchoolGeometry.ironSpikes`,
  `IronForkGeometry`, `StrandRenderer` eruption), the pillar ghost (`MagnetismPillarGhost`), the Axe's Lodestone field.
- **Items and weapon models:** the Living Axe's flesh model and every item.
- **Mechanics:** no number, timing, input, cooldown, price, damage or targeting changes. The common edits are the cues
  in section 5 and nothing else.
- **HutosLib** is not edited.

## 8. Stills record

Filled in by the builder as each look is done: the final still names, and what still reads weak (those lines go to the
owner's play row for Ferric).

| Look | Final stills | Still weak |
| --- | --- | --- |
| 5.1 Ironhearted (pilot) | | |
| 5.2 Iron Retort, R cast (pilot) | | |
| 5.3 Iron Choir (pilot) | | |
| 5.4 Blood Needle, R casts | | |
| 5.5 Blood Needle, held volley | | |
| 5.6 Iron Retort, guard | | |
| 5.7 Sanguine Magnetism, R cast | | |
| 5.8 Sanguine Magnetism, item draw | | |
| 5.9 Ferric Rampart | | |
| 5.10 Ferric Spikes | | |
| 5.11 Ferric Recoil | | |
| 5.12 Lodestone Collapse | | |
| 5.13 Sanguine Mending, Sculpting | | |
| 5.14 Lode Draw | | |
| 5.15 Hematic Hewing | | |
| 5.16 Lodestone mark | | |
| 5.17 Lodestone payoff | | |
| 5.18 Loom echoes | | |
| 5.19 Gouge cutting | | |
