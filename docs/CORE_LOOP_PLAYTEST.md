# Core loop play-test script

Date: 2026-11-11 (core-loop round two, P12). For the owner's first played pass over the core loop overhaul, both rounds.
Every visual was already proven by a review client and every rule by a GameTest; what neither can tell is how it feels.
This script turns the feel questions from both build logs, the open CQ rows and the owner answer sheet into fourteen
sittings, each about 20 to 30 minutes; a fifteenth, the blood moveset, and a sixteenth, its stage 2 (the target
decides), were added on 2026-11-25, and four more, one for each school of stage 3's batch A (Animus, Flammeus,
Congeatio, Ferric), on 2026-11-26, then four for batch B (Ductilis, Lux, Mortem, Tenebris) the same day, and a
twenty-fifth for stage 3's closing pass (the Reliquary across all eight Tempers, learning a move at the Loom, the weapon
forms), and on 2026-11-27 a twenty-sixth for the Staff Cradle (the station that sets the Staff's moveset, a Temper, its
heavy family and each family's variant, and takes the fitting; and the Reliquary, which fills the radial for R).

## How to use it

- **One sitting per section**, in the order below (later sections lean on earlier ones). Write findings under each
  question as you go, then put rulings in `docs/OPEN_QUESTIONS.md`, the one list of open questions since 2026-11-14.
- **Status (2026-11-14).** The owner answered the question sheet on 2026-11-13 and an overnight build followed. A
  question below whose id is under "Rulings that bind" in `docs/CORE_LOOP.md` is answered; only its feel is left to
  judge. Lines that say "Ruled" or "since 2026-11-14" were updated on 2026-11-14. Sitting 5 was not (see its note).
- **Two ways to look.**
  - *Stills*: each section's review client places a scene, takes its shots into `<dir>/screenshots`, logs
    `<NAME>_REVIEW captured N` and stops itself. It is for looking, not playing. Start one with
    `./gradlew.bat run<Row>` (the row name with its first letter capitalised, for example `runVerbReviewClient`). When a
    new `"kind":"startup"` line appears in `<dir>/operator/journal.jsonl`, drop one op file into `<dir>/operator/inbox/`:
    `{"op":"create","name":"<user>","seed":"1"}` on a fresh directory, `{"op":"open","name":"<user>"}` on a reused one.
    Only one Gradle process at a time on this machine, review clients included.
  - *Play*: `./gradlew.bat runClient`, a new world with cheats on. Play in Survival (blood is only paid and Temper only
    burned outside Creative; Creative also reads every creature's blood). Use the `/hemo` commands below to skip the
    early Degrees; they are operator-only, and the four fixture branches exist only in development runs.
- **Keys.** Manipulation wheel `X` (its inner ring sets the verb, the Staff's grip and the cell hands; the verb key `Y`
  was removed on 2026-11-28), cast `R`, `G` flicks the Cradle Temper's weapon form out of the Staff and back, use (right
  mouse) to hold a verb, left click while a strand is out to snap it. Since 2026-11-25 (the blood moveset, sitting 15):
  with the Living Staff in the main hand a verb picked on the inner ring opens its grip and the Staff picked there takes
  the weapon grip (where an older sitting says "press Y", pick on the inner ring instead), the lashes and held
  memories are the weapon grip's strikes, `R` casts the one memory selected on the radial (pins on `R`, `G` and their
  sneak pair until 2026-11-27), and `Left Control` (shared with vanilla sprint) is the movement key. Since 2026-11-27
  the Staff's moveset is set only at the Staff Cradle (sitting 26): where a sitting says "pick" or "select" a family on
  the wheel for its heavy, set its Temper and that family as the heavy at the Cradle instead; where it says to pin a
  memory, equip it at the Reliquary, select it on the radial and press `R`. Sittings 1 to 14 predate it: where one says "select a lash and hold Projection", hold use with the Staff
  in the weapon grip and the family set as the heavy at the Staff Cradle. Since stage 2 (sitting 16), where one says "select a tool
  memory and hold Projection", knowing it is enough: aim and hold in the open grip; only Vascular Dowsing, Hematic
  Beacon and Hematic Hewing are still selected, on the radial.

### Common setup for a play world

Run these once, as yourself, at the start of a sitting (each takes an optional player at the end):

```text
/gamemode survival
/hemo blood activate
/hemo degree set 6
/hemo blood setmax 12000
/hemo blood fill
/hemo skills setpoints 60
/hemo temperpool carried
```

Then learn what the sitting needs with `/hemo manipulations add <id>` (the ids are listed in each section) and spend
skill points in the skills tab of the Field Notes (`B`). `/hemo manipulations level <0-4>` sets mastery; `/hemo temper
<temper> <value>` sets Temperament alignment (the permanent profile), which is not the Temper pool. Give yourself items
from the creative inventory before switching to Survival, or with `/give @s hemomancy:<id>`. The Temper vials show on
the Crasis Gauge (`hemomancy:crasis_gauge`, since 2026-12-03) worn in its Scarlet Vanity slot: hold V to raise it, or set
`crasisGaugeDisplay` to `HUD` for a dial beside the blood bar; give yourself one.

For a pass that feels the early game, skip the shortcut: `/hemo degree set 1` and play up.

### Suggested order

Sit them in the order of this table (top to bottom). The sitting numbers are ids, not the order: the moveset's eleven
sittings (15 to 26) come together at the end, plain blood first, then the Staff Cradle, the Reliquary and the Loom, then one Temper at a
time in the order a player learns their moves (the Degree each school's three moves open at is in brackets), and the
two-client sitting last, since its stills now show the moveset. "Stills" is the review client and its filter for the
sitting (`movesetTuningClient` is `./gradlew.bat runMovesetTuningClient -PmovesetOnly=<filter>`).

| # | Sitting | Needs | Stills |
| --- | --- | --- | --- |
| 1 | Verbs and the radial | nothing | `verbReviewClient` |
| 2 | Living blood | 1 | `livingBloodReviewClient` |
| 3 | Temper | 1 | `temperReviewClient` |
| 4 | Shapings, first and second wave | 1, 3 | `sculptingsReviewClient`, `secondSculptingsReviewClient` |
| 5 | Lashes, held memories and the skill line | 1, 3 | `strandReviewClient`, `lashTuningClient` |
| 6 | The ground network | 1, 2 | `groundNetworkReviewClient` |
| 7 | Farming and water | 2, 6 | `farmingReviewClient` |
| 8 | The menagerie | 3, 4 | `menagerieReviewClient` |
| 9 | The Living Staff and mining | 1 | `staffMiningReviewClient` |
| 10 | Living Land and Venous Cling | 1 | `livingLandReviewClient` |
| 11 | The day and the world's answer | 6, 7 | `dailyLoopReviewClient` |
| 12 | Teaching: firsts, the Liber, lessons | all | `coreLoopTeachingReviewClient` |
| 14 | The round-two visual fixes | 4, 9, 10 | `visualFixesReviewClient` |
| 15 | The blood moveset | 5, 10 | `movesetTuningClient`, the stage 1 shots named in section 15 |
| 16 | The target decides (moveset stage 2) | 4, 15 | `movesetTuningClient`, `yard,radial` |
| 17 | Animus's moveset (plain blood's school; the slab D3) | 15 | `movesetTuningClient`, `animus` |
| 26 | The Staff Cradle, the Reliquary and the radial | 15, 17 | `movesetTuningClient`, `cradle,closing-reliquary` |
| 25 | The whole moveset: the Reliquary, the Loom, the weapon forms | 15, 17, 26 | `movesetTuningClient`, `closing`, then `<school>-form` |
| 24 | Tenebris's moveset (D0, D0, D1) | 15, 25 | `movesetTuningClient`, `tenebris` |
| 20 | Ferric's moveset (D0, D1, D1) | 15, 25 | `movesetTuningClient`, `ferric` |
| 18 | Flammeus's moveset (D1, D1, D0) | 15, 25 | `movesetTuningClient`, `flammeus` |
| 21 | Ductilis's moveset (D0, D1, D3) | 15, 25 | `movesetTuningClient`, `ductilis` |
| 19 | Congeatio's moveset (D1, D1, D3) | 15, 25 | `movesetTuningClient`, `congeatio` |
| 22 | Lux's moveset (D0, D3, D3) | 15, 25 | `movesetTuningClient`, `lux` |
| 23 | Mortem's moveset (D0, D3, D3) | 15, 25 | `movesetTuningClient`, `mortem` |
| 13 | Two clients | 1, 5, 10, 15 | `tools/review/review-onlooker.ps1` (`-Only <prefix>`) |

---

## 1. Verbs and the radial

### Stills

`verbReviewClient` (dir `build/verb-client-review`, user `VerbReview`, 7 shots): plain Projection, a Shaping claiming
stone and passing dirt, an Absorption Shaping on items, the inner ring turning a held hand, a claimed Shaping in third
person, and the Staff drawing from a pig on the active verb.

### Fixture

No fixture. Common setup, then `/hemo manipulations add lignum_mortis` and `add pyretic_forge`, and give yourself a
`hemomancy:living_staff`.

### Try, in order

1. Open the wheel (`X`). Projection and Absorption sit on the inner ring beside the Living Staff. With an empty main
   hand pick Projection: its cell hand is conjured (its own price and cooldown). Pick Absorption: the hand turns. Pick
   Absorption again: it is dispelled with a refund.
2. Each inner-ring slice's tooltip says what picking it does with what is in hand now (`InnerRingHint`). A verb pick
   puts the selected memory down.
3. Select Lignum Mortis on the wheel, hold Projection on a log: the label by the crosshair names the Shaping and its
   price, and four ticks brighten while it claims. Look at dirt: the ticks dim and the plain verb runs.
4. Press the cycle key: it steps your equipped memories and skips the verbs (round two P3, task J).
5. With the Staff in hand, tap use briefly (20 ticks or less, no blood moved): your Primal Morphling is called, if one
   is equipped. Hold it: the Staff channels the active verb whatever is selected.
6. Adventure mode (`/gamemode adventure`) and hold Lignum Mortis on a log: the reticle shows the barred bone mark and
   "Refused", the action bar says why, and no blood or Temper is taken.

### Feel and balance questions

- Does the inner ring doing three jobs for a cell hand (conjure, turn, dispel) read? (2026-11-28; `VerbSelection.choose`.)
- Is the idle reticle faint enough not to clutter, and the claimed one bold enough to notice? (`VerbChannelOverlay`)
- Is 5.5 blocks of bare reach right against the Staff's 6 plus 1.5 per Living Conduit? (`VerbReach.of`;
  `SanguineProjectionTargeting`)
- The Staff's 20-tick tap for the Morphling: too short, too long? (`LivingStaffItem.MORPHLING_TAP_TICKS` 20)
- Ruled 2026-11-13 (CN-1): the cycle key keeps skipping the verbs. (`ManipulationEquipHelper.isVerb`)

### Known limits

- Other players' streams and selections are only right while they channel (round two P11, CQ-56); see sitting 13.
- The radial has no Shaping preview; the HUD label is the only one.

---

## 2. Living blood

### Stills

`livingBloodReviewClient` (dir `build/living-blood-client-review`, user `LivingBlood`): a Scriptorium's blood bar
just fed, turning, clotting and clotted through, each with its tooltip; the Vascular Status Gauge on a sutured, stalled
machine; a clotting flask's tooltip. `condenserReviewClient` (dir `build/condenser-client-review`, user
`CondenserReview`) shows the Sanguine Condenser. `visualFixesReviewClient` (sitting 14) shows the stall pip.

### Fixture

`/hemo tank clot` stands an Enzymatic Scriptorium two blocks ahead, fed 600 mL a full clot ago (all clot, no fresh
blood); `/hemo tank clear` removes it.

### Try, in order

1. `/hemo tank clot`. Read its blood bar and hover it. Hold Absorption on it: the clot comes out as Sanguine
   Formations (one per 400 mL), a smear under 400 is wiped.
2. Place a fresh Scriptorium, project into it, and watch the bar over five minutes: bright, then dulling, then a clot
   band rising (the clot reads the game time, which neither `/time add` nor sleeping moves, so wait it out).
3. Suture the machine to yourself (blood routing opens at the third Degree; you are at the sixth) and walk 20 blocks away:
   the bar shows a 7 by 7 broken-stitch pip with a pulsing gold halo on its top edge; hover it for the reason ("more than sixteen blocks away").
   Use the Vascular Status Gauge on it: it names the same reason.
4. Fill a Bloody Flask at the Alembic, carry it for ten minutes, drink it: fresh share as blood, clot as Formations.
5. Hang a scab spike (`pointed_blood_scorched_scab`) under a filled tank over a cauldron: the drip seats a Sanguine
   Condenser owned by the tank's owner; scrape it empty and it goes back to a cauldron.

### Feel and balance questions

- Is five minutes a working window or a timer that nags? (CL-5; `CoagulationRules` fresh window 6,000 ticks)
- Does the colour drain read in small bars, and is the clot band visible on a short bar? (`BloodVolumeBarWidget`)
- Built 2026-11-15 (CQ-6, LP-3, NQ-01-2): while a tank holds clot, half of the blood projected in wakes it, 2 mL of
  clot for each mL spent; a top-up only blends the tank's age. Does reviving feel worth it next to scraping? Try
  `/hemo tank clot`, then project into it and read the Gauge. (`CoagulationRules.pour`, `living_blood` server config)
- Built 2026-11-15 (LP-4, NQ-01-7): a sutured buffer clots and its suture wakes the clot from you at 4 mL per mL, about
  15 mL a minute for an idle 600 mL buffer. Is that upkeep noticeable but fair? (`BloodRoutingHelper`)
- Since 2026-11-15 (UN-55) the stall pip is 7 by 7 with a pulsing gold halo. Does a stall now read without a hover?
  (`BloodVolumeBarWidget`)
- The two free Formation sources (the crafting recipe, blood-stained stone at the Alembic) are closed since 2026-11-14
  (LP-1), and a bleeding mob sheds a Formation on 0.02% of its ticks (LP-8). Are Formations too scarce at D1 to D3,
  before the first Condenser?

### Known limits

- No hopper extraction of clot outside the Condenser; the Vitality Chalice is unbuilt; a bloodline member does not
  stand in for an offline owner (CN-9, ruled 2026-11-13, not built yet).
- The recipes that spend Formations were never rebalanced for living blood (CB-28, ruled 2026-11-13, not built yet).
- A scab spike drips from any tank above it, with no draw-rights check on the spike (CQ-3, ruled 2026-11-13, not built
  yet).
- Only the worn gourd grows or feeds its wearer since 2026-11-14 (FX-1); a gourd in the pack or hand does neither.

---

## 3. Temper

### Stills

`temperReviewClient` (dir `build/temper-client-review`, user `TemperReview`, 6 shots): the phials under the blood bar
at mixed fills, only the schools seen, a dry Blood Shot with "Dry of Animus", a cast paid by a catalyst, and the
Scrying Temper tab.

### Fixture

`/hemo temperpool carried` (every school at the largest cap), `/hemo temperpool dry` (every school empty),
`/hemo temperpool restore` (puts back the pool the first of them replaced). `/hemo temper get` reads Temperament.

### Try, in order

1. `/hemo temperpool dry`, `/hemo manipulations add blood_shot`, cast it on R at a pig: "Dry of Animus", 1.25 times
   the blood, 0.9 times the hit. Nothing is refused.
2. Put a `vivacious_enzyme` in the off hand and cast again: the enzyme dissolves into Animus and the cast is tempered.
3. Hold a Shaping dry (Lignum Mortis on a log): 1.5 times the blood, three quarters of the work.
4. Draw from a cow with plain Absorption: Animus fills, 1 Temper per mL drawn, up to the cap.
5. Use the Scrying podium's Temper tab with a catalyst picked up and dropped: the preview follows the pool within a
   second (round two P3).
6. Die: the new body keeps half of each school.
7. `/hemo temperpool restore`.

### Feel and balance questions

- Is the dry penalty felt or ignored? A new player casts dry from the first cast. (CL-10; `TemperRules` Kind, dry
  1.25 / 0.9 and 1.5 / 0.75)
- Ruled 2026-11-13 (LP-14): Temper burn will follow price, 0.5 to 2 a second for held forms and 2 to 8 for R casts.
  Not built yet: today every Shaping and lash burns 1 a second whatever its price. (`TemperRules`, 0.5 per 10 ticks of
  cadence)
- Do scar tiers 2 and 3 mean a school never runs dry? The refill is 0.1 x tier a second since 2026-11-14 (LP-13; it
  was 0.25 x tier). (`TemperRules` scar refill, floor 5 x tier)
- Ruled 2026-11-13 (CQ-9): a full body will still draw Temper from a creature, and the blood is lost. Not built yet.
  (`BloodAbsorptionChannelRules` full-body stop)
- Coal and charcoal are worth 1 Temper each since 2026-11-14 (LP-15; they were 3), so one coal covers two Pyretic
  Forge pulses. Keep or tune? (`data/hemomancy/temper_catalyst/flammeus.json`)
- Catalysts are picked by best fit since 2026-11-14 (CB-19): the smallest that covers the shortfall, the off hand
  winning a tie. (`TemperCatalysts`)
- Is the Crasis Gauge's needle readable as a rough trend at the wrist and in the HUD dial? (CG rows in
  `docs/OPEN_QUESTIONS.md`)

### Known limits

- No JEI or tooltip line for a catalyst's worth; the Liber's Temper page and the school pages list them.
- Dry strength reaches school damage and Shaping work only.

---

## 4. Shapings, first and second wave

### Stills

`shapingsReviewClient` (dir `build/shapings-client-review`, user `ShapingsReview`, 10 shots): the rot crawling and
felling, raw iron smelting on the ground, sand heating to glass, a log drawn from a brazier, the Tendon Line thrown and
hauled. `secondShapingsReviewClient` (dir `build/second-shapings-client-review`, user `Shapings2Review`, 19 shots):
mending a pickaxe, a golem and an anvil; kindling a campfire and candles; a furnace bank on one stream; a frozen path
and a thaw; swept ice and iron walls; Carrion Communion drawing flesh and a bone block.

### Fixture

No fixture. Learn: `lignum_mortis`, `pyretic_forge`, `tendon_line`, `blood_binding`, `sanguine_mending`,
`crimson_flame_conjuration`, `furnace_veins`, `glacial_grasp`, `glacial_rampart`, `ferric_rampart`,
`carrion_communion`, `vital_effusion`.

### Try, in order

1. Lignum Mortis on a tree: the rot crawls while blood flows (16 mL/s); let go and it falls.
2. Pyretic Forge on dropped raw iron, then on sand: it smelts in place; note the small forge sunk under the items and the
   heat tendril (round two P11).
3. Tendon Line: Projection on a high wall throws it, Absorption hauls you up. Stray past a third further than the throw
   and it snaps.
4. Sanguine Mending on a dropped damaged tool, an injured iron golem, a chipped anvil (eight pulses beat it back a stage).
5. Crimson Flame Conjuration near unlit candles and a campfire: two lights a pulse within 2 blocks. Aim at TNT.
6. Furnace Veins on a furnace with ore in it and two more beside: one stream burns the bank. Let go: the fires die.
7. Glacial Grasp on open water: a path of Frozen Cruor that melts back to water. On a creature it closes a hand of ice
   (rebuilt 2026-11-12; it no longer plants a strand on dry ground). Hold Absorption on the ice to thaw it.
8. Glacial Rampart and Ferric Rampart: sweep Projection along the ground; the 13th iron segment is refused unpaid.
9. Carrion Communion: hold Absorption toward rotten flesh, bones and a bone block: Mortem Temper and a little health,
   no blood.
10. One dry pass of any of them (`/hemo temperpool dry`), and one in Adventure mode to see the refusal before any price.

### Feel and balance questions

- Shapings undercut their own R channels 6 to 12 times. Ruled 2026-11-13 (LP-11): they may, and the channels are
  repriced. Not built yet. (prices in each `*Shaping` class, table in the round-two closing section)
- Furnace Veins' bank: ruled 2026-11-13 (CQ-15) to be priced per furnace fed. Not built yet: today one price feeds the
  whole bank. (`FurnaceVeinsShaping`, radius 2, at most 8, 15 ticks of burn a pulse)
- Carrion's yields: a bone block gives 9 Mortem Temper since 2026-11-14 (CQ-16; it was 24). (`CarrionRules`,
  `HEAL_PER_REMAIN` 1)
- Should Sanguine Mending heal by `canHarm` and include the mod's own constructs? (CQ-17;
  `#hemomancy:mendable_constructs`)
- Glacial Grasp's R cast leaves water like the Shaping since 2026-11-14 (CQ-19). (`TemporaryIceManager`)
- Is the quarter floor on a dry wall's standing time right? (P4 verifier; `ShapingRules.standingTicks`)
- Brazier yields above vanilla, and free smelting at the brazier with Pyretic Forge selected. Ruled 2026-11-13 (CB-18):
  the ice chain goes to 4:1 and the rest stays. Not built yet. (`data/hemomancy/recipe/brazier_transmutation/`)
- A held session asks protection again on every pulse since 2026-11-14 (CN-13). Hewing checks only the struck block,
  kept as built (CN-14). (`VerbShaping.admits`)
- Ruled 2026-11-13 (CQ-5): the bone-meal and flint brazier recipes get a Shaping, so a held Absorption cannot eat a
  rite's bone. Not built yet. (`data/hemomancy/recipe/brazier_transmutation/`)
- The rot's crawl speed and felling, the haul's overshoot and the cord read end-on. (round one, Track 2; `LignumMortisRules`, `TendonLineRules`)

### Known limits

- Vascular Dowsing's veins toward ore and "Lode Draw follows the veins" are not built (they need an owner-only cue).
- The converted memories keep their R casts through the first play pass (CL-21, ruled 2026-11-13). You decide after it.

---

## 5. Lashes, held memories and the skill line

Rewritten 2026-11-15 (UN-59) for the lash and the held memories as they stand after 2026-11-12, and the skill line
after CQ-20 B and CQ-22 A. Since 2026-11-25 every lash and held memory below is entered from the Staff's weapon grip
(sitting 15): the tap is a click, "hold Projection" is hold use with the family set as the heavy at the Staff Cradle (picked on the wheel until 2026-11-27), and the javelin
is recalled by a click on it. Step 8 is now the open grip's.

### Stills

`lashTuningClient` (dir `build/lash-tuning-client`, user `LashTuning`) is where the three lashes are felt and their
numbers read. `strandReviewClient` (dir `build/strand-client-review`, user `StrandReview`) still captures its round-two
shot list, which predates the rebuild; use it for the arm poses only.

### Fixture

No fixture. Learn the three lashes `blood_lash`, `searing_lash`, `gloam_laceration`; the eight held memories
`hematic_flare`, `blood_eclipse`, `glacial_grasp`, `cruor_javelin`, `blood_needle_lance`, `synaptic_jolt`,
`crimson_flame_conjuration`, `ferric_spikes`; and `blood_binding`. Spawn husks or zombies in a fenced pen. Unlock the
six strand skills in the Living Staff branch (Long Strand at D2; Taut Line and Free Hand at D3; Whipcrack and Deep
Brand at D5; Second Strand at D6).

### Try, in order

1. The tap. Select Blood Lash and click with nothing held: one quick strike straight ahead.
2. The charged whip. Hold Projection: the lash gathers in the hand, stronger the longer you wait. Flick your aim: it is
   thrown along the stroke, cracks on the first thing it meets and lays the school's state for a long while. Then it
   follows your hand while your view turns only a little. A still lash runs back into the hand; a stroke tires after a
   quarter turn. Click while it is out to snap it down your aim.
3. The three lashes, each for what sets it apart. Blood Lash, the tether: a light, forgiving rope; a charged crack
   holds what it strikes in place, and a landed sweep gives a little blood back. Searing Lash, the heavy whip: a long
   rope that lags and overshoots; a charge widens the crack and sets it alight, and each crack in a row hits harder
   until the whip rests. Gloam Laceration, the razor: three tails land three quick cuts, harder from behind, in the dark
   or on the Obscured; a charged throw cuts through its whole arc, the third tap in a row is a small crack, and other
   players barely see it.
4. The eight held memories, one each, with the attack button where it has a use. Hematic Flare: a searchlight beam that
   Illuminates and outlines; rest it on one body and click to flash. Blood Eclipse: a dome of dark that grows round you
   and moves with you; click to end it in a flash. Glacial Grasp: a hand of ice forms round a creature over a second
   and holds it; click to squeeze. Cruor Javelin: drawn through three stages and thrown on release; it sticks in a
   block, and Absorption takes half its blood back. Blood Needle Lance: needles gather round you, up to six; let go to
   loose them, or click to loose one. Synaptic Jolt: it keeps a run of water, iron, copper or your own Ferric
   constructs live, or jolts a creature each pulse. Crimson Flame Conjuration: it kindles unlit lights near the aim
   first, then paints a line of flame where you look; click to flare the line. Ferric Spikes: a run of blades goes
   through the ground toward your aim; click and it stands up as blades that block the way.
5. Blood Binding on a zombie: it is held and carries your Animus brand, and your Absorption reaches it from twice as far.
6. Unlock the skills one by one. Long Strand: a lash is longer and every held memory reaches further (a tenth a level).
   Taut Line: a lash's tip follows the hand sooner. Free Hand: you walk faster with a lash or a held memory out (a tenth
   a level, never past walking; Synaptic Jolt sets no pace of its own). Whipcrack: a lash's crack and a held memory's
   click hit 15% harder and lay their state 20% longer a level. Deep Brand: a Blood Binding's brand lasts 45, then 60
   seconds. Second Strand with an empty off hand: a second lash trails the first at half damage.
7. One dry pass: `/hemo temperpool dry` and swing a lash.
8. Projection into a machine with a lash or a held memory selected: the machine fills at the plain pace, and nothing
   held opens.

### Feel and balance questions

- Is the lash fun: the tap, the charge, the flick, the capped view, the snap? Tune it in `lashTuningClient`.
  (`LashProfile`, `LashStyle`, `LashTuning`)
- Do the three lashes feel like three weapons, not one recoloured? (`Sculptings` lash rows)
- The held memories' own paces: Hematic Flare 0.85, Blood Eclipse and Crimson Flame 0.8, Blood Needle Lance 0.75, Cruor
  Javelin and Ferric Spikes 0.7, Glacial Grasp 0.6, Synaptic Jolt none (RV-58: they stand; tune them here).
- Should strands out-value their own R casts per mL? (LP-10; prices in `Sculptings`, R costs in `ManipulationInit`)
- Base regeneration (1 mL/s) against held prices of 15 to 60 mL/s. (CB-1; `bloodRegenRate`; `BloodRegenRules`)
- Six skills: does each earn its point now that three of them reach the held memories? (CQ-20 B; `HeldSkills`,
  `StrandSkills`, `LivingStaffSkillBranch` ids 74 to 79)
- The twin: does the trailing lash land at all? Its half-damage sweeps mostly fall inside the lead lash's hurt cooldown.
  (CQ-22 A; `StrandSkills.TWIN_SWEEP` 0.5, `TWIN_COST` 1.5)
- Blood Binding branding every creature it holds. (CQ-24; `StrandService.brand`)
- Six memories are R-only now: Blood Needle Fan, Prismatic Reproof, Hemorrhage, Conductive Mark, Insatiable Hunger and
  Grave Debt (CQ-23 A). Does any of them feel missing a held form?
- A red lash on red floors; the HUD arc. (`StrandRenderer`, `VerbChannelOverlay`)

### Known limits

- A lash is the only strand a memory holds. The jet, spray, plant and brand kits and the stain run were retired on
  2026-12-06 for ground blood ([GROUND_BLOOD.md](GROUND_BLOOD.md)).
- In first person an empty off hand draws no arm, so a twin from an empty off hand leaves the lower screen edge.
- Infusion inputs and Blood Structure frames are still claimed by a lash (CL-4).
- A watcher's client reads the caster's unsynced skills for reach and claims (CQ-56); see sitting 13.
- Server cost of many players lashing at once is unmeasured.

---

## 6. The ground network

### Stills

`groundNetworkReviewClient` (dir `build/ground-network-client-review`, user `GroundReview`, 22 shots): blood pools at three
ages (stains until 2026-12-06), a dormant and a lit route, run functions, Lux traces, a living vein, a pouring basin, the feeder, Blood Eclipse
snuffing, a hot run burning furnaces, the field of dark from outside and inside, two Earthen Veins joined by a living
vein with "125 mB", and a gouge holding water. `jeiReviewClient -PjeiReviewOnly=gouge_catalyst -PjeiReviewPages=6`
(dir `build/jei-client-review`, user `JeiReview`) shows the Gouge Catalysts pages. `groundBloodReviewClient` (dir
`build/ground-blood-review-client`, user `GroundBlood`, 17 stills) shows pools on floor, wall and ceiling, across an
edge and a missing block, the three ages, the formerly bloodless kinds' blood and a kill, and since stage 2 woken
Flammeus blood (flame on a floor, a wall and a ceiling, a spurt, a burst with orbs, a clinging body) and the recoil
([GROUND_BLOOD.md](GROUND_BLOOD.md)).

### Fixture

`/hemo gouge light` cuts a five-cell gouge run two blocks ahead and pulses it with light; `/hemo gouge clear`.

### Try, in order

1. Plain Projection at the floor, then a wall, with nothing selected: it pours 4 mL every 4 ticks into a growing pool.
   Watch it go tacky and dry; pour water onto it. Hold Absorption on it: it draws the pool back up.
2. Learn `vascular_dowsing`; sweep Projection along a floor and up a wall: a gouge. Project into it (15 mL): it lights.
3. Pulse it with a catalyst in the off hand: glowstone (light), coal (hot: a furnace beside it burns while it holds),
   a compass (point), packed ice (cold), an iron ingot (pull), bone meal (feed), an ink sac (dark). Check JEI's Gouge
   Catalysts category.
4. Put a Catalyst Feeder with coal beside a hot run and walk away: it relights for whoever lit it. Note that the run
   then runs on coal alone.
5. Learn `blood_eclipse`; hold Absorption at candles: they go out and hang a field of dark. Stand in it near a zombie
   five blocks away; then step out.
6. Place two Earthen Veins (stented), join them with a gouge, grow a living vein along it from a Vein Node (Degree 3):
   travel between them for 125 mL.
7. Wall a water source so its only way out is a gouge: the water stops at the gouge.
8. Two Venous Basins pouring into one gutter line: the gutters show the fuller one's stream.
9. In Adventure mode light a hot run beside a campfire: nothing is lit.

### Feel and balance questions

- Pools: clutter or answer? (`BloodPoolRules`, `SpillRules`; GB-1 to GB-4 in `OPEN_QUESTIONS.md`)
- Waking: lean toward Flammeus and fight on your own blood. Too rare, too common, too strong? Does the drawn flame read
  as the pool burning? (`SympathyRules`, `FlammeusWakingRules`; GB-6 to GB-8; stills `flame-*`, `spurt`, `burst`,
  `cling`, `recoil` in `groundBloodReviewClient`)
- The pulse's price and shimmer; trace density and life. (`GroundRunRules.PULSE_ML` 15; `LuxTraceShaping`)
- A catalyst feeder keeps a run working with no blood after the first pulse. Ruled 2026-11-13 (CQ-7): it will spend
  blood each time it feeds. Not built yet. (`CatalystFeederBlock`)
- Furnaces per hot run: no cap today. With a coal feeder that is a free furnace bank while you are merely in the level.
  Ruled 2026-11-13 (CQ-43): at most 4 furnaces a run. Not built yet. (`GroundRunRules.HOT_FURNACE_BURN` 15,
  `GroundNetwork.heat`)
- The hung field of dark hides only its caster since 2026-11-14 (CQ-41), from anything more than 4 blocks off. Is that
  still too much stealth for a cheap Shaping? (`DarkFieldRules`, `SchoolAwareness.canPerceive`)
- The field's size and time: 20 ticks per light level, radius 3 to 8, at most 2,400 ticks. (`DarkFieldRules`)
- The carried crossing at a flat 125 mL against 500 and up. (CQ-42; `EarthenVeinTravelRules.LIVING_VEIN_COST`)
- Gouges stopping flowing water like glow lichen. Ruled 2026-11-13 (CQ-44): water will break gouges and not living
  veins. Not built yet. (`BloodGougeBlock` waterlogging)
- Feed runs grow every crop beside them a stage every 30 s since 2026-11-14 (CB-24; it was 6 s), the cloche's own
  pace. Is the cloche still worth building beside one? (`GroundRunRules` feed beat)
- Vein flow (20 mL/s, owner within 32 blocks) against the five-minute window. Ruled 2026-11-13 (CL-14): veins will
  move blood only toward an end that is drawing. Not built yet. (`GroundRunRules`)

### Known limits

- The JEI mirror and the gouge catalyst sync are unproven on a dedicated server (an integrated client skips the
  channel).
- The field's fog was never seen inside a Saint fight or a rite; from outside the field is only a floor wash.
- Two players whose fields share an exact centre share one client cue.

---

## 7. Farming and water

### Stills

`farmingReviewClient` (dir `build/farming-client-review`, user `FarmReview`, 16 shots): a drip ceiling over a field,
planting basins dry and fed, the cloche, Vital Effusion, chum blooming; round two adds the eight strain beds on their
woods, a close view of the flesh and Brined strains, glowroot and emberpod (one under a cloche), floor spikes under
drips, and a Brined Votary rising in a chum pool.

### Fixture

No fixture for crops. For the tank a drip falls from, `/hemo tank clot` gives a clotted tank (no drip); place a fresh
tank or Venous Basin instead.

### Try, in order

1. Gourd seeds on plain soil: no growth, and bone meal refuses. Pour a wet pool beside the stem with plain Projection: it grows slowly.
2. A `planting_basin` filled by Projection with wheat in it, and one dry beside it: compare.
3. Scab spikes under a filled basin over farmland: drops feed the soil; over bare stone, floor spikes rise.
4. A `mycelial_lantern` (the cloche) with seeds in its culture slot.
5. Vital Effusion's Shaping on a sapling.
6. Plant each spore on its wood: Vivacious, Fervent and Ruinous on `ravenous_heartwood`; Neurotic, Frigid and Ferric on
   `salt_stained_timber` (craft it from a Salt-Stained Voyager Log and eight logs); Incandescent and Umbral on podzol or
   mycelium. Feed them with a basin beside the wood. Cut one ripe.
7. Craft glowroot (carrot and glowstone dust) and emberpod (nether wart and blaze powder) and grow them in a basin.
8. Harvest a lot of basin-fed wheat: about one in twelve gives a Tainted Harvest. Eat one as a Harbinger.
9. Chum: Projection into water with nothing selected; fish in it. At night, a strong pool in a swamp, in the reef or
   elsewhere draws a hunter.

### Feel and balance questions

- Is a drip ceiling worth building, and do gourds needing blood make the early game a grind? (`BloodFedGrowthRules`
  drip 4 mL, 6,000 ticks)
- Planting basin pace and look; the cloche's speed and price (25 mL a stage, 600 ticks). (`BloodFedGrowthRules`)
- Vital Effusion's price, 15 mL/s. (`VitalEffusionShaping`)
- The substrate split, and Ferric on timber or flesh? (CQ-35; `FungalStrains`)
- Salt-Stained Timber as the reading of the doc's "Salt-Stained Log", and its recipes too cheap? (CQ-36;
  `recipe/salt_stained_timber*.json`)
- Spores are now renewable from one crafted spore. Acceptable? (CQ-39; `FungalStrainRules.BONUS_SPORE_CHANCE` 0.5)
- Tainted harvest at 8%, 12 mL a nutrition point, gouge feed 1,200 ticks. (CQ-37; `BloodFedGrowthRules.TAINT_CHANCE`,
  `loot_modifiers/tainted_harvest.json`, `blood_food/tainted_harvest.json`)
- Catalyst crops for the other six schools, or let the strains stand for them? (CQ-38; `CatalystCropBlock`, `data/hemomancy/temper_catalyst/`)
- Floor spikes: should they do anything? (CQ-40; `BloodFedGrowthRules.FLOOR_GROW_CHANCE` 0.1, `MAX_FLOOR_SPIKE` 3)
- The Brined Votary as the reef's chum hunter. (CQ-34; `WorldAnswerRules.hunterWaters`)
- The chum tint, and how often hunters come. (`ChumRules`; `WorldAnswerRules.HUNTER_POOL_STRENGTH` 0.75)

### Known limits

- The swamp and home-waters biome reading for hunters is proven only by unit rules; a Bog Revenant spawns in the water
  when no bank is within 3 blocks.
- The cloche's crop growing has no JEI page.
- A torchflower crop at age 1 could taint (it reads as ripe).

---

## 8. The menagerie

### Stills

`menagerieReviewClient` (dir `build/menagerie-client-review`, user `MenagerieReview`): vats of a blaze, a cow and a
husk beside a jar, a leashed pig, Absorption on the blaze's vat, a vial's tooltip unread and read.
`vesselReviewClient` (dir `build/vessel-client-review`, user `VesselReview`, 18 shots): a blaze vat's screen unread,
read and studied; a husk; a preserved jar; a cow pair gestating; a refused button; the brood's thread and a birth; the
Living Bestiary's Met Creatures; a Living Syringe drawing a vat.

### Fixture

`/hemo vat fill` stands a Specimen Vat you own, holding a cow at 60 Vigor over 400 mL; `/hemo vat clear`.

### Try, in order

1. `/hemo vat fill`; use it with an empty hand: the screen. Hold Absorption on it: Temper and a little blood.
2. Lead a cow home: throw the Tendon Line into it (Degree 3); hold Absorption on it to reel it in. Put it in a second vat
   beside the first.
3. Feed both buffers by Projection. Press "Let them breed" on one screen; watch the thread arc between the lids; wait
   the two fed minutes for a calf in an empty vat beside them.
4. Sample a kept creature with a vial (5 Vigor), then with a `living_syringe` (3 Vigor). Try a vial on a vatted blaze:
   refused at no cost.
5. Examine samples under the Hematic Microscope until a kind is studied (three individuals or three Vigor levels): the
   screen shows the yield and quirks; the Bestiary lists it under Met Creatures.
6. Leave a vat unfed for a long while: Vigor falls; at zero it is a husk.
7. Dose a passive animal with plain Projection: it goes into season, tainted.

### Feel and balance questions

- The vat economy: about 0.3 Temper per mL fed; how fast unfed vessels die; the rattle. (`VatVigorRules`)
- The leash's hold time and upkeep (a quarter of max health in mL a second). (`MenagerieRules`)
- The brood's price and pace: 30 mL per parent health point (cow 300, blaze 600) over 120 fed seconds; parents at 75
  Vigor; rest 6,000 ticks. (CQ-27; `BroodRules`)
- CQ-27 to CQ-33 are ruled, kept as built (2026-11-13). What is left on those rows is the feel.
- A Sanguine Vigil and an in-range suture can finish a brood with the keeper merely near. (CQ-28, kept;
  `SpecimenBrood.second`)
- Hostile kinds breed (a blaze pair works), on purpose. (CQ-29, kept; `#hemomancy:menagerie_no_brood`)
- When is a kind "met"? (CQ-30; `BloodResearch.recordMet`)
- Quirks as notes, not mechanics. (CQ-31; `KeptQuirks`)
- Syringe 3 Vigor and vial 5. (CQ-32; `VatVigorRules.SYRINGE_SAMPLE_COST`, `SAMPLE_COST`)
- Hollow phials show the humor count before it is read. (CQ-33; `TemperPhials`)
- Ruled 2026-11-13 (CQ-4): only the owner and bloodline may empty, pick up or fill a vessel. Not built yet.
  (`SpecimenVessels`)
- The dose and how fast taint turns a farm feral. (`AnimalTaint`)

### Known limits

- No syringe draw animation on a vessel (the payload names an entity).
- The Living Bestiary's creature preview shows at GUI scale 3 since 2026-11-14 (FX-20); the text column beside it is
  narrow there (108 px).
- A husk or preserved specimen still shows a disabled brood button with its refusal.

---

## 9. The Living Staff and mining

### Stills

`staffMiningReviewClient` (dir `build/staff-mining-client-review`, user `StaffMining`, 15 shots): staffs in frames
from no rings to five, the held Staff young and old, the Axe form from the side, the morph into it,
Lode Draw held and released, and Hematic Hewing's tunnel and sneaking face round a chest.

### Fixture

No fixture. Give a `living_staff`, learn `lode_draw`, `hematic_hewing` (Degree 1 since 2026-11-28) and `conjure_axe`,
set Ferric at the Staff Cradle, find ore.

### Try, in order

1. Press `G` for the Axe (20 mL and 1 Ferric Temper); fell a log and a crafting table, blood by hardness. Run your
   blood low: it digs like a bare hand. Stone is Hematic Hewing's (the pickaxe was retired 2026-11-28).
2. Lode Draw held on an ore face: the lode crawls; release breaks what it reached.
3. Hematic Hewing: a tunnel each second; sneak for a three-by-three face; aim steeply for a stair.
4. Spend blood through the Staff, or draw from creatures with it, to watch a ring close. Filling and draining a tank
   grows no ring since 2026-11-14 (CQ-8).
5. Plant the Staff in a running rite: its bands show (round two P11).

### Feel and balance questions

- Ring bands as rings or stripes; the planted Staff's bands. (`LivingStaffRingModel`, `PLANTED_BAND_LIFT` 3 px)
- The Axe's feel and price; Hewing at the first Degree in place of the pickaxe. (`LivingStaffGrowthRules.digTier`,
  `LivingDigRules`)
- Lode Draw's pace; Hewing's stance controls; Hewing at 4 mL a block whatever the hardness. Ruled 2026-11-13 (CB-20):
  2 mL per hardness point. Not built yet. (`StaffMiningRules`)
- Staff rings count only blood spent or drawn from creatures since 2026-11-14 (CQ-8). The Talaromyces vein is ruled
  to pay 6 to 12 mL per extra ore. Not built yet. (`ScarsEntityEventHandler`, `LivingStaffGrowth.record`)
- A weapon form flick costs 20 mL and 1 Temper since 2026-11-28 (the 250 mL swap is gone); the 10-tick lockout.
  (`FormFlickRules`)

### Known limits

- Vascular Dowsing does not pair with Lode Draw yet.
- The Living Crossbow keeps durability; `lastVeinMineStart` still guards veins.

---

## 10. Living Land and Venous Cling

### Stills

`livingLandReviewClient` (dir `build/living-land-client-review`, user `LivingLand`, 31 shots): strikes from floor, wall
and ceiling, raises, the settle, the cling on a wall and under a ceiling, and the cleats.

### Fixture

No fixture. Learn `living_land` and `venous_cling`; give `hematic_cleats` and hematic iron boots, and fit them at an
Armature (a bowl, the boots worn, 250 mL in the tank).

### Try, in order

1. Living Land held on a floor near zombies: columns strike; with nothing near, the floor rises into a step. Let go:
   everything settles. Try it on a wall and under a ceiling.
2. Venous Cling: hold Projection on a wall you touch; crawl up and down; under a ceiling, shuffle. Jump to let go.
3. Cross a wall with the cleats fitted, then turn them off on the radial and cross it again.
4. Tendon Line from the ceiling while clinging.
5. Living Land in a rite space or on ground you may not alter: it says why before any blood.

### Feel and balance questions

- The strike's charge, speed and damage at 30 mL/s; the socket pool and vein net on a busy floor; the raise as a step or
  bridge. (`LivingLandTerrainRules`)
- The cling's crawl and price (4 mL/s on a wall, 6 under a ceiling); the root patches' boldness. (`ClingRules`)
- The cleats' discount, x0.5 (ruled 2026-11-13; was x0.25). (CB-21; `ClingRules`)
- The cleats' worn look. Since 2026-11-15 (CN-10) they are an Armature fitting on the boots you wear, with spurs
  drawn over the boots' own model, and a slice on the radial's inner ring turns them off. (`HematicCleatsModel`,
  `HematicCleatsLayer`)
- Ruled 2026-11-13 (CN-4): Living Land stays a power of its own, not a plant strand. (`LivingLandShaping`)

### Known limits

- The cling's crawl speed is set by the client; the cling HUD shows the root price; there is no restart GameTest.

---

## 11. The day and the world's answer

### Stills

`dailyLoopReviewClient` (dir `build/daily-loop-client-review`, user `DailyLoopReview`, 11 shots): the barometer and
clock quiet, seething and under a Blood Moon; stained sod; a vampire bat drinking wet pools; a steak's meal line; Well
Rested.

### Fixture

`/hemo bloodmoon summon` and `/hemo bloodmoon cancel`; `/hemo will ambush ...` for a Will. No fixture for regional
pressure: spill blood (pools, kills) in one place.

### Try, in order

1. Eat a steak: +48 mL. Starve: no regeneration. Sleep a full night: Well Rested.
2. Make a mess in one region (many pools and kills) and read a `humoral_barometer` and an `ossuary_clock` there.
3. Hang `suspended_vivianite` and watch the count fall faster.
4. Wait for night near 12 mL or more of wet pooled blood underground: a vampire bat comes to drink.
5. `/hemo bloodmoon summon` to see the moon; cancel it.

### Feel and balance questions

- Meal values (steak 48, tainted meat 60). Ruled 2026-11-13 (CB-3): tainted meat 10 mL per nutrition and raw fish 4.
  Not built yet. (`data/hemomancy/blood_food/`)
- No regeneration while starving; the Well Rested window. (CL-18; `BloodRegenRules`)
- The regeneration skills were cut on 2026-11-14 (CB-2): Sanguine Surge 1 to 3 mL/s, the Mnemonic Candle 5 mL/s, the
  Rib gourd halved. Do food and sleep matter beside them now? (`SkillPointHelper`)
- How fast a region gets heavy; Blood Moons about one night in fourteen in a quiet world; a mob farm holding a region at
  seething. Ruled 2026-11-13 (CB-26): kills will supply only a capped share of a region's pressure. Not built yet.
  (`WorldAnswerRules`)
- The Blood Moon's 25% discount for every caster everywhere, and its drain. Ruled 2026-11-13 (CB-11): the discount
  goes only to Harbingers in the moon's region. Not built yet. (`ManipulationCostLedger` blood moon 0.75,
  `BloodMoonEvents`)
- Brought On credited to every awake player on counted ground. (CQ-48; `WorldAnswerRules.broughtOn`)
- How often bats and drowned arrive; the bat's feeding pose; the lunette read across a room. (`WorldAnswerRules`
  scavengers)

### Known limits

- Wills read region pressure, not the player's own recent spend; no Tenebris or Lux answer; no spreading sod; no
  bestiary world pages; the Parish (CL-19) is not built.

---

## 12. Teaching: firsts, the Liber, lessons

### Stills

`coreLoopTeachingReviewClient` (dir `build/core-loop-teaching-review`, user `CoreLoopTeach`): a first's toast, every
core-loop Liber page at its first and last leaf, the advancement tab. `liberPagesReviewClient` (dir
`build/liber-pages-review`, user `LiberPages`, 92 shots): the forty older pages of both books and all 27 firsts.
`lessonReviewClient` (dir `build/lesson-review`, user `LessonReview`; a fresh dir first needs one
`{"op":"click","x":213,"y":224}` op on the accessibility screen): every lesson card and node for the six speakers.

### Fixture

No fixture. Start a fresh world for this one, so pages and firsts are unread: `/hemo blood activate`, then
`/hemo degree set 1` and raise it a Degree at a time.

### Try, in order

1. Open the Liber Sanguinium at each Degree: which pages appear.
2. Do one act per first (a first Shaping, scraped clot, a meal, a dissolved catalyst, a leash, a lit run, a crack, a
   cling, a ring, a drip, a basin harvest, a chum catch, In Glass, a study, a strike, a full night, Carrion, a twin, a
   binding brand, a field of dark, a carried crossing, a stoked furnace). Watch the toasts and the
   advancement tab. Along the Red is earned the first time blood you spilled wakes for you (lean toward Flammeus, the
   one ladder built; `/hemo temper flammeus <value>` sets the alignment).
3. Learn a memory with `/hemo manipulations add`: its school's pages open in both chapters.
4. Visit a Hermit's temple and a Harbinger Outpost: talk to the Hermit, Vicar, Alchemist, Mnemonist and Artificer; ask a
   lesson's question; its Liber pages open. From the fourth Degree visit the Vein-Mason at Mason's Respite.

### Feel and balance questions

- The pace of the Liber's reveal, and the older pages' Degree floors. (CQ-46, kept 2026-11-13;
  `LiberKnowledgeHelper.unlockOlderForDegree`)
- 27 firsts in one tab: too many, wrong parents? Brought On and Carried by the Vein wear the goal frame since
  2026-11-14 (CN-6). Along the Red keeps the task frame and is earned at the first wake (CQ-45 closed 2026-12-06). (`data/hemomancy/advancement/hemomancy/<id>.json`)
- The school pages without prices. (CQ-47, kept 2026-11-13;
  `data/hemomancy/books/libersanguinium/manipulations/pages/`)
- Carried by the Vein granted on payment, not arrival. (CQ-49; `EarthenVeinTravelManager.project`)
- Who teaches what, and lessons as lore cards lighting each speaker's NOTICE sigil until read. (CQ-50, CQ-51;
  `CoreLoopLessons`)
- The Hermit stopping at the fourth Degree; the Vein-Mason starting there. (CQ-52, CQ-53; Degree ranges in `CoreLoopLessons`)
- A lesson opens pages and nothing else. (CQ-54; `CoreLoopLessonRoutes.teach`)
- Successors telling lessons in the original voice. (CQ-55; `en_us.json` `hemomancy.<npcKey>.craft.*`)
- The Artificer's `hot_runs` and the Vein-Mason's `ground_marks.cut` both teach cutting a gouge in near-twin sentences:
  drop one? Two lesson sentences repeat existing text word for word. (P10 verifier; `en_us.json`
  `hemomancy.artificer.craft.*`, `hemomancy.anchorite.craft.*`)
- "Crossing" for the Spine's trip. (round one, Track 11; `en_us.json` `screen.hemomancy.harbinger_assignment_ledger.first_projection.title`)

### Known limits

- Six core-loop pages have no Degree floor (Lignum Mortis, Pyretic Forge, Tendon Line, Brazier Transmutation, Mining by
  Projection, Ice and Iron Walls); learning their memory opens them.
- Advancements earned before P9 do not open their new pages on old dev worlds (no migration).
- Liber Immaculatus pages are registered but their text was not edited; Unstained speakers teach no lessons.
- Every lesson card shows the hub's shared Conversation summary.

---

## 13. Two clients

### Stills

The onlooker review: `pwsh -NoProfile -File tools/review/review-onlooker.ps1` runs one Gradle call, then starts the
host (`onlookerReviewClient`, dir `build/onlooker-host`, user `OnlookHost`, port 25581) and the observer
(`onlookerObserverClient`, dir `build/onlooker-observer`, user `OnlookWatch`) as plain java. Since closing pass C7
(2026-11-26) the host is the caster in the moveset tuning client's own review: it takes 37 of that client's third-person
shots (the Staff in the weapon grip, every press made as a hand would), and for each the spectator observer stands where
the host's side camera stands and takes a still each time the host takes one. Both log each still's game time and the
cues they hold for the caster, so a pair is compared still against still (`build/onlooker-host/screenshots` is the
caster's own client, `build/onlooker-observer/screenshots` the watcher's; the last run's are in
`build/moveset-stage3-stills/onlooker/`, with side-by-side sheets in `pairs/`). The shots: the plain guard raised and
struck; the rush, a cling and a tendon haul; a family heavy of each Temper; each Temper's school guard and movement; seven
weapon forms' guards; the open grip, plainly and with Lignum Mortis answering unasked. Each run logs
`ONLOOKER_REVIEW captured 78`. `-Only <prefix>[,<prefix>]` keeps the shots whose names start with one of them (the names
are in `OnlookerClientReview.SHOTS`). The old Projection-hand scenes are in `removed_assets/2026-11-26-onlooker-pre-moveset/`.

### Fixture

No fixture. For play, `./gradlew.bat runClient` and a second client on the LAN world (or `runServer` and two clients),
one Gradle process at a time.

### Try, in order

1. One player channels each verb with and without the Staff and a Shaping selected; the other watches where the stream
   lands.
2. Strands with Long Strand and Taut Line on the caster: does the onlooker see the same length and motion?
3. Cling, Tendon Line, a brood thread, a field of dark from outside and inside.

### Feel and balance questions

- Does another player's lash look like a lash (the frames caught it straight)? (`StrandClientState.follow`)
- A remote Shaping's reach scale and claims read the caster's unsynced skills on the onlooker's client, so a strand may
  land a little off. Worth a sync? (CQ-56; `VerbPresence`, `VerbShaping.reachScale`)
- Is the presence resend (every 10 ticks on change) enough on a laggy server? (`VerbPresence.REFRESH_TICKS`)

### Known limits

- No played multiplayer session, latency test or dedicated-server run yet.
- A fast-hauled player leaves a short streak of the hand's ambient cells; the field of dark is only a floor wash from
  outside.
- A watcher sees fast predicted motion (the Updraft, the Recoil, the signal run, the shade step, the rush) 3 to 5 ticks
  behind the caster: vanilla sends a player's position every 2 ticks and lerps it over 3 (BM-123). Every cue, pose and
  held slot matched within a tick in the C7 run.

---

## 14. The round-two visual fixes

### Stills

`visualFixesReviewClient` (dir `build/visual-fixes-client-review`, user `VisualFixes`, 20 shots): blood pools in
three ages on floor and wall (stains until 2026-12-06); the cleats beside plain boots and worn; the planted Staff with five rings and none; the
stalled Scriptorium's pip and hover line; the refused and claimed reticle; Pyretic Forge on raw iron and ingots; the
Tendon Line cord from the side and in first person, slack and hauled.

### Fixture

`/hemo tank clot` for a stalled machine to hover. Otherwise as sittings 2, 4, 9 and 10.

### Try, in order

1. Leave pools to dry on floor and wall.
2. Wear the cleats; look at yourself in third person.
3. Plant the Staff in a rite.
4. Walk away from a sutured machine and hover its bar.
5. Hold a Shaping somewhere it is refused.
6. Pyretic Forge on items and on a block; Tendon Line thrown and hauled.

### Feel and balance questions

- The refusal mark: pale bone, a little clear, for the cadence plus 4 ticks. (CQ-57; `ShapingDispatcher.REFUSAL_MARK_GRACE_TICKS`)
- Pyretic Forge without the outpouring, a forge at 0.45 sunk under the items. (CQ-58; `PyreticForgeShaping`)
- The FORGE cue now shrinks below radius 1 for every sender: a Will's attached forge (0.7) and the brazier bowl's (0.8)
  were never seen in a review client. Do they still read? (P11 verifier; `ThermalGeometry`, `EntityCasts`)
- The pools' look and their ages. (GB-3; `BloodPoolRenderer`, `shaders/core/world/ground_blood.fsh`)
- The worn cleats' look. (CQ-60; `HematicCleatsModel`, `living_land_sprites.py`)
- The planted Staff's bands and the stall reason. (CQ-61; `LivingStaffRingModel.withRings`, `ReservoirReadout.Link`)
- The Tendon cord's width and sag. (`TendonLineRenderer`)

### Known limits

- Pyretic Forge has no casting arm in third person, and from behind the player hides the heap.

---

## 15. The blood moveset

Written 2026-11-25 for stage 1 (spec `docs/superpowers/specs/2026-11-25-blood-moveset-design.md`). The row is PR-31 in
`docs/OPEN_QUESTIONS.md`; the builders' calls to judge here are BM-12 to BM-39 (BM-38 is ruled). BM-40 was ruled
on 2026-11-25: the tendon ignores the floor underfoot (sitting 16 checks it).

### Stills

`movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`). Opened with
`{"op":"create","name":"MovesetTuning","seed":"1"}` (a world named after the player) it is a review run: 26 shots, 50
stills of every slot in both grips (`moveset-<n>-<name>-<k>.png`), then `MOVESET_REVIEW captured N` and the client
stops; `-PmovesetOnly=a,b` keeps only some shots. The run of 2026-11-25 is in `build/moveset-tuning-client/screenshots/`.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any other single-player world: it stages a
floored arena once per world (survival, noon, no spawning, keepInventory), a cling wall, a side wall and a ledge on a
pillar to zip to, four still husks, three wanderers and two helmeted skeletons, and a bonded player with the Staff in
the weapon grip, the five base memories, Glacial Grasp, Blood Shot and Sanguine Magnetism with their forms, Hemorrhage
and Blood Rush equipped on the radial, Hemorrhage selected for R, and the Vascularium Charm. Each second it refills blood, health, food and Temper
and stands the targets back up; a readout line shows the grip, the held slot, the guard, speed, rise and cling. Every
number of the moveset is in `moveset-tuning.json` in the game directory, read again within a second of saving.

### Try, in order

1. Nothing selected (the wheel's centre): click a husk (the whip tap), hold use and flick (the charged whip). Read the
   HUD panel beside the blood HUD: "Plain blood", "Weapon grip", each slot's memory.
2. Make Glacial Grasp the heavy at the Staff Cradle: hold use on a husk (the hand of ice); the light strike is still the whip.
3. Make Blood Shot the heavy at the Cradle: a quick release fires the shot, hold past the full charge and release for the Mortar, click during
   the hold for the Halo. Watch for a tell that the Mortar is ready.
4. Make Sanguine Magnetism the heavy at the Cradle: hold use for Ferric Spikes' run, sneak and hold use on the floor for Ferric Rampart's wall.
   Then sneak and hold aimed at a husk: the plain block stands in (BM-2, built 2026-11-26).
5. Nothing selected: sneak and hold use facing a skeleton. Arrows from ahead land at half, each point 4 mL; walk at half
   pace. Turn your back. Raise the guard just before a husk hits for Riposte's parry; mash the guard and see no parry.
6. Press Left Control: a short rush the way you move. Hold it into the cling wall: rush, then cling; jump to push off,
   press Left Control to leap. Hold it aimed at the ledge's face: rush, then the line hauls you; arrive still holding and
   cling; let go mid-haul and drop.
7. Press R (Hemorrhage); select Blood Rush on the radial and press R (its full cast). Plant the Staff, or put it away,
   and press R again: the selection still casts.
8. Pick a verb on the wheel's inner ring: the open grip. Hold use on the floor (the plain verb pours), hold attack on a
   husk (Absorption draws). A left click mines nothing. Tap use for the Primal Morphling if one is equipped. Pick the
   Living Staff on the inner ring: the weapon grip again.
9. At the Mnemonic Reliquary: fill the radial to its count and try one more (refused); take the selected one off and see
   the selection clear.
10. Set `rushOnPress` to false in `moveset-tuning.json` and feel rush on a short tap only, then the latch on a hold.

### Feel and balance questions

- Does the weapon grip feel like full control: a strike, a guard and a dash with no thought between them? (spec "Why")
- The guard: half a hit, 4 mL a point, 2 mL a second, 100 degrees, half pace. Too cheap, too dear, too slow?
  (`guardBlockShare`, `guardMlPerPoint`, `guardUpkeepMlPerSecond`, `guardArcDegrees`, `guardPace`)
- The parry from the guard: is a cooldown that starts at the raise right, so mashing never parries? (BM-12)
- The rush: 25 mL, 20 ticks, impulse 0.9. Rush on press or on a tap? Is the 5-tick latch delay right?
  (`rushMl`, `rushCooldownTicks`, `rushImpulse`, `latchDelayTicks`, `rushOnPress`)
- The haul into a cling within 2.5 blocks of the anchor, the leap off a cling. (BM-19, BM-21; `MoveRules`)
- One selection on the radial, cast with R: is stepping to it with the cycle key quick enough in a fight? (BM-140)
- Is the HUD panel readable at a glance in a fight, and does it crowd the blood HUD? (BM-34)
- The open grip's pose and the weapon grip's: can you tell the grip at a glance? (BM-36)
- Left Control is both sprint and the movement key: holding it to sprint also rushes and, five ticks on, latches a
  cling at a wall. Since the owner's floor rule (2026-11-25) it throws no tendon at the ground ahead. Is a rush on
  every sprint start still right? (`rushOnPress`)

### Known limits

- Ten families kept one move a slot until the stage 3 school builds (BM-6); the stage 3 framework (2026-11-26) gave
  weapon forms their Temper's guard and movement and made a family one entry (PR-33), and batch A gave Animus,
  Flammeus, Congeatio and Ferric their movesets (sittings 17 to 20) and batch B Ductilis, Lux, Mortem and Tenebris
  theirs (sittings 21 to 24). The tool side (stage 2) is sitting 16.
- The guard, the rush, the cling, the tendon haul and a family's heavy were seen from a second client in closing pass C7 (sitting 13) (BM-123).
- Living Land's dry raise stands as tall as a full one from the Staff (BM-1).
- A Rampart guard aimed at a creature raised nothing until 2026-11-26; the plain block now stands in (BM-2, a builder's
  call built as recommended with the stage 3 framework).

---

## 16. The target decides (the blood moveset, stage 2)

Written 2026-11-25 for stage 2 (spec `docs/superpowers/specs/2026-11-25-blood-moveset-stage2-tools-design.md`). The
row is PR-32 in `docs/OPEN_QUESTIONS.md`; the calls to judge here are BM-41 to BM-51.

### Stills

`movesetTuningClient` as in sitting 15. `-PmovesetOnly=yard,radial` keeps the stage 2 shots: the preview on each yard
target (`yard-tree`, `yard-ore`, `yard-furnace`, `yard-campfire`, `yard-tank`, `yard-drop-iron`, `yard-drop-pickaxe`,
`yard-pond`, `yard-crops`, `yard-cow`), `yard-sneak-cow`, `yard-sneak-tree`, `yard-hold-tree` (Projection held on the
oak) and `radial-tool-ring` (renamed `radial-open-grip` on 2026-11-27); `move-sprint-floor` shows a sprint on open ground throwing no tendon. The run of 2026-11-25
is in `build/moveset-tuning-client/screenshots-task09-run1/`, `screenshots-task09-run2/` and `screenshots/`.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any other single-player world, as in sitting
15. The review run's tool yard (a small oak, iron ore in a deepslate face, a furnace with raw iron and no fuel, an unlit
campfire, an Iron Brazier, dropped raw iron and a damaged iron pickaxe, a pond, half-grown wheat, a cow) is staged only
for its shots; in your own world, set the same targets out yourself. Learn the tool memories (Lignum Mortis, Lode Draw,
Furnace Veins, Crimson Flame Conjuration, Pyretic Forge, Sanguine Mending, Sanguine Magnetism, Glacial Grasp, Synaptic
Jolt, Vital Effusion, the Tendon Line, Carrion Communion, Blood Eclipse, Hematic Hewing) and equip none of them.

### Try, in order

1. Pick a verb on the wheel's inner ring for the open grip with nothing selected (the wheel's centre). Look at each target without holding a button
   and read the two marks beside the crosshair: Projection's on the right, Absorption's on the left.
2. Hold use on the oak (it rots and falls on release), the ore (Lode Draw), the furnace (it burns your blood), the unlit
   campfire (kindled), the wheat (it grows) and the pond (a path of ice). Hold attack on the dropped raw iron (Magnetism
   draws it) and on your own ice (it thaws).
3. Hold use on the dropped iron pickaxe: it is mended, not melted. Hold use on the raw iron: it smelts.
4. Hold use on the Iron Brazier with Synaptic Jolt known: the brazier is fed, no conductor goes live.
5. Sneak and hold use on the oak (blood infusion, no rot), on the pond (chum) and on the cow (the plain dose). Start the
   hold on the oak, then sneak mid-hold, then let go of sneak: the answer changes on the next tick.
6. Hold use on the cow without sneaking: the Tendon Line leads it. Hold attack on it while led: the haul.
7. Hold attack on a lit campfire (the snuff), then on a stone beside it (nothing unasked).
8. Open the wheel in the open grip: every known tool memory is there. Pick Hematic Hewing and hold use on a wall; sneak
   for three by three. Press the cycle key: it steps Dowsing, Beacon and Hewing (those you know), then nothing.
9. Pick Vital Effusion on the wheel and hold use on grass: with it selected it grows grass; unselected it does not.
10. At the Mnemonic Reliquary, try to carry Lode Draw (refused: it needs no slot). Check that the HUD panel in the open
    grip reads "The target decides" with nothing selected.
11. Pick the Living Staff on the inner ring for the weapon grip and sprint forward on Left Control with the crosshair on the floor ahead: a rush, and no
    line thrown at the ground. Hold it aimed at the ledge's face and the cling wall: the tendon and the cling still take
    them. Tune `tendonFloorClearance` (0.6) in `moveset-tuning.json` if a low step is refused or a floor is taken.

### Feel and balance questions

- Does aim and pour feel right, with no selection for wood, ore, a furnace, drops, water, crops and creatures? (spec
  "Why")
- Do you ever get a memory you did not want? Where two answer, is the order right (Mending before the Forge, Carrion
  before Magnetism, the freeze before the conductor)? (BM-41)
- Pyretic Forge fires a stone-brick, cobblestone or sand floor you pour on. Keep it, or narrow its unasked claim?
  (BM-51)
- Is sneaking the right way to pour plainly? Does a refused lead on a hostile mob (no dose, no pour) read clearly?
  (BM-46)
- Is the preview readable at your GUI scale without covering the aim? (BM-49)
- Is selecting Vascular Dowsing, Hematic Beacon or Hematic Hewing on the radial easy enough when you want it? (BM-141)
- The tendon's floor clearance of 0.6: low enough to zip to a one-block step, high enough to ignore the ground?

### Known limits

- The preview was seen only at GUI scale 3 (1280 by 720); scales 2 and 4 are covered by the layout test only. A cell
  hand's preview has not been seen.
- A watcher drew Lignum Mortis answering unasked in the open grip in closing pass C7 (sitting 13, BM-123).
- Review drivers that set the selection directly now stage the unasked path (BM-8).

---

## 17. Animus's moveset (stage 3, batch A)

Written 2026-11-26 for batch A (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-animus.md`). The row is
PR-34 in `docs/OPEN_QUESTIONS.md`; the calls to judge are BM-62 to BM-66, and BM-61 asks whether the tap should lay
Pressure.

### Stills

The stills are a review run of `movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`): launch
`./gradlew.bat runMovesetTuningClient -PmovesetOnly=animus`, and once a new `"kind":"startup"` line is in
`operator/journal.jsonl` drop `{"op":"open","name":"MovesetTuning"}` (or `create` on a fresh directory) into
`operator/inbox/`. The run logs `MOVESET_REVIEW captured 68` and stops. The judged run of 2026-11-26 is copied to
`build/moveset-stage3-stills/animus/`. 42 shots, 68 stills: the tide gathering, rolling with two husks,
staggering a ravager and breaking at a wall; the slab raised against arrows, struck, toppling on a husk, bursting; the
guard at a husk (the plain block); the cloud formed, fed, swollen, burst and turned Tempest; the heave's tear, reel and
snap and a ravager's tug; the Reliquary's Animus row, the Binding and Avatar fans and a carried tide's socket.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any single-player world other than one named
after the player: the hand arena of sitting 15. Learn what the sitting needs with `/hemo manipulations add <id>` and raise
a family's mastery with `/hemo manipulations level <n>` on the selected entry (forms open at their level). Set the
family as its Temper's heavy at the Staff Cradle; school moves need only be known. Numbers are in the rules
classes named below (code, not `moveset-tuning.json`), so tuning one is a code change and a relaunch. Learn `hematic_tide`, `hematic_slab`, `blood_cloud` and its three forms, `blood_binding` and its
forms, `summon_avatar` and its stages; set a few low-health husks and a skeleton out, a wall two blocks high, a
five-block drop and a pond.

### Try, in order

1. Make Hematic Tide the heavy at the Staff Cradle. On flat ground hold use: watch the crest gather in three stages, then let go and
   follow it roll. Hold it to the full crest among husks: they ride. Roll one into the wall, one over the drop, one
   into the pond. Roll at a ravager or another heavy mob: it is staggered and thrown, not carried.
2. Hit a husk three times with Animus moves until it holds three Pressure levels, then roll the tide at it: it rides
   the whole roll.
3. Nothing selected: sneak and hold use aimed at the floor a few blocks out: the Hematic Slab rises. Walk the aim; let a
   skeleton shoot it; let go with a husk on the far side. Raise it again and let it be shot until it bursts. Aim the
   guard at a husk: the plain block, and Riposte's parry, which now lays a Pressure level.
4. Make Blood Binding the heavy at the Cradle (choose its scope there too), hold on a group, then click: the heave reels them to
   your feet. Heave a big mob: it is only tugged.
5. Make Blood Cloud the heavy at the Cradle: tap (the lob), hold (it condenses over the aim and rains), keep holding with Expansive unlocked
   (it swells), let go (the cloudburst), and click while holding with Sanguine Tempest unlocked (the Tempest).
6. Equip Summon Avatar at the Reliquary, choose its stage at the Staff Cradle, select it on the radial and press R,
   press R again (dismissed).

### Feel and balance questions

- Does the tide read as mass you throw, and is its carry worth the gather time? (`HematicTideRules`: 40 then 20 a
  pulse, travel 8 / 12 / 16, carry 4 + 4 a level; BM-62)
- Is the slab cover you plan around, or a wall you forget to feed? Is 6 mL a point and a pool of 20 right? (BM-64)
- Is the heave a satisfying finisher for a binding, and is three pulses the right price? (BM-63)
- The condensed cloud: does the rain build Pressure too fast with the heave or the tide? (BM-65)
- Should the plain tap lay Pressure under Animus? (BM-61)

### Known limits

- The slab and the heave were seen from a second client in closing pass C7 (sitting 13); the tide was not staged there.
- A slab or tide raised within half a second of another Sculpting's pulse rises late (BM-86).
- In first person the cloud's thread, the slab's stream and the heave's cord skip their first four tenths
  (`AnimusMovesetLookRules.FIRST_PERSON_SKIP`), so they hang clear of the Staff's head and never wall off the view.
- The condensed cloud, the heave and the slab's fall and burst make no sound of their own.

---

## 18. Flammeus's moveset (stage 3, batch A)

Written 2026-11-26 for batch A (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-flammeus.md`). The row
is PR-35; the calls are BM-67 to BM-75.

### Stills

The stills are a review run of `movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`): launch
`./gradlew.bat runMovesetTuningClient -PmovesetOnly=flammeus`, and once a new `"kind":"startup"` line is in
`operator/journal.jsonl` drop `{"op":"open","name":"MovesetTuning"}` (or `create` on a fresh directory) into
`operator/inbox/`. The run logs `MOVESET_REVIEW captured 50` and stops. The judged run of 2026-11-26 is copied to
`build/moveset-stage3-stills/flammeus/`. 26 shots, 50 stills: the sear through a file of husks, Cautery
raised and hot, a blaze's shot drunk, the vent's slug, splash and tongues, the Scalding, Soaring and Expulsive jets, the
hang and the slam, the seed at half and full, annealed and blown, the HUD and the Reliquary's Flammeus row.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any single-player world other than one named
after the player: the hand arena of sitting 15. Learn what the sitting needs with `/hemo manipulations add <id>` and raise
a family's mastery with `/hemo manipulations level <n>` on the selected entry (forms open at their level). Set the
family as its Temper's heavy at the Staff Cradle; school moves need only be known. Numbers are in the rules
classes named below (code, not `moveset-tuning.json`), so tuning one is a code change and a relaunch. Learn `searing_lash`, `cauterizing_rebuke`, `scalding_updraft` and its three forms,
`vitric_combustion` and `crimson_flame_conjuration`; set a file of three husks, a blaze and open ground.

### Try, in order

1. Make Flammeus the Staff's Temper at the Staff Cradle. Click down the file of husks: the sear burns the whole line, the far one hardest. Click at
   a wall a block away: the line stops there.
2. Sneak and hold: Cautery. Let a husk hit you (heat banks), raise it just before a hit (double heat), let the blaze
   shoot you (drunk whole). With six heat or more, let a husk strike (scalded). Let go: the slug and its fan of fire.
3. Press the movement key on the ground: a steered jet. Again looking up (Soaring), again crouched (Expulsive, which
   throws the husks round you). Hold it past the latch in the air with Suspended Updraft known: hang, then plunge and
   slam. Press it in the air: the plain rush.
4. Make Vitric Combustion the heavy at the Cradle: hold on a husk and watch the seed follow the aim and swell; let go at half and at full and
   compare the burn on the husk. Click while it is held: it anneals and waits.

### Feel and balance questions

- Does the sear reward lining a crowd up, and is a flat 24 mL for a whole line too cheap? (BM-67)
- Cautery: is banking heat and venting it readable at speed? Does it hold up as a guard at 40%? (`CauteryRules`; BM-70,
  BM-71)
- The Updraft: does steering by the press's input feel right, or should it read the keys every tick? Is the hang long
  enough to aim the slam? (BM-68, BM-69)
- The seed: is the full charge worth the wait over a half? Is switching items while it is held blowing it a surprise?
  (BM-72, BM-73)

### Known limits

- The plunge's comet tail, the first-person Updraft and the onlooker view were not seen in the stills.
- Cautery's vent file was never listened to (UN-44).

---

## 19. Congeatio's moveset (stage 3, batch A)

Written 2026-11-26 for batch A (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-congeatio.md`). The row
is PR-36; the calls are BM-76 to BM-80.

### Stills

The stills are a review run of `movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`): launch
`./gradlew.bat runMovesetTuningClient -PmovesetOnly=congeatio`, and once a new `"kind":"startup"` line is in
`operator/journal.jsonl` drop `{"op":"open","name":"MovesetTuning"}` (or `create` on a fresh directory) into
`operator/inbox/`. The run logs `MOVESET_REVIEW captured 63` and stops. The judged run of 2026-11-26 is copied to
`build/moveset-stage3-stills/congeatio/`. The flurry in flight, the burst and the fan on three husks, a
drawn javelin through a Set husk, the course on grass, across a pond and paving a gap, the kick-off, the Rampart, the
Pulse and the Sentence from the Grasp, the Bloom on three rimed husks, and the Reliquary's Congeatio row and Grasp fan.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any single-player world other than one named
after the player: the hand arena of sitting 15. Learn what the sitting needs with `/hemo manipulations add <id>` and raise
a family's mastery with `/hemo manipulations level <n>` on the selected entry (forms open at their level). Set the
family as its Temper's heavy at the Staff Cradle; school moves need only be known. Numbers are in the rules
classes named below (code, not `moveset-tuning.json`), so tuning one is a code change and a relaunch. Learn `cruor_javelin`, `glacial_rampart`, `glacial_course`, `glacial_grasp` with
`cryogenic_pulse` and `rimebound_sentence` unlocked, and `osseous_bloom` equipped and selected for R; set a knot of husks, a pond and a gap
three blocks wide.

### Try, in order

1. Make Congeatio the Staff's Temper at the Staff Cradle. Click at a knot of husks three times about half a second apart: two flurries and the fan.
   Count the Rime levels. Throw a javelin, then click on it stuck: the recall comes first.
2. Sneak and hold and sweep the floor beside the husks: the wall rises and Rimes them. Aim the guard at a husk: the
   plain block.
3. Press the movement key: the slide. Slide over the pond; slide into a Set husk (kick-off, the key ready again). Hold
   it toward the gap: it paves across. Hold it into a wall: it clings instead.
4. Make Glacial Grasp the heavy at the Cradle: tap (Cryogenic Pulse), hold on a husk (the hand), hold to full grip and let go (the Sentence and
   its cage). Pick Cruor Javelin and draw a javelin through a Set husk at the one behind.
5. Press R with the Bloom selected and rimed husks near, then with none (refused).

### Feel and balance questions

- Does the string Set a knot fast enough, and do beats 2 and 3 feel like hits when they deal no damage inside the hurt
  grace? (BM-76)
- The course: is 16 ticks of slide right, does the paving hold read, does the kick-off feel earned? (`GlacialCourseRules`;
  BM-78)
- The Grasp's quick release: does a tap reliably cast the Pulse, even straight after another pulse? (BM-77)
- Is the Bloom worth its 600 mL as a spender on thin Rime? (BM-79)

### Known limits

- The third-person still of the flurry in flight shows only its splash; the onlooker view was not staged.

---

## 20. Ferric's moveset (stage 3, batch A)

Written 2026-11-26 for batch A (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-ferric.md`). The row is
PR-37; the calls are BM-81 to BM-85.

### Stills

The stills are a review run of `movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`): launch
`./gradlew.bat runMovesetTuningClient -PmovesetOnly=ferric`, and once a new `"kind":"startup"` line is in
`operator/journal.jsonl` drop `{"op":"open","name":"MovesetTuning"}` (or `create` on a fresh directory) into
`operator/inbox/`. The run logs `MOVESET_REVIEW captured 76` and stops. The judged run of 2026-11-26 is copied to
`build/moveset-stage3-stills/ferric/`. The flick, a needled husk, needles ripped out, the burst, the volley
gathered and homing, the run forking and its accent, the pillar's ghost and pin, the Retort raised, turning a blow and
repelling, the Recoil's bank, brake and shove, and the Reliquary's Ferric row and needle family.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any single-player world other than one named
after the player: the hand arena of sitting 15. Learn what the sitting needs with `/hemo manipulations add <id>` and raise
a family's mastery with `/hemo manipulations level <n>` on the selected entry (forms open at their level). Set the
family as its Temper's heavy at the Staff Cradle; school moves need only be known. Numbers are in the rules
classes named below (code, not `moveset-tuning.json`), so tuning one is a code change and a relaunch. Learn `blood_needle` with `blood_needle_fan` and `blood_needle_lance`, `sanguine_magnetism` with
`ferric_spikes`, `iron_retort`, `ferric_recoil` and `lodestone_collapse`; set husks in a loose group, a smooth wall, a
ceiling and a drop.

### Try, in order

1. Make Ferric the Staff's Temper at the Staff Cradle and click husks: one needle each, up to three in a body (the shafts show).
2. Make Blood Needle the heavy at the Cradle: tap (the burst; choose the Fan as its variant there and tap again), hold to gather six and let
   go near a needled husk: they home. Click mid-hold: one goes early.
3. Make Sanguine Magnetism the heavy at the Cradle: tap (the pillar), hold (the run): watch it seek a needled husk and fork to the others; click
   to stand it up and throw them.
4. Sneak and hold aimed at a husk: the Retort. Let it hit you until it carries three needles: the repel.
5. Press the movement key running at the wall (bank), falling toward the floor (brake), under the ceiling (dive), and at
   a needled husk (shove apart). With nothing near: the plain rush.

### Feel and balance questions

- Do needles read as a resource you build and cash? Are 3 (5 with Edacious) the right cap? (`LodgedNeedleRules`; BM-81)
- The forks: readable in a crowd, or noise? (BM-82)
- The Retort: is 0.30 + 0.12 a needle a guard worth raising, and is the repel's timing clear? (BM-83)
- The Recoil: does the bank keep your speed the way you expect? Is 16 ticks between pushes right? (BM-84)
- Ferric Rampart's first mastery level opens nothing in the family: leave it? (BM-82)

### Known limits

- In first person the flick forges its needle inside the crook's ring (measured on 2026-12-05).
- From the side camera the Retort's collar is seen from behind; the raised Retort and the Recoil were seen from a second client in closing pass C7 (sitting 13).

---

## 21. Ductilis's moveset (stage 3, batch B)

Written 2026-11-26 for batch B (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-ductilis.md`). The row is
PR-38 in `docs/OPEN_QUESTIONS.md`; the calls are BM-96 to BM-101.

### Stills

The stills are a review run of `movesetTuningClient` (dir `build/moveset-tuning-client`, user `MovesetTuning`): launch
`./gradlew.bat runMovesetTuningClient -PmovesetOnly=ductilis`, and once a new `"kind":"startup"` line is in
`operator/journal.jsonl` drop `{"op":"open","name":"MovesetTuning"}` (or `create` on a fresh directory) into
`operator/inbox/`. The run logs `MOVESET_REVIEW captured 54` and stops. The judged run of 2026-11-26 is copied to
`build/moveset-stage3-stills/ductilis/`. The arc tap and its circuit, the sheath struck from behind, the signal run
mid-leg, at contact, in its overrun and in a three-leg chain, the Current's web, swung and storming, the Command's
strings and an order, the Stare at half charge, and the Reliquary's Ductilis row and the Current's family tooltip.

### Fixture

No `/hemo` fixture. Launch `./gradlew.bat runMovesetTuningClient` and open any single-player world other than one named
after the player: the hand arena of sitting 15. Learn what the sitting needs with `/hemo manipulations add <id>` and raise
a family's mastery with `/hemo manipulations level <n>` on the selected entry (forms open at their level). Set the
family as its Temper's heavy at the Staff Cradle; school moves need only be known. Numbers are in the rules
classes named below (code, not `moveset-tuning.json`), so tuning one is a code change and a relaunch. Learn
`synaptic_jolt` with `activation_potential` and `synaptic_storm`, `sanguine_ward`, `saltatory_conduction` (Degree 3),
`hematic_rebuke` with `sanguine_marionette` and `hematic_impressment`, `deadly_gaze` and `conductive_mark`; set out a
knot of husks, a walking zombie, a skeleton and a pillar to run past.

### Try, in order

1. Make Synaptic Jolt the heavy at the Staff Cradle and click a husk twice inside a second: the second tap strikes harder and marks it. Click at
   nothing (a free fizzle) and at water (it is energized).
2. Sneak and hold: the sheath. Let a husk strike your back and a skeleton shoot you: each is marked, the shooter
   jolted. Hold until your blood runs short: the plain block takes over.
3. Mark three husks in a line, face the first and press the movement key: you are carried through it. Press again
   inside the window for the second and the third. With nothing charged ahead: the plain rush.
4. Hold the heavy on the knot: the trunk strikes one husk and links on to the marked ones; swing the aim. Click at half
   strength (Activation Potential); hold a second and a half and let go (Synaptic Storm, at Synaptic Jolt level 4).
5. Make Hematic Rebuke the heavy at the Cradle. Tap at the zombie (the Rebuke); hold (it becomes your puppet: steer it into the husks); click
   (Hematic Impressment).
6. Make Deadly Gaze the heavy at the Cradle and hold on the walking zombie past half charge (it stalls); let go (the lift); hold to full and let
   go (the slam).

### Feel and balance questions

- Does the arc tap read as a quick nerve strike, and is the two-tap circuit worth timing? (`SynapticArcRules`; BM-96)
- The sheath: whole points at 4 mL from any side. Worth raising over the plain block? (`SanguineSheathRules`; BM-97)
- The signal run: does being carried through a body feel fast and clean? Is the 12-tick chain window right, and 30
  then 15 mL a leg? (`SaltatoryRules`; BM-100)
- The Current: readable in a crowd, and do the accent and the Storm come at the right times? (`SynapticCurrentRules`;
  BM-98)
- The Command: is steering a puppet by the aim clear, and is 50 mL a second for it right? (`NerveCommandGestures`;
  BM-99)

### Known limits

- The sheath, the signal run and the Current's web were seen from a second client in closing pass C7 (sitting 13); the Command's strings were not staged there.
- The ordered ground's sprig was not seen in first person.
- The Living Crossbow with the sheath and the run is staged since closing pass C6 (`-PmovesetOnly=ductilis-form`).

---

## 22. Lux's moveset (stage 3, batch B)

Written 2026-11-26 for batch B (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-lux.md`). The row is
PR-39; the calls are BM-102 to BM-106.

### Stills

As sitting 21, with `-PmovesetOnly=lux`; the run logs `MOVESET_REVIEW captured 85`, and the judged run is in
`build/moveset-stage3-stills/lux/`. The glint on an unlit and a lit husk, banked round a pillar and missed, the Reveal
through three husks, the searchlight primed and the Verdict's release, the pane raised, fresh, returning a lit archer's
arrow and banking an unlit one's, glaring a husk, the glide cruising, stooping and pulling up, the Reliquary's Lux row
(two stills) and the Flare's family tooltip.

### Fixture

As sitting 21. Learn `hematic_flare` and `white_verdict` (Hematic Flare at level 4 for the Verdict), `specular_pane`
and `radiant_wake` (both Degree 3); set out husks, a skeleton, a stone wall more than five blocks off with a pillar
before it, and a tower to jump from.

### Try, in order

1. Make Lux the Staff's Temper at the Staff Cradle (Hematic Flare its heavy) and click a husk (the glint), then again once it glows (the lit hit warms the focus). Click the
   far wall at an angle with a husk behind the pillar (the bank). A wall inside reach mines instead.
2. Equip the Flare at the Reliquary, select it on the radial and press R down a line of husks with an invisible one in it (the Reveal).
3. Hold the heavy on one husk to full heat; when it throbs, let go (the White Verdict). Click while holding (the flash).
4. Sneak and hold: the pane. Let the skeleton shoot it, once lit and once not; let a husk strike it; lower and raise
   it quickly (the fresh window).
5. Jump off the tower and hold the movement key: the glide. Look down to stoop and up to pull up; brush a wall (the
   cling answers).

### Feel and balance questions

- Is the glint quick enough to spam, and does banking off a far wall come up in play? (`FlareGlintRules`; BM-102)
- Does the focus make the searchlight-to-Verdict build legible? (`LuxFocusRules`, `FlareBeamRules`; BM-103)
- The pane takes nothing off a melee blow itself (the plain block's terms meet it). Does returning shots feel like a
  guard? (`SpecularPaneRules`; BM-104)
- The glide: does it read as a glide and not flight, and are the stoop and the pull-up worth learning? (`WakeGlideRules`;
  BM-105)

### Known limits

- In first person the glide's streams fall below the view and the banked glint's second leg leaves it; both read in
  third person.
- The pane, the glide, the searchlight and the Living Spear's guard were seen from a second client in closing pass C7 (sitting 13).
- Lux has no Magister memory now (D-26).

---

## 23. Mortem's moveset (stage 3, batch B)

Written 2026-11-26 for batch B (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-mortem.md`). The row is
PR-40; the calls are BM-107 to BM-111, and BM-89 asks where Dead Pledge's logout save lives.

### Stills

As sitting 21, with `-PmovesetOnly=mortem`; the run logs `MOVESET_REVIEW captured 73`, and the judged run is in
`build/moveset-stage3-stills/mortem/`. The cut and the reap, the bite, the draw's roots, the fruiting accent, the
communion's forks, the wrench's tear and execute, the pledge's knots, a struck pledge and what is owed, Gravewalk's
sink, passage, lying and rise, the Reliquary's Mortem row (three stills), the Hunger's family tooltip and its fan.

### Fixture

As sitting 21. Learn `hemorrhage`, `insatiable_hunger` with `exsanguinate` (the Hunger at level 2), `fruiting_contagion`,
`carrion_communion`, `dead_pledge` and `gravewalk` (both Degree 3); set out husks, one at a quarter of its health, on
open dirt with room to walk under.

### Try, in order

1. Make Insatiable Hunger the heavy at the Staff Cradle and click a husk three times quickly: Blood Loss and Necrosis, then Wither on the third.
2. Tap the heavy (the bite); hold it on an afflicted husk (the draw: a root for each affliction); click before it
   latches on a Necrotic husk (Fruiting Contagion); click once latched (the wrench: a tear, or an execute on the
   quarter-health husk).
3. Choose Carrion Communion as the Hunger's variant at the Staff Cradle, then hold the draw beside three afflicted husks: it
   forks.
4. Sneak and hold: the pledge. Take blows, let go and watch what is owed fall due; cut afflicted husks to redeem it.
   Hold past four seconds: it closes itself.
5. Press the movement key on open ground: you sink and pass under. Keep holding to lie under, then let go among husks
   to rise.

### Feel and balance questions

- Does the cut lay afflictions fast enough to feed the draw? (`ReapingCutRules`; BM-107)
- The draw: is a root an affliction readable, and is the wrench's 30% line clear? (`HungerDrawRules`; BM-108)
- The pledge: does deferring a blow feel like a choice? Are a 12-point cap, 2 falling due every half second and 0.5
  redeemed a point right? (`DeadPledgeRules`; BM-109) Should its logout save move to an attachment? (BM-89)
- Gravewalk: is 7 blocks under worth 30 mL and 60 ticks, and does the rise hit hard enough? (`GravewalkRules`; BM-110)

### Known limits

- The cut, the bite, the tether, the wrench and the rise make no sound of their own.
- In first person the passage is the crawl's low view; the mound reads in third person. The hidden walker, the pledge
  and the Hunger's draw were seen from a second client in closing pass C7 (sitting 13); the Living Sickle with Gravewalk is staged since closing pass C6 (`-PmovesetOnly=mortem-form`).
- The review set the communion on the server; choosing it by a click (now at the Staff Cradle) was not staged here; sitting 26 does it (BM-91).

---

## 24. Tenebris's moveset (stage 3, batch B)

Written 2026-11-26 for batch B (spec `docs/superpowers/specs/2026-11-26-blood-moveset-stage3-tenebris.md`). The row is
PR-41; the calls are BM-112 to BM-115.

### Stills

As sitting 21, with `-PmovesetOnly=tenebris`; the run logs `MOVESET_REVIEW captured 50`, and the judged run is in
`build/moveset-stage3-stills/tenebris/`. The arena is at midnight, with Night Vision on the player so the stills read.
The slip drawn, struck and re-forming, the shade step and its cross-up, Reversal on the back press, Gloam's tap in shade
and its whip, the eclipse cone, dome and flash, the Rend's quick release and seam, the Well's charge, the Well and its
lapse, the HUD in shade and in light, the Reliquary's Tenebris row and the Rend's family tooltip.

### Fixture

As sitting 21, at night or underground. Learn `gloam_laceration`, `void_shroud`, `umbral_step` with `umbral_reversal`
(Umbral Step at level 2), `blood_eclipse`, and `umbral_rend` with `eclipse_well` (Umbral Rend at level 3); set out a dark
corridor, a torch-lit patch, husks and a zombie.

### Try, in order

1. Sneak and hold with Blood Eclipse active and take a husk's swing: you slip and it loses you. Take its next swing
   inside five seconds: the plain block. Walk into the torchlight mid-hold: the plain block stands in, and the guard
   cell says so.
2. Tap out of a slip: Gloam's finisher.
3. Press the movement key down the dark corridor with the zombie in it: you land behind it. Press it in the light: the
   rush. Press back with a foe close once Reversal is unlocked.
4. Tap Blood Eclipse (the cone), then hold it (the dome).
5. Hold the Rend on two Obscured husks and turn the aim (the seam); hold on with Eclipse Well unlocked (the Well); click
   with your well standing (the lapse).

### Feel and balance questions

- Does the slip read as a dodge? Are 60 ticks to re-form and 100 for the same striker right? (`VeilSlipRules`; BM-112)
- The step: does landing behind a body come up in play, and is it clear when the light turns it into the rush?
  (`ShadeStepRules`; BM-113)
- The seam: are the stitched bodies readable, and is the Well's charge worth holding? (`UmbralRendFamilyRules`; BM-114)
- Is the drawn sheath bold enough at night? (BM-115)

### Known limits

- In first person the step shows only the jump of view; it reads in third person. The slip, the step, the dome
  and the Living Claws' guard were seen from a second client in closing pass C7 (sitting 13).
- The slip and the step play Void Shroud's and Umbral Step's cast sounds.
- Nothing marks the Well's aim while it charges.

---

## 25. The whole moveset: the Reliquary, the Loom and the weapon forms (stage 3, closing pass)

Written 2026-11-26 for stage 3's closing pass (record `.superpowers/sdd/2026-11-26-moveset-stage3/progress.md`). The
row is PR-33 in `docs/OPEN_QUESTIONS.md` (the framework's row, moved here); the calls are BM-53 to BM-60, BM-116 and BM-119 to
BM-121. Sit it after sitting 17 and
before the other seven schools: it is where you see all eight Tempers side by side and learn one move the long way.
Since 2026-11-27 the Reliquary no longer shows moveset rows, fans or family tooltips: sit 26 (the Staff Cradle) first,
where those now live. The stills below were taken before that change; the Reliquary shots of 26 replace them.

### Stills

As sitting 21, with `-PmovesetOnly=closing`: the HUD panel with one family of each Temper active (Tenebris at
midnight) and in the open grip; the Reliquary with seven school moves forgotten (lit and dim sockets) and with every
registered memory known; one socket tooltip per Temper; a dim socket's tooltip; Blood Shot's family tooltip (a family
played by gestures) and the needles' with the Fan chosen (a family with a real variant); both fans with a form
hovered; a carried family's socket. Then the weapon forms, guard and movement in third person, one scene a school:
`-PmovesetOnly=animus-form,flammeus-form,congeatio-form,ferric-form,ductilis-form,lux-form,mortem-form,tenebris-form`
(the blade, torch, flail, axe and pickaxe, crossbow, spear, sickle and claws; the pickaxe was retired 2026-11-28). The judged run of 2026-11-26, with the
review-fix shots, is in `build/moveset-stage3-stills/closing/` (106 stills, taken at 1280 by 720, GUI scale 3).

### Fixture

The common setup, then `/hemo degree set 0`. Learn one family of each Temper with `/hemo manipulations add <id>` (for
example `blood_shot`, `crimson_flame_conjuration`, `glacial_grasp`, `blood_needle`, `synaptic_jolt`, `hematic_flare`,
`insatiable_hunger`, `blood_eclipse`) and some of their school moves, not all. For the Loom: a base Somatic Loom, the
reagents of `data/hemomancy/recipe/memory_weaving/memory_ferric_recoil.json` and a lit Iron Brazier. For the forms:
the Living Staff bond and the weapon forms grafted (`/hemo manipulations add conjure_blade` and the rest).

### Try, in order

1. Open the Staff Cradle with the Staff (sitting 26). Highlight one family of each Temper: its four slots laid out as the
   controls (light and heavy as the mouse's buttons, the guard under the heavy beside the sneak key, the movement along
   the bottom; lit when known, dim with the Degree to learn it), each with the memory that answers it and its gestures.
2. Highlight Blood Shot: its rows (the release, the full charge, the accent), each lit or dim with its Degree and
   mastery level; it has no variant to choose. Highlight the needles and choose the Fan: the quick release now fans.
3. Weave Ferric Recoil at the Loom and offer it to the Brazier at D0: refused. `/hemo degree set 1`, draw it out with
   held Absorption through the Staff in the open grip (in the weapon grip a held use is the heavy): learned. Activate a Ferric family and press the movement key: the Recoil, where before it was the
   rush.
4. Draw each weapon form. Sneak and use: its Temper's guard (the sickle cycles its mode instead). Press the movement
   key: its Temper's movement.
5. Choose Carrion Communion for the Hunger at the Staff Cradle by a click (no still shows that click yet).

### Feel and balance questions

- Are the Cradle's rows readable at your window size, and is any gesture named wrong? (BM-116, BM-131)
- Does a dim socket's "Degree N" tell you enough to go and learn it?
- Does a weapon form taking its Temper's guard and movement feel right, and its guard's walking pace? (BM-53, BM-120)
- Does a guard or slab come up when you ask after another move's pulse? (BM-121)

### Known limits

- Seen at one window size and GUI scale only. A tooltip that would stand taller than the screen widens step by step
  until it fits.
- No first-person slam of the Updraft was captured; the plunge's comet tail is small at the side camera's distance.

---

## 26. The Staff Cradle, the Reliquary and the radial (2026-11-27)

Written 2026-11-27 for the Staff Cradle (design `docs/superpowers/specs/2026-11-27-staff-cradle-design.md`, record
`.superpowers/sdd/2026-11-27-staff-cradle/progress.md`), rewritten the same day for the owner's correction (design
`docs/superpowers/specs/2026-11-27-moveset-at-the-cradle-design.md`, records
`.superpowers/sdd/2026-11-27-moveset-at-the-cradle/ledger/`). The rows are PR-42 and PR-43 in `docs/OPEN_QUESTIONS.md`; the calls
are BM-127, BM-128, BM-131 to BM-133 and BM-138 to BM-142; the two gaps the first build left (the Avatar's stage, the
Artificer's reissue) were closed after review. Sit it after sitting 17 and before 25.

### Stills

`runMovesetTuningClient -PmovesetOnly=cradle,closing-reliquary`: the block empty and with a Staff seated, the screen
with a family (Glacial Grasp), a variant family (the needles with the Fan chosen), a fitting (prismatic), an unlearned
slot (Hematic Flare with two moves forgotten), plain blood (the default) and Animus keeping plain blood's whip, the
Scarlet Vanity without its fitting slot, a fitted Staff held and its axe form, then the Reliquary with everything
known, a family's tooltip and an R-only memory. Each screen still sets the Staff's moveset on the server first. The
first build's judged run is in `build/moveset-stage3-stills/staff-cradle/` (12 stills, 1280 by 720, GUI scale 3). The
corrected build's 31 stills are in `build/moveset-stage3-stills/moveset-at-the-cradle/`
(`-PmovesetOnly=cradle-block,cradle-screen,cradle-pick,closing,select,hud-selected,hud-weapon-family,radial-weapon-family`):
the Cradle set by real clicks (`cradle-pick-temper`, `-heavy`, `-variant-needle`, `-variant-fan`), the radial with a
selection (`select-radial-open`), a Ferric heavy family picked on the radial while Congeatio is the moveset with the
moveset logged unchanged (`select-radial-picked`), and the HUD's selected cell (`select-hud-before`,
`hud-selected-cooldown`).

### Fixture

The common setup, then `/hemo degree set 3`, the Mnemonist's Reliquary lesson (ask him at D3) and a greater Working
floor with a Sanguine Formation and two Bones. Learn a few families of different Tempers (`blood_shot`,
`glacial_grasp`, `blood_needle`, `insatiable_hunger`, `carrion_communion`, `blood_needle_fan`) and graft one weapon
form. Have one Living Staff Fitting (the Artificer's, or `/give` one).

### Try, in order

1. Raise the Cradle on the Working floor (feed 100 mL). Use it with no Staff: nothing opens. With the Staff in hand:
   the screen opens with the Staff down the middle and the Staff gone from your hand. Try Conjure Staff and a weapon
   form: refused while it is seated.
2. Close the screen: the Staff is back. Seat it again and break the block, then log out with it seated, then die with
   it seated, then fill your pack first: each time it comes back, once, and is never dropped (with a full pack it
   waits until there is room).
3. Read each Temper: grey where you know nothing of it. Click Ferric: it is your Staff's Temper at once, and Blood
   Needle, its one known heavy, answers without asking. Close and play it, then come back: it is still set. Click
   Animus with Blood Shot and Glacial Grasp's Tempers known: pick Blood Shot as the heavy, then plain blood's whip.
   Click plain blood: every slot is plain blood's.
4. Highlight a family: its variants, locked ones with their mastery pips and Degree. Choose the needle Fan, then the
   Hunger's Carrion Communion, and play each. Open the radial, select other memories, open the Reliquary, relog and
   die: the moveset is unchanged each time.
5. Set the fitting in the head slot: the Staff changes at once. Close, draw a weapon form, put it back, plant the
   Staff in a rite: the fitting stays, and each weapon form wears it (a collar under its head or guard, a pommel cap).
   Open the Scarlet Vanity: no fitting slot.
6. Open the Reliquary: the drawers show only the memories whose one use is their R cast. Check "Families and moves" on
   its plinth: the rest appear, dimmer, on rows of their own; close and reopen, it stays checked. Drop a family on the
   relic: it goes on the radial for its own R cast and the counter ("On the radial") takes a slot; the Staff's moveset
   does not change. Read a family's tooltip: short, ending on the Cradle line. Select it on the radial and press R,
   with and without the Staff; click the radial's centre to clear the selection.

### Feel and balance questions

- Does setting the moveset once at the Cradle and keeping it suit how you play, and is a click on a Temper making it
  active at once right? (BM-138, BM-139)
- Is the Cradle's screen readable at your window size: the map of the controls, the ellipses, the Staff's size and light? (BM-131,
  BM-132)
- Do the frames read on the Cradle and the radial, and does a frame overpower its icon? (BM-131, BM-125's question)
- Is the Reliquary calm enough with only the R-only memories by default, and is the toggle where you look for it?
  Does the radial's centre say clearly what R casts? (BM-140, BM-141)
- Is the HUD's one selected cell under the slots enough, or do you want the selection shown without the Staff in hand
  too? Is a long name in its well ("Sanguine Magnetism") legible? (BM-142)
- Do the fitted weapon forms look fitted, not noisy? (BM-132)
- Is the name right?

### Known limits

- Seen at one window size and GUI scale (1280 by 720, GUI 3). There JEI draws nothing over the Cradle (no room for
  its buttons beside the panel); on a wider window its list and buttons come back beside it.

---

## 27. Weapon forms in the moveset (2026-11-28)

Written 2026-11-28 for the owner's design `docs/superpowers/specs/2026-11-28-weapon-forms-in-the-moveset-design.md`
(records `.superpowers/sdd/2026-11-28-weapon-forms/ledger/`). The row is PR-45 in `docs/OPEN_QUESTIONS.md`; the calls are
BM-147 to BM-153 (BM-151 answered: the Blade's rupture needs the unleash; BM-154, the cut reason, fixed). Sit it
after sitting 26.

### Stills

`runMovesetTuningClient -PmovesetOnly=forms`: 62 stills in `build/moveset-stage3-stills/weapon-forms/`. Each form
flicked out with G mid-fight (`forms-flick-<form>-third-person`), each finisher spent on a husk carrying the state
(`forms-finisher-<form>-third-person`), the HUD's form cell (out, unlearned, Mortem veiled, plain blood, the lockout),
the inner ring's tooltips and picks (`forms-radial-*`), the cell hands (`forms-cell-*`) and Hematic Hewing at Degree 1
(`forms-hewing-degree-one`). Seen at 1280 by 720, GUI scale 3.

### Fixture

The common setup, then `/hemo degree set 3`, a Staff Cradle (sitting 26), and the seven grafted forms learned with
`/hemo manipulations add conjure_blade` (and `conjure_torch`, `conjure_flail`, `conjure_axe`, `conjure_crossbow`,
`conjure_spear`, `conjure_claws`). Leave `conjure_sickle` unlearned for step 2, then add it for step 6. Husks or
Vindicators to strike; `/hemo temperpool` to fill or dry the Temper pool.

### Try, in order

1. At the Cradle set Animus. Take the Staff into a fight and press G: the Blade, for 20 mL and 1 Animus Temper. Press G
   at once: refused ("reshaping") for half a second, then back to the Staff for nothing. The heavy family returns at
   once. Flick out again with the pool dry: dearer, never refused.
2. Set Mortem with the Sickle unlearned: G does nothing and the HUD's form cell is empty with "no form yet"; nothing
   names the Sickle. Set plain blood: "no Temper set". Forget a graft and set its Temper: "graft the ...".
3. For each Temper, lay its state and land the finisher with the form's own heavy: three Pressure, the unleash and a
   full-charge Blade hit (rupture; a tame hit never ruptures); a Searing body in the Torch's breath (flare); three Rime and the Flail's thrown head (shatter);
   needles and the unleashed Axe's swing (rip); Disrupted bodies in the Crossbow bolt's chain (the chain runs on along
   them); Illuminated bodies in the Spear's lunge (it passes through); Tenebris's Obscured body raked from behind by
   the Claws (a critical). The heavy cell names each finisher while the form is out.
4. Guard (sneak and use) and the movement key with each form out: they are the Temper's school moves. Open the Cradle
   with a form out: the Staff goes back.
5. The inner ring, no Y: with the Staff, pick Projection (the open grip), then the Staff (the weapon grip), then the
   Staff again (dismissed). With a form out pick a verb: the Staff comes back open. Without the Staff, pick a verb with
   an empty hand (its hand), the other verb (it turns), the same verb (it lets go). Read every inner-ring tooltip.
6. Learn `conjure_sickle`, set Mortem: G flicks the Sickle; hook a Necrotic body (the drain heals you). Sneak and use
   still cycles its mode.
7. At Degree 1 with a fresh Staff, learn Hematic Hewing and cut a tunnel in stone; flick out the Axe and fell a log.

### Feel and balance questions

- Does G feel like the Temper's second stance, and is 20 mL, 1 Temper and a 10-tick lockout right? (BM-147, BM-148)
- Does each finisher read as a payoff? The Crossbow's chain and the Claws' blindside were made louder on 2026-11-28
  (stills in `build/moveset-stage3-stills/weapon-forms-followup/`); the Axe's rip was only acceptable after it was made
  bolder (BM-152, BM-153). The Blade's rupture needs the unleash (BM-151, the owner's ruling).
- Are the inner ring's grip and cell-hand picks quick enough with Y gone (BM-149)? Does the form cell read at a glance,
  and is its reason legible beside the guard's (BM-150; since BM-154 two or three reasons stack on the
  row's two lines)?
- Does a Mortem moveset with no form until Vesper keep the mystery without reading as a gap?

### Known limits

- Seen at one window size and GUI scale.

---

## Checklist

| # | Sitting | Sat (date) | Findings written | Rulings filed |
| --- | --- | --- | --- | --- |
| 1 | Verbs and the radial | | | |
| 2 | Living blood | | | |
| 3 | Temper | | | |
| 4 | Shapings | | | |
| 5 | Strands and the skill line | | | |
| 6 | The ground network | | | |
| 7 | Farming and water | | | |
| 8 | The menagerie | | | |
| 9 | The Living Staff and mining | | | |
| 10 | Living Land and Venous Cling | | | |
| 11 | The day and the world's answer | | | |
| 12 | Teaching | | | |
| 13 | Two clients | | | |
| 14 | Visual fixes | | | |
| 15 | The blood moveset | | | |
| 16 | The target decides | | | |
| 17 | Animus's moveset | | | |
| 18 | Flammeus's moveset | | | |
| 19 | Congeatio's moveset | | | |
| 20 | Ferric's moveset | | | |
| 21 | Ductilis's moveset | | | |
| 22 | Lux's moveset | | | |
| 23 | Mortem's moveset | | | |
| 24 | Tenebris's moveset | | | |
| 25 | The whole moveset | | | |
| 26 | The Staff Cradle | | | |
| 27 | Weapon forms in the moveset | | | |

Where rulings go: `docs/OPEN_QUESTIONS.md`, the one list of open questions since 2026-11-14 (the answer sheet was
answered on 2026-11-13 and is archived). Every number above lives in the code or data path named beside
it; the full table, with what the 2026-11-11 tuning sheet lacks, is in the closing section of
`docs/archive/tracks/core_loop/BUILD_LOG_ROUND2.md`. A number an NPC or the Liber says aloud must be changed in the lang file too.
