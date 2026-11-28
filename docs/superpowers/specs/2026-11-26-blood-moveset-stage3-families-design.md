# The blood moveset, stage 3: a complete moveset for every Temper

Status: **framework design, 2026-11-26. Built without a per-school approval gate, on the owner's standing instruction
of the same day.** Nothing built yet.

Stage 3 of [the blood moveset](2026-11-25-blood-moveset-design.md), after
[stage 2](2026-11-25-blood-moveset-stage2-tools-design.md). Surveys of all eight schools and of the Loom, Reliquary and
registration plumbing are in `.superpowers/sdd/2026-11-26-moveset-stage3/survey/`.

Lines marked **(owner)** are the owner's. Everything else is the writer's call and is recorded as a builder's call in
`docs/OPEN_QUESTIONS.md` when built. Every number is a first value.

## The owner's instruction (2026-11-26)

Keep going through stage 3 until all eight Tempers have complete loadouts for their movesets, integrated properly
into the Mnemonic Reliquary, with the moves still unlocked through the Somatic Loom at the appropriate Degree for each
manipulation tied to the moveset. **(owner)**

## What "complete" means here

1. Every Temper has a move of its own in each of the four slots (`LIGHT`, `HEAVY`, `GUARD`, `MOVE`).
2. Each of those moves has its own mechanic. None is a recolour of another move, in its own school or any other
   (the ruling of 2026-11-12 stands).
3. Every manipulation of the school has a home: a school slot, a heavy family's gesture, an accent, an auxiliary pin,
   a tool or a passive. Nothing is left with no way to reach it.
4. The Reliquary shows a Temper's moveset as a moveset and equips families as families.
5. Every memory tied to a slot is woven at the Somatic Loom and learned at the Brazier at its rank's Degree. A slot
   wakes only when its memory is known (and, for a form, unlocked).

This goes past the first design, where a Temper replaced only the slots it already had a move for. Six schools lack a
guard or a movement move today (the table below). Each gap gets a new mechanic, never a copy.

## The model

### School slots

Each Temper names three **school moves**: its `LIGHT`, its `GUARD` and its `MOVE`. Each is one memory.

A slot is answered in this order:

1. the active family's own kit move for that slot, if it has one;
2. the school move of the **active family's Temper**, if that memory is known;
3. plain blood.

So activating any Congeatio family brings Congeatio's light, guard and movement with it, as far as the player has
learned them. With nothing active, every slot is plain blood.

- A school move takes no loadout slot and is never equipped: known is enough, like the base kit. Its role is `SCHOOL`.
  It can still be equipped and pinned for its own R cast.
- Animus is plain blood. Its school moves are the base kit that exists (the whip tap, the guard and riposte, the
  rush, cling and tendon). Animus gains families, not school moves.
- `HEAVY` has no school move. The heavy is the active family: that is the choice the player makes on the ring.
- Registration is in `ManipulationInit`, beside `registerBase`. The `moveset` package still names no manipulation.

### `MOVE` can be overlaid

Today `MOVE` is plain blood only (a press rushes; a hold latches a cling or a tendon). Stage 3 lets a school move
replace the **press**, the **hold**, or both, through one small interface the movement service asks before plain
blood. A part the school move does not replace stays plain (a Tenebris player still clings).

### Heavy families

- A mastery family (the twelve in `ManipulationFamilyRegistry`, and any a school adds) is **one loadout entry** that
  brings every unlocked form, as Blood Shot and Ferric do today. Its forms are spread over the heavy's gestures: a
  quick release, a full charge, the hold itself, the accent.
- A form is equipped on its own only to pin its R cast.
- A standalone held memory (the ice hand, the javelin, the dome) is a family of one.
- A memory whose R cast is a burst, a buff, a summon or a toggle stays an auxiliary: it is pinned. Pins are for
  exactly these.

### Weapon forms

A Staff weapon form is a ring entry of its Temper. While it is out, left and right click stay the weapon's own. Its
`MOVE` is its Temper's school move. Its `GUARD` is its Temper's school guard when the form has no sneak-use of its
own, and stays the weapon's own where it has one.

### The plain block always answers (BM-2)

When the active family's or school's guard claims nothing at the aim (a wall move aimed at a creature or the air), the
plain block stands in. The guard key always guards.

## The Loom and the Degrees

Learning stays two steps: weave the memory at the Somatic Loom, burn it at a lit Iron Brazier.

- Every school move and every family form is its own memory with its own `memory_weaving` recipe. The rank sets the
  Loom it needs (Humilis to Summa on the base Loom, Magister on the Ganglionic, Perfectus on the Cortical) and the
  Degree to learn it (0, 1, 3, 5, 6).
- A form also needs its baseline known and at the form's mastery level, as today.
- A move wakes when `Moveset.knows(owner)` is true. Nothing else unlocks a slot.
- Targets for a school's slots: `LIGHT` learnable by Degree 1, `GUARD` and `MOVE` by Degree 3. An existing memory
  keeps its rank unless that would break the target; a re-rank is listed in the school's design with its reason.
- A new manipulation gets everything the progression survey's checklist names (registry entry, memory item and icon,
  Loom recipe that passes `EngramRecipeSweepTest`, tree node, the school's Liber page, lang, cast sound event, the
  count and snapshot pins).
- A new test pins it: every base, school and kit owner has a Loom recipe, or is on a short documented list (weapon
  forms through the graft, the Staff bond's gifts, the Ringmaster's gift).

## The Reliquary

- Each Temper's drawer gains a **moveset row**: three small sockets for the school's light, guard and movement. A
  known one is lit. An unknown one is dim and its tooltip says what it is and the Degree to learn it at.
- Below it, the drawer lists heavy families (one icon each), then pin-only memories, then known tools.
- Hovering a family shows its gestures and which form fills each, lit or dim, with each form's Degree and mastery
  level.
- Dragging a family to the relic equips one entry. Right click still cycles a pin.
- The relic's sockets show, for the carried family on hover, the full moveset it would give: its own moves, the
  school's, and plain blood for the rest.

## The schools today, and the gaps

From the surveys. "Has" lists memories that can honestly fill the slot from what they already do.

| Temper | `LIGHT` | `HEAVY` | `GUARD` | `MOVE` |
|---|---|---|---|---|
| Animus | whip tap (base) | charged whip, Blood Shot, Binding, Living Land | guard and Riposte (base) | rush, cling, tendon (base) |
| Flammeus | Searing Lash tap | Searing whip, painted fire | **none** | the Scalding Updraft family (R casts today) |
| Congeatio | Cruor Javelin, thrown quick | ice hand, javelin | Glacial Rampart | **none** |
| Ferric | a single needle (nothing quick today) | needle volley, spike run | Ferric Rampart, Iron Retort | **none** |
| Ductilis | Synaptic Jolt's arc | the live jolt, Deadly Gaze | Sanguine Ward | **none** (Axonal Transduction is network-bound) |
| Lux | Hematic Flare's ray | the searchlight, White Verdict | **none** | Radiant Wake's glide |
| Mortem | Hemorrhage (no hit of its own) | nothing held and aimed | **none** | **none** |
| Tenebris | Gloam Laceration tap | Gloam whip, the dome | Black Veil (a placed zone, not a guard) | Umbral Step |

## Seeds for the gaps

Each school's design starts from these and may change them, as long as the move stays its own. They are chosen so no
two schools solve the same slot the same way.

| Temper | Slot | Seed | What makes it its own |
|---|---|---|---|
| Animus | family | **The tide.** A crest of blood gathered on the hold and rolled along the ground on release, carrying what it hits. | A travelling ground crest; mass and knockback |
| Animus | guard family | **The wall.** A slab of blood raised from the floor where the guard is aimed, held up by the hold. | Placed cover that stands only while fed |
| Flammeus | `GUARD` | **Cautery.** The guard stores the heat of what it stops and vents it forward on release; melee strikers are scalded. | Stored, then spent |
| Flammeus | `MOVE` | **Updraft.** The press launches off footing; the family's forms shape the launch (hover, burst). | Vertical |
| Congeatio | `MOVE` | **The rime slide.** The press lays ice underfoot and the player slides, keeping momentum; held, it paves on, across water too. | Momentum on a laid path |
| Ferric | `LIGHT` | **The needle flick.** One forged needle that sticks; needles left in a body are what the heavy and the guard act on. | Sets up its own school |
| Ferric | `MOVE` | **Repulsion.** The press pushes the player away from the face they aim at: a vault off a floor, a kick off a wall. | Pushes, where the tendon pulls |
| Ductilis | `MOVE` | **The signal step.** The player crosses as a signal to a creature they have marked or disrupted, or along a live conductor, and arrives beside it. | Needs a marked target |
| Lux | `GUARD` | **The pane.** A held pane of light that sends projectiles back the way they came and lays Illuminated on whoever strikes it. It reduces nothing. | Returns, does not absorb |
| Mortem | `LIGHT` | **The reaping cut.** A short aimed cut that does little now and lays the school's afflictions. | The hit is the affliction |
| Mortem | `HEAVY` | **The draw.** A held, aimed tether that drains an afflicted body; it reads the afflictions on it. | Scales with what the light laid |
| Mortem | `GUARD` | **The debt.** Hits taken while guarding are owed, not reduced: they come due over the next seconds unless paid down by harming the afflicted. | Deferred, and can be paid |
| Mortem | `MOVE` | **The gravewalk.** The player sinks and travels a short way under the surface, unseen, and rises. | Under the ground |
| Tenebris | `GUARD` | **The veil.** The first strike passes through an afterimage and the striker loses its target; it works only in the caster's own dark. | Negates by absence |
| Tenebris | `MOVE` | **The step.** The press blinks toward the aim through darkness; in light it is only the plain rush. | Depends on light |

Mortem's debt must differ from Endless Hour's deferral, and Ductilis's step from Umbral Step. Each school's design
says how.

## Each school's design

One file per Temper, `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-<school>.md`, with these sections:

1. **Homes.** A table of every manipulation in the school and where it lives now.
2. **School moves.** `LIGHT`, `GUARD`, `MOVE`: the owner memory (existing, or new), its rank and Degree, the inputs,
   the numbers, the price and its Temper band, how it uses the school's state, and what makes it its own.
3. **Heavy families.** Each family and its gesture map.
4. **New manipulations.** Full registry data, Loom recipe, tree parent, Liber line.
5. **Re-ranks, merges, retirements.** Each with its reason.
6. **Looks.** One geometry class per new focal move, with its layers and timeline, to `docs/MANIPULATION_VISUALS.md`.
7. **Build list.** Files to create and change, tests and GameTests by name, review shots.

## Constraints

Everything in the stage 1 and stage 2 specs, and:

- A school's code stays in `common/manipulation/<temper>/` and its client classes by function. No shared "kit"
  class that two schools' moves both use: that is how recolours start.
- A new move pays through its owner memory on the Sculpting pulse path, burns Temper by its price band, and never
  refuses for lack of Temper.
- Targets come from `ManipulationCombatHelper`. Blocks a move places or breaks go through `PlayerBlockEdits`. Movement
  is granted through the movement service; flight only through `FlightArbiter`.
- No vanilla particles, no copper on the Harbinger lane, no rings or funnels. Sounds follow `docs/SOUND.md`.
- Saint gifts keep their Degree 8 and trial gates. They are auxiliaries unless a design shows a slot move that keeps
  the gate.
- Teaching text, `AGENTS.md` and the topic docs are updated with each batch.

## Amendments after the school designs (2026-11-26)

The eight designs are written, each critiqued and revised, and one reader checked all eight against each other. The
summaries are in `.superpowers/sdd/2026-11-26-moveset-stage3/design/summaries.md`. These points change or add to the
framework above.

**Animus may have one school guard.** "Animus gains families, not school moves" has one exception: the Hematic Slab
(`hematic_slab`, new, Summa) is registered as Animus's school `GUARD`. Aimed at a floor it raises the wall the owner
named; aimed at a creature or the air it claims nothing, so the plain block and the Riposte answer.

**The seeds that changed.** Ductilis's movement became the **signal run** (the caster is carried through charged
bodies, never teleported), so it stays clear of Tenebris's step. Ductilis's heavy moves charge between bodies instead
of latching one, clear of Mortem's draw. Ferric's movement is the **Recoil** (a shove apart from a needled body, a
bank off a wall). Ferric's guard is the **Retort**, not a swept wall, which is Congeatio's. Flammeus's tap **sears the
whole line** of the strand. Congeatio's light is a close **rime flurry**, leaving the long single shot to Ferric.
Mortem's guard is the **Dead Pledge**; its player text says "pledged" and "owed", never "debt".

**New memories: eight.** Animus `hematic_tide` (Magister) and `hematic_slab` (Summa); Congeatio `glacial_course`
(Summa); Ferric `ferric_recoil` (Mediocritas); Ductilis `saltatory_conduction` (Summa); Lux `specular_pane` (Summa);
Mortem `dead_pledge` and `gravewalk` (both Summa). Flammeus and Tenebris add none.

**Re-ranks and merges.** Radiant Wake drops from Magister to Summa so Lux's movement is learnable at Degree 3. White
Verdict becomes a form of Hematic Flare, Exsanguinate a form of Insatiable Hunger, Eclipse Well a form of Umbral Rend:
fifteen families and thirty-two forms once both batches are in.

**Hooks built once, before any school** (several designs asked for the same thing under different names). Built
2026-11-26 (framework task 10); the reference school builders code against, with what each design called each hook, is
`.superpowers/sdd/2026-11-26-moveset-stage3/framework/HOOKS.md`.

| Hook | Contract (final names) |
|---|---|
| Movement prediction | `MoveStrike.predictPress(Player, Vec3)` returns a `MoveStrike.Prediction`: `SCHOOL` (the client moves the body as the school move), `PLAIN` (the client guesses the plain rush), `NONE` (nothing; the default). `predictHold(Player)` at the latch; `predictTick(Player, int ticks, boolean held)` each client tick while a claimed press or hold is live, false ends it. The press carries the prediction (`MovesetMovePacket`); `MoveStrike.press(ServerPlayer, Vec3, boolean predicted)`. A refused `SCHOOL` press gets the one `MovePressDeclinedPacket(readyIn)` (`MoveStrike.readyIn`, client `MoveStrike.declined`), then the plain rush; so does a guessed latch the school does not take, a dropped guessed press or latch, and an end the server decides while the client carries the motion (`MoveService.stopGuess`) |
| Yielding a hold | `MoveStrike.yields(ServerPlayer)`, asked each held tick before `tick`: true releases the hold and plain blood's latch runs that tick (this is also the designs' "relatch") |
| The plain latch as a query | `MoveService.plainLatch(ServerPlayer)` returns `MoveRules.Latch` (`NONE`, `CLING`, `TENDON`) and changes nothing; `MoveService.push(ServerPlayer, Vec3)` (and `push(..., boolean tell)`) is the one way a school movement sets the player's velocity |
| Work that outlives the key | `MovesetTicks.start(ServerPlayer, String name, Ticker)`: per-player server work ticked from `MoveService.tick` until done, replaced, stopped, death, respawn or dimension change, or logout; each end told once (`MovesetTicks.End`) |
| The plain block as a service | `GuardService.meet(LivingDamageEvent.Pre, ServerPlayer, GuardTerms)` applies the plain block's arithmetic (arc, projectile rule, excluded sources, payment, drop when unpaid) at the caller's `GuardTerms` (share, price per point, arc, payer: the plain source or the owner's pulse) and returns `GuardService.Met`; `GuardService.standIn(ServerPlayer)` as built |
| One priced pulse | `PulsePrice.pay(ServerPlayer, BloodManipulation owner, double price, int cadence, int creditedUses)`: a price paid once as one pulse of its owner (the designs' "price record as `ParryPrice`") |
| Defender order | `DamageStages.GuardBand` `NEGATE`, `REDUCE`, `DEFER`: negate first, the plain block then the reduce band, the body's own defenders, defer last. One guard answers a hit: once a guard stage changes the amount, no later guard stage meets it. A guard joins with `DamageStages.guard(band, entry)` in `ManipulationInit`; a guard move told of a refused pulse (`VerbSculpting.refused`) stands down to the plain block (`MovesetHolds.standDown`) or drops (`GuardService.dropHold`); a school's reader of what lands with `DamageStages.reader(entry)`, run last in `consumers` |
| One quick-release window | `MovesetTuning.quickReleaseTicks` (6); `MovesetTuning.quickRelease(int heldTicks)` and `MovesetHolds.quickRelease(Player)` (from the tick the hold began) answer for every family. Blood Shot had no threshold of its own (any release short of the Mortar fires the shot) |
| The accent | `SculptingSessions.accent(ServerPlayer)`: any open session whose Sculpting `takesAccent()`, held channel or not |
| A family's variant | Already the model: `Moveset.layers` answers with the chosen form's own kit (`FamilyEntries.answeringEntry`); a baseline kit varies a gesture by reading `Moveset.variant`. No `heavyByVariant` was added |
| Lash traits | `LashStyle.searsLength(float)`, `darkBy(LashStyle.ShadeTest)`, `opensChain(Predicate<Player>)`, neutral on `PLAIN` and carried by every builder; `StrandService` reads none yet (Flammeus and Tenebris build that) |
| Losing a target | `ManipulationCombatHelper.untarget(Mob)` drops target, last attacker and a brain's attack memory; the Absorption rider uses it |
| Review scenes | `MovesetTuningScene` (name, shots), one line each in `MovesetTuningScenes.ALL`; `-PmovesetOnly` keeps a scene by its name or a shot's |

## Build order

1. **Framework:** school slots, the `MOVE` overlay, the `SCHOOL` role, weapon forms' guard and movement, the plain
   block standing in, families as one entry for all twelve, the Reliquary's moveset row and family view, the HUD and
   radial showing school moves, the Loom coverage test.
2. **Batch A:** Animus, Flammeus, Congeatio, Ferric. Parallel code, then integration, GameTests and client stills.
3. **Batch B:** Ductilis, Lux, Mortem, Tenebris. The same.
4. **Closing pass:** the Reliquary and Loom checked across all eight in a client, teaching text, docs, a final review
   against this file and the eight school designs.

## Proof

- `./gradlew.bat test` and `runGameTestServer` green after each batch.
- A GameTest per school move and per family gesture: it wakes only when known, pays its owner, and does what its
  design says.
- Client stills of every new move in first and third person, and of the Reliquary's drawers for all eight Tempers.
- Feel is the owner's to judge, school by school, in the tuning client.
