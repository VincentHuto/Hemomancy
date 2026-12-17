# Mortem look brief

Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`, written 2026-12-07 from the approved design
(`docs/superpowers/specs/2026-12-07-manipulation-looks-design.md`), its appendix, the survey
(`.superpowers/sdd/2026-12-07-manipulation-visuals/school-mortem.md`, `check-mortem.md`) and a fresh read of the code. This
brief is the instruction every Mortem builder follows and the yardstick the Mortem reviewer judges by. Where it and the
appendix disagree, this brief holds (section 6 says why). Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/main/resources`, `docs/` or `build/`.

## 1. Identity

**Mortem is rot, mold and fruiting fungus.** (owner, 2026-12-07)

Mortem is melancholic: cold and dry, black bile (`docs/LORE_REFERENCE.md` 4 and 4.2). Its blood "dries, fissures, sludges,
and eventually fruits into pale fungal contamination". So a Mortem look has three layers of matter, and every look uses
at least two of them:
- **crust:** dark umber sludge drying to a black crust, split by pale-edged fissures (eschar, dry rot, cracked earth);
- **mycelium:** cords and felts of hyphae, olive-bone to pale, rooting into what they take;
- **fruit:** pale ivory caps, gills, puffball sacs and pale spore plumes pushing out of the crust.

Mortem is matte. It never glows, it has no hot core and no additive pass. Its brightest value is cap ivory, and its
darks are umber and black. Its motion is slow growth and sudden release: hyphae creep, crust cracks, sacs swell, then
spores blow all at once and settle.

**It must not read as:**
- dark blood: red drips, red threads, red crescents, glossy droplets, a red pool (the R casts and moveset today);
- the eight-streak blood burst it shares with Animus today (`MORTEM_BURST` in `AnimusMortemGeometry`);
- black smoke or ink (that is Tenebris); a dark puff here is grainy spore dust, and it settles;
- Congeatio bone or frost (Carrion marks remains with Congeatio's `BONE` today);
- metal of any kind. Funeral Bell's bell is fungal flesh, never bell metal, bronze, brass, copper or silver;
- a green slime or a poison cloud. The only green is the olive cast of hyphae the shader already gives.

**The bar** is the ground-blood waking of 2026-12-07 (`docs/GROUND_BLOOD.md`, "The Mortem ladder"): the rot bed
(`client/render/world/RotBedGeometry.java`), the mold mantle (`MoldMantleGeometry.java`) and the fruiting body
(`FruitingBodyGeometry.java`). Read all three before building. They read as Mortem because they are layered (sludge, rot
veins with mold fuzz, caps on stalks, spore puffs), they use the pale shapes 21 and 22, and they grow and wither on a
timeline. Every look below must reach that bar and must still not look like those three. The waking owns:
- a ground bed of sludge with clusters of small caps and veins running to its rim (the rot bed);
- pale mold patches climbing a body from its feet, with a throbbing sore at its chest (the mold mantle);
- great caps on a body's shoulders on thick stalks, and the seeding arc of spores to a neighbour (the fruiting body).

Bloom of Rot (`BloomOfRotGeometry`, Putriciel's bracket shelves over a mold sheet) is also built and owns the bracket
shelves on bodies and the cream-rimmed mold sheet.

## 2. Staging for stills

The looks review client (`looksReviewClient -PlooksOnly=mortem`, Task G2) stages every Mortem shot this way.

- **Time and light.** Day at 6000 (noon, clear). Night at 18000 (midnight, clear). `doDaylightCycle` false. No torches in
  frame. The Mortem render type has no lightmap, so a look is as bright at night as by day; the night still checks it
  against the dark ground, not its own brightness.
- **Floor.** Mortem has both darks (umber crust) and pales (ivory caps), so its main floor is mid grey:
  - every shot: a 32 x 32 floor of plain stone, the floor the waking's Mortem stills used;
  - one extra daylight still at 8 blocks on calcite for the looks whose read is mostly dark (Hemorrhage, Exsanguinate,
    Grave Debt, Blackhearted, the Hunger, Gravewalk), since a dark school is judged on a pale floor.
- **Bodies.** Husks with NoAI, Silent and PersistenceRequired, the mobs the waking's Mortem stills used, facing the
  camera so the wound, heart or mark on the chest is seen.
  - Single-target looks (Hemorrhage, Exsanguinate, Insatiable Hunger, Grave Debt, the reaping cut, the Hunger): one body
    6 blocks down the look, a second 2.5 blocks to its right.
  - Exsanguinate: the body set to 2 health (under its 30%) so the cast kills it.
  - Grave Debt's call: the body set to 6 health, then struck to 4 (under its 25%) once the mark is on.
  - Area looks (Funeral Bell, Fruiting Contagion, Carrion's R): three bodies at 3, 5 and 7 blocks, 2 blocks apart. For
    the Bell, one has Wither and Blood Loss so a toll shows afflictions. For Contagion and Carrion, the first two carry
    Necrosis (the carrier and the afflicted).
  - Dead Pledge: one body 2 blocks ahead that strikes the caster on a scripted tick (the knot), then is struck back (the
    redeem).
- **Props.**
  - Lignum Mortis: an oak tree (trunk 6 logs, its leaf crown) 5 blocks ahead. Canopy Mortis: the same tree, the crawl
    started on the top log. Worked Lignum: a 4 x 3 wall of oak planks with a row of oak stairs on top, 5 blocks ahead.
    Once per family: a huge brown mushroom's stem, for the fungus case.
  - Carrion's Sculpting: three rotten flesh and two bones lying 3 blocks ahead, a skeleton skull beside them and a bone
    block behind.
  - Gravewalk: open floor 9 blocks long ahead of the caster.
- **Caster.** A survival Harbinger at Degree 8 with the memory known. Moveset shots hold the Living Staff in the weapon
  grip with Mortem set as the Cradle Temper; R casts are fired from the radial with nothing held.
- **Cameras.** Each moment is captured in both views:
  - first person, from the caster's eyes;
  - third person, from 8 and from 16 blocks off the look's middle, 45 degrees to the right of the caster's look, 2 blocks
    above the floor at 8 blocks and 3.5 at 16, aimed at the look's middle;
  - for looks on a body, one more 8-block shot facing the body's chest.
- **Names.** `build/looks-review-client/screenshots/mortem/<id>-<moment>-<view>-<light>-<dist>.png`, as Task G2 fixes. The
  moments for each look are the ones named in its section below.

## 3. Materials

### Today

- **Material:** `LuxUmbraBatch.Material.MORTEM`, drawn as `AnimusMortemRenderTypes.MORTEM` (named `blood_decay`), built
  once by `SchoolRenderTypes.create` with `POSITION_TEX_COLOR`, translucent blend, no depth write, no lightmap. Task G1
  moves it into a Mortem holder when it splits `AnimusMortemRenderTypes` into plain, Animus and Mortem; the type itself
  does not change.
- **Shader:** `src/main/resources/assets/hemomancy/shaders/core/world/manipulation_mortem.{json,vsh,fsh}`
  (`ShaderInit.MANIPULATION_MORTEM`). The fragment imports `noise/value_hash`, `noise/flow_noise` and `noise/rot` (a
  three-octave decay field). The shader writes its own colour, by noise: clot `(0.095, 0.023, 0.025)` to brown crust
  `(0.34, 0.13, 0.075)`, olive-bone hyphae `(0.59, 0.52, 0.32)`, pale cap `(0.88, 0.85, 0.72)`; the vertex colour
  multiplies it.
- **Skin layer:** `client/render/layer/MortemSkinLayer.java` draws statuses on a body's own model with
  `AnimusMortemRenderTypes.INFECTION` (`manipulation_infection.{json,vsh,fsh}`, `NEW_ENTITY` format). The vertex colour
  carries growth (red), a style (green, `floor(g * 7 + .5)`) and presence (alpha). Styles today: 0 `WOUND` (diagonal
  slashes), 1 `HUNGER` (patches), 2 `GRAVE` (branches), 3 `ROT_INFECTION` (hyphae). Styles 4 to 7 are free.
- **Vertices:** through `MaterialQuads` (`seedTile` for seeds), using the `LuxUmbraGeometry` primitives `card`,
  `ribbonPath`, `stream`, `ground` and `surface`, reached through whatever bridge Task G1 makes public. No private copies.
- **Shape ids the Mortem shader reads today:**

  | id | name in code | what it draws on Mortem |
  | --- | --- | --- |
  | 0 | `RIBBON` | a soft wavering band: alpha 0.65 to 1 in its middle, falling off from 0.15 of the width, so it reads thin |
  | 1 | `WISP` | a warped puff in sludge colours |
  | 2 | `POOL` | a sludge disc, hyphae at 12% |
  | 3, 4, 5, 9 | `FOCUS` is 4 (the stage-3 classes call it `ROT_FOCUS`) | a soft round card |
  | 6 | `RIPPLE` | a thin noisy ring |
  | 7 | `SHELL` in `FuneralBellGeometry` | a bell-shell profile with hyphae. Asking for `SLASH` (7) on Mortem draws this, so Mortem has no cut shape today |
  | 8 | `SLUDGE` / `VEINED` | a sludge disc with full capillary hyphae |
  | 10 to 20 | `SPORE` / `HYPHA` is 10 | a soft round card with hyphae at 0.8 |
  | 21 | `MOLD` (`RotBedGeometry`) | a ragged pale mold tuft |
  | 22 | `FLESH` (`RotBedGeometry`) | pale speckled cap flesh darkening to its rim |
  | 23 and up | (none) | fall into the `flowShape > 20.5` branch and draw as 22; nothing asks for them today |

- **The material is shared.** Besides the Mortem looks, `CastImpactGeometry`, `SchoolStateVisuals` (the Necrosis mark),
  `ParoxysmSurgeGeometry`, `WorldRiteFinaleGeometry`, `WeaponConjureGeometry`, `BloodEffectParticles`, the rite surfaces
  (`rite/RiteSurface`, `rite/CardinalRiteCulminationRenderer`), the waking (`RotBedGeometry`, `MoldMantleGeometry`,
  `FruitingBodyGeometry`) and the `BloodFlowEffects` ribbons (every flow style but `LIVING`) draw on it. Every id above
  keeps drawing exactly as it does.
- **The renderer's floor pass.** For `COMMUNION`, `BLACKHEART_RUPTURE` and `MORTEM_BURST`, `ManipulationVisualRenderer`
  also lays shape 2 sludge patches over the floor out to the cue's radius (`ThermalSurface` samples the faces), before
  `AnimusMortemGeometry` draws. Those patches are part of today's look for those forms; a new look that does not call the
  old drawing drops them, and a look that needs to sit on uneven floor reads the cue's surface patches (`ctx.cue()`, through
  whatever accessor the cue exposes; `ThermalSurface` is package-private today).
- **Other Mortem-side art, out of scope here:** Putriciel's `putriciel_growth`, `putriciel_spore`, `putriciel_ground` and
  `manipulation_putriciel_rot` shaders (`PutricielRenderTypes`, `Material.PUTRICIEL_ROT`), which Bloom of Rot uses.

### New shapes (add-only)

Add these branches to `manipulation_mortem.fsh`, each an exact test (`abs(flowShape - N) < .5`) placed **ahead of** the
`flowShape > 20.5` branch, and nothing else in that file: ids 0 to 22 keep their branches byte for byte. Before adding
them, grep every caller that draws on the Mortem material (the list above) and confirm none passes an id of 23 or more.
Name the ids as constants in one Mortem class under `client/render/world/looks/mortem/` (for example `MortemShapes`),
not in `LuxUmbraGeometry`. Keep each branch to the GLSL the existing school shaders already use (`rot`, `noise`,
`smoothstep`, `atan`, `fract`, no loops over textures, no new built-ins), and prove the shader with a client launch.
The colour lines after the branch chain (clot to crust, then hypha, then pale) are shared and stay as they are: a new
branch sets `alpha`, `hypha` and `pale`, and may reassign `crust` for its own pixels to push the base toward umber or
clot. That is how `ESCHAR` gets its near-black plate without touching the shared lines.

| id | name | what it draws |
| --- | --- | --- |
| 23 | `ESCHAR` | a card of dry necrotic crust: a near-black umber plate with a ragged rot-noise edge, split by a network of thin fissures whose edges are lit to the hypha colour, so it reads as cracked dry crust and not as a wet pool. Opaque inside (alpha about 0.92) |
| 24 | `RHIZOMORPH` | a cord on a ribbon (u along, v across): a solid dark rind filling the middle six tenths of the width with a slightly ragged edge, a fringe of pale hyphal felt on both edges, and a faint pale line down its core. No noisy holes, so it holds at a half-width of 0.08 to 0.15 by day |
| 25 | `GILLS` | a cap's underside on a card: fine radial lamellae (about 28 round the disc), umber between, pale edges, darkening to a stem hole at the centre, opaque to r 0.95 |
| 26 | `SPORE_PLUME` | a billowing puff of spore dust: rot-noise billow, colour from the hypha colour toward cap ivory (a pale ochre), a fine speck grain, soft edge, alpha never above 0.6. It is the pale counterpart of `WISP` and must never read as smoke |
| 27 | `SAC` | a puffball or spore sac on a card: sphere shading, cap ivory with fine warts, darker toward its lower rim, a small dark pore at its top |
| 28 | `ROT_EDGE` | Mortem's cut on a ribbon: a band tapered at both ends; its leading half (v below the middle) is dry pale bone, its trailing half dark rot whose alpha crumbles into flecks by noise. Opaque at the edge, so a cut reads without the Animus droplet |
| 29 | `BRACKET` | a bracket fungus shelf on a card: a half disc with concentric growth zones, umber at its base to a cap-ivory rim, a narrow pale rim band. Smaller and more zoned than Bloom of Rot's shelves |
| 30 | `CAP_SKIN` | a tileable surface for a lathed solid, with no edge mask: cap flesh with radial striations along u, speckles, darkening and turning half clear toward v = 1 (the cap's margin) |
| 31 | `MOLD_FELT` | a tileable surface for block faces, with no edge mask: a partly clear felt of pale mold with dark hyphal threads through it, alpha by noise and never above 0.75 |

`manipulation_infection.fsh` gains one style and nothing else: **style 4, eschar**, a dry black crust spreading from a
seam, split by pale-edged fissures, with growth (red) driving how far it has spread. Styles 0 to 3 are not touched.
Today `hypha` is set for `style>=3.0` and `pattern` falls to the wound slashes for any style but 1 and 2, so a style-4
pixel would draw as hyphae over slashes. Add-only therefore means a branch of its own: test `abs(style-4.0)<.5` first
and keep the existing lines, unchanged, in the other branch. Two client changes go with it, both in
`client/render/layer/MortemSkinLayer.java` (Mortem's own layer): `handles` and the style switch take `MORTEM_LOOK_1` as
style 4, and that style's growth ramps over the wound's crusting (about 120 ticks) rather than the 10 ticks the other
styles use, since growth is what spreads the crust.

No new render type is needed. If the lathed bell (5.11) or the brackets (5.1) sort badly against water or glass, add one
constant `MORTEM_DEPTH` to the Mortem holder the way `ANIMUS_DEPTH` is built today, and nothing else.

Lessons that hold for every builder:
- `RIBBON` (0) is a soft band whose edge falls off from 0.15 of its width, so at 0.02 it is a hairline. A line that must
  read at 16 blocks is drawn on `RHIZOMORPH`, at a half-width of 0.08 or more, never on `RIBBON` at 0.02. A strand
  thinner than 0.05 is never drawn on its own.
- `WISP` (1) is a dark puff and reads as smoke at distance. Spore clouds are `SPORE_PLUME`.
- `FOCUS` (4) and the spore card (10) are soft round blobs. A cap, sac or knot that must read as a thing is `FLESH`,
  `SAC`, `ESCHAR` or `GILLS`.
- Asking for `SLASH` (7) on Mortem draws the bell profile. A Mortem cut is `ROT_EDGE`.

## 4. Colour

- **Base tint:** white `0xFFFFFF`; the shader supplies the hue.
- **Accent pair:**
  - **cap ivory `0xF0E8D2`**: the highlight, on pale shapes (`FLESH`, `SAC`, `MOLD`, `GILLS` edges, `SPORE_PLUME`) where a
    part must stand out;
  - **black-bile umber `0x4E3B2C`**: the depth, on the dark passes (crust, rind, the shadow side of a cap), so a look keeps
    its edge on calcite at noon. Multiplied on the shader's colours it gives umber and near-black, never red.
- **Riposte's pair leaves the new Mortem looks.** `CLOT 0x7A1020` multiplied onto the Mortem material is why the moveset
  reads red; `CORE 0xFFD2C4` is a blood highlight. Neither is used in a new Mortem look. The waking keeps its own use of
  `CLOT`, since it is not touched.
- **Plain blood** shows only where the mechanic is blood, drawn on the plain-blood material from Task G1
  (`LuxUmbraBatch.Material.PLAIN`), never on Animus, and never larger than the rot around it:
  - Hemorrhage's wound weeping while its Blood Loss runs (5.4);
  - the reaping cut's drops shed onto the body, since each cut lays Blood Loss (5.5);
  - Exsanguinate's blood drawn up out of the dying body into the caster, since the kill refunds blood (5.3);
  - the Hunger's beads riding home, as a core no wider than a third of each umber bead, since the draw drinks the body
    (5.7);
  - Grave Debt's refund drawn from the dead debtor into the caster (5.9);
  - a small weep where the caster's own body is hurt: Blackhearted's rupture (5.10) and a Dead Pledge instalment sinking in
    (5.13);
  - Lignum's Projection stream up to the bark, which is the plain verb's own stream and is not redrawn here (5.1).
  Nowhere else. Carrion Communion shows no blood at all: the dead hold no living blood
  (`common/manipulation/mortem/CarrionDrawSculpting.java`, class comment).
- **The secondary Temper** shows only as a minor accent at its moment: Lignum Mortis's Animus, a faint pulse running
  along the rhizomorph cords from where the Projection stream meets the bark (the stream itself is the plain verb's and
  is not redrawn here). The other secondaries (Animus on most of the school, Ductilis on Exsanguinate, Flammeus on Bloom
  of Rot, Ferric on the Sickle) are not drawn by any look in this brief.

## 5. The looks

Each section gives the id and kind; the mechanic's moments in ticks read from the code (class and line); what it looks
like today; what it must become; the classes it replaces; and its round. Class names under
`client/render/world/looks/mortem/` are this brief's; where Task G1 already named a class, G1's name holds. Paths in the
moments are under `common/manipulation/mortem/` unless given in full. Line numbers are as read on 2026-12-07; where G1
is editing a file (`ManipulationVisualRenderer`), the brief names the method instead.

### Registrations

G1's `MortemLooks.register()` maps today's forms to pass-through look classes that draw the old case. The Mortem
builder changes that map as follows, and nothing else in it:

| form | G1 registers | after this brief |
| --- | --- | --- |
| `WOUND` | `HemorrhageLook` | a pass-through that keeps drawing today's `WOUND` case (see "`WOUND`" below); `HemorrhageLook` moves to `MORTEM_LOOK_1` |
| `MORTEM_BURST` | `ExsanguinateLook` | `NecrosisSpentLook` (5.15); `ExsanguinateLook` moves to `MORTEM_LOOK_2` |
| `MORTEM_CONJURE` | `CarrionCommunionLook` | a pass-through that keeps drawing today's case for the `conjure_axe` echo (5.17); `CarrionCommunionLook` takes `COMMUNION` and `MORTEM_LOOK_4` |
| `HUNGER_WRENCH` | `ExsanguinateWrenchLook` | unchanged; it is rebuilt in 5.7 with the Hunger's matter |
| `DRAIN` | `LivingSickleLook` | unchanged; rebuilt in 5.16 |
| `BLOOM_FIELD`, `BLOOM_IGNITION`, `BLOOM_COLONY` | `BloomOfRotLook` | unchanged and not rebuilt: Bloom of Rot is at the bar (section 6) |
| `MORTEM_LOOK_3`, `MORTEM_LOOK_5`, `MORTEM_LOOK_6` | none | `LignumMortisLook` (new, 5.1), `GraveDebtLook` (5.9), `FuneralBellLook` (5.11) |

Every other G1 registration (`REAPING_CUT`, `HUNGER`, `HUNGER_COLLAPSE`, `HUNGER_DRAW`, `HUNGER_BITE`, `GRAVE`,
`GRAVE_REFUND`, `BLACK_HEART`, `BLACKHEART_RUPTURE`, `BELL`, `BELL_CHARGE`, `CONTAGION`, `ROT_INFECTION`, `PLEDGE`,
`PLEDGE_OWED`, `GRAVEWALK`, `GRAVE_RISE`) stays on the class G1 gave it.

Every look: draws at full opacity until its cue retires and ends by fraying, never popping (widths grow, alpha falls,
spores drift up and settle); seeds through `CueSeed`; freezes under `/tick freeze`; hides when its body is invisible;
skips its near part in first person so it never walls off the view; stays under about 1,500 quads at its peak (lower
targets are given where a look can afford less).

### Reserved forms

Task G1 appends `MORTEM_LOOK_1` to `MORTEM_LOOK_8` to `ManipulationVisuals.Form`. Several Mortem moments share forms with
other schools or with each other today, which the anti-goals forbid ("a shared burst serving as several manipulations'
looks"). They are split by changing only which form the server sends, with positions, radius, ticks and count as given:

| form | moment | sent from today | cue |
| --- | --- | --- | --- |
| `MORTEM_LOOK_1` | Hemorrhage's rotting wound | `HemorrhageManip.java:76` to `:77` (`TEAR` flow and `WOUND`) | keyed to the target with the six-argument `attached`: `to` the caster's chest at the cast, radius 1, ticks the Blood Loss or Necrosis laid, count 1 bleeding (Blood Loss laid), 2 Necrosis only. Retire the keyed cue first, so a recast replays |
| `MORTEM_LOOK_2` | Exsanguinate's drain on the kill | `ExsanguinateManip.java:110` to `:111` (`EXTRACTION` flow and `MORTEM_BURST`) | a burst from the body's feet, `to` the caster's chest, radius the body's height, 24 ticks, count 1 the player's kill, 2 an entity's or a Drudge's drain that killed, 3 a drain that left the body alive (5.17) |
| `MORTEM_LOOK_3` | Lignum's felling | none: today only an accent particle per felled block (`LignumMortisManip.java:211`) | one burst at the crawl's origin from `LignumMortisManip.fell`, `to` the origin, radius the crawl's radius, 24 ticks, count the blocks felled |
| `MORTEM_LOOK_4` | Carrion's draw from remains | `CarrionDrawSculpting.java:138`, `:151`, `:152` (`BONE`, `COMMUNION` flow, `MORTEM_CONJURE`) | a burst at the remains, `to` the caster's chest, radius 0.45, ticks 16 (24 when drawn whole), count 1 an item drawn, 2 a pulse on a block, 3 a block drawn whole |
| `MORTEM_LOOK_5` | Grave Debt called | `common/manipulation/SchoolHitHelper.java:232` (`MORTEM_BURST`) | the same burst at the debtor's middle, radius 4 (`GRAVE_DEBT_RADIUS`), 24 ticks, but `to` the debtor's feet (today `to` is the middle too), so the plot is drawn on the floor |
| `MORTEM_LOOK_6` | Funeral Bell tolling a body | `FuneralBellManip.java:46` (`MORTEM_BURST`) | a burst at the body's feet, `to` the caster's feet, radius the body's height, 20 ticks, count the afflictions tolled (0 to 5) |
| `MORTEM_LOOK_7`, `_8` | spare | | |

Forms only Mortem sends are restyled in place, each by its own look class registered for it: `HUNGER`,
`HUNGER_COLLAPSE`, `GRAVE`, `GRAVE_REFUND`, `BLACK_HEART`, `BLACKHEART_RUPTURE`, `BELL`, `BELL_CHARGE`, `CONTAGION`,
`ROT_INFECTION`, `COMMUNION`, `DRAIN`, `REAPING_CUT`, `HUNGER_DRAW`, `HUNGER_BITE`, `HUNGER_WRENCH`, `PLEDGE`,
`PLEDGE_OWED`, `GRAVEWALK`, `GRAVE_RISE`. `MORTEM_BURST` stays as the Necrosis payoff only (5.15). Two cue changes reuse
existing forms:
- Grave Debt's refund sends `GRAVE_REFUND` (in the enum, never sent in play) in place of the `EXTRACTION` flow at
  `SchoolHitHelper.java:212`: a burst from the debtor's middle to the caster's chest, radius 1, 20 ticks.
- Carrion's R sends `COMMUNION` with the six-argument `attached`, `to` the caster's chest, and drops the `COMMUNION`
  blood flow at `CarrionCommunionManip.java:42`.

**`WOUND`.** Today the only keyed `WOUND` sender in play is Hemorrhage (`HemorrhageManip.java:77`). The form is also
retired whenever any Blood Loss ends (`ManipulationStatusVisuals.java:41`), resent to a late tracker for any body carrying
Blood Loss whatever laid it (`MortemStatusVisuals.java:41`), and sent as an unkeyed burst where a ground-blood spill lands
(`common/world/ground/pool/BloodSpills.java:210`); it draws on the Mortem material and drives skin style 0. Because the
spill landing shares it, Hemorrhage moves to `MORTEM_LOOK_1` and `WOUND` keeps today's drawing through a pass-through.
No brief rebuilds `WOUND` in this pass (the plain-blood brief does not list it); that is recorded for the Mortem play
row, not built here.

Hemorrhage's wound must still end when its effect does. `ManipulationStatusVisuals.queue` maps one effect to one form;
it gains the retire of `MORTEM_LOOK_1` beside `WOUND` when Blood Loss ends, and on Necrosis's end for a count-2 wound
(an entity's or a Drudge's cast, which lays no Blood Loss). That is a cue change only.

`MORTEM_CONJURE` loses its last play sender (Carrion) but the `conjure_axe` Loom echo still sends it
(`MortemEchoCasts.java:18`). The axe is Ferric's, so moving that echo is the Ferric brief's call; until it moves, the
`MORTEM_CONJURE` case stays and is drawn by a pass-through, not by `CarrionCommunionLook`. The flow styles `TEAR` and
`EXTRACTION` are shared (Animus echoes, Tenebris's Eclipse Snuff) and are not restyled; Mortem looks stop sending them.
`COMMUNION` and `LIGNUM` flows are Mortem's alone (Carrion, Lignum and their echoes).

`MortemStatusVisuals.tracking` (`common/manipulation/MortemStatusVisuals.java:39` to `:45`) resends Mortem statuses to a
player who starts tracking a body. For a body that still carries a Hemorrhage wound it must send `MORTEM_LOOK_1` (from a
session record kept like `INFECTIONS`, cleared through `TransientServerStateEvents`) in place of the `WOUND` resend, so a
late onlooker draws the rotting wound and not the old drip.

### 5.1 Lignum Mortis, Canopy Mortis, Worked Lignum (`lignum_mortis`, `canopy_mortis`, `worked_lignum`, held Projection Sculpting and R channel)

**Moments.**
- Hold Projection on a log (or a mushroom stem, or worked wood for Worked Lignum): the Sculpting pays 8 mL a pulse
  (`LignumMortisSculpting.java:45`) every 10 ticks (`verb/VerbSculpting.java:20`), reach 2.2 times the verb's
  (`LignumMortisSculpting.java:43`). The R channel pulses every 20 ticks (`ManipulationChannelManager.java:21`) at a
  12-block reach (`LignumMortisManip.java:56`).
- The crawl's speed is 2 blocks a second plus a quarter of its farthest distance, at most 8
  (`LignumMortisRules.java:7` to `:8`, `:26` to `:29`), up to 128 blocks (`:4`) inside a radius of 6 to 24 by mastery,
  Mortem and Animus (`:17` to `:24`). On the R channel it advances every tick (`LignumMortisManip.java:117` to `:118`); on
  the Sculpting it advances once a pulse by half a second's worth times the pulse's work scale
  (`LignumMortisSculpting.java:144` to `:146`), so it lands in steps every 10 ticks. Canopy passes through leaves (the
  leaves are not claimed and are not in the feed); Worked claims `#hemomancy:worked_lignum_blocks`
  (`LignumMortisManip.java:178` to `:198`).
- Each claimed block: a `LIGNUM` flow from the caster to it, 10 ticks (`LignumMortisManip.java:250` to `:252`,
  `BloodFlowVisuals.java:27` to `:30`); its band's feed resent to everyone within 64 blocks, alive 40 ticks, four bands
  with engulfment 0.92, 0.68, 0.44, 0.20 from the origin out (`LignumMortisManip.java:58` to `:60`, `:224` to `:234`). With
  nothing claimed, the R channel sends a flow to the latest block every 5 ticks (`:129` to `:132`); the Sculpting sends one
  to the struck block every pulse and, with nothing claimed, one to the latest (`LignumMortisSculpting.java:152` to `:153`).
- A crawl looked away from waits 40 ticks, then lapses without felling (`LignumMortisSculpting.java:47`).
- Release (or a crawl that has reached all it can): the feed is cleared, then the crawl fells everything it holds at
  once, as the player's edit (`LignumMortisManip.java:205` to `:213`; `LignumMortisSculpting.java:175` to `:184`), with a
  Mortem accent particle per block; Lignum's standard form drops infested wood one roll in eight.

**Today.** The plain Projection stream reaches the bark. Thin `LIGNUM` ribbons on the Mortem material run from the caster
to each new block. The claimed blocks wear the Blood Structure feed shell (`BloodStructureFeedWarpRenderer.java:55` to
`:73`, `HemoRenderTypes.bloodStructureWarp`), tinted from blood red toward a dark green as they are engulfed (`rotColor`,
`:126` to `:133`): it reads as a blood shell going green, not as rot in wood. The felling is vanilla block debris and an
accent particle.

**Becomes.**
- **The crawl** is drawn on the claimed blocks' exposed faces in Mortem's own pass: `MOLD_FELT` over the bark, with dark
  `RHIZOMORPH` lines (half-width 0.06) running from block to block along the crawl's path from the struck face, and a
  front of fresh white felt at the band nearest the edge. Each band darkens toward the origin by its engulfment, so the
  oldest wood reads as near-black crust (`ESCHAR` patches on faces) and the newest as pale felt.
- **Brackets** (`BRACKET`, 0.2 to 0.35 block) push out of the oldest band's side faces as it passes 0.6 engulfment, a few
  per block, umber with ivory rims. At 16 blocks the tree reads as dark rotting wood with pale shelves, not as a red or
  green shell.
- **The flows** become short `RHIZOMORPH` cords from where the Projection stream meets the bark to each new block, rooted
  in the wood, never crossing the air from the caster. The Projection stream itself stays the plain verb's. The R
  channel has no Projection stream, so there one cord (half-width 0.08) runs from the caster's hand to the struck block,
  the one place a Lignum cord crosses the air.
- **The three forms read apart.** Lignum (logs): white rot and brackets on bark. Canopy: the same on the branches, and
  pale mold tufts (`MOLD`) on the faces of claimed logs that touch leaves (the client reads the neighbouring leaves from
  its own level; the leaves are not in the feed). Worked: dry rot on timber, cubical `ESCHAR` cracking over the planks
  with white mycelial strands (`RHIZOMORPH` in ivory tint) across the seams, and no brackets.
- **The felling** (`MORTEM_LOOK_3`): as the blocks break, over the volume they held a wave of `SPORE_PLUME` rolls out
  from the origin in 6 ticks and settles by 24, with crumbs of `ESCHAR` falling where the wood stood. The feed's clear
  packet arrives just before the burst, so the client keeps the block list of the last feed it held for that origin a
  few ticks past its clear; with none, it fills the radius. Canopy adds a shower of brown leaf litter (`ESCHAR` flakes,
  tumbling); Worked adds a puff of dry-rot dust.
- Quad target: 1,500 at a full 128-block crawl, counting one quad per exposed face; drop the felt on faces hidden from the
  camera first.

**Replaces.** For the `PLAIN` feed style only, the shared `bloodStructureWarp` shell in `BloodStructureFeedWarpRenderer`
(Lignum is the only `PLAIN` sender, `common/event/BloodFeedStyle.java`): the renderer hands `PLAIN` feeds to the new
class and keeps drawing every other style as it does. The `LIGNUM` flow in `BloodFlowEffects` (routed to the new class,
or no longer sent once the class draws its own cords; the R channel's single cord still needs it). This one edit to the
shared `BloodStructureFeedWarpRenderer` is the only change outside the Mortem files that the crawl needs. New class
`LignumMortisLook` (G1 made none), one class for the three forms, registered for `MORTEM_LOOK_3` and handed the `PLAIN`
feeds, told apart by the feed's tag or the selected manipulation as Task G1 carries it.

**Round.** Pilot.

### 5.2 Carrion Communion (`carrion_communion`, R channel, held Absorption Sculpting, and the Hunger's kit offer)

**Moments.**
- **R channel:** pulses every 20 ticks (`ManipulationChannelManager.java:21`). Each pulse hurts up to four afflicted
  hostiles within 8 blocks for 2 (times Crimson Mastery) and heals the caster by half of it (`CarrionCommunionManip.java:33`
  to `:47`, `:52`). Each wounded body gets a `COMMUNION` flow (24 ticks, a stable key so it refreshes) and a keyed
  `COMMUNION` cue, radius 0.6, 22 ticks (`:42` to `:44`). Ending the channel stops the flows
  (`ManipulationVisuals.endChannel`).
- **Sculpting:** Absorption held toward remains, 4 mL a pulse every 10 ticks, reach 1.5 times
  (`CarrionDrawSculpting.java:47` to `:49`). Rotten flesh and bones on the ground go one or more a pulse; a skull is drawn
  whole on its second pulse, a bone block on its fourth (`CarrionRules.java:19` to `:21`, `:51` to `:53`), lifted as the
  player's edit. Each draw: a `COMMUNION` flow from the remains to the caster, 16 ticks, and `MORTEM_CONJURE` at the
  remains, radius 0.45, 16 ticks (`CarrionDrawSculpting.java:150` to `:152`); a block drawn whole adds `BONE`, radius 0.6,
  24 ticks (`:138`). It gives Mortem Temper and health, no blood.
- **Kit offer:** with Carrion chosen, the Hunger forks its drink to up to three afflicted bodies within 6 blocks of the
  first, a `HUNGER_DRAW` burst from body to body each pulse (`HungerDrawSculpting.java:295` to `:296`). Drawn in 5.7.

**Today.** A sludge pool under each victim (the case's pool plus the renderer's floor patches) with three short
red-tinted streams, flow ribbons from the victims to the caster, and Congeatio's frost bone on the remains. Nothing of
carrion or rot.

**Becomes.**
- **The R:** from each afflicted body a `RHIZOMORPH` cord (half-width 0.1) roots into it at two or three points (mold
  felt where it enters) and runs to the caster's chest, slack between pulses and drawn taut on each pulse. On a pulse an
  umber bead of necrotic matter (an `ESCHAR` core in a `SAC` casing) crawls home along each cord over 12 ticks; nothing
  red. Where the cords enter the caster's chest their felt thickens into one pale knot. Nothing is drawn on the ground at
  the caster's feet: a mat of mold and small caps there would read as the waking's rot bed. At 16 blocks: dark cords
  running from the afflicted into the caster.
- **The Sculpting** (`MORTEM_LOOK_4`): the remains are taken by mycelium. A white felt (`MOLD`, then `MOLD_FELT` cards
  hugging the item) spreads over the flesh or bone in 4 ticks, the item darkens and shrinks into `ESCHAR` crumbs, and a
  pale cord with a single spore bead draws from it into the hand (the first-person palm from `FirstPersonPalm`). A block
  pulse grows the felt over one face more; a block drawn whole is overgrown in white and crumbles into a settling
  `SPORE_PLUME` and pale dust. No frost, no bone white, no red.
- Quad target: 600 at four victims.

**Replaces.** `AnimusMortemGeometry` case `COMMUNION` and its floor patches; the `COMMUNION` flow style's drawing in
`BloodFlowEffects` (Carrion's R and draw and the echo stop sending it; `ManipulationVisuals.endChannel`'s stop of the flow
goes with them); the `BONE` and `MORTEM_CONJURE` sends from Carrion (the `BONE` case in `ThermalGeometry` stays, as
Congeatio's; `MORTEM_CONJURE` stays for the axe echo, see "Registrations"). G1's class `CarrionCommunionLook`, registered
for `COMMUNION` and `MORTEM_LOOK_4` only.

**Round.** Pilot.

### 5.3 Exsanguinate, R (`exsanguinate`, R cast)

**Moments.**
- Release: tick 0, the paid quick cast. It targets the nearest visible enemy within 10 blocks at or under 30% health
  (`ExsanguinateManip.java:42` to `:44`, `:60` to `:76`) and refuses before paying when there is none (`:80` to `:86`).
- Contact: one hit of 1.5 times the body's health times Crimson Mastery, capped at 12 on a boss (`:104` to `:107`). **If
  the body lives, nothing is drawn** (`:108` to `:109`).
- On the kill: an `EXTRACTION` flow from the body's eye to the caster (lifecycle 2, 18, 8 ticks,
  `BloodFlowVisuals.java:21`, `:44`) and `MORTEM_BURST` at the body's feet, radius 0.7, 24 ticks (`:110` to `:111`). 60%
  of the cast's blood is refunded (`:113` to `:117`). The body's vanilla death runs 20 ticks.
- The Hunger's wrench casts this through the tether (`:62` to `:66`); the wrench has its own look (5.7).

**Today.** A hot flash and eight red streaks with clot beads, Animus's impact burst recoloured, sludge patches on the
floor, and a flow ribbon. No drain of its own.

**Becomes** (`MORTEM_LOOK_2`). The body is drunk dry and falls to dust:
- 0 to 4: `ESCHAR` plates close over the body's silhouette from the feet up (cards hugging it at its height and half
  width), and pale-edged fissures run across them.
- 2 to 14: the blood leaves it. A braid of plain blood (three thin plain ribbons twisting, half-width 0.04) is drawn up
  out of the cracks and arcs to the caster's chest, beads riding it home; it is the refund, so it is the one red in the
  look, and it is thinner than the crust it leaves.
- 10 to 24: the husk caves. The crust shell sinks and breaks into flakes that fall, a low cone of umber dust settles where
  the body stood, and a grainy `SPORE_PLUME` lifts once and settles. No caps and no sacs: caps are the waking's, sacs are Contagion's.
- At 16 blocks: a body going black and cracking, a thin red line to the caster, a dust cone.
- Count 2 (an entity caster whose drain killed) is the same, drawn to the entity. Count 3 (a drain that did not kill: a
  Drudge's, or an entity's that left the body alive) stops at tick 8: the crust and fissures show and fade, and the body
  stands.
- Quad target: 500.

**Replaces.** The `MORTEM_BURST` and `EXTRACTION` sends from Exsanguinate (and `HemomancyTendrilEffects.exsanguinate`,
which has no other caller); the eight-streak case is no longer Exsanguinate's (it stays only as the payoff until 5.15
restyles it). G1's class `ExsanguinateLook`, moved from `MORTEM_BURST` to `MORTEM_LOOK_2`.

**Round.** Pilot.

### 5.4 Hemorrhage, R (`hemorrhage`, R cast)

**Moments.**
- Release: tick 0, the paid quick cast at the nearest visible enemy within 8 blocks (`HemorrhageManip.java:34`, `:43` to
  `:49`), refused before paying when none (`:52` to `:58`).
- Contact: Blood Loss II for 240 ticks and Necrosis for 240 ticks (`:35`, `:71` to `:75`). Today a `TEAR` flow (18 ticks)
  and a keyed `WOUND` cue for 240 ticks (`:76` to `:77`), with `MortemSkinLayer` style 0 on the body.
- The wound's life is the Blood Loss's 240 ticks; today Blood Loss ending retires `WOUND`
  (`ManipulationStatusVisuals.java:41`), and after this brief it retires `MORTEM_LOOK_1` too (see "`WOUND`" above).

**Today.** Four dark drops fall off the body into a small pool card with short trails, a skin of red diagonal slashes, a
flow ribbon. Wet blood loss; nothing rots.

**Becomes** (`MORTEM_LOOK_1`). A wound that rots as it bleeds:
- 0 to 4: the reach. A short `RHIZOMORPH` cord (half-width 0.08) lashes from the cue's `to` (the caster's chest at the
  cast) to the body's chest and is gone by tick 6. It replaces the `TEAR` flow.
- 0 to 80: a torn wound mouth on the chest (`ESCHAR` rim round a dark `SLUDGE` core, 0.35 block), weeping plain blood
  (plain drips falling to the feet, two at a time), since Blood Loss runs.
- 40 to the end: the crust takes over. The rim's `ESCHAR` spreads to about 0.6 block with fissures running out from it,
  the weeping thins from tick 40 to one slow drip from a fissure, which runs until the cue retires (Blood Loss lasts the
  whole 240 ticks, so the wound never looks dry while it still bleeds), and from 120 pale `MOLD` fuzz grows on the crust's
  edges. Skin style 4 (eschar) spreads from the wound on the model over the same timeline, kept subtle (a status on a
  body).
- Last 12 ticks, or on an early retire (Blood Loss cured): the crust flakes off and the mold dries to dust.
- Count 2 (an entity's or Drudge's cast, Necrosis only) skips the weeping.
- It must not read as the mold mantle's sore (a throbbing dark clot ringed in mold): this wound is a flat dry crust with
  fissures, and it does not throb.
- Quad target: 250.

**Replaces.** Hemorrhage's use of `WOUND` (the case stays, drawn as today for the spill landing and late trackers) and of
skin style 0 (style 4 in its place); `HemomancyTendrilEffects.hemorrhage` (its `TEAR` flow; the method has no other
caller). G1's class `HemorrhageLook`, moved from `WOUND` to `MORTEM_LOOK_1`.

**Round.** Wave 1.

### 5.5 Hemorrhage, light: the reaping cut (`hemorrhage`, moveset light)

**Moments.**
- Click in the weapon grip: a cut every 8 ticks (`ReapingCutRules.java:14`), reach 3.5 in a 70 degree arc, at most two
  bodies (`:18` to `:26`). Each cut lays Blood Loss (40 ticks, 25 dry, capped at 200) and Necrosis 120 (`:32` to `:36`).
  The third cut on one body within 30 ticks reaps: Wither for 60 ticks (`:38` to `:42`).
- The cue: keyed `REAPING_CUT` on the caster, replayed each cut, 12 ticks; `to` the first body cut or the swing's end;
  radius 1 right, 2 left; count the cut (3 the reap), plus 8 for a miss (`ReapingCutStrike.java:170` to `:173`).
- Timeline: draw 0 to 1, cut 1 to 4 (`easeInOutCubic`), hang 4 to 7, fray 7 to 12 (`ReapingCutRules.java:45`).

**Today.** A dark red crescent from the Staff head with grey dust: the shell and sinew are on Mortem, but the edge, its
clot tip and core line and the glow at its point are on Animus, so it reads as a blood cut.

**Becomes.** Keep `ReapingCutGeometry`'s structure, frozen look, timeline and first-person placement; change its matter.
- The edge is `ROT_EDGE` on Mortem (half-width 0.08 to 0.17 by scale), its dry pale leading side outward, crumbling dark
  flecks trailing; no Animus droplet, no glow at its point.
- The shell is an umber `RHIZOMORPH`-backed crescent with `SPORE_PLUME` dust trailing against the swing in place of
  `WISP`; the two sinews are rhizomorph cords, umber and black-bile, not `CLOT` red.
- Drops shed on the cut body stay, on the plain material, small (0.06), since the cut lays Blood Loss.
- The reap: the seam along the edge turns ivory and the flesh it crossed flakes grey (`ESCHAR` flakes falling off the
  body), with one puff of spore dust at the body.
- At 16 blocks: a dark crescent with a pale cutting edge, not a red one.
- Quad target: 300.

**Replaces.** The Animus passes of `ReapingCutGeometry` (the `blood` vertex consumer for the edge, tip, core line and
point glow). G1's class `ReapingCutLook`, moving `ReapingCutGeometry` into it.

**Round.** Wave 1.

### 5.6 Insatiable Hunger, R (`insatiable_hunger`, R cast)

**Moments.**
- Release: tick 0, the paid quick cast at the nearest visible enemy within 10 blocks (times Sanguine Reach)
  (`InsatiableHungerManip.java:27`, `:38` to `:51`): a bite of 2 damage, then Insatiable Hunger for 220 ticks (`:28`,
  `:30`, `:70` to `:74`), a keyed `HUNGER` cue for 220 ticks (`:74`).
- Hold: every heal the body takes is cut to a quarter (`ManipulationStatusRules.java:9`); each cut heal sends
  `HUNGER_COLLAPSE` at the body, 18 ticks (`common/manipulation/ManipulationStatusEvents.java:31` to `:39`).
- End: the effect's end retires the cue (`ManipulationStatusVisuals.java:39`). Skin style 1 on the body.

**Today.** Four faint ribbons spiralling into a wisp over the body at half alpha, and four short streams on a heal: a
status marker, not a look.

**Becomes.**
- **Held** (`HUNGER`): a cinch of hunger round the body's middle. Four `RHIZOMORPH` cords (half-width 0.06) wrap the torso
  in a slow tightening spiral, pulled taut with a slow beat; where they bite, small dark mouths (`GILLS` seen edge-on,
  0.12) open on the body. Pale `MOLD` frays along the cords as the 220 ticks run out. At 16 blocks: a dark lattice
  cinched round a pale-mouthed body.
- **A heal eaten** (`HUNGER_COLLAPSE`): the heal's pale motes rise off the body and are pulled into the mouths, the cords
  cinch hard (2 ticks) and loosen, and a puff of spore dust blows off (18 ticks).
- It must not read as the Hunger's tether (5.7): nothing reaches back to the caster.
- Skin style 1 (patches on the model) stays as it is.
- Quad target: 300.

**Replaces.** `AnimusMortemGeometry` cases `HUNGER` and `HUNGER_COLLAPSE`. G1's class `InsatiableHungerLook`.

**Round.** Wave 1.

### 5.7 Insatiable Hunger, heavy: the Hunger (`insatiable_hunger` with `exsanguinate`, `carrion_communion`, `fruiting_contagion`; moveset heavy family)

**Moments** (`HungerDrawRules.java`, `HungerDrawSculpting.java`).
- Hold use: a tether latches on the first blood-bearing body under the aim, 10 blocks times Sanguine Reach, by held tick
  40 or not at all (`:14` to `:17`). Latch 0 to 4 ticks (`:50`).
- Drink: a pulse every 10 ticks, 15 mL (`:19` to `:21`); the keyed `HUNGER_DRAW` cue is refreshed each pulse, alive 14
  ticks, radius the body's afflictions (one root each), count its id (`HungerDrawSculpting.java:432` to `:434`); a bead
  rides home each pulse over 10 ticks (`BEAD_TICKS`). The tether breaks past 14 blocks or after 20 unseen ticks (`:33` to
  `:34`); letting go retires the cue (`HungerDrawSculpting.java:437`).
- The bite (a quick release with nothing latched): `HUNGER_BITE` from the Staff head to the body, 6 ticks, out by tick 3
  (`HungerDrawSculpting.java:247` to `:248`, `MortemMovesetVisualRules.java:35`).
- The wrench (attack with the tether latched): `HUNGER_WRENCH` from the body to the Staff head, radius its height, count
  1 the execute (at or under 30%), 2 the tear (40 mL, then 40 ticks wait); taut 0 to 3, tear 3 to 8, fray 8 to 16
  (`HungerDrawRules.java:42` to `:45`, `:50`, `:54`; `HungerDrawSculpting.java:442` to `:443`).
- The fork (Carrion chosen): a `HUNGER_DRAW` burst from the first body to each of up to three afflicted bodies within 6
  blocks, 10 ticks (`HungerDrawRules.java:36` to `:38`; `HungerDrawSculpting.java:295` to `:296`).
- The open accent (Fruiting Contagion known, attack before a latch) is Contagion's own cast at the aimed carrier, drawn by
  5.12.

**Today.** Thin red threads from the Staff head with a bead, hooked red mouths at the body: the threads are 0.022 to 0.075
wide and the beads, claws and highlight are on Animus, so blood wins over rot and the tether vanishes in a still.

**Becomes.** Keep `HungerDrawGeometry`'s structure (roots, braid in the last third, beads, mouths) and its timelines;
change its matter and weight.
- The roots and braid are `RHIZOMORPH`, half-width 0.08 for each root and 0.14 for the braid, umber with a pale felt edge,
  so the tether reads at 16 blocks.
- Mouths are hooked hyphae (`RHIZOMORPH` tapering to pale tips) curling into the body, with mold felt where they enter.
- Beads are umber `SAC`-cased knots with a plain-blood core no wider than a third of the bead (the drink is blood).
- The bite: one rhizomorph strikes out and hooks back, a pale tip flash in ivory, no Animus glow.
- The wrench (`HUNGER_WRENCH`): the braid snaps taut, the roots tear out of the body carrying `ESCHAR` crust and a spray
  of spore dust; the execute tears all roots, the tear tears half. The execute is Exsanguinate's own cast, so a kill also
  draws Exsanguinate's look (5.3, with its plain-blood braid); the wrench adds no blood of its own.
- The fork: thinner cords (0.06) from body to body, rooted the same way.
- It must not read as Carrion's cords (5.2): the Hunger is one braided tether from the Staff head that swallows, Carrion is
  many slack cords from the afflicted into the chest.
- Quad target: 700 with three forks.

**Replaces.** The Animus passes of `HungerDrawGeometry` (the `blood` vertex consumer). G1's classes: `HungerDrawLook`
(`HUNGER_DRAW`, `HUNGER_BITE`), moving `HungerDrawGeometry` into it, and `ExsanguinateWrenchLook` (`HUNGER_WRENCH`),
which draws the wrench with the same matter through helpers the two share inside the Mortem package.

**Round.** Wave 1.

### 5.8 Exsanguinate in the Hunger: the wrench

Specified in 5.7 and drawn by G1's `ExsanguinateWrenchLook`. Listed here only because the appendix put the wrench on the
Exsanguinate row.

### 5.9 Grave Debt (`grave_debt`, R cast)

**Moments.**
- Release: tick 0, the paid quick cast at the nearest visible enemy within 12 blocks (times Sanguine Reach)
  (`GraveDebtManip.java:26`, `:35` to `:43`): Grave Debt for 180 ticks and a keyed `GRAVE` cue for 180 ticks (`:27`, `:62`
  to `:63`). Skin style 2.
- Call: the first time the body falls from above to at or under 25% health, every other body within 4 blocks takes 5
  (times Crimson Mastery), once (`common/manipulation/ManipulationStatusRules.java:14` to `:17`, `:32` to `:35`;
  `SchoolHitHelper.java:162` to `:192`); today `MORTEM_BURST` at its middle, radius 4, 24 ticks (`:228` to `:233`).
- Refund: if the caster kills it, 60% of the cast's blood comes back (`ManipulationStatusRules.java:19`, `:38` to `:40`;
  `SchoolHitHelper.java:195` to `:213`); today an `EXTRACTION` flow (`:212`).

**Today.** A faint rectangle outline on the ground (0.025 wide, alpha 0.45) and six settling dust cards; on the call the
eight-streak burst; on the refund a flow ribbon. `GRAVE_REFUND` is never sent.

**Becomes.**
- **Held** (`GRAVE`): a grave plot opens under the marked body. A body-length rectangle of `ESCHAR` crust (about 1.3 by
  0.65 blocks) sunk a little into the floor, its long edges split by fissures and lipped with heaved crust, and pale grave
  dust (`SPORE_PLUME` grains) sifting down onto the body from above its head. At 16 blocks: a dark plot under the body.
- **Called** (`MORTEM_LOOK_5`): the plot cracks open. Crust plates heave up and tip outward across the 4-block reach in
  6 ticks, the farthest lying at its edge, which is the damage's edge; a low, broken bank of grave dust rolls out with
  them and settles by 24. No clean ring line.
- **Refund** (`GRAVE_REFUND`): from the dead debtor's plot a bead of plain blood is lifted and drawn to the caster's
  chest along a pale cord (half-width 0.08), 20 ticks: the debt paid back. It plays only on the caster's own kill of a
  debtor whose mark was paid for (an entity's or a Drudge's mark pays nothing and refunds nothing).
- Skin style 2 (branches on the model) stays as it is.
- Quad target: 350.

**Replaces.** `AnimusMortemGeometry` cases `GRAVE` and `DRAIN, GRAVE_REFUND` (the `DRAIN` half moves to 5.16); the
`MORTEM_BURST` and `EXTRACTION` sends from Grave Debt. G1's class `GraveDebtLook`, registered for `GRAVE`, `GRAVE_REFUND`
and now `MORTEM_LOOK_5`.

**Round.** Wave 1.

### 5.10 Blackhearted (`blackhearted`, passive) and its rupture

**Moments.**
- Wither damage on the caster is metabolised: 65% of it, up to a saturation of 12, is prevented and half of that heals
  (`BlackheartedRules.java:6` to `:8`, `:15` to `:30`).
- The heart: a keyed `BLACK_HEART` cue on the caster, radius the saturation (0 to 12), sent every 20 ticks with a 25-tick
  life while lit (`BlackheartedEvents.java:55` to `:63`) and on each heart sync with 30 ticks
  (`common/manipulation/ManipulationReactiveEvents.java:258`). Anchored at the chest by `IronHeartAttachment`
  (`IronHeartAttachment.apply` in `ManipulationVisualRenderer.drawCue`).
- The rupture: when saturation reaches 12, it empties, the caster takes 6 magic damage, and the passive rests 1,400 ticks
  (`BlackheartedRules.java:9` to `:10`); `BLACKHEART_RUPTURE` from the chest, radius 1.2, 24 ticks
  (`BlackheartedEvents.java:85` to `:96`).

**Today.** A dark beating clot in a wisp sheath with clotted veins; the rupture is the shared eight-streak burst over
sludge patches on the floor.

**Becomes.**
- **The rupture** (pilot): the black heart splits like a seed pod. `ESCHAR` plates burst outward from the chest in 3 ticks
  and fall, a choking puff of black-bile spores (`SPORE_PLUME` tinted umber, the school's one dark spore cloud, grainy and
  sinking so it never reads as Tenebris smoke) rolls off the chest and settles, and short torn `RHIZOMORPH` strands
  (half-width 0.05) snap out and hang for 12 ticks before fraying. A small plain-blood weep at the chest (the caster is
  wounded). In first person only the plates and spores beyond 0.9 block of the eye are drawn.
- **The heart** (wave 1): a sclerotium, the hard black resting body of a fungus, at the chest (`ESCHAR` core, 0.18 to 0.3
  by saturation) bound in `RHIZOMORPH` cords, beating slower as it fills. Fullness shows as the rind splitting: pale
  fissures open across it and widen with saturation, showing the ivory flesh inside, so how full it is reads at 8 blocks.
  No mold ring and no wet throb: a dark sore ringed in mold is the mold mantle's (the waking). Not drawn in first person.
- Quad target: 250.

**Replaces.** `AnimusMortemGeometry` case `BLACK_HEART` and `BLACKHEART_RUPTURE` in the shared burst case (with its floor
patches). G1's class `BlackheartedLook`, registered for both forms.

**Round.** The rupture in the pilot; the heart in wave 1.

### 5.11 Funeral Bell (`funeral_bell`, R charged)

**Moments.**
- Charge: up to 80 ticks (`FuneralBellManip.java:18`); `BELL_CHARGE` keyed on the caster with radius the charge 0 to 1
  (`ManipulationVisuals.chargeForm`).
- Release: tick 0. Reach 4 plus 6 times the charge (`FuneralBellManip.java:37`); `BELL` at the caster's feet, 40 ticks
  (`:38`). Every harmable body in reach takes (7 + 2 per affliction) times charge times mastery (`:19` to `:20`, `:39` to
  `:44`), and its Wither, Poison, Blood Loss and Hunger are stripped (`:63` to `:68`). Each hit body: today
  `MORTEM_BURST` radius 1.1, 20 ticks (`:46` to `:47`).
- Today's timeline: the toll swings at once and rings down (`FuneralBellGeometry.java:36` to `:38`), a ring from the mouth
  to tick 10, three echoes 6 ticks apart each living 14 (`:26`, `:41` to `:44`), fade 28 to 40 (`:67`).
- Cooldown 160 ticks.

**Today.** Four crossed planes of the bell-profile shape (7) hung over the caster's head on a two-strand tendon rope that
rises into nothing, over a faint rot pool, with thin rings and pale souls: a hairline sketch for a Perfectus memory, and
a construct detached from the caster, which `docs/MANIPULATION_VISUALS.md` forbids. A solid lathed bell (12 rows by 24
segments, inner and outer walls, lip, crown, vines, a swinging clapper drop) sits unreachable in
`ManipulationSignatureEffects.java:38`; its colours (`0x834936`, `0xAF7960` and the like) are bronze-brown.

**Becomes.** The bell is a fungus that grows out of the ground round the caster: a great bell-shaped cap closing over
them, mouth on the floor, with the caster standing inside it as its clapper. Nothing hangs in the air and nothing stands
beside the caster.
- **Charge:** the crust round the caster's feet breaks and a campanulate cap pushes up out of the floor round them (the
  charge cue is keyed to the caster, so it travels with them if they walk),
  its margin rising first and closing over the head by full charge, height and closure following the charge (0 to 1).
  Its body is a lathed solid (lift the dead lathe's profile and bands from `ManipulationSignatureEffects`, never its
  colours) skinned in `CAP_SKIN`, half clear toward the margin so the caster shows through it in third person; its crown,
  seen from above, carries pale striations. The gills (`GILLS`) line its inside. At full charge it breathes: the margin
  lifts a hand's breadth off the floor and spore dust leaks out under it.
- **Toll:** the cap jerks up off the floor once and drops, and a low, billowing front of `SPORE_PLUME` blows out from
  under its margin. Three echoes roll over the floor as broken fronts of settling spore dust to the reach, with a mat of
  rot (`SLUDGE` and `MOLD`) spreading behind them; the outermost front marks the damage's edge. The cap then splits from
  the crown down along its striations and crumbles into falling `ESCHAR` flakes and spores by tick 40. Pale spore motes
  rise off the crown where today's souls rise.
- **First person:** only the margin on the floor, the fronts and the spores beyond 0.9 block of the eye are drawn; the
  cap's wall never closes over the view.
- **A body tolled** (`MORTEM_LOOK_6`): spores burst off the body, and for each affliction tolled one `ESCHAR` flake tears
  off it and falls, so a heavy toll reads.
- No metal: no specular rim, no hard bright lip, no bronze tone; matte cap flesh only.
- It must not read as the waking's fruiting body (caps on a body's shoulders on stalks): this is one cap, round the
  caster, out of the ground, with no stalk.
- At 16 blocks: a pale bell-cap standing where the caster stood and a pale front rolling out.
- Quad target: 1,200 at the toll. The lifted lathe is about 600 quads with both walls; draw one wall and 16 segments
  (about 200).

**Replaces.** `FuneralBellGeometry`; the dead `BELL, BELL_CHARGE` case in `ManipulationSignatureEffects` (stored once its
lathe is lifted); the `MORTEM_BURST` send on each hit. G1's class `FuneralBellLook`, registered for `BELL`, `BELL_CHARGE`
and now `MORTEM_LOOK_6`.

**Round.** Wave 1.

### 5.12 Fruiting Contagion (`fruiting_contagion`, R cast, and the Hunger's open accent)

**Moments.**
- Release: tick 0, the paid quick cast; carriers are Necrotic hostiles within 10 blocks (the Hunger's accent: only the
  aimed carrier) (`FruitingContagionManip.java:34`, `:79` to `:90`); refused before paying when none (`:46` to `:51`).
- Each carrier takes 3 (times mastery) and Wither for 80 ticks, and gets a `CONTAGION` burst with count 1 (fruiting),
  radius its height, 24 ticks (`:36` to `:37`, `:70` to `:73`).
- Each enemy within 4 blocks of a carrier without Necrosis gets Necrosis for 160 ticks, a keyed `ROT_INFECTION` cue for 160
  ticks (`common/manipulation/MortemStatusVisuals.java:24` to `:28`) and a `CONTAGION` burst from the carrier with count 2
  (spreading) (`FruitingContagionManip.java:35`, `:38`, `:61` to `:68`). Skin style 3 on the infected.
- Timeline: grow 0 to 6, burst 5 to 11, arc 6 to 15, bloom from 14, wither 17 to 24 (`FruitingContagionRules.java:11` to
  `:51`).

**Today.** Four hairline stalks with small dark spore caps on the carrier; a 0.02-wide thread and spore cards arcing to the
neighbour, who sprouts three more hairlines. Behind the waking's pale caps by a generation.

**Becomes.**
- **Fruiting** (count 1): pale puffball sacs (`SAC`, 0.15 to 0.3 block) swell out of the carrier's body at five or six
  points by tick 6, through cracks of `ESCHAR`, then burst together between 6 and 9 into one pale `SPORE_PLUME` column that
  rises two blocks and spreads. The burst husks hang as torn `FLESH` rags and wither by 24. No caps on stalks: the waking's
  fruiting body owns those.
- **Spreading** (count 2): the contagion runs through the ground, not the air (an airborne arc of spores to a neighbour
  is the waking's seeding). From tick 6 a `RHIZOMORPH` run (half-width 0.1) creeps over the floor from the carrier's feet
  to the neighbour's, `MOLD_FELT` and small `ESCHAR` patches breaking the surface along it, reaching the neighbour by tick
  15 on the rules' arc timeline; from tick 14 pale felt climbs the neighbour's legs a little way and stops.
- **Infected** (`ROT_INFECTION`, 160 ticks): a thin pale mold felt over the body's upper half and a few small sacs on it,
  kept subtle; the ground patch of hyphae stays small. It must not read as the mold mantle's climb from the feet with its
  sore. Skin style 3 (hyphae on the model) stays as it is.
- At 16 blocks: a pale spore column off each carrier and pale runs over the ground to its neighbours.
- Quad target: 800 at two carriers and three neighbours.

**Replaces.** `FruitingContagionGeometry`; `AnimusMortemGeometry` case `ROT_INFECTION`. G1's class
`FruitingContagionLook`, registered for `CONTAGION` and `ROT_INFECTION`.

**Round.** Wave 1.

### 5.13 Dead Pledge (`dead_pledge`, moveset guard and R pledge)

**Moments** (`DeadPledgeRules.java`, `DeadPledgeTally.java`).
- Raise: hold sneak-use in the weapon grip (or the R cast, which opens a 60-tick pledge with nothing held); held window 80
  ticks, cast window 60 (`DeadPledgeRules.java:17`); raise 0 to 3 ticks (`:41`). Re-raise waits 40 ticks (`:26`). Upkeep
  every 10 ticks (`:19` to `:21`).
- Held: blows are pledged up to 12 points (`:15`); a knot for every two points, at most six drawn (`:45`,
  `MortemMovesetVisualRules.java:54`). The keyed `PLEDGE` cue (radius what is pledged, count its knots) and `PLEDGE_OWED`
  cue (radius owed, count knots), each 20 ticks, refreshed (`DeadPledgeTally.java:311` to `:319`).
- A blow pledged: a `PLEDGE` burst from where it struck to the caster, 5 ticks (`DeadPledgeTally.java:216` to `:220`,
  `DeadPledgeRules.java:41`). A striker within 4 blocks gets Necrosis 80 (`:30` to `:31`).
- Owed: once the pledge closes, it falls due 2 at a time every 10 ticks (`:23` to `:24`); each instalment a `PLEDGE_OWED`
  burst with count 1, 8 ticks (`DeadPledgeTally.java:290` to `:296`).
- Redeemed: blows the caster deals to the afflicted pay it back; each a `PLEDGE_OWED` burst with count 2 from the caster
  to the struck body, 10 ticks (`DeadPledgeTally.java:242` to `:244`, `DeadPledgeRules.java:28`, `:41`).

**Today.** Bone-pale veins on the guarding forearm and dark knots beating on it, owed knots on the chest. The knots are
red clots on Animus and read as a red smear at play distance.

**Becomes.** Keep `DeadPledgeGeometry`'s anatomy, its forearm frame from `MortemMovesetVisualRules.forearm` and its
first-person rule; change the knots and the streams.
- Knots are crusted nodules: an `ESCHAR` core (0.12 to 0.16 block at scale 1, up from the smear) ringed with pale `MOLD`,
  beating with the hold. Six on the forearm read as a row at 8 blocks.
- A knot forming: a flake of crust is torn from where the blow struck and flies to the forearm, where it sets as a knot.
- Owed knots on the chest are the same nodules, darker; an instalment sinks one into the chest, its crust cracking, with
  a small plain-blood weep (the pledger is hurt).
- A redeemed knot lifts off as a dark spore bead and streams to the struck body, where it bursts into mold felt.
- No `CLOT` red, no Animus droplets.
- Quad target: 300.

**Replaces.** The Animus passes of `DeadPledgeGeometry`. G1's class `DeadPledgeLook`, moving `DeadPledgeGeometry` into it.

**Round.** Wave 1.

### 5.14 Gravewalk (`gravewalk`, moveset move and R walk)

**Moments** (`GravewalkRules.java`, `GravewalkPassages.java`).
- Press the movement key on sturdy ground, 30 mL, then 60 ticks wait (`GravewalkRules.java:12` to `:15`); the R cast runs
  the same walk along the look (`GravewalkManip.java:39` to `:41`).
- Sink 0 to 4, the body hidden from tick 3 (`GravewalkRules.java:17`, `MortemMovesetVisualRules.java:59`).
- Passage 4 to 14: 7 blocks (5 dry) in steps of 0.7 (`GravewalkRules.java:17` to `:19`). Keyed `GRAVEWALK` on the walker,
  `to` the passage's end, radius its length, count 1 under, 2 lying (`GravewalkPassages.java:374` to `:381`). Lying under
  (held): up to 30 ticks, 6 mL every 10 (`GravewalkRules.java:25` to `:26`). Bodies within a block of the path take
  Necrosis 80 from below (`:28` to `:29`).
- Rise: `GRAVE_RISE` at the exit toward the heading, reach 2.5, 20 ticks, count the ticks lain
  (`GravewalkPassages.java:267` to `:270`, `:70`); bodies in reach take 2 plus 1 for every 10 lain, up to 5, Necrosis 120,
  and a 0.3 lift (`GravewalkRules.java:31` to `:34`). Rise 0 to 6 with overshoot, fray to 20; 5 to 9 fingers by ticks lain
  (`MortemMovesetVisualRules.java:63`, `:130` to `:132`).
- First person: the walker sees the soil vignette (`client/screen/overlay/GravewalkVignetteLayer.java`), which is at the
  bar and kept.

**Today.** A rot pool, a low ridge and a furrow; the rise is a dark spike, a few blood-red finger blobs and red clots.
Muddled.

**Becomes.**
- **Sink:** the floor under the feet goes to `ESCHAR` crust and splits along fissures, the body sinking into a pool of
  `SLUDGE` that closes over it by tick 4.
- **Passage:** a ridge of heaved crust plates (`ESCHAR`, tilted) runs just ahead of the hidden walker, `RHIZOMORPH` cords
  break the surface and draw back, and a furrow of grave dust settles behind. Lying under, the mound's crust lifts and
  settles with a slow beat.
- **Rise:** the crust at the exit heaves up and splits outward; pale-tipped rhizomorph fingers (half-width 0.08 at the
  root, ivory tips) claw out on the look side, each in three passes (rind, felt, pale tip), more the longer the walker lay;
  crumbs of crust are flung forward and a spore plume lifts with the risen body. No red anywhere.
- At 16 blocks: a dark crust ridge running along the ground, then a pale claw of fingers bursting up.
- Quad target: 500.

**Replaces.** The Animus passes of `GravewalkGeometry`. G1's class `GravewalkLook`, moving `GravewalkGeometry` into it.

**Round.** Wave 1.

### 5.15 Necrosis spent: the Mortem school payoff (`MORTEM_BURST`, passive)

**Moments.**
- A direct hit that spends a body's Necrosis sends `MORTEM_BURST` at its feet, radius 1, 16 ticks
  (`common/damage/SchoolCombatEvents.java:245` to `:259`). The Mortem school reaction sends it too
  (`common/damage/SchoolReactions.java:95` to `:97`). The Sickle's drain (5.16) sends it too, at the body's chest, since
  the drain spends Necrosis; that send stays.
- Every other sender moves to its own form (the table above).

**Today.** The shared eight-streak blood burst with a hot flash, over sludge patches on the floor: Animus's impact
recoloured.

**Becomes.** The rot on the body bursts at once. An uneven burst of `SPORE_PLUME` puffs blows out from the body's middle
to the cue's radius in 4 ticks, thicker on some sides than others, never an even ring; `ESCHAR` flakes peel off the body
and fall; a few pale `MOLD` tufts tear off and drift down; all settle by tick 16. No streaks, no beads, no flash. It scales with the radius (1 for the payoff, up to the reaction's).
Quad target: 200.

**Replaces.** `MORTEM_BURST` in the shared case `RUPTURE, ANIMUS_IMPACT, MORTEM_BURST, BLACKHEART_RUPTURE` of
`AnimusMortemGeometry` (the Animus forms stay there for the Animus brief), with its floor patches. New class
`NecrosisSpentLook`, which takes `MORTEM_BURST` over from G1's `ExsanguinateLook`.

**Round.** Wave 1.

### 5.16 Living Sickle: the Blood Hook drain (`conjure_sickle`, weapon form finisher)

**Moments.**
- A body caught by the Sickle's Blood Hook that carries Necrosis has the debt spent; the caster heals by it
  (`common/item/harbinger/tool/living/LivingSickleDrainEvents.java:57` to `:71`).
- A `DRAIN` burst from the caster's chest to the body's chest and `MORTEM_BURST` at the body's chest, both radius 0.7 to 1.5
  by the heal and 22 ticks (`:74` to `:81`, `LivingSickleCombatRules.java:20`, `:32` to `:34`). `DRAIN` has no other sender.

**Today.** `DRAIN` draws a thick stream of Mortem ribbon with four blob beads; the burst is the eight-streak burst.

**Becomes** (`DRAIN`). The debt drawn out down the hook's line: a `RHIZOMORPH` cord (half-width 0.08) from the body's chest
to the caster's, umber knots of debt (`ESCHAR` in `SAC` casing, no red: the drain heals, it does not take blood) crawling
home over 14 ticks, the cord fraying by 22. The burst at the body is 5.15's.
Quad target: 150.

**Replaces.** `AnimusMortemGeometry` case `DRAIN` (with `GRAVE_REFUND` gone to 5.9, the whole case goes). G1's class
`LivingSickleLook`, registered for `DRAIN`.

**Round.** Wave 1.

### 5.17 Entity casts and Loom echoes of the Mortem memories (entity-only and other)

The spec's call: entity casts send the same cue as the player's cast, so they draw the new look and the old drawing can
be deleted. Only the forms and positions sent change; no damage, range or timing.

| caster | memory | today | becomes |
| --- | --- | --- | --- |
| Vesper, Wills (`common/manipulation/EntityCasts.java:289` to `:297`) | Hemorrhage | a `TEAR` flow; Necrosis 120, no Blood Loss | `MORTEM_LOOK_1`, 120 ticks, count 2 (5.4) |
| Vesper, Wills (`EntityCasts.java:299` to `:308`) | Exsanguinate | an `EXTRACTION` flow; the caster heals; no kill check (the threshold is 35%) | `MORTEM_LOOK_2` sent after the hit, `to` the entity caster's chest: count 2 if the body died, 3 if it lives (5.3) |
| Vesper, Wills (`EntityCasts.java:310` to `:317`, `:319` to `:331`) | Insatiable Hunger, Grave Debt | `HUNGER` and `GRAVE` at radius 0.6 | unchanged sends, drawn by 5.6 and 5.9 |
| Vesper (`common/entity/boss/endgame/VesperManipulationCoverage.java:136`, `:142`; sent by `VesperManipulationCaster.java:73` to `:75`, `:124` to `:125`) | Funeral Bell, Fruiting Contagion | `BELL` as a burst from Vesper to the target, radius 3, 18 ticks; `CONTAGION` at the target, radius 2, 24 ticks, count 1 | unchanged sends. The new bell must draw sensibly for an 18-tick life and a `from` (Vesper's feet) that is not `to` (the target's middle): the cap bursts up out of the floor under the target point, tolls once and crumbles, with no charge and nothing over Vesper. Contagion's fruiting draws at the point |
| Drudges (`common/manipulation/DrudgeActions.java:424` to `:462`) | Hemorrhage, Exsanguinate, Insatiable Hunger, Grave Debt | nothing drawn | `MORTEM_LOOK_1` (100 ticks, count 2); `MORTEM_LOOK_2` (count 2 if the drain killed, else 3); `HUNGER` keyed 220 ticks; `GRAVE` keyed 180 ticks |
| Somatic Loom (`client/render/tile/harbinger/crafting/echo/MortemEchoCasts.java:18` to `:30`, `:36` to `:130`) | all Mortem memories | Hemorrhage: `TEAR` and `MORTEM_BURST`; Exsanguinate: `EXTRACTION` and `MORTEM_BURST`; Grave Debt: `MORTEM_BURST`, `EXTRACTION`, `GRAVE_REFUND`; the Bell: `MORTEM_BURST` per body; Communion: `COMMUNION` flows; Lignum: `LIGNUM` flows; the Sickle and `conjure_axe`: `MORTEM_CONJURE` | Hemorrhage: `MORTEM_LOOK_1`; Exsanguinate: `MORTEM_LOOK_2`; Grave Debt: `GRAVE`, `MORTEM_LOOK_5`, `GRAVE_REFUND`; the Bell: `MORTEM_LOOK_6`; Communion: `COMMUNION` with `to` the echo's chest; Lignum: `MORTEM_LOOK_3` over a few points; the Sickle: `DRAIN` and `MORTEM_BURST`. `conjure_axe` is Ferric's: its echo keeps sending `MORTEM_CONJURE` until the Ferric brief moves it, so the case stays on a pass-through until then (see "Registrations") |

Every look is built so a cue with no keyed player (a burst, an echo, Vesper's points) still draws, rooted on the cue's
points.

**Round.** Wave 1, after the looks they point at (Exsanguinate's and Carrion's in the pilot).

### Stills (filled by the builder)

For each look above, the builder records here the final stills (one line each: file and what it shows) and what still
reads weak. Those lines go to the Mortem play row in `docs/OPEN_QUESTIONS.md`.

Another player's view (Task F1) is captured for the looks other clients rebuild from cues: the reaping cut, the Hunger's
tether, the Dead Pledge, Gravewalk and the Lignum crawl.

## 6. Corrections to the appendix

**Dropped (not rebuilt):**
- *Mortem cast impact and outpouring:* out of scope by the spec's calls (the cast impact and outpouring stay as built,
  RV-23 and D-20).
- *bloom_of_rot:* at the bar. It reads as rot, mold and fruiting fungus (survey: "yes: bracket fungus, rot", the best of
  the R casts), and its being drawn in Putriciel's growths, rot and fire is the D-1 canon design, not a slip: a gift is the
  Saint's own move made the player's (`docs/HEMOMANCY_REFERENCE.md` line 2329, `docs/SAINT_MAUSOLEUMS.md` "The gifts").
  The Ignition's fire is its Flammeus secondary at the mechanic's own moment, the purifier's fire. The builder takes its
  "before" stills and confirms the read at 16 blocks; a failure there goes to the play row, not to a rebuild. G1's
  `BloomOfRotLook` stays a pass-through that draws today's look, and none of its drawing is deleted or stored.
- *funeral_bell dormant solid bell:* not a look. It is folded into 5.11 as an asset to lift, then stored.
- *conjure_sickle, the blade and its cuts:* the model, motions, hook and weapon-art hits are weapon looks the owner
  accepted, and the flick (`WEAPON_CONJURE`) is an RV-23 conjure. Only the Blood Hook drain is in scope (5.16).

**Changed:**
- *lignum_mortis, canopy_mortis, worked_lignum:* the crawl is drawn today, as the shared Blood Structure feed shell tinted
  from red to dark green (`BloodStructureFeedWarpRenderer.java:55` to `:57`, `:126` to `:133`), not "not drawn at all". The
  `LIGNUM` flow has no cards (`BloodFlowEffects.java:48`, so the survey's "two FOCUS cards" is wrong). The gap stands: it
  reads as a blood shell, not rot in wood.
- *funeral_bell:* the shell is four crossed planes of shape 7 (`FuneralBellGeometry.java:115` to `:119`), not one
  camera-facing card. Its A grade rests on code only; no still earned it. The appendix also missed that the bell hangs
  over the caster on a rope rising into nothing, a detached construct the visual standard forbids; 5.11 grows the new
  bell out of the ground round the caster instead.
- *hemorrhage:* the drops fall into a pool card, not onto scattered cards. `WOUND` is keyed only by Hemorrhage in play,
  but the ground-blood spill landing sends it as a burst and late trackers get it for any Blood Loss, so Hemorrhage moves
  to its own form and `WOUND` keeps today's drawing (section 5, "`WOUND`").
- *exsanguinate (R):* its look plays only on a kill (`ExsanguinateManip.java:108` to `:109`). Its wrench is specified in
  the Hunger's section (5.7) and drawn by G1's `ExsanguinateWrenchLook`.
- *carrion_communion:* the flows are Hemomancy's own `BloodFlowEffects` ribbons on the Mortem material, not HutosLib's;
  the Sculpting gives no blood, so the new look has no red.
- *fruiting_contagion:* `MortemStatusVisuals` is a server sender, not a look class; the infection is drawn by
  `AnimusMortemGeometry` `ROT_INFECTION` and skin style 3, both in 5.12.
- *dead_pledge* and *gravewalk:* their R casts send the same cues as the moveset (`DeadPledgeManip.java:39` to `:41`,
  `GravewalkManip.java:39` to `:41`); one look each serves both.
- *entity casts* and *somatic_loom_echo:* one section (5.17). Two of Vesper's casts already draw bespoke geometry (the
  Bell and Contagion), so "no Mortem form at all" goes too far; the Sickle's echo moves off `MORTEM_CONJURE`, but the
  Ferric `conjure_axe` echo still sends it, so its case is not deleted in this brief.
- *Hunger (moveset heavy):* the threads are 0.022 to 0.075 wide (`HungerDrawGeometry.java:105` to `:123`), which is why
  they vanish; 5.7 sets the new widths.

**Added (missed by the appendix):**
- *Necrosis spent, the Mortem payoff* (`SchoolCombatEvents.java:253`, `SchoolReactions.java:97`): the shared burst kept as
  the school-state payoff, restyled to the identity (5.15), as the spec's section 1 asks.
- *Grave Debt's call and refund* (`SchoolHitHelper.java:212`, `:232`): moments of the Grave Debt row that borrowed the
  shared burst and a shared flow (5.9).
- *Funeral Bell's toll on each body* (`FuneralBellManip.java:46`): borrowed the shared burst (5.11).
- *Insatiable Hunger's eaten heal* (`HUNGER_COLLAPSE`, `ManipulationStatusEvents.java:38`): a moment of its row (5.6).
- *Lignum's felling* (`MORTEM_LOOK_3`): the release had no look but debris and an accent particle (5.1).
- *The Drudges' four Mortem actions* (`DrudgeActions.java:424` to `:462`): they draw nothing today (5.17).
- *The late onlooker's wound* (`MortemStatusVisuals.tracking`): a resend so the rotting wound survives a new tracker.
- *The renderer's floor patches* (`ManipulationVisualRenderer`, `ThermalSurface`): sludge patches laid under `COMMUNION`,
  `BLACKHEART_RUPTURE` and `MORTEM_BURST`, part of those looks today; they go with the old drawing (5.2, 5.10, 5.15).

## 7. Out of scope, for this school

- The ground-blood waking (`RotBedGeometry`, `MoldMantleGeometry`, `FruitingBodyGeometry`, `MortemWaking*`): the bar, not
  touched. Their weak spots (the wet crimson pool rim, the faint thread, the hairline root cord) are play rows GB-8 to
  GB-16.
- The cast impact (`CastImpactGeometry.blobs`, Mortem's three pool cards) and the cast outpouring (`OutpouringRenderer`,
  `OutpouringSim`, `MortemTracks`).
- The RV-23 basics: Blood Rush, Sanguine Ward, Sanguine Mending, the conjures (the Sickle's flick included), the avatar's
  manifest. The plain Projection stream Lignum rides on is the plain verb's.
- Saint and boss fights: Putriciel's fight and kit, and Bloom of Rot (section 6); Vesper's fight beyond the cue shapes in
  5.17.
- Items and weapon looks: the Living Sickle's model, motions, hook and hits.
- `WOUND` (the spill landing and the late-tracker resend) and skin style 0: kept as drawn today; no brief in this pass
  rebuilds them.
- The Necrosis school-state mark (`SchoolStateVisuals`, `SchoolStateMarks.necrosis`) and the Mortem ambient particles
  (`ManipulationAmbientParticles`): not flagged, not touched.
- Casting animations, poses (`MortemMovesetPlayerPose`), the Gravewalk vignette and sounds.
- Mechanics: no number, timing, input, cooldown, price, damage, reach or target changes. The only common-side edits are
  cue edits: which form a sender uses and the cue's points, radius and count (section 5, "Reserved forms"), the cues
  added where an entity cast or a Lignum felling drew nothing, the retire of `MORTEM_LOOK_1` beside `WOUND`, the
  tracking resend, and the `COMMUNION` and `TEAR`/`EXTRACTION` flows Mortem stops sending. Outside the Mortem package
  the client edits are only `MortemSkinLayer` (style 4) and the `PLAIN` hand-off in `BloodStructureFeedWarpRenderer`.
- HutosLib is frozen.
- Entity casts share the new looks (Vesper, the Wills, the Drudges, the Loom echoes).
