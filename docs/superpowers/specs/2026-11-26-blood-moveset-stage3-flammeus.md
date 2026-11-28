# The blood moveset, stage 3: Flammeus

Status: **school design, 2026-11-26, revised after critique the same day and again after the cross-school read (the
`LIGHT` is now the sear). Nothing built.** Written under
[the stage 3 framework](2026-11-26-blood-moveset-stage3-families-design.md), which binds it, on top of
[stage 1](2026-11-25-blood-moveset-design.md) and [stage 2](2026-11-25-blood-moveset-stage2-tools-design.md). The
code as it stands is `.superpowers/sdd/2026-11-26-moveset-stage3/survey/flammeus.md`. Every number is a first value
and every line is the writer's call, recorded as a builder's call in `docs/OPEN_QUESTIONS.md` when built.

## What Flammeus already is

Flammeus has one state, **Searing**: a single-level burn (80 ticks by default, 1 damage a second) that a refresh
extends, that water, rain and Fire Resistance clear, and whose depth is its seconds of burn left (1 to 4). Almost every
Flammeus hit lays it. Only Vitric Combustion spends it: +1 per second of burn left, up to +4, and the burn is gone.
Against Congeatio, a direct Flammeus hit on Rime bursts it.

So the school's loop is **lay the burn, keep it deep, cash it in glass**. The four slots are built to that loop:

| Slot | Move | What it does to the loop |
|---|---|---|
| `LIGHT` | **the sear** (Searing Lash's tap) | The strand burns its whole length: every body on the line takes 80 ticks of Searing, so one tap primes a row for the full +4 |
| `HEAVY` | the Searing whip, painted fire, the **vitric seed** | Two families lay the burn at range and on ground; the seed chips it down and cashes it |
| `GUARD` | **Cautery** | Banks the heat of what it stops and hurls it back as a molten slug on release |
| `MOVE` | **the Updraft** | A short jet off footing that scalds the column it leaves; held, the player hangs on the heat and slams down |

What sets Flammeus apart from the other seven: its light burns down a line rather than striking a point, its defence
turns damage into an attack it releases, its movement is vertical (up on a jet, down in a slam), and its payoff is a
charge planted at the aim and blown on the release. Nothing
here is a wall, a blink, a slide, a glide or a beam. Rain is the school's weather to fear: every Searing it lays is
washed off at once. Cautery's bank is the caster's own heat, so rain does not touch it.

Degree path: by Degree 0 the Updraft's jet (and, at mastery 1, the Soaring jet) and painted fire; by Degree 1 the tap,
the whip, Cautery, the hang and slam, and the Expulsive jet; by Degree 3 the vitric seed. That meets the framework's
targets (`LIGHT` by 1, `GUARD` and `MOVE` by 3) with no re-rank.

## 1. Homes

The survey counts **13** manipulations with Flammeus primary (its table, rows 204 to 216). All 13 are here.

| # | Manipulation | Rank / Degree | Home | Where it answers |
|---|---|---|---|---|
| 1 | `searing_lash` | Mediocritas / D1 | school `LIGHT`; `HEAVY` family of one | The sear (the tap, given a `LashStyle` rule of its own, section 2) is the school light. As the active family its kit gives the sear and the charged whip. R cast pinnable |
| 2 | `cauterizing_rebuke` | Mediocritas / D1 | school `GUARD` | Cautery (new kit move, section 2). Role `SCHOOL`. R cast (the self-cleanse) pinnable |
| 3 | `scalding_updraft` | Humilis / D0 | school `MOVE`, baseline | The plain press: the Scalding jet (new `MoveStrike`, section 2). Role `SCHOOL`. R cast pinnable |
| 4 | `soaring_updraft` | Humilis / D0, form L1 | `MOVE`, press looking up | The steep, long jet |
| 5 | `suspended_updraft` | Mediocritas / D1, form L2 | `MOVE`, the hold | The hang and slam |
| 6 | `expulsive_updraft` | Mediocritas / D1, form L3 | `MOVE`, press while sneaking | The short hop that throws bodies out |
| 7 | `crimson_flame_conjuration` | Humilis / D0 | `HEAVY` family of one; tool | Painted fire and its flare accent, as built. Kindling answers unasked in the open grip. R cast pinnable |
| 8 | `vitric_combustion` | Summa / D3 | `HEAVY` family of one (re-shaped) | The vitric seed (new kit move, section 3). R cast (the charged blast) pinnable |
| 9 | `conjure_torch` | Mediocritas / D1 | weapon form (ring entry) | Its own swing and breath. Its `GUARD` is Cautery (through `FormGuard`, already built), its `MOVE` the Updraft |
| 10 | `sanguine_ignition` | Humilis / D0 | auxiliary pin | Point-blank nova on R or G. A burst stays a pin |
| 11 | `furnace_veins` | Magister / D5 | auxiliary pin; tool | The held heat field on its key (continuous; reason in section 5). Stokes furnaces unasked in the open grip |
| 12 | `phoenix_debt` | Perfectus / D6 | auxiliary pin (passive) | Toggled on the loadout; the death-save erupts as built |
| 13 | `pyretic_forge` | Humilis / D0 | tool; pin | Smelts drops and fires its recipe blocks unasked. Its R cast is still marked for removal after review (not this design's call) |

Not covered (Flammeus secondary only): `blood_rush`, `hematic_flare`, `cryogenic_pulse`, `bloom_of_rot`.

## 2. School moves

### `LIGHT`: the sear (owner `searing_lash`, Mediocritas, D1)

The tap as registered by the framework (`registerSchool(FLAMMEUS, LIGHT, searing_lash)`), given one `LashStyle` rule
that changes what it does: the plain tap strikes the first body on its line and stops there; the sear does not stop.
The strand snaps out straight to its full length and burns along all of it, so every body the line crosses is struck
and lit, and the tip, where the crack is, strikes hardest. It is lash data on the one strand (the strand ruling holds;
no second strand, no new Sculpting).

- **Input:** left click in the weapon grip, with any Flammeus family active (Crimson Flame, Vitric Combustion; the
  torch's ring entry has its own click). Needs Searing Lash known, not equipped. Unchanged.
- **The line:** from the hand along the look to the strand's full length (Searing's rope is 1.25 long, so the sear
  reaches further than any other tap), clipped at the first solid face. Bodies from
  `ManipulationCombatHelper.swept` along that segment at the strand radius, each passing `canHarm`. The line does not
  end at a body.
- **The tip and the length:** the body nearest the line's end is the tip and takes the whole tap, 7 (as built). Every
  other body on the line takes the length's share, 0.5 (3.5). Each, tip and length alike, takes 80 ticks of Searing as
  a direct Flammeus hit, so each Rime-holding body bursts its Rime.
- **Price:** 24 mL and a 20-tick tap gap, once for the line however many it crosses (as built). Burns no Temper (a lash
  tap, NQ-04-8).
- **State:** 80 ticks reads depth 4, so one sear primes every body in a row for the seed's full combustion bonus: sear
  the file of them, plant the seed where they bunch.
- **Fails:** no body on the line: the strand still burns its length and is paid, as the plain tap pays before it looks.
  Short blood: the tap does not leave. A wall in front cuts the line there; nothing behind it is touched.
- **Its own:** Animus's whip tap strikes one body and stacks Pressure on it; Gloam's tap is three tails on one body,
  ambushes from behind or in shade and chains to a finisher; Gloam's pierce belongs to its charged throw, not its tap.
  The sear is one strand, uncharged and instant, that lays its whole length on a line at once: it rewards lining
  bodies up, where the other two reward the one body's position or rhythm. Nothing travels and nothing is left on the
  ground (not painted fire). The `searsLength` trait is Flammeus's alone; no other lash sets it.

### `GUARD`: Cautery (owner `cauterizing_rebuke`, Mediocritas, D1)

The guard stores the heat of what it stops and hurls it back on release. The memory already burns afflictions out of
its caster and flares outward; Cautery is that act made a held guard, so no new memory is needed.

**Inputs.** Sneak and hold use in the weapon grip with a Flammeus family active, or with the Living Torch out (the
torch's use already asks `FormGuard` first). Release lets go. Cautery claims every aim (an `AIR` target), so the plain
block never stands in while it is known. It replaces the plain block and does not open Hematic Riposte's window: its
own timing reward is the hot raise.

**Tick by tick.** Heat lives only within one raise: it starts at 0, the release spends it, a dropped guard loses it.

| Tick | What happens |
|---|---|
| 0 | `begin`: the first upkeep pulse (3 mL) is paid at the raise, as `GuardRules.upkeepDue` has it. The guard is up after 3 ticks (the cue's emerge) |
| 0 to 6 | **Hot raise.** A block in this window banks double heat. A raise begun within 10 ticks of the last lower gets no hot raise |
| every 20 after | Upkeep pulse, 3 mL |
| on a hit | A direct hit or projectile from inside 90 degrees either side of the look loses 40% of its damage. Each point taken off costs 3 mL (one pulse through Cauterizing Rebuke) and banks 1 heat (2 in the hot raise). Explosions, falls, thorns, bypassing sources and a school's area or lingering hits are not met, as for the plain block |
| on a fire hit | A hit of `#minecraft:is_fire` from inside the same arc **with a direct entity** (a blaze's shot, a fireball's impact, another caster's torch breath) is stopped whole for 1.5 mL a point and banks 1 heat a point (2 in the hot raise). `hemomancy:searing`, `on_fire`, `in_fire`, `hot_floor`, `campfire` and `lava` are never met: they burn as on an unguarded caster and bank nothing. Standing in painted fire banks nothing |
| on a melee hit, heat 6+ | The striker (the direct entity is the attacker, within 3 blocks, passing `canHarm`) is queued for a scald, which costs 1 heat. `CauteryGuard`'s server tick deals it the next tick, outside the damage stage: 1 fire damage x Crimson Mastery as a direct Flammeus hit, 60 ticks of Searing. At most once per striker per 10 ticks |
| release | **The vent**, if heat is 2 or more (below). Heat goes to 0 |
| release, heat 6+ | The vent also burns one of Poison, Wither, Necrosis or Blood Loss off the caster (the R cast's list, in that order), for 1 health (never below 1) |

**The vent.** The clot in the palm is hurled as one slug of molten blood along the look, 2 blocks a tick. It stops at
the first body passing `canHarm`, the first solid face, or 6 blocks (x Sanguine Reach), and splashes there into a short
flat fan that carries on along the look's flat direction: 3 blocks deep, 50-degree half-angle, line of sight from the
splash point, targets from `ManipulationCombatHelper.cone` with `canHarm`, the struck body always included. Damage
(1 + 0.5 x heat) x Crimson Mastery; Searing 40 + 10 x heat ticks (up to 160); knockback 0.3 + 0.05 x heat along the
look. Paid 2 mL a heat point, one pulse. Heat caps at 12 and is kept as a fraction. Walking pace while raised is 0.45.

**Price and Temper.** Upkeep 3 mL/s (band "up to 10", 0.5 Temper a second). A block pulse at 3 mL a point, a drink
at 1.5 mL a point and the vent at 2 mL a heat point each burn by their band over a 20-tick cadence (a 12-heat vent is
24 mL: 1 Temper). Flammeus Temper. A dry pulse lands softer: the block share falls with the work scale, and a dry
vent's damage and Searing scale by it.

**State.** Cautery builds: the vent lays the longest Searing in the school (160 ticks at full heat, which outlasts two
taps and keeps the seed's +4 primed through a chase), and a hot guard scalds its strikers. It never spends Searing. A
Rime-holding body scalded or vented bursts its Rime (the opposite-school reaction).

**Fails gracefully.** Short blood on an upkeep pulse: the guard drops, the heat is lost with a smoke cue, and the
plain guard's dry message shows. A hit or drink that cannot be paid lands whole and drops the guard. A vent with heat
below 2 does nothing and costs nothing. A vent with no one in reach still flies, splashes and is paid. It places and
breaks no blocks.

**Its own.** The plain block halves and is done; Riposte counters at once; the two Ramparts place cover; the Lux pane
returns projectiles and reduces nothing; Mortem's debt defers the hit; the Tenebris veil is not there to be hit;
Ferric's Retort barbs its striker at once. Cautery takes less than the plain block, keeps what it takes as heat,
drinks aimed fire, and spends the bank as a thrown splash when the guard comes down. The torch's breath is a held
stream from the hand; the vent is one slug that bursts where it lands.

### `MOVE`: the Updraft (owner `scalding_updraft`, Humilis, D0; forms on gestures)

The press lights a short jet under the soles off footing; the gesture picks the jet; the hold hangs on the heat and
slams. It replaces the plain **press** only on footing and claims the **hold** only where the plain latch would take
nothing, so a Flammeus player still dashes in the air, still clings and still zips.

**Gestures.** Read on the client and the server from input both already have; no stored choice, no new serverbound
data. A gesture whose form is not known and unlocked falls to the Scalding jet.

| Gesture | Form | Jet |
|---|---|---|
| Press | Scalding (baseline) | the plain jet |
| Press looking more than 40 degrees up | Soaring (L1) | the long, steep jet |
| Press while sneaking (wins over looking up) | Expulsive (L3) | the short hop and ground throw |
| Hold to the latch | Suspended (L2) | the hang and slam (below) |

**Press** (`MoveStrike.press`). Claims only when the player has footing (on the ground, in water, or on a ladder, the
R cast's rule), is not clinging and the Updraft is off its cooldown. Otherwise it returns false and the plain rush
answers. Hop, dash, hop is the intended rhythm.

The jet is a thrust the player rides, not a single shove. Tick 0 sets upward speed to at least 0.42 (a jump's) so the
body leaves the ground at once; then each tick of the jet adds 0.16 up while upward speed is below the cap, and walking
input steers it (added along the input each tick). Each tick it scalds the column under the soles (1.5 wide, 3 deep);
each body is scalded once a press, as a direct Flammeus hit x Crimson Mastery.

| Form | Jet ticks | Up cap | Steer a tick | Scald | Price | Cooldown | Temper a press |
|---|---|---|---|---|---|---|---|
| Scalding | 8 | 0.9 | 0.05 | 1 fire + Searing 60t | 30 mL | 40t | 2 |
| Soaring | 12 | 1.1 | 0.03 | same | 40 mL | 50t | 2.5 |
| Expulsive | 3 | 0.6 | 0.05 | at tick 0, 3 blocks round the feet: 2 fire + Searing 60t, each body pushed out 0.8 and 0.6 up | 45 mL | 60t | 3 |

The price is one pulse at the press. The cooldown starts when the jet ends, or, if the hold was taken, when the slam
lands or the plunge ends; the cooldown is the pulse's cadence for Temper (14 to 16 mL/s, band "up to 25"). No Slow
Falling: the R casts keep theirs. Fall distance is held at 0 while the body is above its take-off height, so landing
back at the same level hurts nothing and a drop below it counts from there.

**Prediction.** The owner's client keeps a mirror of the Updraft's cooldown (`updraftReadyAt`, stamped at its own
predicted press and re-stamped at its own slam or plunge end), as it keeps `rushReadyAt` for the rush. It predicts
(`MoveStrike.predict`, now returning whether it did) only when the mirror says ready, the player is on footing and not
clinging, the gesture's form is known and unlocked in the client's own copy, and the HUD's volume covers the price;
then it runs the jet's motion itself (`UpdraftClientMotion`, like `ClingClientMotion`) and the press is sent as
predicted. Otherwise it predicts nothing and the server's motion stands: an Updraft the server accepts unpredicted is
driven from the server (motion sent each jet tick, like the tendon reel), and a refused one is the plain rush, whose
motion is sent as for any unpredicted rush. A predicted press the server refuses (its cooldown or blood disagree) gets
`UpdraftDeclinedPacket` back (clientbound, the ticks of cooldown left): the client stops its jet and re-stamps its
mirror, and the server's rush motion then lands on a body no longer thrusting. A dry press burns its jet at the work
scale and its motion is sent.

**Hold: the hang and slam** (`MoveStrike.hold`, at the latch, 5 ticks after the press). Claims only when Suspended
Updraft is known and unlocked, the body is in the air, this press lit an Updraft jet, and the plain latch would take
nothing (no face to cling to with Venous Cling known, no sturdy face in the Tendon Line's reach with it known; the
builder exposes that check from `MoveService`). Then:

| Phase | |
|---|---|
| Jet | The press's jet runs out as above. Releasing before the hang begins only ends the hold |
| Hang | From the jet's end: vertical speed held at 0, horizontal speed x0.5 each tick, no steering. At hang ticks 0, 10 and 20 a pulse of 6 mL through Suspended Updraft, each banking 1 stoke (1 to 3). At most 30 ticks |
| Plunge | Release, or the 30th hang tick: velocity set to 1.4 straight down. Fall distance held at 0. At most 40 ticks; a plunge that finds no ground by then ends and the body falls normally, counted from there |
| Slam | On landing: bodies within 1.5 + 0.5 x stoke passing `canHarm` take (1 + stoke) x Crimson Mastery as a direct Flammeus hit and Searing 40 + 20 x stoke, knocked out 0.4 and up 0.2. Landing in water: no slam, the plunge stops |
| Ends | Also on a refused pulse (the body falls normally from there; no plunge), a cling, the focus leaving the hand, or another flight grant |

The longest airborne run with no falling (the Soaring jet, its coast to the apex, and a full hang) stays under 60
ticks, well under the server's 80-tick floating kick; a rules test pins it. The hang is motion through
`MoveStrike.tick`, never a flight grant, and is driven from the server like the tendon reel.

**Price and Temper.** The hang's pulses are 36 mL/s (band "up to 45", 0.75 Temper a pulse); the slam costs nothing
more.

**State.** Every jet and every slam lays Searing on what is below, as a direct hit, so a launch out of a crowd primes
it and a slam back into it deepens it, ready for a seed.

**Fails gracefully.** No footing, clinging, or cooldown running: plain rush. Blood short for the press: false, and the
plain rush tries (and is refused the same way). A dry press burns a weaker jet. A refused hang pulse ends the hold with
no plunge. Nothing is placed or broken, so protected ground is never touched. The hold never takes a cling or a tendon
from the player.

**Its own.** The plain rush is a horizontal burst; the rime slide keeps momentum on a laid path; Ferric's Repulsion is
one shove off an aimed face; the signal step needs a marked target; Radiant Wake glides on a slowed fall; the gravewalk
goes under; the Tenebris step blinks through dark. The Updraft is a steerable jet that only lights on footing and burns
the column it leaves, and its hold is a dead stop in the air and a drop like a stone: up, hang, slam.

## 3. Heavy families

| Family | Entry | Quick release | Full charge | The hold | Accent |
|---|---|---|---|---|---|
| Searing Lash | `searing_lash` (as built; its tap is the sear) | an uncharged crack | 40 ticks: the 1.75x crack, burst radius doubled, 80t fire | swinging the charged whip, aimed | the flick throws it, as built |
| Crimson Flame | `crimson_flame_conjuration` (as built) | one flame laid | (none: the hold is the move) | painting flames, 17.5 mL a pulse, up to 24 standing, each 100 ticks | the flare: every standing flame flares for 5 and 120t Searing, then is doused |
| Vitric Combustion | `vitric_combustion` (**re-shaped**: the vitric seed) | a pop that chips the burn down | 40 ticks: the full blast that spends the burn | the seed rides the aim and swells | anneal: the seed is left where it is, on a fuse |
| Living Torch | `conjure_torch` (weapon form) | (the weapon's own clicks: swing and held breath) | | | |

Flammeus has one mastery family, `scalding_updraft`, and it is the `MOVE` (section 2). Its forms map onto the
movement key's gestures, not a heavy's: the plain press is the baseline, looking up is Soaring, sneaking is Expulsive,
and the hold is Suspended, whose R cast is also the one that hangs. All four are in reach in one fight with no trip to
the Reliquary; the fan's variant choice is not used for this family.

Painted fire and the Searing whip keep every rule, price and look they have (UN-24, UN-29 stand). The sear's trait is
read by the tap alone; the charged whip's sweeps and crack are untouched by it.

### The vitric seed (kit `HEAVY` of `vitric_combustion`)

Vitric Combustion's R cast is a charged blast at a point 22 blocks out. The seed is that act held: the blood forms a
bead of glass at the aim, it swells while the hold lasts, and the release blows it.

**Inputs.** Hold use in the weapon grip with Vitric Combustion the active family. Release detonates. The attack
button during the hold anneals. Walking pace 0.6.

| Tick | What happens |
|---|---|
| 0 | The aim point: a clip from the eye to 22 blocks (x Sanguine Reach), the cell before the struck face or the ray's end, held at least 2 blocks from the eye |
| 4 | The seed forms there. First pulse paid |
| every tick | The seed moves toward the new aim point, at most 1.5 blocks a tick, so a sweep of the aim drags it |
| 4, 14, 24, 34 | A pulse, 25 mL; charge rises by the pulse's work scale x 10 ticks, to 40 |
| release | Detonation at strength s = max(0.2, charge / 40) |
| accent | **Anneal** (20-tick gap): the seed stops following, its charge is frozen, and the hold ends without detonating. It waits 100 ticks, or until a body that passes `canHarm` comes within 1.5 of it, then detonates at its frozen strength. One annealed seed a player; annealing a second blows the first |

**Detonation.** Radius 1.5 + 2.5 x s. Each body inside that passes `canHarm` and has line of sight to the seed's
centre takes 12 x s x Crimson Mastery (an explosion-typed school hit that breaks no terrain) and knockback 1.0 x s. On
a body with Searing it adds `SchoolStateRules.combustionDamage` x (0.5 + 0.5 x s). At s 0.75 or more (three pulses)
the Searing is then cleared (spent); below that the burn is cut short by 20 ticks (one depth step) and left burning.
20-tick seed gap after a detonation (the kit's own, not the R cast's cooldown). The same rule reads `hit.charge()` for
every `vitric_combustion` hit, so a part-charged R cast follows it too and a full one spends as today.

**Numbers checked.** A full seed on one primed body: 12 + 4 = 16 for 100 mL, about two taps' worth in one release,
over a radius of 4; on three bodies, 48. A one-pulse pop: 3 + 2.5 = 5.5 for 25 mL and the burn is 20 ticks shorter, so
pop, pop, pop runs the burn down and the full seed cashes what is left. The R cast stays 8 at radius 4 for 350 mL on a
pin: the kit's seed is the school's working spender, the R cast its big set piece (a re-tune of the R cast is not this
design's call).

**Price and Temper.** 25 mL a 10-tick pulse (50 mL/s, dearer band: 1 Flammeus Temper a pulse). A full charge is 100
mL; the detonation costs nothing more.

**State.** The school's spender. Pops chip the burn a step at a time; the full charge cashes it all. Tap, tap, pop,
then a full seed reads as one sentence.

**Fails gracefully.** A refused pulse (blood short) ends the hold: the seed gutters out with a smoke cue and does not
detonate. A dry pulse (no Temper) charges at its work scale, so the seed swells slower; Temper never refuses. No body
in range: the seed still blows, and nothing is charged for it. It never edits a block. The caster is never hit
(`canHarm`). An annealed seed is a session object: it is cleared, undetonated, on logout, death, dimension change or
the session clear.

**Its own.** The Hematic Mortar lobs a shell along an arc; the javelin is drawn and thrown; the searchlight is a beam;
the dome is carried on the caster; painted fire lays many small fires on the ground. The seed does not travel: it is
a charge held at the aim that the player steers and swells, blows by letting go, or leaves behind on a fuse, and it
is the one heavy in the mod that spends a state.

## 4. New manipulations

None. Every slot has an existing memory whose own mechanic fits: Cauterizing Rebuke already burns out and flares, the
Updraft family already launches, Vitric Combustion already charges a blast at the aim. Each keeps its registry entry,
Loom recipe (`memory_cauterizing_rebuke.json`, `memory_scalding_updraft.json` and its three forms,
`memory_vitric_combustion.json`), memory item, tree node and Liber line.

The rank ladder (Humilis 5, Mediocritas 5, Summa 1, Magister 1, Perfectus 1) has a thin top, but no slot needs a
new memory to meet its Degree target, so none is added here.

New registrations on existing entries (`ManipulationInit`):

| Entry | Added | Effect on role |
|---|---|---|
| `cauterizing_rebuke` | `.setKit(() -> MovesetKit.of().guard("cauterizing_rebuke", Sculptings::cauteryGuard).build())`; `registerSchool(FLAMMEUS, GUARD, cauterizing_rebuke)` | `PIN_ONLY` to `SCHOOL` |
| `scalding_updraft` | `.setKit(() -> MovesetKit.of().move(UpdraftMove::new).build())`; `registerSchool(FLAMMEUS, MOVE, scalding_updraft)` | `PIN_ONLY` to `SCHOOL` |
| `vitric_combustion` | `.setKit(() -> MovesetKit.of().heavy("vitric_combustion", Sculptings::vitricSeed).build())` | `PIN_ONLY` to `RING` |
| `searing_lash` | (the framework's `registerSchool(FLAMMEUS, LIGHT, searing_lash)` stands); `Sculptings.searingLashStrand`'s style adds `.searsLength(0.5F)` | stays `RING` |

The two `SCHOOL` rows rest on the framework's role order: `AuxiliaryPins.role` checks `schoolMove` before `hasKit`
(already in the tree), and `schoolMove` holds for a kit that does not fill `HEAVY`. A GameTest pins it.

Lang keys: `hemomancy.manipulation.searing_lash.moveset.light` (reworded: "Searing Lash's tap burns the strand's
whole length: everything on the line is struck and set Searing, the tip hardest"),
`hemomancy.manipulation.cauterizing_rebuke.moveset.guard`, `hemomancy.manipulation.scalding_updraft
.moveset.move`, `hemomancy.manipulation.vitric_combustion.moveset.heavy`, `message.hemomancy.vitric_combustion
.seed_guttered`. Liber line on `manipulations/pages/fervent.json` (no mL): "Searing Lash's tap burns all along the
strand, so line them up. Raised, Cauterizing Rebuke keeps the heat
of what it stops and throws it back when you lower it. The Scalding Updraft lifts you off your footing on a jet; look
up to soar, crouch to throw them off you, and hold to hang and fall on them. Vitric Combustion, held, swells a seed of
glass where you look."

Sound: `cauterizing_rebuke` joins `ManipulationCastSounds.CAST_EVENTS` (it has no event today) with a
`sounds.json` alias at a safe level; the vent plays it. The jet and the slam play `scalding_updraft`'s event, the
detonation `vitric_combustion`'s. A real file later follows `docs/SOUND.md` (no bell or brass timbre).

## 5. Re-ranks, merges, retirements

- **Re-ranks: none.** Every school move meets its target as it stands (`LIGHT` D1, `GUARD` D1, `MOVE` D0, the hang D1).
- **Re-shape: Vitric Combustion** gains a kit `HEAVY`. Reason: it is the school's only spender, and as a pin-only
  burst the payoff of the whole loop sat behind a key with a 60-tick cooldown. Its R cast is kept.
- **Re-shape: Searing Lash's tap** becomes the sear: one `LashStyle` trait (`searsLength`), read by the tap only, so the
  school light is a line, not a recoloured point strike. Its numbers, the whip and the R cast are unchanged (UN-24).
- **Re-shape: Cauterizing Rebuke** and **the Updraft family** gain kit moves and the `SCHOOL` role. Their R casts are
  kept as pins.
- **Furnace Veins stays a continuous pin (builder's call).** The framework makes a standalone held memory a family of
  one, but its field is centred on the caster and carried, as Blood Eclipse's dome is; a heavy kit would recolour the
  dome. It stays on its key.
- **Merges, retirements: none.** Pyretic Forge's R cast stays marked for removal under its own review row.

## 6. Looks

### The sear (`StrandCue.Accent.SEAR`, in `StrandRenderer`'s Flammeus dress)

The lash's looks live in `StrandRenderer` (the strand ruling), so the sear is a new accent on the existing Flammeus
dress (flame ribbon over molten ribbons, as built), not a geometry class. `SEAR` is the thirteenth `Accent`; the
accent's four ordinal bits (low three and bit 13) already hold it, so the cue's layout does not change. The server
sends it hand to line end with the line's length, in place of the plain `TAP` accent.

| Layer | |
|---|---|
| Throw | The strand leaves the hand straight and taut to its full length in 2 ticks (no sag, no swing: it reads as a rod, not the whip's curl) |
| Seam | A pale-core (`0xFFD2C4`) seam runs from the hand to the tip along the strand over 3 ticks, a fuse burning down it; behind it the flame ribbon flares to full width and the molten ribbons brighten |
| Tip | At the end, the Flammeus crack tongues as built, smaller (the tap's crack, not the whip's) |
| Bodies | Each body struck draws its own school impact as built (`CAST_IMPACT`); no new form |
| Fray | 6 ticks: the strand sags and drops, flame shrinks along it from the hand outward, molten darkens to clot `0x7A1020` |

Timeline in `LashRules` (pure): throw 0 to 2, seam 2 to 5, fray 5 to 11. First person draws the near metre of the
strand thin and no tongues within it. No rings, no vanilla particles.

### The three new focal moves

Three new focal moves, each its own `final`, package-private, static-only class in `client/render/world/`, hooked
into `ManipulationVisualRenderer` before the shared tiers, drawn on the Flammeus materials of `ThermalRenderTypes`
(`FLAME`, `MOLTEN`, `GLASS`, `CORE`, on the school's `SchoolRenderTypes.Clock`) with the `LuxUmbraGeometry` primitives
and the static thermal primitives (`ThermalGeometry.tongue`, `flameRibbon`, `shard`). None reuses `ThermalGeometry`'s
form branches, `BloodGuardGeometry`, `SearingLashGeometry`, `PhoenixDebtGeometry`, `LivingTorchFlames`,
`LivingTorchBreathEffects` or the Lux design's `WakeGlideGeometry`. White base, the two accents (pale core `0xFFD2C4`,
clot `0x7A1020`), no rings, no funnels, no vanilla particles, no copper. Timing in a pure rules class beside the
manipulation.

### `CauteryGuardGeometry` (forms `CAUTERY_GUARD` attached, `CAUTERY_DRINK` and `CAUTERY_VENT` bursts)

Body-anchored (`bodyAnchored`, `CasterFrame` at the guarding hand). The cue's `count` carries heat 0 to 12.

| Layer | |
|---|---|
| Shell | A crust of dark clot over the forearm, one wrapped shell with seeded cracks; no flame sheath |
| Sinew | The cracks glow from clot to pale core as heat climbs, widening with it, on a heartbeat pulse |
| Knots | `CORE` cards at elbow and wrist showing through the crust; the wrist knot swells with heat |
| Business end | The palm cupped outward holding a molten clot that grows with heat; flakes of crust lift off it |
| Drink | On a block, a hiss: the struck point's spatter is drawn into the palm along a short `MOLTEN` ribbon (6 ticks) |
| Vent | The clot leaves the palm as one `MOLTEN` slug with a short tail, flying straight; at its stop it splashes into a flat fan of `MOLTEN` spatter on the ground's plane, with 4 to 8 `FLAME` tongues **standing up** out of the splash at seeded points, uneven, with gaps (not a cone, not leaning from the hand) |

Timeline (`CauteryVisualRules`): raise 0 to 3, held loop, drink 0 to 6 per block; vent throw 0 to 3 (slug flight),
splash 3 to 6, tongues stand 6 to 14, fray 14 to 24 (tongues shrink, alpha falls, spatter darkens to clot). First
person drops the elbow knot and the near 40% of the crust, and draws no flakes near the hand.

### `VitricSeedGeometry` (forms `VITRIC_SEED` attached at a point, `VITRIC_SEED_BURST`)

The cue is re-sent each pulse with the seed's point; `count` packs charge (0 to 4 pulses) and the annealed bit.

| Layer | |
|---|---|
| Shell | A `GLASS` bead from camera-facing cards, radius 0.15 to 0.6 with charge |
| Sinew | `MOLTEN` threads coiling inside the bead, faster with charge |
| Knots | A `CORE` focus at the centre, its pulse quickening toward full charge |
| Business end | Glass spines growing out of the bead on a Fibonacci spread (`shard`), longer with charge |
| Motion | While held, a sagging `MOLTEN` tether from the Staff head (`HeldWeaponPose.top`) to the bead; cut on anneal. Annealed, the bead dims and its core ticks every 10 ticks |
| Burst | Spines fly out along their axes, a pale flash, then one `FLAME` tongue rising off each body the blast cashed (a short flicker off a body only chipped) |

Timeline (`VitricSeedRules`): form 0 to 4, swell 4 to 44, burst 0 to 3 flash, 3 to 12 spines out, 12 to 22 fray. A
pop draws the burst with fewer, shorter spines.

### `UpdraftLaunchGeometry` (forms `UPDRAFT_LAUNCH` burst, `UPDRAFT_HANG` attached, `UPDRAFT_SLAM` burst)

| Layer | |
|---|---|
| Scorch | An irregular splat of `MOLTEN` clots on the take-off ground, seeded, no ring |
| Jet | One standing `FLAME` jet from the soles, a single column pressing down, as long as the jet burns; `CORE` cards at the soles |
| Trail | A `FLAME` ribbon from the soles along the last poses (longer for Soaring) |
| Throw | Expulsive only: 7 low tongues lying out along the ground in seeded directions, with gaps |
| Hang | The jet shortened to a stiff, pressing column under the soles that thickens with each stoke and shudders on each pulse; no drips, no falling streams |
| Plunge | The jet flips above the body: a `FLAME` comet tail streaming up behind the falling player |
| Slam | A seeded crater splash of `MOLTEN` clots thrown out flat, with `FLAME` tongues standing up at its edge in a broken spread (gaps, uneven heights; no ring), sized by stoke |

Timeline (`UpdraftMoveRules`): scorch 0 to 4, jet for its ticks, trail to the jet's end + 6, fray over 6; the hang
loops while held; plunge while falling; slam 0 to 3 splash, 3 to 10 tongues, 10 to 18 fray. Not `ThermalGeometry`'s
`UPDRAFT` column, which stays the R casts'.

## 7. Build list

**Create** (under `src/main/java/com/vincenthuto/hemomancy/`):

| File | What |
|---|---|
| `common/manipulation/flammeus/CauteryGuardSculpting.java` | The `GUARD` kit move: claims `AIR`, upkeep paid at `begin` then every 20, `end(released)` throws the vent, `movement` 0.45 |
| `common/manipulation/flammeus/CauteryGuard.java` | Session heat per player (one raise), the last lower; the defender-stage entry `block(LivingDamageEvent.Pre)` (share, aimed fire drink, scald queueing, pulses through the owner); the scald queue run from its server tick; the vent slug and splash |
| `common/manipulation/flammeus/CauteryRules.java` | Pure: arc, share, heat per point, hot raise and its 10-tick lockout, the fire drink's allowed and excluded types, drink price, cap, scald gate and cost, vent damage, Searing ticks, knockback, slug speed and splash fan, prices |
| `common/manipulation/flammeus/CauteryVisualRules.java` | Pure: the guard and vent timelines, heat packing |
| `common/manipulation/flammeus/UpdraftMove.java` | The `MoveStrike`: gesture read, jet ticks, scald, hang, plunge, slam, release, predict; cooldown and take-off height in a session map |
| `common/manipulation/flammeus/UpdraftMoveRules.java` | Pure: gesture to form, jet thrust per tick, caps, steer, scald sizes, hang clamp and stoke, plunge, slam sizes, prices, cooldowns, the longest float, look timeline |
| `common/manipulation/flammeus/VitricSeedSculpting.java` | The `HEAVY` kit move: aim point, follow, charge pulses, release, accent (anneal) |
| `common/manipulation/flammeus/VitricSeeds.java` | Annealed seeds as a session store, ticked each server tick, proximity and fuse |
| `common/manipulation/flammeus/VitricSeedRules.java` | Pure: strength, radius, damage, `combustionShare(charge)`, `spends(charge)`, the chip of 20 ticks, follow speed, timeline |
| `common/network/capa/harbinger/manips/UpdraftDeclinedPacket.java` | Clientbound: a predicted Updraft was refused; cooldown ticks left |
| `client/player/UpdraftClientMotion.java` | The owner's predicted jet and the `updraftReadyAt` mirror; stops on the declined packet |
| `client/network/` (the existing `Clientbound*Handlers` for moveset motion) | The declined packet's handler body |
| `client/render/world/CauteryGuardGeometry.java`, `VitricSeedGeometry.java`, `UpdraftLaunchGeometry.java` | Section 6 |

**Change:**

| File | Change |
|---|---|
| `common/init/ManipulationInit.java` | The three kits and two `registerSchool` lines (section 4) |
| `common/manipulation/verb/Sculptings.java` | Factories `cauteryGuard`, `vitricSeed`, each attached once; `searingLashStrand`'s style adds `.searsLength(0.5F)` |
| `common/manipulation/verb/strand/LashStyle.java` | Trait `searsLength` (float, the share each body on the line short of the tip takes; 0 = the tap stops at the first body, as `PLAIN`), its builder method, javadoc row. The Tenebris design adds `darkBy` and `opensChain` to the same record; the builders land them together |
| `common/manipulation/verb/strand/LashRules.java` | Pure: `searTip(centres, end)` (the body nearest the line's end), the sear's damage per body, the `SEAR` timeline |
| `common/manipulation/verb/strand/StrandService.java` | `tap`: when the style `searsLength` > 0, the line runs to the strand's full clipped length, every `swept` body passing `canHarm` is `cut` (tip whole, the rest at the share, each with the tap's state), and the `SEAR` accent is sent hand to line end; otherwise as built |
| `common/manipulation/verb/strand/StrandCue.java` | `Accent.SEAR` appended (thirteenth; no bit change) |
| `client/render/...StrandRenderer.java` (where it lives) | The `SEAR` accent in the Flammeus dress (section 6) |
| `common/manipulation/moveset/MoveStrike.java` | `press` takes the client's `predicted` flag; `predict` returns whether it predicted |
| `common/manipulation/moveset/MoveService.java` | Passes `predicted` to the school's press; a general query for "the plain latch would take something" that the hold asks (names no manipulation) |
| `client/event/MovesetMoveInput.java` | Sends the school's prediction result as the press's `predicted` flag |
| `common/damage/SchoolCombatEvents.java` | The `vitric_combustion` branch multiplies the bonus by `VitricSeedRules.combustionShare(hit.charge())`; sets consumed only when `VitricSeedRules.spends(hit.charge())`, otherwise shortens Searing by 20 ticks |
| `common/damage/SchoolStates.java` | `shorten(target, state, ticks)`: brings `expires` and the effect's duration in, clearing at 0 |
| `common/damage/DamageStages.java` | `CauteryGuard.block(event)` in `defenders`, beside `GuardService.block` |
| `common/event/TransientServerStateEvents.java` | Clears and logout removal for `CauteryGuard`, `UpdraftMove`'s session map and `VitricSeeds` |
| `common/network/PacketHandler.java`, `src/test/resources/network/payload-registry.txt` | `UpdraftDeclinedPacket` registered `playToClient`; `PROTOCOL_VERSION` bumped |
| `common/manipulation/ManipulationVisuals.java` | Forms `CAUTERY_GUARD`, `CAUTERY_DRINK`, `CAUTERY_VENT`, `VITRIC_SEED`, `VITRIC_SEED_BURST`, `UPDRAFT_LAUNCH`, `UPDRAFT_HANG`, `UPDRAFT_SLAM` |
| `client/render/world/ManipulationVisualRenderer.java` | The three hooks before the shared tiers; `CAUTERY_GUARD` and `UPDRAFT_HANG` in `bodyAnchored` |
| `common/manipulation/ManipulationCastSounds.java`, `src/main/resources/assets/hemomancy/sounds.json` | `cauterizing_rebuke` cast event |
| `src/main/resources/assets/hemomancy/lang/en_us.json` | Section 4 keys |
| `src/main/resources/data/hemomancy/books/libersanguinium/manipulations/pages/fervent.json` | The Liber line |
| `src/gameTest/resources/frozen/registry-ids.txt` | The new sound event line |
| `src/gameTest/java/com/vincenthuto/hemomancy/gametest/MovesetTuningClient.java` | A Flammeus bay: husks, a skeleton, a blaze, a wall, a pool of painted fire, a 6-block ledge |
| `docs/MANIPULATIONS_AND_CASTING.md`, `docs/HEMOMANCY_REFERENCE.md` (Flammeus, the moveset), `wiki/School-Combat.md` (Cautery's heat, the seed's chip and spend), `docs/OPEN_QUESTIONS.md` (builder's calls; Flammeus feel rows: the sear's length share and its flat price for a full line, the jet's steer, the hang's length), `docs/MANIPULATION_VISUALS.md` (none unless the standard changes) | Docs |

`LivingTorchItem` needs nothing: its `use`, use tick and release already ask `FormGuard` first, which raises the
school guard on sneak-use.

**JUnit** (`src/test/java/com/vincenthuto/hemomancy/common/manipulation/flammeus/`):

| Test | Asserts |
|---|---|
| `LashStyleSearTest` (in `.../verb/strand/`) | `PLAIN` and every other registered lash have `searsLength` 0; Searing's is 0.5; `searTip` picks the body nearest the end; tip damage 7, length damage 3.5; `tailDamage` and `crackRadius` unchanged by the trait; `Accent.SEAR` round-trips through the accent bits |
| `CauteryRulesTest` | 40% share in the arc, none outside; 1 heat a point, 2 in ticks 0 to 6, none doubled within 10 ticks of the last lower; cap 12; the drink takes only in-arc `is_fire` with a direct entity at 1.5 mL a point, and never `searing`, `on_fire`, `in_fire`, `hot_floor`, `campfire`, `lava`; scald only at 6+ heat for 1 heat; vent damage 1 + 0.5 x heat and Searing 40 + 10 x heat capped at 160; no vent below 2 |
| `UpdraftMoveRulesTest` | Gesture to form (sneak wins over look-up; an unknown form falls to Scalding); per form the thrust per tick, cap, steer, jet length, price and cooldown; the 0.42 first tick; hang holds vertical 0 and halves horizontal; stoke 1 to 3; slam radius and damage; the longest float (Soaring jet, coast, full hang) under 60 ticks; Temper by band |
| `VitricSeedRulesTest` | s floor 0.2; full at 40; radius 1.5 to 4; damage 12 x s; combustion share 0.5 + 0.5 s; `spends` false below 0.75 and true from it; the chip is 20 ticks; a full-charge R cast hit (charge 1.0) spends; follow capped at 1.5 a tick; aim held 2 blocks out |
| `FlammeusMovesetVisualSourceTest` | The three geometry classes are hooked before the shared tiers, the two attached forms are body-anchored, and none of them names `ThermalGeometry`'s form branches, `BloodGuardGeometry`, `SearingLashGeometry`, `PhoenixDebtGeometry`, `LivingTorchFlames`, `LivingTorchBreathEffects` or `WakeGlideGeometry` |

**GameTests** (`src/gameTest/java/com/vincenthuto/hemomancy/gametest/FlammeusMovesetGameTests.java`, over
`MovesetFixtures`, seeded, waiting on conditions):

| GameTest | Asserts |
|---|---|
| `searingTapIsTheLightWithVitricActive` | Vitric active, Searing Lash known and unequipped: the click taps a lone husk for 7 and 80t Searing |
| `searSearsEveryBodyOnTheLine` | Three husks in a file down the look: the far one takes 7, the two near 3.5, all three gain 80t Searing; a husk a block off the line takes nothing; 24 mL paid once |
| `searStopsAtAWall` | A husk on the line behind a wall is untouched; one in front of it is the tip |
| `searWithNoBodyIsPaid` | Nothing on the line: 24 mL paid, no damage dealt, the gap runs |
| `plainTapStillStopsAtTheFirstBody` | Animus's tap down the same file strikes only the near husk (the trait is Flammeus's alone) |
| `cauteryAndUpdraftAreNotOnTheWeaponRing` | Both known: role `SCHOOL`, absent from the ring, present in the moveset row |
| `cauteryWakesOnlyWhenRebukeKnown` | Unknown: sneak and hold is the plain block (half). Known: 40% taken off, 3 mL paid at the raise, then per point through Cauterizing Rebuke's ledger line |
| `cauteryBanksHeatAndDoublesOnTheHotRaise` | A hit at tick 3 banks twice what one at tick 20 banks; a raise within 10 ticks of a lower banks single |
| `cauteryDrinksAimedFireOnly` | A blaze's shot from the front: no health lost, heat rises, 1.5 mL a point; the same from behind is not drunk; lava still hurts |
| `cauteryBanksNothingFromOwnFire` | Standing in painted fire and set alight while guarding: health lost, heat stays 0 |
| `cauteryScaldsOnlyWhenHot` | Below 6 heat a husk's strike gains nothing; at 6+ it gains Searing the next tick and heat drops 1; a skeleton's arrow never scalds |
| `cauteryVentsForwardOnRelease` | The slug splashes on a husk ahead: it and one behind it in the fan take the vent and Searing 40 + 10 x heat; one behind the caster takes nothing; heat 0; 2 mL a heat point paid |
| `cauteryVentBurnsOutPoisonAtSixHeat` | Poison removed and 1 health paid at heat 6; kept at heat 5 |
| `cauteryDryDropsAndLosesHeat` | Upkeep refused: the guard drops, heat 0, no vent |
| `cauteryHeatDoesNotOutliveTheRaise` | Bank 4, lower, raise again: heat 0 |
| `torchFormTakesCauteryAndTheUpdraft` | Living Torch out: sneak and hold raises Cautery and does not breathe; the movement key lights the jet |
| `updraftJetsOffFootingAndScalds` | Upward speed rises over the jet's ticks to near the cap; a husk under the column gains Searing once; paid through Scalding Updraft |
| `updraftGesturesPickTheForm` | Look-up: Soaring's longer jet; sneak: Expulsive pushes a husk out 0.8; each falls to Scalding when its form is unknown |
| `updraftInTheAirIsThePlainRush` | Airborne press: horizontal rush through Blood Rush |
| `updraftCooldownLetsThePlainRushAnswer` | Second press within the cooldown rushes |
| `updraftMispredictCorrects` | Cooldown running, a press sent as predicted: the server rushes and sends the declined packet with the ticks left |
| `updraftHangAndSlam` | Hold: height stays within 0.2 through the hang; release plunges; a husk under the landing takes (1 + stoke) and Searing; no fall damage; 6 mL a pulse |
| `updraftCooldownStartsAtTheSlam` | A press right after the slam rushes; one after 40 ticks from the slam jets |
| `updraftNeverFloatsPastTheKick` | The longest press and hold: ticks with no downward motion stay under 60, and the player is still connected after it |
| `hangYieldsToClingAndTendon` | A wall touched at the latch roots the cling; a sturdy face aimed throws the line |
| `hangNeedsSuspendedUnlocked` | Suspended unknown: the latch in the air does nothing of the Updraft's |
| `vitricSeedFullChargeSpendsTheBurn` | 40 ticks: a Searing husk within 4 takes 12 + combustion, Searing gone |
| `vitricPopChipsTheBurn` | Released after one pulse: 0.625 of the bonus, Searing still on and 20 ticks shorter |
| `vitricSeedAnnealsAndTriggersOnApproach` | Accent, release: no blast; a husk walked within 1.5 sets it off |
| `vitricSeedGuttersWhenBloodShort` | A refused pulse: no detonation, no damage |
| `vitricSeedNeverBreaksBlocks` | Detonated against a wall: every block in place |

Each school move's Loom recipe is covered by the framework's `MovesetLoomCoverageTest`; no list entry is needed.

**Review shots** (`movesetTuningClient`, the Flammeus bay; a second client through `tools/review/review-onlooker.ps1`
for onlooker shots), each in first and third person unless noted:

1. Cautery raised at heat 0 and at heat 12; the drink frame on a blocked blaze shot; the vent's slug in flight and its
   splash at tick 8.
2. The Updraft's jet (Scalding, Soaring, Expulsive's throw, third person); the hang over a husk and the slam (onlooker).
3. The vitric seed at half and full charge with its tether; an annealed seed; the burst at tick 6.
4. The HUD panel with Vitric active (light the sear, heavy seed, guard Cautery, move the Updraft) and the
   Reliquary's Flammeus drawer: the moveset row lit and dim, the Updraft family's gestures on hover, the Vitric tooltip.
5. The sear down a file of three husks at tick 3 (the seam halfway) and tick 6, third person and onlooker; one in first
   person.

## Critique answered

Findings 1 to 9, 12 and 14 were right and the design is changed: the hover is now the hang and slam; the fire drink is
aimed, direct-entity only, priced, and never meets Searing or standing fire; the seed's state rule is in
`SchoolCombatEvents` for both the kit and the R cast; the seed hits for 12 x s and a pop chips the burn; the forms sit on
gestures; the press is a steerable jet; the client mirrors the cooldown and is told when it mispredicts; heat lives in
one raise with the first pulse at the raise and a hot-raise lockout; the vent is a slug that splashes, and the forearm a
cracked crust; the scald is heat-gated and dealt the tick after; the cooldown starts at the slam and the float is
pinned under 60 ticks. Finding 11 is taken in section 5, and 13 as an `OPEN_QUESTIONS.md` feel row.

Finding 10 was right on `SchoolCombatEvents`, `TransientServerStateEvents` and the tuning client, which are added. Two
parts were already answered in the tree: `AuxiliaryPins.role` checks `schoolMove` before `hasKit` (line 130), so the
two school owners are `SCHOOL` without waiting on a framework task; and `LivingTorchItem.use` asks `FormGuard.use`
first, which takes sneak-use as the guard, so the torch needs no change. The GameTest
`cauteryAndUpdraftAreNotOnTheWeaponRing` is added anyway, and `torchFormTakesCauteryAndTheUpdraft` now asserts the
torch does not breathe.

The cross-school read was right that the Searing tap was Animus's whip tap with other numbers and a state, and that
Flammeus should change. The `LIGHT` is now the sear: one `LashStyle` trait (`searsLength`) makes the tap burn the
strand's whole length, striking and lighting every body on the line, the tip hardest, where Animus's tap and Gloam's
three tails both strike one body. It stays lash data on the one strand, keeps the tap's numbers, and feeds the loop by
priming a whole row for the seed. The old feel-row fallback (a tap that deepens a burn) is dropped. Sections 1, 2, 3,
4, 5, 6 and 7 carry it, with a `SEAR` accent in the strand's Flammeus dress.
