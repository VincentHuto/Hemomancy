# Crasis Gauge: visual brief for a redesign

Status: brief, 2026-12-03. A handoff for redesigning the worn model and changing the face from a needle to a radar
graph. The mechanics in `2026-12-03-crasis-gauge-design.md` stay as built; this brief covers only how the gauge
looks.

## What the object is

The Crasis Gauge is a clinical instrument a Harbinger straps to the off-hand forearm. A lancet under the face keeps
pricking the wrist vein, and the blood it draws seeps up into a round window of fired vivianite glass. Read there, the
blood shows the wearer's humoral constitution: which way their blood leans across hot/cold and wet/dry, and how full
each of the eight Temper pools is. It is a field instrument, not a jewel: something a surgeon-alchemist would build
from the same materials as the Hematic Order's other blood tech.

Tone words: clinical, surgical, ossuary-workshop, sampled, seeping. Not steampunk, not a wristwatch, not ornate.

## Materials and palette (hard rules)

- **Allowed:** hematic iron (near-black iron with a faint red-violet cast), bone (warm ivory, darker in the
  recesses), deep oxblood lacquer, sinew cord lashings, fired vivianite glass (deep green, nearly black at the
  edges, with a lighter teal where light passes).
- **Forbidden:** copper, brass, bronze, gold or silver accents, and leather straps (`docs/LORE_REFERENCE.md`; copper
  belongs to the Unstained). Use sinew cord or iron bands where a strap would go.
- Current palette in `tools/model_export/crasis_gauge.py`: bone `#D6CAB0` / `#A8987C`, iron `#2A282C` /
  `#58545C`, lacquer `#521131`, vivianite `#0F784B` / `#073A24`. Keep this family; shades can move.
- Texel density: 16 px per block, like vanilla armour and the rest of the mod. No high-resolution texture on a
  low-resolution mesh.

## The worn model (what to redesign)

### Where it sits

It is drawn on the arm opposite the main hand (`CrasisGauges.arm`: the left arm for a right-handed player). The model
is built in **left-arm space** and mirrored for a right arm by `CrasisGaugeLayer` (scale -1 on X). Vanilla's left arm
box is `(-1, -2, -2)` to `(3, 10, 2)` in model pixels (4 wide, 12 tall, 4 deep; the shoulder pivot is the origin,
+Y runs down the arm, +X is outward, away from the body). The forearm is roughly Y 5 to 10.

### Now (first pass, to be replaced)

- `bracer`: a 4x4x4 box at Y 5 to 9, inflated 0.3. Bone with iron bands top and bottom and a row of rivets.
- `face`: a 1x3x3 case on the outer side (X 3.2 to 4.2, Y 5.5 to 8.5), iron and lacquer, with a 3x3 vivianite
  square on its outer side.
- `lancet`: a 1 px iron nub on the inner wrist.

It reads as a box on a box. It needs a shape.

### What it should look like

- **The bracer:** a forearm sleeve from just below the elbow to the wrist (about Y 4.5 to 9.5), not a cube. Two or
  three bone plates (like split long-bone sections) laid lengthwise round the forearm, held by two hematic-iron bands
  at the elbow and wrist ends, with sinew cord lashing visible between the plates. A slight flare at the wrist end.
  It can sit up to 0.5 px off the sleeve so armour and sleeves do not z-fight.
- **The face housing:** on the outer side of the forearm (+X), centred about two thirds of the way down (Y about 7).
  A round-reading bezel built from boxes (an octagon or a stepped circle is fine) of hematic iron, standing out about
  1 px from the bracer, about 4 px across. A thin oxblood lacquer ring inside the iron. Behind the window, the
  vivianite glass is dark green, and the reading is drawn over it live (see the face, below), so the window itself
  should be a flat, dark, plain surface facing +X.
- **The lancet:** on the underside of the wrist (-Z face, at the wrist end), a small iron housing with a short
  needle or a bone barb angling into the vein. One or two red pixels where it meets the skin. This is the "it keeps
  sampling you" detail; it should be readable in third person.
- **The seep:** one or two thin red channels (texture, not geometry) running from the lancet housing round the
  underside of the bracer to the face's bezel, so the eye can follow blood from wrist to glass.
- Optional: a short iron hinge or crown nub on one side of the bezel, the way an instrument has a winding stem; no
  numbers, no hands, no text anywhere.

Size budget: everything inside X -1.5 to 4.5, Y 4 to 10.5, Z -2.6 to 2.6 (the arm plus about half a pixel, the face
standing out to X about 4.5). Larger reads as a gauntlet, which it is not.

### What the code expects (keep or update together)

- `client/model/armor/CrasisGaugeModel.java`: `createBodyLayer()` builds the parts and sets the 64x32 texture size.
- **The face plane:** `FACE_X` (4.50), `FACE_Y` (7.0) and `FACE_RADIUS` (1.53) tell the renderer where to draw the
  live reading. It lies on the YZ plane at `FACE_X + 0.01`, centred at `(FACE_Y, 0)`.
- **The white texel:** the live reading is drawn through one pure white pixel at (63, 31) of the texture
  (`CrasisFaceRenderer.WHITE_U` / `WHITE_V`). Keep its coordinates and atlas divisors in step if it moves again.
- Texture: `src/main/resources/assets/hemomancy/textures/entity/crasis_gauge.png`, generated by
  `tools/model_export/crasis_gauge.py` (version-controlled; keep the texture generated, not hand-drawn, or say so).
- In first person the reading is square to the eye and centred inside the physical bezel.
  `CrasisGlanceHandEvents` places `CrasisFaceRenderer.drawBacked` using the model's face dimensions and draws
  the raised bracer through `CrasisGaugeLayer.drawBracer`.
- Review stills: `./gradlew.bat runVanityMirrorReviewClient`, then drop `{"op":"open","name":"VanityReview"}` into
  `build/vanity-mirror-review/operator/inbox/` after the startup line. Shots 9 and 10 are the worn bracer (armoured
  and bare arm), 11 and 12 are the left-wrist glance in first and third person, and 13 and 14 show the right wrist.

### The other art (same object, same palette)

- Item icon `textures/item/crasis_gauge.png` (16x16) and the Vanity slot outline
  `textures/gui/empty_crasis_gauge_slot_background.png`, from `tools/gui/living_hud_art.py` (`gauge_icon`, the slot
  function). The icon should read as the new bracer seen from the face side: a ring of iron round green glass, bone
  plates either side.
- HUD dial `textures/gui/blood_hud/crasis_dial_back.png` / `crasis_dial_front.png` (28x28, from `dial()` in the same
  script). The back is the dark glass, and the front is the bezel ring. The radar grid draws over the glass
  while the gauge is lit.
- The **Crasis Lens** (2026-12-04) `textures/item/crasis_lens.png`, from `lens_icon()` in the same script: the face
  before it is set, a loose octagon of vivianite with eight faint cuts from the middle and, at the end of each, a fleck
  of the enzyme across from that cut's Temper (Frigid blue at the hot point, Fervent orange at the cold, and so on;
  `HumoralRules.opposite`). If the worn face gets texture detail, the same eight flecks can sit at the bezel's rim.
  Why the cuts are seeded that way is in `docs/LORE_REFERENCE.md` (the blood hunts its contrary).

## The face: from needle to radar graph

The owner wants the reading to look like a radar (spider) chart, not a clock: one spoke per Temper, a filled shape
whose outline changes with the blood, coloured dots at the corners. The reference is an octagon of eight coloured
vertex dots joined by a thick red outline over a translucent red fill, on a faint grid of nested octagons and spokes.

### Sketch

```
              Ductilis (wet)
          Tenebris  |   Animus
               \    o    /
                o.--+--.o            nested faint octagons = the grid
               /  ..|..  \           o = Temper dot (its own colour)
 Congeatio  o-----+-----o   Flammeus (hot)
 (cold)        \  ''|''  /           thick outline + translucent fill
                o'--+--'o            = the body's profile
               /    o    \
          Mortem    |    Lux
               Ferric (dry)
```

### What each part shows

- **The eight spokes** sit at each Temper's compass point, as `HumoralRules.angle` places them: Flammeus hot at 0
  (right), Animus 45, Ductilis wet at 90 (up), Tenebris 135, Congeatio cold at 180
  (left), Mortem -135, Ferric dry at -90 (down), Lux -45. Keep this orientation so every view agrees.
- **The shape (the profile):** each corner's distance from the centre is that Temper's share of the grown alignment
  (`IBloodTemperament` share, 0 to 100), divided by the largest share, with a floor of 0.2 so no corner collapses
  into the hub *(my call: normalising to the largest share shows the lean as shape, which is what a rough trend
  needs; the Scrying tab has the absolute numbers)*. A balanced body is a near-regular octagon; a body leaning hot and
  dry bulges toward Flammeus, Lux and Ferric. The shape's lopsidedness *is* the constitution, so the needle goes.
- **The dots (the pools):** one dot per corner in the Temper's own colour (`EnumBloodTemper.getColor`). Its size, or
  its brightness, steps with how full that Temper's pool is (five levels, from 0 to `CrasisDial.WELL_STEPS`).
  An empty pool is a dim, small dot; a full one bright and large.
- **The outline and fill colour (the band):** pale bone-white in Eukrasia, the leading humor's colour while Leaning,
  blood red in Dyskrasia (`HumoralReading.band`, today's `NeedleTone`). The fill is the same colour at about 25 to 35
  percent alpha; the outline is solid and thick for the face's size.
- **The grid:** two or three faint nested octagons and the eight spokes, dim teal on the dark vivianite, under
  everything. All views draw the grid live so inactive glass stays plain.
- **Optional centre pip:** a small pale mark at the constitution point (`HumoralReading.x`, `.y`), so the "which way
  am I leaning" reading survives at the wrist's tiny size where a shape is hard to see *(my call; drop it if the shape
  alone reads)*.

### States

- **Inactive blood:** dark glass, no grid, no shape (as now).
- **Below the third Degree:** the constitution is not readable yet, so the shape is drawn as a dim, even octagon at
  the floor radius in grey, outline only; the pool dots still step.
- **Another player's gauge:** the grid and a dim even octagon, no dots (their blood is never sent).
- **Paroxysm:** the outline goes red and the corners nearest the crisis direction spike out to the rim for the
  paroxysm's length; the dots empty (as the wells do now).
- **Change over time:** the shape eases toward each new reading over a few ticks rather than jumping, so the graph
  feels like it breathes and adapts.

### What changes in code

- `client/render/gauge/CrasisDial.java` (pure, tested by `CrasisDialTest`): replace `needleAngle` / `needleLength`
  with `float[] spokes` (0.2 to 1 per Temper ordinal) and keep `wells`, `lit`, `slack` and the tone. `of(...)` takes
  the eight grown alignment shares as well as the pools. `idle()` makes the public view and `flared(schools)` uses
  the paroxysm cue's school mask.
- `client/render/gauge/CrasisReadout.java`: pass the local player's alignment shares to `CrasisDial.of`.
- `client/render/gauge/CrasisFaceRenderer.java`: draw the grid, the filled polygon (a triangle fan from the centre as
  quads), a thick outline (one quad per edge), then the dots, all through the white texel.
- `client/screen/overlay/bloodhud/LivingHudRenderer.drawDial`: the same drawing in GUI space for the HUD dial.
- The Scrying Constitution tab can adopt the same drawing later (a deferred minor already).
- Docs to update with it: the face section of `2026-12-03-crasis-gauge-design.md`, the Crasis Gauge section of
  `docs/HEMOMANCY_REFERENCE.md`, the Liber line about the needle and wells (`humoral_constitution.json`,
  `temper.json`) and the catalysts lang line about the wells.

## Not to do

- No numbers, letters or labels on the face, ever. If it needs a label it has become the Scrying tab.
- No clock hands, no ticking, no gears.
- No vanilla particles for the seep or the flare.
- Do not change what the gauge measures or when it reads; only how it looks.
