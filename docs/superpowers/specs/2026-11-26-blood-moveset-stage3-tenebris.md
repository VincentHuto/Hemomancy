# The blood moveset, stage 3: Tenebris

Status: **school design, 2026-11-26, revised after critique the same day.** Built without a per-school approval gate,
on the owner's standing instruction of the same day. Nothing built yet. Every number is a first value. Everything here
is the writer's call and goes to `docs/OPEN_QUESTIONS.md` as a builder's call when built.

Framework: [stage 3 families](2026-11-26-blood-moveset-stage3-families-design.md). Survey:
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/tenebris.md` (10 memories with primary Temper Tenebris).

## The school's loop

Tenebris already has three things, and every slot below feeds them:

- **Shade**, the ground it fights on: raw light 7 or less, or synthetic dark (Black Veil, Eclipse Well, a field of
  dark, a carried dome). After this design every Tenebris reader asks one rule for it (below), the lash's ambush
  included.
- **Veiled** on the caster: not perceived past 4 blocks, broken by the caster's own attack.
- **Obscured** on the enemy: laid by direct Tenebris hits and by the zones, and spent by Umbral Rend (+4).

The loop is **make shade, slip out of sight, cut from behind, spend what is Obscured.** The moves:

| Slot | Move | What it does to the loop |
|---|---|---|
| `LIGHT` | Gloam's tap | three tails; ambush from behind or in shade; the third tap of a chain lays Obscured; the first tap out of a slip is a finisher |
| `GUARD` | **the slip** (Void Shroud) | works only in shade; a blow hits a shed shade, the striker is Obscured and loses you, you are Veiled |
| `MOVE` | **the shade step** (Umbral Step) | blinks to a dark landing, behind the first body on the line, and Obscures what it crossed; in light, the plain rush |
| `HEAVY` | three families | the dome carries shade and lays Obscured; the cone lays it in a sweep; the Rend family seams and spends it (Umbral Rend) or holds it (the Well) |

What sets it apart from the other seven: its defence and its movement both depend on light, which no other school
reads. In light Tenebris is plain blood with a lash. In the dark it can't be pinned down.

### One shade rule

Shade is decided in one place, `common/manipulation/tenebris/TenebrisShade`, over the pure `ShadeRules`:

```
dark(level, pos) = rawLight(pos) <= 7  ||  synthetic(level, pos)
```

- `rawLight` is `level.getMaxLocalRawBrightness`, which both sides have from chunk light. A clear night outdoors is
  shade (sky 15 less 11 darkening); that is the school's night, and the slip's price (section 2) is set with it in mind.
- `synthetic` on the server reads `BlackVeilCovenantManager.isSyntheticDarkness` (veils and wells) and, new,
  `DarkFields.shades` (hung fields and carried domes). On the client it reads `ClientBridge.syntheticShade(pos)`, backed
  by a client mirror (`client/player/ShadeMirror`) filled from cues the client already receives: the Black Veil packet;
  the hung fields' `UMBRAL_FIELD` bursts (radius 0 = lifted); the carried dome's **attached** `UMBRAL_FIELD` cue (centre =
  the caster, refreshed on each dome pulse, radius 0 = dropped); and the `WELL` cue. No new payload.
- The server decides. The client mirror only predicts (HUD, pace, the slip's claim for the pose, whether to predict the
  rush). Where the two disagree the server's answer wins (section 2 says how for the step).
- Every `isDarkEnough` caller moves to `TenebrisShade.dark`: Gloam's R, Step R, Reversal R, `DrudgeActions` (two calls)
  and `EntityCasts` (one call), so the dome and fields now count for them too. That is deliberate: a carried dome is dark.
- **The lash.** `StrandService.ambushed` reads its own light (`LashStyle.AMBUSH_LIGHT`, 4, at the target) and the strand
  package may name no manipulation. `LashStyle` gains a `darkBy` trait (a `ShadeTest` functional interface, null by
  default): `Sculptings.gloamLacerationLash` sets it to `TenebrisShade::dark`, and `ambushed` asks it at the target
  when set, falling back to `AMBUSH_LIGHT` otherwise. So Gloam's tap ambushes at light 5 to 7 and inside a dome, a veil
  or a field; other lashes keep today's rule.

## 1. Homes

10 memories, the survey's count (re-counted: void_shroud, gloam_laceration, blood_eclipse, black_veil_covenant,
umbral_reversal, umbral_step, conjure_claws, penumbral_drift, eclipse_well, umbral_rend; Humilis 2, Mediocritas 5,
Summa 1, Magister 1, Perfectus 1).

| id | Rank / D | Home in the moveset | Also |
|---|---|---|---|
| `gloam_laceration` | Humilis / 0 | **School `LIGHT`** (its tap); **heavy family** (the lash) | R cut pinnable |
| `void_shroud` | Humilis / 0 | **School `GUARD`** (the slip) | R pinnable (the Veiled buff) |
| `umbral_step` | Mediocritas / 1 | **School `MOVE`** press (the shade step) | R pinnable (24-block blink) |
| `umbral_reversal` | Mediocritas / 1, form of `umbral_step` L2 | `MOVE` gesture: the back press, when a foe is near | R pinnable |
| `blood_eclipse` | Mediocritas / 1 | **Heavy family**: quick release the cone (its R folded in), hold the dome, accent the flash | tool: snuff (Absorption, unasked) |
| `umbral_rend` | Summa / 3 | **Heavy family "the Rend"** baseline: quick release the Rend, hold the seam | R pinnable |
| `eclipse_well` | Perfectus / 6, **new form of `umbral_rend` L3** | the Rend family's long charge | R pinnable |
| `black_veil_covenant` | Mediocritas / 1 | Auxiliary pin (a placed zone of shade) | feeds the slip and the step |
| `penumbral_drift` | Magister / 5 | Auxiliary pin (a held stealth channel, a buff) | its x1.5 opener reads the pin |
| `conjure_claws` | Mediocritas / 1 | Weapon form on the ring; takes the school's `MOVE` and `GUARD` through `FormGuard` (the baghnakh has no sneak-use of its own) | graft route, no Loom (documented list) |

No memory is left out. Three auxiliaries remain pin-only, each a buff or a zone, as the framework says pins are for.

## 2. School moves

The three owners already exist and already have Loom recipes, so no new memory is needed. All three meet the Degree
targets (`LIGHT` by D1, `GUARD` and `MOVE` by D3) with no re-rank.

### `LIGHT`: Gloam's tap (owner `gloam_laceration`, Humilis, D0, base Loom)

The `LashTapStrike` that exists, now also answering `LIGHT` for every Tenebris family once Gloam is known (role
`SCHOOL` beside `RING`: known is enough for the tap; equipping Gloam as a family brings its charged whip).

| | |
|---|---|
| Input | left click in weapon grip, nothing held |
| Hit | three tails, 4.5 x 0.85 each, pierce 0.6; ambush x1.75 from behind or with the target in shade (UN-8, `StrandService.ambushed` asking `LashStyle.darkBy`) |
| Chain | the third tap within the chain window lays Obscured 60 t |
| Out of a slip | the first tap while Veiled by a slip counts as the chain's third: it lands the 1.5 finisher and lays Obscured at once |
| Price | 12 mL a tap, 6 t; a lash tap burns no Temper (NQ-04-8) |
| Fails | short blood: the tap does not leave; no target: the tails crack at full reach and hit nothing |
| Own | three tips and three hits a blow; the only light whose damage turns on where the target stands |

New code: the `SCHOOL` registration and two `LashStyle` traits set from `Sculptings.gloamLacerationLash`: `darkBy`
(above) and `opensChain` (a `Predicate<Player>`, null by default) set to `VeilSlip::consumeOpening`, which the tap
chain asks before counting a tap. `VeilSlip` records an opening when it Veils the caster and clears it when the Veil
breaks or ends. The strand package still names no Tenebris class.

### `GUARD`: the slip (owner `void_shroud`, Humilis, D0, base Loom)

The seed's veil, kept. Void Shroud's own mechanic is Veiled, and the slip is that shroud peeling off in the blow's
way.

**Inputs.** Sneak and hold right click in weapon grip with a Tenebris family active (or the claws out, through
`FormGuard`), Void Shroud known.

**How it shares the hold with the plain block.** `VeilSlipSculpting` is a kit move **without** `holdsChannel()`. Its
`claims` is `TenebrisShade.dark(feet) && VeilSlip.drawn(player)`, asked every tick by `SculptingDispatcher.run`. That is
the hand-off `MovesetDispatcher.runHeld` already makes (BM-2): a tick the slip claims, `GuardService.lower`; a tick it
claims nothing, `GuardService.standIn`, whose session makes the server's `GuardService.guarding` true, so the plain
block's own defender entry (`GuardService.block`) meets the blow. So leaving shade mid-hold, or the slip being spent,
puts up the plain block on the next tick, and shade or a re-formed slip lowers it again. No change to `GuardService`.
The slip's state (drawn or spent, the recharge, the striker map) lives in `VeilSlip`'s own maps, not the session,
because the session ends whenever the claim lapses. On the client the claim reads the mirror and the slip's cue state,
so pace and pose agree with `GuardService.guarding`'s client branch.

The stand-in is the plain block in full: it opens Riposte's window (`armParry`) when Riposte is known and off cooldown,
as BM-2 built it. The slip itself opens none.

**Tick by tick** (`VeilSlipSculpting` plus the defender-stage entry `VeilSlip`):

| Tick | What happens |
|---|---|
| 0 | claim: `Form.VEIL_SLIP` attached cue (state "drawn"); pace 0.6 |
| every 10 | upkeep pulse 2 mL through Void Shroud; out of shade or spent, the claim lapses and the plain block stands in that tick |
| on a hit | a direct melee hit or projectile, from any side, while drawn, from a striker not slipped in the last 100 t: pay through Void Shroud's pulse path (below); the defender entry sets the amount to 0 (dry: takes off the dry share); lays Obscured 80 t on the striker (Apply role, caster named); Veils the caster 40 t, tagged as a slip's; a non-boss `Mob` striker is untargeted and cannot take the caster again for 40 t; the caster's knockback for this tick is cancelled |
| hit + 0 to 60 | **spent**: the cue shows it re-forming; the claim lapses, so a second blow meets the stand-in plain block |
| hit + 60 | drawn again (if still in shade) |

**Numbers.**

| | |
|---|---|
| Upkeep | 2 mL / 10 t (4 mL/s), band "up to 10": 0.5 Temper/s |
| Slip | `max(30, 4 mL x the blow's points)`, one pulse of Void Shroud on the Sculpting pulse path through a price record (`SlipPrice`, as `GuardService.ParryPrice`): its gates, `BloodAccounting`, `TemperCharge` (band by price: up to 45 = 1.5 Temper; above, the next band), one credited use (Void Shroud mastery). Never cheaper per point taken off than the plain block (4 mL a point for half) |
| Recharge | 60 t (longer than the 40 t forget plus a mob's swing) |
| Same striker | a striker slipped once is not slipped again for 100 t (session map `VeilSlip.SLIPPED`, `TransientServerStateEvents`); its next blow meets the stand-in |
| Striker | Obscured 80 t; untargeted, 40 t forget (session map, `LivingChangeTargetEvent`, `TransientServerStateEvents`) |
| Caster | Veiled 40 t; it breaks on the caster's next attack; a Gloam tap that breaks it is a finisher (section 2, `LIGHT`) |
| Boss (`HemoEntityPredicates.isBoss`) | half the blow taken off, no untarget; Obscured still laid |
| Player striker | blow slipped and Obscured laid; nothing else (players keep their own aim) |
| Knockback, i-frames | `VeilSlip` cancels `LivingKnockBackEvent` on the caster for the slip's tick (one-tick session flag); vanilla's invulnerability frames stay, so a second hit in the same frames cannot double-dip; the vanilla hurt tint still flashes, drawn over by the shed shade |

Against one mob: slip at 0, the mob forgets for 40 t, its next swing at about 60 t meets the plain block (same-striker
rule), its next after that at about 120 t meets a slip again. One blow in two is slipped, at the plain block's rate or
more.

**Fails gracefully.**

- In light: the claim lapses and the plain block stands in (BM-2). The HUD's `GUARD` cell shows plain blood while the
  mirror says light.
- Dry Temper: the slip takes off the dry pulse's work share, floored at 0.75 (the `TemperCharge` plan's work scale for
  that pulse, as every dry pulse lands softer); the rest lands.
- Short blood for the price: the blow lands whole and the hold drops, as the plain guard drops when it cannot pay.
- Area, fall, fire and magic without a direct striker are not slipped (`GuardRules.blockable`, as the plain block).

**Own.** Every other guard reduces, returns, stores, defers or stands between. The slip removes the caster from the
blow, once per striker, and only in shade, and its payoff is lost attention plus a finisher. Not the plain block (front
arc, half), not Riposte (a timed window that strikes back), not Lux's pane (sends projectiles back, reduces nothing,
works anywhere), not Mortem's debt (the hit is owed later), not Flammeus's cautery (stores heat), not the Animus or
Ferric walls (placed cover). Not the Obscured Absorption rider either: that rider drops a target once with no memory of
it; the slip adds the forget window and the same-striker rule. Both call one untarget helper,
`ManipulationCombatHelper.untarget(Mob)`, lifted out of `AbsorptionRiderEffects`.

### `MOVE`: the shade step (owner `umbral_step`, Mediocritas, D1, base Loom)

Replaces the **press** only. The hold stays plain: a step into a wall with the key held clings, a step toward a far
ledge still throws the tendon. Registered as Umbral Step's `MoveStrike` (`ShadeStepMove`), which the movement service
asks before the plain rush.

**Direction** (`ShadeStepRules.direction`, from the move input the rush already sends):

| Input | Direction | Reach |
|---|---|---|
| none, or forward | along the look, 3D, landing at most 2.5 above the feet | 8 blocks |
| strafe only | the strafe direction, flat | 5 blocks |
| back, Reversal known and ready, a harmable creature within 4 of the origin | **Umbral Reversal** (below) | its own 8 to 2 |
| back, otherwise | the plain rush backwards (Blood Rush) | the rush's |

The back blink is Reversal's alone: without it (or with nothing near to Obscure) the back press is the plain rush, so
the step never gives away Reversal's mechanic before its L2 gate.

**Tick by tick** (all on the press tick; the server decides):

1. Sweep the line with `ManipulationCombatHelper.swept` (radius 0.8). If a harmable creature is on it, try first the
   spots 1.5 and 2.5 blocks beyond it on the line (the cross-up). Each must pass `safeLanding` and `TenebrisShade.dark`
   (Phantasmal bypass as below); a cross-up in light is no landing.
2. Otherwise search the line from the far end back to 2 blocks for a `safeLanding` that is `TenebrisShade.dark` and
   rises at most 2.5 above the feet (no cap with Phantasmal Bloodlust). Colliders end the line: never through a wall
   or glass.
3. Pay 30 mL through Umbral Step. Teleport; fall distance reset; set the velocity to 0.3 of the step's direction and
   `hurtMarked`, so the client's motion is overwritten whatever it predicted.
4. Every harmable body the line crossed (at most 3) is Obscured 40 t (Apply role). No damage.
5. `Form.SHADE_STEP` burst from origin to landing; `manipulation.umbral_step.cast`.
6. The latch check runs as today 5 t later, from the new place.

**Client prediction.** The client predicts the plain rush only when raw light at every line sample is above 7 and the
mirror has no shade on the line; otherwise it predicts nothing and waits for the server (one tick). A wrong rush
prediction is overwritten by step 3's velocity; a step the client did not predict arrives as the teleport.

**Numbers.**

| | |
|---|---|
| Price | 30 mL a step, cadence 24 t (25 mL/s), band "up to 45": 1.5 Temper a step |
| Cooldown | 24 t, its own (session map in `ShadeStepMove`, cleared through `TransientServerStateEvents`); not shared with Umbral Step's R cooldown (40 t) |
| Mastery | each step is a credited use of `umbral_step`, which is how Reversal's L2 is reached |
| Cross-up | first harmable body on the line; landing 1.5 then 2.5 beyond, both dark and safe |
| Rise cap | 2.5 blocks (the pinned R, 24 blocks, stays the climbing blink) |
| Obscured | 40 t on up to 3 crossed bodies |
| Dry | reach x `workScale`, never under 3 blocks |
| Phantasmal Bloodlust (full set) | the landing need not be dark and the rise is not capped (as the R); the cooldown stays |

**Umbral Reversal on the back press** (form L2): Reversal's own search (8 down to 2 straight back from the flat look,
dark and safe), its Obscured 80 t on harmable creatures within 4 of the origin, then the teleport. As a gesture it is
priced as a moveset move, not its R: 90 mL, one pulse of `umbral_reversal` through a price record on the pulse path
(band by price), sharing Reversal's 100 t cooldown with the R. The pinned R keeps 375 mL. It answers only with a
harmable creature within 4 of the origin; with none, on cooldown, unknown, or with no landing (refused before payment),
the back press is the plain back rush.

**Fails gracefully.**

- No dark landing on the line: the plain rush, paid by Blood Rush.
- Short blood: nothing is paid and nothing moves; the action bar says so once (`Moveset.sayUnknown`'s pattern).
- Protected ground: the step edits no blocks. A landing is only where `safeLanding` allows.
- Blood Rush not known and no dark landing: nothing, as plain blood with no rush.

**Own.** A displacement, not a velocity: the only `MOVE` that is gated by light, and the only one that puts the
caster behind a body. Not the rush (an impulse), not Congeatio's rime slide (momentum on laid ice), not Ferric's
repulsion (a push off a face), not Flammeus's updraft (the climb; the step's rise is capped), not Mortem's gravewalk
(under the surface, unseen for a while). Ductilis's signal step needs a marked target and arrives beside it; the shade
step needs no mark, arrives behind, and needs shade.

## 3. Heavy families

Three families on the ring, each one loadout entry. Gestures: **quick** = a press and release under **8 t**, the one
Tenebris quick threshold in every family; **hold** = the held channel; **full** = released at full charge; **accent** =
left click while holding.

### Gloam Laceration (family of one, as built)

| Gesture | Form | Notes |
|---|---|---|
| quick | an uncharged crack | as built |
| hold | the orb gathers, 20 mL a pulse, full at 30 t; the flick throws the whip, which then follows the hand | as built |
| full | crack x1.25 and a long Obscured | as built |
| accent | left click on the orb releases the charge down the crosshair | as built |

Its R cut stays a pin (CL-21). Nothing changes but the `SCHOOL` light registration.

### Blood Eclipse (family of one; its R folds into the quick release)

| Gesture | Form | Numbers |
|---|---|---|
| quick (under 8 t) | **the cone**, Blood Eclipse's R through its own `tryPerformAction` | 18 blocks, 30-degree half angle, 3 x Crimson Mastery each, Obscured 100 t; 300 mL, 45 t; R band Mediocritas 3.5 Temper |
| hold (from 8 t) | the carried dome, as built | radius 2 to 8 over 60 t, 30 mL a pulse, pace 0.8, Obscured 30 t a pulse inside, `DarkFields.carry` |
| accent | the flash, as built | 3 to 8 by growth, Obscured 100 t, ends the dome, 40 t lockout |
| full | none: the dome has no charge, it grows | |

The change in `EclipseDomeSculpting`: before `held >= 8` the session does nothing that counts. `bloodPerPulse(ServerPlayer,
VerbTarget)` returns 0 while `held < 8` (as `BloodShotVolleySculpting`'s free charge pays 0), and `pulse` and `hold`
skip the Obscured, `DarkFields.carry`, the `UMBRAL_FIELD` cue and the shell until then; the first priced pulse is the
first one due at or after tick 8. `end(player, released)` with `held < 8` casts the cone (its R price, 45 t). A cone on
cooldown makes the quick release do nothing and say so once, and the tap carried no shade. The snuff stays a tool
(Absorption, unasked on the light itself).

### The Rend: Umbral Rend, with Eclipse Well (new mastery family)

A new row in `ManipulationFamilyRegistry`: `family("umbral_rend", form("eclipse_well", 3))`. The family is named after
its baseline, as every mastery family is, and its player-facing label is **"the Rend"**. Both forms open the dark:
the Rend cuts open what is already Obscured, the Well sinks a pit that holds it. The heavy is
`UmbralRendFamilySculpting` (thresholds in the pure `UmbralRendFamilyRules`), built on the pattern of
`BloodShotVolleySculpting`: the hold is free, the release casts the chosen form through its own entry with its own
price and cooldown, and it names its forms only through a `Forms` record set from `ManipulationInit`.

Naming: no class, lang key, cue or test of this family uses "Tear". `UmbralTearGeometry` is Umbral Reversal's look
(section 6) and keeps its name; Mortem's tether accent is also called "the tear". The existing `UmbralRendManip`,
`UmbralRendRules` (the cast's numbers) and `UmbralRendGeometry` (its look) stay as built; the family's classes carry
`Family` so a source test can tell the hold from the cast.

**The seam** is the Rend's own hold, there from D3: while held, the crosshair stitches Obscured, harmable, visible
enemies in the Rend's 14 blocks one at a time, the one nearest the aim within dot 0.9, 6 t each, up to 6. Each seamed
body gets a `UMBRAL_REND` attached seam cue (a dark stitch from the hand). The release rends every Obscured target as
the quick release does, and each seamed one takes +2 and Blood Loss 160 t instead of 100. Picking whom to open takes
time; that is the trade.

| Gesture | Form | Rule |
|---|---|---|
| quick (under 8 t) | **Umbral Rend** | up to 6 Obscured, harmable, visible enemies in 14 blocks (dot 0.35), 5 + 4 for the Obscured it spends, Blood Loss 100 t; 450 mL, 80 t; R band Summa 5 Temper |
| hold 8 to 39 t | **the seam**, free, pace 0.8 | release: the Rend, seamed bodies +2 and Blood Loss 160 t |
| hold from 40 t, Well available | the seam's stitches are let go; a `WELL_CHARGE` cue at the aim point, 12 blocks out; pace 0.7; free | the well's own 80-tick charge |
| release 40 to 79 t | **Eclipse Well**, partial: radius and life by charge, no scatter | 900 mL, 140 t; R band Perfectus 8 Temper |
| full (80 t) | **Eclipse Well**, full: radius 7, 200 t, chorus-scatter on lapse | as built |
| accent, while one's own well stands | lapse it now (`ManipulationReactiveEvents.lapseEclipseWell(owner)`, which calls the existing private scatter only when the well `collapses`) | free |

With the Well not available (unknown, or the family under L3) the seam runs to its six and any release is the Rend; no
release fizzles. Rend with no Obscured target refuses before payment, as built, and says so. The Well edits no blocks.

**Own.** The Rend is the school's only spender and the Well its only pit; the seam is the only heavy hold that picks
its targets one by one by aim. The Rend is the family that cashes in what the light, guard and step laid. No other
school's heavy reads Obscured.

## 4. New manipulations

None. Every slot has an existing memory whose own mechanic fits (Gloam's tap is a cut that ambushes; Void Shroud is
Veiled; Umbral Step is a blink into shade), each already woven at the base Loom and learned at the Brazier at its
rank's Degree. Tenebris's rank ladder is full (Humilis 2, Mediocritas 5, Summa 1, Magister 1, Perfectus 1), so no gap
asks for a new one.

What the owners gain instead, each with the checklist items that apply:

| Owner | New registration | Lang |
|---|---|---|
| `gloam_laceration` | `SCHOOL` `LIGHT`; `LashStyle.darkBy(TenebrisShade::dark)`, `opensChain(VeilSlip::consumeOpening)` | `hemomancy.manipulation.gloam_laceration.moveset.light` (exists; reworded "for every Tenebris family") |
| `void_shroud` | `SCHOOL` `GUARD`, kit guard `Sculptings::veilSlip` | `hemomancy.manipulation.void_shroud.moveset.guard` |
| `umbral_step` | `SCHOOL` `MOVE` press, `ShadeStepMove` | `hemomancy.manipulation.umbral_step.moveset.move` |
| `umbral_reversal` | `MOVE` back-press gesture | `hemomancy.manipulation.umbral_reversal.moveset.move` |
| `umbral_rend` | kit heavy `Sculptings::umbralRendFamily` | `hemomancy.manipulation.umbral_rend.moveset.heavy` (quick, seam; the family shown as "the Rend") |
| `eclipse_well` | form row | `hemomancy.manipulation.eclipse_well.moveset.heavy` |
| `blood_eclipse` | quick release | `hemomancy.manipulation.blood_eclipse.moveset.heavy` (reworded: cone, dome, flash); `message.hemomancy.blood_eclipse.cone_resting` |

Sound: the slip plays `manipulation.void_shroud.cast` and the step `manipulation.umbral_step.cast`; both events are in
`ManipulationCastSounds.CAST_EVENTS` today (UN-12). No new event. A play row in `docs/OPEN_QUESTIONS.md` asks the owner
whether the slip and step want their own files (his pick, UN-44).

Liber: the umbral page (`data/hemomancy/books/libersanguinium/manipulations/pages/umbral.json`) gains one paragraph on
the school's light, guard and step and the three families, no mL prices, and names Eclipse Well as a form of Umbral
Rend.

## 5. Re-ranks, merges, retirements

| Change | Reason |
|---|---|
| **Merge:** `eclipse_well` becomes a form of `umbral_rend` at L3 (`ManipulationFamilyRegistry` 12 families / 29 forms to 13 / 30) | the Well's charge is a heavy gesture and has no family of its own; the Rend family gives the school's spender and its pit one entry. Its rank (Perfectus, D6, Cortical Loom) stays, so the Degree is unchanged; it now also needs Rend known at L3 (85 uses). Its tree node goes (forms are not nodes; it shows as Rend's satellite). No migration: an old dev save that knows the Well without Rend loses the Well's use until Rend reaches L3. |
| No re-ranks | all three school owners already meet the targets (D0, D0, D1) |
| No retirements | every memory has a home |

`ManipulationTreeInit`: drop `register("eclipse_well", ...)`; no node names it as a parent.

## 6. Looks

Two new focal moves, each its own geometry class in `client/render/world/`, hooked in `ManipulationVisualRenderer`
before the shared `LuxUmbraGeometry` branch, drawn on the Umbra material from `SchoolRenderTypes` (`LuxUmbraBatch`
Umbra), with timing in a pure rules class. Colour from the material; accents only the hot core `0xFFD2C4` and the dark
clot `0x7A1020`. No vanilla particles, no rings, no detached constructs. Both freeze under `/tick freeze`
(`AnimationTime`). The other moves keep their own looks (the lash's `StrandSchoolGeometry`, the dome's `UMBRAL_FIELD`,
the cone's tendrils, `UmbralRendGeometry` (the seam's stitch is its attached variant), the Well's branch, Reversal's
`UmbralTearGeometry`, which keeps its name and belongs to Reversal alone; the Rend family adds no geometry class).

### `VeilSlipGeometry` (`Form.VEIL_SLIP`, rules `VeilSlipRules`)

Body-anchored (`bodyAnchored`, `CasterFrame`). The slip is the caster's own shade lifting off the skin.

| Layer (back to front) | Drawn with |
|---|---|
| 1. Shell: a thin ink sheath over shoulders and back, partly clear (alpha about 0.22), wisps trailing against the motion | `ribbonPath` on two short spines, `UMBRA_WISP` (14) cards |
| 2. Seam: three short dark strands down the arms where the sheath lies loose, heartbeat pulse | `ribbonPath`, tapering 0.05 to 0.03 |
| 3. On a slip, the shed shade: 5 broad strips, each rooted at the body outline (shoulder or hip), only the free end peeling up to 0.5 blocks toward the blow; skin peeling, never a second figure | `ribbonPath` strips from the body outline |
| 4. The cut through it: one `SLASH` cut where the blow passed, a pale core line inside, an `UMBRA_FOCUS` (15) knot at the contact | `slashOffsets()`, `card` |
| 5. Spent: the sheath is missing on the struck side and creeps back over the 60 t recharge | shell layer, masked by arc |

Timeline (ticks from the slip): **struck** 0 to 2 (strips peel, `easeInOutCubic`), **hang** 2 to 8 (cut opens with a
`sin` overshoot), **fray** 8 to 16 (strip ends widen, alpha falls, drift upward), **re-form** 16 to 60 (sheath closes,
`smoothstep`). First person: no shell or seam near the view; the shed strips draw at the edge of view on the struck
side, lowered. Hidden when the caster is invisible to the viewer (Veiled already hides past 4 blocks).

### `ShadeStepGeometry` (`Form.SHADE_STEP`, rules `ShadeStepRules`)

A burst from origin to landing (count packs a seeded side and a crossed-body flag, at least 1).

| Layer | Drawn with |
|---|---|
| 1. The sink at the origin: the body's shade drains into the ground in 3 ticks, a dark pool that shrinks | `UMBRA_WISP` cards flattened to the floor, one `UMBRA_FOCUS` |
| 2. The run: one broad ink ribbon low along the line with a dark underside and a travelling bulge, puffs where it crosses dark blocks | `ribbonPath`, `WISP` |
| 3. The cross-up: where a body was passed, the ribbon splits round it and closes behind, a faint `SLASH` gap on its shade | `slashOffsets()` |
| 4. The rise: at the landing the pool spreads and the body is drawn up out of it, two ribbons climbing the legs | `ribbonPath`, `card` |

Timeline: **sink** 0 to 3, **run** 1 to 5 (`easeInOutCubic` along the line), **rise** 3 to 7, **fray** 7 to 14. Seen
by onlookers through the burst, which every tracker gets. First person: the run is drawn only beyond 3 blocks; the
rise skips the legs.

## 7. Build list

### Create (paths under `src/main/java/com/vincenthuto/hemomancy/` unless given)

| File | What |
|---|---|
| `common/manipulation/tenebris/ShadeRules.java` | pure: `dark(rawLight, synthetic)`, threshold 7, the Phantasmal bypass for the step only |
| `common/manipulation/tenebris/TenebrisShade.java` | `dark(Level, BlockPos)`: raw light, then server managers or `ClientBridge.syntheticShade` |
| `common/manipulation/tenebris/VeilSlipRules.java` | pure: upkeep, `price(points)`, recharge 60, same-striker 100, dry floor 0.75, boss share 0.5, forget 40, phase ticks |
| `common/manipulation/tenebris/VeilSlipSculpting.java` | the `GUARD` kit move: `claims` = shade and drawn, no `holdsChannel`, cadence 10, 2 mL, pace 0.6, cue |
| `common/manipulation/tenebris/VeilSlip.java` | defender-stage entry in `DamageStages`; drawn/spent state, `SLIPPED` and forget maps (`LivingChangeTargetEvent`), the one-tick knockback flag (`LivingKnockBackEvent`), `SlipPrice` record, session clears |
| `common/manipulation/tenebris/ShadeStepRules.java` | pure: direction from input, reaches, rise cap 2.5, landing order, cross-up offsets (dark and safe), dry reach floor, client rush-prediction test, phase ticks |
| `common/manipulation/tenebris/ShadeStepMove.java` | Umbral Step's `MoveStrike` (press only); own cooldown map; Reversal branch with its near-foe test and price record |
| `common/manipulation/tenebris/UmbralRendFamilyRules.java` | pure: quick threshold 8, seam 6 t a stitch up to 6, Well charge from 40, partial 40 to 79, full 80, form choice when the Well is unavailable |
| `common/manipulation/tenebris/UmbralRendFamilySculpting.java` | the Rend family's heavy: free hold, seam, release by form (asks `UmbralRendFamilyRules`), accent lapse, `Forms` record |
| `client/player/ShadeMirror.java` | the client mirror of synthetic shade from the four cue sources; cleared on level change |
| `client/render/world/VeilSlipGeometry.java` | section 6 |
| `client/render/world/ShadeStepGeometry.java` | section 6 |
| `src/gameTest/resources/data/hemomancy/structure/tenebris_shade_room.nbt` | sealed blackstone room, no light, in the suite's namespace (`verifyGameTestSuites`) |

### Change

| File | Change |
|---|---|
| `common/init/ManipulationInit.java` | `SCHOOL` registrations (gloam `LIGHT`, void_shroud `GUARD`, umbral_step `MOVE` with `ShadeStepMove`); `void_shroud.setKit(guard)`; `umbral_rend.setKit(heavy(UmbralRendFamilySculpting))` and its `Forms`; Blood Eclipse's quick release |
| `common/manipulation/verb/Sculptings.java` | `veilSlip`, `umbralRendFamily`; `gloamLacerationLash` sets `darkBy(TenebrisShade::dark)` and `opensChain(VeilSlip::consumeOpening)` |
| `common/manipulation/verb/strand/LashStyle.java` | `darkBy` trait (`ShadeTest`, null = `AMBUSH_LIGHT`); `opensChain` trait (null = none) |
| `common/manipulation/verb/strand/StrandService.java` | `ambushed` asks the style's `darkBy` at the target when set; the tap chain asks `opensChain` and, when true, counts the tap as the finisher |
| `common/manipulation/family/ManipulationFamilyRegistry.java` | `family("umbral_rend", form("eclipse_well", 3))` |
| `common/manipulation/tenebris/EclipseDomeSculpting.java` | nothing counts before tick 8 (price 0, no carry, no cue); `end` before 8 casts the cone |
| `common/manipulation/tenebris/BlackVeilCovenantManager.java` | `isDarkEnough` delegates to `TenebrisShade` |
| `common/manipulation/tenebris/GloamLacerationManip.java`, `UmbralStepManip.java`, `UmbralReversalManip.java`, `common/manipulation/DrudgeActions.java`, `common/manipulation/EntityCasts.java` | read `TenebrisShade.dark` |
| `common/manipulation/ManipulationReactiveEvents.java` | public `lapseEclipseWell(owner)` (the existing private `collapseEclipseWell` scatter only when `collapses`) |
| `common/manipulation/ManipulationCombatHelper.java`, `common/item/harbinger/tool/living/AbsorptionRiderEffects.java` | `untarget(Mob)` lifted out of the rider; both call it |
| `common/world/ground/DarkFields.java` | `shades(level, pos)` for `TenebrisShade` |
| `common/util/ClientBridge.java` | `syntheticShade(BlockPos)` |
| `client/network/ClientboundEffectHandlers.java` | feed `ShadeMirror` from the Black Veil packet, the hung-field `UMBRAL_FIELD` bursts, the dome's attached `UMBRAL_FIELD` cue and the `WELL` cue |
| `client/render/world/ManipulationVisualRenderer.java` | hook the two geometries; `bodyAnchored` gains `VEIL_SLIP` |
| `common/manipulation/ManipulationVisuals.java` | `Form.VEIL_SLIP`, `Form.SHADE_STEP` |
| `common/init/ManipulationTreeInit.java` | drop the `eclipse_well` node |
| `assets/hemomancy/lang/en_us.json` | the keys of section 4 |
| `data/hemomancy/books/libersanguinium/manipulations/pages/umbral.json` | the moveset paragraph |
| `gradle/review-clients.gradle` | `tenebrisMovesetReviewClient` row |
| Docs | `docs/MANIPULATIONS_AND_CASTING.md` (moveset, Tenebris roster, family count), `docs/HEMOMANCY_REFERENCE.md` Tenebris section, `docs/MANIPULATION_VISUALS.md` (the two classes), `docs/OPEN_QUESTIONS.md` (builder's calls, a play row, the sound pick), `docs/CORE_LOOP_TEACHING_LEDGER.md` |

No change to `GuardService`, `FormGuard`, `LivingBaghnakhItem`, `SoundInit` or `registry-ids.txt`.

### JUnit (under `src/test/java/com/vincenthuto/hemomancy/`)

| Test | Asserts |
|---|---|
| `common/manipulation/tenebris/ShadeRulesTest` | 7 dark, 8 not; synthetic always dark; Phantasmal bypass only for the step |
| `common/manipulation/tenebris/VeilSlipRulesTest` | price `max(30, 4 x points)` never under the plain block per point taken off; dry floor 0.75; boss 0.5; recharge 60 > forget 40 + 20; same-striker 100; upkeep band 0.5 Temper/s; phase ticks ordered |
| `common/manipulation/tenebris/ShadeStepRulesTest` | direction per input; back without a ready, near-foe Reversal is the plain rush; reaches 8/5; rise cap 2.5 (none with Phantasmal); far-to-near order; cross-up spots before plain ones and only when dark and safe; dry reach never under 3; rush predicted only when every sample is lit above 7 |
| `common/manipulation/tenebris/UmbralRendFamilyRulesTest` (beside the existing `UmbralRendRulesTest`, unchanged) | under 8 the Rend; 8 to 39 the seam (6 t a stitch, max 6); from 40 the Well's charge when available; 40 to 79 partial Well; 80 full; Well unavailable: every release the Rend, none fizzles |
| `common/manipulation/family/ManipulationFamilyRegistryTest` | 12/29 becomes 13 families, 30 forms; `eclipse_well` a form of `umbral_rend` at 3 |
| `architecture/MovesetGuardrailTest` (extend) | Tenebris school owners are gloam, void_shroud, umbral_step; the moveset and strand packages still name no manipulation |
| `client/render/world/TenebrisGeometryHookTest` | both forms are handled before the shared tier, on the Umbra material |

### GameTests (`src/gameTest/.../gametest/TenebrisMovesetGameTests.java`)

Dark cases use the sealed `hemomancy:tenebris_shade_room` template and wait a tick before any light read; light cases
use `hemomancy:open_room` with a placed glowstone ring. Rolls seeded; only own entities counted; `thenWaitUntil`, no
fixed delays.

| GameTest | Asserts |
|---|---|
| `slip_wakes_only_when_void_shroud_known` | dome family active, Void Shroud unknown: plain guard; known: the slip |
| `slip_negates_first_hit_in_shade` | a husk's hit deals 0; caster velocity unchanged; husk Obscured and targetless; caster Veiled; a `void_shroud` ledger line of 30 mL or more and a Temper burn |
| `slip_second_hit_in_recharge_is_plain_block` | second hit inside 60 t is halved and paid through `moveset_guard` |
| `slip_same_striker_meets_plain_block` | the husk's next hit after the forget, at 61 t or later but inside 100 t, meets the plain block |
| `slip_leaving_shade_mid_hold_is_plain_block` | a light placed mid-hold: next tick `GuardService.hasSession`; a hit is halved; light removed: the slip claims again and the session lowers |
| `slip_in_light_is_plain_block` | lit room: the plain block's numbers |
| `slip_short_blood_lands_whole` | 20 mL left: the hit lands whole, the guard drops |
| `gloam_tap_ambushes_inside_carried_dome` | light 6 room, a dome held by a second fixture player, target facing the caster: the tap lands x1.75 |
| `gloam_tap_out_of_slip_is_finisher` | after a slip, the first tap lands the finisher and lays Obscured |
| `step_blinks_to_dark_landing` | lands at the far dark spot; 30 mL through `umbral_step`; never through a wall; rise at most 2.5 |
| `step_in_light_is_plain_rush` | lit line: velocity, paid through `blood_rush` |
| `step_cross_up_in_light_is_plain_rush` | lit room, zombie on the line: no teleport, the plain rush |
| `step_crosses_behind_a_body` | dark: lands 1.5 beyond a zombie on the line; the zombie Obscured 40 t |
| `step_back_press_runs_reversal` | Reversal known, ready, a zombie within 4: its landing, 90 mL through `umbral_reversal`, the zombie Obscured 80 t; no zombie, or on cooldown: the plain back rush |
| `step_then_hold_clings` | a step to a wall with the key held latches the cling |
| `school_light_answers_for_dome_family` | Blood Eclipse active, Gloam known and not equipped: the tap fires and pays Gloam |
| `eclipse_quick_release_casts_cone` | release at 5 t: the cone's Obscured and price, no dome pulse paid |
| `eclipse_tap_on_cooldown_carries_no_shade` | cone resting, tap: no `DarkFields` entry for the caster on any tick, nothing paid |
| `rend_family_quick_release_rends_obscured` | Obscured skeleton takes 9; no Obscured target: refused, unpaid |
| `rend_family_seam_marks_by_aim` | two Obscured skeletons, aim held on one 8 t: on release the seamed one takes 11 and Blood Loss 160, the other 9 |
| `rend_family_full_charge_places_well` | 80 t: a well at the aim; Rend under L3: release is the Rend |
| `rend_family_accent_lapses_well` | the standing well lapses on the accent |
| `claws_take_tenebris_guard_and_step` | with the baghnakh out, sneak-use (through `FormGuard`) slips and the press steps |

### Review shots (`tenebrisMovesetReviewClient`, stills only)

1. The slip, third person, a husk mid-swing through the shed shade; then first person, same frame.
2. The slip spent, re-forming (tick 30).
3. The shade step: origin sink and landing rise, third person; then first person.
4. The cross-up behind a husk, from above.
5. The Rend family's seam on two targets, its charge at 60 t and the full Well; the eclipse cone at release.
6. The HUD moveset row with the dome family active (light, guard, step lit), and in a lit room (guard and step plain).
7. The Reliquary's Tenebris drawer: the moveset row and the three families, the Rend hovered.
8. Through `tools/review/review-onlooker.ps1`: the slip and the step from a second player's view.

## Critique answered

- **1 (GuardService cannot hand off).** Half right. `GuardService` already has the hand-off: `MovesetDispatcher.runHeld`
  calls `GuardService.standIn` on any tick the guard move claims nothing, and the server's `guarding()` reads only the
  stand-in session (`GUARDS`), not `Moveset.held`. What broke it was this design's `holdsChannel()`, which keeps a held
  session past a lapsed claim. The slip now drops `holdsChannel` and claims on shade and "drawn", so the existing
  stand-in covers both mid-hold shade loss and the spent window; no `GuardService.standIn/standDown` is added. The
  stand-in opens Riposte's window as the plain block does; the design now says so. GameTest added.
- **11 (the baghnakh has no sneak-use hold).** Wrong for the current tree: framework step 1 is built.
  `LivingBaghnakhItem` extends `LivingToolItem`, which routes use, use tick, release, stop and duration through
  `moveset/FormGuard` (`USE_TICKS` 72000, `MovesetDispatcher.runHeld` each tick), so a kit guard runs with the claws
  out. No change beyond naming `FormGuard` in Homes and the GameTest.
- **17, `ManipulationFamilyRegistryTest` 12/29.** Right; stated as 12/29 to 13/30.
- **18 (sound).** `void_shroud` and `umbral_step` are already in `ManipulationCastSounds.CAST_EVENTS`, so the slip and
  step use their existing cast events; no `moveset.*` events and no `registry-ids.txt` change.
- **12, the Absorption rider.** The untarget is shared through one helper, and "Own" names the difference.
- All other findings (2 to 10, 13 to 16, 19) were right and are changed in place above.
- **Cross-school read: 'the Tear' vs `UmbralTearGeometry`.** Right: the new family's `UmbralTearSculpting` and
  Reversal's existing `UmbralTearGeometry` shared a name, and Mortem's tether accent is also "the tear". The collision
  was a name, not a mechanic (the seam-and-spend hold is still the only heavy that picks targets by aim and spends
  Obscured), so the mechanic is unchanged and the family is renamed after its baseline: label "the Rend", classes
  `UmbralRendFamilySculpting` and the new pure `UmbralRendFamilyRules`, factory `Sculptings::umbralRendFamily`, tests
  `UmbralRendFamilyRulesTest` and `rend_family_*` GameTests. `Family` in the names keeps them apart from the built
  `UmbralRendManip` / `UmbralRendRules` / `UmbralRendGeometry`. Reversal's geometry keeps its name; "Tear" now means
  Reversal's look only.
