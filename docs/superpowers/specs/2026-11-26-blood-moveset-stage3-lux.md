# The blood moveset, stage 3: Lux

Status: **school design, 2026-11-26, revised after critique the same day.** Built without a per-school gate on the
owner's standing instruction; every call here is the writer's and goes to `docs/OPEN_QUESTIONS.md` as a builder's call
when built. Every number is a first value.

Framework: [stage 3 families](2026-11-26-blood-moveset-stage3-families-design.md). Survey:
`.superpowers/sdd/2026-11-26-moveset-stage3/survey/lux.md` (8 Lux memories).

**What Lux already is.** Lux has one state, Illuminated (one level, 120 ticks by default). It is laid by Lux hits and
by light that does no harm (the searchlight, the Beacon, the Wake, the Eye's slit, the spear's burst). It is spent by
the cash-in casts: Prismatic Reproof (x2), White Verdict (x1.5, also on Veiled or invisible), the Eye's Burst (x1.5).
It strips concealment past four blocks and bursts against Obscured. The searchlight adds a second, private quantity:
**heat**, built by holding the beam on one body and spent by the flash.

**The loop this design builds.** Lux plays as revelation, then judgement. Everything the player does with the moveset
either *lights* a body or *heats* the one body they are focused on, and the heavy spends both:

- the light banks a needle of light off a wall to reach what the look cannot, and warms a lit focus;
- the guard turns what is thrown at the player back on its thrower, and glares a melee striker into the focus;
- the movement glides over a fight and lights everything under it;
- the heavy's beam heats the focus to full (only the beam can), its flash spends a little heat, and the release of a
  full-heat hold looses the White Verdict down the beam, consuming Illuminated.

Heat moves from the beam's private session into one per-caster **focus** (`LuxFocus`), so the light, the guard and the
heavy all feed the same number, and only the heavy finishes it. No other school has a single-body build-up fed by
three slots; Lux stays a marksman's school, not a brawler's.

## 1. Homes

Nine manipulations: the survey's eight, plus one new (`specular_pane`). Re-counted against the survey: 8 + 1 = 9 rows.

| Memory | Rank / Degree | Home after stage 3 | Role |
|---|---|---|---|
| `hematic_flare` | Humilis / D0 | **Heavy family baseline**: the hold (searchlight) and the accent (flash). Its kit light is **the glint**, also registered as Lux's school `LIGHT`. Its R cast becomes **the Reveal** (section 5) and stays pinnable. | RING |
| `white_verdict` | Perfectus / D6 | **Form of the Flare family, level 4**: the release of a full-heat hold. Its charged R cast stays pinnable (a form equipped alone to pin it). | form |
| `specular_pane` (new) | Summa / D3 | **Lux `GUARD` school move** (the pane). No R cast. | SCHOOL |
| `radiant_wake` | **Summa / D3** (re-ranked from Magister) | **Lux `MOVE` school move**, the hold (the glide). Its R cast (glide with the heal-and-mark aura) stays pinnable. | SCHOOL |
| `conjure_spear` | Mediocritas / D1 | Weapon form, a Lux ring entry. Clicks stay the spear's; `MOVE` is the glide, `GUARD` the pane (section 3.3). | RING |
| `prismatic_reproof` | Mediocritas / D1 | Auxiliary pin: the forward cone that cashes Illuminated x2. Stays R-only (CQ-23 A). | PIN_ONLY |
| `hematic_beacon` | Mediocritas / D1 | Auxiliary pin (the zone); its light trace stays a ring-only tool in the open grip. | PIN_ONLY + tool |
| `lumen_suture` | Mediocritas / D1 | Auxiliary pin (heal, shield, cleanse). | PIN_ONLY |
| `unclosing_eye` | Perfectus / D8 | Auxiliary pin, Saint gift; keeps its D8 floor and Seraphae's trial. | PIN_ONLY |

Every one has a way to reach it: three school sockets, one family with two gestures from forms, one weapon form, four
pins (plus the R casts of the Flare, the Verdict and the Wake), one tool.

**Where Lux's `LIGHT` answers.** The Flare is Lux's only family, and the spear's clicks are its own, so in play the
glint is always answered by step 1 of the slot order (the Flare's kit light). `Moveset.registerSchool(LUX, LIGHT,
hematic_flare)` is still made: it fills the Reliquary's moveset row and answers for any later Lux family.

## 2. School moves

### 2.1 `LIGHT`: the glint (owner `hematic_flare`, Humilis, D0)

A tap fires a needle of light down the crosshair. If it meets a wall before a body, it **banks once** off the face, as
light off a mirror, and runs on. The player lights what stands around a corner or behind cover by aiming at the wall.

| | |
|---|---|
| Input | Left click in the weapon grip with the Flare family active. `wants`: weapon grip, `hematic_flare` known, the glint's 12-tick cooldown clear. Both sides decide it from the known list and a client-side cooldown copy. |
| Leg 1 (server, tick 0) | One swept ray from the eye, reach 12 x Sanguine Reach x Bright Eyed perception, radius 0.35 (`ManipulationCombatHelper.swept`, `canHarm`). A body met before any block is struck. |
| The bank | If a block's collision face is met first (fluids ignored), the needle reflects off it once, `r = v - 2(v . n)n` (`SpecularPaneRules.reflect`, the pane's own maths), and leg 2 runs from the contact point for 8 x the same scale, radius 0.35. The first body on leg 2 is struck. No second bounce; one body at most. |
| On an unlit body | 1.5 x Crimson Mastery Lux damage, `APPLY_STATE`: Illuminated 60 ticks, or **120 on a banked hit** (the light found what was hidden). |
| On a lit body | 2.0 x Crimson Mastery, no re-apply, and **+0.12 heat** by the focus rules (section 3.2; capped at 0.7). |
| On an Obscured body | The opposite-school burst fires as for any Lux hit (`SchoolReactionRules`); nothing new. |
| Price | 5 mL a tap through `hematic_flare` on the Sculpting pulse path (`tryPerformVerbPulse`, a one-pulse price like `GuardService.ParryPrice`). A tap burns no Temper (NQ-04-8, "a lash tap burns nothing"; the glint is held to the same rule: builder's call). |
| Mastery | A paid tap banks 12 ticks on a caster tap bank, credited by `SculptingRules.creditedUses(banked, 12)`: one credited use of the Flare per 80 banked ticks, about one per seven taps, the same rate as any held Sculpting. |
| Cooldown | 12 ticks (the whip tap's 12). |
| Miss | No body on either leg: the needle runs to its end, pays 2 mL, lays nothing. It never hands the click to the whip. |
| Short blood | Temper never refuses; if the 5 mL cannot be paid the glint fizzles at the Staff's head (a dim cue) and nothing is charged. |
| Protected ground | Touches no block: the bank reads a face and changes nothing. |

*Why it is its own:* the whip tap is a 7.5-block physical strand with an arc; Ductilis's arc tap takes the nearest body
in a cone and marks it on a second tap; Ferric's flick leaves a needle in the body; Mortem's cut is a short melee
affliction. The glint is the only light move that turns a corner: its point is where the player aims it *off*. Inside
Lux it does not repeat the Flare's R cast, which becomes the Reveal (section 5): a piercing, harmless line.

**Damage against the heavy** (first values, for the balance pass; M = Crimson Mastery):

| Source | Per use | Cadence | Sustained | Blood |
|---|---|---|---|---|
| Glint on a lit body | 2.0 M | 12 t | 3.3 M/s | 5 mL a tap (0.4 M per mL) |
| Flash | 2 to 8 by heat | 20 t, and spends heat | about 3 a second at best, with the beam held | beam 40 mL/s |
| Verdict release | 12 M x1.5 = 18 M on every body in a 24-block line | one per 100-tick cooldown and a 20-tick hold | 3.6 M/s per body, all at once | 735 mL + the hold's beam |

The light is the steadiest per mL on one body and cannot reach full heat; the Verdict is the spike, pierces a line and
is the moveset's only cash-in of Illuminated. The balance pass checks that ordering in play.

### 2.2 `GUARD`: the Specular Pane (owner `specular_pane`, new, Summa, D3)

Sneak and hold right click: blood hardens from the forearm into a kite-shaped pane of light 1.1 blocks ahead, facing
the look. It is a mirror. It stops no projectile; it sends it somewhere else.

| | |
|---|---|
| Input | Sneak + right-click hold in the weapon grip (or with the Living Spear out). A `VerbSculpting` kit move, `guard("specular_pane", Sculptings::specularPane)`. `claims` every aim. |
| Shape | Centre `eye + look x 1.1 - up x 0.3`; half width 0.9, half height 1.1; normal = look. Turns with the look at most 20 degrees a tick. |
| Early catch (server, each held tick) | For every `Projectile` within **1.1 + its speed + 0.5** blocks of the pane, not owned by the caster or an ally, not in `#hemomancy:pane_unreflectable`, moving toward the pane (`v . n < 0`): if its **next** move `p -> p + v` crosses the pane's rectangle (`SpecularPaneRules.crosses`), it is **returned** now. The player's tick runs after the level's entity tick, so the next move is the one the projectile has not made yet; the speed-scaled radius means no projectile can end a tick outside the search and its next one past the pane. |
| Backstop | `SpecularPaneEvents.onImpact(ProjectileImpactEvent)`: when the hit entity is a caster with a raised, paid pane, and the projectile is reflectable, came from inside the pane's 60-degree front arc and moves against the normal, the impact is cancelled and the projectile is returned there. Both paths call the same `SpecularPaneRules` and the same return. |
| How it returns | If the shooter is Illuminated, the projectile is aimed back at the shooter's body (the light knows its source). Otherwise it leaves by specular reflection, so a squarely faced pane sends it straight back and an angled pane banks it. `Projectile.deflect` with a custom `ProjectileDeflection`. Speed is kept; owner becomes the caster; the projectile is recorded in the pane's session set for 100 ticks. |
| Fresh pane | The first 6 ticks after raising: a returned projectile leaves at x1.5 speed and lays Illuminated 240 instead of 120. A re-raise inside 12 ticks of lowering gets no fresh window. |
| A returned projectile lands | Consumer-stage entry (`returned`, reads what lands): only if the hit's final amount is above 0, it lays Illuminated 120 (240 fresh) on what it strikes and feeds the focus **+0.2** (switching rules apply). Damage is the projectile's own; the kill is the caster's through the projectile's new owner. |
| Melee from the front | Defender-stage entry (`struck`): a direct melee hit from within 60 degrees of the look is **met as the plain block meets it**, through `GuardService.meet(event, player)` (the block share and its `moveset_guard` price per point; a hit that cannot be paid lands whole and drops the pane). The pane adds its own answer: the striker is **glared** (Blindness 30 ticks, knocked back 0.4, no damage), Illuminated 120, and **takes the focus** at +0.35. 10-tick lockout per striker for the glare. |
| Pace | 0.7 of walking (`movement(Player)`, through `HeldSkills.pace`). |
| Price | Upkeep 2 mL a 10-tick pulse (4 mL/s, band 1: 0.5 Temper a second) through `specular_pane`; each return 5 mL as a one-pulse price on the same owner; melee met at the plain block's price. |
| Short blood | An unpaid upkeep pulse drops the pane (the guard's dry message key, a 10-tick lockout). A return that cannot be paid lets the projectile through untouched. |
| Unreflectable | `#hemomancy:pane_unreflectable`: `minecraft:wind_charge`, `minecraft:breeze_wind_charge`, `minecraft:wither_skull`, `minecraft:dragon_fireball`, and the boss projectiles in `EntityInit`: `hemomancy:infected_bolt`, `hemomancy:stained_lance` (Annetta), `hemomancy:mycophant_glob` (the Mycophant), `hemomancy:coagulum_projectile` (Phlegethosoma), `hemomancy:vesper_scute_projectile` (Vesper). No Saint fires a `Projectile` entity today; a new one joins the tag. Tagged projectiles pass through the pane and land as they would. |
| Protected ground | Places and breaks nothing. |

*Why it is its own:* the plain block halves every blow and pays per point; the Riposte parries in a window; the
Congeatio and Ferric walls are placed cover; Flammeus's cautery stores heat and vents it; Tenebris's veil makes a
strike miss. The pane takes in nothing that is thrown: it changes where a projectile goes, aimed by the player's look,
and it turns a melee striker into a blinded body the heavy is ready to judge. Against melee it guards as the guard
key always guards (the framework's BM-2), so a Lux player who learns the pane keeps the block they had at D1.

### 2.3 `MOVE`: the Wake glide (owner `radiant_wake`, re-ranked to Summa, D3)

Replaces only the **hold** of the movement key. The press stays the plain rush; the cling and the tendon stay plain
wherever they would take.

| | |
|---|---|
| Input | `MoveStrike.hold`, asked once, at the latch tick (the key still held 5 ticks after the press), as the cling and tendon are. Claims only when the player is airborne, not in water, not elytra- or creative-flying, vertical speed under +0.25 (near a jump's top or falling), the `radiant_wake` R channel not running, and `MoveService.plainLatch(player)` returns `NONE` (no cling, no tendon would take). Otherwise `false`: the plain latch answers. So jump, rush, keep holding: the rush becomes a glide. A press on the ground followed by a walk off a ledge does not glide; the glide is chosen at the latch, intended. |
| Each tick (rules) | In order, after vanilla gravity and drag: (1) **pull-up**, if the look is above level and horizontal speed is over 0.6: horizontal loses 0.08, vertical gains +0.16, no thrust; (2) otherwise **thrust** 0.04 along the flat look, only while horizontal speed is under the cap (level cruise cap 0.55); (3) the fall is clamped: vertical no lower than -0.08. **Stoop:** looking more than 45 degrees down *while falling faster than 0.2* lifts the fall clamp to -0.6 and the cap to 1.0. Above the cap no thrust is added; speed carried in (a rush, a stoop) bleeds by vanilla air drag. Fall distance resets every tick. |
| What that gives | A pull-up only trades stored speed for height: from a stoop's 1.0 it climbs about two blocks and stops lifting at 0.6; a held pull-up then glides down at -0.08 with no thrust. Level cruise never passes 0.55, below the rush's 0.9 impulse. |
| Each 10-tick pulse (server) | Bodies the caster may harm in a box 4 blocks out and 6 down from the feet are Illuminated for 60 ticks (`SchoolStates.apply`, no damage). |
| Price | 5 mL a pulse (10 mL/s, band 1: 0.5 Temper a second) through `radiant_wake`. First pulse at the latch. No cooldown; the R cast keeps its 80. |
| Ends | Release, landing, water, elytra, creative flight, touching a face, or the `radiant_wake` R channel starting (the glide yields to the channel, which glides on its own terms). On a face with the key still held the glide hands back to the plain latch the next tick, which clings (`MoveService.relatch(player)`). |
| Short blood | An unpaid pulse ends the glide; the player falls normally from that point (fall distance counted from there). |
| Client | The owner's motion is predicted, as the rush is: the framework's new `MoveStrike.predictTick(Player, int)` runs each client tick while the latch is held. `WakeGlideMove` runs the client copy of the claim test at the latch and then applies the same `WakeGlideRules` motion locally. It stops predicting at any end condition, and if the owner's `WAKE_GLIDE` cue has not arrived within 4 ticks of the latch (the server declined). The server runs the same rules for its own record, pays, lights and resets fall distance, and sends motion (`hurtMarked`) only when its result differs: a dry end. The HUD's `MOVE` cell lights from the same airborne test. |
| Flight | Not flight. No `FlightArbiter` grant; `mayfly` is never touched. |

*Why it is its own:* the plain rush is a burst, the cling a hold on a face, the tendon a pull to a face. Flammeus's
updraft launches up, Congeatio slides on laid ice, Ferric vaults off a face, Ductilis crosses to a marked body,
Mortem travels under the ground, Tenebris blinks through dark. The Wake is the only sustained drift through open air,
trading speed for height, and the only movement that marks what it passes over.

## 3. Heavy families

### 3.1 The Flare (baseline `hematic_flare`; one loadout entry)

| Gesture | Form | What it does |
|---|---|---|
| Quick release (5 ticks or less) | none | The beam opens and closes, one pulse paid. Never looses the Verdict, whatever the heat. |
| The hold | `hematic_flare` (baseline) | The searchlight, as built: reach 2.5 x verb reach, width 1, pace 0.85, 20 mL a pulse (40 mL/s, band 2). Lights every body it crosses (100 ticks). Heat builds on **the focus** in `LuxFocus`. |
| The accent | `hematic_flare` (baseline) | The flash, as built: 2 to 8 by heat (at least 0.3), Blindness 60, Illuminated 240, 20 ticks apart. It spends the focus's heat. |
| Hold to full, then release | `white_verdict`, form level 4 | The White Verdict leaves the Staff's head down the beam's line at charge 1 (range 24, width 1.5, 12 x Crimson Mastery, x1.5 and consumes Illuminated). |

**The Verdict release, one rule** (`FlareBeamRules.loosesVerdict`, pure). On `end(player, released = true)` the
Verdict looses only when every one of these holds:

1. the hold lasted at least **20 ticks**, and the beam was on the focus for each of its **last 10**;
2. the focus's heat is **1.0**, which only beam ticks can reach (glint and pane feeds stop at 0.7, section 3.2);
3. the focus is in `lit(player)`;
4. `white_verdict` is known and available (`Moveset.knows`) and off its cooldown.

It then pays Verdict's own price (735 mL, its Perfectus R band, 8 Temper) through `white_verdict` on the Sculpting
pulse path and fires `WhiteVerdictManip.loose(player, owner, 1.0F, origin, look)`, the line beam pulled out of its
`getAction`. Verdict's 100-tick cooldown starts; focus heat goes to 0. Any check that fails, or blood that cannot be
paid, ends the beam quietly and **keeps the heat**, so a flash is still there on the next hold.

So holding the beam on one body is the only way to load a Verdict, and the heavy asks the Lux question every time:
flash now (cheap, sooner) or hold to full and judge. Prismatic Reproof would fit the quick release but stays R-only by
CQ-23 A; the Eye is a Saint gift and stays a pin.

### 3.2 The focus (`LuxFocus`, shared by the three slots)

One record per caster: focus body id, heat 0 to 1, last fed tick. Pure maths in `LuxFocusRules`.

| Rule | Value |
|---|---|
| Beam on the focus | +1/50 a tick (as built), up to 1.0 |
| Glint on a lit body | +0.12, but never past **0.7** (`FEED_CAP`) |
| Pane: returned hit | +0.2, never past 0.7; obeys switching |
| Pane: melee striker | **Always takes the focus**: the old focus is dropped and heat restarts at 0.35 (a body in the player's face is the one to judge) |
| Afterglow | No decay for 20 ticks after the last feed, then -2/50 a tick (the built off-beam rate) |
| Switching | A glint, beam or returned-hit feed to a body that is not the focus takes the focus only while the focus is cold (< 0.1); otherwise it is lost |
| Lost | The focus dies, leaves 32 blocks or the dimension, or the caster logs out (session state, cleared through `TransientServerStateEvents`) |

From cold: taps alone stop at 0.7 (seven lit taps, about 84 ticks); the beam alone reaches 1.0 in 50; a glared
striker plus the beam in 33, held to the 20-tick minimum.

### 3.3 The Living Spear (weapon form)

Not a mastery family. Its clicks stay its own (Illuminated on hit, the 30-point Lux meter, the burst, the riptide
lunge). Its `MOVE` is the Wake glide and its `GUARD` the pane: the spear carries no `KeepsItsSneakUse` marker, so
`Moveset.formGuards` already lets it guard. `LivingSpearItem` asks `FormGuard` in `use` and `releaseUsing` today, but
not in `onUseTick`, `onStopUsing` or `getUseDuration`; this design adds those three (section 7), so the guard ticks,
lowers and lasts as `FormGuard`'s javadoc requires.

## 4. New manipulations

### 4.1 `specular_pane`: Specular Pane

| Field | Value |
|---|---|
| Class | `common/manipulation/lux/SpecularPaneManip.java`: refuses on R (`canPerformAction` false, message `message.hemomancy.specular_pane.guard_only`); joins `AuxiliaryPins.Traits.refusesKey` (since the closing pass review fixes: `setKeyPress(KeyPress.REFUSES)` on its registration) |
| Registry | `new SpecularPaneManip("specular_pane", 2, 20, 0, EnumManipulationType.CONTINUOUS, EnumManipulationRank.SUMMA, EnumBloodTemper.LUX, EnumVeinSections.ARMS)` |
| Setters | `.setSecondaryTend(EnumBloodTemper.FERRIC)`, `.setKit(() -> MovesetKit.of().guard("specular_pane", Sculptings::specularPane).build())`, `.setDrudgeAction(DrudgeAction.DRUDGE_UNSUPPORTED, ...)`; then `Moveset.registerSchool(LUX, GUARD, specular_pane)` |
| Rank and Degree | Summa, D3, base Loom. Fills Lux's empty Summa rung beside the re-ranked Wake (D-26). |
| Loom recipe | `memory_specular_pane.json`: catalyst `minecraft:tinted_glass`; enzymes lux 2, ferric 1; blood 250 (unique signature; passes `EngramRecipeSweepTest` at Summa) |
| Tree | `ManipulationTreeInit.register("specular_pane", 1236, 245, "prismatic_reproof")` |
| Liber | `incandescent.json`: "Specular Pane (CONTINUOUS): held behind the guard, it turns what is thrown back at the thrower if the light has found them, and off its face if not. A blow against it is met as the guard meets it, and the striker is blinded and lit." |
| Lang | name, `.desc`, `item.hemomancy.memory_specular_pane`, `.moveset.guard`, two Mnemonist inquiry lines + `dialogue_inquiry/mnemonist/hemomancy/memory_specular_pane.json`, the guard-only message |
| Sound | `manipulation.specular_pane.cast` in `ManipulationCastSounds.CAST_EVENTS` (raise), aliased at first to `minecraft:item.trident.return` at pitch 1.4; the real file per `docs/SOUND.md` later: a wet glassy stretch, **no bell or chime** |
| Other tables | Vesper `excluded("specular_pane", "a guard; Vesper's Lux stance defends with the spear")`; `LuxUmbraEchoCasts.register("specular_pane", ...)` (the pane raised and one shard returned); no entity cast |
| Assets | `models/item/memory_specular_pane.json`; overlay `textures/item/memories/memory_specular_pane_overlay.png` (a kite silhouette, Lux palette) from a row in a `tools/model_export/` sprite script |
| Snapshots | `frozen/registry-ids.txt` (manipulation, memory item, sound event), `frozen/creative-tab-order.txt` |

No other new manipulation: the light, the heavy and the movement each have an existing memory whose own mechanic fits.

## 5. Re-ranks, merges, retirements

| Change | What | Why |
|---|---|---|
| Re-rank | `radiant_wake` Magister (D5) to **Summa (D3)**; `alignLevel` 55 to 20; recipe feather, lux 3, 300 mL (was lux 4, 450) | The framework wants `MOVE` by D3, and the Wake is the only Lux memory that moves the caster. It also fills the Summa rung D-26 parked. It now weaves on the base Loom. Its R channel arrives at D3 with it: the price (30 mL/s), the heal of 1 a second to the caster and allies within 7, and the damage to lit hostiles are all a balance-pass row. |
| Merge | `white_verdict` becomes a form of `hematic_flare` at level 4 (`ManipulationFamilyRegistry`: 13 families, 30 forms) | Its line beam is what a fully heated searchlight should loose. Rank, price and recipe stay; learning it now also needs the Flare at level 4. Its tree node goes (forms are not nodes). |
| Kit | `hematic_flare` gains `.light(new FlareGlintLight())` and is the Lux `LIGHT` school owner | The Flare is the school's light-bringer; the bank shot is its quick form. |
| Changed R cast | `hematic_flare`'s R ray becomes **the Reveal**: a piercing line of 24 x Sanguine Reach x Bright Eyed, no damage, Illuminated 180 (+20% a Bright Eyed level) on every body it passes, and Invisibility removed from each (not from bosses, `HemoEntityPredicates.isBoss`). Price 125 and cooldown 30 stay; it still refuses before paying with no body in the line. Drudge and entity casts keep their own rules. | Its old ray (one body, 3 damage, lit) would be the glint at twenty times the price. The Reveal gives the pin a job only it does: strip concealment along a line before a Verdict. |
| Kit | `radiant_wake` gains `.move(WakeGlideMove::new)` and is the Lux `MOVE` school owner (role `SCHOOL`) | |
| Weapon | `LivingSpearItem`: the dead "tame / unleashed" toggle on use goes (and its two tooltip keys) | Cleanup: nothing reads the tag. Guarding does not depend on it (section 3.3). |
| Kept | `prismatic_reproof`, `lumen_suture`, `hematic_beacon`, `unclosing_eye` stay pins | CQ-23 A (Reproof R-only), a buff, a placed zone, a Saint gift. |
| Retired | none | |

Lux's ladder after: Humilis 1, Mediocritas 4, Summa 2, Magister 0, Perfectus 1 (+ the Eye at D8). Magister is now
empty; that is a balance-pass row, not a slot gap.

## 6. Looks

All on the Lux school material (`LuxUmbraRenderTypes.LUX`, `LuxUmbraBatch.Material.LUX`), built from the
`LuxUmbraGeometry` primitives (`ribbonPath`, `card`, `stream`, `surface`) with `RIBBON`, `WISP` and `FOCUS` sprites,
white base tint, the two accents (pale core `0xFFD2C4`, clot `0x7A1020`), seeded by `CueSeed`. Timing in pure rules
classes in `common/manipulation/lux/`. Hooked in `ManipulationVisualRenderer` before the shared tiers. No rings, no
funnels, no vanilla particles; HutosLib glow motes only as accents. Easing is `HemoEasing` throughout.

### 6.1 `FlareGlintGeometry` (`Form.FLARE_GLINT`, burst, 8 ticks; `FlareGlintRules`)

The cue carries the bank point when there is one, so the needle draws as one line or as a **bent** line: that kink is
the move's read, and it sets the glint apart from the Lux beams, which are all straight.

| Layer | Drawn as |
|---|---|
| Shell | a thin translucent ribbon (alpha 0.28) per leg, Staff head to bank to hit, tapering toward the hit; `WISP` cards flicker against the travel |
| Clot thread | a darker ribbon under the core, so the light reads as blood drawn thin |
| Core | a `stream` 0.03 wide in the pale core colour, continuous through the bank |
| Muzzle knot | a `FOCUS` card at the Staff's head (`CasterFrame.hand`, `HeldWeaponPose.top`) |
| Bank flare | at the bank point: a flat `card` on the face, aligned to it, and a short pale splash of three `stream`s along the reflected heading |
| Hit star | four short crossing `stream`s and a `FOCUS` card at the hit; on a lit body two extra spokes and the core thickens (heat added) |
| Miss splash | on the final block: a flat `card` on the face and two motes |

Timeline: strike 0 to 1 (both legs full length at once, `HemoEasing.easeInOutCubic` on the core width), hold 1 to 3,
fray 3 to 8 (widths grow, alpha falls, wisps drift up; the bank card lasts to 8). First person: drop the nearest 30% of
the shell; no wisp near the hand.

### 6.2 `SpecularPaneGeometry` (`Form.SPECULAR_PANE`, attached, body-anchored; `SpecularPaneRules`)

| Layer | Drawn as |
|---|---|
| Membrane | the kite in the **pane's own plane**: six rows of four-corner quads from `LuxUmbraGeometry.surface(a, b, c, d, ...)` on the pane's right and up axes, bowed 0.08 toward the caster, alpha 0.22, slow shimmer per row. Never camera-facing, so an onlooker side-on sees a thin sheet edge-on and one in front sees the mirror. |
| Veins | three helical sinew strands (`ribbonPath`) from the forearm into the pane's base, splitting into capillaries across the membrane (taper 0.07, 0.05, 0.035), heartbeat `pow(max(0, sin(t x 0.6)), 4)` |
| Rim | a thick `ribbonPath` along the kite edge, clot underside, pale core line on top |
| Glare | on a melee strike: a `FOCUS` card at the contact point and the membrane at full brightness for 6 ticks |
| Fresh sheen | ticks 0 to 6 after raising: a pale core line sweeps base to tip |

Timeline: raise 0 to 3 (veins grow 0 to 1.5, membrane spreads from the base up 1 to 3, `HemoEasing.smoothstep`), hold
(heartbeat), struck 6 ticks (a `sin` overshoot in the rim), lower 0 to 5 (membrane frays upward, veins draw back into
the arm). First person: membrane alpha capped at 0.15, drawn 0.2 lower, the near vein segment skipped.
`OutpouringRules.woundOnly` gains the form (the pane is blood on the body).

`Form.PANE_RETURN` (burst, 8 ticks, same class): two ribbons, the incoming and the outgoing path, meeting at the
contact point with a pale core spark; the outgoing one longer and brighter, fraying along its length.

### 6.3 `WakeGlideGeometry` (`Form.WAKE_GLIDE`, attached; `WakeGlideRules`)

The Wake's own wing geometry (`RadiantWakeGeometry`, gliding state) is reused as it is. The new layer is what the
glide drops: from the soles, thin light streams fall toward the ground and fade before it, three to five at a time,
each a short tapering `ribbonPath` with a pale core; on each pulse that lights bodies, a single pale `FOCUS` card
blooms on each lit body's crown and fades over 10 ticks. Stoop: the streams lengthen and lean back. Pull-up: the
streams shorten and trail below. Timeline per stream: drop 0 to 6, fade 6 to 12.

### 6.4 The primed beam and the Verdict release

The searchlight's beam in `StrandRenderer` (`Accent.BEAM`) gains a primed state once the release rule would loose
(heat 1.0 and the last 10 ticks on the focus): the core throbs at the heartbeat and the far end swells into a `FOCUS`
knot on the focus. The release reuses `Form.WHITE_VERDICT` (Verdict's own geometry), sent from the Staff's head along
the beam's line. The Reveal R cast reuses `Form.FLARE` drawn the full length of its line.

## 7. Build list

### Create

| Path (`src/main/java/com/vincenthuto/hemomancy/` unless stated) | What |
|---|---|
| `common/manipulation/lux/FlareGlintLight.java` | `LightStrike`: `wants`, `strike` (two-leg ray, bank, damage, heat, price, tap bank, cue) |
| `common/manipulation/lux/FlareGlintRules.java` | pure: legs and bank, damage lit/unlit, banked Illuminated, miss price, cooldown, tap-bank credit, look phases |
| `common/manipulation/lux/LuxFocus.java` | per-caster session: `feed`, `take`, `heat`, `focus`, `spend`, `tick`, `clearSessionState`, `logout` |
| `common/manipulation/lux/LuxFocusRules.java` | pure: beam build, feed cap 0.7, afterglow, decay, switching, melee take |
| `common/manipulation/lux/SpecularPaneManip.java` | the memory; refuses on R |
| `common/manipulation/lux/SpecularPaneSculpting.java` | `VerbSculpting` guard: `holdsChannel`, `movement`, the early catch, the return, upkeep, return price; static `struck(LivingDamageEvent.Pre)` (defender: `GuardService.meet`, glare, focus) and `returned(LivingDamageEvent.Pre)` (consumer, only on a final amount above 0) |
| `common/manipulation/lux/SpecularPaneEvents.java` | `@EventBusSubscriber(modid = Hemomancy.MOD_ID)`: `onImpact(ProjectileImpactEvent)`, the backstop |
| `common/manipulation/lux/SpecularPaneRules.java` | pure: pane rectangle, segment crossing, search radius by speed, front arc, `reflect`, aim at a lit shooter, fresh window, look phases |
| `common/manipulation/lux/WakeGlideMove.java` | `MoveStrike`: `press` false, `hold` (claim test), `tick` (rules, pulse light, pay), `release`, `predictTick` |
| `common/manipulation/lux/WakeGlideRules.java` | pure: order of pull-up, thrust and clamp; cruise and stoop caps; claim test; stream phases |
| `client/render/world/FlareGlintGeometry.java`, `SpecularPaneGeometry.java`, `WakeGlideGeometry.java` | section 6 |
| `src/main/resources/data/hemomancy/recipe/memory_weaving/memory_specular_pane.json` | section 4 |
| `src/main/resources/data/hemomancy/tags/entity_type/pane_unreflectable.json` | the nine entries of section 2.2 |
| `src/main/resources/assets/hemomancy/models/item/memory_specular_pane.json`, overlay PNG | section 4 |
| `src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_specular_pane.json` | inquiry |

### Change

| Path | Change |
|---|---|
| `common/init/ManipulationInit.java` | flare kit light; `specular_pane`; `radiant_wake` rank, align, kit move; `registerSchool(LUX, LIGHT/GUARD/MOVE, ...)` |
| `common/manipulation/family/ManipulationFamilyRegistry.java` | `family("hematic_flare", form("white_verdict", 4))` |
| `common/manipulation/lux/FlareBeamSculpting.java`, `FlareBeamRules.java` | heat through `LuxFocus` (the private heat and its 2x off-beam decay go); hold length and last-10-on-focus tracking; `loosesVerdict`; `end(.., released)` looses the Verdict |
| `common/manipulation/lux/HematicFlareManip.java` | the R ray becomes the Reveal (section 5) |
| `common/manipulation/lux/WhiteVerdictManip.java` | pull the line beam into `public static loose(...)`; `getAction` calls it |
| `common/manipulation/lux/RadiantWakeManip.java` | starting the R channel ends a running school glide (`MoveService.release`) |
| `common/manipulation/verb/Sculptings.java` | `specularPane` factory |
| `common/manipulation/moveset/MoveService.java` | `plainLatch(ServerPlayer) -> MoveRules.Latch` (what the plain latch would take, from the known owners; names no manipulation); `relatch(ServerPlayer)` for a school hold that ends on a face |
| `common/manipulation/moveset/MoveStrike.java` | `default boolean predictTick(Player player, int ticksSinceLatch) { return false; }` |
| `client/event/MovesetMoveInput.java` | while latched, call the school move's `predictTick` each client tick until it returns false |
| `common/manipulation/moveset/GuardService.java` | `public static boolean meet(LivingDamageEvent.Pre, ServerPlayer)`: the plain block share and its per-point price for a caller that has already tested its own arc (names no manipulation) |
| `common/manipulation/moveset/AuxiliaryPins.java` | `SpecularPaneManip` in `refusesKey` (since the closing pass review fixes: no class list; the registration declares `KeyPress.REFUSES`) |
| `common/damage/DamageStages.java` | `SpecularPaneSculpting.struck` in `defenders`, `returned` in `consumers` |
| `common/event/TransientServerStateEvents.java` | `LuxFocus`, the pane sessions, the glint cooldown and tap bank: clears and logout |
| `common/item/harbinger/tool/living/LivingSpearItem.java` | `onUseTick` asks `FormGuard.tick` first, `onStopUsing` calls `FormGuard.stop`, `getUseDuration` returns `FormGuard.useDuration(entity, 36000)`; delete the state toggle and its tooltip |
| `common/init/ItemInit.java`, `ManipulationTreeInit.java` | memory item; pane node; drop the `white_verdict` node |
| `common/manipulation/ManipulationVisuals.java` | `Form.FLARE_GLINT` (with the bank point), `SPECULAR_PANE`, `PANE_RETURN`, `WAKE_GLIDE` |
| `client/render/world/ManipulationVisualRenderer.java`, `StrandRenderer.java`, `OutpouringRules` | hooks, `bodyAnchored` pane, primed beam, `woundOnly` |
| `client/render/tile/harbinger/crafting/echo/LuxUmbraEchoCasts.java` | pane echo |
| `common/entity/boss/endgame/VesperManipulationCoverage.java` | pane excluded |
| `common/manipulation/ManipulationCastSounds.java`, `assets/hemomancy/sounds.json` | pane cast event |
| `assets/hemomancy/lang/en_us.json` | section 4 keys; `hematic_flare.moveset.light`, the Flare's `.desc` (the Reveal), `radiant_wake.moveset.move`, `white_verdict.moveset.heavy`; spear tooltip keys removed |
| `data/hemomancy/recipe/memory_weaving/memory_radiant_wake.json` | lux 3, 300 mL |
| `data/hemomancy/books/libersanguinium/manipulations/pages/incandescent.json` | the pane line; the Flare line (glint, Reveal) and the Wake line say their slots |
| `src/gameTest/resources/frozen/registry-ids.txt`, `creative-tab-order.txt` | new ids |
| `src/gameTest/.../gametest/StrandGameTests.java` | the flare heat test (about line 1890) reads `LuxFocus.heat`, not `FlareBeamSculpting.heat`; the flash still leaves 0 |
| `src/test/.../manipulation/lux/FlareBeamRulesTest.java` | the off-beam decay case moves to `LuxFocusRulesTest` (afterglow); the build case stays |
| tests | `ManipulationFamilyRegistryTest` 13 / 30; `MovesetLoomCoverageTest` sees the pane |
| docs | `MANIPULATIONS_AND_CASTING.md`, `HEMOMANCY_REFERENCE.md` Lux and weaving table, `wiki/Blood-Systems.md`, `OPEN_QUESTIONS.md` (builder's calls, including the glint's Temper; the Magister hole; the Wake's R channel at D3; D-26 closed) |

No new payload: the glint rides `LashTapPacket`'s path, the pane and the glide ride the guard and movement payloads,
and the new forms ride `ManipulationVisuals`' existing cue.

### JUnit

| Test | Asserts |
|---|---|
| `LuxFocusRulesTest` | beam build to 1.0 in 50 ticks; glint and returned-hit feeds stop at 0.7; only beam ticks pass 0.7; a melee take replaces a warm focus at 0.35; a warm focus ignores a glint on another body, a cold one switches; 20-tick afterglow then decay |
| `FlareGlintRulesTest` | 1.5 / 2.0 by lit; a block met first banks the needle on the mirrored heading and leg 2 runs 8 x scale; no second bounce; a banked unlit hit lays 120, a direct one 60; miss pays 2; 12-tick cooldown; seven paid taps credit one use, one does not |
| `SpecularPaneRulesTest` | a segment through the rectangle crosses, one beside it or moving away does not; the search radius at speed 3.15 reaches a projectile 4.6 blocks out; square face reverses, 45 degrees mirrors; a lit shooter is aimed at; the front arc; fresh window 6 ticks and the 12-tick re-raise rule |
| `WakeGlideRulesTest` | claim refused on ground, in water, rising above +0.25, with the plain latch not `NONE`; fall clamp after gravity; a 100-tick held pull-up gains no net height; a pull-up from 1.0 lifts until 0.6 and then stops; level cruise never exceeds 0.55; the stoop cap only while falling faster than 0.2 |
| `FlareVerdictReleaseRulesTest` | quick release at heat 1.0 does not loose; a 19-tick hold does not loose; a hold whose last 10 ticks left the focus does not loose; heat from taps alone never reaches 1.0; looses at 1.0, known, available, off cooldown, focus in the beam; heat kept on refusal |
| `LuxMovesetGuardrailTest` (architecture) | the pane and the glide name no other school's class; `LuxFocus` is cleared on the hub |

### GameTests (`src/gameTest/.../gametest/LuxMovesetGameTests.java`)

| GameTest | Asserts |
|---|---|
| `glintAnswersOnlyUnderTheFlare` | no family active: the tap is the plain whip; the Flare active: the glint strikes a husk 10 blocks out; the spear out: the tap is the spear's jab |
| `glintLaysIlluminatedAndPaysTheFlare` | husk Illuminated 60; 5 mL paid through `hematic_flare`; no Temper burned |
| `glintBanksAroundACorner` | husk behind a wall corner out of line of sight; a tap at the wall at 45 degrees strikes it and lays Illuminated 120 |
| `glintOnALitBodyHeatsTheFocus` | second tap: focus is the husk, heat 0.12 |
| `glintMissPaysLittle` | no body: 2 mL, nothing lit |
| `flareRevealLightsTheLineAndStripsInvisibility` | three husks in a line, one invisible: all Illuminated 180, none hurt, Invisibility gone |
| `paneReturnsAnArrowToALitShooter` | lit skeleton shoots; arrow hits the skeleton; caster unhurt; 5 mL paid by `specular_pane` |
| `paneCatchesACrossbowArrowFromFiveBlocks` | an arrow at 3.15 a tick spawned 5 blocks out is returned; caster unhurt |
| `paneCatchesAnArrowFromPointBlank` | an arrow at 3.15 a tick spawned 1.5 blocks out is returned (early catch or backstop); caster unhurt |
| `paneBanksAnArrowFromAnUnlitShooter` | pane at 45 degrees; the arrow leaves on the mirrored heading |
| `paneMeetsMeleeAndGlaresTheStriker` | a zombie's hit lands at the plain block's share, paid through `moveset_guard`; the zombie is Blinded 30, knocked back, lit, and the focus at 0.35 |
| `paneDropsWhenDry` | no blood: the pane drops on the next pulse and cannot be raised for 10 ticks |
| `paneLetsUnreflectablesThrough` | a tagged projectile passes and hits |
| `paneUnknownFallsToThePlainBlock` | sneak + hold halves the hit |
| `spearTakesThePaneAndTheGlide` | spear out: sneak + use raises the pane; a 20-tick sneak hold released does not lunge; the movement hold glides |
| `wakeGlideTakesTheHoldInTheAir` | after 10 ticks falling, `deltaY >= -0.08`; 5 mL a pulse paid by `radiant_wake` |
| `wakeLeavesTheClingToPlainBlood` | at a wall the hold clings; gliding into a wall with the key held clings |
| `wakeGlideLightsWhatItPassesOver` | husks below are Illuminated 60 |
| `wakeGlideEndsDry` | an unpaid pulse ends it and the fall counts from there |
| `wakeChannelAndGlideNeverStack` | the R channel started mid-glide ends the glide; the hold declines while the channel runs; one owner pays per tick |
| `fullHeatReleaseLoosesTheVerdict` | Verdict known, Flare L4: 50 ticks on a husk, release: Verdict damage x1.5, Illuminated consumed, 735 mL paid by `white_verdict`, its cooldown runs, heat 0 |
| `quickReleaseAtFullHeatOnlyCloses` | heat 1.0 from a held beam, released, then a 3-tick hold released: no Verdict, no 735 mL paid |
| `releaseWithoutTheVerdictKeepsTheHeat` | Verdict unknown: release ends the beam, heat stays for a flash |
| `luxSchoolSlotsWakeAtTheirDegree` | D0 glint, D3 pane and glide learnable at the Brazier; D2 refused |

Each test builds in its own template, seeds its rolls and waits on conditions.

### Review shots (`movesetTuningClient`, a Lux scene)

1. The glint, first and third person, on a lit and an unlit husk, banked off a wall onto a husk behind a corner, and a
   miss on stone.
2. The pane raised, first and third person, and third person side-on (the plane must read edge-on, not as ribbons);
   the fresh sheen; a skeleton's arrow returned (`PANE_RETURN`) square and at 45 degrees; a zombie striking it (glare).
3. The glide in third person over a row of husks, in a stoop, and in a pull-up.
4. The primed beam at full heat and the Verdict release; the Reveal down a line of husks.
5. An onlooker's view of the pane and the glide through `tools/review/review-onlooker.ps1`.
6. The Reliquary's Lux drawer: the moveset row (glint lit, pane and Wake dim with "Degree 3"), the Flare family
   tooltip with the Verdict gesture dim at level 4.

## Critique answered

- **11 (the spear fires its lunge under a sneak hold).** Wrong as stated: `LivingSpearItem.use` already asks
  `FormGuard.use` first, and `releaseUsing` already returns on `FormGuard.release`, which is true for any begun guard
  hold, so a guard released after 10 ticks does not lunge. The rest is right and is taken: `onUseTick`, `onStopUsing`
  and `getUseDuration` do not ask `FormGuard`, and the marker, not the toggle, decides form guarding. Section 3.3 and
  the Change list say so, and `spearTakesThePaneAndTheGlide` pins the no-lunge release.
- **7 (the light out-damages the heavy).** Taken by retuning the glint (1.5 / 2.0, 12 ticks, 5 mL) and capping its heat
  feed. The searchlight is left harmless: a wounding beam would blur it into the Eye's swept beam. The comparison table
  in section 2.1 is for the balance pass. On one body the light stays the steadiest damage per mL, by intent: the
  Verdict's worth is the spike, the pierce and the cash-in.
- Every other finding is taken in the body above.
