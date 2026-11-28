# The blood moveset, stage 3: Mortem

Status: **school design, 2026-11-26, revised after critique the same day.** Written to the framework
[2026-11-26-blood-moveset-stage3-families-design.md](2026-11-26-blood-moveset-stage3-families-design.md), from the survey
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/mortem.md`. Nothing built. Every number is a first value; every call is
the writer's and is recorded as a builder's call in `docs/OPEN_QUESTIONS.md` when built. Paths are under
`src/main/java/com/vincenthuto/hemomancy/` unless they start with `src/`, `docs/` or `tools/`.

## 1. Homes

Mortem's state is **Necrosis** (heal x0.75, banks 25% of later direct damage up to 6, released on expiry) over a second
layer of **afflictions** (Necrosis, Blood Loss, Insatiable Hunger, Grave Debt, Wither, Poison). The school lays them,
lets the bank fill, then cashes the body in. The four slots follow that loop: the light **lays** (the reaping cut), the
heavy **reads and drinks** (the Hunger family's draw, with the school's spreader on its open accent), the guard
**pledges the caster's own body** and redeems it by harming the afflicted (Dead Pledge) and the movement **hides and opens a grave** (Gravewalk). The bursts
that cash a crowd stay on pins.

The survey counts **13** Mortem manipulations. All 13 have a home; two new ones join them (15 rows below).

| # | Manipulation | Rank, Degree | Home after stage 3 | Change |
|---|---|---|---|---|
| 1 | `hemorrhage` | Humilis, D0 | **School `LIGHT`** (the reaping cut); R cast pinnable | gains a kit light |
| 2 | `insatiable_hunger` | Humilis, D0 | **Heavy family baseline** (the Hunger): quick release = the bite, hold = the draw | gains a kit heavy; new family |
| 3 | `exsanguinate` | Mediocritas, D1 | Hunger family form, level 2: **the latched accent** (the wrench); R cast pinnable | becomes a form |
| 4 | `carrion_communion` | Magister, D5 | Hunger kit move it owns (not a form): **chosen variant of the hold** (the communion), wakes when Carrion is known; R channel pinnable; Absorption tool half keeps its own D5 gate | gains a kit move |
| 5 | `fruiting_contagion` | Summa, D3 | Hunger kit move it owns (not a form): **the open accent** (left click while holding, before a latch); R cast pinnable | gains a kit move |
| 6 | `grave_debt` | Mediocritas, D1 | Auxiliary pin (a quick mark) | none |
| 7 | `funeral_bell` | Perfectus, D6 | Auxiliary pin (a charged burst) | none |
| 8 | `blackhearted` | Magister, D5 | Passive, toggled from its pin | none |
| 9 | `bloom_of_rot` | Perfectus, D8 + trial | Saint gift, auxiliary pin | none (gate kept) |
| 10 | `conjure_sickle` | Perfectus, D6 (graft) | Weapon form on the ring; its `MOVE` is Gravewalk, its `GUARD` stays the sickle's own (sneak + use toggles mode) | none |
| 11 | `lignum_mortis` | Humilis, D0 | Tool (Projection, answers unasked); family baseline; R channel pinnable | none (R retirement is a separate cleanup) |
| 12 | `canopy_mortis` | Humilis, D0 | Tool, Lignum form L1 | none |
| 13 | `worked_lignum` | Mediocritas, D1 | Tool, Lignum form L3 | none |
| 14 | `dead_pledge` (new) | Summa, D3 | **School `GUARD`**; R cast pinnable | new |
| 15 | `gravewalk` (new) | Summa, D3 | **School `MOVE`** (press, and the hold while under); R cast pinnable | new |

Recount against the survey: its 13 (`conjure_sickle`, `hemorrhage`, `lignum_mortis`, `canopy_mortis`, `worked_lignum`,
`exsanguinate`, `insatiable_hunger`, `grave_debt`, `blackhearted`, `funeral_bell`, `carrion_communion`,
`fruiting_contagion`, `bloom_of_rot`) are rows 1 to 13, each once; rows 14 and 15 are new. Pins left to Mortem: Grave
Debt, Funeral Bell, Blackhearted's toggle and (at D8) Bloom of Rot. That is the four pins exactly, so a Mortem loadout
reaches every Mortem memory; every other Mortem memory has a slot, a gesture or a tool home.

Mortem school moves arrive with any active Mortem ring entry: the Hunger family, or the Living Sickle (`MOVE` only).

## 2. School moves

| Slot | Owner | Rank, Degree | Loom | Target |
|---|---|---|---|---|
| `LIGHT` | `hemorrhage` (existing) | Humilis, D0 | base | by D1: met |
| `GUARD` | `dead_pledge` (new) | Summa, D3 | base | by D3: met |
| `MOVE` | `gravewalk` (new) | Summa, D3 | base | by D3: met; fills Summa, where Mortem has only Fruiting Contagion |

Registered in `ManipulationInit` with `Moveset.registerSchool(MORTEM, LIGHT|GUARD|MOVE, ...)`; each supplies its move
through its own kit (`light`, `guard`, `move`). All three are role `SCHOOL`.

### 2.1 `LIGHT`: the reaping cut (Hemorrhage)

**Input.** Left click (tap) in the weapon grip, Hemorrhage known, a Mortem ring entry active. Class
`mortem/ReapingCutStrike implements LightStrike`.

| Tick | What happens |
|---|---|
| 0 | `wants` (both sides): weapon grip, Hemorrhage known, cut recovery over (client-predicted). `strike` (server): three swept segments from the Staff head, arcing 70 degrees across the look at 3.5 blocks, radius 0.6 (`ManipulationCombatHelper.swept`, `canHarm`). First two bodies along the arc are cut. |
| 0 | Each cut body: `target.invulnerableTime = 0` first (as `StrandHits.strike` and `FlareBeamSculpting` do, so cut 2 at tick 8 and Blood Loss's own 0.5 ticks never swallow it), then a **1.0 x mastery** direct Mortem hit (`ManipulationCombatHelper.hurt`, so it lays Necrosis and banks into it). Then, whether or not `hurt` returned true: +40 ticks Blood Loss (cap 200) on a blood-bearing body (`HemoEntityPredicates.NOBLOOD` false); Necrosis refreshed to at least 120 ticks. |
| 0 | **The reap.** The third cut on the same body within 30 ticks of the first also lays Wither I for 60 ticks; its count resets. Counts live in a session map (caster UUID to target id), cleared through `TransientServerStateEvents`. |
| 1 to 8 | Recovery: `wants` is false; the server refuses a strike faster than 8 ticks. |

- **Price.** 10 mL a cut through Hemorrhage's pulse path. A cut is one pulse at cadence 8: 25 mL/s, the 1-a-second
  band, so **0.4 Temper a cut**. A miss swings and costs nothing.
- **State.** Lays two afflictions a cut (Necrosis, Blood Loss) and a third on the reap (Wither). A three-cut string takes
  a body from 0 to 3 afflictions in about 1.2 seconds. It never spends the bank.
- **Graceful failure.** No body on the arc: the swing plays, nothing paid, `strike` still returns true (the tap never
  turns into the whip mid-string). Short of blood: the cut lands at 0.7 x damage and +25 ticks of Blood Loss (Temper
  never refuses; dry lands softer). Undead and other `NOBLOOD` bodies take the hit and the Necrosis, not the Blood Loss.
- **The R cast stays** (8-block nearest-enemy Blood Loss II and Necrosis for 240 ticks, 75 mL): the long-range opener on
  a pin.
- **Not a recolour.** The whip tap and the Searing and Gloam taps are strands at range with their own hit; Ferric's
  needle flick leaves a needle for its own moves to read. The cut is a short two-body sweep whose damage is almost all in
  what it leaves (Blood Loss stacking by the cut, Wither on the third).

### 2.2 `GUARD`: Dead Pledge (new)

**Words.** Mortem already has a "debt": **Grave Debt** is a mark the caster lays on an *enemy* (one of the six
afflictions `MortemAfflictions` counts), and Flammeus has **Phoenix Debt** (a death-save). Dead Pledge is the caster's
own body put up against the hits it takes, so its words are its own and never borrow from either: the state is **the
pledge**; points taken while the pledge is open are **pledged**; once it closes they are **owed** and **fall due**;
harming the afflicted **redeems** them. No player-facing text, HUD readout, Liber line, inquiry line, death message or
doc names the pledge a debt, a ledger, a creditor or a refund (those are Grave Debt's words), and none of Grave Debt's
text says pledge, owed-to-self or redeem. Internally the session class is `DeadPledgeTally` (the visual is a tally of
knots), not a ledger. `DeadPledgeWordingTest` holds both sides of the line.

**Input.** Sneak and hold use in the weapon grip with a Mortem ring entry active. A `VerbSculpting` kit guard
(`mortem/DeadPledgeSculpting`, `claims` true for any aim: it is a body move, so BM-2's stand-in never triggers) plus one
defender-stage entry, `DeadPledgeTally.defer`, placed **last** in `DamageStages.defenders`, so it defers what the
other defender reductions leave and every Hemomancy reaction ahead of it (Second Pulse, Silver Ward, the armour
reactions, Scars backlash) sees the hit as struck.

The pledge holds two counts: **pledged** (taken under the open pledge) and **owed** (from a pledge that has closed,
falling due). Both count against the one cap of 12; the HUD shows them as two fills of one cell, never one summed word.

| Tick | What happens |
|---|---|
| 0 | The pledge opens (max 80 ticks). Walk pace 0.75 (`movement`). `holdsChannel` true; `takesAccent` false. |
| any | **A hit lands.** Unless excluded (below): deferred = min(amount, 12 - pledged - owed). The event's amount drops by `deferred`; `pledged += deferred`. The excess over the cap lands now. If the striker is a living body within 4 blocks (direct, not a projectile), it gets **Necrosis 80 ticks**: the striker is the collateral. |
| every 10 | Pulse through Dead Pledge's owner: **4 mL + 3 mL per point pledged since the last pulse**. |
| release, 80, or unpaid pulse | The pledge closes: `pledged` moves to `owed`, and **the first 2.0 falls due on the closing tick**. A **40-tick re-raise lockout** starts (`DeadPledgeRules.RERAISE_LOCKOUT`); during it the guard key answers with the plain block. |
| every 10 after | **2.0 of `owed` falls due** as `hemomancy:dead_pledge` damage (no source entity, bypasses armour, no knockback, bypasses cooldown). Falls run whenever `owed` > 0, **including while a later pledge is open**: a new pledge defers only new hits. 12 owed is 60 ticks of falls. |
| any | **Redeeming.** Every point of final damage the pledger deals to an afflicted body (`MortemAfflictions.afflicted`) redeems 0.5 (owed first, then pledged); killing an afflicted body redeems 3. Read in `DamageStages.consumers` (what lands). The held pledge holds use, so it makes no attacks: redeeming happens while the pledge falls due, and during the R-cast pledge, which holds nothing. |

- **Grave Debt is one affliction among six, nothing more.** A body carrying only Grave Debt is afflicted (A = 1), as
  a body carrying only Wither is; the pledge never reads Grave Debt by name, never spends or clears its mark, and leaves
  its burst and 60% blood refund exactly as built. A Grave Debt burst the pledger causes is the pledger's damage and
  redeems like any hit. The two never share a readout: Grave Debt shows on the enemy (its `GRAVE` mark), the pledge only
  on the caster (the guard cell and the forearm knots).
- **Excluded from deferral** (they land as struck): `BYPASSES_INVULNERABILITY` (void, `/kill`), `hemomancy:dead_pledge`,
  `IS_FALL`, `IS_DROWNING`, `minecraft:starve`, `minecraft:outside_border`. Guarding mid-fall saves nothing.
- **Price band.** Held empty, 8 mL/s: **0.5 Temper a second**; with hits, up to the 1.5 band. The R cast (pinned) is
  Summa's 5.
- **R cast** (`DeadPledgeManip`, QUICK, 120 mL, cooldown 300): opens the same pledge for 60 ticks with no hold, so a
  Staff planted in a rite can still pledge and the caster can fight while pledged. The 120 mL covers the whole 60 ticks:
  no per-point pulse charge.
- **Rules that close the gaps.** Pledged and owed together never exceed 12. A pledge cannot be held off: the lockout
  stops a re-raise for 40 ticks after each close, the first 2.0 falls on the close, and owed points keep falling under
  any later pledge. Death clears it. **Logout saves the pledge** (pledged and owed together, as owed) in a
  `dead_pledge_owed` field of the `PlayerPersisted` attachment; login reads and clears it, and the falls resume 20 ticks
  after login (relogging is no way out, and nothing lands on a disconnecting player). A dimension change keeps it.
  Blackhearted never sees it (its own damage type, not Wither); a Last Rite may still save a lethal fall, as for any
  lethal hit.
- **Graceful failure.** Short of blood: the pulse fails, the pledge closes, what is owed falls due as normal. Nothing
  is aimed, so no target can be missing. Nothing is placed, so protection cannot stop it.
- **Owner readout.** Pledged and owed are synced to the owner (`DeadPledgeSyncPacket`, sent only on change through a
  `LastSent`) and drawn on the HUD's guard cell as two fills: pledged a pale fill rising from the bottom, owed a dark
  fill draining from the top as it falls due. Its tooltip keys: `hemomancy.manipulation.dead_pledge.readout.pledged`
  ("Pledged: %s") and `...readout.owed` ("Owed: %s, falling due").
- **Player-facing text** (`en_us.json`): `hemomancy.manipulation.dead_pledge` "Dead Pledge";
  `.desc` "Hold to pledge your body against the blows you take. When the pledge closes, what you owe falls due a little
  at a time. Harm the afflicted to redeem it."; `death.attack.hemomancy.dead_pledge` "%s's pledge fell due";
  the two mnemonist inquiry lines speak of a pledge made with one's own flesh, never of debt or bookkeeping.
- **Not a recolour.** The plain block halves frontal hits now; Glacial and Ferric Ramparts are placed cover; Flammeus's
  Cautery stores heat to spend as an attack; Lux's pane returns projectiles; Tenebris's veil negates by absence. Dead
  Pledge reduces nothing in total: it moves every point to a schedule that only offense against the afflicted can
  cancel. **Against Endless Hour:** the Hour (as rebuilt by D-1) is a planted field that fills bodies with stillness and
  cuts the planted caster's damage 40% now; the old Hour deferred only overflow. The pledge plants nothing, cuts
  nothing, defers from the first point and can be redeemed by harming. **Against Grave Debt:** that is a mark laid on an
  enemy that bursts it at low health and repays blood on the kill; the pledge lays nothing on anyone but the striker's
  Necrosis, acts on the caster's own incoming hits, and repays no blood. **Against Phoenix Debt:** that is a Last Rite
  on a lethal hit; the pledge is a guard on every hit.

### 2.3 `MOVE`: Gravewalk (new)

**Input.** The movement key. Overlays the **press**, and the **hold** only while the walker is under; any other hold is
the plain latch (cling, tendon). Class `mortem/GravewalkStrike implements MoveStrike`, session in `GravewalkPassages`
(which runs its own server tick and never depends on the `MoveService` hold), pure numbers in `GravewalkRules`.

| Tick | What happens |
|---|---|
| 0 | `press`: needs the player on the ground, not in fluid, the block under the feet with a sturdy top face, and the walk off cooldown; else it returns false and the plain rush answers. Pays 30 mL. **Cooldown 60 ticks starts here.** |
| 0 to 3 | **Sink.** Motion stops, crawl pose (0.6 high). From tick 1 the walker is **sheltered** and **unseen**. Not pushed by bodies. |
| 4 to 13 | **Passage.** 0.7 blocks a tick along the press direction, steering toward the look by at most 6 degrees a tick, up to **7 blocks** (5 when dry). Steps up 1, down 2. Ends early at a wall, a drop of more than 2, fluid, or footing without a sturdy top. A 1-high gap is passed (the crawl box). The client drives the motion (`GravewalkClientMotion`, as `ClingClientMotion` does); the server owns the shelter, the price and the end, and corrects a walker more than 8.5 blocks from the start. Bodies within 1.0 of the path get **Necrosis 80 ticks** ("taken from below"). A key release here is a no-op; the passage runs to its end. |
| hold | If the key is still held at the passage's end, the walker **lies under** for up to 30 more ticks, paying 6 mL per 10 ticks (1 Temper a second). Lying is **unseen but not sheltered**: area damage, players and any blow struck at the mound land. |
| 14 to 17 (after lying, from release) | **Rise.** The walker stands. Bodies within 2.5 of the exit take **(2 + 1 per 10 ticks lain, max 5) x mastery** direct Mortem, Necrosis 120 ticks, and a 0.3 lift. |

- **Shelter** (ticks 1 to 13 only): a `LivingIncomingDamageEvent` subscriber in `GravewalkPassages` calls
  `setCanceled(true)` unless the source is `BYPASSES_INVULNERABILITY`, the `AxonalTransductionManager.incomingDamage`
  precedent. Cancelled there, a hit brings no knockback, no i-frames and no on-hit effects (no Wither, no Poison, no
  arrow stuck). It is not a `DamageStages` entry (that table runs on the uncancellable `LivingDamageEvent.Pre`).
- **Unseen** (tick 1 to the rise): every non-boss mob within 24 targeting the walker drops it and cannot retarget
  (`LivingChangeTargetEvent`, the `changeTarget` precedent) until the rise. `HemoEntityPredicates.isBoss` bodies keep
  their target throughout.
- **A walk ends whatever the key does.** A forced release (Staff dropped, grip lost, `MoveService.tick` releasing the
  hold) changes nothing: `GravewalkPassages` finishes the passage, skips lying, rises at tick 14 and ends the shelter
  and the hiding. Logout or death mid-walk ends it at once with no rise.
- **Price band.** 30 mL as one pulse at cadence 20: the 1.5 band, **1.5 Temper a walk**. R cast (`GravewalkManip`,
  QUICK, 30 mL, cooldown 60) runs the same passage along the look: Summa's 5 Temper.
- **Balance.** Sheltered 13 ticks of every 60 at most; a longest walk (14 + 30 lying + 4 rise) leaves 12 ticks of
  cooldown after the rise. Bosses cannot be reset by it.
- **State.** Lays Necrosis on what it passes under and on what it rises among; the rise is a direct hit, so a body that
  already carries Necrosis banks into it.
- **Graceful failure.** Airborne, swimming, on a slab of leaves or a fluid: plain rush. On cooldown: plain rush, so a
  mashed key walks, then rushes. Nothing is placed or broken, so protected ground never refuses it; a wall ends it
  where it is. Short of blood: 5 blocks and no lying under.
- **Onlookers.** `GravewalkPacket(entityId, phase, startTick, direction)` to trackers and self; their client hides the
  body (`RenderPlayerEvent.Pre`, the Axonal Transduction precedent) and draws the mound.
- **Not a recolour.** The plain rush is an exposed velocity burst; Umbral Step blinks; Ductilis's signal step needs a
  marked target; Radiant Wake glides; the rime slide rides laid ice; Repulsion pushes off a face; Updraft is vertical.
  **Against Axonal Transduction** (Ductilis, Perfectus), which also travels hidden, untouchable and untargeted: Axonal
  rides a built network of conductors for as long as the network runs; Gravewalk needs only sturdy ground, is a fixed
  13-tick shelter, slips under a one-high gap, is hittable while it lies in wait, and ends in an attack whose size
  grows with how long the walker lay still.

## 3. Heavy families

### 3.1 The Hunger (new mastery family, baseline `insatiable_hunger`)

A row in `ManipulationFamilyRegistry`: `family("insatiable_hunger", form("exsanguinate", 2))` (**+1 family, +1 form**;
the Batch B integration step sets the summed count in `ManipulationFamilyRegistryTest.declaresTheApprovedFamiliesAndForms`,
12 families and 29 forms today). One loadout entry, role `RING`. Kit:
`MovesetKit.of().heavy("insatiable_hunger", Sculptings::hungerDraw)` plus two kit moves owned by memories outside the
family (`carrion_communion` for the variant, `fruiting_contagion` for the open accent), each waking on
`Moveset.knows(owner)`. `HungerDrawSculpting.forms(new Forms(insatiable_hunger, exsanguinate))` in the static block
beside Blood Shot's. Each gesture pays its own owner's price and cooldown, as Blood Shot's do.

Carrion and Fruiting stay standalone memories, not forms, so `passesFormGate` never asks them for a Hunger level:
Carrion's Absorption tool half (Mortem's only `TemperCharge.fillFromCarrion` source) and both R casts keep the gates
they have today.

| Gesture | Owner | What it does | Why this gesture |
|---|---|---|---|
| Quick release (held 7 ticks or less) | `insatiable_hunger` (baseline) | **The bite**: the tether snaps to the aimed body (10 x reach) and back. 2 x mastery direct Mortem, Insatiable Hunger 220 ticks. Its registry price and cooldown (100 mL, 70 ticks). | The bite is Hunger's own cast: fast, committal, sets an affliction. |
| The hold (8 ticks on) | `insatiable_hunger` | **The draw**: a tether latches on the aimed body and drinks (below). | The hold is the school's heavy: sustained, aimed, reading what the light laid. |
| Accent, latched | `exsanguinate` (form L2) | **The wrench**: at 30% health or less, Exsanguinate's execute through the tether (1.5 x current HP x mastery, bosses capped at 12 x mastery, 300 mL, cooldown 50, 60% refund on the kill). Above 30%: the **tear**, the body's whole Necrosis bank spent at once at face value, 40 mL, 40-tick accent cooldown. Either ends the tether. | A finisher belongs at the end of the drink, on the button that breaks it. |
| Accent, open (holding, nothing latched) | `fruiting_contagion` (kit move) | **The fruiting**: the aimed body (same aim test) must carry Necrosis. It fruits for 3 x mastery direct Mortem and Wither I 80 ticks; every hostile within 4 of it lacking Necrosis gets Necrosis 160 ticks. Fruiting's price and cooldown (290 mL, 80). The hold goes on and may still latch. | Aimed with nothing latched yet is the moment to spread: one carrier seeds the crowd the draw will feed on. The pinned R cast still fruits every carrier within 10. |
| Chosen variant of the hold | `carrion_communion` (kit move) | **The communion**: the draw forks from the first body to up to 3 more afflicted bodies within 6 of it (below). Chosen in the Reliquary fan; offered once Carrion is known (D5); falls back to the draw when it is not. | Carrion's channel already drains up to four afflicted bodies; as a variant it is aimed and rooted on one, not a second channel. |
| Full charge | none | Not used: the hold is the draw, and a charge would fight it. The charged cash-in (Funeral Bell) stays a pin. | |

`holdsChannel` is true from tick 0 of the hold, so a left click anywhere in the hold is an accent (open before the
latch, latched after), never the tap.

**The draw, tick by tick** (`mortem/HungerDrawSculpting`, rules in `HungerDrawRules`):

| Tick | What happens |
|---|---|
| 0 to 7 | Gathering. Walk pace 0.6. Release here is the bite (if a body is aimed; else nothing, nothing paid). |
| 8 to 40 | Latches on the first harmable, blood-bearing body under the aim (`aimedTarget`, 10 x reach, dot 0.985). Both sides can decide this. No body by tick 40: the hold does nothing more until release, unpaid (the open accent still answers). |
| every 10, latched | Pulse, **15 mL** (30 mL/s: **1.5 Temper a second**). `target.invulnerableTime = 0`, then a **`SchoolHitContext.Kind.PERIODIC`** Mortem hit (it does not bank, so the draw never fills the bank it drinks) of **(1 + 0.5 x A) x mastery**, A = `MortemAfflictions.count` (0 to 6), plus **min(bank, 1.0)** taken from the body's Necrosis bank at face value (the partial consume `SchoolCombatEvents.prepare` already does for Bell's partial charge). The pulse refreshes the body's Necrosis to at least 80 ticks (bank kept), so a held body stays afflicted. The caster heals half the health drawn (no blood: nothing makes blood). |
| latched | `holdsChannel`: the tether keeps its body while the aim wanders. Breaks on the body's death, 14 blocks, 20 ticks out of sight, the body turning unharmable, or an unpaid pulse. On a pulse to a Necrotic body the kit calls `AbsorptionRiderEffects.after(player, body, AbsorptionRiders.of(SchoolState.NECROSIS), drawn)`, so a kill by the draw spreads Necrosis (`SPREAD_ON_KILL`). |
| release | Ends the tether. Nothing more is paid. |

At A = 0 a pulse is 1 damage for 15 mL; at A = 3 with a full bank it is 3.5 for the same 15 mL. The school's light is
what makes its heavy worth holding.

**The communion** (variant, paid through Carrion's owner): the tether's first body as above; then each pulse up to 3
more bodies within 6 of it with A of 1 or more take **(0.5 + 0.25 x A) x mastery** (PERIODIC, invulnerability reset),
each spending min(bank, 0.5). The forks heal the caster nothing: the variant trades sustain for spread. Pulse **20 mL**
(40 mL/s, the 1.5 band). The fork re-picks each pulse. Carrion's R channel stays pinnable; its Absorption tool half is
unchanged.

**Graceful failure.** Nothing aimed: nothing latches, nothing paid. A `NOBLOOD` body (skeletons, golems): never latched;
the bite still lands on it (it is a hit, not a drink). Short of blood: the pulse fails and the tether lets go. The
latched accent with Exsanguinate not unlocked, or the open accent with Fruiting unknown or the aimed body not
Necrotic: nothing, nothing paid.

**Not a recolour.** Synaptic Jolt's live jolt holds a current on a creature; the searchlight is a beam; the ice hand
grips; the Mycophant's siphon tether is a sagging rope that swallows. The draw is the only heavy whose output is set by
what other moves laid on the body, that spends that body's bank a point at a time, and that turns the drink into the
caster's health.

### 3.2 The Living Sickle (existing weapon form)

Unchanged: left and right click stay the sickle's own (execute bonus, spin, hook). Its `MOVE` is Gravewalk. Its
`GUARD` is the sickle's own, because sneak and use already toggle its mode. Its Necrosis-laying hits feed the draw and
the pledge's redeeming like any Mortem hit.

## 4. New manipulations

| Field | `dead_pledge` | `gravewalk` |
|---|---|---|
| Class | `mortem/DeadPledgeManip` | `mortem/GravewalkManip` |
| Constructor | `("dead_pledge", 120, 20, 0, QUICK, SUMMA, MORTEM, HEART)` | `("gravewalk", 30, 20, 0, QUICK, SUMMA, MORTEM, LEGS)` |
| Setters | `setSecondaryTend(ANIMUS)`, `setCooldownTicks(300)`, `setDrudgeAction(DRUDGE_UNSUPPORTED, ...)`, `setKit(() -> MovesetKit.of().guard("dead_pledge", Sculptings::deadPledge).build())`, `registerSchool(MORTEM, GUARD, ...)` | `setSecondaryTend(ANIMUS)`, `setCooldownTicks(60)`, `setDrudgeAction(DRUDGE_UNSUPPORTED, ...)`, `setKit(() -> MovesetKit.of().move(GravewalkStrike::new).build())`, `registerSchool(MORTEM, MOVE, ...)` |
| Entity cast | none | none |
| Vesper | `excluded("dead_pledge", "a moveset guard; his Mortem stance has no deferral")` | `excluded("gravewalk", "he has his own burrow")` |
| Loom recipe | `memory_dead_pledge.json`: catalyst `minecraft:soul_soil`, mortem 3 + animus 1, blood 250 | `memory_gravewalk.json`: catalyst `minecraft:podzol`, mortem 2 + animus 1 + tenebris 1, blood 225 |
| Loom stage | base (Summa) | base (Summa) |
| Tree | `register("dead_pledge", 2210, 88, "blackhearted")` (a straight edge down from Blackhearted) | `register("gravewalk", 2390, 88, "fruiting_contagion")` |
| Echo | `MortemEchoCasts.register("dead_pledge", ...)`: a raised guard and a tally knot | `MortemEchoCasts.register("gravewalk", ...)`: a sink and rise in place |
| Icon | overlay `memory_dead_pledge_overlay.png`: a bone tally of four strokes crossed | `memory_gravewalk_overlay.png`: a furrow under a rising hand |
| Sound | `manipulation.dead_pledge.cast` (a muffled knock into the chest) | `manipulation.gravewalk.cast` (soil churn) |
| Liber line (`ruinous.json`) | "Dead Pledge (QUICK) guards with your own body: blows taken under the pledge are held off, then fall due a little at a time once it closes, unless you redeem them by harming the afflicted." (No "debt": that word is Grave Debt's, the mark on an enemy.) | "Gravewalk (QUICK) sinks you under the ground for a short passage, unseen, and opens a grave where you rise." |

Both are learned at D3 (Summa, base Loom) and burned at the Brazier. Catalysts are unused today (checked), so the
`MemoryWeavingRecipeResourceShapeTest` signature stays unique. Lang per section 7 of the progression survey, plus
`hemomancy.manipulation.<id>.moveset.guard|move`, `death.attack.hemomancy.dead_pledge`, the two
`dead_pledge.readout.*` keys (texts in section 2.2), and
`hemomancy.manipulation.hemorrhage.moveset.light`, `insatiable_hunger.moveset.heavy`, `exsanguinate.moveset.heavy`
(the latched accent), `fruiting_contagion.moveset.heavy` (the open accent) and `carrion_communion.moveset.heavy` (the
variant).

## 5. Re-ranks, merges, retirements

- **No re-ranks.** Every slot meets its Degree target with ranks as they are. The two new memories fill Summa
  (one memory today) rather than crowding Mediocritas (three).
- **Merge: Exsanguinate becomes a form of the Hunger family** (level 2). Reason: its mechanic is the draw's end; as a
  form it arrives on the one entry and shares its mastery. Learning it, and casting its R, now also need Insatiable
  Hunger at level 2 (35 uses), a real change recorded in `docs/CORE_LOOP_TEACHING_LEDGER.md` and the Mortem row of
  `docs/HEMOMANCY_REFERENCE.md`. Its recipe, rank and R cast stay; its tree node goes (forms are exempt), so
  `grave_debt` and `bloom_of_rot` drop their `exsanguinate` parent and keep `hemorrhage`. The Hunger family is not
  added to the seven whose recipes follow baseline scaling.
- **Not merged: Carrion Communion and Fruiting Contagion** own kit moves on the Hunger instead of becoming forms, so a
  D5 Carrion keeps its tool half and a D3 Fruiting keeps its cast without a Hunger level. Their tree nodes stay.
- **No retirement here.** The Lignum family's R channel (marked for removal in `LignumMortisManip`'s Javadoc) is left to
  a separate cleanup: Mortem's moveset does not need it, and its tests and wiring are not this design's.
- **Shared rule, not a shared kit:** `mortem/MortemAfflictions` (count, afflicted) is read by the draw, the communion,
  the fruiting accent, the pledge's redeeming and Carrion's R channel (which today repeats the list inline). Funeral
  Bell keeps its own count (it excludes Necrosis, which it spends separately).

## 6. Looks

Four new geometry classes in `client/render/world/`, each `final`, static-only, hooked in `ManipulationVisualRenderer`
before the `AnimusMortemGeometry` branch, drawn on `LuxUmbraBatch.Material.MORTEM` ("blood_decay") with hyphae on
`AnimusMortemRenderTypes.INFECTION`. Base tint white; accents only the hot core `0xFFD2C4` and the clot `0x7A1020`.
Timelines live in the pure rules classes, eased through `HemoEasing`. No rings, funnels, detached constructs or vanilla
particles; accents are `HemoParticleData.bloodCell` and claw-slash packets. Entries go into `docs/MANIPULATION_VISUALS.md`.

| Class (Form) | Layers, back to front | Timeline (ticks) |
|---|---|---|
| `ReapingCutGeometry` (`REAPING_CUT`, count = cut 1 to 3, seeded side) | 1 shell: a translucent crescent ribbon from the Staff head along a cubic arc; trailing grave-dust `WISP` cards against the swing. 2 sinew: two dark helical strands taper 0.06 to 0.03. 3 business end: a thin `SLASH` edge, three passes (base, clot tip, pale core line). 4 motion: drops shed from the edge fall under gravity onto the body, where Hemorrhage's existing `WOUND` mark is attached. Cut 3 adds a grey withering seam along the edge. | draw 0 to 1, cut 1 to 4 (`HemoEasing.easeInOutCubic`), hang 4 to 7, fray 7 to 12 |
| `HungerDrawGeometry` (`HUNGER_DRAW`, `HUNGER_BITE`, `HUNGER_WRENCH`; count = tethered entity id) | 1 roots: **A thin hyphal threads**, one rooted at each affliction mark on the body (so A reads at a glance), taut, not sagging. 2 braid: the threads twist together only in the last third toward the Staff head into one strand, dark underside and pale highlight. 3 beads: clot beads ride each pulse home along the threads and merge at the braid; no travelling bulges. 4 mouth: at each root, hooked hyphae fanned into the body (three-pass claws, curling in). Bite: a single thread strikes out and back. Wrench: the braid snaps taut, the roots tear out, `MORTEM_BURST` at the body. Communion: forks run from the first body's own marks to each forked body, rooted the same way. **Not** the Mycophant siphon tether's sagging rope and swallowing core, nor Carrion's COMMUNION tendril. | bite 0 to 6; latch 0 to 4 (`HemoEasing.smoothstep`), bead per pulse 10, wrench 0 to 3 taut, 3 to 8 tear, 8 to 16 fray |
| `DeadPledgeGeometry` (`PLEDGE`, `PLEDGE_OWED`; count = knots, 1 per 2 points pledged or owed) | Body-anchored (`CasterFrame`, added to `bodyAnchored`): 1 bone-pale necrotic veins spreading over the guarding forearm and chest (subtle, partly clear). 2 tally knots: one dark `FOCUS` clot per 2 points on the forearm. 3 on a hit: the knot forms where the hit struck and is drawn to the forearm. Falling due: a knot sinks into the chest and the veins darken. Redeemed: a knot lifts as a drop that streams to the struck body. Nothing is drawn on any enemy (Grave Debt's `GRAVE` mark stays the only Mortem mark of that kind on a foe). | raise 0 to 3, hold loop (heartbeat `pow(max(0, sin(t*0.6)), 4)`), knot forms 0 to 5, falling-due sink 0 to 8, redeemed 0 to 10 |
| `GravewalkGeometry` (`GRAVEWALK`, `GRAVE_RISE`) | Sink: blood leaves the legs section into a spreading decay pool under the feet; the body hides from tick 3. Passage: a low ridge of rot ribbons hugging the ground faces ahead of the hidden walker, hyphal threads breaking the surface and withdrawing, a furrow of grave-dust cards fading behind. Rise: hyphal fingers break through **on the look side** of the exit as a seeded scatter (three-pass claws), clot drops flung forward, the pool draws back up into the risen body. First person: the near ridge is skipped; a subtle dark-soil vignette layer in `GuiLayerRegistrar` while under. | sink 0 to 4, passage 4 to 14 (ridge leads by 0.6 blocks), lying loop, rise 0 to 6 (`sin` overshoot), fray 6 to 20 |

## 7. Build list

**Create** (`common/manipulation/mortem/` unless noted)

- `ReapingCutStrike`, `ReapingCutRules` (cadence 8, arc, Blood Loss stack and cap, reap window, dry scale, timeline).
- `HungerDrawSculpting`, `HungerDrawRules` (gesture split at 8 ticks, latch window to 40, drain and fork formulas, break
  rules, latched accent branch at 30%, open accent's Necrosis test and spread radius, timelines).
- `MortemAfflictions` (count, afflicted).
- `DeadPledgeManip`, `DeadPledgeSculpting`, `DeadPledgeRules` (cap 12 on pledged plus owed, upkeep, a fall of 2.0 per
  10 ticks with the first on close, re-raise lockout 40, redeem 0.5 and 3, window 80, R window 60 with no per-point
  charge, the exclusion list), `DeadPledgeTally` (session state: `pledged`, `owed`; `defer`, `redeem`, `tick`,
  `saveOnLogout`, `restoreOnLogin`), `DeadPledgeEvents` (player tick, login, logout, death).
- `GravewalkManip`, `GravewalkStrike`, `GravewalkRules` (footing, step rules, length 7 and 5, shelter window 1 to 13,
  cooldown 60 from the press, timeline, lying cap and rise damage), `GravewalkPassages` (session and own tick,
  `incomingDamage` and `changeTarget` subscribers, boss exclusion, path Necrosis, forced-release finish, rise,
  correction).
- `common/network/capa/harbinger/manips/DeadPledgeSyncPacket`, `GravewalkPacket`; `client/network/
  ClientboundMortemHandlers`.
- `client/player/GravewalkClientMotion`, `client/event/GravewalkClientEvents` (hide body and hand while under),
  `client/screen/overlay/GravewalkVignetteLayer`, `client/screen/overlay/MovesetReadouts` (a slot fill keyed by owner
  id, so `MovesetOverlay` names no school), `client/data/DeadPledgeClientState`.
- `client/render/world/ReapingCutGeometry`, `HungerDrawGeometry`, `DeadPledgeGeometry`, `GravewalkGeometry`.
- `data/hemomancy/damage_type/dead_pledge.json`; entries in `data/minecraft/tags/damage_type/bypasses_armor.json`,
  `no_knockback.json` and `bypasses_cooldown.json`.
- Recipes `memory_dead_pledge.json`, `memory_gravewalk.json`; models `models/item/memory_<id>.json`; overlays (a
  `tools/model_export/mortem_moveset_sprites.py` generator, Mortem palette); mnemonist inquiry JSONs.

**Change**

- `common/init/ManipulationInit` (kits on `hemorrhage`, `insatiable_hunger`; kit-move owners `carrion_communion`,
  `fruiting_contagion`; two new entries; `registerSchool` x3; `HungerDrawSculpting.forms`),
  `common/manipulation/verb/Sculptings` (`deadPledge`, `hungerDraw`).
- `common/manipulation/family/ManipulationFamilyRegistry` (the Hunger row).
- `common/manipulation/mortem/CarrionCommunionManip` (reads `MortemAfflictions`).
- `common/damage/DamageStages` (`DeadPledgeTally.defer` last in defenders, `DeadPledgeTally.redeem` in consumers),
  `common/damage/HemoDamageTypes` (`DEAD_PLEDGE`).
- The `PlayerPersisted` attachment (a new `dead_pledge_owed` field; no migration, the mod is unreleased).
- `common/event/TransientServerStateEvents` (cut counts, the pledge tally, passages), the push mixin that asks
  `HeldTraveller.isHeld` (also asks `GravewalkPassages.under`).
- `common/network/PacketHandler` (two payloads, one `PROTOCOL_VERSION` bump), `src/test/resources/network/payload-registry.txt`.
- `common/manipulation/ManipulationVisuals` (seven forms), `client/render/world/ManipulationVisualRenderer` (hooks,
  `bodyAnchored`), `client/registry/GuiLayerRegistrar`, `client/screen/overlay/MovesetOverlay` (reads `MovesetReadouts`).
- `common/init/ManipulationTreeInit` (two nodes, Exsanguinate's node removed, two parents dropped), `ItemInit`,
  `ManipulationCastSounds`, `assets/hemomancy/sounds.json`, `VesperManipulationCoverage`,
  `client/render/tile/harbinger/crafting/echo/MortemEchoCasts`, `en_us.json`,
  `data/hemomancy/books/libersanguinium/manipulations/pages/ruinous.json`.
- Snapshots `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt`.
- Docs: `docs/MANIPULATIONS_AND_CASTING.md`, `docs/HEMOMANCY_REFERENCE.md` (Mortem, moveset stage 3, Exsanguinate's
  new form gate), `docs/CORE_LOOP_TEACHING_LEDGER.md` (Exsanguinate needs Hunger L2), `docs/MANIPULATION_VISUALS.md`,
  `docs/SOUND_CREDITS.md`, `wiki/School-Combat.md`, `wiki/Blood-Systems.md`, `docs/OPEN_QUESTIONS.md` (builder's calls,
  the feel row).

**JUnit**

| Test | Asserts |
|---|---|
| `ReapingCutRulesTest` | +40 Blood Loss to a cap of 200; third cut inside 30 ticks reaps and resets; cadence 8; dry 0.7 and +25 |
| `HungerDrawRulesTest` | release at 7 is the bite, 8 latches; drain (1 + 0.5A) and bank spend min(bank, 1); fork limit 3 within 6 at A >= 1, fork heal 0; break at 14 blocks and 20 unseen ticks; latched accent executes at 30% and tears above; open accent needs Necrosis |
| `DeadPledgeRulesTest` | cap 12 on pledged plus owed with excess landing; upkeep 4 + 3 a point; first 2.0 falls on close then 2.0 per 10 ticks; lockout 40; owed points keep falling under a re-raised pledge (hold 80, release, re-raise at 40: owed still reaches 0 by tick 140); redeem 0.5 and 3, owed before pledged; 80 and 60 tick windows; R window has no per-point charge; the exclusion list |
| `DeadPledgeWordingTest` | every `en_us.json` key under `hemomancy.manipulation.dead_pledge`, `death.attack.hemomancy.dead_pledge`, the `memory_dead_pledge` inquiry lines and Dead Pledge's line in `ruinous.json` contain none of "debt", "ledger", "creditor", "refund"; no `grave_debt` or `phoenix_debt` key contains "pledge" or "redeem" (read through `support/EnglishText`) |
| `GravewalkRulesTest` | step up 1, down 2, stops at wall, fluid and drop over 2; 7 and 5 blocks; rise damage 2 + 1 per 10 lain to 5; shelter 1 to 13 only; cooldown 60 from the press; release in the passage is a no-op; a forced release rises at 14 |
| `ManipulationFamilyRegistryTest` (changed in Batch B integration) | the summed family and form count; Exsanguinate a Hunger form at level 2; Carrion and Fruiting not forms |
| `MortemMovesetVisualSourceTest` (architecture) | the four classes are hooked before `AnimusMortemGeometry`; `PLEDGE` is body-anchored |

`MovesetLoomCoverageTest`, `SculptingGuardrailTest`, `MovesetGuardrailTest`, `EngramRecipeSweepTest`,
`MemoryOverlayResourceTest`, `ManipulationTreeCoverageSourceTest`, `VesperManipulationCoverageTest`,
`ManipulationCastSoundsTest`, `LiberPageRegistrationGuardrailTest`, `CoreLoopTeachingGuardrailTest`,
`DamageStageGuardrailTest` and `LangCoverageTest` stay green with the new entries.

**GameTests** (`src/gameTest/java/com/vincenthuto/hemomancy/gametest/MortemMovesetGameTests.java`, seeded, own template)

| Test | Asserts |
|---|---|
| `reapingCutWakesOnlyWhenHemorrhageKnown` | unknown: the plain whip tap; known with the Hunger family active: the cut |
| `reapingCutPaysHemorrhageAndLays` | 10 mL to Hemorrhage; Blood Loss and Necrosis on two husks, never a third |
| `reapingCutSecondCutLandsThroughBloodLoss` | cut 2 at tick 8 on a husk carrying Blood Loss deals its full 1.0 |
| `thirdCutReaps` | Wither I on the third cut inside 30 ticks, none at 31 |
| `hungerQuickReleaseBites` | 100 mL to Insatiable Hunger, the curse laid, no tether |
| `hungerDrawScalesWithAfflictions` | the same pulse on A = 0 and A = 3 husks (empty banks, the A = 3 one carrying Blood Loss) deals 1 and 2.5 (mastery 1); caster healed half |
| `hungerDrawSpendsTheBank` | a husk's bank falls by 1 a pulse; the draw banks nothing |
| `hungerTetherLetsGo` | at 14 blocks, on an unpaid pulse, and on a skeleton (never latched) |
| `hungerAccentNeedsExsanguinate` / `hungerAccentExecutes` / `hungerAccentTears` | unlocked at L2 only; at 30% the execute and refund; above it the bank spent and the tether ended |
| `hungerOpenAccentFruits` | before a latch, with Fruiting known: the aimed Necrotic husk fruits, a clean husk within 4 gains Necrosis, 290 mL to Fruiting; aimed at a clean husk, nothing paid |
| `communionVariantForksToAfflicted` / `communionNeedsCarrionKnown` | three forks, none to an unafflicted husk, caster healed only from the first; Carrion unknown: the plain draw |
| `carrionToolKeepsItsGate` | with Insatiable Hunger at level 0, Carrion's Absorption draw still fills Mortem Temper from remains |
| `deadPledgeDefersThenFallsDue` | a 6-point hit lands 0; 2 on the release tick, then 2 a 10 ticks |
| `deadPledgeCapLandsTheExcess` | at 12 pledged and owed a 4-point hit lands 4 |
| `deadPledgeReRaiseStillFallsDue` | re-raised after the lockout, owed points keep falling and owed reaches 0; a re-raise inside 40 ticks gets the plain block |
| `deadPledgeExcludesFallAndVoid` | a fall and void damage while pledged land in full and add nothing to the pledge |
| `deadPledgeSurvivesRelog` | the pledge saved as owed on logout, nothing landed then; falls resume after login |
| `deadPledgeRedeemedByHarmingAfflicted` | under the R-cast pledge and while owed, 4 damage to a Necrotic husk redeems 2; a kill redeems 3 |
| `deadPledgeLeavesGraveDebtAlone` | a husk carrying only Grave Debt counts as afflicted and redeems; its Grave Debt mark, burst and 60% refund are unchanged by the pledge |
| `deadPledgeMarksTheStriker` | a zombie that strikes gets Necrosis; an arrow's shooter does not |
| `deadPledgeShortBloodStillFallsDue` / `blackheartedIgnoresThePledge` | the pledge closes and falls due; Blackhearted prevents none of it |
| `gravewalkPassesAndRises` | 7 blocks, Necrosis on the husk passed under, rise damage at the exit |
| `gravewalkFallsToPlainRush` | airborne, in water, on cooldown: the plain rush and Blood Rush's price |
| `gravewalkStopsAtWallAndSlipsUnderGap` | ends at a wall; crosses a 1-high gap |
| `gravewalkShelterAndUnseen` | in the passage a skeleton's arrow and a zombie's hit are cancelled (no knockback, no stuck arrow); both lose their target until the rise |
| `gravewalkLyingIsHittable` | lying under, a hit at the mound lands; the zombie still has no target |
| `gravewalkBossKeepsTarget` | a `hemomancy:bosses` body keeps its target through the walk |
| `gravewalkReleaseMidPassageRises` | a key release at tick 8 and a dropped Staff at tick 8 each finish the passage and rise at 14, shelter and hiding ended |
| `gravewalkLyingUnderGrowsTheRise` | 30 ticks lain: 5 at the rise; the plain cling still answers a held key at a wall when the press was a rush |
| `sickleTakesGravewalk` | with the Living Sickle out, the movement key walks under |

**Review shots** (`movesetTuningClient`, a Mortem arena: husks, a skeleton, a wall, a 1-high gap, a dirt run), first
and third person each: the cut mid-arc and the reap's seam; the bite; the tether on an A = 3 husk with its three roots
and beads; the fruiting accent; the communion's forks; the wrench; the pledge with three knots and while owed, with the guard cell's two fills and its tooltip; gravewalk
sink, passage ridge, lying under and rise; an onlooker's view of the passage through `tools/review/review-onlooker.ps1`;
the Reliquary's Mortem drawer with the moveset row lit and dim, the Hunger family tooltip and its fan with Carrion
chosen.

## Critique answered

Every blocker and should_fix of the 2026-11-26 critique was checked against the code and is fixed above:
the shelter is a `LivingIncomingDamageEvent` cancel (1); due instalments run under a re-raise, land the first on close,
and a 40-tick lockout follows (2); cuts and pulses reset `invulnerableTime` and lay afflictions regardless of `hurt` (3);
Carrion stays standalone so `passesFormGate` never gates its tool half (4, the second option); counts are a delta (5);
Gravewalk shelters 13 ticks, lying is hittable, bosses keep targets, cooldown 60 from the press (6); the Lignum
retirement is deferred (7); Fruiting takes the open accent (8; Blackhearted and Bloom of Rot still need pins, as no
gesture fits a toggle or a D8 field, and four Mortem pins fit the four pin slots); logout saves owed (9); the
exclusions and `bypasses_cooldown` are in (10); pay-down is while due and under the R cast (11, the second option);
the draw has its own threaded silhouette (12). Notes 13 to 18 are all taken.

**Cross-school read (2026-11-26).** Dead Pledge's "debt" and "owed" wording collided with Mortem's own Grave Debt (an
affliction on enemies that the pledge's pay-down reads) and with Flammeus's Phoenix Debt. The id `dead_pledge` and the
mechanic stay; its words are now its own (section 2.2, "Words"): the state is the pledge, its counts are pledged and
owed, owed points fall due, and harming the afflicted redeems them. "Due" is no longer a state name, the session class is
`DeadPledgeTally` (not a ledger, Grave Debt's word), `redeem` replaces `repay`, the HUD shows two labelled fills, the
Liber line, desc, death message and inquiry lines are rewritten, Grave Debt is stated to count as one plain affliction
the pledge never reads by name or touches, and `DeadPledgeWordingTest` plus the `deadPledgeLeavesGraveDebtAlone`
GameTest hold the line.
