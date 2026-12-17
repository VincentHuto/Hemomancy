# Flammeus look brief

Status: written 2026-12-07 for Task G3 of `docs/superpowers/plans/2026-12-07-manipulation-looks.md`. Nothing here is
built. This brief is the instruction for every author and builder of a Flammeus look in this pass and the yardstick its
reviewer judges by. Sources: the spec `docs/superpowers/specs/2026-12-07-manipulation-looks-design.md` (lines marked
(owner) are the owner's), its appendix, the survey `.superpowers/sdd/2026-12-07-manipulation-visuals/school-flammeus.md`
and `check-flammeus.md`, `docs/MANIPULATION_VISUALS.md`, and the code as it stood on 2026-12-07. Where this brief and
the appendix disagree, this brief wins (section 7 lists why). Where this brief and the code disagree on a number, the
code wins and the brief is corrected. A second reader checked it against the code on 2026-12-07 (G3 step 2) and
corrected it in place.

Paths in this brief are under `src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/` or `docs/`.
Line numbers are those of 2026-12-07.

## 1. Identity and what it must not be

**Identity (owner, from the spec's table): blood that burns. Crimson flame rising out of blood.**

**It must not read as:** orange fire on lava, or a vanilla fire recolour.

What that means in a still:
- Every flame has blood under it or in it. A tongue rises out of a wet dark root, a pool under the fire is dark blood
  with crimson heat seams, a stream that burns is blood at its core. Fire standing on nothing, or on an orange molten
  card, is off identity.
- The heat runs **crimson to near white**: dark clot, crimson, rose, then a pale pink-white at the hottest point. It
  never passes through orange, amber or yellow.
- Smoke is sooty and near black at the tips, as the flame shader already draws it. It is never grey cloud standing in
  for the look.
- The bar is the ground-blood waking (`client/render/world/WokenFlameGeometry`, `FlameSpurtGeometry`,
  `NapalmGeometry`): crimson teardrop tongues standing on a dark blood pool, each on its own flicker, with named emerge,
  hold and fray phases. Read those three classes before building anything.

**Measurable colour rule (the reviewer checks it on every still).** No drawn pixel of a Flammeus look has a hue between
10 and 60 degrees (orange to yellow). In every new shader branch, the blue channel is at least the green channel minus
0.02 at every heat. The orange constants of today's shaders (the molten seams `(0.96, 0.16, 0.007)`, the molten glints
`(1.0, 0.28 to 0.36, 0.016)` and `(0.95, 0.36, 0.03)`, the glass rim `(0.85, 0.49, 0.35)`) are never used by a
Flammeus look again: new looks draw on the new shapes of section 3 instead.

**The lava test.** Each school still set includes one shot with a 2 by 2 vanilla lava pool and a vanilla fire block 6
blocks to the side of the look. The reviewer must be able to say which is the Flammeus look from colour and silhouette
alone, by day and by night.

**Read unlike these, and name them when reviewing:** plain blood and the Blood Lash (red liquid, no flame); Lux (a
plain glow, a white bar); Congeatio's cruor glass and shards (cold, clear or pale); the Steeple's ghostflame (white over
pale blue); vanilla fire and lava. Inside the school, each manipulation must read unlike the others: the Ignition is not
the Rebuke is not the Updraft's blast, and none of them is a copy of the woken flare.

## 2. Staging for stills

The looks review client (Task G2, `looksReviewClient`, `-PlooksOnly=flammeus` or an id) stages every shot like this.

- **Time:** day is `/time set 6000` with clear weather; night is `/time set 18000`, clear, with no torch, lantern or
  other light in frame. At night the look's own glow must carry it.
- **Floor:** a 25 by 25 slab of `minecraft:smooth_stone` (pale neutral grey). It shows crimson against orange honestly
  and lets char and scorch read. Ground looks (Furnace Veins, the Ignition, the Updraft's scorch, the painted cells,
  the Cautery splash) take one extra day shot at 8 blocks on `minecraft:grass_block`, the ground players stand on.
- **Lava test props:** the 2 by 2 lava pool and the fire block of section 1, 6 blocks to the caster's left, in one shot
  per look at 8 blocks by day and by night.
- **Bodies:** zombies with `NoAI`, `Silent` and `PersistenceRequired`, turned to face the caster.
  - Line looks (Searing Lash R, the sear, the lash): three zombies at 3, 5 and 7 blocks along the caster's look.
  - Area looks (Sanguine Ignition radius 5, Cauterizing Rebuke radius 4, the Updraft R radius 4, Vitric Combustion):
    four zombies on a ring of 2.5 blocks round the look's centre, and one at 4.5 blocks so the edge of the reach shows.
  - Body looks (Phoenix Debt, Cauterizing Rebuke, the Pyretic Forge R in hand): the caster faces the third-person camera
    three quarters on, so the chest and the main hand show.
- **Props per look:** listed in the look's own section.
- **Cameras:** first person from the caster's eyes, and third person from an observer placed at 8 and at 16 blocks from
  the look's centre, eye height plus 2, 35 degrees off the caster's look line on the caster's right. Every moment named
  in a section is shot in both views, by day and by night, at both distances.
- **Another player's view:** for the looks other clients rebuild from cues (the sear, the lash, the Cautery guard, the
  Updraft move, the vitric seed, Flame Paint, the held Pyretic Forge and Furnace Veins, Flame Kindle), one extra set from
  the second client of `tools/review/review-onlooker.ps1` (Task F1).
- **Freeze check:** one still per look under `/tick freeze` mid-hold; the look must hold still.

## 3. Materials and shapes

### What Flammeus draws on today

| Material | Render types | Shader files | Shape ids in use |
| --- | --- | --- | --- |
| `LuxUmbraBatch.Material.FLAME` | `ThermalRenderTypes.FLAME` (`thermal_flame`), `STEADY_FLAME` (`thermal_flame_steady`, the same shader at 0.45 pace, braziers) | `assets/hemomancy/shaders/core/world/manipulation_flame.{json,vsh,fsh}` | 0 tongue (`flameRibbon`, `fire`); 1 smoke; 2 and any id above 1.5 except 3, 40 and 41: the soft crimson ember glow (so `FOCUS` 4, `BEAM` 5, `SLASH` 7 and the rest draw as glow here); 3 the torch palette; 40 the Steeple's ghostflame; 41 its ground glow |
| `LuxUmbraBatch.Material.MOLTEN` | `ThermalRenderTypes.MOLTEN` (`thermal_molten`) | `manipulation_molten.{json,vsh,fsh}` | 0 flat pool with a soft border; 1 lit faceted chunk; 2 and above: dark crust chunk (so a `FOCUS` card draws a hard square) |
| `LuxUmbraBatch.Material.GLASS` | `ThermalRenderTypes.GLASS` (`thermal_glass`) | `manipulation_glass.{json,vsh,fsh}` | 0 thin pane; 1 and above: bevelled pane |
| `ThermalRenderTypes.SKIN` | `thermal_skin` (entity format) | `ShaderInit.MANIPULATION_SKIN` | the Cauterizing Rebuke's skin glow (`client/render/layer/ThermalSkinLayer`) |

All are built once through `SchoolRenderTypes.create` on one `Clock` (`ThermalRenderTypes:10-19`). Toolkit:
`ThermalGeometry.flameRibbon`, `tongue`, `fire`, `smoke`, `shard`, `chunk`, `clot`; `ThermalSurface`;
`ThermalFragments`; `ThermalParticles`; `HemoParticleData.ember` and `emberSpark`.

**Other users of these shaders, which must not change:** the waking looks, `CastImpactGeometry` (impact layers draw
`FOCUS` 4 and `BEAM` 5 on the flame material), the outpouring, `SteepleFlames` (40, 41), `BrazierFlames`, `PyreFlames`,
`LivingTorchFlames`, `WeaponConjureGeometry`, `WeaponTrailRenderer`, `ParoxysmSurgeGeometry`, `PutricielFlameGeometry`,
`PutricielTelegraphPass`, `PutricielOfferingGeometry`, `TelegraphCanvas`, `SchoolStateVisuals`, `CanonGiftDraw`,
`ThermalGeometry.BOMBARDIER_SWEEP` (a mob), and Congeatio's strand shards on `GLASS` (`StrandRenderer` crack and
eruption). This is why the shaders are add-only.

**Plain blood.** After Task G1 the blood that today draws on `Material.ANIMUS` in Flammeus looks (`NapalmGeometry`,
`FlameSpurtGeometry`, the `StrandRenderer` eruption pool) is the plain-blood material, `LuxUmbraBatch.Material.PLAIN`.
New Flammeus looks draw blood on `PLAIN`, never on the new Animus material.

### New shapes (add-only)

No new render type is needed: every new shape rides an existing render type. No existing shape id changes how it
draws. Each new id gets its own `abs(shape - N) < .5` branch, and uses only GLSL constructs the three shaders already
use (no new features; plan "Review focus" 5).

**A branch placed first does not stop the later ones.** The catch-alls are threshold tests that run for every id above
them: in the flame shader `shape>1.5 && !torch && !ghost` (the ember glow) and `shape>.5 && !torch && !ghost`; in the
molten shader `shape>.5` and `shape>1.5`; in the glass shader the `shape>.5` bevel. A new id of 20 or 42 would run them
too. So each shader gets one flag for its new ids (as the flame shader already does with `torch` and `ghost`), and the
catch-all conditions gain `&& !<flag>`. Ids 0 to 41 draw exactly as before; that is the add-only proof the reviewer
checks.

Shape ids are numbered after the ids in use, with a gap above the shared toolkit constants (0 to 15,
`LuxUmbraGeometry:16-21`) that callers pass on these materials. A first check on 2026-12-07 found no shape constant of
16 or above passed on these three materials except `SteepleFlames.GHOST` (40) and `GHOST_GLOW` (41); before claiming an
id the author repeats it over every caller of `Material.FLAME`, `Material.MOLTEN` and `Material.GLASS`, literal
arguments included, and records the result in section 9. The Flammeus shape constants live in one class,
`client/render/world/looks/flammeus/FlammeusShapes`.

**The Flammeus ramp** for every new branch: char `(0.10, 0.01, 0.025)`, clot `(0.30, 0.004, 0.03)`, crimson
`(0.82, 0.04, 0.08)`, rose `(1.0, 0.30, 0.40)`, hot core `(1.0, 0.82, 0.88)`. Heat moves along this ramp only.

Flame shader (`manipulation_flame.fsh`):

| Id | Name | What it draws |
| --- | --- | --- |
| 42 | `BLOOD_FLAME` | A tongue laid along a spine like shape 0, whose root (the bottom 28 percent of the card's height) is wet dark blood with a moving glint, catching into crimson flame at a bright ignition line and burning to sooty tips: every tongue visibly rises out of blood. |
| 43 | `FLAME_SHEET` | A wide band of flame for columns, walls and domes: across the card three to five seeded tongue heads along the top edge, a dense crimson body below, a blood-dark root, so one strip of quads reads as a burning curtain and not one wide tongue. |
| 44 | `HEAT_CORE` | A hard incandescent core: an opaque hot-core disc with a crimson rim and a slow seeded flicker, edge-masked so it never shows a square; it holds in daylight where the ember glow (2) washes out. For knots, hammer beats, the fuse spark and hearts. |
| 45 | `CHAR` | A ground decal of burnt blood: matte char crust with an fbm-cut, never round, edge and crimson ember flecks that flicker with `HemoTime`; fades by vertex alpha. For scorches, spent paint and burnt-out lines. |

Molten shader (`manipulation_molten.fsh`):

| Id | Name | What it draws |
| --- | --- | --- |
| 20 | `BURNING_POOL` | A flat pool of dark wet blood with Voronoi heat seams on the Flammeus ramp (crimson to rose, hot core only in the thinnest seam) and crimson bubble lips, with shape 0's soft fbm border. Replaces shape 0 wherever a Flammeus look lays a pool. |
| 21 | `HOT_CLOT` | A solid lit chunk (as shape 1) of glossy crimson clot split by glowing seams, its glint rose and hot core, never orange. |
| 22 | `CRUST` | A solid dark chunk (as shape 2) of char crust whose cracks still glow crimson; cooling is drawn by crossfading 21 to 22, not by a new vertex channel. |
| 23 | `SEAM` | A ribbon shape: dark blood at both long edges, a crimson-to-hot-core line down the middle that flows along the length with `HemoTime`. For whip cores, tethers, the sear's rod, vein lines and wing bones. |

Glass shader (`manipulation_glass.fsh`):

| Id | Name | What it draws |
| --- | --- | --- |
| 20 | `VITRIC_PANE` | Blood fired to glass: smoky near-black crimson body at alpha 0.45 to 0.7 so it reads as a solid at 16 blocks, an inner fracture web glowing crimson to rose, a crimson rim light; no peach rim, no glint brighter than the hot core. |
| 21 | `VITRIC_BEVEL` | The same body with the bevel faces lit crimson and opaque; for lumps, spines and flying shards. |

**Surface sampling.** `ThermalSurface.update` (`client/render/world/ThermalSurface:29`) samples the ground only for a
fixed list of forms (`FURNACE` and `IGNITION` among them). A look on a reserved form that lays anything on the ground
(the Ignition's jets, the Rebuke's spokes, the painted cells, the Expulsive blast) either has its form added to that list
(add-only, under the build lock) or samples the ground itself; it never draws at a flat height over steps or slabs.

**Ownership.** The flame, molten and glass shader files are Flammeus's for this pass. Congeatio uses `GLASS` for its
strand shards but must take any new ice shape on its own cruor or rime shaders, never on `manipulation_glass.fsh`. The
builder checks the Congeatio brief for a clash before applying either school.

**Proof.** The shapes are written first in the pilot round and proven by one client launch (a still of each new shape
on a test card) before any look uses them. glslang alone is not proof.

## 4. Accent pair and where plain blood may show

The base tint stays white (`0xFFFFFF`); the shader gives the hue. Flammeus's two accents replace the Riposte pair for
this school:
- **Hot core `0xFFD8E0`**, a near-white pink, for the hottest highlight: a core line, a fuse spark, a hammer beat.
- **Char `0x2E060C`**, burnt blood, for depth: sooty undersides, spent paint, a cooling crust.

The Riposte core `0xFFD2C4` is peach and the waking's `EMBER_RED` `0xFF5A3A` is orange-red; neither is used by a new
Flammeus class. Contrast comes from translucent flame over opaque blood and crust, as the Riposte standard says.

The colour rule covers everything a Flammeus look sheds, not only its quads. Today three things outside the look
classes break it, and each is fixed with its look:
- `FurnaceVeinsSculpting.EMBER` `(255, 110, 40)` (`:49`, sent at `:113`): orange embers (6.18).
- `ManipulationMotes:105`, `GLASS` fragment motes `0xF7B599`: peach, hue 18 degrees (6.8).
- `ManipulationBoundaryStyle:12-18`, the range rings drawn round `FURNACE` (`0xD3754D`) and `UPDRAFT` counts 3 and 4
  (`0xFFD6A0`, `0xFFAF8A`): orange and amber rings (6.12, 6.17).

Embers from `HemoParticleData.ember` take a ramp colour (crimson or rose), never `EMBER_RED`.

**Plain blood shows only where the mechanic is blood:**
- the caster's own blood at the root of a flame it feeds: the painted cells, the Forge's pour round the held stack, the
  Ignition's jets before they catch, the Updraft's kick at the soles, Furnace Veins' vein lines;
- the core of a stream or body that is blood: the Searing whip, the Cautery slug and drink, the Vitric charge's bead
  before it fires;
- drops shed from a burning stream or orb.

It never shows as a glow, a smoke, a ring, a pool laid for colour, or on the Animus material. A secondary Temper
(Animus on Crimson Flame, Ignition, Rebuke and Searing Lash; Ferric on Pyretic Forge; Ductilis on the Updrafts) shows,
if at all, only as a minor accent at its moment (spec), never as the body of the look.

## 5. Rules every Flammeus look follows

- Its own `<Name>Look` class in `client/render/world/looks/flammeus/`, registered only from `FlammeusLooks.register()`
  (Task G1). The shared drawing helpers of this school live in the same package (for example `FlammeusDraw`); a look
  never calls another look's class and never another school's.
- Pure timing in a rules class with no Minecraft types and a JVM test; a source-contract test of its hook.
- Server owns timing: every moment below comes from the code. No look changes a number, a window or a send that the
  mechanic reads. Where this brief changes a cue (a new reserved form, a count, attached instead of burst), it is a
  visual cue only and is called out as "Cue change".
- Seeding by `CueSeed.of(packet, salt)`. `SearingLashGeometry` (`packet.from().hashCode()`) and `PhoenixDebtGeometry`
  (entity id) do not today (VX-5); both are fixed here.
- Fray, never pop: a look ends by guttering (tongues shorten, the root darkens to char, smoke rises), over at least the
  last quarter of its life.
- Widths that must read at 16 blocks: a tongue's half-width is at least 0.15 (the waking uses 0.17 to 0.25); a body
  ribbon at least 0.09; anything thinner is only an inner hot line inside a wider body.
- First person: skip the near part of anything that leaves the hand, drop soft glow cards near the hand, lower the look
  so it never walls off the view.
- No rings on blood, no funnels, no vacuum shapes. Radial spreads are uneven, seeded, with gaps.
- No vanilla particle. Embers come from `HemoParticleData` or geometry.
- At most about 1,500 quads at a look's peak; each section gives its cap.
- Every old drawing a look replaces is stored in `removed_assets/2026-12-07-manipulation-looks/` with a manifest line
  when no sender is left; a shared form another system still sends keeps its drawing (named in the section).
- Existing look pins move with the look: `FlammeusMovesetVisualSourceTest`, `ThermalGeometryTest`,
  `PhoenixDebtGeometryTest` and `FlameTongueTest` pin today's classes and hooks. Cue pins move with their cue:
  `ThermalVisualGameTests:65` requires Sanguine Ignition to send `IGNITION` (it becomes `FLAMMEUS_LOOK_5`, 6.7);
  `ManipulationBoundaryStyleTest:12-21` pins the `FURNACE` and `UPDRAFT` range rings (they go, 6.12 and 6.17); the
  groundwork's `SchoolLooksTest:92-98` pins `FLAMMEUS_LOOK_1` to `_3` on the Updraft placeholders (see "Reserved forms").
  A pin on a look is moved to the new class; a pin on a mechanic is never touched.
- **A cue with no body draws at `from`.** Many senders send a form with no entity (entity id -1): every Loom echo
  (`EchoFx.cue` and `burst`, `client/render/tile/harbinger/crafting/echo/EchoFx:51-61`), Vesper's variants
  (`VesperManipulationCaster:44-130`, all bursts except `SELF_BUFF`, `DEBUFF`, `WALL` and `FREEZE`) and the bursts. A
  body-anchored look (the forge, the Rebuke, the Updraft column, Furnace Veins, Phoenix Debt, the Searing whip) must
  draw such a cue rooted at `from` (and aimed at `to` where the look has a direction), using the fallback frame
  `casterFrame` builds when the source is null, never skip it and never throw. Each section names its entity-less senders.
- **Shared files.** Cue changes live in `common/` files (the manipulation classes, `EntityCasts`,
  `VesperManipulationCoverage`, `DrudgeActions`), and some Flammeus drawing lives in shared client files
  (`StrandRenderer`, `ThermalGeometry`, `ThermalEchoCasts`, `ManipulationBoundaryStyle`, `ManipulationMotes`,
  `ManipulationBloodFormation`, `ThermalSurface`). The author writes only the Flammeus lines of a shared file; the builder
  applies them under the build lock and leaves every other school's branch as it is. `ThermalGeometry`'s Congeatio
  cases, `StrandRenderer`'s other schools and the plain lash are not touched.

### Reserved forms

Task G1 reserves `FLAMMEUS_LOOK_1` to `FLAMMEUS_LOOK_8`. This brief uses six:

| Form | Look | Why a new form |
| --- | --- | --- |
| `FLAMMEUS_LOOK_1` | Crimson Flame Conjuration's R cast | `FLAME_CONJURE` is also the painted cell, Flame Kindle and the Living Torch's Loom echo |
| `FLAMMEUS_LOOK_2` | a painted flame and its flare | the painted cell must be told apart, and the flare must end it |
| `FLAMMEUS_LOOK_3` | Flame Kindle's catch | `FLAME_CONJURE` stays for the torch echo (a conjure, out of scope) |
| `FLAMMEUS_LOOK_4` | Pyretic Forge (R, held, entity) | `FORGE` is also the Brazier Transmutation rite (`common/rite/brazier/BrazierTransmutationRite:119`), out of scope |
| `FLAMMEUS_LOOK_5` | Sanguine Ignition | `IGNITION` stays as the Searing payoff burst |
| `FLAMMEUS_LOOK_6` | Cauterizing Rebuke's R cast | today a clean cast sends only the shared `IGNITION` |

`FLAMMEUS_LOOK_7` and `_8` stay spare. The groundwork already maps all eight to `FLAMMEUS` in
`ManipulationMaterials.forForm` (the reserved-forms case at the end of the switch); the builder checks each form's height
in `ManipulationBloodFormation` (`:33`) so the shared formation beads do not draw at a wrong height.

**The groundwork's placeholders on `_1` to `_3` are released.** G1's `FlammeusLooks` registers `FLAMMEUS_LOOK_1`, `_2`
and `_3` to `SoaringUpdraftLook`, `SuspendedUpdraftLook` and `ExpulsiveUpdraftLook`, which draw the old `UPDRAFT` look;
nothing sends those forms. This brief draws the three forms through `UPDRAFT`'s count (6.12, 6.21) and needs six forms
of eight, so the Flammeus author removes the three registrations and classes (their mode drawing joins
`ScaldingUpdraftLook`) and moves the pin in `SchoolLooksTest:92-98` (it lists `FLAMMEUS_LOOK_1` to `_3` as held and
asserts `FLAMMEUS_LOOK_1` is not solid) to the new registrations. Afterwards `FlammeusLooks` registers:

| Form | Look class | Draws |
| --- | --- | --- |
| `FLAMMEUS_LOOK_1` | `CrimsonFlameConjurationLook` | 6.1 |
| `FLAMMEUS_LOOK_2` | `PaintedFlameLook` | 6.3 cells and flare |
| `FLAMMEUS_LOOK_3` | `FlameKindleLook` | 6.2 |
| `FLAMMEUS_LOOK_4` | `PyreticForgeLook` | 6.4 to 6.6 by count |
| `FLAMMEUS_LOOK_5` | `SanguineIgnitionLook` | 6.7 |
| `FLAMMEUS_LOOK_6` | `CauterizingRebukeLook` | 6.10 |
| `FLAME_CONJURE` | a look that keeps today's `ThermalGeometry` drawing | the Living Torch's echo only |
| `FORGE` | a look that keeps today's `ThermalGeometry` drawing | the Brazier Transmutation rite only |
| `IGNITION` | `SearingPayoffLook` | 6.13 |
| `CAUTERIZE` | a look that draws nothing | the skin glow stays in `ThermalSkinLayer`; the form stays registered because `ManipulationLookGuardrailTest` requires every in-scope form to have a Flammeus look |

Every other form keeps the class G1 gave it.

## 6. The looks

### 6.1 Crimson Flame Conjuration, R cast (`crimson_flame_conjuration`, R cast). PILOT

**Moments.** `common/manipulation/flammeus/CrimsonFlameConjurationManip:79` places a `crimson_flames` block on the
aimed face (range 16) at tick 0; `:86-88` sends `FLAME_CONJURE` as a burst from the block's bottom centre, radius 0.7,
30 ticks. The cue lifecycle (`ManipulationLifecycle`) gives a 7.5 tick entrance and a 7.5 tick exit. The block then
burns on as a block. Entity casts: `common/manipulation/EntityCasts:107` sends the same burst.

**Today.** `ThermalGeometry:164-173`: seven 0.1-wide tongues on a 0.34 ring at three heights, a wreath authored round a
body, reused round a fire block. At 16 blocks a few red specks.

**Becomes.** The blood is thrown and catches. Ticks 0 to 3: a fist-sized gout of plain blood lands on the face and
splashes flat (a `PLAIN` splat of 0.6 blocks with three or four droplets thrown short); ticks 2 to 8: it ignites from
the middle out, `BLOOD_FLAME` tongues 1.0 to 1.6 tall standing up out of the splat with a pale `HEAT_CORE` flash at
ignition; ticks 8 to 22: the tongues settle to the height of the block's own fire and lick into it, so the cast and the
block read as one fire fed by blood; ticks 22 to 30: the splat chars (`CHAR`) and the tongues sink into the block's fire.
At 16 blocks it reads as a tall crimson flare on a dark splash. Cap: 300 quads.

**Cue change.** `CrimsonFlameConjurationManip:86-88` and `EntityCasts:107` send `FLAMMEUS_LOOK_1` with the same
arguments. The Loom echo `client/render/tile/harbinger/crafting/echo/ThermalEchoCasts:43-47` cues it too. The Drudge's
cue (section 7) lands where no fire block is placed, so from tick 22 the tongues gutter to char on their own instead of
sinking into a block's fire.

**Replaces.** The R cast's use of `ThermalGeometry`'s `FLAME_CONJURE` case. That case stays (the torch echo still sends
it).

**Staging.** Aim at the floor 6 blocks ahead. Moments shot: 2, 6, 14, 26.

### 6.2 Crimson Flame Conjuration, Flame Kindle (narrow held Sculpting). WAVE 1

**Moments.** `common/manipulation/flammeus/FlameKindleSculpting`: a pulse every 10 ticks (`CADENCE`, `:42`) lights up to
`PER_PULSE` (2) times the pulse's work scale, rounded up and at least one, of the unlit candles, candle cakes or
campfires within 2 blocks of the aim, nearest first (`:101-109`), each with a `FLAME_CONJURE` burst at the light,
radius 0.4, 18 ticks (`:107`). Aimed at TNT it primes it and sends `IGNITION` radius 0.6, 16 ticks (`:123`).

**Today.** The same body wreath as 6.1, shrunk round a candle. No look of its own.

**Becomes.** A bead of the caster's blood arrives at the wick and catches: ticks 0 to 3 a glossy `PLAIN` bead drops onto
the wick from above, ticks 3 to 8 it flares into one `BLOOD_FLAME` tongue twice the light's height with a `HEAT_CORE`
spark, ticks 8 to 18 the tongue shrinks into the light's own flame and leaves a short curl of soot smoke. Small by design: at 8
blocks a clear flare per light, at 16 a spark. The TNT prime keeps `IGNITION` (6.13). Cap: 60 quads a light.

**Cue change.** `:107` sends `FLAMMEUS_LOOK_3`.

**Replaces.** Kindle's use of `FLAME_CONJURE`.

**Staging.** Two unlit candles and an unlit campfire 4 blocks ahead. Moments: 2, 6, 14.

### 6.3 Crimson Flame Conjuration, Flame Paint (moveset heavy). WAVE 1

**Moments.** `common/manipulation/flammeus/FlamePaintSculpting`:
- Held: every pulse (10 ticks) sends `FLAME_PAINT_HELD` for 18 ticks (`HELD_CUE_TICKS`, `:71`, `:125`); `end` retires it
  (`:131`).
- Each tick the aim rests on a block, one cell with footing takes a painted flame (`:136-147`): `FLAME_CONJURE` burst at
  the cell's foot, radius 0.5, 100 ticks (`FLAME_TICKS`, `:63`, `:144`); at most 24 standing (`MAX_FLAMES`). A body
  standing in a cell catches every 10 ticks (`:196-203`).
- The flare (attack button, at most every 20 ticks, `:156`): every standing flame rears to 3 blocks (`FLARE_HEIGHT`,
  `:67`), strikes what stands in it and is spent (`:163-175`); each sends `STRAND_ACCENT` `ERUPTION` (Flammeus, Animus)
  at the foot, radius 0.8, 20 ticks (`:171-172`).

**Today.** The held ball (`FlamePaintHeldGeometry`) reads well. Each cell is the 6.1 body wreath. The flare is
`StrandRenderer.eruption` (`:930-980`): a plain ribbon ring over an Animus pool and three tongues. And a spent cell keeps
drawing for the rest of its 100 ticks after the flare spends it, because a burst cue cannot be retired.

**Becomes.** A painted cell is blood laid on the ground that burns: a `PLAIN` smear 0.8 blocks long, stretched along the
direction the paint came from, with four or five `BLOOD_FLAME` tongues (0.7 to 1.1 tall, half-width 0.15) standing out
of it, each on its own flicker; neighbouring cells overlap so a painted line reads as one continuous burning line. Ticks
0 to 4 rise, hold to tick 80, ticks 80 to 100 gutter to `CHAR`. The flare: ticks 0 to 4 the cell's flame rears into a
`FLAME_SHEET` column to 3 blocks with a `HEAT_CORE` flash at its foot, ticks 4 to 10 hold, ticks 10 to 20 the column
collapses into sooty smoke and the smear chars; then the cell is gone. No ring, no pool. Cap: 45 quads a cell, 70 a
flaring cell.

**Cue change.** `:144` sends `FLAMMEUS_LOOK_2` with count 1. `:171-172` sends `FLAMMEUS_LOOK_2` at the same foot with
radius 0.8, 20 ticks, count 2, in place of the `ERUPTION` accent. The client ends a count-1 cell when a count-2 cue
arrives at the same foot. The groundwork has no per-look keying flag, and the renderer's own position keying
(`ManipulationVisualRenderer.accept:64-67`, a fixed list of forms) refreshes a keyed cue in place and keeps its birth,
so the flare would play on the cell's clock. So `PaintedFlameLook` keeps a small session map of flared feet with the
tick each flared (cleared when the level changes, as `accept` clears its cues), stops drawing a cell born before its
foot flared, and the flare cue draws on its own age.

**Kept as is.** The held ball `FLAME_PAINT_HELD` (`FlamePaintHeldGeometry`) is at the bar (section 7).

**Replaces.** The cells' use of `FLAME_CONJURE`; the Flammeus branches of `StrandRenderer.eruption` (`:943-952`,
`:965-967`), which no other sender reaches once the flare moves (only `FlamePaintSculpting` sends a Flammeus
`ERUPTION`).

**Staging.** Paint a six-cell line from 4 to 9 blocks ahead with a zombie standing on the fourth cell. Moments: cells at
2, 40 and 90 ticks; the flare at 2, 8 and 16.

### 6.4 Pyretic Forge, R cast (`pyretic_forge`, R cast). PILOT

**Moments.** `common/manipulation/flammeus/PyreticForgeManip:57-105`: the caster holds a smeltable stack; at tick 0 up to
8 items (times Crimson Mastery) smelt at once and the result goes to the hand (`:77-94`). `:100` sends `FORGE` as a
burst from eye plus look minus 1 (about chest height in front), to the feet, radius 1, 24 ticks.

**Today.** `ThermalGeometry:136-149`: one slowly turning molten chunk 0.42 across over four flat molten cards and four
small tongues, about a block in front of the chest. It reads as a lava block: no pour, no hammer, no quench.

**Becomes.** The forge is the hand. Ticks 0 to 5, the pour: plain blood leaves the wrist and wraps the held stack, and
catches into a crucible of `BLOOD_FLAME` tongues round the fist. Ticks 5 to 14, the forge: the wrap is a `HOT_CLOT` mass
round the stack with three hammer beats at ticks 6, 9 and 12, each a `HEAT_CORE` swell, a short upward flare and a spray
of five ember cards. Ticks 14 to 24, the quench: the mass crossfades to `CRUST`, cracks and sheds flakes, and a curl of
char smoke rises as the finished item shows. At 16 blocks it reads as a burning fist that beats three times. Drawn on the
real palm (`CasterFrame.hand`); in first person it sits low in the hand's corner and drops the ember cards near the eye.
Cap: 350 quads.

**Cue change.** `:100` sends `ManipulationVisuals.attached(player, FLAMMEUS_LOOK_4, 1, 24, 1)` so the look can root on
the caster's hand; the form is body-anchored (it needs the `CasterFrame` the renderer builds for body-anchored forms).
The Loom echo (`ThermalEchoCasts:17`, `:49-52`) sends `FLAMMEUS_LOOK_4` count 1 in place of `FORGE`, with no body: it
draws at `from` (the echo's hands).

**Replaces.** The R cast's and the echo's use of `FORGE`. `FORGE` keeps its `ThermalGeometry` drawing for the Brazier
Transmutation rite, and `ManipulationAmbientParticles.formation`'s forge embers (`:35-38`) stay keyed to `FORGE`, so the
look draws its own ember cards and calls no `forgeEmbers`.

**Staging.** The caster holds 16 raw iron, faces the camera three quarters on. Moments: 2, 6, 9, 12, 20.

### 6.5 Pyretic Forge, held Sculpting (`pyretic_forge`, held). PILOT

**Moments.** `common/manipulation/flammeus/PyreticForgeSculpting`, a pulse every 10 ticks (default cadence):
- On dropped items (`:142-171`): smelts a budget per pulse and sends `FORGE` under the heap, origin sunk by
  `ITEM_FORGE_SINK + FORGE_HEART * ITEM_FORGE_SCALE`, radius 0.45, 14 ticks (`:168-170`).
- On a block with a Pyretic infusion recipe (`:182-206`): progress shows through the infusion veins (out of scope); on
  conversion `:225-227` sends `FORGE` on the block's top, radius 0.8, 20 ticks.
- The heat stream from the hand is `BloodFlowVisuals` `LIVING` (`:177-180`), not this look.

**Today.** A smaller molten chunk and molten cards under the items: a small lava bed.

**Becomes.** On items: an uneven `BURNING_POOL` about 0.9 blocks across under the heap, with six `BLOOD_FLAME` tongues licking up
round (never over) the items so the ore and the ingots stay in view, and one ember pop per pulse. On a fired block:
ticks 0 to 4 its top seam flashes `HEAT_CORE`, ticks 2 to 12 tongues climb its four upper edges, ticks 12 to 20 a skin
of `CRUST` flakes falls off it and smoke rises. Cap: 200 quads.

**Cue change.** `:168-170` sends `FLAMMEUS_LOOK_4` with count 2, `:225-227` with count 3 (same origins, radii and ticks).
Both origins are sunk by `FORGE_HEART` (0.95) times the radius because today's drawing lifts itself by that much
(`ThermalGeometry:139`); the look adds it back, so the pool lies on the floor under the items (`ITEM_FORGE_SINK` 0.14
below their focus) and the fired block's seams on its top face.

**Replaces.** These two uses of `FORGE`.

**Staging.** Eight raw iron dropped 3 blocks ahead; separately, a block that has a `pyretic_forge` infusion recipe (the
builder reads the recipe data for one). Moments: items at 4 and 12; block at 2, 8 and 16.

### 6.6 Pyretic Forge, entity cast (Vesper, Wills). PILOT

**Moments.** `common/manipulation/EntityCasts:411-420`: the caster burns one target (4 damage, 100 ticks of state) and
sends `FORGE` attached to the target, radius 1, 24 ticks (`:417`).

**Today.** A molten cube over the target's feet.

**Becomes.** The 6.4 forge transposed to the struck body: a `HOT_CLOT` mass clamps the body's chest, three hammer beats
at ticks 6, 9 and 12, and the same quench. Count 4 selects it.

**Cue change.** `:417` sends `FLAMMEUS_LOOK_4` attached to the target with count 4.

### 6.7 Sanguine Ignition (`sanguine_ignition`, R cast). WAVE 1

**Moments.** `common/manipulation/flammeus/SanguineIgnitionManip:54-87`: at tick 0 every harmable body within 5 blocks
(`RADIUS`, `:42`) takes 2 (times mastery) and, unless Rime, water or fire immunity refuses, burns for 2 seconds. `:84`
sends `IGNITION` from the feet, radius 5, 18 ticks. Entity cast: `EntityCasts:118`, radius 5, 22 ticks.

**Today.** `ThermalGeometry:73-89`: eighteen golden-angle tongues over molten pool patches and smoke: a crimson bonfire
clump on lava dots. Five other systems send the same burst.

**Becomes.** Superheated blood expelled from the body, catching as it runs. Ticks 0 to 3: eight to twelve seeded jets of
plain blood leave the caster low over the ground, uneven in length and spacing. Ticks 2 to 7: each jet ignites from the
body outward, a `HEAT_CORE` spark running out along it like a fuse with `BLOOD_FLAME` tongues standing up behind the
spark. Ticks 7 to 12: the jets stand as burning lines out to 5 blocks, and every body within reach (read client-side, at
most twelve) gets a tongue climbing it from the feet. Ticks 12 to 18: the lines gutter to `CHAR` streaks and sooty smoke.
At 16 blocks it reads as a crimson star of burning lines with the caster at its heart. It must not read as the woken
flare (a ring) or as Flame Paint (one line). Cap: 1,200 quads.

**Cue change.** `:84` and `EntityCasts:118` send `FLAMMEUS_LOOK_5` with the same arguments. The echo
(`ThermalEchoCasts:18`) cues it.

**Replaces.** The Ignition's use of `IGNITION`; `IGNITION` stays for 6.13.

**Staging.** Area bodies (section 2). Moments: 2, 5, 9, 15.

### 6.8 Vitric Combustion, R cast (`vitric_combustion`, charged R cast). WAVE 1

**Moments.**
- Charge 60 ticks (`common/manipulation/flammeus/VitricCombustionManip:27`). The charge cue is `GLASS_CHARGE`, keyed to
  the caster, from the eye toward the aim, radius equal to the charge fraction 0 to 1, 10-tick life, refreshed at most
  every 4 ticks (`common/network/capa/harbinger/manips/ManipulationChargeVisualPacket:52-60`). It draws about 1.3 to 1.4
  blocks ahead along the look.
- Release (`:59-97`): the blast lands where the look meets a block (range 22) with radius at least 1, base 4 times
  strength times mastery; bodies take up to 8 and are thrown. `:97` sends `GLASS` at the blast centre, radius the blast
  radius, 28 ticks. Entity cast: `EntityCasts:160`, radius 4, 36 ticks.

**Today.** Charge (`ThermalGeometry:90-111`): eleven small panes orbiting a flame card. Blast: thirty flat translucent
crimson panes thrown out by `ThermalFragments`, a flash card and grey smoke: red glass, not combustion, and close to
Congeatio's shards.

**Becomes.** The charge is a bead of the caster's blood fired to glass in the cupped palm (`CasterFrame.hand`), not hung
1.3 blocks ahead of the eye where today's panes orbit: a bead standing in the air ahead of the caster is a detached
construct. The look rides the caster's pose (`anchored()`), and the shared formation beads `ManipulationBloodFormation`
gathers for `GLASS_CHARGE` 1.4 blocks along the aim (`:48`) gather onto the palm instead (that line is Flammeus's, under
the build lock). From 0 to 40 percent a glossy `PLAIN` bead gathering and boiling; from 40 to 80 percent it skins over in `VITRIC_BEVEL` with its fracture web
glowing; from 80 to 100 percent the core shows `HEAT_CORE` through cracks that widen and the bead shudders. The blast:
ticks 0 to 3 a hot-core flash and a burst of `FLAME_SHEET` as a ragged dome at the blast radius; ticks 0 to 12 twenty to
thirty `VITRIC_BEVEL` shards fly out along `ThermalFragments`' paths, each trailing a short `BLOOD_FLAME` tongue; ticks
12 to 28 the dome sinks into sooty smoke and the shards that landed glow and cool (`HOT_CLOT` glints crossfading to
char tint). At 16 blocks: a crimson fireball shedding dark glowing glass. It must read as hot dark glass, never as
Congeatio's pale ice. Cap: 1,000 quads.

**Replaces.** The `GLASS` and `GLASS_CHARGE` cases of `ThermalGeometry` (only Vitric Combustion's cast, its Will cast,
its Drudge and its echo, `ThermalEchoCasts:60-67`, send them; the echo's charge has no body and draws at `from`), and
the peach `GLASS` fragment motes of `ManipulationMotes:105`, which break the colour rule: the case goes, since the look
sheds its own shards.

**Staging.** Area bodies centred 10 blocks ahead. Charge shots at 20, 40 and 58 ticks held; blast at 2, 6, 14, 24.

### 6.9 Vitric Combustion, the vitric seed (moveset heavy). WAVE 1

**Moments.** `common/manipulation/flammeus/VitricSeeds` and `VitricSeedRules`:
- Held: a pulse every 10 ticks (`PULSE_TICKS`), full at 40 charge in four pulses (`FULL_CHARGE`); the held cue
  `VITRIC_SEED` is re-sent each pulse and on moving (`:266-269`), life 14 (`HELD_CUE_TICKS`), radius = charge share.
- Annealed: `VITRIC_SEED_ANNEALED` until the 100-tick fuse runs out (`FUSE_TICKS`, `:273-277`).
- Blown: `VITRIC_SEED_BURST`, 22 ticks (`BURST_TICKS`, `:233-234`); guttered unblown: the same form with radius 0
  (`:122-123`).
- `VitricSeedVisualRules`: `FORM_END` 4, `FLASH_END` 3, `SPINES_END` 12.

**Today.** `VitricSeedGeometry`: a hairline molten tether (0.045 half-width) sagging to a bead of translucent crimson
panes with peach rims: it reads as loose cold glass.

**Becomes.** The bead is one solid: a `VITRIC_BEVEL` lump round a `HEAT_CORE` heart whose beat quickens toward full, its
fracture web brightening with each pulse, `VITRIC_BEVEL` spines out on the Fibonacci spread. The tether is a `SEAM`
ribbon of half-width 0.1 sagging from the Staff head, dripping `PLAIN` drops along its length, cut on anneal with a
spurt of embers at both ends. Annealed it dims to `CRUST` tint and ticks once every half second. The burst keeps its
timeline with the new shards and a `FLAME_SHEET` flash. Cap: 600 quads held, 900 at the burst.

**Also drawn by.** The Living Torch's finisher (`common/item/harbinger/tool/living/LivingFormFinishers:119`) sends
`VITRIC_SEED_BURST`; it takes the new burst.

**Replaces.** `VitricSeedGeometry` (body moved into `VitricSeedLook`).

**Staging.** Aim 8 blocks ahead. Held at 10, 20, 40 ticks; annealed at 20; burst at 2, 8, 16; gutter at 6.

### 6.10 Cauterizing Rebuke, R cast (`cauterizing_rebuke`, R cast). PILOT

**Moments.** `common/manipulation/flammeus/CauterizingRebukeManip:38-62`: at tick 0 the caster purges poison, wither,
necrosis and blood loss (`purged` 0 to 4), pays 1 health each and gains absorption for 100 ticks; every hostile within
4 blocks (`BURST_RADIUS`) takes 3 (times mastery) and 60 ticks of Searing. `:57` sends `IGNITION` from the feet, radius
4, 14 ticks. Only when `purged > 0` does `:60` send `CAUTERIZE` attached to the caster, radius 1, 24 ticks, count
`purged`, which also drives the skin glow (`ThermalSkinLayer:35-46`) and `ThermalStatusVisuals`.

**Today.** A clean cast draws only the shared `IGNITION` clump. A purging cast adds `ThermalGeometry:150-163`: a 0.05
molten seam and five 0.1 tongues on the body, which vanish at 8 blocks. There is no press and no hiss.

**Becomes.** The caster burns the sickness out of their own blood and throws the heat off. Ticks 0 to 4, the press: the
real palm goes `HEAT_CORE` white-pink against the chest and a curl of char smoke hisses off it. Ticks 2 to 10, the seal:
for each ailment purged, one `SEAM` line of burning blood (half-width at least 0.09) runs up the body from the palm (one to four seams), with short
tongues along it, and the existing skin glow plays. Ticks 3 to 10, the throw: the heat leaves as uneven `BLOOD_FLAME`
tongues licking out over the ground in seeded spokes with gaps, reaching 4 blocks by tick 8, and a tongue climbs each
body within reach. Ticks 10 to 24: the spokes gutter to `CHAR` and smoke, the seams darken to `CRUST` lines and fade. A
clean cast plays the press and the throw without seams. At 16 blocks: a burst of crimson tongues round a caster whose
hand is white-hot. Body-anchored. Cap: 700 quads.

**Cue change.** `:57` sends `ManipulationVisuals.attached(player, FLAMMEUS_LOOK_6, BURST_RADIUS, 24, 1 + purged)` in place
of the `IGNITION` burst. `:60` keeps sending `CAUTERIZE` (the skin layer and `ThermalStatusVisuals` read it), and
`ThermalGeometry`'s `CAUTERIZE` seam case draws nothing more, since look 6 draws the seal. Two entity-less senders move
to `FLAMMEUS_LOOK_6` too:
- Vesper's variant (`common/entity/boss/endgame/VesperManipulationCoverage:107`, `Kind.BURN`, `Form.CAUTERIZE`) is not
  a self-cast: `VesperManipulationCaster:117-118` sends a burst at the struck body's middle, radius 1.5, 18 ticks, count 1.
  Its form changes to `FLAMMEUS_LOOK_6` (same arguments); a look-6 cue with no body draws only the throw, its tongues
  licking out from `from` to the cue's radius, with no press and no seams.
- The echo (`ThermalEchoCasts:19`, `:54-58`) sends one `FLAMMEUS_LOOK_6` at the feet, radius 2.0 scaled, 24 ticks, count
  3 (two seams), in place of its `IGNITION` burst and its `CAUTERIZE` cue; the Sanguine Ignition echo that shares the
  method sends `FLAMMEUS_LOOK_5` (6.7).

**Replaces.** The Rebuke's `IGNITION` burst and the `CAUTERIZE` case of `ThermalGeometry:150-163`.

**Staging.** Area bodies at 2.5 and 4.5 blocks. Two casts: one clean, one after `/effect give` poison and wither (count
3). The caster faces the camera. Moments: 1, 4, 8, 18.

### 6.11 Cauterizing Rebuke, Cautery (moveset guard). PILOT

**Moments.** `common/manipulation/flammeus/CauteryGuard`, `CauteryRules`, `CauteryVisualRules`:
- Raised: `CAUTERY_GUARD` attached, 30-tick life, re-sent on every pulse and change of heat (`:404-408`); the raise
  takes 3 ticks (`RAISE_END`); heat to 12 (`HEAT_CAP`).
- A drunk shot: `CAUTERY_DRINK` burst from 1.5 blocks out to the palm, 6 ticks (`:227-228`).
- Release: `CAUTERY_VENT` from the palm to where the slug stops, splash depth 3 blocks, 24 ticks (`:322-323`); the slug
  flies at 2 blocks a tick up to 6 blocks (`SLUG_SPEED`, `SLUG_RANGE`), then the splash spreads over 3 ticks, tongues
  rise over 8, and it frays to tick 24.
- Dropped with heat: `CAUTERY_VENT` radius 0, 12 ticks (`:411-415`).

**Today.** `CauteryGuardGeometry`: a crusted forearm with seeded glowing cracks and a molten palm clot (good); the slug
and the splash are on molten shapes 0 to 2, so the splash reads as red lava patches with dark cracks, and its tongues are
small.

**Becomes.** The guard keeps its build, with the crust on `CRUST`, the cracks on `SEAM` and the palm clot on `HOT_CLOT`.
The drink is a `PLAIN` blood ribbon pulled into the palm, igniting as it arrives. The slug is a `HOT_CLOT` with a short
`BLOOD_FLAME` tail. The splash is a fan of `BURNING_POOL` spatter over the ground with `BLOOD_FLAME` tongues 0.9 to 1.4
tall standing out of it at seeded points (four to eight by heat), which shrink as the spatter chars to `CHAR`. The lost
heat is char smoke off the forearm. At 16 blocks the vent reads as a fan of crimson flame on a dark spatter, never as
lava. Cap: 500 quads.

**Replaces.** `CauteryGuardGeometry` (body moved into `CauteryLook`).

**Staging.** A dispenser with arrows 6 blocks ahead, fired at the raised guard for the drink. Vents at heat 2, 6 and 12.
Moments: raised at 2 and 20; drink at 3; vent at 1, 5, 12, 20; lost at 4.

### 6.12 Scalding Updraft and its three forms, R cast (`scalding_updraft`, `soaring_updraft`, `suspended_updraft`, `expulsive_updraft`). WAVE 1

**Moments.** `common/manipulation/flammeus/ScaldingUpdraftManip:58-106`: needs footing; at tick 0 pushes the caster up
(1.1, Soaring 1.6, Suspended 1.2 with 20 ticks of levitation, Expulsive 0.6) and gives slow falling; every harmable
body within 4 blocks takes a burst and 60 ticks of Searing; Expulsive also throws them out. `:75` sends `UPDRAFT`
attached to the caster, radius 1 (Soaring 0.6, Expulsive 2), 16 ticks (Suspended 25), count = mode 1 to 4. Expulsive
also sends `IGNITION` radius 4, 18 ticks (`:101-102`). Entity cast: `EntityCasts:139`, count 1, 22 ticks.

**Today.** `ThermalGeometry:112-135`: eight or fourteen spiral tongues up a card column; Expulsive adds molten drops and
the shared `IGNITION`. A blob of flame cards at the feet.

**Becomes.** A jet of burning blood from the take-off ground under the rising body. Ticks 0 to 3: a kick of `PLAIN` blood
flung from the soles onto the ground with a hot-core flash; ticks 0 to 10: a `FLAME_SHEET` column from the take-off
point (`packet.from()`) up to the caster's soles, following the body, with a `SEAM` hot line in it; ticks 10 to 16: it
thins and gutters, and a `CHAR` scorch stays at the take-off to the end. Per mode:
- 1 Scalding: a column 0.7 wide.
- 2 Soaring: narrow (0.4) and tall, with a long wake of embers.
- 3 Suspended: the column shortens to a flat cushion of tongues under the feet that holds through the 20 ticks of
  levitation, then fades to tick 25.
- 4 Expulsive: a short column, and a ragged blast of `BLOOD_FLAME` tongues and burning drops running out over the ground
  to 4 blocks in seeded, uneven spokes with gaps (never a ring), with a tongue climbing each body within reach.

The column reads its take-off from `packet.from()` (an attached cue keeps the sender's position there while the renderer
follows the body). An `UPDRAFT` cue with no body is drawn as a column standing at `from` and leaning toward `to`: the
echoes (`ThermalEchoCasts:70-74`, at the feet, count the mode) and Vesper's variants, whose bursts always carry count 1
(`VesperManipulationCaster:106-108`, `LAUNCH`: from the struck body's feet toward 2 blocks above its middle, radius 1.5,
20 ticks; `:73-75`, `PUSH`: from Vesper's feet toward the struck body, radius 3, 18 ticks).

Cap: 700 quads (Expulsive 1,100).

**Cue change.** `:101-102` stops sending `IGNITION`: mode 4 draws the blast. Vesper's variants (`VesperManipulationCoverage:109-111`)
and the echoes (`ThermalEchoCasts:21-24`, `:70-74`, drop its extra `IGNITION` at `:73`) keep `UPDRAFT`.

**Replaces.** The `UPDRAFT` case of `ThermalGeometry`, its `ThermalFragments` branch, and the `UPDRAFT` range rings of
`ManipulationBoundaryStyle:17-18` (an amber 0.7 ring for Suspended, a peach ring growing to 4 for Expulsive): rings on
the look, in orange. The cushion and the blast show the reach; the two cases go and their pins in
`ManipulationBoundaryStyleTest:19-21` move.

**Staging.** Open floor, area bodies for Expulsive. Each mode at 2, 6, 12 (Suspended also 20).

### 6.13 The Searing payoff burst (`IGNITION`, shared school-state burst). WAVE 1

**Moments.** After 6.7, 6.10 and 6.12 move off it, `IGNITION` is sent by the Searing payoff and other catches:
`common/damage/SchoolReactions:98` (every Flammeus reaction), `common/damage/SchoolCombatEvents:254` (Searing consumed:
at the struck body's feet, radius 1, 16 ticks, `:259`),
`LivingFormFinishers:117` (the Living Torch's flare finisher, radius from `LivingTorchBreathRules.flareRadius`),
`common/brewing/AdvancedBrewEffects:105` (reprisal, radius 0.65, 10 ticks), and Flame Kindle's TNT prime
(`FlameKindleSculpting:123`, radius 0.6, 16 ticks).

**Today.** The same golden-angle bonfire clump on molten patches as 6.7.

**Becomes.** Blood catching at a point (spec: a shared burst kept as a school-state payoff is restyled to its identity).
Ticks 0 to 2 a hot-core flash; ticks 0 to 6 a small `BURNING_POOL` splash under the point and five to nine `BLOOD_FLAME`
tongues bursting up out of it, scaled by radius; ticks 6 to the end the tongues sink, embers rise and the splash chars.
One tight flare, unlike the Ignition's star or the Rebuke's spokes. Cap: 250 quads at radius 1.

**Replaces.** The `IGNITION` half of `ThermalGeometry:73-89`. Its class is `SearingPayoffLook`; `SanguineIgnitionLook`
moves to `FLAMMEUS_LOOK_5` (section 5, "Reserved forms").

**Staging.** A zombie with Searing struck with the sear's tap; a reaction triggered by the builder's fixture. Moments: 1,
4, 10.

### 6.14 Searing Lash, R cast (`searing_lash`, R cast). WAVE 1

**Moments.** `common/manipulation/flammeus/SearingLashManip:47-61`: the aimed body within 12 blocks takes 4 (times
mastery), 120 ticks of Searing and fire. `:54-55` sends `SEARING_LASH` from the hand estimate to the target's eyes,
radius 1, 16 ticks, count the swing side. `SearingLashRules`: uncoil 0 to 4 (`UNCOIL_END`), crack 3 to 7 peaking at 5,
sag and burn 6 to 16. Vesper's variant (`VesperManipulationCoverage:140`) and the echo (`ThermalEchoCasts:90-96`) send
the same.

**Today.** `SearingLashGeometry`: a flame sheath 0.09, a molten core 0.04 and a 0.012 hot line, a crack of five 0.05
tongues, smoke on burn-away. A hairline at play distance; its roster stills are empty frames.

**Becomes.** A whip of boiling blood: a `PLAIN` core of half-width 0.09 tapering to 0.05 at the tip with a `SEAM` hot line
down it, a `BLOOD_FLAME` sheath of half-width 0.22 streaming back against the swing, and `PLAIN` drops boiling off and
falling along its length. The crack is a hot-core flash on the target's head, a burst of `BLOOD_FLAME` tongues 0.6 tall
round it and a spray of embers. The burn-away chars the whip from the hand outward (`CRUST` tint) and drops it in
flakes and smoke. Root it on the real palm (`CasterFrame`), not the eye estimate, and skip its near half in first
person. Seed by `CueSeed.of`. Cap: 400 quads.

**Cue change.** Today's cue is a burst (entity id -1), so no client knows whose palm to root on. `:54-55` sends
`ManipulationVisuals.attached(player, SEARING_LASH, target.getEyePosition(), 1, VISUAL_TICKS, side)` (the overload that
carries a world point, `ManipulationVisuals:223`; it is not tracked by the status visuals) with the same radius, life
and count, and the look is `anchored()`. Vesper's `LINE` variant (`VesperManipulationCaster:50-52`, from his eyes to the
struck body, radius 1, 16 ticks, count 1) and the echo stay bursts and root at `from`.

**Replaces.** `SearingLashGeometry` (body moved into `SearingLashLook`).

**Staging.** Line bodies, target the 5-block zombie. Moments: 2, 5, 9, 14.

### 6.15 Searing Lash, the sear (moveset light). WAVE 1

**Moments.** `common/manipulation/verb/strand/StrandService:668-678` cuts every body on the line and sends the `SEAR`
accent from hand to end. `SearRules`: thrown in 2 ticks (`THROW_TICKS`), the seam burns from hand to tip to tick 5
(`SEAM_END`), fray to tick 11 (`FRAY_END`). Drawn by `client/render/world/StrandRenderer.sear` (`:754-842`).

**Today.** A bold rod with tongues and a fuse spark, the clearest Flammeus moveset still, but the burning rod is flat
neon red: the clot darkening (`lerpColor(TINT, CLOT, frayed)`, `:786`) shows only while it frays.

**Becomes.** Keep the silhouette and the timeline. The rod body moves to `SEAM` (dark blood edges, a hot line), with a
`CHAR` underside ribbon as wide as the rod laid just below it, so the rod has a dark edge against a pale floor. Today's
rod body runs from 0.085 at the hand to 0.06 at the tip (`StrandRenderer:781`), under the 0.09 floor of section 5: it
widens to at least 0.09 along its length, the hot line staying inside it; the sheath behind the seam is
`BLOOD_FLAME`; the fuse spark is `HEAT_CORE`; fraying, the rod crossfades to `CRUST` and drops flakes. Cap: 350 quads.

**Replaces.** `StrandRenderer.sear`; `StrandRenderer`'s `case SEAR` calls `SearLook` (move the
`FlammeusMovesetVisualSourceTest` pin `case SEAR -> sear(` to the new hook).

**Staging.** Line bodies. Moments: 1, 3, 5, 9.

### 6.16 Searing Lash, the lash (moveset heavy). WAVE 1

**Moments.** `common/manipulation/verb/Sculptings:211-214`: a lash with a 40-tick charge, 30 mL a pulse, a charged
multiplier of 1.75. Its motion is `LashRules` with `LashTuning.DEFAULT` (`:32`): throw 4 ticks over a 60-degree arc,
fade 30 ticks. Phases: charging, throwing, live, fading. Drawn by `StrandRenderer`: the charge orb (`:143-173`, threads
on `MOLTEN`), the body's Flammeus dress (`:297-302`) and the crack's Flammeus flourish (`:890-897`).

**Today.** The shared lash body dressed in flame: a 0.2 flame ribbon over a molten body. It reads as the Blood Lash
recoloured.

**Becomes.** Its own dress, called from `dress` and `orb` when the school is Flammeus:
- The charge: a ball of the caster's blood at the palm that boils, then catches. To half charge, a `PLAIN` ball with
  bubbles; past half, `BLOOD_FLAME` tongues rise off it; full, it beats once a second as today.
- The body: a `PLAIN` core with a `SEAM` line, and a `BLOOD_FLAME` sheath that streams back against the tip's motion
  (read from the trail the renderer keeps); boiling drops shed from fast parts; a char smoke trail behind the swish.
- The tip: a `HEAT_CORE` knot.
- The crack: taller tongues (0.7) and embers.

Silhouette difference from the Blood Lash: the sheath trails against the motion and the line smokes and drips. Cap: 600
quads.

**Replaces.** The Flammeus branches of `StrandRenderer.dress`, `orb` (the `MOLTEN` threads) and `crack`.

**Staging.** Three zombies on an arc at 5 blocks. Moments: charge at 20 and 40; throw at 2; live at 8; crack; fade at
10.

### 6.17 Furnace Veins, R channel (`furnace_veins`, continuous R cast). WAVE 1

**Moments.** `common/manipulation/flammeus/FurnaceVeinsManip:27-54`: a pulse every 20 ticks while channelled
(`ManipulationChannelManager:21`): allies within 5 blocks lose fire, frost, Rime and Searing and gain 25 ticks of fire
resistance; harmable bodies take 2 (times mastery) with 60 ticks of state; frosted ice and Frozen Cruor in the 5-block
cube melt. `:52` sends `FURNACE` attached to the caster, radius 5, 25 ticks, each pulse (a keyed refresh: the cue keeps
its birth); `ManipulationVisuals.endChannel` (`:278` in the working tree, `:262` at `HEAD`) retires it. Vesper's
`SELF_BUFF` variant (`VesperManipulationCoverage:131`, `VesperManipulationCaster:58-60`) sends it attached to him,
radius 1.5, 100 ticks, once, with no pulses; the echo (`ThermalEchoCasts:25`, `:76-79`) sends it with no body at the
feet, radius 2.0 scaled, 30 ticks, count 1.

**Today.** `ThermalGeometry:73-89` (the sustained branch): a lava-cell pool under fourteen swaying tongues and smoke. It
reads as a lava pool; no veins.

**Becomes.** Veins of burning blood run out from the feet. Over the first 8 ticks six to nine branching vein lines grow
over the ground (on `ThermalSurface` patches) from a small `BURNING_POOL` at the feet out to the cue's radius (5 for
the player): each a `PLAIN` blood line of half-width 0.12 at the root and never under 0.09, with a `SEAM` core, and
short `BLOOD_FLAME` tongues (0.4 to 0.8 tall) standing along it; the veins branch unevenly, seeded, with gaps. Every 20
ticks of the cue's age a heat wave runs down the veins from the feet outward (a `HEAT_CORE` bead per vein, ticks 0 to 8
of each 20) and the tongues flare as it passes; since a refresh keeps the cue's birth, this lines up with the server's
pulses, and Vesper's single cue still beats. On retire the veins darken to `CHAR` over 8 ticks. At 16 blocks: a crimson
network of burning lines round the caster, not a pool. A count-1 cue with no body (the echo) draws the same veins at
`from`. Cap: 1,500 quads at radius 5.

**Replaces.** The `FURNACE` sustained branch of `ThermalGeometry`, and the orange `FURNACE` range ring of
`ManipulationBoundaryStyle:12` (`0xD3754D`): the veins show the reach. The case goes and its pins in
`ManipulationBoundaryStyleTest:12-15` move.

**Staging.** Area bodies and two Frozen Cruor blocks at 3 blocks. Moments: 4, 10, 30 (second pulse), 6 after release.

### 6.18 Furnace Veins, held Sculpting (`furnace_veins`, held). WAVE 1

**Moments.** `common/manipulation/flammeus/FurnaceVeinsSculpting:103-119`: a pulse every 10 ticks (`CADENCE`, `:42`)
stokes up to 8 furnaces within 2 blocks of the struck one (`BANK_RADIUS`, `BANK_MAX`) with up to 15 ticks of burn each
(`burnTicks`, `CADENCE + BURN_MARGIN` times the pulse's work scale); for each stoked furnace `:112` sends `FURNACE` as a
burst at the top centre of the furnace, radius 0.5, 14 ticks, count 1, and `:113` sends four `HemoParticleData.ember`
particles in `EMBER` `(255, 110, 40)`; a stream runs to the other furnaces (`BloodFlowVisuals`, not this look).

**Today.** The burst branch of the same case: a small lava pool and tongues on the furnace's top.

**Becomes.** Burning veins climb the furnace: four `SEAM` lines (half-width at least 0.09) run up its vertical edges from the ground (ticks 0 to 4),
`BLOOD_FLAME` tongues rise off its top (ticks 3 to 10) and a `HEAT_CORE` glow pulses at its mouth, then the veins
darken (ticks 10 to 14). The next pulse renews it, so a held stoke reads as a furnace wrapped in burning veins. Cap: 120
quads a furnace.

**Cue change.** The stoke and the echo both send a bodiless count-1 `FURNACE`, so the look cannot tell a furnace from the
echo's aura. `:112` sends count 2 (same origin, radius and life): count 2 draws the stoke, a bodiless count 1 the veins
of 6.17. `EMBER` (`:49`) becomes the ramp's rose `(255, 77, 102)`: the particle colour only, its count, spread and
speed unchanged.

**Replaces.** The `FURNACE` burst branch of `ThermalGeometry`.

**Staging.** Three furnaces in a row 4 blocks ahead, each loaded with raw iron and no fuel. Moments: 2, 8, 30.

### 6.19 Phoenix Debt (`phoenix_debt`, passive). WAVE 1

**Moments.** `common/manipulation/ManipulationReactiveEvents:332` sends `PHOENIX` attached to the caster, radius 5, 48
ticks, when the debt is paid. `:368-374` sends `PHOENIX_READY` attached, radius 1, 25 ticks, every 20 ticks while
armed. `PhoenixDebtGeometry`: erupt 0 to 6 (`ERUPT_END`), unfurl to 14 (`SPREAD_END`), two beats of 11 ticks to 36
(`BEAT_END`), fold and burn away to 48.

**Today.** `PhoenixDebtGeometry`: a flame column, a molten shock pool and molten-bone wings with flame feathers; never
seen in a still (the roster cannot draw body-anchored forms); seeded by entity id.

**Becomes.** Keep the timeline and the wings' motion. The shock pool is `BURNING_POOL` with an uneven fbm edge, and its
rim tongues are `BLOOD_FLAME` at seeded, uneven angles with gaps: today's ten tongues stand evenly spaced at `i * PI / 5`
(`PhoenixDebtGeometry:108`), a ring of flame round a spreading pool, which the rule forbids;
the column is `FLAME_SHEET`; the wing bones are `SEAM` over `HOT_CLOT` joints, the feathers `BLOOD_FLAME`, and drops of
`PLAIN` blood fall from the wing edges. The wings leave from two bleeding wounds between the shoulder blades, nothing in
them floats free of the body at any tick, and on the fold they burn back into the wounds rather than drifting away. The
ready heart is a small `HEAT_CORE` in the chest beating slowly: an overlay, so it stays subtle. Seed by `CueSeed.of`.
Cap: 1,400 quads at the unfurl.

**Writer's call, for the owner's play row.** `docs/MANIPULATION_VISUALS.md` "Casting outpouring" forbids detached
constructs such as wings beside a caster. These wings are kept because they are rooted in the body and made of its own
burning blood, and Phoenix Debt is a death paid for, not a spell cast beside the body. If the owner rules against wings,
the same eruption becomes two pillars of flame rising from the shoulder wounds on the same beats. `OutpouringRules` is
not touched.

**Replaces.** `PhoenixDebtGeometry` (body moved into `PhoenixDebtLook`; its test follows). The echo
(`ThermalEchoCasts:26`, `:81-88`) sends both forms with no body at the feet; they draw there on the fallback frame.

**Staging.** The caster with `phoenix_debt` armed faces the camera; the builder deals the lethal blow with `/damage`.
Moments: ready at any tick; eruption at 3, 10, 20, 30, 42.

### 6.20 The Updraft (moveset move). WAVE 1

**Moments.** `common/manipulation/flammeus/UpdraftMove` and `UpdraftMoveRules`, `UpdraftVisualRules`:
- Launch: `UPDRAFT_LAUNCH` replayed on the caster, life = jet ticks + 6 + 6 (`:160-161`; jet ticks Scalding 8, Soaring
  12, Expulsive 3, `UpdraftMoveRules:18-22`); the scorch spreads over 4 ticks (`SCORCH_END`), Expulsive's throw over 8
  (`THROW_END`) with seven tongues.
- Hang (Suspended known): `UPDRAFT_HANG` with stoke 1 to 3, re-sent each 10-tick pulse with life 24 (`:280-281`), at most
  30 ticks (`HANG_MAX_TICKS`); the plunge reuses it with the plunge bit, life 54 (`PLUNGE_MAX_TICKS` 40 plus 14,
  `:323-324`), falling at 1.4 blocks a tick.
- Slam: `UPDRAFT_SLAM` burst at the feet, radius 1.5 plus 0.5 a stoke, 18 ticks (`:371-372`): splash to tick 3, tongues
  to 10, fray to 18.

**Today.** `UpdraftLaunchGeometry`: one flame jet under the soles (a soft red blob in the still), a scorch of molten clots
(a red lava splat), a trail; the hang a stiff column; the slam a crater of molten clots.

**Becomes.** The jet is layered: a `PLAIN` blood core streaming down from the soles, a `SEAM` hot line, a `BLOOD_FLAME`
sheath of half-width 0.3 and `HEAT_CORE` knots at the soles, so it reads as blood burning. The take-off scorch and the
slam crater are `CHAR` with `BURNING_POOL` spatter and tongues at the broken edge. The hang column is `FLAME_SHEET`,
thicker per stoke. The plunge's comet tail keeps its shape on the new tongues. Cap: 500 quads.

**Replaces.** `UpdraftLaunchGeometry` (body moved into `UpdraftMoveLook`; move the
`FlammeusMovesetVisualSourceTest` pins).

**Staging.** Open floor and grass. Scalding at 2 and 8; Soaring (looking up) at 6; Expulsive (sneaking) at 4; hang at 5
and 25; slam at 2 and 8.

### 6.21 The three Updraft forms as move gestures (`soaring_updraft`, `suspended_updraft`, `expulsive_updraft`). WAVE 1

These forms have no look of their own beyond the two above. Their R casts are modes 2, 3 and 4 of 6.12; their move
gestures are the Soaring jet, the hang and the Expulsive throw of 6.20. Each must still be told apart in one still: the
Soaring column narrow and tall with a long wake, the Suspended cushion flat under the feet, the Expulsive blast low and
wide.

## 7. Corrections to the appendix

**Dropped (not rebuilt):**
- `conjure_torch` (weapon form). The head at rest is the item model and the breath (`LivingTorchFlames`,
  `LivingTorchBreathEffects`) is a weapon look the owner accepted; the conjure catch is one of the conjures RV-23 keeps
  as built. Item and weapon looks are out of scope (spec, "Calls made after the builder check").
- `flammeus_woken` (ground blood). The waking is the bar and out of scope; its weak spots are play row GB-8.
- `school impact / outpouring / reaction`, impact and outpouring halves. RV-23 and D-20 keep them. The reaction half is
  in scope as 6.13.
- Flame Paint's held ball (`FLAME_PAINT_HELD`, `FlamePaintHeldGeometry`). At the bar: a hot core, its own tongues and
  embers, a swell and a first-person rule. Only the cells and the flare are rebuilt (6.3).
- Pyretic Forge's block heating progress. It is drawn by the infusion veins, which the spec leaves out.

**Merged:** the `soaring_updraft`, `suspended_updraft` and `expulsive_updraft` rows are drawn by 6.12 and 6.20 (6.21).

**Corrected:**
- `cauterizing_rebuke (R)`: a clean cast sends only the shared `IGNITION`; `CAUTERIZE` and the skin glow come only when
  an ailment was purged (`CauterizingRebukeManip:60`). That is why it reads as nothing.
- `searing_lash (lash)`: the heavy slot only; the light slot is the sear.

**Added:**
- The painted cell keeps drawing for its whole 100 ticks after the flare spends it (`FlamePaintSculpting:144`, `:175`);
  the flare must end it (6.3).
- Expulsive Updraft's R cast sends a second, shared `IGNITION` (`ScaldingUpdraftManip:101-102`); its blast moves into the
  Updraft R look (6.12).
- The entity Pyretic Forge is attached to a struck body (`EntityCasts:417`), a different case from the hand forge (6.6).
- The entity-less senders: every Loom echo, and Vesper's Rebuke, Updraft, Furnace and lash variants, which are not the
  player's cue (Vesper's Rebuke is a burn on the struck body, his Updrafts a launch under it); each look draws them
  (section 5, 6.10, 6.12, 6.14, 6.17).
- The orange and peach pieces drawn outside the look classes: the Furnace Veins stoke embers, the `GLASS` fragment motes
  and the `FURNACE` and `UPDRAFT` range rings (section 4).
- `IGNITION` as the Searing payoff burst (6.13), the shared burst the spec names for Flammeus.
- Drudges draw nothing for six Flammeus memories: `common/manipulation/DrudgeActions:192` (Crimson Flame), `:261`
  (Pyretic Forge), `:352` (Sanguine Ignition), `:361` (Vitric Combustion), `:373` (Cauterizing Rebuke), `:386`
  (Scalding Updraft). The spec says Drudges share the look, so each sends its look's cue, drawn to what the action
  really does:
  - Crimson Flame sears the nearest monster and places no fire: `FLAMMEUS_LOOK_1` at its feet, radius 0.7, 30 ticks.
  - Pyretic Forge burns every monster in reach: `FLAMMEUS_LOOK_4` count 4 attached to each mob struck (at most four),
    radius 1, 24 ticks.
  - Sanguine Ignition burns only the nearest monster, so a star the size of `radius` would overstate it:
    `FLAMMEUS_LOOK_5` from the drudge, radius its distance to that monster (at least 1), 18 ticks.
  - Vitric Combustion burns every monster in reach: `GLASS` on the first mob, radius 2, 28 ticks.
  - Cauterizing Rebuke burns the monsters within `radius / 2`: `FLAMMEUS_LOOK_6` attached to the drudge, radius
    `radius / 2`, 24 ticks, count 1.
  - Scalding Updraft lifts the drudge: `UPDRAFT` attached to it, radius 1, 16 ticks, count 1.

  Each sends only when the level is a `ServerLevel` and the action went ahead. `DrudgeActions` is shared by every
  school, so the builder applies these six lines under the build lock.

**Considered, not added:**
- The `crimson_flames` block the R cast places (`common/block/harbinger/CrimsonFlameBlock`, textures
  `crimson_flames.png` and `crimson_fire.png`) is a fire-model block that may read as a fire recolour. The spec puts
  blocks that are a manipulation's look in scope, but this one is not only the cast's: the Sheolic Bastion armour
  (`SheolicBastionBloodlustArmorAbilityHandler:185`) and `CrimsonFireballEntity:92` place it, the Ghastly Alembic reads it
  as a heat source (`GhastlyAlembicBlockEntity:274`), and its art is shared (`CrimsonFireRenderer` on burning bodies,
  `LivingTorchCrownParticles`). So it is left alone; 6.1's cue carries the cast's look over the block's first second. It
  goes to the owner as a play row.
- The range rings `ManipulationBoundaryStyle` draws for `FURNACE` and `UPDRAFT` were not made looks of their own: they
  are removed with 6.12 and 6.17 (section 4).

## 8. Out of scope, as it touches Flammeus

- **The waking:** `WokenFlameGeometry`, `FlameSpurtGeometry`, `NapalmGeometry`, `BloodPoolRenderer`'s turned flame. They
  are the bar. Their use of the old Animus material moves to plain blood in Task G1 only.
- **The cast impacts:** `CastImpactGeometry.flames` (three tongues to smoke) and its layers on the flame material.
- **The outpouring:** `OutpouringRenderer`, `OutpouringAccents`, `FlammeusTracks`, `OutpouringRules`.
- **The RV-23 basics:** Blood Rush (its heel flame on the flame material belongs to the plain-blood brief), Sanguine
  Ward, Sanguine Mending, the conjures (the torch catch in `WeaponConjureGeometry`), the avatar.
- **Saint and boss fights:** `PutricielFlameGeometry`, `PutricielTelegraphPass`, `PutricielOfferingGeometry` and every
  boss use of these shaders. The add-only rule keeps them as they are.
- **Other users of the materials:** the Steeple's ghostflame (40, 41), braziers (`STEADY_FLAME`), pyres, the Living
  Torch, weapon trails, the humoral paroxysm, the Bombardier's sweep, the Brazier Transmutation rite's `FORGE`.
- **Entity casts share the new look.** Vesper (`VesperManipulationCoverage:105-111`, `:131`, `:140`), the Wills
  (`EntityCasts:107`, `:118`, `:139`, `:160`, `:417`), the Drudges (section 7) and the Loom echoes
  (`ThermalEchoCasts:15-27`, `:43-96`) send the same forms as the player, so no old drawing survives for them except
  the two kept on purpose: `FLAME_CONJURE` for the Living Torch's echo (a conjure) and `FORGE` for the Brazier rite.
  Their cues mostly carry no body, and Vesper's variants are bursts of their own shape; section 5 and each look say how
  they draw.
  `ThermalEchoCasts` is shared with Congeatio: the Flammeus author edits only its Flammeus half (lines 15 to 27 and 43
  to 96).
- **HutosLib** is not edited.

## 9. Stills record

Each look's final stills are listed here by the builder when it is done (spec section 10), with what still reads weak.
