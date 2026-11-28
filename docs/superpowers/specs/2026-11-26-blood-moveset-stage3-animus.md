# The blood moveset, stage 3: Animus

Status: **school design, 2026-11-26, revised twice the same day after critique (the second pass answers the
cross-school reading).** Built without a per-school approval gate, on the owner's standing instruction of the same day.
Nothing built. Every number is a first value, and each is recorded as a builder's call in `docs/OPEN_QUESTIONS.md`
when built.

Framework: [stage 3 families](2026-11-26-blood-moveset-stage3-families-design.md). Survey:
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/animus.md` (28 Animus-primary manipulations). Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/`, `docs/` or `tools/`.

## The school's loop

Animus is plain blood, the living body's own. Its state is **Sanguine Pressure** (`SchoolState.PRESSURE`, 120 ticks,
one level for each direct Animus hit, capped at 3, or 5 in the full Edacious set). Spending it is the school's payoff:
Blood Aneurysm (+2 a level x charge), Crimson Tithe's release (+2 a level) and the Living Blade's fully cooled hit
(+2 a level at 3 or more). Absorption draws 1.25x from a Pressured body and pulls it in.

So Animus plays as **build, hold, spend**: many cheap hits lay Pressure, the body is held or hauled where the hand can
reach it, and one blow spends it all. Each slot feeds that loop:

| Slot | Builds | Holds | Spends or reads |
|---|---|---|---|
| `LIGHT` | the whip tap lays a level per hit | | |
| `HEAVY` | Blood Shot, the charged crack, Living Land, the condensed cloud's rain (a level a hit), the tide's contact, the heave's arrival | Blood Binding, the crack's root, the heave's stagger at the caster's feet | the tide carries a Pressured body further |
| `GUARD` | a landed parry lays a level (new); the slab's fall lays one on each body under it | the parry's 30-tick paralysis | |
| `MOVE` | | the rush and the tendon close the gap so the tap can land | |
| pins | | | Blood Aneurysm, from behind any family; Crimson Tithe's release (D8) |

No other school stacks and spends one state on one body this way. Ferric's needles are objects in the body, Mortem's
afflictions are many states and its draw reads them all, Ductilis needs a mark to travel to. Animus is the plain hand
that hits again and again, drags the pack to its feet and spends it.

## 1. Homes

28 surveyed plus 2 new = 30. "Gesture" is the heavy's quick release, full charge, the hold, or the accent.

| # | Manipulation | Rank / Degree | Home |
|---|---|---|---|
| 1 | `blood_shot` | Humilis / 0 | Blood Shot family baseline: quick release |
| 2 | `guided_blood_shot` | Humilis / 0 | Blood Shot family: quick release once unlocked (mastery 1) |
| 3 | `hematic_mortar` | Mediocritas / 1 | Blood Shot family: full charge (mastery 3) |
| 4 | `sanguine_halo` | Mediocritas / 1 | Blood Shot family: accent (mastery 4) |
| 5 | `blood_binding` | Humilis / 0 | Blood Binding family baseline: the hold, and the variant when none is chosen; the heave (new accent) |
| 6 | `lingering_blood_binding` | Humilis / 0 | Blood Binding family: chosen variant (mastery 1) |
| 7 | `chain_blood_binding` | Humilis / 0 | Blood Binding family: chosen variant (mastery 2) |
| 8 | `blood_lattice` | Mediocritas / 1 | Blood Binding family: chosen variant (mastery 4) |
| 9 | `blood_lash` | Humilis / 0 | Base `LIGHT` (the tap) and plain `HEAVY` (the charged whip) |
| 10 | `hematic_riposte` | Mediocritas / 1 | Base `GUARD`: the parry inside the plain guard; pinnable R |
| 11 | `blood_rush` | Humilis / 0 | Base `MOVE` press: the rush; pinnable full R cast |
| 12 | `venous_cling` | Humilis / 0 | Base `MOVE` hold at a wall: the cling |
| 13 | `tendon_line` | Humilis / 0 | Base `MOVE` hold aimed far: the tendon; its lead and haul are tools (stage 2) |
| 14 | `living_land` | Mediocritas / 1 | Living Land, a family of one: the hold |
| 15 | `vital_effusion` | Humilis / 0 | Tool (Projection, unasked); R cast pin-only |
| 16 | `blood_cloud` | Summa / 3 | Blood Cloud family baseline: quick release lobs it; the hold condenses a fed cloud where it formed (new kit) |
| 17 | `expansive_blood_cloud` | Summa / 3 | Blood Cloud family: the condensed cloud swells to radius 4 at full charge (mastery 1) |
| 18 | `pursuing_blood_cloud` | Summa / 3 | Blood Cloud family: quick release on a creature (mastery 2) |
| 19 | `sanguine_tempest` | Magister / 5 | Blood Cloud family: accent, breaks the condensed cloud into a storm (mastery 4) |
| 20 | `blood_aneurysm` | Summa / 3 | Pin: the school's spender, fired from behind any family |
| 21 | `crimson_coronation` | Perfectus / 6 | Pin: an armed reactive buff |
| 22 | `crimson_tithe` | Perfectus / 8 (Saint) | Pin: its R hold drinks and its release spends, unchanged. A Saint gift stays an auxiliary (section 3) |
| 23 | `summon_avatar` | Mediocritas / 1 | Pin: the Avatar toggle; manifests the chosen stage, dismisses any manifest one |
| 24 | `summon_avatar_arms` | Mediocritas / 1 | Avatar stage (mastery 1) |
| 25 | `summon_avatar_armor` | Summa / 3 | Avatar stage (mastery 2) |
| 26 | `summon_avatar_legs` | Summa / 3 | Avatar stage (mastery 3) |
| 27 | `summon_avatar_complete` | Magister / 5 | Avatar stage (mastery 4) |
| 28 | `conjure_blade` | Mediocritas / 1 | Weapon form on the ring; its `MOVE` and `GUARD` are Animus's (the plain movement; the slab, section 2) |
| 29 | `hematic_tide` (new) | Magister / 5 | Hematic Tide, a family of one: hold gathers, release rolls |
| 30 | `hematic_slab` (new) | Summa / 3 | Animus school `GUARD`, read from the aim: at a floor the slab rises; elsewhere the plain block and parry answer |

Re-counted against the survey: its 28 ids (the 22 numbered sections, the four Avatar stages in its table, and
`conjure_blade`) are rows 1 to 28, each once; rows 29 and 30 are the two new memories. Every slot-tied memory has a
Loom recipe except `conjure_blade` (the graft, on the framework's documented list).

## 2. School moves

Animus's school moves are the base kit, which answers whenever nothing else does, with **one exception to the
framework**: `hematic_slab` is registered as Animus's school `GUARD`
(`Moveset.registerSchool(ANIMUS, GUARD, hematic_slab)`). The framework's line "Animus gains families, not school
moves" is amended to "Animus gains families and one school guard". The reason: as a guard family, the slab would cost a
ring step between offence and defence, the opposite of the owner's instinctive swaps. As a school guard it rides behind
every Animus family (and the Living Blade), and the aim picks between slab and parry, the way the movement key picks
rush, cling or tendon. The Reliquary's Animus moveset row shows the base owners and the slab.

| Slot | Owner | Rank / Degree | Inputs | Numbers (as built, and the slab) | Price, Temper band |
|---|---|---|---|---|---|
| `LIGHT` | `blood_lash` | Humilis / 0 | left click, Staff in weapon grip | tap 4.5 every 12 t; lays a Pressure level | 8 mL a tap; a tap burns no Temper |
| `GUARD` | `hematic_slab` (school, Animus family active), else none (block) and `hematic_riposte` (parry) | 3; 0 / 1 | sneak and hold use; aimed at a sturdy top face within 6 blocks the slab rises; at a creature or the air the slab claims nothing and the plain block and parry answer (BM-2) | slab: section 4; block halves frontal hits in a 100-degree arc, half pace; parry window ticks 0 to 8, attacker knocked 0.55 and paralysed 30 t | slab: section 4; block 4 mL a point and 2 mL/s, no Temper; parry 60 mL when it lands, R band (Mediocritas, 3.5) |
| `MOVE` | `blood_rush`, `venous_cling`, `tendon_line` | Humilis / 0 | Left Control: press rushes, a 5-tick hold clings or throws the tendon | rush impulse 0.9, 20 t cooldown; cling 6 mL a root then `ClingRules` upkeep; tendon 10 mL then 0.6 mL/t, pull 0.34 | rush 25 mL through Blood Rush; cling and tendon by their owners' bands |

Every target holds: `LIGHT` at Degree 0 (target 1), `GUARD` 0, 1 and 3 (target 3), `MOVE` 0 (target 3).

**One change, to make the guard feed the loop:** a landed parry lays one Pressure level on the parried attacker
(`SchoolStates.apply(caster, attacker, PRESSURE, 120)`), unless it is bloodless, **and only when the active family's
Temper is Animus or nothing is active** (`Moveset.activeTemper` empty or `ANIMUS`). The parry already paralyses for
30 ticks; now the paralysed body is also primed, so parry, tap, tap, Aneurysm is the school's counter. A projectile
swat lays nothing. When the plain block stands in for another Temper's guard (a Rampart aimed at a creature, BM-2), its
parry lays nothing, so no other school can set off the Animus/Mortem reaction burst through a borrowed parry. Recorded
as a builder's call.

How each fails: a tap or rush short of blood is softer or shorter (Temper never refuses); a guard that cannot pay
drops; a parry with Riposte unknown or on cooldown leaves the plain block; the slab unknown, or aimed off the floor,
leaves the plain block.

## 3. Heavy families

The ring holds one entry per family. With an Animus family active, `LIGHT` and `MOVE` are the base kit and `GUARD` is
the aim-read slab (section 2), unless the family has its own. Five heavy families (Blood Shot, Binding, Cloud, Living
Land, Tide), the most of any school.

| Family (entry) | Quick release | Full charge | The hold | Accent |
|---|---|---|---|---|
| Plain blood (nothing active) | the tap is `LIGHT`; a hold under 20 t is the uncharged whip | the 1.4x crack at 20 t, roots 40 t | the whip follows the hand | releases the orb's charge |
| Blood Shot | the shot; Guided once unlocked | Hematic Mortar | charges, free, walk 0.7 | Sanguine Halo |
| Blood Binding | | | the **chosen variant**'s bind | **the heave** (new) |
| Blood Cloud | Blood Cloud lob; Pursuing on a creature | the condensed cloud swells to Expansive | **condenses a cloud in place while fed** (new); release rains it out | Sanguine Tempest where the cloud is |
| Living Land | | | the waking patch, as built | |
| Hematic Tide (new) | under 10 t: nothing | the full crest at 40 t | gathers the crest, walk 0.5 | |

### Blood Shot (as built)

Unchanged from stage 1. It is the school's ranged builder: every form lays Pressure.

### Blood Binding: one entry, a chosen variant

The four forms are one gesture (hold to bind) at four scopes: one body, one body for longer, a chain of three, a pack
of eight. Spread over timing gestures, the player would choose scope by how long they held, and a bind that waits on
a charge stops being a bind. So the scope is chosen at the Reliquary (`ChooseFamilyVariantPacket`) and the hold runs
it. The chosen form's own kit move answers the heavy and pays through its own entry; with no choice, or a form no
longer unlocked, the baseline answers (`Moveset.variant`).

**The heave (new accent).** The bind holds bodies where they stand and lays no state, so it cannot feed the spender. The
heave is the tide's mass in the hand: it tears every bound body loose and reels it in to the caster's feet, where it
lands Pressured and staggered, so the tap and Aneurysm land next. Chain and lattice make it a pack-gatherer: bind
three or eight bodies at range, heave, and the pack is in a heap at arm's reach.

- State: a UUID-keyed session map `animus/BloodBindingHeaves` (cleared and logged out through
  `TransientServerStateEvents`) keeps, per caster, the tick the current hold first bound a body (`begin`), the
  `heaved` flag, the heave's cooldown end and the bodies in flight (entity id, landing point, start tick).
  `BloodBindingSculpting.takesAccent()` is true; the dispatcher sends the accent to the open session's Sculpting (today
  it sends it to a channel-holding one; the change table widens it to any open session whose Sculpting takes accents).
- Input: left click during a binding hold that has held a body for at least 10 ticks.
- Tick 0 (`accent`): every body the hold binds loses its binding (the effect is removed, no constricted tail) and is
  given a landing point in a fan before the caster's feet (`BloodBindingHeaveRules.landing(i)`: the first 1.5 blocks
  out along the flat look, the next at plus and minus 30 and 60 degrees, then a second row at 2.5 blocks; nine points,
  enough for a lattice's eight).
- Ticks 1 to 12 (the reel): each body in flight has its motion set toward its landing point at 0.8 blocks a tick, its
  fall distance cleared, its navigation stopped, driven from the server as the tide's carry is (motion sent each tick,
  `hurtMarked`). `BloodBindingHeaves.tick(ServerPlayer)` runs the reel from the moveset's per-player server tick (the
  same hook `MoveStrike.tick` uses), so the reel keeps going after the hold is let go. A body arrives when it is within
  0.6 of its point, when it moved less than 0.1 in a tick (a wall or another body stopped it), or at tick 12, wherever
  it stands.
- Arrival: 1 x Crimson Mastery as a direct Animus hit (one Pressure level), then a 10-tick stagger (motion zeroed,
  navigation stopped). That is all the damage the heave does: it moves and primes, it does not crush.
- Mass limits, shared with the tide (`animus/AnimusMassRules.movable`, below): a boss
  (`HemoEntityPredicates.isBoss`), a player, a body taller than 2.5 blocks or over 100 max health is not reeled. Its
  binding still ends, it takes the arrival hit at once where it stands, and it is tugged with one impulse of 0.7 toward
  the caster (a boss 0.35, no stagger). A tugged player is moved by a motion packet, as knockback is, so no reeled
  client fights its own prediction.
- After a heave: `heaved` is set. `admits` refuses every pulse while it is set (the claim is held, nothing is paid, no
  body is rebound), so the heaved bodies stay free to be hit. `heaved` clears only in `end(player, true)`, when the
  heavy is let go; a target change does not clear it. Heaves never chain inside one hold.
- Price: three of the form's pulses at once (binding 30, lingering 36, chain 48, lattice 66 mL), paid through the
  form's entry; it burns the form's band (all are 10 to 25 mL/s: 1 Temper a second, charged as 1.5 seconds' worth).
- Cooldown: 40 ticks on the heave alone, in the session map; the bind itself is unaffected.
- Fails: short blood, the heave does nothing and the bind holds; a boss's binding that slipped is not heaved. A body
  that dies, leaves the level or goes more than 24 blocks away in flight is dropped from the list. The caster's death or
  logout lets every body in flight go where it is.
- Not a recolour: Congeatio's squeeze crushes the one body its ice hand holds, where it stands, for rising damage; the
  heave moves every bound body at once and barely hurts. Ferric's pillar pulls needled bodies to a pillar at the aimed
  floor and pins them there; the heave brings bodies to the caster's own feet and lets them go. The Tendon Line moves
  the caster (its haul is an unasked tool on a led creature); Mortem's wrench executes or tears through its one tether;
  the Ductilis Stare lifts and slams; the tide carries bodies away from the caster. In-school, Absorption's pull is a
  slow draw on one aimed Pressured body while it drinks; the heave is one fast reel of the whole bound set.

### Blood Cloud: the condense (new hold)

Today the cloud is an R lob only. The family gets a hold of its own. **The hold never moves the cloud**: it stands
where it formed and the hold feeds it, so it grows wider and rains harder, and the release dumps it. Steering a fed
object with the aim is Flammeus's vitric seed; the condensed cloud is a fixed weather the caster thickens over one
patch of ground, the place the bound or heaved bodies stand.

- **Quick release** (let go before 8 ticks): Blood Cloud's R lob (300 mL, its cooldown), a cloud that stands 100
  ticks hands-free. With Pursuing unlocked and the crosshair on a harmable creature within 12 blocks
  (`ManipulationCombatHelper` aimed-target check, both sides), the lob is Pursuing Blood Cloud's R instead (425 mL).
- **The hold** (8 ticks or more): if the look's ray passes within the radius of the caster's own standing lobbed cloud
  within 16 blocks, the hold takes that cloud over (no forming price; its lob timer stops, and from now on it lives only
  while fed). Otherwise the first paid pulse forms a condensed cloud 3 blocks above the aim's block (block clip 16; with
  no block, 8 blocks along the look). It does not move after that, whatever the aim does.
  - **Growth.** It forms at the lob's 1.25-block radius and gains 0.25 a paid pulse, to 2.5.
  - **Rain.** Each body under it that passes `canHarm` takes 1.5 x Crimson Mastery as a direct Animus hit (one
    Pressure level) at an interval set by how long it has been fed: every 30 ticks at forming, every 20 from 20 ticks
    fed, every 15 from 40. So a body kept under a full cloud builds to 3 in under three seconds; the bind (another
    family) or a heave earlier has put it there, and the tap or a pinned Aneurysm spends it.
  - Price: 100 mL to form, then 15 mL a 10-tick pulse (30 mL/s, band 1.5 Temper a second), through `blood_cloud`. Walk
    0.75. One condensed cloud per caster (session map `animus/BloodCloudCondensers`). At 100 ticks from forming
    (Expansive 120) it rains out as on release.
- **Full charge** (40 ticks fed, Expansive unlocked): the cloud swells to radius 4 over 10 ticks and its pulses are paid
  through Expansive Blood Cloud (20 mL a pulse, 40 mL/s, band 1.5).
- **Release**: the cloudburst. The cloud rains out over 20 ticks at half its interval (every 15 becomes every 7, every
  30 every 15), falling and thinning, then is gone. A taken-over lob is spent by it too: its standing time is traded
  for the burst.
- **Accent** (Tempest unlocked and off cooldown): the condensed cloud breaks into a Sanguine Tempest where it is
  (Tempest's R at that point, 600 mL, its 120-tick cooldown). The hold ends.
- Fails: short blood, the hold ends and the cloud rains out; dry Temper costs more blood and grows the cloud at its
  work scale, so it widens and quickens slower (Temper never refuses).
- Not a recolour: the vitric seed rides the aim and is blown in one blast; the condensed cloud never moves, does no
  single blast, and its payoff is a rain that quickens on a fixed patch and lays a level each hit, then a dump. Blood
  Eclipse's dome is carried on the caster; Ferric Spikes is a run of blades along the ground with a front; painted fire
  leaves a trail. The tide (below) is released and unsteered.

### Living Land (as built)

The waking patch stays as built, a builder (its strikes lay Pressure). BM-1 (a dry raise stands full height) stays
open in `docs/OPEN_QUESTIONS.md`.

### Hematic Tide: a family of one (new)

The owner's tide. See section 4.

### Pins, not families

- **Blood Aneurysm.** A charged burst, so a pin by the framework's rule. It is the spender, so it must be reachable
  from behind whatever family built the Pressure: G or sneak and G during any heavy, with no ring step.
- **Crimson Tithe.** A Saint gift, so an auxiliary by the framework's default, and it stays one: its R hold latches and
  drinks, and its release spends every Pressure level on the bodies it holds at +2 each, as built, with its Degree 8 and
  trial gates and its 400-tick cooldown. A heavy kit would add no mechanic of its own and would put a second latched,
  multi-body drinking tether beside Mortem's Hunger draw and its Carrion communion. Pinned, it is the school's late
  spender, fired from behind any family like Aneurysm.
- **Crimson Coronation.** An armed buff (a crown that answers hits). Pinned, unchanged.
- **Summon Avatar.** A toggle. One pin on `summon_avatar`: with no Avatar manifest it manifests the chosen stage (Arms
  to Complete, set at the Reliquary like Binding's), so the player carries one entry, not five; with no choice or a lost
  unlock it manifests the baseline. **With any stage manifest, the pin dismisses it**, whatever is chosen now. A choice
  changed while manifest, or a manifest stage no longer unlocked, takes effect at the next manifest; the manifest stage
  is not swapped under the player.

## 4. New manipulations

### Shared: `animus/AnimusMassRules`

A pure rules class the tide and the heave both ask, so the two never disagree on what Animus can move:
`movable(height, maxHealth, isBoss, isPlayer)` is true only for a body 2.5 blocks tall or less, 100 max health or
less, not a boss and not a player. `holdTicks(isBoss)` gives the stagger (10, a boss 5).

### `hematic_tide`: Hematic Tide

**Registry.** `new VerbsOnlyManip("hematic_tide", 35, EnumManipulationRank.MAGISTER, EnumBloodTemper.ANIMUS,
EnumVeinSections.BODY)`, no secondary, `.setCooldownTicks(60)`, `.setKit(() -> MovesetKit.of().heavy("hematic_tide",
Sculptings::hematicTide).build())`, `DRUDGE_UNSUPPORTED`. Nothing to cast on R (it refuses through `VerbsOnlyManip`).
The cooldown is the entry's own, started at the release, so the HUD and the radial's sweep show it. Magister, Degree 5,
Ganglionic Loom: Animus has no standalone Magister memory today (only two forms), and a crest that throws a pack is a
fifth-Degree power.

**Inputs and ticks** (`animus/HematicTideSculpting`, `HematicTideRules`, entity `HematicTideEntity`; the gather's paid
stage per caster in session map `animus/HematicTideGathers`):

| Phase | Ticks | What happens |
|---|---|---|
| Claim | | feet on a sturdy face or within 1.5 blocks above one (both sides read it). In the air, nothing |
| Gather 1 | hold 0 | first paid pulse: a crest 3 wide, 1 high rises at the feet. Walk 0.5 |
| Gather 2 | hold 20 | 5 wide, 1.5 high |
| Gather 3 (full charge) | hold 40 | 7 wide, 2.2 high. Held past 100 ticks it rolls by itself |
| Roll | release | the crest leaves one block ahead along the horizontal look at 0.55 / 0.6 / 0.65 blocks a tick, for 8 / 12 / 16 blocks by stage. It climbs one-block steps and falls any drop up to 4; past that, or at a face 2 high, or on water or lava, it breaks |
| Contact | roll | each harmable body its front meets takes 2 / 3 / 4 x Crimson Mastery as a direct Animus hit (one Pressure level), once a roll |
| Carry | roll | a carried body rides the front (its motion set to the crest's, fall distance cleared). Carry length is read from Pressure **before** the contact hit: 4 blocks, +4 a prior level, the whole roll at 3. Then it is shed, thrown 0.8 / 1.1 / 1.4 along the roll |
| Stagger | roll | a body the crest cannot carry (`AnimusMassRules.movable` false) is staggered by a stage-2 or stage-3 front: its motion zeroed and held 10 ticks (a boss 5), then thrown with the break's knockback. A player is not held, only thrown |
| Break | end | the crest falls forward: everything still carried is thrown at the stage's knockback; a body carried into the face takes +3 x Crimson Mastery |

Mass is the tide's power, not damage: a full crest's contact (4 x) is under the Mortar's centre (6 x), and only the
slam lifts it past. Mass limits: at most 6 bodies carried; a body `AnimusMassRules.movable` refuses (taller than 2.5
blocks, over 100 max health, a boss or a player) is hit and staggered or thrown, never carried (so no carried client
fights its own prediction). So in the fights where the carry cannot happen, the crest still stops the big body in its
tracks and throws it. Allies, pets and own puppets pass through untouched (`canHarm`, strict rule).

The tide and the heave are the two halves of Animus's mass: the heave brings the pack in to the caster, the tide sends
it away. Heave, tap the heap, then gather and roll a tide through it is the school's crowd sentence.

**Price.** 40 mL for stage 1, then 20 mL a 10-tick pulse to the full crest (120 mL for a full crest, about 40 mL/s,
band 1.5 Temper a second), then 8 mL a pulse to keep it gathered. The roll is paid by the gather. Through
`tryPerformVerbPulse` on `hematic_tide`.

**Persistence.** `HematicTideEntity.shouldBeSaved()` is false: a crest never outlives its server or its owner. The
owner's logout or death breaks a rolling crest at once (through `HematicTideGathers`' logout removal).

**Graceful failure.** Short blood: the crest stops growing at the last paid stage and the release rolls that. No stage
paid: the release does nothing and says so once (`message.hemomancy.hematic_tide.too_thin`). No target: it rolls
anyway and breaks at its end. Protected ground: it edits no block, so `PlayerBlockEdits` is not involved; spawn
protection and PvP-off players are honoured by `canHarm`. On cooldown the hold does nothing.

**Not a recolour.** Living Land throws ground columns at one enemy from a standing patch; Ferric Spikes is steered and
cuts; Congeatio's rime slide moves the caster; Blood Shot is a bolt; the heave pulls bound bodies in. The tide is
gathered, then let go unsteered, and moves bodies away: carries the light, stops the heavy, longer for those already
Pressured.

**Loom.** `memory_hematic_tide.json`: catalyst `minecraft:heart_of_the_sea` (unused by any weave), enzymes animus 4,
blood 450. **Tree:** `ManipulationTreeInit.register("hematic_tide", 735, 413, "living_land")` (one 55 px rank step out
from Living Land's 680, 413). **Liber:** on the vivacious page, beside Living Land among "nothing to cast": "Hematic
Tide gathers a crest of blood at your feet while the heavy strike is held and rolls it along the ground on release,
carrying whatever it meets and stopping what it cannot carry; bodies already under Sanguine Pressure ride it further."
**Vesper:** `excluded("hematic_tide", ...)`, a player moveset move, as Living Land. **Sound:**
`manipulation.hematic_tide.cast` on the release, aliased in `sounds.json` until a Game Audio Pro edit lands.

### `hematic_slab`: Hematic Slab

Named for what it is, a slab of the caster's blood, and kept clear of the guards beside it in the Reliquary: Ductilis's
Sanguine Ward and the Glacial and Ferric Ramparts. Its id is new, so nothing else carries it yet.

**Registry.** `new VerbsOnlyManip("hematic_slab", 20, EnumManipulationRank.SUMMA, EnumBloodTemper.ANIMUS,
EnumVeinSections.ARMS)`, no secondary, `.setCooldownTicks(40)`, `.setKit(() -> MovesetKit.of().guard("hematic_slab",
Sculptings::hematicSlab).build())`, `DRUDGE_UNSUPPORTED`; then `Moveset.registerSchool(ANIMUS, GUARD, hematic_slab)`
(section 2). A school move: it takes no loadout slot, answers whenever an Animus family or the Living Blade is active
and it is known. Summa, Degree 3: the framework's `GUARD` target, and a second Animus guard after the D1 parry.

**Inputs and ticks** (`animus/HematicSlabSculpting`, `HematicSlabRules`, entity `HematicSlabEntity`; one slab per
caster in session map `animus/HematicSlabs`):

| Phase | Ticks | What happens |
|---|---|---|
| Claim | | the look's first hit is a sturdy top face within 6 blocks (block clip, both sides), not a creature; a hit closer than 2 is pushed out to 2. Otherwise no claim, and the plain block and parry answer the same press (BM-2) |
| Raise | 0 to 6 | a slab 3 wide, 2.5 tall, 0.5 thick rises at the aim, turned to face the caster |
| Hold | while held, up to 200 | each tick the slab's foot moves toward the current aim point (kept 2 to 6 blocks out, on a sturdy face, at most a one-block step) at 0.35 blocks a tick; aimed off the ground, it waits. Walk 0.6 |
| Struck | any | the slab is solid to bodies and projectiles. Every strike, melee or projectile, reaches it through `HematicSlabEntity.hurt` with its own amount (a projectile at least 1 point) and is taken whole: the caster pays 6 mL a point (no Temper on the hit) and the slab's pool of 20 points falls by it; a projectile stops and is discarded. `hurt` ignores the owner's own blows and any attacker `canHarmFor` rules out against the owner |
| Burst | pool spent | the slab bursts (a splash, no damage), the guard ends and the entry's cooldown starts |
| Fall | release, or 200 | over 8 ticks the slab topples away from the caster. The 3 by 2 strip it lands on: 3 x Crimson Mastery as a direct Animus hit (one Pressure level), knocked 0.6 away |

The caster's own projectiles and those of anyone the caster may not harm pass through (`ProjectileImpactEvent`
cancelled when the owner is the caster or `canHarmFor` says no). The plain block and Riposte do not run while the slab
stands. Mobs do not attack the slab (they attack the player), so the slab's way of laying Pressure is the fall, not the
strike.

**Price.** 30 mL to raise, then 4 mL a 10-tick pulse (8 mL/s, band 0.5 Temper a second), and 6 mL a point struck,
against the plain block's 4 mL a point blocked of a hit it only halves (2 mL a point of the hit). The fall is one upkeep
pulse (4 mL). At most 120 mL of hits before it bursts. Through `hematic_slab`. Cooldown 40 ticks (the entry's) after
the fall or a burst.

**Persistence.** `HematicSlabEntity.shouldBeSaved()` is false. The owner's logout or death drops the slab at once (no
fall, a splash), through `HematicSlabs`' logout removal; a slab whose owner is gone or whose session is missing
discards itself on its next tick.

**Graceful failure.** No floor in reach: the plain block. A struck point that cannot be paid: the slab bursts, the
guard ends and the cooldown starts. An upkeep pulse unpaid: the slab falls. No block is placed or broken: the slab is an
entity, so protected ground is untouched; a slab whose foot loses its face (the block is broken) falls.

**Not a recolour.** Glacial and Ferric Rampart are block walls swept along a path and left standing; Ductilis's
Sanguine Ward is its own guard; the Lux pane returns projectiles and reduces nothing; the plain block halves hits on the
body. The slab is one fed slab, away from the body, that walks with the aim, soaks whole hits for dearer blood until its
pool runs out, and falls on what stands before it.

**Loom.** `memory_hematic_slab.json`: catalyst `minecraft:shield`, enzymes animus 3, blood 250. **Tree:**
`ManipulationTreeInit.register("hematic_slab", 745, 283, "hematic_riposte")` (one 55 px step out from the Riposte's
690, 283). **Liber:** on the vivacious page, among "nothing to cast": "Hematic Slab raises a slab of your blood where
the guard is aimed at the floor; it walks with your aim, soaks what strikes it for blood until it bursts, and falls on
what stands before it when you let go. Aimed at a foe, the guard is the plain one." **Vesper:** `excluded(...)`, a
player moveset move. **Sound:** `manipulation.hematic_slab.cast` on the raise.

Both need everything in section 7 of the progression survey: memory item and overlay, item model, lang (name, `.desc`,
item, `.moveset.heavy` / `.moveset.guard`, mnemonist inquiry lines and JSON), echo cast or pending line, frozen ids
and creative tab order.

## 5. Re-ranks, merges, retirements

| Change | Reason |
|---|---|
| No re-rank | Every Animus slot already meets the Degree targets; the new memories fill the Summa guard and the empty standalone Magister rung |
| Hematic Slab: Animus's one school guard (framework exception) | A wall on the ring would cost a ring step to defend; behind every Animus family, the aim picks slab or parry |
| Blood Binding's four forms: one entry, chosen variant | The framework collapses separately equipped forms; Binding's scope is a choice, not a gesture |
| Blood Cloud forms: on the family's gestures | They gain a home without a pin; each keeps its R cast, pinnable alone |
| Avatar forms: one pin, chosen stage | A toggle is a pin; five pins for one body was the old cost |
| Crimson Tithe stays a pin, no kit | A Saint gift stays an auxiliary by the framework's default; a heavy kit would add no mechanic and would sit a second drinking tether beside Mortem's Hunger draw |
| Hematic Riposte: a landed parry lays Pressure under Animus or nothing | The guard feeds the loop (section 2) |
| No retirement | Blood Binding's R cast was marked for removal after a review pass; CL-21 keeps converted R casts through the first play pass, so it stays pinnable |
| Liber line for Crimson Tithe | The vivacious page still describes the old loan ("borrow 500 mL"); rewrite it to the D-1 drink with this batch |

## 6. Looks

Each new focal move is its own `final`, package-private, static-only class in `client/render/world/`, drawn on the
Animus material (`LuxUmbraBatch.Material.ANIMUS`, the school's `SchoolRenderTypes` family) from the one
`WorldEffectDispatcher`, with a pure rules class for timing. White base tint, the two accents (`0xFFD2C4` core,
`0x7A1020` clot). No rings, no funnels, no vanilla particles, no copper. Each element has its own seeded flicker.
Easing is `HemoEasing` only (never `Mth.smoothstep`).

### `HematicTideGeometry`

| Layer (back to front) | What it is |
|---|---|
| Shell | a broad translucent ribbon (alpha 0.28) per block of width along a curling lip spine, a cubic Bezier from the crest's foot over its top and forward |
| Sinew | the lip's three thick opaque strands running the crest's width, tapering at the ends, pulsing with the heartbeat |
| Knots | `ANIMUS_FOCUS` cards where a carried body is gripped, larger on contact; a flattened knot where the crest piles against a staggered body |
| Business end | the curling front: `SLASH` droplets breaking off the lip, a dark clot underside |
| Motion | a wake ribbon on the ground behind the crest, sampled from its last poses; `WISP` spray trailing against the motion |

Timeline (`HematicTideRules`): gather swell 0 to 40 (each stage rises with `HemoEasing.smoothstep` on the heartbeat),
roll (`HemoEasing.easeInOutCubic` lip curl over each block travelled), break 0 to 6 (the lip falls with a `sin`
overshoot), fray 6 to 16 (widths grow, alpha falls, drips run down). The gathering crest is drawn at the caster's feet
from `VerbPresence`'s held slot, so onlookers see it before the release.

### `HematicSlabGeometry`

| Layer | What it is |
|---|---|
| Shell | the slab as a thick translucent membrane, edges ragged, thicker at the foot, thinning as its pool is spent |
| Sinew | three vertical sinew columns inside it, rooted into the floor, with a vein web between them on the heartbeat |
| Knots | `FOCUS` droplets at each column's root, where the slab drinks from the ground |
| Business end | struck dimples: a clot-dark dent where a hit lands, healing over 10 ticks with an overshoot |
| Motion | the feeding stream from the Staff's head to the slab's foot (`drawsOwnStream`), a fluid stream with travelling bulges |

Timeline (`HematicSlabRules`): emerge 0 to 6 (`HemoEasing.smoothstep`, rising out of the floor), hold (heartbeat),
struck 0 to 4 (`sin` overshoot), fall 0 to 8 (`HemoEasing.easeInOutCubic` topple), splash 8 to 16 (fray into drips;
a burst runs the splash alone). In first person the stream's near 40% is skipped.

### `BloodBindingHeaveGeometry`

The heave is focal, so it gets its own class, not a phase on the bind's tendrils.

| Layer | What it is |
|---|---|
| Shell | at tick 0 each binding's tendrils tear off the body's limbs and wrap its waist in one thick translucent cord (alpha 0.3) |
| Sinew | the cord's taut core from the body to the Staff's head, straight, shortening as the body comes in; one cord per body, never braided together (no funnel) |
| Knots | an `ANIMUS_FOCUS` knot where each cord grips the waist, squeezing smaller on each tick of the reel |
| Business end | arrival: the cord snaps back into the Staff's head (`HemoEasing.easeInCubic`), a clot splash under the body's feet and a ring-free scatter of `SLASH` droplets thrown forward |
| Motion | a smear of clot drips along each body's path on the ground, fading over 20 ticks |

Timeline (`BloodBindingHeaveRules`): tear 0 to 2 (`sin` overshoot), reel 2 to arrival (cord shortens linearly with the
body's travel, the knot pulses at the heartbeat), snap 0 to 4 after arrival, drips fray 0 to 20. A tugged boss or
player shows the tear and the snap only. Drawn from the bodies' own positions, so onlookers see it from the sync of
the bodies' motion and one `ManipulationVisuals` form `BINDING_HEAVE` (count = body ids) sent at tick 0.

### `BloodCloudCondenseGeometry`

The condensed cloud keeps the `CLOUD` form in `AnimusMortemGeometry`, its radius from the entity. The new class draws
the feed: a falling thread of blood from the Staff's head up to the cloud's belly, sagging with gravity and dripping,
**thickening with each paid pulse** (its width from the cloud's fed ticks), and the cloud's belly drawing lower and
darker toward the clot accent as the rain quickens. Timeline: forms 0 to 6 (`HemoEasing.smoothstep`), holds, on
release the thread snaps and drips 0 to 10 (`HemoEasing.easeInCubic`) while the cloud bursts over its 20 ticks (the
`CLOUD` form's rain doubled in density, its billows thinning to nothing).

### Changed, not new

- `BloodBindingTendrilGeometry` is unchanged: the heave draws over it, and the bind's tendrils end at tick 0.
- The parry's Pressure shows through the existing school-state body marks.

## 7. Build list

### Create

| Path | What |
|---|---|
| `common/manipulation/animus/AnimusMassRules.java` | pure: what Animus may move (height, max health, boss, player) and the stagger ticks; asked by the tide and the heave |
| `common/manipulation/animus/HematicTideSculpting.java`, `HematicTideRules.java`, `HematicTideGathers.java` | the tide's kit move, its pure rules (stages, widths, travel, carry length, stagger, damage, knockback) and its per-caster gather session |
| `common/entity/manipulation/HematicTideEntity.java` | the rolling crest, server-driven, synced stage and heading; never saved |
| `common/manipulation/animus/HematicSlabSculpting.java`, `HematicSlabRules.java`, `HematicSlabs.java` | the slab's kit move, rules (claim, clamp, follow, pool, price, fall strip) and one-slab-per-caster session |
| `common/entity/manipulation/HematicSlabEntity.java` | the slab: collidable, pickable, `hurt` charges the owner (ignoring the owner and anyone `canHarmFor` rules out); projectile pass-through handler; never saved |
| `common/manipulation/animus/BloodCloudCondenseSculpting.java`, `BloodCloudCondenseRules.java`, `BloodCloudCondensers.java` | the cloud family's kit (quick, condense or take over a lob, growth and rain interval, swell, cloudburst, accent) and one-cloud-per-caster session |
| `common/manipulation/animus/BloodBindingHeaves.java`, `BloodBindingHeaveRules.java` | the heave's session (bound-since tick, `heaved`, cooldown, bodies in flight) and its per-player reel tick; pure rules (landing fan, speed, arrival tests, tug, price) |
| `client/render/world/HematicTideGeometry.java`, `HematicTideRenderer.java` | look, drawn from `WorldEffectDispatcher` |
| `client/render/world/HematicSlabGeometry.java`, `HematicSlabRenderer.java` | look |
| `client/render/world/BloodBindingHeaveGeometry.java` | the heave's cords, knots and snap |
| `client/render/world/BloodCloudCondenseGeometry.java` | the feed thread and the darkening belly |
| `client/render/entity/misc/HematicTideEntityRenderer.java`, `HematicSlabEntityRenderer.java` | empty entity renderers (the world pass draws) |
| `src/main/resources/data/hemomancy/recipe/memory_weaving/memory_hematic_tide.json`, `memory_hematic_slab.json` | Loom recipes |
| `assets/hemomancy/models/item/memory_hematic_tide.json`, `memory_hematic_slab.json` and their overlays | from `tools/model_export/living_land_sprites.py`, extended, in the Animus palette |
| `data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_hematic_tide.json`, `memory_hematic_slab.json` | inquiry lines |

### Change

| Path | Change |
|---|---|
| `common/init/ManipulationInit.java` | register the two (cooldowns on the entries); `registerSchool(ANIMUS, GUARD, hematic_slab)`; the kit on `blood_cloud`; the Binding forms keep their own kits as variants. `crimson_tithe` gets no kit |
| `common/event/TransientServerStateEvents.java` | clear and logout-remove `HematicTideGathers`, `HematicSlabs`, `BloodCloudCondensers` (each discarding its owner's live entity on logout; a taken-over lob is rained out) and `BloodBindingHeaves` (bodies in flight let go) |
| `common/manipulation/verb/Sculptings.java` | factories `hematicTide`, `hematicSlab`, `bloodCloudCondense` |
| `common/manipulation/verb/SculptingDispatcher.java` | the accent goes to any open session whose Sculpting `takesAccent`, not only a channel-holding one (names no manipulation) |
| `common/manipulation/moveset/Moveset.java` | only if framework Task 1 did not: the active baseline's chosen variant answers with that form's own kit move (general, names no manipulation). The per-player server tick that runs `MoveStrike.tick` also runs `BloodBindingHeaves.tick`; if the framework has no such general hook, the reel runs from one `PlayerTickEvent.Post` subscriber in `animus/` that the builder records |
| `common/entity/projectile/CloudEntityBlood.java` | `Mode.CONDENSED` with `feed(radius, intervalTicks)`, `takeOver()` (stops a lob's timer) and `rainOut(20)`; the condensed rain is a direct hit at the fed interval; `shouldBeSaved()` false while condensed |
| `common/manipulation/animus/BloodBindingSculpting.java` | `takesAccent`, `accent` (the heave), `admits` refusing while heaved, `begin` / `end` keeping the session |
| `common/manipulation/animus/HematicRiposteEvents.java` | a landed parry lays one Pressure level when the active Temper is Animus or none |
| `common/manipulation/animus/SummonAvatarManip.java` / `AvatarManifestationManager.java` | the pin dismisses any manifest stage, else manifests `Moveset.variant(player, "summon_avatar")` |
| `common/manipulation/ManipulationVisuals.java` | form `BINDING_HEAVE` |
| `common/init/EntityInit.java`, `client/registry/EntityRendererRegistrar.java`, `client/render/world/WorldEffectDispatcher.java` | the two entities and their world renderers; the heave and condense geometry |
| `common/init/ItemInit.java`, `common/init/ManipulationTreeInit.java` | memory items; tree nodes at (735, 413) under `living_land` and (745, 283) under `hematic_riposte` |
| `client/render/tile/harbinger/crafting/echo/AnimusEchoCasts.java` | echo casts for both (or `src/test/resources/echo_cast_pending.txt`) |
| `common/entity/boss/endgame/VesperManipulationCoverage.java` | two exclusions |
| `common/manipulation/ManipulationCastSounds.java`, `assets/hemomancy/sounds.json` | two cast events |
| `assets/hemomancy/lang/en_us.json` | names, descs, items, `.moveset.*` for the two and for the cloud kit, the heave, `too_thin`, inquiry lines |
| `data/hemomancy/books/libersanguinium/manipulations/pages/vivacious.json` | the two lines, the cloud's kit, the heave, the Tithe rewrite |
| `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt` | new ids (two manipulations, two memory items, two sound events, two entity types) |
| `gradle/review-clients.gradle` / `MovesetTuningClient` | the Animus yard below |
| Docs | the framework spec (Animus's one school guard); `MANIPULATIONS_AND_CASTING.md` (counts, moveset), `HEMOMANCY_REFERENCE.md` (Animus, the moveset stage 3 section, the weaving table), `wiki/Blood-Systems.md`, `wiki/School-Combat.md` (the parry lays Pressure under Animus; the condensed rain lays a level a hit), `MANIPULATION_VISUALS.md` (the four classes), `CORE_LOOP.md` and the teaching ledger, `OPEN_QUESTIONS.md` (builder's calls, play rows) |

### JUnit

| Test | Asserts |
|---|---|
| `AnimusMassRulesTest` | a husk is movable; 2.6 tall, 101 max health, a boss and a player are not; stagger 10, a boss 5 |
| `HematicTideRulesTest` | stage by hold ticks; width, height, travel and speed per stage; contact 2 / 3 / 4 x mastery, slam +3; price 40 then 20 a pulse (120 for a full crest), 8 to keep; carry length 4 + 4 a prior level, whole at 3; bodies `AnimusMassRules` refuses never carried, staggered at stage 2 or 3; break on a 2-high face, a 5-block drop, water |
| `HematicSlabRulesTest` | claim needs a face within 6 and no creature first; clamp to 2..6; follow speed and one-block step; 6 mL a point, pool 20; `slabCostsMoreAPointThanThePlainBlock` (against `MovesetTuning.DEFAULT`); fall costs one upkeep pulse; fall strip 3 by 2 away from the caster; 200-tick cap |
| `BloodCloudCondenseRulesTest` | quick release under 8 ticks; Pursuing only on an aimed creature with the form unlocked; 100 to form, none on a take-over within 16; 15 a pulse, Expansive 20; radius 1.25 + 0.25 a pulse to 2.5, 4 at 40 ticks only with Expansive; rain interval 30 / 20 / 15 by fed ticks, halved in the cloudburst; life cap 100 / 120; never a position change after forming |
| `BloodBindingHeaveRulesTest` | needs 10 ticks held; three pulses' price per form; 40-tick heave cooldown; landing fan of nine points, first 1.5 out on the look; speed 0.8, arrival at 0.6, a 0.1 stall or tick 12; tug 0.7, a boss 0.35; refuses after a heave until `end(released)`, not on a target change |
| `MovesetLoomCoverageTest` (framework) | stays green with both new owners |
| `ManipulationFamilyRegistryTest` | unchanged counts (12 families, 29 forms): no form added |

### GameTests (`AnimusMovesetGameTests`, over `MovesetFixtures`)

| Test | Asserts |
|---|---|
| `tideWakesOnlyWhenKnown` | unknown: the hold is the plain whip; known and active: a crest |
| `tidePaysEachGatherPulseThroughItsOwner` | 40 then 20 mL pulses on `hematic_tide`; mastery use credited |
| `tideCooldownIsTheEntrys` | after a roll the entry reports 60 ticks of cooldown; the hold does nothing until it ends |
| `tideHitsAndLaysPressure` | a husk in the path takes stage damage and one level |
| `tideShedsAFreshBodyAfterFourBlocks` / `tideCarriesAPressuredBodyTheWholeWay` | carry length read before contact |
| `tideNeverCarriesABossOrAPlayer` | a boss (and a 100-plus health body) at stage 3 is staggered 5 (10) ticks then thrown; a player is thrown; none carried |
| `tideSlamsAtAWall` | the +3 on a body carried into a 2-high face |
| `tideDryRollsWhatWasPaid` / `tideUnpaidReleaseDoesNothing` | |
| `slabRaisesOnGroundAndStopsAnArrow` | skeleton arrow stopped, caster unhurt, 6 mL a point paid |
| `slabAnswersOnlyUnderAnAnimusFamily` | known, Blood Shot active: the slab; a Flammeus family active: Flammeus's guard or the plain block |
| `parryAnswersWhenTheGuardIsAimedAtACreature` | the slab known, the aim on a zombie: the plain block, and its parry lands |
| `slabIgnoresItsOwnersBlows` | the caster's melee on the slab charges nothing |
| `slabBurstsWhenItsPoolIsSpent` / `slabBurstsWhenAHitCannotBePaid` | guard ends, cooldown starts |
| `slabFallsOnReleaseAndLaysPressure` | strip hit and knocked; one upkeep pulse paid |
| `slabLetsTheCastersOwnShotThrough` | a Blood Shot crosses it |
| `slabGoesWhenItsOwnerLogsOut` | the slab is gone and the session empty after logout |
| `bindingRunsTheChosenVariant` / `bindingFallsBackWhenTheVariantIsLocked` | chain binds three; a locked form answers as the baseline |
| `heaveReelsEveryBoundBodyToTheCaster` | three chain-bound husks 8 blocks out: within 20 ticks each stands within 3 blocks of the caster, unbound, with one Pressure level, and the heave's price paid through `chain_blood_binding` |
| `heaveKeepsReelingAfterRelease` | heave, then let go of the heavy at tick 1: the husks still arrive |
| `heaveTugsButNeverReelsABossOrAPlayer` | a bound boss and a 100-plus health body move less than 1.5 blocks, are unbound and take one level |
| `heaveEndsTheHoldUntilRelease` | held on after a heave: no rebind and nothing paid for 40 ticks; released and held again: binds |
| `cloudQuickReleaseLobs`, `cloudQuickReleaseOnACreaturePursues` | the R lobs, each through its own entry |
| `cloudHoldCondensesWhereItFormed` | 100 mL to form, 15 mL a pulse on `blood_cloud`; the aim swept 90 degrees, the cloud has not moved |
| `cloudHoldTakesOverTheCastersStandingLob` | a lob, then the hold aimed through it: no forming price, the same entity fed |
| `condensedRainBuildsPressureOnOneBody` | a husk held under a 40-tick-fed cloud reaches three levels from the rain alone |
| `cloudReleasedRainsOut` | 20 ticks after release no condensed cloud remains |
| `cloudSwellsToExpansive` | 20 mL pulses on `expansive_blood_cloud` after 40 ticks; radius 4 |
| `cloudAccentBreaksIntoTempest` | Tempest's entry pays; the hold ends |
| `riposteParryLaysPressure` / `riposteParryUnderAnotherTemperLaysNothing` | one level on the attacker under Animus or nothing; none under a Mortem family; none on a swatted arrow |
| `avatarPinCastsTheChosenStage` | manifests the chosen stage; pressed while manifest, dismisses; a choice changed while manifest takes effect at the next manifest |
| `aneurysmPinSpendsWhatTheTapLaid` | three taps, the pinned Aneurysm spends three levels |
| `heaveThenAneurysmSpendsAtTheFeet` | lattice binds four husks, heave, one tap each, the pinned Aneurysm spends two levels on each in its radius |

### Review shots (`movesetTuningClient`, an Animus yard: husks, skeletons, an iron golem, a wall 2 high, a pond, a 5-block drop)

First and third person each: the tide gathering (stages 1 and 3), rolling with two carried husks, staggering the
golem, breaking at the wall; the slab raised against skeleton arrows, a struck dimple, the topple, a burst; the
guard aimed at a husk (the plain block); the condensed cloud at forming and full feed with its thread, the swell, the
cloudburst; the heave at the tear, mid-reel with three husks and at the snap, and the golem's tug. From a second client
through `tools/review/review-onlooker.ps1`: the tide's gather and roll, the slab, the heave. The Reliquary's Animus
drawer with the moveset row (the slab in the guard slot), the Binding and Avatar fans showing the chosen variant, and a
carried Hematic Tide's socket tooltip. Every shot has a floor and waits on client conditions.

## Critique answered

All twelve findings of the first critique were taken; none was left standing. Two notes on how:

- Finding 2 (the slab as school guard) breaks the framework's "Animus gains families, not school moves". It is taken
  as a framework exception (section 2), and the framework spec is listed in the Docs row to be amended, because the
  wall on the ring would cost the exact ring step the owner's "instinctive kits" rule forbids. The striker-takes-a-level
  claim is dropped, not limited to players: the fall is the slab's Pressure.
- Finding 4 took both halves: the contact cut to 2 / 3 / 4 x and a dearer gather (120 mL). Damage alone left a full
  crest at 100 mL hitting a 7-wide, 16-block lane, still more area per mL than the Mortar.

The cross-school reading (all eight school designs side by side) found four collisions and judged Animus should
change; all four were taken:

- The wring against Congeatio's squeeze: the wring is gone. The Binding accent is now **the heave**, a mass move that
  reels every bound body in to the caster's feet, ends the bind and lays a level on arrival, so the tap and Aneurysm land
  next. It shares `AnimusMassRules` with the tide. The false claim that no other school squeezes held bodies is deleted.
- The herded cloud against Flammeus's vitric seed: the cloud no longer follows the aim. The hold **condenses** it where
  it formed (or takes over the caster's own standing lob), feeding widens it and quickens its rain, and each rain hit is
  direct, so one body under it builds to 3; release is a cloudburst. This also fixes the herd's weak fit to the loop
  (Pressure once a body).
- Crimson Tithe as a heavy family against Mortem's Hunger draw: the `CrimsonTitheSculpting` kit is dropped. The Tithe
  stays a pinned auxiliary R hold, unchanged; Animus keeps five heavy families.
- Sanguine Bulwark against Ductilis's Sanguine Ward (and the two Ramparts): renamed **Hematic Slab** (`hematic_slab`)
  before any id exists, in the family of Hematic Riposte, Mortar and Tide, and saying what it is.
