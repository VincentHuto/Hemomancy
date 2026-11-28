# The blood moveset, stage 3: Ductilis

Status: **school design, 2026-11-26, revised after critique the same day.** Written to the framework in
[2026-11-26-blood-moveset-stage3-families-design.md](2026-11-26-blood-moveset-stage3-families-design.md), built without a
per-school approval gate on the owner's standing instruction. Every line is the writer's call and every number a first
value; each is recorded as a builder's call in `docs/OPEN_QUESTIONS.md` when built. Facts about the code are from
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/ductilis.md`.

**What the school is.** Ductilis is nerve and current. It puts charge into bodies and lets that charge travel. Its
two states are Disrupted (10 ticks: use, channels and fuses are interrupted; synced to trackers through
`SyncSchoolCombatS2CPacket`) and the Conductive Mark (the next Ductilis, Lux or Ferric hit arcs 2 to up to three enemies
within 5, once per 15 ticks per body). Conduction carries it through water, iron and owned Ferric relays. Today nothing
spends either state.

**The loop this design builds.** Charge is laid, carried and spent:

| Slot | What it does to the charge |
|---|---|
| `LIGHT` the arc tap | lays Disrupted; a second tap on the same body closes the circuit and lays a short Conductive Mark |
| `GUARD` the sheath | whoever strikes it, in melee or by a shot, is Disrupted and marked |
| `MOVE` the signal run | carries the caster bodily along the charge, through each charged body and out past it, up to three nodes, **spending** each mark it arcs (the school's first spender) |
| `HEAVY` families | the Current arcs from whatever body is under the aim to the charged bodies round it and charges them in turn, and its Storm prefers marked hops; the Command's puppet marks what it hits; the Stare holds a body Disrupted for a capped time |

So a Ductilis fight is tap-tap (mark), ride the marks in (spend, arc), sweep the current across the crowd you have
charged, release the storm. No other school lays its state with a cone tap, marks its strikers from any side, travels
by running through a chain of its own state, or holds a current whose strength is the number of charged bodies it
links.

## 1. Homes

Fifteen manipulations in the survey, plus one new. All sixteen:

| # | Memory | Rank (D) | Home after stage 3 |
|---|---|---|---|
| 1 | `synaptic_jolt` | Humilis (0) | **School `LIGHT`** (the arc tap, its kit `light()`); **baseline of the Current family** (the hold); its conductor half stays tool work (stage 2, unasked) |
| 2 | `activation_potential` | Mediocritas (1) | Current family: **the accent** (form L2) |
| 3 | `synaptic_storm` | Perfectus (6) | Current family: **full-charge release** (form L4) |
| 4 | `sanguine_ward` | Mediocritas (1) | **School `GUARD`** (the sheath); R cast kept for its pin |
| 5 | `saltatory_conduction` | Summa (3) | **School `MOVE`** (the signal run), new; R cast kept for its pin |
| 6 | `deadly_gaze` | Humilis (0) | **Heavy family of one** (the stare: hold, release, full release) |
| 7 | `hematic_rebuke` | Mediocritas (1) | **Baseline of the Command family**: quick release |
| 8 | `sanguine_marionette` | Humilis (0) | Command family: **the hold** (form L2) |
| 9 | `hematic_impressment` | Summa (3) | Command family: **the accent** (form L3) |
| 10 | `conductive_mark` | Mediocritas (1) | Auxiliary pin (CQ-23 A keeps it R-only): the long mark (240 t, Glowing, 14 × reach), against the tap circuit's 80 t at 7 × reach and once per body per 40 t |
| 11 | `hemolymphal_pulse` | Humilis (0) | Auxiliary pin (sense) |
| 12 | `living_circuit` | Magister (5) | Auxiliary pin (buff channel) |
| 13 | `thread_ripper` | Summa (3) | Auxiliary pin; the Ringmaster's gift, on `MovesetLoomCoverageTest`'s documented list |
| 14 | `sovereign_instinct` | Magister (5) | Passive, toggled through its pin as today |
| 15 | `axonal_transduction` | Perfectus (6) | Passive world travel on placed nerve networks, as today |
| 16 | `conjure_crossbow` | Mediocritas (1) | Weapon form, a Ductilis ring entry; its `GUARD` is the sheath (the Living Crossbow has no sneak-use) and its `MOVE` the signal run. Price ruled in §5 |

Count, re-checked against the survey's fifteen headings (`deadly_gaze`, `hematic_rebuke`, `hematic_impressment`,
`sanguine_marionette`, `activation_potential`, `synaptic_jolt`, `conductive_mark`, `sanguine_ward`, `hemolymphal_pulse`,
`conjure_crossbow`, `sovereign_instinct`, `axonal_transduction`, `synaptic_storm`, `living_circuit`, `thread_ripper`):
rows 1 to 4 and 6 to 16 are those fifteen, each once; row 5 is the new one. Nothing is left without a way to reach it.

Moveset row in the Reliquary's Ductilis drawer: Synaptic Jolt (D0), Sanguine Ward (D1), Saltatory Conduction (D3). All
three meet the framework's targets (`LIGHT` by D1, `GUARD` and `MOVE` by D3), and all three are woven from Overworld
catalysts (§4), so D3 is reachable in fact, not only on paper.

## 2. School moves

Registered in `ManipulationInit` with `Moveset.registerSchool(DUCTILIS, slot, owner)`; each owner supplies the move
through its own kit. `synaptic_jolt` has a `HEAVY`, so it stays `RING`; `sanguine_ward` and `saltatory_conduction` have
none, so they are `SCHOOL` and take no slot.

### 2.1 `LIGHT`: the arc tap (`synaptic_jolt`, Humilis, D0)

**Input.** Left click in the weapon grip, nothing held, with any Ductilis family active (or the Current family itself).

**What happens.** `SynapticArcLight implements LightStrike`, rules in the pure `SynapticArcRules`. `wants` is true
whenever `synaptic_jolt` is known and a Ductilis family is active; it never looks at cooldown or blood, so the client's
swing and the server agree.

| Tick | Step |
|---|---|
| 0 | Server picks the body: `ManipulationCombatHelper.cone(player, eye, look, 7 × reach, 0.72)`, nearest that `canHarm` and `visible` allow. |
| 0 | Pays 8 mL through `synaptic_jolt` on the Sculpting pulse path (`tryPerformVerbPulse`), then `ConductionManager.claimHit`. |
| 0 | 1.5 × mastery magic damage inside `SchoolDamage.cast` (lays Disrupted 10 t), the HutosLib bolt (`DuctilisLightningEffects.synapticJolt`), `NERVE_HIT` at the body, `energizeTouching`. |
| 0 | **Circuit:** if the same body took this caster's previous arc tap within 20 ticks, the hit is 2.5 × mastery instead and `SchoolHitHelper.markConductive(body, 80)` with the `MARK` cue, unless that body was circuit-marked by this caster in the last 40 ticks (session map). On an already marked body the hit fires the conductive arc by the existing rule. |
| 0 to 12 | Cooldown 12 ticks (session map, `TransientServerStateEvents`). Tap, wait a beat, tap: the second lands at 12 to 20 ticks, an ordinary tap-tap. |

**Price and Temper.** 8 mL a tap; a tap burns no Temper, as a lash tap (NQ-04-8). Dry Temper costs more blood and the
damage lands at `workScale`. The tap is the setup: 2.5 dmg/s at 13 mL/s, under the plain whip (4.5 / 8 mL / 12 t) for
raw damage, paid back by the mark. The Current's hold, swept over a charged crowd, is the damage (§3.1).

**Fails gracefully.** `strike` returns true, so the plain whip never fires in its place, in every case below:
- On cooldown or short of blood: the click is swallowed, unpaid; short blood shows the usual "short" action-bar line.
- No body in the cone: the aimed conductor within 7 (`SynapticLiveSculpting.conductor`) is energized for the same 8 mL.
- Nothing at all: a free, unpaid fizzle bolt to the cone's end.

A boss takes the hit and the mark but never Disrupted (`SchoolStates` immunity).

**Not a recolour.** The whip, Searing and Gloam taps are strands thrown down the crosshair; the Ferric seed is a stuck
needle and Mortem's a cut. The arc tap picks the nearest body in a wide cone, hits lighter, and its point is the second
tap that marks.

### 2.2 `GUARD`: the sheath (`sanguine_ward`, Mediocritas, D1)

**Input.** Sneak and hold right click in the weapon grip with a Ductilis family active, or the Living Crossbow out.

**What happens.** `SanguineSheathSculpting implements VerbSculpting` (kit `guard("sanguine_ward", Sculptings::sanguineSheath)`),
claims any aim (`AIR` included), `holdsChannel` true, cadence 20 (the R cast's `PULSE_TICKS`), `movement` 0.6.

| Tick | Step |
|---|---|
| 0 | First pulse: `ManipulationReactiveEvents.refreshSanguineWard` (one pool shared with the R cast: fresh 6, or the old pool resumed within 100 t of a lapse). Refused while `sanguine_ward` is on its 20 t stop cooldown: the plain block answers the hold instead. The `WARD` lattice rises. |
| every 20 | Pulse paid: +1 to the pool (cap 6), lapse pushed 25 t on, as the R cast's pulse. |
| any hit | The pool takes the damage **from every side** (melee, projectile, area), where it does today: `onIncomingDamage`, before armour. While the sheath is held each point absorbed costs 4 mL through `BloodAccounting.payUpkeep` with `SanguineSheathSculpting.SOURCE` (no Temper); the pool absorbs only the points that could be paid. The striker is jolted and Disrupted, as today, and while the sheath is held marked for 160 t: the direct striker in melee, or the owner of an absorbed projectile within 24 blocks that `canHarm` allows. A boss striker gets the mark only. |
| release | The pool keeps its last 25 t as the R cast's does, then lapses into the resume window; `sanguine_ward`'s 20 t stop cooldown starts. |

**Price and Temper.** The first pulse of a fresh pool pays the R cast's 40 mL; a resumed pool or a later pulse pays
10 mL, so 10 mL/s upkeep, the up-to-25 band, 1 Temper a second. On top, 4 mL per point absorbed, the plain block's own
rate. Dry Temper: dearer blood, the refill lands at `workScale`.

**Fails gracefully.** A pulse that cannot be paid lowers the sheath; the plain block (`GuardService`) stands in for the
same hold (BM-2), and the pool already up absorbs until it lapses. Order on a hit is fixed: the pool first (incoming
event), then `GuardService.block` on what is left (its `DamageStages.defenders` entry, after armour). Hematic Riposte's
window never opens under the sheath.

**Against the plain block.** The block takes half of frontal hits at 4 mL a point plus 2 mL/s, at pace 0.5. The sheath
takes all of a hit from any side at the same 4 mL a point plus 10 mL/s, at pace 0.6, but only up to a 6-point pool that
refills one point a second, and only once the D1 memory is woven. It buys coverage and retaliation, not cheaper points.

**Not a recolour.** The plain block halves frontal hits; the two Ramparts are placed walls; Flammeus's cautery stores
and vents, Lux's pane returns and reduces nothing, Mortem's debt defers, Tenebris's veil negates by absence. The sheath
is a finite pool round the whole body that turns contact into the school's state.

### 2.3 `MOVE`: the signal run (`saltatory_conduction`, new, Summa, D3)

**Input.** The movement key press (Left Control) in the weapon grip with a Ductilis family active, or the Living
Crossbow out. It replaces the **press** only; the hold stays plain blood (cling, tendon).

**The idea.** The caster becomes the signal and rides the nerve. The press does not move the caster to a place: it
carries the caster's body, fast and airborne, along a line through the charged bodies, striking each one on contact and
running out past it. Nothing teleports; every tick of the run is the body moving through the space between.

**The node** (`SaltatoryRules.node`, pure, from synced state):

1. Bodies within 12 × reach that carry charge: Disrupted (school-combat state, synced) or the Conductive Mark (mirrored
   into the synced school-combat tag, §7), not already passed in this chain. The server also requires `canHarm`.
2. Inside a cone of dot ≥ 0.94 round the look, with an unblocked eye-to-eye line, measured from where the caster is now
   (on the ground, or mid-run).
3. Best dot wins; a tie goes to the nearer.

**The leg** (`SaltatoryRules.leg`, pure): from the caster's chest to the node N's chest, a shallow arc whose midpoint
rises 0.15 × the distance (at most 1.5 blocks), then an **overrun** of 2.5 blocks straight on past N along the arrival
direction, flattened to level unless N is in the air. The whole leg is swept for the player's box at half-block steps
(`level.noCollision`) at the press; entities do not block it, so the caster passes through N's space.

**What happens.** `SaltatoryRun implements MoveStrike`. The run is a chain of legs; the charged bodies are the path.

| Tick | Step |
|---|---|
| 0 | `press` refuses (returns false, the plain rush answers) while `SaltatoryRules.mayRun` is false: a passenger, sleeping, gliding on an elytra, or in Axonal travel (`AxonalTransductionManager.isTraveling`). |
| 0 | `press` finds N and its leg; refuses if the swept leg is blocked before N (a blocked overrun is only cut short, below). Pays (30 mL for the first leg, 15 mL for each later one) through `saltatory_conduction`. The `SALTATORY_STEP` cue starts on the caster, carrying the leg's points. |
| 1 to contact | **Carried.** Each tick the run sets the caster's velocity toward the next point of the leg at 1.4 blocks a tick (about 8 ticks for 12 blocks), gravity off, fall distance reset, the remaining arc re-aimed at N's current chest so a moving body is still met. Vanilla collision moves the body; entity pushes are overwritten by the next tick's velocity. The look is the player's own throughout. |
| contact | When the caster's box comes within 0.8 of N's box, or passes the point of the leg level with N: a 2 × mastery × `workScale` Ductilis hit on N (lays Disrupted) and a short knock **along the run's direction**, 0.4, so the body is shoved aside by what went through it. On a marked N the hit fires the conductive arc by the existing rule; **if the arc fired, the mark is removed: spent.** If N's 15-tick arc clock held it back, the mark stays. |
| overrun | The caster keeps going 2.5 blocks past N, then is let go with 0.45 of the run's speed along its direction, so the body lands carrying motion, not stopped dead. A wall in the overrun ends the leg where the box stops. |
| 0 to 12 after contact | **The next node:** a press inside 12 ticks of a contact (during the overrun included) starts the next leg from wherever the caster is that tick, the node found from there, every passed body excluded. The overrun in progress is cut and the new leg bends straight out of it. Three nodes in all. The chain lives in a session map in `SaltatoryRules`, read inside `press`, cleared through `TransientServerStateEvents`. |
| end | The chain ends at the third contact's overrun, when the 12-tick window lapses, or on a press that finds no next node (that press is the plain rush: run, run, rush out). The 30-tick cooldown starts then, shared with the R cast. |

A leg that has not made contact within 14 ticks (N fled behind cover, or the caster was stopped by a block) ends
without a strike; it was paid, and the chain window opens from where the caster is. If N dies before contact, the leg
runs on to N's last position and out, striking nothing.

**Prediction.** `MoveStrike.predict` gains a result: whether the school claims the press (default true, today's
behaviour for every other school). `SaltatoryRun.predict` runs `SaltatoryRules.node` and `leg` on the synced charge
alone (the client cannot run `canHarm`) plus the client's own mirror of the cooldown and chain window. Finding no node,
it returns false, and `MovesetMoveInput` predicts the plain rush locally and sends `predicted` true. Finding one, it
returns true and the client carries its own player along the same leg each tick through `MoveStrike.predictTick` (the
per-tick prediction the Lux design adds for the Wake glide; one change serves both, whichever batch lands first), so the
run moves at once and smoothly. The server runs the same rules on its own record and sends motion (`hurtMarked`) only
when its result differs: a press it refuses (it sends the rush when `predicted` was false, a stop otherwise), a node the
client missed (it sends the leg's first velocity), or a caster more than one block off its leg (a correction).

**Price and Temper.** Each leg is one pulse of a 60 mL/s Sculpting: the top band, about 3 Temper a leg. A full chain
is 60 mL. Dry Temper costs more blood and softens only the contact hits; a leg is never shortened for want of Temper.

**Fails gracefully.** No charged body in the cone, a blocked leg, no line of sight, another level, mounted, sleeping,
on an elytra or travelling a nerve: `press` returns false and the plain rush answers the same press. Short blood:
nothing moves, the short line shows, the chain ends. No block is placed or broken, so protected ground does not apply;
the body moves by vanilla collision, so no wall is crossed. Not flight: no `FlightArbiter` grant, `mayfly` untouched; a
leg lasts at most 14 ticks and gravity returns at its end.

**Not a recolour.** Umbral Step (Tenebris's shade step) is a blink: the caster leaves one place and appears in another,
in dark, and its cross-up lands behind a body that was never touched. The signal run never leaves space: the caster is
seen crossing every block of the way, goes *through* the charged body, strikes it on the way, shoves it aside and comes
out past it, and the body's charge is what drew the line. It cannot reach an unmarked body or a dark floor, and it
cannot cross a wall the way a blink can. The rush is an impulse in the input direction, the tendon a pull to a face,
Ferric's recoil a push off a face, Congeatio's course a slide on laid ice, Flammeus's updraft vertical, Lux's Wake a
held drift through open air, Mortem's gravewalk underground. Only the signal run is aimed at bodies, carried along a
path they make, and does its damage by passing through them.

## 3. Heavy families

Each family is one loadout entry. Its forms are cast through their own registry entries' cast paths
(`tryPerformAction`, the Blood Shot precedent), so price, cooldown, Temper and practice stay each form's own. Each
Sculpting names its forms only through a `Forms` record set from `ManipulationInit`. No family uses a chosen variant:
each form already has a gesture of its own, so the fan's variant choice is left empty for Ductilis.

### 3.1 The Current (`synaptic_jolt`: Activation Potential L2, Synaptic Storm L4)

`SynapticCurrentSculpting` replaces the creature half of `SynapticLiveSculpting` as the kit heavy (the conductor half is
untouched). Claims any aim, cadence 10, reach `HeldSkills.reach`, `takesAccent` true. **`holdsChannel` false and no
lock:** the current goes wherever the aim goes, pulse by pulse, and the player steers it across a crowd. The hold's
charge counts ticks from its first paid pulse whatever it strikes.

**A pulse, step by step** (`SynapticCurrentRules`, pure; the server picks bodies through `ManipulationCombatHelper`):

1. **The root.** The body under the aim: `cone(player, eye, look, 7 × reach, 0.94)`, nearest that `canHarm` and
   `visible` allow. Re-picked every pulse. No root: the pulse only builds charge, 10 mL.
2. **The links.** Up to three bodies within 5 blocks of the root, in line of sight from the root, that `canHarm`
   allows and that are **charged**: Disrupted, Conductive-marked, or **live**, meaning this caster's current struck
   them within the last 20 ticks (a per-caster session map in `SynapticCurrentRules`, cleared through
   `TransientServerStateEvents`). Nearest first. An uncharged body beside the root is never linked.
3. **The strike.** With n links (0 to 3): the root takes (1.5 + 0.5 × n) × mastery, each link 1 × mastery, all as
   Ductilis hits inside `SchoolDamage.cast` (so every struck body is Disrupted 10 t and becomes live), with
   `energizeTouching` on the root. The pulse is one attack root, so a marked body in it fires the Conductive Mark's
   arc at most once (the existing once-per-root rule); the current reads marks and never spends them (the run does).
4. **The price.** 15 mL plus 5 mL a link, through `synaptic_jolt` on the Sculpting pulse path.

So the current travels: a body it links this pulse is live for the next two, and if the player swings the aim onto
it, it becomes the root and links onward to the charged bodies round *it*. Charge laid by the tap, the sheath, the
puppet or the stare is the road; the current both runs along it and lengthens it.

| Gesture | Form | What it does |
|---|---|---|
| The hold | `synaptic_jolt` | The pulse above, every 10 ticks, wherever the aim is. The `LIGHTNING_CHARGE` cue on the arm grows with the charge; the web is drawn by `SynapticCurrentGeometry` (§6.2). |
| The accent | `activation_potential` | Grounds the charge round the caster: the nova at strength `min(1, charge / 30)`, refused below 0.5 (CB-6, nothing paid). Ends the hold. Its own 200 mL and 30-tick cooldown. |
| Full-charge release | `synaptic_storm` | Released at 30 ticks or more: the chain at charge `min(1, charge / 60)`, from the last pulse's root (or the aimed body if none); hops prefer marked bodies (existing rule). Its own 490 mL and 100-tick cooldown. |
| Quick release | none | Ends the hold; the first pulse has already struck. |

Why: the tap marks, the run spends, the current spreads. On one bare body the current is weak (3 dmg/s at 30 mL/s,
barely over the tap); across a charged knot it is the school's damage (root 3 and three links at 1, 12 dmg/s spread
over four bodies, at 60 mL/s), and only if the player has laid charge first and keeps the aim on the knot. Its
strength is a count of bodies the player can see linked, never a hidden counter on one body. Activation Potential and
the Storm are both charged casts already, so the player spends the built charge locally (accent) or along the chain
(release). A form not unlocked or on cooldown makes its gesture a plain end of the hold. Temper: the hold 1 a second
with no root or no links, 1.5 with one or two links, 2 with three; the forms burn their rank's R-cast Temper (3.5 and
8).

**Not a recolour.** Mortem's draw is a tether latched on one body and kept there while the aim wanders; it drinks,
heals the caster, and scales with afflictions counted on that one body. Its communion variant forks the drink from
that fixed root. The current has no tether and no latch: its root is whatever is under the aim each pulse, it heals
nothing, it scales with how many *other* charged bodies stand round the root, and it lays the school's state on
every body it links, so it makes more road as it runs. The Conductive Mark's arc is a passive payoff that jumps to any
enemy near a marked body once per 15 ticks; the current jumps only along charge, every pulse, under the player's aim.
The Storm is one released chain of hops; the current is a held web re-strung each pulse.

### 3.2 The Command (`hematic_rebuke`: Sanguine Marionette L2, Hematic Impressment L3)

`NerveCommandSculpting`: claims any aim, `holdsChannel` true, cadence 5, `takesAccent` true, the reading itself free
(`bloodPerPulse` 0). At press, the first Mob on a 24-block ray that `HematicCommandRules.canCommand` and `canHarm` allow
is **read** (locked; a calm `NERVE_COMMAND` impulse at its nape).

| Gesture | Form | What it does |
|---|---|---|
| Quick release (under 10 t) | `hematic_rebuke` | Rebuke on the read body (flees 160 t). 225 mL, 100-tick cooldown. |
| The hold (from 10 t) | `sanguine_marionette` | If the read body is within 16 and `availableForMarionette`, it becomes the puppet: re-aimed every 5 t from the aim, 160 t at most, kept within 16 (as today). Marionette's entry pays its 50 mL once per 20 t of puppet hold, as its own channel does. If the read body cannot become a puppet at 10 t, the hold waits and its release is Rebuke. Release of a puppet hold ends it (120-tick cooldown). |
| Puppet hits | none | Each hit the puppet lands on its ordered enemy marks that enemy (`SchoolHitHelper.markConductive`, 80 t), from a reader entry in `DamageStages.consumers`: the puppet spreads charge for the run, the current and the Storm. |
| The accent | `hematic_impressment` | Seals the puppet: Impressment on **the puppet**, not the aim (an overload `HematicCommandManip.castOn(player, target)`), 15 to 30 s. Ends the hold. 500 mL, 200-tick cooldown. Before a puppet exists the accent is refused, unpaid. |

Fails gracefully: no read body, nothing is paid at release. Marionette not unlocked: a hold of any length releases into
Rebuke. A boss or a body over 80 max health is never read (`canCommand`), so the hold claims air and pays nothing.
Not a recolour: no other family turns a creature; Blood Binding holds a body in place, the Command gives it orders.

### 3.3 The Stare (`deadly_gaze`, family of one)

`DeadlyGazeSculpting` re-shapes the charged R cast into a heavy. Claims any aim, `holdsChannel` true, cadence 10, no
accent. The charge is free; the cast on release is Deadly Gaze's own (100 mL, 20-tick cooldown). Hold caps live in a
pure `DeadlyGazeStareRules`, its per-body clocks in a session map cleared through `TransientServerStateEvents`.

| Gesture | What it does |
|---|---|
| The hold | Charge 0 to 1 over 40 ticks (the `GAZE_CHARGE` eye). From half charge the first harmable body on the 12 + 20 × charge ray is **stared down**: its navigation stops and it is Disrupted each pulse, 5 mL a pulse (0.5 Temper a second). The stall lasts 60 t on a mob and 20 t on a player, then that body cannot be stared for 40 t (the charge keeps building). A boss is not stalled and pays nothing. |
| Release, half charge or more | The gaze cast at that charge: the lift (0.25 + 0.75 × charge), `GAZE_GRIP`. |
| Full-charge release | The lift, then the slam 12 ticks later, 6 × mastery (as today). |
| Quick release (under half) | Fizzles before payment (CB-6). |

Why the stare: it holds a skeleton's draw or a caster's channel while the player lines up, and a stared body carries
Disrupted, so the signal run can ride to it and the current can link it. The caps match Paralysis's (20 t on players, 60 t on mobs, then immunity), so
the school's control stays bounded. Not a recolour: Glacial Grasp's hand holds a body where it stands and squeezes for
damage on the accent; the Stare stops a body's will, does no damage while held, and its payoff is a lift and a delayed
slam on release.

## 4. New manipulations

One: `saltatory_conduction`, **Saltatory Conduction**. The nerve's own word for a signal that leaps node to node along
myelin. It fills the Summa rung, where Ductilis has only Impressment to weave (Thread Ripper has no recipe).

| Field | Value |
|---|---|
| Class | `common/manipulation/ductilis/SaltatoryConductionManip.java` |
| Registry | `new SaltatoryConductionManip("saltatory_conduction", 30, 20, 0, QUICK, SUMMA, DUCTILIS, LEGS)` |
| Setters | `setSecondaryTend(ANIMUS)`, `setCooldownTicks(30)`, `setKit(() -> MovesetKit.of().move(SaltatoryRun::new).build())`, `setDrudgeAction(DRUDGE_UNSUPPORTED, "manipulation.hemomancy.saltatory_conduction.drudge")`; no entity cast |
| School | `Moveset.registerSchool(DUCTILIS, MOVE, saltatory_conduction)`; role `SCHOOL` |
| R cast | One leg of the run through the pin (the same carried motion, contact and overrun), with or without the Staff, sharing the 30-tick cooldown; the pin does not chain |
| Degree | 3 (Summa); base Loom |
| Loom recipe | `memory_saltatory_conduction.json`: catalysts `minecraft:rabbit_foot`, `hemomancy:sinew_cord` (both Overworld: a rabbit drop and a craft); enzymes Ductilis 2, Animus 1; blood 250. Impressment's Ductilis 2 / Animus 1 takes `minecraft:lead` alone, so the signature is new under `MemoryWeavingRecipeResourceShapeTest`. Myelin, an End block, is left for a D6+ memory |
| Memory item | `ItemInit.registerBloodMemoryItem("memory_saltatory_conduction", ManipulationInit.saltatory_conduction)` |
| Tree | `register("saltatory_conduction", 1185, 225, "synaptic_jolt", "conductive_mark")` |
| Loom echo | `DuctilisEchoCasts.register("saltatory_conduction", ...)`: the run's ridden path across the Loom |
| Vesper | `excluded("saltatory_conduction", "a player's movement key")` |
| Sound | `manipulation.saltatory_conduction.cast` in `ManipulationCastSounds.CAST_EVENTS` and `PLAYER_CASTS`, aliased first to a quiet, high-pitched vanilla thunder; a real file later from Game Audio Pro (no bell, brass or copper) with its `SOUND_CREDITS.md` row |
| Liber line | `neurotic.json`: "Saltatory Conduction (QUICK): with a Neurotic memory active, the movement key carries you as a signal along your charge, through each charged body and out past it, and the charge leaves each one as you pass." |
| Lang | name, `.desc`, `item.hemomancy.memory_saltatory_conduction`, `.moveset.move`, `.drudge`, two Mnemonist inquiry lines and their JSON |

Lang of the changed moves: `synaptic_jolt.moveset.light` (new), `.moveset.heavy` (rewritten for the Current),
`sanguine_ward.moveset.guard`, `deadly_gaze.moveset.heavy`, `hematic_rebuke.moveset.heavy`.

## 5. Re-ranks, merges, retirements

- **No re-ranks.** Every slot owner meets its Degree target as it stands. Sanguine Marionette stays Humilis below its
  Mediocritas baseline: the form gate already holds it to Degree 1 at level 2, and moving it would change a woven
  memory's engram for no player-facing gain.
- **No merges, no retirements.**
- **Re-shapes:** Synaptic Jolt's creature half becomes the Current (new class: unlocked, re-rooted on the aim each
  pulse, linking charged bodies); Deadly Gaze, Hematic
  Rebuke and Sanguine Ward gain kits; nothing is cut.
- **Conjure Crossbow's price:** the code's 0 stands (the form is a reshape; the crossbow pays 50 mL a bolt). The
  reference's "250 hot-swap" line in `HEMOMANCY_REFERENCE.md` §8.2 is corrected to match. A builder's call.
- **Tidy, with the batch:** `SovereignInstinctManip` moves from `animus/` to `ductilis/`, and `SanguineMarionetteRules`
  from `common/manipulation/` to `ductilis/` (the constraint that a school's code stays in its package); the unused
  imports and no-op line the survey lists in `SynapticJoltManip`, `ConductiveMarkManip` and `LivingCircuitManip` go.

## 6. Looks

All three new geometry classes are `final`, package-private, static-only, in `client/render/world/`, hooked into
`ManipulationVisualRenderer` before the shared tiers, drawn on Ductilis's `FerricDuctilisRenderTypes.NERVES` material
(shapes `LINE` 0, `GLOW` 1, `CRACKLE` 2, `SPARK` 3), with the two accents only (pale core `0xFFD2C4`, clot `0x7A1020`) over
the nerve tint. Timing lives in pure rules classes in `common/manipulation/ductilis/`. No rings, no funnels, no vanilla
particles; HutosLib bolts are the only accent.

### 6.1 `SaltatoryStepGeometry` (form `SALTATORY_STEP`, a path being ridden, one cue per leg)

Not an origin and an arrival: the cue carries the leg's points (start, the arc, N, the overrun's end) and the caster's
entity id, and the geometry draws the path **as the caster rides it**, its head always on the caster's live position.
Rules: `SaltatoryTrailRules` (node spacing 1.4 blocks along the leg, phase constants, seeded sway from `CueSeed.of`).

| Layer, back to front | What |
|---|---|
| Road ahead | The leg's nodes ahead of the caster as faint unlit `SPARK` pricks on N's arc and overrun (alpha 0.3): the player sees where the run goes. No line joins them yet |
| Sheath behind | Dark clot-coloured myelin segments laid node to node **behind** the caster as it passes each node, unlit, so the ridden part of the path is solid and the part ahead is not |
| Nodes | `SPARK` beads (the nodes of Ranvier) that flare as the caster's chest crosses them, then cool |
| The rider | Round the caster's body a tight cage of short `CRACKLE` filaments from feet to shoulders, streaming back along the run direction, and a hot pale core `SPARK` at the chest that **jumps** node to node a tick ahead of the body: the signal leaps, the body follows (the saltatory read). A translucent `GLOW` wake (alpha 0.25) one body-length behind, narrowing |
| Contact | At N: the existing `conductiveArc` bolts from N when the mark is spent; a split in the sheath where the body passed through N, closing behind it, with short `CRACKLE` sparks thrown out along the shove direction |

Timeline per leg: the road ahead appears at 0 and its nodes go out as they are passed; the rider cage lives while the
cue's caster is carried (contact up to 14 ticks); contact flare 0 to 5; the overrun's last node flares as the body is let
go; then the laid sheath frays over 8 ticks (widths grow, alpha falls, strands drift up). A chain leaves up to three
ridden paths joined end to end, fraying in sequence, a visible route through the fight. In first person: no rider cage
(the player is the rider), the road ahead drawn at full alpha as the aim cue, the core `SPARK` drawn just below the
crosshair, and a thin `CRACKLE` fringe at the screen's lower edge for the speed. The geometry never interpolates the
caster: it reads the caster's own rendered position, so prediction and correction are drawn as they happen.

### 6.2 `SynapticCurrentGeometry` (form `SYNAPTIC_WEB`, one cue per pulse with root and link ids)

The held current is a web re-strung each pulse, not one bolt and not a tether. Rules: `SynapticWebRules` (phase
constants, seeded branch offsets).

| Layer, back to front | What |
|---|---|
| Shell | A faint `GLOW` sheath (alpha 0.2) on the trunk only |
| Trunk | From the `CasterFrame` hand to the root: a crisp `LINE` with irregular kinks every 0.8 blocks, re-seeded each pulse, never a smooth curve and never a rope |
| Links | From the root to each link: a thinner `LINE` that forks once mid-span into two short `CRACKLE` branches that rejoin; thinner still for each extra link, so a three-link web reads as a star, not a bundle |
| Nodes | A `SPARK` bead on each struck body's chest, flaring on the strike; a live body (struck in the last 20 ticks) keeps a dim bead for the rest of its live time, so the player sees which bodies the next sweep can link |
| Ground | none: nothing at the feet, no ring |

Timeline per pulse: trunk strikes 0 to 1, links 1 to 2 (the current visibly travels outward from the root), strike flare
1 to 4, hold dim 4 to 8, fray 8 to 10 so the next pulse re-strings a clean web. Widths stay fine (no thick strands; the
owner's "spaghetti" ruling), brightness carries the force. In first person the trunk starts below the crosshair.

### 6.3 `MarionetteTetherGeometry` (forms `MARIONETTE_TETHER`, `MARIONETTE_ORDER`)

The Command hold makes the tether focal, so it leaves the legacy path. Its silhouette is a puppeteer's control, not a
leash, so it never reads as Impressment's nape leash and sigil (`NerveCommandGeometry`), which the accent hands over to.
Rules: `MarionetteTetherRules`.

| Layer | What |
|---|---|
| Cross-bar | A short `CRACKLE` bar floating above the `CasterFrame` hand, tilting with the aim |
| Strings | Four fine `LINE` strings with a faint `GLOW` shell, from the bar's ends to the puppet's two shoulders and two knees; slight catenary sag, seeded sway |
| Order | Each order snaps taut the strings that move the limbs toward the ordered face or enemy (a pale pulse runs down them, the others slacken); at an ordered face a nerve sprig pinned into the block flares and withers (replaces the ring and diamond markers); at an ordered enemy a crackle on its body |
| Joints | `SPARK` beads where each string meets its joint |

No nape anchor: the nape is left to Impressment's sigil. Timeline: emerge 0 to 4, held loop, order snap 0 to 6, release
fray 0 to 10 (strings part from the bar first). The Sheath, the Stare and the arc tap reuse their memories' built looks
(`SanguineWardGeometry`, `DeadlyGazeGeometry`, `NERVE_HIT` and `MARK`): same memory, same look. The Current keeps
`LIGHTNING_CHARGE` on the arm for its charge and draws its web with §6.2.

## 7. Build list

**Create** (under `src/main/java/com/vincenthuto/hemomancy/` unless named):

| File | What |
|---|---|
| `common/manipulation/ductilis/SynapticArcLight.java`, `SynapticArcRules.java` | the arc tap; pure circuit window, re-mark limit, cooldown |
| `common/manipulation/ductilis/SynapticCurrentSculpting.java`, `SynapticCurrentRules.java` | the Current; pure root cone, link rule (charged or live, 5 blocks, three at most), damage and price by link count, the live-body session map, charge to strength and gesture thresholds |
| `common/manipulation/ductilis/NerveCommandSculpting.java`, `NerveCommandGestures.java` | the Command; pure quick-release, hold, payment and accent thresholds |
| `common/manipulation/ductilis/DeadlyGazeSculpting.java`, `DeadlyGazeStareRules.java` | the Stare; pure stall caps and re-stare wait |
| `common/manipulation/ductilis/SanguineSheathSculpting.java` | the sheath and its `SOURCE` |
| `common/manipulation/ductilis/SaltatoryConductionManip.java`, `SaltatoryRun.java`, `SaltatoryRules.java` | the new memory; its `MoveStrike` (`press`, `predict`, `predictTick`, the server's per-tick carry); pure node search, leg (arc, overrun, swept box), per-tick velocity, contact test, shove, release speed, 14-tick leg limit, `mayRun` and chain |
| `common/manipulation/ductilis/SaltatoryTrailRules.java`, `SynapticWebRules.java`, `MarionetteTetherRules.java` | look timing |
| `client/render/world/SaltatoryStepGeometry.java`, `SynapticCurrentGeometry.java`, `MarionetteTetherGeometry.java` | §6 |
| `src/main/resources/data/hemomancy/recipe/memory_weaving/memory_saltatory_conduction.json` | recipe |
| `src/main/resources/assets/hemomancy/models/item/memory_saltatory_conduction.json`, `textures/item/memories/memory_saltatory_conduction_overlay.png` | memory item (overlay from a new `tools/model_export/ductilis_moveset_sprites.py`, Ductilis palette) |
| `src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_saltatory_conduction.json` | inquiry |

**Change:**

| File | Change |
|---|---|
| `common/init/ManipulationInit.java` | the new entry; kits for `synaptic_jolt` (light + heavy), `sanguine_ward`, `deadly_gaze`, `hematic_rebuke`; three `registerSchool` lines; the `Forms` for the Current and the Command |
| `common/manipulation/verb/Sculptings.java` | `synapticJoltCreature` returns the Current; new `sanguineSheath`, `deadlyGazeStare`, `nerveCommand` (each attached once) |
| `common/manipulation/moveset/MoveStrike.java`, `client/event/MovesetMoveInput.java` | `predict` returns whether the school claims (default true); the input predicts the plain rush when it does not; `predictTick(Player, int)` is run each client tick while a claimed press is still moving the player (the Lux design adds the same hook for the held latch; whichever batch lands first adds it, the other reuses it) |
| `common/manipulation/ductilis/HematicCommandManip.java`, `common/manipulation/HematicCommandManager.java` | `castOn(player, target)` for the accent; a lookup from a puppet to its caster for the hit reader |
| `common/damage/DamageStages.java` | one `consumers` entry: a puppet's landed hit marks its victim |
| `common/manipulation/ManipulationReactiveEvents.java` | in the existing `onIncomingDamage` absorb (it stays where it is, before armour): the sheath's per-point price, marking strikers and shooters while the sheath is held. No allow-list line changes in `DamageStageGuardrailTest` (its one `ManipulationReactiveEvents` line counts Last Rites and stays) |
| `common/damage/SchoolCombatState.java`, `SchoolCombatEvents.java` | mirror `conductive_mark` (added, expired, removed) into the synced tag as `conductiveUntil`; no payload change |
| `common/manipulation/ManipulationVisuals.java`, `client/render/world/ManipulationVisualRenderer.java` | `SALTATORY_STEP` (caster id, start, N, overrun end; the arc rebuilt from them by `SaltatoryRules.leg`) and `SYNAPTIC_WEB` (root and up to three link ids); the three hooks; the legacy marionette branch removed |
| `common/init/ItemInit.java`, `common/init/ManipulationTreeInit.java`, `client/render/tile/harbinger/crafting/echo/DuctilisEchoCasts.java`, `common/entity/boss/endgame/VesperManipulationCoverage.java`, `common/manipulation/ManipulationCastSounds.java` | §4 rows |
| `src/main/resources/assets/hemomancy/lang/en_us.json`, `assets/hemomancy/sounds.json`, `data/hemomancy/books/libersanguinium/manipulations/pages/neurotic.json` | keys, event, Liber line (and the Sanguine Ward, Deadly Gaze, Rebuke family and Synaptic Jolt sentences rewritten for their slots) |
| `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt` | regenerated with `HEMOMANCY_FROZEN_SNAPSHOT_OUT` |
| `src/gameTest/java/com/vincenthuto/hemomancy/gametest/MovesetTuningClient.java` | the Ductilis scene and shots |
| move `common/manipulation/animus/SovereignInstinctManip.java` and `common/manipulation/SanguineMarionetteRules.java` into `ductilis/` | §5; regenerate `source-text-impact-map.csv` |
| docs | `MANIPULATIONS_AND_CASTING.md` (counts 15 to 16, the Ductilis moveset), `HEMOMANCY_REFERENCE.md` §8.2 (moveset and the crossbow price), `wiki/Blood-Systems.md`, builder calls in `OPEN_QUESTIONS.md` |

**JUnit** (`src/test/java/com/vincenthuto/hemomancy/common/manipulation/ductilis/`):

| Test | Asserts |
|---|---|
| `SynapticArcRulesTest` | the second tap on one body within 20 t closes the circuit (2.5 ×, mark 80 t); a different body or 21 t does not; no re-mark of one body within 40 t; the 12-tick cooldown; tap 1.5 ×, 8 mL |
| `SynapticCurrentRulesTest` | root (1.5 + 0.5n) ×, links 1 × for n = 0 to 3; price 15 + 5n, 10 with no root; a body 5.1 from the root, an uncharged one, or a fourth charged one is not linked; live for 20 t after a strike and not at 21; the root is re-picked from the aim every pulse (no lock); accent strength `charge/30`, refused under 15 t; Storm only at 30 t or more, charge `charge/60`, from the last root |
| `NerveCommandGesturesTest` | release under 10 t is Rebuke; Marionette from 10 t only when available; without it, or with a read body that cannot be a puppet, any release is Rebuke; Marionette pays 50 mL per 20 t of puppet hold, not per order; an accent before the puppet is refused unpaid |
| `DeadlyGazeStareRulesTest` | stall 60 t on a mob, 20 t on a player, then 40 t with no stare |
| `SaltatoryRulesTest` | best dot wins, nearer on a tie; dot 0.93 refused; 12 × reach, not beyond; uncharged and passed bodies ignored; the leg's midpoint rise 0.15 × distance capped at 1.5, overrun 2.5 past N; per-tick speed 1.4 and never a step over 1.5 blocks; contact at 0.8 box gap or on passing N's level; shove 0.4 along the run; release at 0.45 of run speed; a leg ends unstruck at 14 t; `mayRun` false when a passenger, sleeping, on an elytra or travelling; leg prices 30 then 15; the chain closes at three contacts or a 13-tick gap |
| `SaltatoryTrailRulesTest`, `SynapticWebRulesTest`, `MarionetteTetherRulesTest` | phase boundaries, node count by leg length, nodes behind the rider laid and ahead unlit; web trunk before links, fray before the next pulse; four strings anchored at shoulders and knees, none at the nape |
| existing pins | `MemoryOverlayResourceTest`, `VesperManipulationCoverageTest`, `ManipulationTreeCoverageSourceTest`, `EchoCastCoverageTest`, `LangCoverageTest`, `MemoryWeavingRecipeResourceShapeTest`, `EngramRecipeSweepTest`, `MovesetLoomCoverageTest`, `SculptingGuardrailTest`, `MovesetGuardrailTest`, `LiberPageRegistrationGuardrailTest`, `ManipulationCastSoundsTest`, `DamageStageGuardrailTest` green |

**GameTests** (`src/gameTest/java/com/vincenthuto/hemomancy/gametest/DuctilisMovesetGameTests.java`, own templates, seeded,
`thenWaitUntil`):

| GameTest | Asserts |
|---|---|
| `arcTapWakesOnlyWhenSynapticJoltIsKnown` | unknown: plain whip; known: the arc, 8 mL paid by `synaptic_jolt` |
| `arcTapAnswersUnderDeadlyGaze` | Deadly Gaze active, Jolt known and unequipped: the tap is the arc |
| `secondArcTapLaysTheConductiveMark` | two taps 14 t apart: the husk carries the mark; one tap does not |
| `arcTapOnCooldownSwallowsTheClick` | a click 4 t after a tap: no whip fires, nothing is paid |
| `arcTapWithNothingAimedFizzlesUnpaid` | volume unchanged, the whip did not fire |
| `sheathAbsorbsFromBehindAndMarksTheStriker` | a husk striking the back loses damage to the pool and carries Disrupted and the mark; 4 mL per point paid; a skeleton variant marks the shooter |
| `drySheathLowersToThePlainBlock` | a pulse short of blood: `GuardService` guarding on the same hold |
| `crossbowFormTakesTheSheathAndTheRun` | Living Crossbow out: sneak-use raises the sheath, the key runs |
| `signalRunCarriesThroughAMarkedBody` | the caster's position sampled every tick moves at most 1.5 blocks a tick (never a teleport), passes the husk and ends 2 to 3 blocks beyond it; the husk struck once and shoved along the run; 30 mL paid by `saltatory_conduction` |
| `signalRunSpendsTheMarkWhenItArcs` | after contact the mark is gone and a second husk took the arc |
| `signalRunChainsAcrossThreeMarkedBodies` | three presses, each inside 12 t of the last contact: three contacts, three marks spent, 60 mL paid, a fourth press is the rush |
| `signalRunBendsOutOfTheOverrun` | the second press lands during the first overrun: the second leg starts from the caster's position that tick, no backtrack to the first husk |
| `signalRunReachesTheCommandsVictim` | a puppet hits a husk; the run passes through that husk |
| `signalRunWithNoChargedBodyIsThePlainRush` | rush velocity, nothing paid by `saltatory_conduction` |
| `signalRunRefusesABlockedLeg` | a wall between caster and husk: plain rush, nothing paid; a wall in the overrun: contact made, the body stops at the wall |
| `signalRunLetsGoAfterFourteenTicks` | a husk led behind cover mid-leg: no strike, gravity back, fall distance counted from the release |
| `signalRunNeedsDegreeThree` | Brazier refuses the memory at D2 (`RANK_TOO_LOW`) |
| `currentLinksChargedBodiesNearTheAim` | aim on one husk with three Disrupted husks within 5 and one bare husk: root takes 3, each charged husk 1, the bare husk nothing; 30 mL paid by `synaptic_jolt` |
| `currentAloneIsLight` | one bare husk, two pulses: 1.5 × mastery each, 15 mL each |
| `currentFollowsTheAim` | the aim swung from husk A to linked husk B between pulses: B is the root of the second pulse and links the live husks round it; nothing holds A |
| `currentAccentGroundsActivationPotential` | at level 2, 30 t held: the nova strikes two husks, the hold ends |
| `currentReleaseThrowsTheStormOnlyAtLevelFour` | level 3: release ends the hold; level 4: the chain strikes the marked husk first |
| `commandQuickReleaseRebukes`, `commandHoldSteersThePuppet`, `commandAccentImpressesThePuppet` | each form's effect on the read body, paid by its own entry; a 40 t puppet hold pays Marionette 100 mL |
| `stareStallsAndReleaseLifts`, `stareFullReleaseSlams`, `stareReleasesItsHoldAfterTheCap` | navigation stopped from half charge; lift height; slam damage 12 t later; the stall ends at 60 t on a mob and does not return for 40 t |

**Review shots** (`movesetTuningClient`, past the Accessibility screen, waiting on client conditions): the arc tap and a
closing circuit, first and third person; the sheath taking a hit from behind; a three-node signal run mid-leg (the rider
cage, the road ahead, the sheath laid behind), at contact and in the overrun, in first and third person, and from
`tools/review/review-onlooker.ps1` (an onlooker must see the body cross the space); the Current's web on a root with
three links, and the same web after the aim is swung to a linked body; the Current's charge and the Storm's release; the Command's strings and an order snap; the Stare at half charge; the Living Crossbow with the sheath up; the
Reliquary's Ductilis drawer with its moveset row (one socket dim at D2).

## Critique answered

All eleven blockers and should-fixes were right and are fixed in place (recipe §4; tap §2.1; Current §3.1; circuit
mark against the pin §1 row 10 and §2.1; sheath price §2.2; Command payment, refusals and puppet marks §3.2; chain step
§2.3; prediction §2.3 and §7; stare caps §3.3; strings §6.3). Notes taken: the shooter is marked (13); mounted, sleeping
and travelling refuse the step (14); the crossbow's 0 is ruled (15). Note 12 is answered differently: the ward's absorb
is not moved into `DamageStages` at all. It stays on the incoming event before armour, so the pool's worth is unchanged
for the R cast and the sheath alike, no allow-list line moves, and the order with `GuardService.block` (pool first, block
after armour) is stated in §2.2.

Cross-school read (2026-11-26): two Ductilis moves collided with other schools', and both were changed here. The
Current was a tether locked on one body that ramped by pulse count, the same shape as Mortem's draw; it is now unlocked
and re-rooted on the aim every pulse, arcs to the charged bodies round its root, lays Disrupted on them, and scales with
how many it links (§3.1, §6.2), so its strength is charge laid across a crowd, not time spent on one body; the accent
and the Storm stand. The signal step was a teleport beside a marked body, the same play as Tenebris's shade step; it is
now the signal run, a carried airborne run along the charge that passes through each body, strikes and shoves it,
spends its mark and runs out past it, three nodes chained by presses (§2.3, §6.1), gated on charge as before.
