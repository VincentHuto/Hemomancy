# The blood moveset, stage 3: Congeatio

Status: **school design, 2026-11-26, revised after critique the same day. Built without a per-school approval gate**
(the framework's standing instruction). Nothing built. Every number is a first value; every line is the writer's call
unless marked **(owner)**, and is recorded as a builder's call in `docs/OPEN_QUESTIONS.md` when built.

Framework: [stage 3 families](2026-11-26-blood-moveset-stage3-families-design.md). Code facts:
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/congeatio.md` and `.../survey/progression.md`.

**The school's loop.** Congeatio is control. Its state is **Rime** (`SchoolState.RIME`): -15% movement a level, three
levels (five for a full Edacious caster), at most one build per body per 10 ticks (`SchoolStateRules.rime`), an extra
level on a wet body. Today nothing in the school spends it; only Ferric (shatter), Flammeus (the burst) and Searing
read or eat it.

This design gives the loop three beats, and every slot feeds one of them:

1. **Lay.** The light string, the guard's wall and the course's pass build Rime a level at a time.
2. **Set.** A body is **Set** at `SchoolStates.levels(body, RIME) >= SchoolStateRules.BASE_CAP` (3), for every caster.
   An Edacious caster's levels 4 and 5 add damage to the Bloom's spend but are not needed for Set, so Set reads the
   same for everyone and matches what `sentenceLevels` sets. Set is a reading, not a new state: the server reads it
   from the attachment, the client from the synced school-state icons (`SchoolStateIcons`). Congeatio's moves treat a
   Set body as already still: the hand closes on it at once, a drawn javelin goes through it, the course kicks off it
   (and the kick-off takes a level, so it is no longer Set).
3. **Break.** Crystalline Bloom (a pin) is re-shaped into the school's own spender: it turns the Rime on every body
   near the caster into damage by its levels and clears it. That is unlike Ferric's shatter (one direct hit, a flat
   4 at 3+ levels) and the Flammeus burst (an opposite-school reaction with splash).

| Slot | Move | Beat it feeds |
|---|---|---|
| `LIGHT` | the rime string (Cruor Javelin): two close flurries of rime shards that burst at about 5.5 blocks, then a fan of three | Lay (one string can Set a knot of bodies close in front) |
| `HEAVY` | the ice hand (Glacial Grasp family), the drawn javelin (Cruor Javelin) | Set: the hand holds it, the Sentence leaves it caged and Set after the hand opens; the javelin pierces it |
| `GUARD` | the swept ice wall (Glacial Rampart) | Lay, on what stands beside the wall |
| `MOVE` | the Glacial Course: slide, pave, kick off | Lay on a pass; spends a Set level to kick off |

## 1. Homes

Survey count: **9** Congeatio manipulations (re-counted against the survey's "The nine": `glacial_grasp`,
`cryogenic_pulse`, `glacial_rampart`, `osseous_bloom`, `cruor_javelin`, `absolute_stillness`, `rimebound_sentence`,
`conjure_flail`, `endless_hour`). This design adds **1** (`glacial_course`). Ten homes, ten rows:

| id | Rank / learn D | Home after stage 3 | Also |
|---|---|---|---|
| `cruor_javelin` | Mediocritas / D1 | **School `LIGHT`** (the rime string; recalling a stuck javelin comes first); **family** of one: `HEAVY` draw and throw | pin for its R cast |
| `glacial_grasp` | Humilis / D0 | **Family baseline**: `HEAVY` hold = the ice hand, accent = the squeeze | tool: freeze (P), thaw (A), unasked; pin |
| `cryogenic_pulse` | Humilis / D0 (form L1) | Glacial Grasp family: **quick release** (aimless) | pin |
| `rimebound_sentence` | Magister / D5 (form L4) | Glacial Grasp family: **full-grip release** of the hand | pin |
| `glacial_rampart` | Mediocritas / D1 | **School `GUARD`** (the swept wall; plain block stands in when it claims nothing) | pin for the R wall and the crouched bastion |
| `glacial_course` | **new**, Summa / D3 | **School `MOVE`**: press = slide, hold = pave | pin for its R cast (the rime bridge) |
| `osseous_bloom` (Crystalline Bloom) | Summa / D3 | **Auxiliary** (pin): re-shaped into the Rime spender | |
| `absolute_stillness` | Perfectus / D6 | **Auxiliary** (pin, continuous channel) | |
| `endless_hour` | Perfectus / D8 + trial | **Auxiliary** (pin), Saint gift, gates unchanged | |
| `conjure_flail` | Mediocritas / D1 (graft) | **Weapon form** on the ring; takes Congeatio's `MOVE` and `GUARD` | |

The school moves take no loadout slot (role `SCHOOL`) except Cruor Javelin, whose kit has a `HEAVY` and so stays
`RING` (framework, Task 1). Endless Hour stays a pin: no slot move here keeps its D8 trial gate honestly, and a
planted field is the opposite of a quick slot.

## 2. School moves

Registered in `ManipulationInit` with `Moveset.registerSchool(CONGEATIO, slot, owner)`: `LIGHT` `cruor_javelin`,
`GUARD` `glacial_rampart` (already registered by the framework), `MOVE` `glacial_course`.

### 2.1 `LIGHT`: the rime string (owner `cruor_javelin`, Mediocritas, D1)

**Inputs.** Left click in the weapon grip with any Congeatio family active (a Congeatio weapon form's light is the
weapon's). The kit light is `CruorJavelinLight`, which replaces `CruorJavelinRecallLight`:

1. Crosshair on the caster's own stuck javelin within Absorption reach: **recall**, exactly as today (half the blood
   drawn into it back, the javelin shatters). This keeps BM-31. Only drawn (heavy) and R-cast javelins stick; the
   string never leaves one.
2. Otherwise the next **beat** of the string.

**The string.** A tap 10 to 18 ticks after the last beat advances it; a later tap starts again at beat 1. A tap closer
than 10 ticks is dropped, never queued. After beat 3 the string rests 10 ticks and resets. The 10-tick spacing is the
Rime build limit, so every beat whose splash takes the same body builds on it: one string lays three levels on every
dry body caught in all three splashes and Sets them.

**The flurry.** Each beat throws a **flurry**: a loose fist of rime shards flung from the Staff's head, close and wide,
that **bursts at a set short distance** into a splash of frost. The splash is the move; the shards only carry it there.
A flurry is one `CruorJavelinEntity` of `Kind.FLURRY` (no new entity id): no gravity, its hit box widens from 0.3 to
0.75 over its life so it catches a body just off the line close in, and it bursts on the **first** of: a harmable body
its box touches, a block, or the end of its life (4 ticks at 1.4 b/t, so about 5.6 blocks out). It bursts where it
stops; it never flies on, never sticks, never stays in a body or a block, and is never recalled.

| Beat | Thrown | Speed, life, burst | Splash (every harmable body in it, x Crimson Mastery) | Water | Price |
|---|---|---|---|---|---|
| 1, 2 | one flurry down the look | 1.4 b/t, 4 ticks, bursts by about 5.6 blocks | radius 1.75 round the burst: 1.0 damage and Rime 1, +1 wet, to each body | every water source within 1 block of the burst at the surface freezes (at most 9 cells, 60 ticks) | 4 mL |
| 3 | the fan: three flurries, 25 degrees apart in the horizontal plane | as beats 1, 2 | radius 1.0 round each burst: 1.0 damage and Rime 1, +1 wet; a body in two of the fan's splashes is struck and built once (the limit holds) | as beats 1, 2, per burst | 8 mL |

- **What it reaches.** A beat covers a 3.5-block blot centred up to 5.6 blocks out; the fan's three bursts cover about
  a 5-block front at that distance. Past about 6 blocks the string reaches nothing: a body at range is the drawn
  javelin's (section 3.2). A flurry that bursts on a body at 2 blocks splashes there, so a body in the caster's face
  is still caught, and so is whoever stands at its shoulder.
- **An area placed, not swept.** A burst at the end of its life still splashes: thrown into a doorway, a pond's edge
  or the head of a corridor, it frosts what stands there with no body to strike. Every body in a splash is treated
  alike; there is no "direct hit" bonus. The splash is `ManipulationCombatHelper.canHarm` on each body in the sphere
  (caster and allies spared) through `SchoolStates.apply`, so the 10-tick build limit holds per body.
- **Tick by tick.** Click: the client asks `wants` (always true while the owner is known), shows the throw pose; the
  server spawns the flurry (or the fan's three) the same tick, pays, and starts the beat window. Each flurry flies at
  most 4 ticks and resolves on its burst.
- **What `strike` returns.** True (the tap is consumed) for a beat, a dropped tap, a tap in the rest and a
  short-of-blood fizzle, the last three paying nothing; false only when the owner is not known. So a mashed click never
  falls through to the plain whip and the string never interleaves with lash taps.
- **Price and Temper.** Paid through `cruor_javelin` on the Sculpting pulse path. A full string is 16 mL in about a
  second; it sits in the up-to-25 mL/s band (1 Temper a second). Dry, the beat costs more blood and lands softer
  (`TemperCharge`: the splash's damage scales, its radius and Rime do not); it never refuses.
- **Fails gracefully.** No body in the splash: the flurry bursts at its range, frosts the ground for the look, and the
  beat is still paid (it was thrown; an empty doorway is a fair throw). Short of blood: the beat fizzles with the usual
  "too little blood" line, nothing is thrown, and the window does not advance. Protected ground: the water freeze goes
  through `TemporaryIceManager.placeFor` (`PlayerBlockEdits`) cell by cell and skips a refused cell; the splash still
  lands on bodies.
- **Unknown owner.** The slot falls to the plain whip tap.
- **Its own.** Ferric's needle flick is the long single shot: one fast needle at 24-plus blocks whose worth is the
  needle it lodges in one body. The flurry is the opposite end: it reaches no further than about six blocks, hits
  every body in a blot rather than one, and leaves nothing behind but frost. Mortem's reaping cut is a melee arc swept
  at 3.5 blocks across the look that wounds two bodies; the flurry is thrown, travels, and its area is placed at a
  point ahead, with its worth in Rime, not damage. Ductilis's arc tap picks the nearest body in a cone and marks it;
  Lux's glint is hitscan; Prismatic Reproof is a pinned cone that cashes Illuminated. Gloam Laceration's tap chain
  (`LashStyle.tapChain(3)`) is a strand whose third tap cracks Obscured round one impact; the string's every beat is an
  area, its third a spread of three, paced by the Rime build limit, not a chain window, and it never takes the strand
  or tap-chain code path. The plain whip tap is a strand cracked down the crosshair.

### 2.2 `GUARD`: the swept ice wall (owner `glacial_rampart`, Mediocritas, D1)

Glacial Rampart's guard kit (`GlacialRampartSculpting`) stays as built (RV-54: a 3-high column a pulse joined across
3 cells, never over a body, 12 mL a pulse at cadence 5, 240 ticks scaled by `standingTicks`; held on its own ice it
keeps that stretch standing). It is now the school guard, so any Congeatio family brings it.

One addition, so the guard feeds the loop: **each column it raises lays Rime 1 on every harmable body within 1.5
blocks of that column** (`SchoolStates.apply`, so the 10-tick build limit holds; the caster and allies spared by
`canHarm`). A wall swept across a charging pack chills the front of it.

- **Inputs.** Sneak and right click, held, aimed at a face with room in front.
- **Price and Temper.** 12 mL a pulse, 48 mL/s: the dearest band, 2 Temper a second (as today).
- **Fails gracefully.** Aimed at a creature or the air it claims nothing and the plain block answers the same hold
  (framework BM-2). Protected ground: the existing `admits` refusal line, nothing raised, the pulse unpaid (CN-13).
  Short of blood: the wall stops growing; what stands keeps its time.
- **Its own.** Animus's wall is one fed slab that stands only while the hold feeds it; this one is laid along the
  sweep, outlasts the hold, and chills what it is raised against.

### 2.3 `MOVE`: the Glacial Course (owner `glacial_course`, new, Summa, D3)

A `MoveStrike` (`GlacialCourseMove`) registered as the school movement. It replaces the press, and the hold only while
a course is running and nothing for plain blood's latch is in reach.

**Press: the slide.** `press(player, direction)` takes it when the player stands on ground, or the feet cell is air
over a water source (a hop off a bank, the edge of laid ice). A swimmer (feet in water) and a player airborne over
neither get `false`, and the plain rush answers.

| Tick | What happens |
|---|---|
| 0 | Impulse 1.05 b/t horizontal along the move input (the look when no key is held), no lift. The player drops into the slide pose. Paid; `ManipulationCastSounds` plays `manipulation.glacial_course.cast` after payment. |
| 1 to 16 | The glide: horizontal speed is kept at 0.94 of the last tick (vanilla ground keeps about 0.55), steering toward the current move input (the look only when no key is held) at most 6 degrees a tick. About 11 blocks on flat ground. |
| each glide tick | A water source in the cells the player's box will cross (below) freezes to Frozen Cruor for 60 ticks (and melts back to water, NQ-05-13). |
| each glide tick | A harmable body the inflated box (0.5) touches takes Rime 1 and a 0.5 shove out of the path, once per body per course. |
| on a Set body | **Kick-off**: the body takes 2 x Crimson Mastery and a 0.8 push along the slide, and loses one Rime level (`SchoolStates.setLevels`), so it is no longer Set; the caster's speed returns to the full impulse and the move cooldown resets. A body can be kicked off again only once it is Set again. |
| on a wall | The glide ends; a still-held key latches as plain blood (cling or tendon), at once if the hold had been taken (the yield below). |
| on jump | The glide's speed carries into the jump. |

Cooldown 20 ticks (the plain rush's tuning value). Price 20 mL (5 mL when the press starts on Frozen Cruor). In the
up-to-25 mL/s band: 0.8 Temper for the 16-tick glide.

**Laying ahead.** Movement is client-authoritative and the server sees the feet a round trip late. So each tick a cell
is laid, the server lays every cell the player's box would cross from the feet to feet + velocity x (2 + ping / 50)
ticks, at the current feet level, not just the one under the feet; each counts against the air cap. At 1 b/t and
100 ms that is about four blocks ahead, enough to cover the lag and the corners of a diagonal.

**Hold: paving.** At the latch (5 ticks), `hold(player)` takes the key only if this press's course is still gliding
**and** `MoveRules.latch(touchingFace, aimedSturdyFaceInReach)` would answer `NONE`. When it would answer `CLING` or
`TENDON`, `hold` returns `false` and the plain latch answers: a slide into a wall clings, and a slide with the
crosshair on a ledge or ceiling in reach throws the tendon. Paving is what the hold does when nothing is there to grab.

- **The yield.** A framework addition: `MoveStrike` gains `default boolean yields(ServerPlayer player) { return false; }`,
  asked by `MoveService` each tick of a taken hold before `tick`. True releases the strike and runs plain blood's latch
  at once. The course yields when the player touches a face that holds, so a paving slide that meets a wall clings.
- While held (at most 100 ticks): the client glide driver keeps horizontal speed at no less than 0.4 b/t (about 1.4
  times sprint) for the first 40 ticks, after which the floor falls to nothing by tick 100; steering as above.
- Every 5 ticks a pulse is paid (6 mL, 24 mL/s, 1 Temper a second). Each tick of a paid pulse lays Frozen Cruor ahead
  (as above) where a cell is **air or a water source** (never lava, never anything else), 60 ticks, at the current
  feet level only (the course never climbs). Air cells are capped at 16 a course; water is not capped.
- **The free pulse.** A pulse is free of blood only when it starts with the feet on Frozen Cruor this course did not
  lay: an earlier course's road still standing, a rampart top, a pond frozen by Glacial Freeze. `GlacialCourseMove`'s
  session entry keeps the set of cells this course laid and excludes them, so the course never rides free on its own
  road. A free pulse still burns its Temper (the up-to-25 band, 1 a second). A pulse that must lay a new cell ahead
  is paid as a normal pulse, wherever the feet are.
- Release: the glide ends and vanilla friction takes over. On a laid track it keeps sliding, since Frozen Cruor is an
  `IceBlock`.

**Fails gracefully.** Short of blood: the unpaid pulse ends the hold, nothing more is laid, the glide decays. Dry
Temper: the impulse is scaled by the pulse's work scale, as a dry rush is shorter. Protected ground: a refused
`placeFor` lays nothing there and says `message.hemomancy.glacial_course.refused` once a course; the player may fall
through a gap, which is honest. No ground and no water: the plain rush. A swimmer: the plain rush.

**Client and server.** `predict` (the framework's one-shot press call) starts a client glide driver,
`client/event/GlacialCourseGlideInput`, through `ClientBridge` (common names no client class). The driver is ticked
from `MovesetMoveInput` and applies the keep factor, the steering cap and the hold's speed floor each client tick, for
the glide and the hold alike, from the pure `GlacialCourseRules`. The server pays, lays the ice ahead, applies Rime and
the kick-off, and tells the driver only when its result differs: a kick-off (full impulse again), a dry course
(scaled), or an end (an unpaid pulse, a yield, a death), which stops the driver. While the key is held the client
keeps sending its held state as it does for the plain latch; no new payload.

**Its own.** The plain rush is one burst with nothing after; Flammeus's updraft is vertical; Ferric's repulsion pushes
off a face; Ductilis's step and Tenebris's blink arrive elsewhere; Lux's Radiant Wake is a glide through the air. The
course is ground-bound momentum that lays its own road over water and gaps and spends a frozen enemy as a springboard.

**R cast (when pinned): the rime bridge.** A strip of Frozen Cruor **three wide**, up to 12 cells along the look at
feet level, over air and water only, standing **600 ticks**: a bridge the whole party can use long after the caster is
gone, which the hold's one-wide, 60-tick track is not. 120 mL, cooldown 40 ticks. Laid through `placeFor`. Refuses
before payment when the first cell ahead is neither air nor water.

## 3. Heavy families

### 3.1 Glacial Grasp (baseline `glacial_grasp`; forms `cryogenic_pulse` L1, `rimebound_sentence` L4)

All three ride the hand's gestures. **The family takes no variant.** Its kit sets a new framework flag,
`MovesetKit.Builder.gestures()` ("gesture-mapped, no variant"), which the Reliquary reads instead of a hard-coded list:
for such a family `Moveset.variant` is ignored (every unlocked gesture is wired) and the fan's release on a form equips
that form on its own, for pinning its R cast, rather than sending `ChooseFamilyVariantPacket`. A
`ChooseFamilyVariantPacket` naming a gesture-mapped family is refused by its guard.

**The quick window.** A second framework addition: `MovesetKit.Builder.quickRelease(ownerId, QuickRelease)`. For a kit
that declares one, `MovesetDispatcher` holds a `HEAVY` press for 6 ticks before it asks the heavy to claim. Released
inside the window, it calls the quick release, whatever is under the crosshair; held past it, the heavy claims as
usual, with its timers counted from the press (so the hand still forms at tick 20). A quick release therefore never
begins a Grasp session and pays no Grasp pulse. The pulse is aimless, so it is the gesture that needs no target.

The Sentence is the hand's full grip passed on: the hand has chosen and held its target, and what the Sentence adds
is that the hold outlives the hand.

| Gesture | Form | Rule |
|---|---|---|
| Quick release (press and release inside the 6-tick window) | Cryogenic Pulse | The nova round the caster as its R cast: 3 x CM within 5, Rime 1 for 60 ticks. Its own price (150 mL, Humilis band 2 Temper), cooldown 30. Not unlocked or cooling: nothing, unpaid. No aim needed. |
| Hold | the ice hand (baseline) | As built: forms at 20 ticks, holds, 20 mL a pulse (40 mL/s, 1.5 Temper a second), pace 0.6, leash 1.6 x reach. **New:** on a Set body the hand forms at once: `grip.held` is set to `FORM_TICKS` on the first pulse. |
| Accent | the squeeze (baseline) | As built: 4 rising to 14 over the 60-tick grip, 2 Rime, the hand shatters, 20 ticks before another. |
| Release at full grip (`grip.held >= FORM_TICKS + FULL_GRIP_TICKS`, no squeeze) | Rimebound Sentence | **The hold passed on.** On the held body: 8 x CM, Rime set to 3 for 120 ticks, and (non-boss) the cage of Frozen Cruor on its four sides and two above for 120 ticks, through `TemporaryIceManager.placeFor`. The body stays still and Set for six seconds after the hand opens, so the caster's hands are free and the heavy can change (draw a javelin to pierce it, slide off it, or Bloom it). A boss takes no cage and only the held Rime. Its own price (310 mL, Magister band 6.5 Temper), cooldown 120. Not unlocked or cooling: the hand simply opens. |

**Squeeze against Sentence.** At the same 60-tick grip the squeeze does up to 14 x CM (more with
`HeldSkills.accentDamage`) for no price beyond the hold, and ends it: the body walks away at Rime 2 or 3. The Sentence
does less damage (8 x CM) for 310 mL and keeps the body caged and Set for 120 ticks with no hand on it. One is the
hand's damage, the other is the hand's hold made to last. Both are measured from the grip's own counter, so an
instant form on a Set body reaches either at 60 held ticks.

A release between the window and full grip opens the hand, as today. Each form pays through its own entry and earns
the family's shared mastery (`normalizeKnown`). The Sentence refuses before payment if the held body died this tick.

### 3.2 Cruor Javelin (a family of one)

| Gesture | Rule |
|---|---|
| Hold | The draw, as built: three stages of 15 ticks, 25 mL a pulse (50 mL/s, 2 Temper a second), pace 0.7. |
| Release | The throw, as built (speed 1.6/2.2/2.8, damage 4/7/10, Rime 1/2/3, +1 wet, sticks 200 ticks). **New: a drawn javelin pierces a Set body.** Set is read on the levels the body had before this hit. It deals its full damage and Rime, does not break, and flies on at 0.7 of its speed to strike the next body in line (each body at most once a javelin; the entity keeps its pierced set). It breaks or sticks on the first body that is not Set, or on a block. |
| Quick release | Under 5 ticks throws nothing, as built: the quick close throw is the light string's work. |
| Accent | None. |

The light string never throws a javelin and never reaches past about six blocks, so the drawn javelin is the school's
only long throw and the two never answer the same distance: the flurry frosts what is close, the javelin reaches out
and pierces what the flurry has Set. The pinned R cast
stays as built (a javelin with no draw, sticking and recallable, 160 mL): it is for a player whose heavy is the hand,
and is dear because it skips the draw; re-priced in play.

### 3.3 Conjure Flail (weapon form)

A ring entry of Congeatio. Left and right click stay the flail's (the charged head throw, Rime 1 on impact). Its
`MOVE` is the Glacial Course. `LivingFlailItem.use` has no sneak-use of its own, so its `GUARD` is the swept ice wall
(the framework's Task 1 ledger confirms the list).

## 4. New manipulations

### `glacial_course`, Glacial Course

| Field | Value |
|---|---|
| Class | `common/manipulation/congeatio/GlacialCourseManip.java` (the R cast); the move is `GlacialCourseMove` |
| Registration | `new GlacialCourseManip("glacial_course", 120, 20, 0, EnumManipulationType.QUICK, EnumManipulationRank.SUMMA, EnumBloodTemper.CONGEATIO, EnumVeinSections.LEGS)` |
| Setters | `.setSecondaryTend(EnumBloodTemper.ANIMUS)`, `.setCooldownTicks(40)`, `.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))`, `.setKit(() -> MovesetKit.of().move(GlacialCourseMove::new).build())`; then `Moveset.registerSchool(CONGEATIO, MOVE, glacial_course)` |
| Rank and Degree | Summa, D3: meets the `MOVE` target and fills the school's thinnest rung (Summa holds only Crystalline Bloom) |
| Memory item | `ItemInit.registerBloodMemoryItem("memory_glacial_course", ManipulationInit.glacial_course)` |
| Loom recipe | `memory_weaving/memory_glacial_course.json`: catalyst `minecraft:ice` (no other memory uses it, so the signature is unique), enzymes Congeatio 2 + Animus 1, blood 200; base Loom |
| Tree | `register("glacial_course", 1440, 140, "glacial_rampart")`, on the Summa row beside Crystalline Bloom (1490, 140) |
| Echo | `EchoCasts.register("glacial_course", ThermalEchoCasts::course)`: the echo dummy slides a short course on the Loom floor |
| Vesper | `excluded("glacial_course", "a movement move; Vesper keeps his own burrow")` |
| Sound | `manipulation.glacial_course.cast` in `ManipulationCastSounds`, played by the R cast and by `GlacialCourseMove.press` after payment: a skate hiss edited from the Game Audio Pro ice set, mono, a `docs/SOUND_CREDITS.md` row; no bell or copper timbre |
| Icon | `memory_glacial_course_overlay.png` from a new `tools/model_export/congeatio_moveset_sprites.py`, in the Glacial Grasp overlay's palette, a silhouette of its own (a skate-blade track) |
| Lang | `hemomancy.manipulation.glacial_course` "Glacial Course", `.desc`, `item.hemomancy.memory_glacial_course`, `hemomancy.manipulation.glacial_course.moveset.move`, mnemonist inquiry `line1`/`line2` and its JSON, `message.hemomancy.glacial_course.refused` |
| Liber line | on `frigid.json`, after Glacial Rampart: "Glacial Course (QUICK) is the movement key while your blood runs cold: a press drops you into a slide that freezes the water under it and chills whoever you pass, and kicks you off anyone already frozen solid. Keep holding with nothing to grab and the slide paves its own ice over water and short gaps. Cast on its own it lays a wide bridge of ice ahead of you." |

### Re-shaped: `osseous_bloom`, Crystalline Bloom (no new id)

- **R cast (pin).** Every harmable body within 6 blocks **that carries Rime**: damage = 25% of its current health x
  Crimson Mastery x (levels / 3), levels counted up to the raised cap of 5; the caps stay (12 a boss, 20 a body over
  100 max health, `SchoolCombatEvents.prepare`). Its Rime is then cleared. Bodies with no Rime are untouched.
- **Price.** 600 mL, Summa R-cast band 5 Temper, cooldown 60 (P03 numbers stand; re-priced in play).
- **Fails gracefully.** No rimed body within 6: refuses before payment (`message.hemomancy.osseous_bloom.no_rime`).
- **Its own.** Ferric shatters 3+ Rime on one direct hit for a flat number; the Flammeus burst is a reaction to the
  opposite school. The Bloom is Congeatio's own release: every level on every body, by health, at once.
- **Registration fix.** `osseous_bloom` gains its missing
  `setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.drudge_unsupported"))`.

## 5. Re-ranks, merges, retirements

| Change | Reason |
|---|---|
| No re-ranks | Every slot meets its target as ranked: `LIGHT` D1, `GUARD` D1, `MOVE` D3. Cryogenic Pulse and Rimebound Sentence keep their ranks and form levels. |
| `CruorJavelinRecallLight` merged into `CruorJavelinLight` | The recall becomes the first answer of the string; one light per kit. |
| Crystalline Bloom re-shaped (above) | The school had no spender of its own; the Bloom was a health-percent nova that read nothing. |
| No retirements | All nine keep a home. |

## 6. Looks

Each is its own `final`, package-private, static-only class in `client/render/world/`, hooked into
`ManipulationVisualRenderer` before the shared branches, on the school's `CRUOR` and `RIME` materials
(`LuxUmbraBatch.Material`, through `ThermalRenderTypes`). Timing and maths in a pure rules class beside it. Base tint
white, accents the hot pale core and the dark clot only. No rings, no vanilla particles; `HemoParticleData` cells and
glows only as accents.

### `RimeFlurryGeometry` (forms `RIME_FLURRY` in flight, `RIME_SPLASH` on the burst)

- Flight, drawn from a new `CruorJavelinEntityRenderer` for `Kind.FLURRY` (javelins stay drawn by
  `StrandRenderer.javelin`; the entity's `NoopRenderer` is replaced): five short shards of frozen blood that leave the
  Staff's head as one tight knot and loosen to about a block apart by the burst, each tumbling on its own seeded axis.
  Per shard: (1) shell, a translucent CRUOR sliver (alpha 0.3) with a two-position smear behind it; (2) core, a pale
  slit down its length; (3) a dark clot base. Between them (4) RIME `WISP` flecks shed against the motion, thickening
  toward the burst. No single trail line: the read is a fistful of ice opening in the air, not a bolt.
- Burst timeline (`RIME_SPLASH`, 14 ticks; the cue's radius is the splash's): 0 to 2 the shards crack apart into a
  hanging spray of rime cards at the burst point (sin overshoot), never a ring or an expanding circle; 2 to 7 the
  spray falls and settles (gravity-eased, a deliberate drop against the blood's upward drift) and, on the ground under
  the burst and on each body in the splash, a rime crust sheets in, a plate that frosts from its edges toward the
  centre (smoothstep), three-pass (SLASH base, clot rim, pale core); 7 to 14 the plates whiten and flake. No fingers
  (those are `ThermalGeometry`'s). Seeded per cast through `CueSeed.of`; the fan's three bursts are three cues.
- First person: the shards are drawn from the second tick of flight (the Staff's head is too close on the first),
  the burst in full: at 5.6 blocks it sits in the middle of the view.

### `GlacialCourseGeometry` (form `GLACIAL_COURSE`, body-anchored, `CasterFrame`)

- Layers, back to front: (1) the track, a ground-hugging CRUOR ribbon through the last 12 foot positions, alpha 0.3,
  a dark clot underside; (2) the heel spray, RIME `WISP` cards thrown off the trailing foot against the motion;
  (3) sinew, three frost strands creeping from the planted foot to the knee, heartbeat-pulsed; (4) a `FOCUS` knot
  under the leading foot where the ice forms; (5) on a kick-off, a skid flare at the caster's heel and a dent of frost
  on the body's side, nothing shattering (no `CRUOR_BREAK`, no spars: the spars are the Bloom's alone).
- Timeline: press 0 to 3 the ice blooms under the foot; 3 to 16 glide, track laid; hold steady-state; release or end
  8 ticks of fray (strands whiten, the track's alpha falls, the spray drifts up).
- First person: only the track ahead of the feet and the spray at the bottom edge; no leg strands.
- Pose: a low slide pose, one entry in `PlayerAnimationRegistry.THIRD_PERSON` after Venous Cling.
- Onlookers: the server sends the course's look as a keyed `ManipulationVisuals.attached(player, GLACIAL_COURSE, ...)`
  cue on the press (20 ticks), refreshed on each hold pulse and retired on release or end. Trackers draw it with no
  payload change, and the third-person slide pose reads the same cue for a remote player. Laid ice is the
  `frozen_cruor` block with its existing `CRUOR_FORM` cues.

### `CrystallineBloomGeometry` (form `CRYSTALLINE_BLOOM`, replacing the `BONE` cue for the Bloom)

- Layers: (1) under each spent body, cracks that rise from the ground round its feet (CRUOR, opaque core, translucent
  edges), with no line back to the caster; (2) on each body, spars of frozen blood erupting from the torso, two per
  level spent, three-pass (SLASH base, clot root, pale core); (3) a `FOCUS` knot at each spar's root; (4) RIME wisps
  off the spar tips.
- Timeline: 0 to 4 the cracks open under the feet (easeInOutCubic); 4 to 8 the spars erupt (sin overshoot); 8 to 12
  hold; 12 to 24 the spars crack and drop, fraying downward (ice falls; a deliberate break from the blood's upward
  drift).
- The cue's `count` carries the levels spent (at least 1).

The Sentence from the hand plays its existing `RIMEBOUND` cue and cage; the hand's last frame in
`StrandRenderer.grasp` opens the fingers away from the caged body. The pulse plays its existing `CRYOGENIC_PULSE`.

## 7. Build list

### Create

- `common/manipulation/congeatio/CruorJavelinLight.java` (recall, then the string; session beat map cleared through
  `TransientServerStateEvents`), `RimeStringRules.java` (pure: beat window 10 to 18, the rest, beat kinds, the flurry's
  speed, life and widening box, the burst test (first body, block, or life's end), splash radii 1.75 and 1.0, the fan's
  spread, what `strike` returns).
- `common/manipulation/congeatio/GlacialCourseManip.java` (the rime bridge, through `placeFor`),
  `GlacialCourseMove.java` (`MoveStrike` with `yields`; session map of running courses with each course's laid cells,
  cleared on the hub), `GlacialCourseRules.java` (pure: impulse, keep factor, steer cap toward the move input, the
  hold's speed floor and its decay, the lead distance, what a cell may take, the air cap, the free-pulse test, the
  press's footing test, the hold-or-latch choice).
- `client/event/GlacialCourseGlideInput.java` (the client glide driver, started from `predict` through `ClientBridge`,
  ticked from `MovesetMoveInput`; stopped by the server's end).
- `common/manipulation/congeatio/CrystallineBloomRules.java` (pure: damage by levels, caps, "has a target").
- `common/manipulation/congeatio/GlacialGraspGestures.java` (pure, on the grip's counter: the 6-tick quick window,
  full grip at `FORM_TICKS + FULL_GRIP_TICKS`, the window between, the instant form's counter).
- `client/render/world/RimeFlurryGeometry.java`, `RimeFlurryTimeline.java`; `GlacialCourseGeometry.java`,
  `GlacialCourseTimeline.java`; `CrystallineBloomGeometry.java`, `CrystallineBloomTimeline.java`.
- `client/render/entity/projectile/CruorJavelinEntityRenderer.java`; `client/player/GlacialCoursePose.java`.
- `tools/model_export/congeatio_moveset_sprites.py`; resources: `memory_weaving/memory_glacial_course.json`,
  `models/item/memory_glacial_course.json`, `textures/item/memories/memory_glacial_course_overlay.png`,
  `dialogue_inquiry/mnemonist/hemomancy/memory_glacial_course.json`, the sound file and its `sounds.json` event.

### Change

- Framework (asked of the framework ledger, built with this school if the ledger has not): `MoveStrike.yields` and
  `MoveService` asking it each held tick; `MovesetKit.Builder.quickRelease(ownerId, QuickRelease)` and the 6-tick
  window in `MovesetDispatcher`; `MovesetKit.Builder.gestures()` read by the Reliquary fan and by
  `ChooseFamilyVariantPacket`'s guard.
- `common/init/ManipulationInit.java`: `glacial_course` entry; `registerSchool(CONGEATIO, LIGHT, cruor_javelin)` and
  `(MOVE, glacial_course)`; Cruor Javelin's kit light `new CruorJavelinLight()`; the Grasp kit's `.quickRelease(
  "cryogenic_pulse", ...)` and `.gestures()`; `osseous_bloom` Drudge line.
- `GlacialGraspSculpting` (the full-grip release paying `rimebound_sentence` through its own entry; the instant form
  on a Set body setting `grip.held`); `CryogenicPulseManip` (a `castFrom(ServerPlayer)` both the R cast and the quick
  release call); `RimeboundSentenceManip` (a `castFrom(ServerPlayer, LivingEntity)` both the R cast and the gesture
  call, building the cage through `TemporaryIceManager.placeFor`, never `placeOwned`; re-count its line in
  `player-block-edit-allow-list.txt` if a count changes).
- `common/entity/projectile/CruorJavelinEntity.java`: `Kind` (`FLURRY`, `JAVELIN`) saved and synced;
  `thrown(level, thrower, from, kind, stage, paid)`; `show` (the `STRAND_ACCENT` JAVELIN cue) skipped for
  `Kind.FLURRY`; a flurry has no gravity, widens its box over its 4-tick life, bursts on its first body, block or
  life's end (the splash, its water freeze through `placeFor`, the `RIME_SPLASH` cue) and discards, never sticking;
  the drawn javelin's pierce of a Set body and its pierced set. `STUCK_TICKS` and `CUE_TICKS` stay the javelin's alone.
- `GlacialRampartSculpting` (Rime beside new columns); `OsseousBloomManip` (spend Rime; the unused `random` local
  goes).
- `ManipulationVisuals.Form` (+`RIME_FLURRY`, `RIME_SPLASH`, `GLACIAL_COURSE`, `CRYSTALLINE_BLOOM`),
  `ManipulationVisualRenderer` (hooks, `bodyAnchored`), `EntityRendererRegistrar`, `PlayerAnimationRegistry`,
  `ClientBridge` (start and stop the glide driver), `MovesetMoveInput` (tick it).
- `ItemInit`, `ManipulationTreeInit`, `ThermalEchoCasts`, `VesperManipulationCoverage`, `ManipulationCastSounds`.
- `en_us.json` (`hemomancy.manipulation.cruor_javelin.moveset.light` written for the close flurry);
  `books/libersanguinium/manipulations/pages/frigid.json` (the course line; Cruor Javelin's line gains the light: "Tap
  with a cold school active to fling a fistful of rime that bursts a few paces ahead and frosts everyone near the
  burst; the third tap throws three"; the Bloom's and Grasp family's lines rewritten to the gestures and the spend).
- `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt`.
- Docs: `MANIPULATIONS_AND_CASTING.md` (counts 115 to 116, roster, the moveset table, Set at three levels),
  `HEMOMANCY_REFERENCE.md` (Congeatio section, the Loom table), `wiki/Blood-Systems.md`, `wiki/School-Combat.md`
  (Set, the Bloom's spend, the kick-off's spend), `MANIPULATION_VISUALS.md` (three rows), `SOUND_CREDITS.md` (the
  skate hiss), `OPEN_QUESTIONS.md` (builder's calls, the play row), `PlayerAnimationRegistry`'s order in `AGENTS.md`,
  `CORE_LOOP_TEACHING_LEDGER.md`.

### JUnit

| Test | Asserts |
|---|---|
| `RimeStringRulesTest` | a tap at 10 and at 18 ticks advances, at 19 restarts; under 10 is dropped (consumed, unpaid); beat 3 is the fan (25 degrees) and then rests 10; a flurry bursts by 5.6 blocks at the latest, its box 0.3 at launch and 0.75 at the burst; splash 1.75 for a beat, 1.0 for each fan burst, 1.0 dmg and Rime 1, 2 wet, to every body in it; `strike` true for a drop, a rest tap and a fizzle, false only for an unknown owner |
| `GlacialCourseRulesTest` | 16-tick glide covers 10 to 12 blocks; steer never over 6 degrees a tick and follows the move input, the look only with no key; lead at 1 b/t and 100 ms is 4 blocks, and the crossed cells of a diagonal leave no corner gap; a cell takes air or a water source, never lava or a solid; the 17th air cell is refused; a pulse on ice this course laid is paid, on ice it did not lay is free; hold refused when the latch would answer `CLING` or `TENDON`; the hold's floor 0.4 to tick 40 and zero by 100; a swimmer and airborne over nothing do not take the press |
| `CrystallineBloomRulesTest` | 0 levels: no target, no damage; 3 levels = 25%; 5 levels = 41.7%; boss cap 12, big-body cap 20 |
| `GlacialGraspGesturesTest` | release at 5 press ticks: pulse; at 79 grip ticks: open; at 80 grip ticks with no squeeze: sentence; after a squeeze: never sentence; instant form released at 60 press ticks (grip at 80): sentence |
| `MovesetLoomCoverageTest` (framework) | now covers `glacial_course` |
| `RimeFlurryGeometrySourceTest`, `GlacialCourseGeometrySourceTest`, `CrystallineBloomGeometrySourceTest` | hooked before the shared branch; draws on CRUOR/RIME; no `ParticleTypes`; the course and flurry draw no `CRUOR_BREAK` |
| Existing, re-run | `EngramRecipeSweepTest`, `MemoryWeavingRecipeResourceShapeTest`, `MemoryOverlayResourceTest`, `ManipulationTreeCoverageSourceTest`, `EchoCastCoverageTest`, `VesperManipulationCoverageTest`, `ManipulationCastSoundsTest`, `SoundCreditsTest`, `CoreLoopTeachingGuardrailTest`, `LiberPageRegistrationGuardrailTest`, `PlayerAnimationGuardrailTest`, `PlayerBlockEditGuardrailTest`, `CommonClientIsolationTest`, `MovesetGuardrailTest` |

### GameTests (`CongeatioMovesetGameTests`, template `hemomancy:open_room` or the school's own, seeded rolls)

| GameTest | Asserts |
|---|---|
| `lightStringAnswersWithGraspActive` | Grasp active, Javelin known not equipped: three taps 10 ticks apart make two flurries and a fan of three; the ledger charges `cruor_javelin` 4, 4, 8 |
| `mashedTapsNeverCrackTheWhip` | taps every 2 ticks: only beats are thrown, no lash tap answers, nothing extra paid |
| `lightFallsToWhipWhenJavelinUnknown` | the plain tap answers |
| `lightRecallComesFirst` | aimed at a stuck drawn javelin, a tap recalls and returns half its blood |
| `stringLaysThreeLevelsOnOneBody` | one dry husk 4 blocks out caught by beats 1, 2 and the fan's middle burst: Rime 3 (Set); a husk in two fan splashes in the same tick builds once |
| `flurrySplashRimesTheKnot` | three husks within 1.5 of each other, 4 blocks out: one beat gives each 1.0 and Rime 1; a second beat inside 10 ticks lays nothing more |
| `flurryBurstsAtItsRange` | no body in line, a husk 1 block beside the line 5.5 blocks out: it takes Rime 1; a husk at 9 blocks dead ahead takes nothing |
| `flurryBurstsOnTheFirstBody` | two husks in line at 2 and 5 blocks: the burst is at the first, the second (3 blocks off) is untouched |
| `flurryFreezesThePondEdge` | a burst over water: the sources within 1 block freeze for 60 ticks, at most 9; adventure mode: none freeze, the husks still rime |
| `javelinPiercesASetBody` | two husks in line, the first at Rime 3: a stage-2 javelin damages both and sticks in neither husk; with the first at Rime 2 it breaks on the first |
| `courseWakesOnlyWhenKnown` | unknown: plain rush; known: slide, charged to `glacial_course` |
| `courseFreezesAPondAndItMelts` | slide across a 6-wide pond: cruor under the path, water again after 60 ticks |
| `courseHoldPavesAGapAndStopsDry` | a 5-gap crossed on laid cruor, every pulse paid; with 10 mL left the hold ends unpaid and laying stops |
| `courseCrossesAGapAtFullSpeed` | a 5-gap at full glide speed with a simulated 100 ms lag: the cells ahead are laid before the feet arrive |
| `courseHoldRidesForeignIceFree` | over a rampart top: the pulse costs no blood and burns Temper; over its own laid cells it pays |
| `courseKicksOffASetBody` | a husk at Rime 3 takes 2 and drops to Rime 2, the cooldown resets; the same husk again at once: no kick-off |
| `courseIntoAWallStillClings` | Venous Cling known: slide into a wall, hold: the cling roots |
| `courseTowardALedgeThrowsTheTendon` | gliding, touching nothing, crosshair on a ledge in reach, hold: the tendon throws, nothing paved |
| `pavingIntoAWallClings` | hold taken over a gap, the slide meets a wall: the course yields and the cling roots that tick |
| `courseRefusedOnProtectedGround` | adventure mode: no cell laid, the refusal line once, no crash |
| `rampartGuardRimesBesideTheWall` | a husk 1 block from a raised column takes Rime 1; the caster none |
| `graspQuickReleaseCastsPulseWhenUnlocked` | aimed at nothing and at a husk: form level 0: nothing, unpaid; level 1: the pulse, charged to `cryogenic_pulse` only (no Grasp pulse) |
| `graspFullHoldPassesSentence` | form unlocked: release at full grip, the husk stays caged and at Rime 3 for 120 ticks after the hand opens; locked: the hand opens |
| `sentenceCageRefusedOnProtectedGround` | adventure mode: the Sentence lands its damage, no cage block is placed |
| `graspFormsAtOnceOnASetBody` | held on the first pulse on a Rime-3 husk; the Sentence answers at 60 held ticks |
| `bloomSpendsRimeAndSparesTheUnrimed` | husks at Rime 3, 1 and 0: the first two damaged by level and cleared, the third untouched |
| `bloomRefusesWithNoRime` | nothing paid, the line shown |
| `flailTakesCongeatioGuardAndMove` | flail out: sneak-use raises the wall, the key slides |

### Review shots (the `movesetTuningClient` Congeatio scene: husks, a pond, a 5-gap, a wall)

First and third person each: a flurry opening in flight, its burst and crust on a knot of three husks, and the fan's
three bursts; a drawn javelin through a Set
husk; the course on grass, across the pond and paving the gap; the kick-off off a Set husk; the guard wall beside a
rimed husk; the quick-release pulse; the Sentence's cage after the hand opens; the Bloom on three rimed husks. An
onlooker still of the course and the string through `tools/review/review-onlooker.ps1`. The Reliquary's Congeatio
drawer with the moveset row lit and dim (D1 and D3 players), and the Grasp family's fan equipping a form for a pin.

### Risks for the builder

- The three framework additions (`yields`, `quickRelease`, `gestures`) touch shared code other schools may want; if
  the framework ledger builds them first, use its names.
- The 6-tick quick window delays any Sculpting the heavy claims by 6 ticks of server time; the hand's timers count
  from the press so its feel is unchanged, but judge it in the tuning client.
- The glide driver and the server's lay-ahead must agree on the path; the server corrects only kick-offs, dry courses
  and ends. Judge the feel in the tuning client at 50 and 150 ms.
- Set is read from synced icons on the client; a mob whose icon row is hidden behind a wall still reads its levels.
- The Bloom's 600 mL may now be too dear for what it does on thin Rime; tuned in play (LP-12 targets).
- Lava under a gap is never paved; the course does not warn of it.
- The flurry Rimes every body in its splash, so one string can Set a tight pack close in front; with the Bloom that is
  a strong opener. Judge the 1.75 radius and the 16 mL string against packs in the tuning client before raising the
  price; the light still reaches nothing past about six blocks, which is the price it pays.

## Critique answered

All twenty-four findings of the 2026-11-26 critique were checked against the design and the code and taken; the design
above carries each change (the hold's latch rule and `yields`, the free pulse, the quick window, the Sentence passing
the hold on, the fan in place of the light javelin, the 10-tick beat spacing, `strike`'s returns, laying ahead, the
glide driver, the kick-off's spend, the pierce in place of the pin, the grip counter, the `gestures()` flag, the keyed
onlooker cue, `placeFor` in `castFrom`, Set at three levels, the swimmer, Gloam named, the looks, the bridge, steering
by input, the tree and Drudge lines, the entity's kind and cue changes, the sound row). None was rejected.
Two were taken in a different form from the suggestion: finding 6's GameTest is `stringLaysThreeLevelsOnOneBody`,
because the 10-tick spacing now lets one string lay three levels; and finding 10's kick-off spends one Rime level
instead of keeping a per-body stamp, so no session map is needed and a body can be kicked again only once re-Set.

**Cross-school read (2026-11-26).** The rime string's beats 1 and 2 were one fast dart down the look at about 20
blocks, the same shot as Ferric's needle flick (one needle at 24-plus blocks) with only a different leaving; the flick's
lodging is Ferric's whole school, so Congeatio changed. Taken as suggested: each beat is now a close, wide **flurry** of
rime shards (`Kind.FLURRY`, 1.4 b/t, no gravity, a widening box) that bursts on its first body, a block or at about 5.6
blocks into a 1.75 splash that Rimes and lightly wounds every body in it; the fan stays as beat 3, three flurries 25
degrees apart with 1.0 splashes. The splash leads and the light reaches nothing past six blocks, so Ferric keeps the
long single shot and the drawn javelin keeps Congeatio's own reach. Price 4, 4, 8; the dart's direct-hit bonus is gone;
`RimeDartGeometry` became `RimeFlurryGeometry`; the string's GameTests and rules test were rewritten. The read also
checked Mortem's reaping cut (a melee swept arc), Ductilis's arc tap (nearest body in a cone) and Lux's glint and
Prismatic Reproof (hitscan): the flurry is thrown and placed at a point ahead, so it collides with none.
