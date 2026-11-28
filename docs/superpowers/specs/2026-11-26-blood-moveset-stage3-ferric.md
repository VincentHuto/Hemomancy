# The blood moveset, stage 3: Ferric

Status: **school design, 2026-11-26, revised twice the same day: after its own critique, then after the cross-school
read (the run's drag and the Magnetism family's swept wall). Built without a per-school approval gate (the owner's
standing instruction).**
Framework: [the stage 3 families design](2026-11-26-blood-moveset-stage3-families-design.md). Survey:
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/ferric.md`. Every number is a first value; every call here is a
builder's call for `docs/OPEN_QUESTIONS.md` when built. Paths are under `src/main/java/com/vincenthuto/hemomancy/`
unless they start with `src/`, `docs/`, `tools/` or `wiki/`.

**The school in one line.** Ferric puts iron in a body, then moves the body by its iron. Today Lodestone is on or off
and only Lodestone Collapse spends it. This design adds **lodged needles**, a count carried beside Lodestone (not as
its levels). The light strike puts needles in. The needle family puts them in from range and its volleys home on
them. Everything else uses them as handles: the pillar pins longer, the accent throws higher, Recoil shoves harder
and the Collapse reaches further, a needle at a time, and the run's bite turns a needled body's iron into forks that
cross the ground to the next needled bodies. Animus's Pressure is the mod's other count, and it cashes in as damage on
the body that carries it (+2 a level through Aneurysm, Tithe, Living Blade). Ferric's count cashes in as **motion and
route**: it moves the body it is in, or it is the road the run's blades take to *other* bodies. Its only damage on
the needled body itself is the Retort guard's repel.

The design is in the framework's seven sections. The state the four slots share is set out at the head of section 2.

## 1. Homes

Nineteen manipulations have Ferric as primary in the survey (recounted against its list: blood_needle through
lodestone_collapse); all nineteen are here, plus the one new memory, so the roster count is 20.

| # | Manipulation | Rank, D | Home after stage 3 |
|---|---|---|---|
| 1 | blood_needle | Humilis, D0 | **School `LIGHT` owner** (the needle flick) and **baseline of the needle family** (`HEAVY`: quick release, hold). R volley: pin |
| 2 | blood_needle_fan | Humilis, D0 (form L1) | Needle family: the quick release when chosen as the family's variant. R: pin |
| 3 | blood_needle_lance | Humilis, D0 (form L2) | Needle family: upgrades the hold (barbed lance needles, the full-volley pin). Its own `setKit` is removed. R: pin |
| 4 | conjure_axe | Mediocritas, D1 | Weapon form, a Ferric ring entry. `MOVE` = Ferric Recoil; `GUARD` per the framework's weapon-form ledger (its use toggles state, see Risks) |
| 5 | conjure_pickaxe | Mediocritas, D1 | Weapon form (tool). `MOVE` = Ferric Recoil, `GUARD` = the Retort guard (no use of its own) |
| 6 | conjure_staff | Mediocritas, D1 | The focus, cap-exempt; unchanged |
| 7 | blood_absorption | Mediocritas, D1 | The verb; unchanged |
| 8 | blood_projection | Mediocritas, D1 | The verb; unchanged |
| 9 | sanguine_mending | Humilis, D0 | Tool (Projection, unasked) + R pin; unchanged |
| 10 | vascular_dowsing | Humilis, D0 | Tool (ring-only gouge) + R pin; unchanged |
| 11 | lode_draw | Mediocritas, D1 | Tool (Projection, unasked); role NONE; unchanged |
| 12 | hematic_hewing | Summa, D3 | Tool (ring-only); role NONE; unchanged |
| 13 | iron_retort | Mediocritas, D1 | **School `GUARD` owner** (the Retort guard). R one-hit retort: pin. Role `SCHOOL` |
| 14 | ironhearted | Magister, D5 | Auxiliary pin (a buff pool); unchanged |
| 15 | sanguine_magnetism | Summa, D3 | **Baseline of the Magnetism family** (`HEAVY`: quick release = its pillar; hold = the run). No guard of its own: the family guards with the school's Retort. Tool half (Absorption item draw) unchanged. R: pin |
| 16 | ferric_rampart | Summa, D3 (form L1) | **Auxiliary pin** (its R wall, as built). Still the family's level-1 form on the mastery path, but it fills no gesture: the swept guard wall is retired (section 5). Own `setKit` removed; `FerricRampartSculpting` deleted |
| 17 | ferric_spikes | Summa, D3 (form L2) | Magnetism family's hold (the steered run, re-shaped to seek needled bodies and fork through their iron) and its accent. Own `setKit` removed. R: pin |
| 18 | iron_choir | Magister, D5 | Auxiliary pin (a channel); its needles now lodge |
| 19 | lodestone_collapse | Perfectus, D6 | Auxiliary pin (a charged burst), re-shaped to reach further per needle |
| 20 | **ferric_recoil** (new) | Mediocritas, D1 | **School `MOVE` owner** (press only). R: the same push, pinnable. Role `SCHOOL` |

What a player gets as they learn: D0 the flick and the needle family; D1 the Retort guard and Recoil (so a full
Ferric moveset at D1 with any Ferric family active); D3 the Magnetism family with its pillar and run, and the Rampart
wall as a pin; D5 and D6 pins that use the count.

## 2. School moves

### The state the slots share: lodged needles

| Rule | Value |
|---|---|
| Where | a new `needles` field on Lodestone's `SchoolCombatState.Entry` (NBT key `needles`), saved with the entry and synced in the compound `SyncSchoolCombatS2CPacket` already sends, so no payload layout changes. Read on both sides through `SchoolStates.needles(body)` |
| Lodestone itself | unchanged: `levels` stays 1, on or off, 160 t, depth 1. "Lodestoned" and "needled" are two questions |
| Needled | `needles >= 1` |
| Laid by | a **forged needle whose owner is a player** striking a living body: the flick, the needle family's volleys, the R volleys, Iron Choir's needles, the Retort guard's barb. It lays or refreshes Lodestone and adds **+1 needle, at most +1 per body per volley**: the first needle of a burst, fan, hold release, R volley or Choir pulse to reach a body lodges; the rest only wound. Needles of Wills, Drudges and Vesper (`EntityCasts`) wound and lay Lodestone but never lodge |
| Cap | `SchoolStates.cap(caster, LODESTONE)`: **3, or 5 in a full Edacious set**. `SchoolStateRules.cap` adds LODESTONE to the states it raises (SS-1 extended to the needle count) |
| Other Ferric hits | lay or refresh Lodestone and leave `needles` alone. The Living Axe and its Lodestone field lay bare Lodestone, never a needle |
| Duration | needles fall out together when Lodestone ends (160 t from the last refresh) |
| Spending | a spender sets `needles` to 0 (the Recoil shove takes one). Lodestone stays for the rest of its time, so its existing payoffs (knockback toward a pillar, conductive endpoint, Tithe haul, Absorption armour strip) still hold |
| Readers of `levels` | unchanged, because levels stay 1: Sheolic charges count one per Lodestone (the 2026-11-23 ruling), `HemorathEntity.pollSchools` tears one patch per Lodestone laid, Edacious Gorge reads depth 1. When `SheolicCharges.takeOne` ends a Lodestone, its needles end with it |
| Readout | the school-state icon over the body prints the needle count; the needles are drawn in the body in place of the bare Lodestone mark (section 6) |

Who builds and who spends:

| Slot | Builds | Uses the count for |
|---|---|---|
| `LIGHT` flick | +1 a hit | |
| `GUARD` Retort | +1 a turned blow | the cut grows per needle; at the caster's cap the repel bursts them (the school's one per-needle damage) |
| `MOVE` Recoil | | the shove: push grows per needle, one spent |
| Needle family | +1 per body per volley | volleys home on needled bodies; the Lance pin lasts longer per needle (read, not spent) |
| Magnetism family | | pillar: pull and pin time per needle; run: one fork a needle, from the bitten body to another needled body (the bitten body stays where it is); accent: throw height per needle |
| Collapse (pin) | | reach +1 block a needle |

Registered in `ManipulationInit` with `Moveset.registerSchool(FERRIC, slot, owner)`. This **replaces** the framework
Task 1 placeholder `registerSchool(FERRIC, GUARD, ferric_rampart)`: a swept iron wall as the school guard would make
every Ferric family guard like Congeatio's swept ice wall (Glacial Rampart is Congeatio's school guard). No Ferric
family keeps a guard of its own either: the Magnetism family's swept wall is retired too (section 5), so every Ferric
family guards with the Retort and the swept line of standing blocks on the guard key belongs to Congeatio alone.

Gesture cooldowns that are not a registered R cooldown (the flick's 8 t, the burst's and fan's 40 t, the
quick-release pillar's 140 t) live in `FerricCooldowns`, a UUID-keyed session map in `common/manipulation/ferric/`
cleared through `TransientServerStateEvents`.

### `LIGHT`: the needle flick (owner `blood_needle`, Humilis, learned at D0)

`NeedleFlickStrike implements LightStrike`, on `blood_needle`'s kit (`light(...)`).

| | |
|---|---|
| Input | left click in the weapon grip, with any Ferric family active (or the needle family itself) |
| Tick 0 | paid; one forged `BloodNeedleEntity` leaves the Staff's head (`HeldWeaponPose.top`) along the look at speed 5.0, inaccuracy 0, no pierce. Cue `NEEDLE_FLICK` |
| Flight | an arrow's gravity; at 24 blocks it has dropped about 1 block |
| Hit, body | 3.0 x Crimson Mastery as a direct Ferric hit (lash tap: 4.5), then **+1 needle**, Lodestone refreshed to 160 t |
| Hit, block | sticks and fades as needles do today (25 t) |
| Cooldown | 8 t (2.5 a second), in `FerricCooldowns`. While cooling, `strike` returns **true** and does nothing, so a mashed click never falls through to the plain whip tap |
| Price | 8 mL, one pulse of its owner on the Sculpting pulse path (cast gates, `BloodAccounting`, `TemperCharge`); Temper band up to 10 mL, 0.5 a flick |
| Fails | short of blood: says so once on the action bar and returns true (no whip). Dry Temper: 1.25x blood, damage x0.8 (the `TemperCharge` dry rule); the needle still lodges |
| `wants` | `!player.isUsingItem()`; both sides |

Damage and blood beside the heavy (mastery 1): the flick does 7.5 a second at 0.375 HP a mL; the needle family's
pre-Lance hold 8 a second, the Lance hold 12 a second, the burst 7.5 a second front-loaded (section 3). The flick is
the cheapest per mL and the slowest to kill: it is the builder, the heavy the delivery.

Not a recolour: the lash tap is an instant line strike that wounds; Cruor Javelin's quick throw is one heavy spear
that stays to be recalled; Hematic Flare's ray is hitscan; Mortem's reaping cut is melee and lays afflictions. The
flick is a weak, fast, travelling needle whose worth is the handle it leaves for the other three slots.

### `GUARD`: the Retort guard (owner `iron_retort`, Mediocritas, learned at D1)

The R cast (halve one hit, thorns) stays a pin. The guard is new: `IronRetortGuardSculpting implements VerbSculpting`
on `iron_retort`'s kit (`guard(...)`), with its hit rule as one defender-stage entry in `common/damage/DamageStages`
that reads the session (`IronRetortGuard.defend`).

| | |
|---|---|
| Input | sneak + hold use in the weapon grip, Ferric family active |
| Claims | the aim is a creature the caster `canHarm`, within 6 blocks. Anything else claims nothing and the plain block stands in (BM-2) |
| Raised | `holdsChannel()`: once raised it stays the Retort while held, wherever the aim turns. Pace 0.6 (`movement`) |
| Each direct melee hit from a living attacker, any side | damage x (1 - cut), cut = min(0.30 + 0.12 n, 0.66), n = needles in the striker before the hit (0.30, 0.42, 0.54, then 0.66 from 3); then **+1 needle** in the striker (the barb). 12 mL charged as one extra pulse of `iron_retort` |
| The striker carries the caster's cap (3, or 5 in a full Edacious set) | the blow is turned entirely; the striker is thrown back (knockback 1.4, its resistance applies) and its needles burst out: 1.5 x Mastery each as one Ferric hit (4.5 at cap 3, 7.5 at cap 5, role EXPLOIT_STATE); needles 0. Once a striker per 20 t (in `IronRetortGuard`'s session map) |
| Projectiles | a frontal projectile hit is halved by the plain block's own rule at its own `moveset_guard` per-point price (`IronRetortGuard.defend` hands it to `GuardService`'s block rule). The guard key always guards: a pillager or a skeleton inside 6 still meets the halving, and the Retort adds its melee rule on top |
| Magic, falls | untouched: they pass to the other stages as if no guard were up |
| Upkeep | 2 mL a pulse, cadence 10 (4 mL a second): band up to 10, 0.5 Temper a second; each turned hit adds a 12 mL pulse (band up to 25, 1 Temper) |
| Fails | a pulse it cannot pay lowers the Retort and the same hold runs the plain block, if that can be paid; else the guard drops as the plain one does. No target in reach: plain block (above) |

Not a recolour: the plain block halves frontal hits of every kind; Riposte is a timed parry; Glacial Rampart and the
Animus wall are cover; the Lux pane returns projectiles; Flammeus's cautery stores and vents; Mortem's debt defers;
Tenebris's veil negates by absence. The Retort turns melee by the iron already in the striker, adds more, and throws
the striker off at the cap. Against shots it is only the plain block.

### `MOVE`: Ferric Recoil (owner `ferric_recoil`, new, Mediocritas, learned at D1)

`FerricRecoilMove implements MoveStrike`, on the new memory's kit (`move(...)`). It replaces the **press** only: the
hold still latches the plain cling or tendon. All motion goes through a new `MoveService.push(player, velocity)`,
which the R cast calls too (the framework: movement is granted through the movement service).

| | |
|---|---|
| Input | movement key press (Left Control), Ferric family active |
| Decide (server) | 1. the crosshair is on a needled living body within 8 blocks that the caster `canHarm`: **shove**. 2. else the look clips a sturdy face within 4 blocks that the body does **not** touch (`ClingSurface.find` on that face finds nothing): **kick**, if that face's rule below allows it. 3. else `press` returns false and the plain rush answers; a key still held then latches the plain cling or tendon, so walking up to a wall and holding the key clings exactly as plain blood does |
| Kick, wall | a **bank shot**: needs horizontal speed into the face of at least 0.15 a tick, else returns false. The horizontal velocity is mirrored about the face's plane; the outward part is held between 0.7 and 1.2 and times the strength; +0.3 up; the share along the face is kept |
| Kick, floor | **only while airborne** (the air brake): fall distance 0, vertical speed set to +0.45 x strength, horizontal kept. Standing and aiming down returns false |
| Kick, ceiling | 0.8 down x strength (a dive), horizontal kept |
| Strength | x1.0 at 1.5 blocks or nearer, falling to x0.6 at 4 |
| Shove | the caster goes back along -look at 1.0 and 0.25 up; the body goes along +look at 0.5 + 0.12 per needle, times (1 - knockback resistance); **one needle spent**. No damage |
| Tick by tick | tick 0: the client predicts only a kick (`predict`, and only when no body is in its crosshair); the server re-decides, pays, pushes (`hurtMarked`), cue `FERRIC_RECOIL`. A shove's motion, both bodies', comes from the server, so a client that reads PvP, allies or impressed state differently never snaps back. No control lock |
| Cooldown | 16 t, its own (the plain rush keeps its 20) |
| Price | 30 mL, one pulse of `ferric_recoil`; band up to 45, 1.5 Temper a press |
| Fails | cannot pay: says so once and returns false, so the plain rush (25 mL) may still answer. Dry: 1.25x blood, strength x0.8. Water, leaves, glass panes and other non-sturdy faces are not kicked off. Nothing is placed or broken |

Not a recolour: the plain rush bursts along the motion, the tendon pulls toward a face, the cling holds one and its
leap goes along the look, the rime slide paves, the updraft lifts off the footing (Recoil never takes a press from
the footing), the Tenebris step blinks, Ductilis's signal step arrives beside a marked body. Recoil returns motion:
it banks what you bring into a wall, brakes a fall, and off a needled body pushes both apart, the one movement key in
the mod that is also a disengage.

## 3. Heavy families

Each family is one loadout entry on its baseline (framework Task 2). The forms' own `setKit` calls on
`blood_needle_lance`, `ferric_rampart` and `ferric_spikes` are deleted: the kit lives on the baseline.

Both heavies take Blood Shot's shape: while held, `hold` counts charge ticks at cadence 1 and pays nothing until tick
10. A release before tick 10 is the quick release, paid as one priced pulse of the gesture's owner through
`tryPerformVerbPulse` with a gesture price record (`GuardService`'s `ParryPrice` pattern). From tick 10 the hold's
own pulses begin. The cost to feel, written down for tuning: the hold's first needle, and the run, start half a
second later than today.

### The needle family (`blood_needle`; Fan L1, Lance L2): builds the count

One Sculpting, `NeedleVolleySculpting`, re-shaped into the family's heavy with a `forms(...)` table set in a static
block of `ManipulationInit`, as `BloodShotVolleySculpting.forms` is. Each gesture pays its own owner.

| Gesture | Form | What it does | Price, Temper |
|---|---|---|---|
| Quick release (under 10 t) | blood_needle | **burst**: 5 forged needles in a 6-degree cone, speed 6, base 0.4 (3 each at mastery 1, 15 in all) | 50 mL, one priced pulse of blood_needle; 40 t in `FerricCooldowns`; 2 Temper |
| Quick release, Fan chosen as the family's variant | blood_needle_fan | **fan**: 7 needles in a flat 50-degree arc, speed 6, base 0.4: a needle in each of a crowd | 60 mL through blood_needle_fan, 40 t; 2 Temper |
| Hold (from tick 10) | blood_needle (lance once unlocked) | needles hover, the first at tick 10, then one a 10 t pulse, up to 6; a full volley costs nothing to hold. Before Lance: plain forged needles (base **0.5**, speed 7, 4 each, no pierce). With Lance: barbed (0.75, speed 8, 6 each, pierce 3) | 17.5 mL a pulse through the hold's owner (35 mL a second, 1.5 Temper a second) |
| Release of the hold | same | looses every hovering needle at the aim. **Re-shape:** each needle homes on a needled body within 8 degrees of the aim and 24 blocks, turning at most 6 degrees a tick; with none, straight as today | paid while held |
| Full charge (6 hovering, with Lance) | blood_needle_lance | the pin: Slowness III for 20 t + 5 t per needle in the struck body, at most 45 t (`ForgedNeedleRules.LANCE_PIN_*`); reads the count, spends nothing | paid while held |
| Accent (attack button while held) | as the hold | looses one early with `HeldSkills.accentDamage`; it homes too | none beyond the needle's pulse |

Lodging: each volley lodges at most one needle in each body it reaches (section 2), so filling a body to the cap
takes three or five separate volleys or flicks, never one cast.

Fails: a release under 10 t with the burst on cooldown does nothing, said once. No target: needles fly straight.
Short blood: the hold stops forming needles and keeps the ones it has.

Why gestures, not a variant, for Lance: the lance only improves the hold, so it applies the moment it is unlocked.
The Fan is a real trade (one body, or a crowd lightly), so it is the family's one chosen variant.

Not a recolour: Blood Shot's family charges one bolt; this one stacks a volley that homes on the iron already laid.

### The Magnetism family (`sanguine_magnetism`; Rampart L1, Spikes L2): moves needled bodies

`heavy("sanguine_magnetism", Sculptings::magnetismFamily)` only; the kit's `guard(...)` entry is deleted, so the guard
key falls to the school's Retort (section 2). The heavy is `FerricRunSculpting`, re-shaped to take the quick release
and to resolve its forms.

| Gesture | Form | What it does | Price |
|---|---|---|---|
| Before Spikes is unlocked | sanguine_magnetism | the whole heavy is the pillar: while held, the pillar's placement ghost stands at the aim (client-only, from `FerricPlacement`'s own check; red where it would refuse) and the HUD names "Pillar"; the release raises it at any hold length | as the quick release |
| Quick release (under 10 t, Spikes unlocked) | sanguine_magnetism | raises its **pillar** at the aimed floor, as the R cast does. Re-shape: pull 0.22 x (1.5 + 0.15 n) on a needled body (1.5 bare Lodestone, as today; 2.25 at 5); a needled body drawn within 1.3 is **pinned** against the pillar, its motion cut to 0.1 for 10 t a needle, needles spent as it is pinned. The crush stays flat as built (4, or 6 on Lodestone, x Mastery) | 385 mL, one priced pulse of sanguine_magnetism; 140 t in `FerricCooldowns`; 5 Temper. On cooldown: nothing, said once |
| Hold (from tick 10) | ferric_spikes | the **run** of blades through the ground (0.45 a tick, as built, pace 0.7). Re-shape: the head turns toward a needled hostile within 4 blocks and 60 degrees of the look, at most 20 degrees a tick. A bite deals 3 x Mastery as built and lays Lodestone 120 t, and moves nothing: no carry, no added knockback. On a needled body the bite **forks** the run through its iron (the fork rule below) | 25 mL a 10 t pulse through ferric_spikes (50 mL a second, 2 Temper a second); forks ride the pulse |
| Accent | ferric_spikes | erupts 3 standing blades at the head (80 t), as built, **plus one blade under each needled body within 6 of the head, at most 3**, which throws it up 0.4 + 0.1 per needle (times 1 - knockback resistance), needles spent; contact damage as the run's standing blades. Then the run is spent for 30 t | inside the run's pulse |
| Guard | none of its own | the school's Retort guard (section 2), as for every Ferric family | the Retort's |

**The fork rule** (`FerricRunRules.forks`, pure; the forks are server-side heads in `FerricRunSculpting`'s session):

| | |
|---|---|
| When | the run's **main head** bites a needled body that has not forked this run |
| Targets | other living bodies within 6 blocks of the bitten one that are needled, that the caster `canHarm`, and that no fork of this run has already taken; nearest first |
| How many | one fork a target, at most one a needle in the bitten body, at most 6 forks a run. **One needle is spent a fork launched**; needles with no target to go to stay in the body |
| A fork | a narrow run of its own, born under the bitten body's feet: 0.6 a tick along the ground (climb 1, drop 2, as the run), homing on its one target at up to 30 degrees a tick, life 16 t. It bites its target once for the run's bite (3 x Mastery, Lodestone 120 t) and sinks. It does not steer by the look, cannot be accented and never forks: only the main head forks |
| What it leaves | the fork's target keeps its needles (a blade is not a needle: the "other Ferric hits" rule), so a forked-to body is still a handle for the pillar, Recoil or the Collapse, and can fork again later if the main head reaches it |
| Fails | a target that moves more than 10 blocks from the fork, dies, or leaves `canHarm` sinks the fork; its needle is not returned. The run ending (released, short of blood, accented) sinks its forks at once |
| Nothing moves | neither the bitten body nor any forked-to body is moved by a bite. A needled body stays where it is |

Not a recolour: the run is the only ground-travelling bite in the mod, and it moves no body. The Animus tide rolls an
unsteered crest that **carries** what it meets; the run is steered, cuts, and leaves every body where it stands. Its
iron is a road, not a handle: the bite turns the needles in one body into forks that cross the ground to the others.
Mortem's communion is a held tether that drains from one afflicted body to three more, re-picked each pulse; Ductilis's
storm and signal step hop instantly from charged body to charged body. A fork is a visible thing on the ground that
crawls at blade pace, can be outrun or left behind by a jump down, bites once, and costs the needle that sent it. The
pillar pulls at range and pins.

### Auxiliary pins that read the count (no family)

| Memory | Why a pin | Re-shape |
|---|---|---|
| lodestone_collapse | a 70 t charged burst with a 140 t cooldown would lock the hold for 3.5 s | keeps its +4 x charge for Lodestone; a needled hostile is caught at the charge's radius **+1 block a needle** (at most +5) and dragged in with the rest, needles spent (`SchoolCombatEvents`, the `lodestone_collapse` branch). No per-needle damage |
| iron_choir | a held channel that is also a buff | none: its seeking needles are forged and player-owned, so they lodge, at most one a body a pulse |
| ironhearted | a stored absorb pool | none |
| ferric_rampart | its R cast raises a whole 5-wide wall at once for 200 t: a placed construct, not a held move, and the swept guard form is retired | none; the R wall stays as built (blocks bodies, destroys hostile shots, lets the caster's through) |
| iron_retort (R), ferric_spikes (R), blood_needle and its forms (R), sanguine_magnetism (R) | their R casts, each equipped alone only with a pin | none |

## 4. New manipulations

### `ferric_recoil`, "Ferric Recoil"

| Field | Value |
|---|---|
| Registry | `MANIPS.register("ferric_recoil", () -> new FerricRecoilManip("ferric_recoil", 30, 10, 0, EnumManipulationType.QUICK, EnumManipulationRank.MEDIOCRITAS, EnumBloodTemper.FERRIC, EnumVeinSections.LEGS).setSecondaryTend(EnumBloodTemper.ANIMUS).setCooldownTicks(16).setDrudgeAction(DRUDGE_UNSUPPORTED, Component.translatable("manipulation.hemomancy.ferric_recoil.drudge")).setKit(() -> MovesetKit.of().move(FerricRecoilMove::new).build()))` then `registerSchool(FERRIC, MOVE, ferric_recoil)` |
| Why Mediocritas | the `MOVE` target is D3 or sooner; Ferric's Mediocritas row is axe, pickaxe, staff, the verbs, Lode Draw and Iron Retort, so Retort is its only combat memory there. Recoil gives D1 a second, and with the flick (D0) and the Retort guard (D1) a full school set by D1 |
| R cast | `FerricRecoilManip.perform`: the same decide through `FerricRecoilRules`, pushed through `MoveService.push`, so a pinned Recoil works with the Staff planted in a rite. Burns Temper as a Mediocritas R cast (3.5) |
| Role | `SCHOOL` (registered school owner, kit has no `HEAVY`): no slot, never on the ring, pinnable |
| Memory item | `ItemInit.registerBloodMemoryItem("memory_ferric_recoil", ManipulationInit.ferric_recoil)` |
| Loom recipe | `src/main/resources/data/hemomancy/recipe/memory_weaving/memory_ferric_recoil.json`: catalysts `[{"item": "minecraft:piston"}]`, enzymes ferric 2, animus 1, others 0, blood 150, result `hemomancy:memory_ferric_recoil`. Base Loom; no Ferric recipe uses a piston (signature unique) |
| Tree | `register("ferric_recoil", 970, 115, "iron_retort")` in `ManipulationTreeInit` (free spot between Retort at 920,50 and Lode Draw at 960,250) |
| Liber | `data/hemomancy/books/libersanguinium/manipulations/pages/ferric.json`: "Ferric Recoil (QUICK): the movement key banks you off the wall you run at, brakes a fall when you aim down, or shoves a needled body away and you with it." |
| Lang | `hemomancy.manipulation.ferric_recoil` "Ferric Recoil", `.desc`, `.moveset.move`, `item.hemomancy.memory_ferric_recoil`, `manipulation.hemomancy.ferric_recoil.drudge`, `message.hemomancy.ferric_recoil.short`, the Mnemonist inquiry lines and `data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_ferric_recoil.json` |
| Sound | `manipulation.ferric_recoil.cast` in `ManipulationCastSounds.CAST_EVENTS` and `PLAYER_CASTS`; `sounds.json` aliases a vanilla cue at a safe level until a Game Audio Pro edit (a dull iron thud with a wet tail; no bell, brass or copper) with a `SOUND_CREDITS.md` row |
| Vesper | `excluded("ferric_recoil", "a movement move")` in `VesperManipulationCoverage.TABLE` |
| Echo | `FerricEchoCasts.register("ferric_recoil", ...)`: the kick cue at the Loom |
| Icon | `assets/hemomancy/textures/item/memories/memory_ferric_recoil_overlay.png` from a new `tools/model_export/ferric_moveset_sprites.py` (a boot-sole print with two outward barbs, Ferric palette of the needle overlay); item model with `memory_blank` + overlay |
| Snapshots | `frozen/registry-ids.txt` (manipulation, item, sound event), `frozen/creative-tab-order.txt` |

No other new manipulation: the flick and the needle family sit on Blood Needle, the guard on Iron Retort, and both
heavies on families that exist.

## 5. Re-ranks, merges, retirements

| Change | Reason |
|---|---|
| No re-rank | every school owner already meets its target (flick D0 <= D1; Retort D1 <= D3; Recoil D1 <= D3) |
| School `GUARD` is `iron_retort`, not the framework's placeholder `ferric_rampart` | the swept wall as a school guard is Congeatio's school guard in iron |
| **Retired: the swept iron guard wall** (`FerricRampartSculpting`, the Magnetism kit's `guard("ferric_rampart", ...)`, the `Sculptings::ferricRampart` factory) | kept as the Magnetism family's own guard it was still Congeatio's swept wall in iron for anyone with Magnetism active (the cross-school read). The Magnetism family guards with the Retort; Ferric Rampart keeps its R wall as a pin and stays the family's level-1 mastery form with no gesture. The deleted class goes to the untracked `removed_assets/` (the owner's rule). This also ends Ferric's BM-2 stand-in question: the Retort is a school guard and already falls to the plain block |
| **Retired: the run's drag** | a front along the ground that picks a body up and carries it is the Animus tide's whole point. The bite now forks through the iron and moves nothing; Ferric already moves needled bodies four ways (pillar pin, accent throw, Recoil shove, Collapse pull) |
| The Vein-Mason's "walls" lesson (`CoreLoopLessons`, `anchorite` / `walls`) changes its iron card | its `iron.line1` / `iron.line2` teach the swept iron wall and `CoreLoopLessonNumbersTest` pins "twelve blocks" to `FerricRampartSculpting.MAX_SEGMENTS`. Rewritten (in the Vein-Mason's sheet in `docs/NPC_VOICES.md`, with their briefs): Ferric Rampart, pinned, raises its whole iron wall at once and it stands ten seconds (pinned to `FerricBarrierManip.RAMPART_DURATION_TICKS / 20`); sneak and hold with a Ferric memory chosen and the guard is the Retort. `walls.line1` ("Two memories raise walls as a guard") becomes one guard wall (ice) and one cast wall (iron). The lesson keeps its id, Degree and Liber pages; `second_sculptings_walls.json` loses the swept iron wall |
| `blood_needle_lance`, `ferric_rampart`, `ferric_spikes` lose their own `setKit` | a family is one entry on its baseline; the kit moves to `blood_needle` and stays on `sanguine_magnetism`. `MovesetFamilyGameTests` that select a form alone are moved to the baseline |
| Lodestone gains a needle count beside its levels | the school needs a handle to load and use. Levels and depth stay 1, so the SS-3 depth scale, the Sheolic charge ruling and Hemorath's tear pacing are untouched. The count's cap follows SS-1 (3, 5 in a full Edacious set): recorded as an extension of SS-1 under the school-state rulings in `docs/MANIPULATIONS_AND_CASTING.md` and as a builder's call in `docs/OPEN_QUESTIONS.md` |
| Pillar, accent, Collapse bonuses become motion per needle; the run's becomes forks | the pillar's and Collapse's flat Lodestone damage stays; what scales with needles is pull, pin, throw and reach on the needled body, and the number of other bodies the run reaches |
| No merges; no memory retired | the two retirements above are moves, not memories |

## 6. Looks

All on the Ferric materials: iron on `FerricDuctilisRenderTypes.IRON` (the `ferric_plate` shader, solid pass), blood
and glow on the flow pass, written through `MaterialQuads` with `seedTile`. Base white, accents `0xFFD2C4` core and
`0x7A1020` clot. Hematic iron and bone tones only. No copper, no rings, no field-line hoops, no vanilla particles. Each
new class is a `final`, package-private, static-only class in `client/render/world/` with `handles(Form)` and
`draw(...)`, hooked in `ManipulationVisualRenderer` before the shared tiers; timing in a pure rules class beside the
manipulation.

### `NeedleFlickGeometry` (Form `NEEDLE_FLICK`, body-anchored, at the Staff's head)

| Phase (t) | Layer |
|---|---|
| 0 to 2, forge | a blood bead runs up the shaft from the grip hand to the head (`HeldWeaponPose.top`, `CellHandStreams.staffHead`; ribbon, smoothstep) and hardens there into one square-section flechette |
| 2 to 3, snap | the head ticks forward (easeInOutCubic) and the ribbon behind the bead breaks; a thin pale core streak from the head along the look |
| 3 to 8, fray | the broken ribbon frays upward along the shaft, widths grow, alpha falls; two clot droplets fall from the head |

First and third person share the anchor through `HeldWeaponPose`. The needle in flight is the entity's own
`BloodNeedleRenderer`. The palm (`FirstPersonPalm`) stays only for the R cast from a cell hand.

### Lodged needles (the LODESTONE case of `SchoolStateMarks`, no new pass)

`SchoolStateVisuals` already draws `SchoolStateMarks.lodestone` in its solids pass. Its LODESTONE case becomes: at 0
needles, today's mark (bare Lodestone); at 1 or more, `SchoolStateMarks.needles` **in place of** the mark, one shaft a
needle, so one body never wears two looks. Layers per needle, back to front: a dark clot bead at the wound; the iron
shaft at a point on the body's upper two thirds; a pale core line down the shaft; a quiver of the tail on the body's
hurt time. Each shaft's point and angle are seeded from the body's entity id and the needle's slot index (no arrival
direction is synced). Phases, timed in `common/manipulation/ferric/LodgedNeedleRules`: **arrive** 0 to 3 t (the shaft
sinks in with a `sin` overshoot, when the synced count rises), **hold** (static, seeded tail flicker), **spent** 0 to
6 t on the `NEEDLE_SPENT` cue (each shaft rips out along its normal and frays into droplets: what every spender
shows). Drawn within 32 blocks, hidden for invisible bodies.

### `IronRetortGuardGeometry` (Form `RETORT_GUARD`, body-anchored): the barbs

The forearm stays bare, so the plain block keeps its silhouette.

| Phase | Layer |
|---|---|
| raise, 0 to 4 t | blood leaves the Body section and hardens into a collar of short iron spine buds over chest and shoulders (smoothstep, staggered) |
| held | for each melee striker within 4 blocks that carries needles, one spine a needle rises from the collar and points at it, lengthening as its count grows (read from the synced entry); buds breathe on a heartbeat (`pow(max(0, sin(time * 0.6)), 4)`), seams blood-dark |
| turned hit, 0 to 6 t | the spine nearest the striker fires: a short iron streak with a blood sheath to the striker, and a new bud grows in its place |
| repel, 0 to 8 t | every spine aimed at the striker fires at once (overshoot recoil of the collar); a separate burst form `RETORT_REPEL` at the striker as its needles rip out |
| lower, 0 to 6 t | the spines soften back into blood and fray as droplets |

Distinct from `BloodGuardGeometry` (a shield of blood on the forearm), from Ironhearted's plates over blood
(`FerricDuctilisGeometry`, `IRON_HEART`) and from the R cast's `RETORT` case.

### `FerricRecoilGeometry` (Form `FERRIC_RECOIL`, at the push point)

| Phase (t) | Layer |
|---|---|
| 0 to 2, strike | at the face: a print of iron plates spreads over the face's plane from the contact point (cards laid flat, not camera-facing); on a body, the print sits on its hide where a needle was |
| 2 to 6, push | a blood ribbon from the caster's soles (kick) or palm (shove) to the print, stretched and thinning as they part |
| 6 to 14, fray | the print cracks into plates that drop with gravity; the ribbon frays upward |

### Re-shaped moves (additions to their existing classes, no shared class)

- The run's forks (in `StrandSchoolGeometry.ironSpikes`, the run's own look, which is otherwise unchanged; timing in
  `FerricRunRules`). Each fork is sent once at launch as a cue of a new Form `IRON_FORK` (origin, target id) through
  the manipulation-visual cue the other forms use, so no payload is re-laid out and no new pass is added; the client
  runs the crawl toward the target's interpolated feet:
  | Phase (t) | Layer |
  |---|---|
  | 0 to 3, dive | one shaft in the bitten body plays a variant of `spent`: it rips out **downward**, along the body's leg line, and sinks into the ground at its feet (`sin` overshoot as it goes under); a clot bead stays at the wound |
  | 3 to life end, crawl | the run's blade trail at 0.55 scale (narrower, lower blades than the main head), and at its head the needle's own shaft, point first, riding just above the ground: the player sees the needle go to its next body. Blades behind it settle back into the ground over 6 t, as the run's do |
  | bite, 0 to 5 | the shaft drives up into the target at the shins (easeOutBack) and the fork's last three blades stand and crack; the target's own lodged shafts quiver once on its hurt time |
  | sink, 0 to 6 | a fork that lost its target: its blades fold down and its shaft frays into droplets where it stopped |
  The bitten body itself shows nothing else: it is not pulled, lifted or carried, so no motion layer is drawn on it.
- The pillar's pin: the pinned body's shafts bend toward the pillar and take `spent` as the pin starts.
- The volley's homing: needles in flight are the entity renderer; no new class.
- The Rampart's R wall: as built (`FerricDuctilisGeometry`, case `WALL`). The `SEGMENT` case is left only if another
  caller still uses it; otherwise it goes with the swept guard.

## 7. Build list

### Create

| File | What |
|---|---|
| `common/manipulation/ferric/LodgedNeedles.java` | `count(body)`, `lodge(caster, body, volleyId)` (player-owned only, once per body per volley), `spend(body, n)` over `SchoolStates.needles`; sends `NEEDLE_SPENT` |
| `common/manipulation/ferric/LodgedNeedleRules.java` | pure: cap by Edacious, `lodge`, `spend`, other hits keep the count, pillar pull and pin, throw and Collapse reach per needle, the shaft phases |
| `common/manipulation/ferric/FerricCooldowns.java` | the session map of gesture cooldowns, cleared through `TransientServerStateEvents` |
| `common/manipulation/ferric/NeedleFlickStrike.java`, `NeedleFlickRules.java` | the light strike; numbers and visual phases |
| `common/manipulation/ferric/IronRetortGuardSculpting.java`, `IronRetortGuard.java`, `IronRetortGuardRules.java` | the guard Sculpting, the defender-stage entry and session map (cleared through `TransientServerStateEvents`), pure cut/repel rules |
| `common/manipulation/ferric/FerricRecoilManip.java`, `FerricRecoilMove.java`, `FerricRecoilRules.java` | the R cast, the `MoveStrike`, pure decide and velocity |
| `client/render/world/NeedleFlickGeometry.java`, `IronRetortGuardGeometry.java`, `FerricRecoilGeometry.java` | Looks |
| `src/main/resources/data/hemomancy/recipe/memory_weaving/memory_ferric_recoil.json`, `assets/hemomancy/models/item/memory_ferric_recoil.json`, the overlay PNG, `data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_ferric_recoil.json` | data and assets |
| `tools/model_export/ferric_moveset_sprites.py` | the overlay |
| `src/gameTest/java/com/vincenthuto/hemomancy/gametest/MovesetFerricGameTests.java` | over `MovesetFixtures` |

### Change

| File | Change |
|---|---|
| `common/init/ManipulationInit.java` | register `ferric_recoil`; `blood_needle` kit: `light(new NeedleFlickStrike("blood_needle"))` + `heavy("blood_needle", Sculptings::needleFamily)`; delete the kits on `blood_needle_lance`, `ferric_rampart`, `ferric_spikes`; `sanguine_magnetism` heavy owner to itself (`Sculptings::magnetismFamily`) and its `guard("ferric_rampart", ...)` deleted; `iron_retort` kit `guard("iron_retort", Sculptings::ironRetortGuard)`; `registerSchool(FERRIC, LIGHT, blood_needle)`, `(GUARD, iron_retort)` in place of `ferric_rampart`, `(MOVE, ferric_recoil)`; `NeedleVolleySculpting.forms(...)` and the Magnetism forms in a static block |
| `common/manipulation/verb/Sculptings.java` | `needleFamily` (replaces `needleLanceVolley`), `magnetismFamily` (replaces `ferricSpikesRun`), `ironRetortGuard`; `ferricRampart` deleted |
| `common/damage/SchoolCombatState.java` | `Entry.needles`, saved and loaded under `needles` |
| `common/damage/SchoolStates.java`, `SchoolStateRules.java` | `needles`, `setNeedles`; `cap` raises LODESTONE as it raises Pressure and Rime; levels and depth of LODESTONE unchanged |
| `common/entity/projectile/BloodNeedleEntity.java` | a forged, player-owned needle's living hit calls `LodgedNeedles.lodge` with its volley id; `seek(target, turnDegrees)` for volley needles |
| `common/manipulation/ferric/NeedleVolleySculpting.java` | Blood Shot's hold shape (count to 10 t, pay nothing), priced quick-release burst or chosen Fan, plain hold at base 0.5 before Lance, homing release, per-needle pin |
| `common/manipulation/ferric/FerricRunSculpting.java`, `FerricRunRules.java` | pillar before Spikes and on a quick release (priced pulse, `FerricCooldowns`), the run from tick 10, seek, the fork rule (targets, one needle a fork, 6 a run, fork travel, homing, life and sink, forks never fork; forks held in the run's session and sunk with it), accent blades that throw needled bodies |
| `client/` HUD and ghost draw for the Magnetism hold before Spikes | the pillar's placement ghost and the "Pillar" name (in the framework's moveset HUD layer) |
| `common/manipulation/ferric/FerricRampartSculpting.java` | **deleted** (moved to the untracked `removed_assets/`); the R wall (`FerricBarrierManip`, `FerricRampartEvents`, `FerricConstructEntity`) is unchanged |
| `src/gameTest/java/com/vincenthuto/hemomancy/gametest/SecondSculptingsGameTests.java` | delete `ferricRampartSweepsAJoinedWallAndRaisesNothingOnABody`, `ferricRampartRefusesUnpaidPastTwelveSegments` and `anAwakenedSigilStillTakesTheFerricRampart` (each drives the swept Sculpting) |
| `common/entity/npc/dialogue/CoreLoopLessons.java` (row unchanged), `assets/hemomancy/lang/en_us.json` `hemomancy.anchorite.craft.walls.line1`, `.iron.line1`, `.iron.line2`, `assets/hemomancy/dialogue_briefs/artificer_anchorite_clinical.json` (their briefs), `src/test/java/com/vincenthuto/hemomancy/common/entity/npc/dialogue/CoreLoopLessonNumbersTest.java` (the iron line pins the R wall's ten seconds to `FerricBarrierManip.RAMPART_DURATION_TICKS`, not `MAX_SEGMENTS`), `data/hemomancy/books/libersanguinium/manipulations/pages/second_sculptings_walls.json` | the walls lesson's iron card and its Liber page, written in the Vein-Mason's sheet (`docs/NPC_VOICES.md`) |
| `common/manipulation/ferric/SanguineMagnetismManip.java`, `common/entity/summon/EntityIronPillar.java` | per-needle pull and pin; crush unchanged |
| `common/damage/SchoolCombatEvents.java` | Collapse reach per needle |
| `common/manipulation/ferric/ForgedNeedleRules.java` | pin per needle, burst, fan and hold numbers |
| `common/damage/DamageStages.java` | the Retort guard defender entry |
| `common/manipulation/moveset/MoveService.java`, `GuardService.java` | `push(player, velocity)`; the plain block's projectile rule callable by the Retort at its own price |
| `common/manipulation/ManipulationVisuals.java`; `client/render/world/ManipulationVisualRenderer.java`; `client/render/world/SchoolStateMarks.java`, `SchoolStateVisuals.java` | forms `NEEDLE_FLICK`, `RETORT_GUARD`, `RETORT_REPEL`, `FERRIC_RECOIL`, `NEEDLE_SPENT`, `IRON_FORK`; hooks and `bodyAnchored`; the LODESTONE case draws shafts in place of the mark; `StrandSchoolGeometry.ironSpikes` gains the fork's dive, crawl, bite and sink |
| `common/init/ItemInit.java`, `ManipulationTreeInit.java`, `client/render/tile/harbinger/crafting/echo/FerricEchoCasts.java`, `common/entity/boss/endgame/VesperManipulationCoverage.java`, `common/manipulation/ManipulationCastSounds.java` | section 7 of the progression survey for `ferric_recoil` |
| `assets/hemomancy/lang/en_us.json` | new `.moveset.light` and `.moveset.heavy` on `blood_needle`, `.moveset.guard` on `iron_retort`, `.moveset.move` on `ferric_recoil`; rewrite `sanguine_magnetism.moveset.heavy` for the gestures (the run forks through needled bodies); delete `sanguine_magnetism.moveset.guard`, `blood_needle_lance.moveset.heavy`, `ferric_spikes.moveset.heavy`, `ferric_rampart.moveset.guard`, and the swept wall's refusal line ("... blocks of your iron already stand.") |
| `data/hemomancy/books/libersanguinium/manipulations/pages/ferric.json` | the needle and Magnetism lines rewritten as families with their gestures (no Lance or Spikes entry of its own); Ferric Rampart's line names only its pinned wall; the flick, Retort guard, Recoil and needle lines |
| `src/test/java/com/vincenthuto/hemomancy/architecture/CoreLoopTeachingGuardrailTest.java` | its kit pattern also matches `\.move\(` (today only `move(MovePart.`), unless framework Task 1 already widened it |
| `assets/hemomancy/sounds.json`, `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt` | sound, snapshots |
| `docs/HEMOMANCY_REFERENCE.md`, `docs/MANIPULATIONS_AND_CASTING.md` (school-state rulings: the needle count and its SS-1 cap), `wiki/School-Combat.md`, `wiki/Blood-Systems.md`, `docs/CORE_LOOP.md` and the teaching ledger, `docs/OPEN_QUESTIONS.md` | the needle count, the Ferric moveset, the roster count (Ferric 20), builder's calls |

### JUnit

| Test | Asserts |
|---|---|
| `common/manipulation/ferric/LodgedNeedleRulesTest` | +1 to a cap of 3, 5 raised; one per body per volley; a non-needle hit keeps the count; spend to 0 leaves Lodestone; pillar pull 1.5 bare, 1.65 at 1, 2.25 at 5; Collapse reach +1 a needle to +5 |
| `common/manipulation/ferric/FerricRunForkRulesTest` | forks = min(needles, needled targets within 6), nearest first, never the bitten body or a taken target, at most 6 a run; one needle spent a fork, the rest stay; a bitten body forks once a run; a fork never forks; a fork's bite leaves its target's count; sink beyond 10 blocks or at 16 t; no velocity is given to any bitten body |
| `IronRetortGuardRulesTest` | cut 0.30, 0.42, 0.54 at 0 to 2, 0.66 at 3 and 4; repel at the caster's cap (3, or 5 raised), once a striker per 20 t |
| `FerricRecoilRulesTest` | shove before kick before nothing; a touched face returns nothing; floor only airborne; wall needs speed into the face and mirrors it, outward part 0.7 to 1.2; strength 1.0 to 0.6; dry x0.8 |
| `NeedleFlickRulesTest` | price 8, cooldown 8, damage 3 x mastery; phase constants ordered |
| `NeedleVolleyGestureRulesTest` | quick release under 10 t; burst 50 mL and 40 t, fan 60 mL; hold base 0.5 before Lance; the hold beats the flick per second |
| `common/damage/LodestoneDepthTest` (new) | Lodestone levels and depth are 1 at every needle count |
| `client/render/world/FerricMovesetVisualSourceTest` | the three geometry classes are hooked before the shared tiers, `RETORT_GUARD` and `NEEDLE_FLICK` are body-anchored, the LODESTONE case of `SchoolStateMarks` draws needles in place of the mark, no new `WorldEffectDispatcher` pass, no vanilla `ParticleTypes` |
| Existing, kept green | `MovesetGuardrailTest`, `SculptingGuardrailTest`, `CooldownTierGuardrailTest`, `MovesetLoomCoverageTest`, `EngramRecipeSweepTest`, `MemoryWeavingRecipeResourceShapeTest`, `MemoryOverlayResourceTest`, `LangCoverageTest`, `CoreLoopTeachingGuardrailTest`, `LiberPageRegistrationGuardrailTest`, `ManipulationTreeCoverageSourceTest`, `VesperManipulationCoverageTest`, `EchoCastCoverageTest`, `ManipulationCastSoundsTest`, `MnemonistMemoryInquiryCoverageTest`, `ManipulationFamilyRegistryTest` (counts unchanged: 12 and 29) |

### GameTests (`MovesetFerricGameTests`)

| Test | Asserts |
|---|---|
| `flickLaysOneNeedleAHit` | three flicks on a husk: needles 1, 2, 3, levels 1; 8 mL each paid through `blood_needle` |
| `flickWakesOnlyWithBloodNeedleKnown` | unknown: the plain whip tap answers |
| `flickOnCooldownDoesNotFallToTheWhip` | two clicks 2 t apart: one needle, no strand cue |
| `needlesCapByEdaciousAndFallOutTogether` | four flicks read 3; in a full Edacious set six read 5; at 160 t all gone with Lodestone |
| `otherFerricHitsKeepTheCount` | 3 needles, a Living Axe hit: still 3 |
| `axeFieldLaysBareLodestone` | a husk in the Living Axe's Lodestone field: Lodestoned, 0 needles; the volley does not home on it, Recoil does not shove it |
| `entityNeedlesNeverLodge` | a Will's Blood Needle volley on a player: Lodestone, 0 needles |
| `needlesAreNotLevels` | 5 needles: Sheolic charges read 1; `SheolicCharges.takeOne` ending Lodestone clears the needles |
| `hemorathTearsOnePatchPerLodestone` | a burst and three flicks on Hemorath tear one patch, when Lodestone is laid, not one a needle |
| `quickReleaseFiresTheBurstOrTheChosenFan` | 5 needles in a cone, 50 mL through `blood_needle`, one needle lodged; with Fan chosen, 7 across the arc, 60 mL through the fan |
| `quickReleaseFormsNoNeedleFirst` | a 6 t tap pays only the burst, no hold pulse |
| `heldNeedlesBeforeLanceArePlain` / `heldNeedlesWithLanceArePiercing` | first needle at tick 10; 4 a needle, no pierce; then 6, pierce 3 |
| `volleySeeksANeedledBody` | a needled husk 6 degrees off the aim takes the volley; an unneedled one beside it does not |
| `fullLanceVolleyPinsLongerPerNeedle` | Slowness duration 20 + 5 x n, at most 45; needles not spent |
| `magnetismHoldBeforeSpikesRaisesThePillar` | Spikes unknown, a 30 t hold: no run, the pillar on release |
| `magnetismQuickReleaseRaisesThePillar` | a tap spawns the caster's pillar and pays 385 through `sanguine_magnetism` |
| `pillarPinsANeedledBodyPerNeedle` | a 2-needle husk pinned 20 t at the pillar, needles 0; crush as built |
| `runSeeksANeedledBodyAndLeavesItStanding` | the head turns to a 3-needle husk; the bite deals 3 x mastery; the husk (no AI, no knockback from the bite) has not moved |
| `runForksThroughTheIron` | husk A with 3 needles, husks B and C with 1 needle each within 6 of A, husk D unneedled: the bite on A sends two forks, A keeps 1 needle; B and C each take one fork bite (3 x mastery, Lodestone) and keep their 1 needle; D is untouched; no husk has moved |
| `forksNeverFork` | B bitten by a fork with 3 needles and a needled E beside it: no fork from B; E untouched until the main head reaches B |
| `forkSinksWhenItsTargetFlees` | B moved 12 blocks off before the fork arrives: the fork sinks, A's spent needle is not returned, B takes nothing |
| `runAccentThrowsEachNeedledBody` | three needled husks within 6: three extra blades, each husk lifted by its count |
| `magnetismFamilyGuardsWithTheRetort` | Magnetism active, needle family not equipped, Retort known, aimed at a zombie: the Retort's cut and barb; aimed at a wall: the plain block, no iron segment rises |
| `rampartIsAPinOnly` | `ferric_rampart` pinned: R raises the 5-wide wall for 200 t, as built; sneak-hold with Magnetism active raises nothing of Rampart's |
| `retortGuardCutsMorePerNeedleAndBarbs` | a zombie with 0 then 2 needles: cuts 0.30 then 0.54; its count rises each hit |
| `retortGuardRepelsAtTheCap` | a striker at 3 needles: blow deals 0, thrown back, takes 4.5, needles 0; in a full Edacious set at 5, takes 7.5 |
| `retortGuardHalvesFrontalArrows` | a skeleton within 6 while the Retort is raised: the arrow is halved, paid at the plain block's price |
| `retortGuardFallsToThePlainBlock` | aim at the air: the plain block halves the frontal hit |
| `retortGuardDropsToPlainWhenShort` | an unpayable pulse lowers the Retort; the plain block answers the same hold |
| `recoilBanksOffAWall` | running at a wall 3 blocks off: horizontal speed mirrored, 30 mL through `ferric_recoil` |
| `recoilAtATouchedWallRushesAndClings` | standing against a wall, key pressed and held: the plain rush answers, the cling latches at the delay, nothing paid through `ferric_recoil` |
| `recoilOffTheFloorOnlyWhileAirborne` | standing, aimed down: the plain rush; falling from 10 blocks, aimed down: fall distance 0, no fall damage |
| `recoilShovesANeedledBodyAndSpendsOne` | both move apart; the count drops by one |
| `recoilWithNothingInReachRushesPlainly` | the plain rush pays 25 through Blood Rush |
| `ferricRecoilIsLearnedAtDegreeOne` | woven at the base Loom; the Brazier refuses at D0, grants at D1 |
| `collapseReachesFurtherPerNeedle` | a 4-needle husk 4 blocks beyond the charge's radius is dragged in; needles 0; Lodestone bonus as built |
| `pickaxeFormTakesTheRetortGuardAndRecoil` | with the Living Pickaxe out, guard and movement are Ferric's |
| `schoolMovesAnswerForTheMagnetismFamily` | Magnetism active, needle family not equipped: flick, Retort guard, Recoil |

### Review shots (`movesetTuningClient`, a Ferric yard: husks, a wall, a ledge, a skeleton)

First and third person each: the flick forming at the Staff's head; a husk with three lodged needles at rest and as
they rip out; the volley homing; the run turning onto a needled husk and forking through it to two more (the shafts diving
into the ground, the forks crawling with a needle at their heads, the bites), and the accent's throw; the pillar's
ghost before Spikes and its pin; the Retort guard raised with Magnetism active; the Retort guard's collar with spines aimed at a needled
zombie, a turned hit and the repel; Recoil banking off a wall, braking a fall, and the shove. Plus the Reliquary's
Ferric drawer with its moveset row (flick, Retort, Recoil lit) and the needle family's tooltip, and an onlooker still
of the Retort guard through `tools/review/review-onlooker.ps1`.

### Risks left to the build

- The Living Axe's use toggles its state with or without sneak; whether it then keeps its own guard is the framework's
  weapon-form ledger to decide.
- Ferric Rampart stays the Magnetism family's level-1 mastery form but fills no gesture, so reaching level 1 opens
  nothing new in the family (the R wall is learned at the Brazier, not by mastery). A builder's call for
  `docs/OPEN_QUESTIONS.md`: leave it, or give level 1 a gesture that is not a line of standing blocks. Ferric's old
  BM-2 stand-in question (a family wall aimed at a creature) is gone with the swept wall.
- Forks are server heads riding one run; six at most a run and sunk with the run keep them bounded. Watch a crowd of
  needled bodies in play for readability: six forks at once may read as noise beside the main head.
- Bosses carry needles like anything else (cap 3, 5 only for an Edacious caster); the pin, shove and throw answer to
  knockback resistance, so a boss mostly gives the Retort's repel and the volley's homing. Watch it in play.
- `VerbPresence` must tell onlookers when the Retort guard is up, and its turned-hit and repel cues go to trackers.

## Critique answered

All eighteen findings of the 2026-11-26 critique were checked against the code and taken; none is rejected. The
blockers are gone by construction: the needle count is its own field (1), and Recoil yields a touched face to the plain
rush and cling (2). The should-fix items are in the sections above: Blood Shot's hold shape and priced quick releases
(3), `levels` untouched so Sheolic and Hemorath read as before (4), the SS-1 cap (5), needles as motion handles with
one damage cash-in (6), one lodge per body per volley and the re-priced burst and hold (7), the floor brake and wall
bank (8), the grip-only Rampart (9; the swept guard was later retired, below), the Retort's projectile halving and a reachable cut limit (10), the barb collar
(11), shafts in `SchoolStateMarks` seeded by body and slot (12), the Staff-head flick (13), and the lang, Liber and
guardrail rows (14). Notes taken: player-owned needles only (15), the shove not predicted (16), `MoveService.push`
(17), the pillar ghost before Spikes (18).

The cross-school read of the same day (all eight designs side by side) found two Ferric moves that were another
school's, and both were changed here, not there. (a) The run's drag carried a needled body along the ground, which is
the Animus Hematic Tide's whole point: the drag is gone, the bite moves nothing, and a needled body's iron now forks the
run toward the next needled bodies, one fork a needle, so the count is a road to other bodies rather than a carry
(section 3, the fork rule; told apart there from Mortem's communion and Ductilis's hops). (b) The Magnetism family's
swept iron wall was Congeatio's Glacial Rampart in iron for anyone with Magnetism active: the swept guard is retired,
every Ferric family guards with the Retort, and Ferric Rampart keeps its R wall as a pin. The Vein-Mason's walls lesson,
its number pin and the three SecondSculptings GameTests that taught or drove the swept iron wall change with it
(sections 5 and 7).
