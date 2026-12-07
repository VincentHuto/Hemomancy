# Ground blood

Blood a Harbinger's violence spills on the world, lying as free pools on any surface, and waking in sympathy with the
Harbinger who spilled it, each of the eight Tempers in its own three steps. The design is
[superpowers/specs/2026-12-06-ground-blood-design.md](superpowers/specs/2026-12-06-ground-blood-design.md), approved by
the owner on 2026-12-06. It replaced the face-locked `blood_stain` block and the strand kits no memory held.

## What it is

Three stages, each with its own plan:

1. **Pools** (built 2026-12-06, uncommitted; plan
   [superpowers/plans/2026-12-06-ground-blood-stage1-pools.md](superpowers/plans/2026-12-06-ground-blood-stage1-pools.md)).
   Blood spills, lands, ages and is read. It lies dead: nothing wakes.
2. **Sympathy and the Flammeus pilot** (built 2026-12-06, uncommitted; plan
   [superpowers/plans/2026-12-06-ground-blood-stage2-sympathy.md](superpowers/plans/2026-12-06-ground-blood-stage2-sympathy.md)).
   The waking engine, the recoil, Flammeus's three reactions, Along the Red, the Mnemonist's lesson and two Liber pages.
3. **The other seven Tempers** (built 2026-12-07, uncommitted; plan
   [superpowers/plans/2026-12-06-ground-blood-stage3-seven-schools.md](superpowers/plans/2026-12-06-ground-blood-stage3-seven-schools.md)).
   Animus, Ferric, Mortem, Congeatio, Ductilis, Lux and Tenebris each wake in three steps from the spec's table,
   approved as written; where the build reads a row differently it is a builder's call below. All eight Tempers wake.

### What spills

Nothing spills without a Harbinger to credit it to (a living player, not spectating, whose blood is active). That
player is the pool's spiller.

| Source | Chance | Amount |
| --- | --- | --- |
| A creature killed, the kill credited to a Harbinger | 0.35 | half its max health in mL, at most 40, laid under the body |
| A body hit by a Harbinger, or a Harbinger hurt by anything | 0.17 | 2 mL plus half the damage, at most 12, thrown as 1 to 3 drops |
| A body at Blood Loss II or worse, last hurt by a Harbinger within 600 ticks (30 s), or a Harbinger at Blood Loss II or worse | 0.25 every 40 ticks | 4 mL |
| A Harbinger's paid cast (an R cast, or the paid opening pulse of a moveset move or Sculpting) | 0.10 | a tenth of what the cast paid, at most 10 mL |

- A hit is one damage event of at least 1 point. Damage over time and blood drawn out are not hits: they are the damage
  type tag `#hemomancy:not_a_blow` (`HemoDamageTypes.NOT_A_BLOW`), which holds fire, lava, wither, magic, starving,
  drowning, freezing, walls, cramming, generic and the border, and of the mod's own types Searing, Kinbud's Stung, the
  Necrosis debt's release (`decay_release`), the Dead Pledge's instalments, the Mycophant's claim, hallowed ground's burn,
  the Living Torch's and the Cinder Bellows' breath, a blood draw and Blood Absorption. A new damage-over-time type joins
  the tag; `NotABlowTagTest` makes every type of the mod either sit in it or be named a blow.
- One body rolls for a hit at most once every 10 ticks; one Harbinger rolls for a cast at most once every 20 ticks.
- A hit is credited to its attacker, a projectile's owner, or the player a summon or Drudge acts for
  (`ManipulationCombatHelper.controller`).
- A player victim spills once, as a hit. A Harbinger's own blood is credited to them and carries every Temper they lean
  into at the slight step or above (`SympathyRules`: lean is the Temper's share of the Temperament times total
  alignment over 100, at most 1; slight from 0.25). Another player's blood is credited to the Harbinger who hit them
  and carries no Temper.
- A creature's blood carries its blood profile's Tempers. Whether it spills at all is the profile's `spills` field
  (default true), never `HemoEntityPredicates.NOBLOOD`, which keeps its other meanings. A creature with no profile
  spills blood with no Temper.
- The formerly bloodless kinds now spill on hits and deaths but never drip: `BloodLossEffect` still asks `NOBLOOD`, so
  they cannot carry Blood Loss.
- A drop is thrown from the wound (the point of the body nearest the blow, at the height struck, or at 0.6 of the body's
  height) away from the attacker in a cone of 25 degrees either side, at 0.2 to 0.6 blocks a tick rising 0.12 to 0.24
  (stronger with damage, full at 20; each throw varies by 0.85 to 1.15), one extra drop for each 6 damage up to three. It is traced as an arc under 0.08
  blocks a tick of gravity, for at most 40 ticks and 6 blocks across the ground, and lands on the first floor, wall or
  ceiling it meets. A drop that meets nothing, or would cross into an unloaded chunk, is lost; the trace never loads a
  chunk.
- A kill, a drip and a cast spill fall straight from the chest.
- Damage dealt by woken blood spills nothing (`BloodSpills.woken`).

### What a pool is

A `BloodPool` record: an anchor point on a surface and the surface's facing, its blood in mL, when it was last wetted,
its Tempers (a bit mask), the creature kind it came from (for the look), its spiller and a seed for its outline.

- **Size.** Radius 0.125 times the square root of the mL: 4 mL a quarter block, 64 mL one block, the 400 mL ceiling two
  and a half. A spill past 400 mL is lost.
- **Extent.** One plane. It covers what that plane offers within its radius, crosses block edges, and is clipped where
  the surface ends or a block stands in front. It does not wrap corners or run downhill.
- **Where it can lie.** Something sturdy behind the point, open dry space in front, a loaded chunk, and no rite claiming
  the ground (`CardinalRiteFootprintResolver.onRiteGround`).
- **Merging.** A drop of the same spiller on the same plane that lands inside a pool or within 0.5 block of its drawn
  edge joins the nearest such pool: the mL add (to the ceiling), the Tempers unite and the wet clock restarts.
  Different spillers' pools overlap and never merge.
- **Ageing**, read from the level clock, never ticked: wet 2,400 ticks, tacky 2,400, dry 4,800, then gone (8 minutes in
  all). The drawn and read radius is whole when wet, three quarters tacky, half dry.
- **The sweep**, every 100 ticks over loaded chunks that hold pools: rain on an exposed pool ages it four times as fast;
  a gone pool fades (and may leave stained sod); water in its space washes it away; a surface no longer sturdy (broken,
  moved by a piston) removes it, and a wet pool then falls as one drop straight down, as the same spiller's; a block set
  down over it smothers it, and it fades where it lies.
- **The ceiling.** Each Harbinger has 48 remembered pools. Past that the least recently wetted loses its spiller and can
  never wake. A chunk that loads again brings its pools back into the index; a spiller it takes past 48 is held to the
  ceiling at the next level tick (`BloodPools.enforceLoadedCeilings`), once every chunk their pools lie in can be read.
- **Storage and sync.** A pool lives in the chunk of its anchor, in the chunk attachment `hemomancy:blood_pools`
  (`BloodPoolChunk`), saved only when not empty and sent to watching clients by NeoForge's built-in attachment sync (no
  payload of our own). Clients get every field but the spiller. A session index of loaded pool chunks and each
  spiller's pools is rebuilt as chunks load and is cleared through `TransientServerStateEvents`.

### What reads pools

| Reader | Rule |
| --- | --- |
| Fed ground (`BloodFedGround`) | a wet floor pool within one block of the crop feeds it at level 1 (`BloodPools.wetFloorPoolWithin`) |
| Scavengers (`WorldAnswer.drawScavenger`) | 12 mL of wet blood anchored within 12 blocks may draw a vampire bat |
| The vampire bat | scents the nearest wet pool within 10 blocks and drinks 4 mL a sip |
| Sanguine Magnetism (`ItemDrawSculpting.overBlood`) | an item over a wet floor pool slides twice as fast |
| Absorption on the ground (`GroundNetwork.tryAbsorb`) | takes 4 mL every 4 ticks from the pool aimed at; wet blood returns half (income `stain_reabsorb`), older blood nothing; it never fills Temper; a turned pool gives nothing |
| Plain Projection's last link (`GroundNetwork.stain`) | pays and pours 4 mL every 4 ticks into a pool where it is aimed, on any surface, as the player's own blood; a full pool takes no more |
| The spilled count (`WorldAnswer.poolLaid`, `poolTaken`) | every mL laid adds to `BloodSpilledLedger`; blood absorbed, drunk, washed or woken comes off; faded blood and blood that lost its surface stay counted |
| Stained sod (`WorldAnswer.stainFaded`) | a dry floor pool of 4 mL or more fading over grass in a heavy region turns it to stained sod half the time |
| A gouge cut (`GougeCuttingSculpting`) | removes the pools lying on the cut face (`BloodPools.cutAway`); nothing falls |

### Sympathy and the waking engine (stage 2)

Numbers in `SympathyRules` unless named.

- **The lean.** A Temper's share of the spiller's effective Temperament (scars included) times maturity (total
  alignment over 100, at most 1), read through `Sympathy` at the moment it is asked. Steps: slight from 0.25, middle
  from 0.45, major from 0.70.
- **The visit.** `SympathyEvents` visits each Harbinger every 10 ticks (`ROLL_TICKS`, staggered by entity id), only
  while they are alive, not spectating and their blood is active. Each of their pools in their level within 16 blocks
  (`RANGE`) rolls: the reacting Temper is the pool's Temper the spiller leans toward most (`SympathyRules.reacting`),
  its step is the spiller's step for it lowered by the pool's age (`lowered`: wet as is, tacky one lower, dry never),
  and the chance a roll is slight 0.08, middle 0.12, major 0.06. A pool rolls only for the spiller's step; it never
  climbs through the lower ones. Blood with no Temper, or of a Temper with no ladder registered, never wakes.
- **Enemies** (`SympathyService.enemies`): within 4 blocks (`REACH`), at most four (`MAX_TARGETS`), nearest first, a
  body the spiller may harm (`ManipulationCombatHelper.canHarm`) that is a hostile monster, targets the spiller, or has
  traded damage with them in the last 200 ticks (`FIGHT_TICKS`; `traded` is called from `LivingDamageEvent.Post` both
  ways, and a summon's or Drudge's blow puts its master in the fight). A middle or major reaction with no enemy waits.
- **A reaction** is a `WokenReaction` (`needsEnemy`, `wake` returning the mL it spent); what it spends leaves the pool
  as `Removal.WOKEN`. Each school registers its three from a static block in `ManipulationInit` with
  `SympathyReactions.register` (optionally with a `TurnedTouch` and its gap); the engine package names no Temper and no
  manipulation (`SympathyGuardrailTest`).
- **A turned pool** carries `turned` (the Temper's ordinal plus one) and `turnedUntil` in its record, saved and synced
  (`BloodPools.turn`). It rolls no more, takes no fresh blood (a new drop lies beside it), gives nothing to Absorption,
  and each visit lays its school's touch on the enemies standing in it (within its drawn disc and 1.5 blocks out from
  its surface, `TOUCH_OUT`, over a clear line from the pool's mouth: `SympathyService.standsIn`, so a disc that runs under
  a wall reaches no body beyond it), at most once a gap, spending 2 mL a body (`TURNED_TOUCH_ML`). A host reads its
  spiller the same way. It is taken whole as woken
  blood when its turn ends (by the visit, or by `BloodPools.sweep` when the spiller is away) or when it runs dry. The
  longest turn is 200 ticks (`TURNED_TICKS`).
- **Woken damage** is `hemomancy:woken_blood` (`SympathyService.damage`, `HemoDamageTypes.wokenBlood`): a plain source
  naming the spiller as its cause, with no direct entity (so `isDirect()` is false and nothing reads it as the spiller's
  own blow) and the spiller's position as its source position (so a body is knocked back away from them, as before),
  dealt with no `SchoolDamage` scope open, so no opposite-school reaction or arc fires. A kill by it pays no bounty
  (`HemoDamageTypes.paysKillBounty`: no kill blood, no Temperament shift, no world's-answer count), and it spills
  nothing. No attacker's on-hit or on-kill payoff fires on it (`HemoDamageTypes.paysAttacker`): the attacker stage of
  `DamageStages`, the Bloodlust lifesteal and its overkill bank, an equipped morphling's strike and kill, a scar's
  answer to an attack or a kill, the kill milestones, the Living Arsenal's graft unlocks, the Dead Pledge's redemption,
  the Sheolic set's kill charges and the Scriptorium's looting charge all skip it, so blood never comes back from blood
  woken on the ground. States go through `SchoolStates.apply`, which keeps boss rules. Waking is not a cast: no Temper
  charged or filled, no mastery, no cast credit.
- **The recoil.** A wet or tacky pool holding only the opposite of the spiller's strongest Temper (when that Temper has
  reached the slight step) draws back from them as they come within 3 blocks (`RECOIL_REACH`), at most once every 100
  ticks (`RECOIL_GAP_TICKS`): the `BLOOD_RECOIL` form for 20 ticks and the sound `ground.blood.recoil`. A look only.
- **Teaching.** Each wake calls `SympathyFirsts.woke(spiller, temper)`: the first grants Along the Red, and each
  school's first opens its ladder page (`LiberKnowledgeHelper.unlockForWake`, through `LiberEntryDefinitions.wakingPage`).
  The first blood a Harbinger spills opens the Ground Blood page (`LiberKnowledgeHelper.unlockForSpill`, from
  `BloodSpills.land`).
- **Session state.** Three UUID-keyed maps in `SympathyService` (who fought whom, kept by `FightMemory`, each spiller's
  pool recoils and touch gaps), cleared through `TransientServerStateEvents`; a player's entries leave at logout. The
  fight memory is swept for fights past 200 ticks at most once every 200 ticks once it holds more than 64 bodies, never
  on every blow.

### The Flammeus ladder (stage 2)

Numbers in `FlammeusWakingRules`; the reactions in `FlammeusWaking`, registered in `ManipulationInit`. Every flame needs
a clear line from the pool's mouth to the body's centre or eyes.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool turns for 100 ticks (`FLAME_TICKS`) and burns as low crimson flame over its whole footprint, on a floor, a wall or a ceiling. The flame is drawn (`WokenFlameGeometry`), never a block: nothing catches and nothing spreads. Every 20 ticks (`FLAME_BURN_GAP`) each enemy standing in it takes 1 woken damage (`FLAME_DAMAGE`) and Searing for 80 ticks, and the pool spends 2 mL a body. Sound `ground.woken.flammeus.turn` |
| Middle (`SPURT`) | Two jets (`SPURTS`) from the pool, the first at the nearest enemy a clear line reaches (with none, the pool does not spurt and spends nothing), the second at a seeded slant 25 to 65 degrees off the surface; each reaches 4 blocks in a 25-degree half cone (widened by the body's width). Each enemy in a jet is hit once for 3 (`SPURT_DAMAGE`) and Searing for 80 ticks. Spends 8 mL (`SympathyRules.MIDDLE_ML`) or what is left, so a large pool spurts again. Look `FlameSpurtGeometry`, sound `.spurt` |
| Major (`BURST`) | Spends the whole pool, or nothing when no enemy can be reached. Enemies within 2.5 blocks (`BURST_REACH`) take `burstDamage` (half of `SympathyRules.majorDamage`: 3 at nothing, 6 from 64 mL). An orb leaves for each of the `majorTargets` nearest enemies in reach (1, 2 from 16 mL, 4 from 64), homing at 0.45 a tick for at most 60 ticks; one that comes within 0.3 of its body sticks as napalm, which burns for 120 ticks, a pulse of `napalmPulse` (the other half, over six pulses) every 20, through water and rain. An orb whose body dies or leaves the level is dropped, and so is one whose step meets a block (`SympathyService.blocked`) or whose body is no longer an enemy or has run past 12 blocks from it (`SympathyService.stillSeeks`, `SympathyRules.LEASH`). `Napalm` is session state ticked from the server tick, cleared through `TransientServerStateEvents`. Looks `NapalmGeometry` (`NAPALM_BURST`, `NAPALM_ORB`, `NAPALM_CLING`), sounds `.burst` and `.cling` |

### What the seven ladders share (stage 3)

Each school is built the way Flammeus was: a pure `<Temper>WakingRules` (every number), a `<Temper>Waking` with its
three `WokenReaction`s and its touch, and a `<Temper>WakingSession` for what outlives the call, registered from one
static block in `ManipulationInit`. Everything stage 2's engine says holds: 4 blocks and four targets, enemies only,
woken damage through `SympathyService.damage` with no school scope, states through `SchoolStates.apply`, no Temper or
mastery from waking.

- **Middle and major.** A middle spends 8 mL (`SympathyRules.MIDDLE_ML`) or what is left and deals 3 a strike. A
  major spends the whole pool, reaches `SympathyRules.majorTargets` (1, 2 from 16 mL, 4 from 64) and deals
  `SympathyRules.majorDamage` (6 at nothing rising to 12 at 64 mL) to each. Woken damage is a plain source, so no
  payoff of a cast fires on it: a major that spends a state works out its own payoff and clears the state itself.
- **A clear line.** Every strike, at the call or later from session state, needs a clear line from the pool (or from
  the body an arc or impulse left, or from Lux's eye) to the body (`SympathyService.clearLine`).
- **Session state, no entity.** What outlives a call (a reel, a heart, a snap, plates, mold, a fruiting body, a slick, a
  front, an impulse, an eye, a field, a shadow) is a list in the school's session class, ticked from the server tick,
  cleared through `TransientServerStateEvents` and dropped at its spiller's logout. It ends when its spiller dies,
  leaves or changes level, and when its body dies, unloads or changes level. Each spiller keeps at most 8 live effects
  of each kind; the ninth lets the oldest go. No reaction spawns an entity, construct or pillar.
- **`WokenForce`** (`common/manipulation/animus/WokenForce`, beside the mass rule it asks, because the engine may name no
  school) is the one way woken blood moves a body. A body is movable only if alive, not a boss
  (`HemoEntityPredicates.isBoss`) and within Animus's mass (`AnimusMassRules.movable`: never a player, nothing too tall
  or too heavy). `pull`, `shove` and `glide` scale the speed by one minus knockback resistance and mark the motion for
  clients; `loseTarget` clears a mob's target, last attacker and brain attack target
  (`ManipulationCombatHelper.untarget`).
- **`TurnedHost`** (`SympathyReactions.host`, registered beside `register`): what a turned pool does for its own spiller
  while their body touches it, called at each visit. Only Tenebris has one.
- **`BloodPools.turnedCovers`** (a point, a block cell or a box) asks the synced pools on either side whether a pool
  turned as a given Temper covers it, reading only the loaded chunks round it. Ductilis's conductors and Tenebris's
  shade ask it.
- **Looks and sounds.** Each turned pool has its look in `BloodPoolRenderer`'s `TURNED_LOOKS`, and each middle and major
  its own geometry class under `client/render/world/`; the new `ManipulationVisuals.Form` constants are appended, so
  `PacketHandler.PROTOCOL_VERSION` is 81. Each school has three sound events, `ground.woken.<temper>.turn`, `.strike`
  and `.major`, on library files already in the mod (no new file, so no credit row).
- **Teaching.** Each school's first wake opens its own Liber page (`manipulations/pages/woken_<temper>`, a `WOKEN_<TEMPER>`
  constant in `LiberEntryDefinitions`, registered with `PRACTICE` and named in `wakingPage`), off the core-loop list.

### The Animus ladder (stage 3)

Numbers in `AnimusWakingRules`; the reactions in `AnimusWaking`, the reels and hearts in `AnimusWakingSession`.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool turns for 100 ticks (`BEAT_TICKS`) into a beating bed of vessels. Every 20 ticks (`BEAT_GAP`) each enemy standing in it takes one level of Pressure for 100 ticks, 2 mL a body. Look `WokenPulseGeometry`, sound `ground.woken.animus.turn` |
| Middle (`SEIZE`) | Tendons seize the two nearest enemies the pool can reach (`TENDONS`), 3 damage each (`SEIZE_DAMAGE`), and reel them into each other: they meet halfway, or at the one woken blood cannot move. One enemy alone is reeled to the pool (over a floor pool, to its foot on a wall or under a ceiling). The tendons hold for 5 ticks (`GRIP_TICKS`), then haul at 0.4 blocks a tick (`REEL_SPEED`; the heave's maths at half its pace) until the body is within 0.4 blocks of its point, is stopped, or reaches tick 20; two bodies stop 0.05 apart past touching. Look `WokenTendonGeometry`, sound `.strike` |
| Major (`HEART`) | The whole pool tears loose as crawling hearts, one for each of the `majorTargets` enemies it can reach, those under Pressure first and nearest first among each. A heart crawls at 0.28 blocks a tick (`HEART_SPEED`) low on its body for at most 60 ticks and ruptures within 0.3 of its box (it is let go as an orb is: a step that meets a block, a body no longer an enemy or past 12 blocks): `majorDamage` plus 2 a level of Pressure (`SchoolStateRules.ruptureDamage`), and the Pressure is cleared. Look `CrawlingHeartGeometry` (`CRAWLING_HEART`, `HEART_RUPTURE`), sound `.major` at the rupture |

### The Ferric ladder (stage 3)

Numbers in `FerricWakingRules`; the reactions in `FerricWaking`, the snaps and plates in `FerricWakingSession`. Nothing is
built: no construct, pillar or block.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool stands up for 100 ticks (`FIELD_TICKS`) as a bed of iron filings. Every 20 ticks (`BURR_GAP`) each enemy standing in it takes a burr (`LodgedNeedles.lodge`, no volley), which lays Lodestone, 2 mL a body. Look `LodestoneBedGeometry`, sound `ground.woken.ferric.turn` |
| Middle (`SNAP`) | The filings snap the two nearest enemies it can reach that carry Lodestone (`SNAPPED`) at each other across the ground, harder as they close: 1.6 over their distance in blocks a tick, held between 0.45 and 1.0, never past halfway. With fewer than two marked, the nearest enemy takes a burr and is snapped into the pool. Bodies whose boxes meet (within 0.15) inside 10 ticks (`CLASH_TICKS`) each take 3 (`CLASH_DAMAGE`), once; a lone body clashes on reaching its point (within 0.6); past 10 ticks the pull lets go with no clash. Look `FilingSnapGeometry` (`FILING_SNAP`, `FILING_CLASH`), sound `.strike` at the clash |
| Major (`PLATES`) | The whole pool closes six iron plates (`PLATES`) on each of the `majorTargets` nearest enemies it can reach, marked ones first (an unmarked one takes a burr first). They fold for 40 ticks (`FOLD_TICKS`) and crush: `majorDamage`, and the Lodestone and its needles are spent. Look `ClosingPlatesGeometry` (`CLOSING_PLATES`, `PLATE_CRUSH`), sound `.major` at the crush |

### The Mortem ladder (stage 3)

Numbers in `MortemWakingRules`; the reactions in `MortemWaking`, the mold and fruiting bodies in `MortemWakingSession`.
Nothing is moved and nothing is built.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool rots where it lies for 100 ticks (`ROT_TICKS`) into a bed of mold and small caps. Every 20 ticks (`ROT_GAP`) each enemy standing in it takes Necrosis for 160 ticks, 2 mL a body. Look `RotBedGeometry`, sound `ground.woken.mortem.turn` |
| Middle (`MOLD`) | Mold takes the nearest enemy the pool can reach for 100 ticks (`MOLD_TICKS`). The first blow that lands on it from anyone (a hit, never damage over time, `BloodSpills.blow`, and never woken blood's own, `BloodSpills.woken`) marks it, read by `MortemWakingSession.reopen`, a `DamageStages.reader` registered in `ManipulationInit`; 1 tick later (`REOPEN_DELAY`) the wound reopens for 3 woken damage (`REOPEN_DAMAGE`) and Necrosis for 160 ticks, once, and the mold is gone. Mold no blow reaches falls away at 100 ticks. Look `MoldMantleGeometry` (`MOLD_MANTLE`, `MOLD_REOPEN`), sound `.strike` at the reopening |
| Major (`FRUIT`) | The whole pool becomes a fruiting body that rides the nearest enemy it can reach for 120 ticks (`FRUIT_TICKS`), wounding it in six pulses, one every 20 ticks, for a sixth of `majorDamage` each. If the host dies while it rides, its spores seed up to `majorTargets` enemies within 4 blocks (`SEED_REACH`, clear line): Necrosis for 160 ticks and 3 damage (`SEED_DAMAGE`), once. A seeded body is remembered for 1,200 ticks (`SEEDED_MEMORY_TICKS`) and never seeds in turn. Look `FruitingBodyGeometry` (`FRUITING_BODY`, `FRUIT_SEED`), sound `.major` |

### The Congeatio ladder (stage 3)

Numbers in `CongeatioWakingRules`; the reactions in `CongeatioWaking`, the slicks and fronts in `CongeatioWakingSession`.
No ice block is laid.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool glazes for 100 ticks (`GLAZE_TICKS`). A floor pool is a slick: each tick every enemy on its feet inside the drawn disc, over a clear line from the pool (`SympathyService.standsIn`), that woken blood may move keeps 0.96 of its way across the ground (`SLIDE_KEEP`, or what it wants if that is more), turns at most 8 degrees a tick (`SLIDE_TURN_DEGREES`) and is never carried faster than 0.6 blocks a tick; a body moving under 0.03 has its footing. A glazed wall or ceiling only shines. The glaze registers no touch and spends nothing. Look `GlazeGeometry`, sound `ground.woken.congeatio.turn` |
| Middle (`CLIMB`) | Frost climbs the two nearest enemies the pool can reach (`CLIMBED`): one level of Rime for 120 ticks and 3 damage (`CLIMB_DAMAGE`) each. Look `FrostClimbGeometry`, sound `.strike` |
| Major (`FRONT`) | The whole pool runs out as a frost front to 4 blocks (`FRONT_REACH`) over 30 ticks (`FRONT_TICKS`), fast at first and slowing, for the `majorTargets` nearest enemies it can reach. Each it reaches, still an enemy and over a clear line, takes `majorDamage` and a level of Rime for 120 ticks; one brought to three levels (`RimeSet`) is set solid for 60 ticks (`SET_TICKS`, `Paralysis.apply` and the preserve look), never a boss. Look `FrostFrontGeometry`, sound `.major` as it leaves and on each set, `.strike` on each body it passes |

### The Ductilis ladder (stage 3)

Numbers in `DuctilisWakingRules`; the reactions in `DuctilisWaking`, the impulses in `DuctilisWakingSession`. No
conduction network is started; the bolts are looks from `DuctilisLightningEffects` over woken damage.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool goes live for 100 ticks (`LIVE_TICKS`). Every 20 ticks (`SHOCK_GAP`) each enemy standing in it takes one level of Disrupted (`SchoolHitHelper.charge`), 2 mL a body. While it lies live it counts as a conductor for Ductilis's own moves: `ConductionManager.isConductor`, `touchesConductor` and the predicate in `graph` ask `BloodPools.turnedCovers`, and a body touches a live pool's cell by standing in the pool (never under water). Look `LiveNetGeometry`, sound `ground.woken.ductilis.turn` |
| Middle (`ARC`) | An arc leaves the pool for the nearest enemy it can reach and jumps on to one more within 4 blocks of it (`ARC_JUMPS`, `JUMP_REACH`), on a clear line from the body it left: 3 damage (`ARC_DAMAGE`) and a level of Disrupted each. Each body that already carried Lodestone or charge passes the arc one jump further, to at most four bodies (`MOST_ARCED`). Every leg strikes at once; the legs are shown 2 ticks apart. Look `NerveArcGeometry`, sound `.strike` |
| Major (`IMPULSE`) | The whole pool becomes an impulse that crosses to the nearest enemy it can reach, then to the nearest it has not struck within 4 blocks, to the lesser of 3 (`IMPULSE_HOPS`) and `majorTargets` bodies, 4 ticks a hop (`HOP_TICKS`). Arriving, it deals `majorDamage` and breaks the body's attack (`SchoolStates.interrupt`); a body it finds at a full stack of Disrupted is paralysed for 20 ticks (`SEIZE_TICKS`). A boss takes the damage alone. An impulse whose next body dies or leaves ends there, and so does one whose next body is no longer an enemy or has stepped out of a clear line from where it left. Look `WokenImpulseGeometry`, sound `.major` on each arrival |

### The Lux ladder (stage 3)

Numbers in `LuxWakingRules`; the reactions in `LuxWaking`, the eyes in `LuxWakingSession`.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool turns to light for 100 ticks (`LIGHT_TICKS`), and a real Lux trace is laid on the cell in front of its anchor for the spiller (`LuxTraceSculpting.light`, through `PlayerBlockEdits`); it gives light and fades by itself. Where none can lie (protected ground, a taken cell) the pool still turns. Every 20 ticks (`LIGHT_GAP`) each enemy standing in it is Illuminated for 120 ticks, 2 mL a body. Look `LensPoolGeometry`, sound `ground.woken.lux.turn` |
| Middle (`SWEEP`) | A prism stands out of the pool and sweeps every enemy it can reach (up to four): Illuminated for 120 ticks, invisibility stripped as the Reveal strips it (never a boss's), and 3 damage (`SWEEP_DAMAGE`). Look `PrismSweepGeometry`, sound `.strike` |
| Major (`EYE`) | The whole pool becomes a faceted eye 1.6 blocks out from its surface (1.1 under a ceiling) for 120 ticks (`EYE_TICKS`). It Illuminates and reveals every enemy it can see in reach at once. Each tick it looks only in its own box (4 blocks plus the Specular Pane's fastest searched shot and slack) for hostile shots: a projectile whose owner is an enemy of the spiller, not of the pane's unreflectable kinds, whose path this tick comes within 4 blocks (`CATCH_REACH`, the pane's catch maths). Each is burnt away and answered with a beam at its shooter within 24 blocks on a clear line (`ANSWER_REACH`): `majorDamage` and Illuminated for 240 ticks; with no line it is only burnt. The eye closes after `majorTargets` shots or 120 ticks. Look `FacetedEyeGeometry` (`FACETED_EYE`, `EYE_ANSWER`), sound `.strike` as it opens, `.major` for each shot |

### The Tenebris ladder (stage 3)

Numbers in `TenebrisWakingRules`; the reactions in `TenebrisWaking`, the fields and shadows in `TenebrisWakingSession`.

| Step | What it does |
| --- | --- |
| Slight (`TURN`) | The pool turns to shade for 160 ticks (`SHADE_TICKS`). While it lies turned it counts as synthetic dark for Tenebris's moves (`BloodPools.turnedCovers` is the first clause of `TenebrisShade.synthetic`, on the server and the client); its host Veils the spiller standing in it for 25 ticks at each visit (`HOST_VEILED`), so the Veil holds while they stay and lifts soon after; every 20 ticks (`SHADE_GAP`) each enemy standing in it is Obscured for 120 ticks, 2 mL a body. Look `ShadePoolGeometry`, sound `ground.woken.tenebris.turn` |
| Middle (`FIELD`) | A low dark field rises over the pool for 60 ticks (`FIELD_TICKS`). It takes every enemy it can reach as it rises, and every 10 ticks (`FIELD_SCAN_GAP`) those come into its 4 blocks since, up to four in all; never a boss. Each it takes loses the spiller as its target (`WokenForce.loseTarget`) and cannot take them again until the field sinks, wherever it goes: one `LivingChangeTargetEvent` subscriber refuses the spiller as a new target while the body is held. It deals no damage, and a boss alone does not raise it. Look `ShadeFieldGeometry` (`SHADE_FIELD`, `SHADE_BLIND`), sound `.strike` |
| Major (`SHADOW`) | The whole pool tears loose as shadows, one for each of the `majorTargets` nearest enemies it can reach, each clinging to its body's eyes for 120 ticks (`SHADOW_TICKS`): a sixth of `majorDamage` every 20 ticks, Obscured for 40 ticks laid again each pulse, and held blind to the spiller the whole time. A shadow on a boss only wounds it. Look `EyeShadowGeometry`, sound `.major` |

### The look

`BloodPoolRenderer`, called from `WorldEffectDispatcher`, draws the pools anchored within 48 blocks of the camera
from the client chunks' synced pools, at most 256 (the nearest), oldest first so fresh blood lies over old. The pools are
gathered once a frame by the blood pass and shared with the turned looks drawn later in the frame. A pool's footprint
cells are kept between frames by its id and checked against its anchor, facing and reach; they are found again when a
block changes near the pool (`BloodPoolRenderer.invalidate`, from `MixinClientLevel`) and every 40 frames. One static render type,
`HemoRenderTypes.GROUND_BLOOD` (shader `world/ground_blood`); each vertex carries the pool's seed (folded into 128
outlines), drawn radius and age, so the shader trims the disc, raggeds its edge and shows wet, tacky or dry. The cells
come from the pure `BloodPoolFootprint`, with UVs from world position so a pool is continuous across block edges. Each
blood property of the source profile tints the pool a little (cosmetic). A thrown drop shows as a `BLOOD_SPLASH` burst
and its landing as a `WOUND` burst (`ManipulationVisuals`).

## Where it lives

| Piece | Where |
| --- | --- |
| Pool record, storage, service, numbers | `common/world/ground/pool/` (`BloodPool`, `BloodPoolChunk`, `BloodPools`, `BloodPoolRules`) |
| Spill sources and landing | `common/world/ground/pool/BloodSpills`, `SpillRules`; `common/event/BloodSpillEvents` (hit, death, bleed check); the cast spill from `BloodManipulation` |
| Chunk index and sweep | `common/event/BloodPoolEvents` |
| Sympathy | `common/world/ground/sympathy/` (`SympathyRules`, `Sympathy`, `SympathyService`, `SympathyReactions`, `WokenReaction`, `TurnedTouch`, `TurnedHost`, `SympathyFirsts`); `common/event/SympathyEvents`; `BloodPools.turnedCovers` |
| Flammeus ladder | `common/manipulation/flammeus/FlammeusWaking`, `FlammeusWakingRules`, `Napalm`; registered in `ManipulationInit` |
| The other seven ladders | `common/manipulation/<temper>/<Temper>Waking`, `<Temper>WakingRules`, `<Temper>WakingSession` for animus, ferric, mortem, congeatio, ductilis, lux and tenebris; `animus/WokenForce`; each registered in `ManipulationInit` (Mortem's reader with `DamageStages.reader`, Tenebris's host with `SympathyReactions.host`); the hooks in `ConductionManager` and `TenebrisShade.synthetic` |
| Damage type | `hemomancy:woken_blood` (`HemoDamageTypes.WOKEN_BLOOD`, `data/hemomancy/damage_type/woken_blood.json`) |
| Looks of waking | `client/render/world/BloodRecoilGeometry`, `WokenFlameGeometry`, `FlameSpurtGeometry`, `NapalmGeometry`; stage 3's `WokenPulseGeometry`, `WokenTendonGeometry`, `CrawlingHeartGeometry`, `LodestoneBedGeometry`, `FilingSnapGeometry`, `ClosingPlatesGeometry`, `RotBedGeometry`, `MoldMantleGeometry`, `FruitingBodyGeometry`, `GlazeGeometry`, `FrostClimbGeometry`, `FrostFrontGeometry`, `LiveNetGeometry`, `NerveArcGeometry`, `WokenImpulseGeometry`, `LensPoolGeometry`, `PrismSweepGeometry`, `FacetedEyeGeometry`, `ShadePoolGeometry`, `ShadeFieldGeometry`, `EyeShadowGeometry`; a turned pool's footprint handed to its school's look by `BloodPoolRenderer` (`TURNED_LOOKS`) |
| Sounds of waking | `ground.blood.recoil`; `ground.woken.flammeus.turn`, `.spurt`, `.burst`, `.cling`; `ground.woken.<temper>.turn`, `.strike`, `.major` for the other seven (`SoundInit`), all on library files already in the mod |
| Teaching | Along the Red (`stain_run.json`, `SympathyFirsts`); Liber pages `manipulations/pages/ground_blood` (a core-loop page) and `manipulations/pages/woken_<temper>` for all eight; the Mnemonist's `strands.sympathy` branch (`CoreLoopLessons`) |
| Attachment | `HemoAttachmentTypes.BLOOD_POOLS`, read through `HemoCapabilityAccess.findBloodPools` / `getBloodPools` |
| Blood profiles | `data/<ns>/blood_profiles/<entity>.json` (`spills`, Tempers); `EntityBloodProfile`, `BloodProfileData` |
| Kill shift | `BloodTemperamentEvents.determineTemperFromKill` |
| Renderer | `client/render/world/BloodPoolRenderer`, `BloodPoolFootprint`; `shaders/core/world/ground_blood.*` |
| JVM tests | `BloodPoolRulesTest`, `BloodPoolCodecTest`, `SpillRulesTest`, `SympathyRulesTest`, `BloodPoolFootprintTest`, `FlammeusWakingRulesTest`, `SympathyGuardrailTest`; stage 3's `AnimusWakingRulesTest`, `FerricWakingRulesTest`, `MortemWakingRulesTest`, `CongeatioWakingRulesTest`, `DuctilisWakingRulesTest`, `LuxWakingRulesTest`, `TenebrisWakingRulesTest` |
| GameTests | `BloodPoolGameTests` in `ground_network_validation` (`runGroundNetworkGameTestServer`): kill pools and their Tempers, no Harbinger no blood, the skeleton's profile, wall and ceiling landings, an unloaded chunk, a Harbinger's own wound, the drip, the 10-tick gap, merging, the ceiling, lost support and the fall, washing, chunk save and load, an absent spiller, the first spill opening Ground Blood; `SympathyGameTests` and `FlammeusWakingGameTests` in the same suite: the roll, the steps, enemies, age, range, another's pool, the lean read at the roll, the turned pool, the recoil, woken damage, logout; the flame on a floor and a wall, the spurt, the burst and its orbs, napalm through water, a boss's immunity; stage 3's `AnimusWakingGameTests`, `FerricWakingGameTests`, `MortemWakingGameTests`, `CongeatioWakingGameTests`, `DuctilisWakingGameTests`, `LuxWakingGameTests` and `TenebrisWakingGameTests` in the same suite (each step with seeded visits; an enemy, a cow, a body behind a wall and a boss; what the pool spends; the state laid and spent; the effect ending when its body dies or the spiller logs out; no block changed but Lux's trace), and `SympathyGameTests`' `WokenForce`, host and `turnedCovers` checks |
| Review client | `groundBloodReviewClient` (`GroundBloodClientReview`, `-PgroundBloodOnly=<school>` takes only the shots whose names start with it), stills in `build/ground-blood-review-client/screenshots/`; stage 2 added the scenes `flame-floor`, `flame-floor-low`, `flame-wall`, `flame-ceiling`, `spurt`, `burst`, `cling` and `recoil`; stage 3 added for each school its turned pool on a floor (high and low) and a wall, its middle and its major: `animus-beat`, `animus-tendons`, `animus-hearts`, `animus-rupture`; `ferric-bed`, `ferric-snap`, `ferric-snap-pool`, `ferric-plates`, `ferric-crush`; `mortem-rot`, `mortem-mold`, `mortem-reopen`, `mortem-fruit`, `mortem-seed`; `congeatio-glaze`, `congeatio-climb`, `congeatio-front`, `congeatio-set`; `ductilis-net`, `ductilis-arc`, `ductilis-impulse`, `ductilis-seize`; `lux-lens`, `lux-prism`, `lux-eye`, `lux-answer`; `tenebris-shade`, `tenebris-host`, `tenebris-field`, `tenebris-blind`, `tenebris-shadow`, `tenebris-eyes` (with their `-low` and `-wall` shots) |
| Retired code | `removed_assets/2026-12-06-ground-blood/` (see `removed_assets/MANIFEST.txt`) |
| Reference | `HEMOMANCY_REFERENCE.md`, "Ground blood (2026-12-06)" |

## Rulings that bind

The owner's decisions of 2026-12-06 (the lines the spec marks "(owner)"):

- Blood reaches the ground only through a Harbinger: a creature they hurt or kill, or the Harbinger themselves. A world
  with no initiated player sees none of this.
- The old chances stay for the cases they cover: 35% on a death, and a drip from a creature at Blood Loss II or worse
  (0.25 every 40 ticks).
- Harbingers spill too, on injury and sometimes on casting.
- Blood outside a body stays dead. It carries the Tempers of the creature it came from, from that creature's blood
  profile.
- Sympathy: the more the Harbinger's Temperament leans toward the blood's Temper, the more it reacts, in four steps for
  each Temper (none, slight, middle, major), by chance over time, with no input from the player. (Stage 2.)
- The Flammeus ladder: slight, the pool turns to crimson flame; middle, it spurts flame in semi-random directions,
  injuring nearby enemies; major, it explodes or throws seeking orbs that stick as inextinguishable napalm. The other
  seven ladders are the spec's table, approved as written. (Stage 2 built Flammeus; stage 3 built the rest, with the
  builder's calls under "Calls made without the user".)
- Every creature bleeds. The six profile changes: skeleton Mortem and Animus; wither skeleton Mortem and Tenebris;
  blaze Flammeus only; enderman Tenebris; shulker Tenebris and Ferric; Wither Mortem and Tenebris.
- Pools are free: not locked to a block face, lying across and between blocks, growing and shrinking with what is
  spilled and how long it sits. Walls and ceilings hold blood that can wake, as floors do.
- Pools are world data drawn by one renderer (the spec's approach A).
- The Temperament shift on a kill follows the blood profile: its Tempers come from the creature's profile, an even
  share each; the creature's class still sets the amount (a boss, an infernal or ender body); a creature whose profile
  lists no Temper keeps its class's Temper. Built in `BloodTemperamentEvents.determineTemperFromKill`.
- CQ-45, UN-6, NQ-03-6 (answered by this design, built in stage 2): Along the Red stays one of the 28 core-loop firsts and
  is granted the first time blood the player spilled wakes for them (`SympathyFirsts.woke`). It keeps its `task` frame;
  the goal frame stays on Brought On and Carried by the Vein (CN-6).
- CQ-25, UN-4 (answered by this design): blood on the ground is explored only once a Harbinger's violence spills it, so a
  player is never made to pour by hand for a ground synergy. The jet, spray and plant kits and the stain run are retired,
  not reused.

Closed by the approved design (its section 7; the writer's line, approved with the design, not one of the owner's
"(owner)" lines):

- VX-18: the per-school looks for planted and branded strands are dropped. The only brand left is Blood Binding's.

## Calls made without the user

Every number below is a starting value in a rules class, for the owner to tune in play (OPEN_QUESTIONS, GB rows).

- The hit spill: chance 0.17, 2 mL plus half the damage, at most 12; one roll a body every 10 ticks; damage over time
  and drawn blood are not hits (the tag `#hemomancy:not_a_blow`; the breaths of the Living Torch and the Cinder Bellows
  count as damage over time, as fire does).
- The cast spill: chance 0.10, a tenth of what was paid, at most 10 mL, one roll a caster every 20 ticks; it takes no
  extra blood.
- A drip is credited to the last Harbinger who hurt the body within 600 ticks, while they are on the server.
- The kill spill's amount: half the max health in mL, at most 40.
- The throw: 1 to 3 drops (one more each 6 damage), a 25-degree half cone, speed 0.2 plus 0.4 by strength, lift 0.12
  plus 0.12 by strength (strength full at 20 damage), gravity 0.08, at most 40 ticks and 6 blocks.
- Pool size 0.125 times the root of the mL, ceiling 400 mL, merge reach 0.5 block.
- Ages 2,400, 2,400 and 4,800 ticks; drawn radius 1, 0.75 and 0.5; rain four times as fast; a sweep every 100 ticks.
- A block set over a pool smothers it (it fades, nothing falls); a gouge cut removes the pools on its face and nothing
  falls; only a wet pool that lost its surface falls.
- 48 remembered pools a Harbinger; the least recently wetted loses its spiller.
- Pools never lie on rite ground.
- Absorption takes 4 mL every 4 ticks and returns half of wet blood; plain Projection pours 4 mL every 4 ticks.
- A bat sips 4 mL; the scavenger draw needs 12 mL of wet blood within 12 blocks.
- The look: the 48-block draw range, 128 folded outlines, the lobed edge and spatter reaching 1.7 radii, the ten
  property tints at strength 0.55, oldest drawn first.
- A non-Harbinger player's blood is credited to the Harbinger who hit them and carries no Temper.
- Sync is the built-in attachment sync of the whole chunk's pools on each change, not a custom delta payload.

Stage 2 (OPEN_QUESTIONS, GB-6 to GB-9):

- The engine's numbers above (the rolls, 16 blocks, 4 blocks and four targets, 200 ticks of fight, a turn of at most
  200 ticks, 2 mL a touch, 8 mL a strike, the major's 1, 2 and 4 targets and 6 to 12 damage, the recoil's 3 blocks and
  100 ticks) are the plan's starting values.
- A pool rolls only for the spiller's step, and a middle or major pool with no enemy waits (the spec's section 4,
  reading the owner's "instead").
- **Woken flame is drawn, never a block.** The owner's ladder says the pool is "replaced with a crimson flame block";
  the builder drew it instead, from the owner's Flame Paint ruling of 2026-11-29 and because `CrimsonFlameBlock`
  spreads and clings only to flammable walls. The pool's footprint burns as crimson flame on any surface, places no
  block and cannot spread (GB-7 asks the owner to judge it).
- Flammeus: the flame burns 100 ticks, a body in it every 20 ticks for 1 and Searing 80; two jets of 4 blocks and 25
  degrees, 3 damage and Searing 80; the burst reaches 2.5 blocks for half the major damage; orbs at 0.45 a tick for 60
  ticks; napalm 120 ticks in six pulses for the other half. Every flame needs a clear line.
- Along the Red's icon is the Sanguine Blob and its parent Carried (the first Temper carried), off the retired strand
  branch.
- The Liber: the Ground Blood page is a core-loop page (31 now), taught by the Mnemonist's `strands` lesson and opened
  by the first spill and by Along the Red; each school's ladder is a page of its own, opened by that school's first
  wake and kept off the core-loop list, so no lesson hands it out before the blood wakes.

Stage 3 (OPEN_QUESTIONS, GB-10 to GB-17). Every number in the seven ladders above is a starting value in its rules
class. Where the built ladder reads the approved table differently, the builder's call and its reason:

- **All seven: a clear line and a cap.** Every strike, at the call or later, needs a clear line from the pool (or the
  body an arc or impulse left, or Lux's eye) to the body, as Flammeus's flames do, so blood never strikes through a
  wall. Each spiller keeps at most 8 live effects of each kind (reels, hearts, snaps, plates, molds, fruiting bodies,
  slicks, fronts, impulses, eyes, fields, shadows), the oldest let go first, so twenty turned pools cannot make a
  per-tick service grow without bound (GB-17).
- **Animus and Ferric: what cannot be moved.** A body woken blood may not move (a boss, a player, anything over
  Animus's mass) takes the damage where it stands and is not pulled. When one of a pair cannot be moved, the other is
  reeled or snapped to it (Animus meets at it, not halfway; Ferric draws the movable one and clashes when they meet).
  Two Animus cannot move are only wounded; two Ferric cannot draw clash where they stand. The Wither can carry no Lodestone or burr, so Ferric's touch and
  marks do nothing to it and its plates only crush. The reason: the plan's rule that bosses keep every immunity and
  that a reaction that cannot act on a body does its damage and nothing else (GB-10, GB-11).
- **Mortem: "reopens its next wound".** The mold is a mark: the next blow that lands on the body from anyone (a hit,
  never damage over time) marks it, and the tick after the wound reopens for 3 woken damage and Necrosis, once. The
  blow itself is not changed (a reader of what lands never changes the amount), and damage over time does not open it,
  so a burning or bleeding body keeps its mold for a real strike (GB-12).
- **Congeatio: no ice, a floor slick, no price.** The glaze lays no ice block: the slick is the pool's own, run by
  session state, so nothing is placed and nothing needs clearing. Only a floor pool slides bodies (nothing stands on a
  wall or ceiling glaze, which only shines). The slick registers no touch, so it spends no blood while it carries
  bodies; it ends with its turn (GB-13).
- **Ductilis: no network, a turned pool conducts, a travelling impulse.** The waking starts no `ConductionManager`
  network, because a network's pulses are school damage and take the spiller's own network slots; the arcs are looks
  over woken damage. A turned Ductilis pool is a conductor for Ductilis's own moves while it lies turned. The impulse
  travels, a hop every 4 ticks, rather than striking all its bodies at once, so it reads as jumping foe to foe
  (GB-14).
- **Lux: a real trace, an eye that answers.** The slight step lays a real Lux trace through the existing trace code
  (`LuxTraceSculpting.light`, through `PlayerBlockEdits` for the spiller), since the table names `LuxTraceBlock` and
  the trace fades by itself, so nothing leaks. The eye does not reflect a shot back along its path: it burns the shot
  away and answers its shooter with a beam on a clear line, which cannot miss or strike a bystander (GB-15).
- **Tenebris: the target, not the sight.** Inside 4 blocks the mod always lets a mob perceive a body, and Obscured,
  Veiled and `DarkFields` cannot break that, so the field and the shadows take the enemy's target away and refuse the
  spiller as a new target instead of breaking its sight (`SchoolAwareness` is untouched). The middle deals no damage:
  its work is the lost target. Any turned Tenebris pool is shade for anyone's Tenebris moves, as a Black Veil is,
  because a client cannot know a pool's spiller (GB-16).

Review fixes (2026-12-07):

- Woken damage has no direct entity and pays no attacker's payoff (above). The touch, the host and the slick need a
  clear line; orbs and hearts stop at blocks and let go of a body no longer an enemy or past 12 blocks
  (`SympathyRules.LEASH`, a starting value); the impulse and the frost front strike only enemies over a clear line; a
  spurt or burst that reaches no enemy spends nothing; Mortem's mold ignores woken blood.
- The draw cap of 256 pools and the 40-frame footprint refresh are starting values in `BloodPoolRenderer`.
- Left as it is: `BloodPools.turnedCovers` (the Ductilis conductor and the Tenebris shade) still reads the disc alone,
  with no clear line, as the caster's own moves' test of standing in a turned pool.

## Open questions

The open rows for ground blood are in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md): the play rows GB-1 to GB-17. Stage 2
closed CQ-45, 03 T2 and 16 T5's stain branch.

## Proof owed and known gaps

- All eight Tempers wake. A new reaction for a school is added in its own `common/manipulation/<temper>/` package, its
  registration in `ManipulationInit`, its ladder table here and its GB play row.
- The owner has not seen pools or waking in play. The looks the builders themselves called weak are listed in the play
  rows (GB-8 and GB-10 to GB-16), not as defects. The review stills are in `build/ground-blood-review-client/screenshots/`
  (floors, wall, ceiling, edges, the three ages, the eight formerly bloodless kinds, a kill).
- No sound yet for a landing drop.

## History

- 2026-11-10: core-loop Track 6 built the `blood_stain` block (4 mL on the struck face, wet, tacky, dry).
- 2026-11-11: round two P5 built the stain run (a plant strand run along a wet stain) and Along the Red.
- 2026-11-12: the strand forms but the lash were taken off every memory; the kits and the stain run stayed for tests
  (CQ-25 open).
- 2026-12-06: the owner approved the ground-blood design; stage 1 (pools) built: the stain block, the jet, spray, plant
  and brand kits, the stain run and their sounds, renderer parts and tests retired (`PacketHandler.PROTOCOL_VERSION` 79,
  since the retired strand forms and accents were sent by position); six blood profiles changed; the kill shift follows
  the profiles.
- 2026-12-06: stage 2 built: the waking engine, the recoil, the Flammeus ladder (turn, spurt, burst and napalm),
  `hemomancy:woken_blood`, Along the Red granted on the first wake, the Ground Blood and Woken Flammeus pages, the
  Mnemonist's `strands.sympathy` branch, the stale stain text rewritten (old lines in
  `removed_assets/2026-12-06-ground-blood/stage2/`); `PacketHandler.PROTOCOL_VERSION` 80.
- 2026-12-07: stage 3 built: the shared hooks (`WokenForce`, `TurnedHost`, `BloodPools.turnedCovers`), then the Animus,
  Ferric, Mortem, Congeatio, Ductilis, Lux and Tenebris ladders with their looks, 21 sound events, seven Liber pages
  and review scenes; `PacketHandler.PROTOCOL_VERSION` 81.
