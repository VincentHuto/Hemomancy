# Temperament transfusion

A Degree 3 Harbinger reclines in a Transfusion Chair and takes a studied creature's blood into their veins, and their
grown Temperament leans toward that creature's Tempers. It is the slow, lossy cousin of Molting: it moves points the
body already grew, loses some of them, and moves only a little a day. The design is
[superpowers/specs/2026-12-10-temperament-transfusion-design.md](superpowers/specs/2026-12-10-temperament-transfusion-design.md);
stage 1 (Degree 3) was built on 2026-12-10 and 2026-12-11 to
[superpowers/plans/2026-12-10-temperament-transfusion-stage1.md](superpowers/plans/2026-12-10-temperament-transfusion-stage1.md)
(uncommitted). The build ledger is `.superpowers/sdd/2026-12-10-temperament-transfusion/progress.md`. Mechanics and
numbers are also in the dated top section of [HEMOMANCY_REFERENCE.md](HEMOMANCY_REFERENCE.md).

## What it is

**The shift.** The donor's Tempers are its kind's blood profile, an even share each, as a kill reads it. Points come out
of every grown school the donor does not carry, in proportion to what each holds (a negative school gives nothing and
never goes lower), and land on the donor's schools. Of every point taken, 7 in 10 land and 3 in 10 are lost
(`TransfusionRules.KEPT` 0.70). Scars are borrowed, not grown: they are neither taken from nor added to. If nothing
outside the donor's schools is grown, nothing moves, no budget is spent, no Assimilating is laid, and the chair says so
before the line opens.

**The budget.** A day's allowance (24,000 ticks) is 5 points or 5% of all grown alignment, whichever is more
(`FLAT_ALLOWANCE`, `ALLOWANCE_SHARE`). What is left is kept as a share of the day's allowance (0 to 1) on the
temperament attachment (`BloodTemperament.transfusionShare`, saved as `transfusion_share` and `transfusion_stamp`) and
refills continuously, so a body whose total changes between sittings neither strands nor mints points, and an old save
reads full.

**The drip.** A full allowance is always a 50-second drip (`DRIP_TICKS` 1,000) of 500 mL (`FULL_ML`), one pulse every
20 ticks (`PULSE_TICKS`); each pulse moves its share at once, so an interrupted drip keeps what moved. Only fresh blood
drips. Standing up, a hit of 4 or more (`INTERRUPT_DAMAGE`), death, logging out, a broken or unloaded chair, a missing
cannula and the donor running out all end the line once.

**Assimilating.** When a drip that moved anything ends, the sitter is Assimilating for 6,000 ticks
(`ASSIMILATING_TICKS`, five minutes): no base blood regeneration, no coction refill to the Eukrasia floor, and the chair
will not open another line. Nothing cures it (no milk, no totem); only time or death ends it.

**The checks**, in order (`TransfusionRules.Refusal`, each with its own line): below Degree 3 (an Unstained player too),
dormant blood, Assimilating, no cannula, no donor, a donor whose kind carries no Temper, an unread kind (the player must
have examined it: `BloodResearch.knows`), a clotted donor, nothing to move, the day's allowance spent.

**The gates (TI-8).** A transfusion may take a school below a known memory's gate; that memory then refuses until the
school grows back. The chair's screen lists every known memory this sitting would put out of reach
(`TransfusionService.losingReach` on the sitting's preview, which the fresh blood on the stand caps) before the line
opens. The ruling says the full remaining budget; the two differ only when the bag holds less fresh blood than the
budget left, and which one the list should read is TI-19.

**The chair and the Drip Stand.** The Transfusion Chair is a Degree 3 Working craft on a lesser Working floor
(`cardinal_rite/working/transfusion_chair.json`: medium Insatiate Vellum, braziers a Sinew Cord and two Bones, the
frame fed 300 mL). It is a two-block station: the chair and a Drip Stand at the sitter's right hand (the generic filler
block). Hang a donor from the stand's hook, lay a Titration Cannula on the arm board, sit with an empty hand, and press
the screen's one button. Sneaking with an empty hand takes the bag down, then the cannula. The sitter rides an invisible
`TransfusionSeatEntity`, held square to the chair. Every operation is in `TransfusionChairBlockEntity` (`hang`, `fit`,
`take`, `sit`, `start`, `stop`, `vacate`); the slotless `TransfusionChairMenu` shows the per-viewer `TransfusionView`
(budget, fresh mL, refusal, flags) and one button. No payload was added.

**The screen** shows the donor and its Tempers (hidden for an unread kind), fresh and clotted millilitres, the budget,
the humoral compass now and after the remaining budget (`client/screen/HumoralCompass`, shared with the Scrying
Constitution tab), each school that gains or loses, the points lost, the memories that would fall out of reach, and the
button, which reads the refusal's own sentence when the chair would refuse.

**The donors.**
- *Vellum Transfusion Sac* (`vellum_transfusion_sac`): stitched Insatiate Vellum holding 500 mL of one kind. It is
  dead: its blood clots by `CoagulationRules` from the moment it was filled. It is filled from a creature kept in a
  placed Specimen Jar or Vat, which pays 5 Vigor per 100 mL (`DonorBloodRules.VIGOR_PER_100_ML`) and none at or under
  the draw floor. One kind a sac.
- *Engorged Tick* (`engorged_tick`): a Lantern Tick bred in a vat (the vat-born mark set by `SpecimenBrood.young`),
  knotted out of its vessel with a Sinew Cord, never a wild one. Used on a creature it bites (4 health) and drinks up to
  250 mL of its kind; at a vessel it draws on the kept creature for Vigor. It is alive: its blood never clots, but it
  eats 25 mL a day of what it carries, and a day after it runs dry it starves into a Chitinous Husk (in a carrier's
  inventory or on the stand's hook).
- Both carry the `hemomancy:transfusion_blood` component (kind, mL, stamp) and are `TransfusionDonor`s.

**Living tick tanks.** A captured ordinary tick grows in a vat and matures into a living tank after taking 500 mL outside the glass. Previously established Lantern Tick tanks remain usable. It keeps up to 800 mL fresh and consumes 50 mL each Minecraft day. A tick fed one species can fill a Vellum Transfusion Sac. Mixed blood is drawn by Absorption instead. The chair still receives a sac or a small Engorged Tick. See [Specimen husbandry](SPECIMEN_HUSBANDRY.md).

**The Hollowhind and the Hollowhart.** The Crimson Doe was renamed and remodelled (TI-9): one kind,
`hemomancy:hollowhind`, with a sex rolled evenly when it is first made and saved as `Hart`. The Hollowhind is slighter
and bears no antlers; the Hollowhart stands taller with a heavier neck and a rack of blood-crystal antlers. Both are
gaunt, not skeletal. One blood profile, one Bestiary entry, one spawn egg and one vat brood serve both; a kept hart is
named Hollowhart in jars, vats and their screens. It drops 0 to 1 **Hollow Hide** (Looting adds one), smoked into
**Insatiate Vellum**, which joins `c:leathers`.

**Lore.** The Hollowhind and Hollowhart rose from deer that were killed and drained of their blood, then raised by the
infection; the hollowness is the missing blood. Cured into vellum, the hide still wants that blood back, which is why
it takes blood and holds it as no other hide does. An engorged tick's skin stretches until it is almost clear, a bag of
blood on legs: an IV blood bag, in a gross way. The word "pale" is never used for the animal, its hide or its vellum
(the owner's ruling).

**Teaching.** The Liber page `temperament/pages/transfusion` (the 32nd core-loop page, opened at the Third Degree and
earlier by sitting in a chair) and the chair's craft page `the_hematic_order/pages/transfusion_chair`; the Alchemist's
`transfusion` lesson (D3, branches `donors` and `price`) after `constitution`; the 29th core-loop first,
`hemomancy/transfused` "Another's Lean", granted when the first pulse moves something; a line in the Living Bestiary's
blood block for a studied kind ("A transfusion leans toward: ...").

**Sounds.** `block.transfusion_chair.line_open`, `.drip` (once a pulse that moved blood) and `.line_close` (every way a
line ends), at the stand's cell.

## Where it lives

| Area | Code | Data and assets | Tests and review |
| --- | --- | --- | --- |
| Rules and service | `common/capability/player/harbinger/temperament/TransfusionRules` (every number, the shift, the budget, the refusals, the preview), `TransfusionService` (check, open, pulse, close, the session map `DRIPS`, `losingReach`, `budgetShare`); the budget on `BloodTemperament` | `message.hemomancy.transfusion.*` | `TransfusionRulesTest`; `TemperGuardrailTest`, `SessionStateRegistryTest` |
| Assimilating | `common/effect/AssimilatingEffect` (no cures); checks in `BloodVolumeEvents` (base regeneration) and `TemperEvents.settle` (coction) | `effect.hemomancy.assimilating`, `textures/mob_effect/assimilating.png` | `TransfusionGameTests` |
| The chair | `common/block/harbinger/functional/TransfusionChairBlock`, `common/tile/harbinger/functional/TransfusionChairBlockEntity`, `TransfusionView`, `common/menu/tile/functional/TransfusionChairMenu`, `common/entity/utility/TransfusionSeatEntity`, `common/event/TransfusionEvents` (the hard-hit interrupt) | `recipe/cardinal_rite/working/transfusion_chair.json`; model generator `tools/model_export/transfusion_chair.py` | `TransfusionGameTests`, `WorkingCraftRosterDataTest`, `StationMenuGuardrailTest` |
| The client | `client/screen/tile/functional/TransfusionChairScreen`, `client/screen/HumoralCompass`, `client/player/TransfusionChairPose` (last in `PlayerAnimationRegistry.THIRD_PERSON`), `client/render/world/TransfusionLineRenderer` (from `WorldEffectDispatcher`), `client/render/tile/harbinger/functional/TransfusionChairRenderer` | `screen.hemomancy.transfusion_chair.*` | `PlayerAnimationRegistryTest`; `transfusionReviewClient` (`runTransfusionReviewClient`, stills in `build/transfusion-client/screenshots/`) |
| Donors and materials | `common/item/harbinger/transfusion/` (`DonorBloodRules`, `TransfusionDonor`, `TransfusionBlood`, `VellumTransfusionSacItem`, `EngorgedTickItem`, `TransfusionMaterialItem`); the vessel branches in the Specimen Jar's and Vat's `useItemOn`, `SpecimenVessels.tetherTick` | `hemomancy:transfusion_blood`; recipes `vellum_transfusion_sac`, `titration_cannula`, `insatiate_vellum_from_smoking`; icon generator `tools/model_export/transfusion_items.py` | `DonorBloodRulesTest`, `TransfusionGameTests` |
| The Hollowhind | `common/entity/mob/animal/HollowhindEntity`, `client/render/entity/mob/animal/HollowhindRenderer`, `client/model/entity/mob/animal/HollowhindModel`, `HollowhindMesh`, `HollowhartMesh` | `blood_profiles/hollowhind.json`, `loot_table/entities/hollowhind.json`; generator `tools/model_export/hollow_deer.py` | `HollowDeerModelTest`, `hollowhindReviewClient` |
| Teaching | `LiberEntryDefinitions.TRANSFUSION`, `CoreLoopLessons` (the Alchemist's row), `HarbingerAdvancementGranter.ADV_TRANSFUSED`, `BestiaryBloodBlock` | Liber `temperament/pages/transfusion`, `the_hematic_order/pages/transfusion_chair`; `hemomancy.alchemist.craft.transfusion.*`; `advancement/hemomancy/transfused.json` | `CoreLoopTeachingGuardrailTest`, `CoreLoopLessonsTest`, `CoreLoopLessonNumbersTest`, `core_loop_validation` |
| GameTests | `src/gameTest/.../TransfusionGameTests` | `transfusion_validation` (template `empty`) | `./gradlew.bat runTransfusionGameTestServer` |

## Rulings that bind

- **TI-1 (B):** a transfusion may take its points from one Temper the player chooses, through the Exchange Cannula,
  from Degree 5, losing 50% instead of 30%. Without it the points come from every non-donor Temper in proportion.
  (Not built in stage 1.)
- **TI-2 (B), widened by TI-6:** at most 5 points of grown alignment a day (24,000 ticks), or 5% of total grown
  alignment where that is more.
- **TI-3 (B):** 30% of the points taken are lost; 70% land on the donor's Tempers.
- **TI-4 (A):** sleep plays no part. The drip runs awake, then the player is Assimilating for 5 minutes (no natural
  blood regeneration, no coction).
- **TI-6 (B):** the budget grows with the body; a full day's allowance stays a 50-second drip.
- **TI-7 (B):** the name is transfusion. "Infusion" stays the block craft's word.
- **TI-8 (A):** a transfusion may take a school below a known memory's gate, and the chair lists every known memory
  the full budget would put out of reach before the drip starts.
- **TI-9 (the owner's own answer, 2026-12-10):** the Crimson Doe is the Hollowhind (the female) and the Hollowhart (the
  male), two models and a slightly more gaunt look; "pale" is not used for them; Crimson Vellum is Insatiate Vellum.
- **The owner's lore notes (2026-12-10):** the animal was a deer killed, drained and raised by the infection, and its
  vellum yearns for the blood it lost; an engorged tick's skin is stretched almost clear, an IV blood bag in a gross
  way.

## Calls made without the owner

Every builder's ruling, each with its cost if wrong, is in the build ledger; all of them are listed here. Each is a
play row (TI-10 to TI-22) or waits on nothing.

The ones a player meets:

- One animal kind with a sex, not two mobs; either sex at even odds; the ids changed with the names, nothing migrated.
  The sex is rolled on the server only (`HollowhindEntity.rollSex`); a kept hart is named through
  `HollowhindEntity.isKeptHart` in `SpecimenJarData.getSpecimenName` (a brood's "born" line names the kind on purpose).
- The hart: 0.25 more width, a heavier neck with a throat ruff, a branching rack and 1.25 px more leg. "Gaunt, not
  skeletal" is a narrower barrel and neck, a tucked belly, a sunk flank cube, hide-covered rib ridges, hip, shoulder and
  spine points, and a drained, ashen hide. The spawn egg is ashen with dark-blood spots (0xC8BBA9 / 0x6E1E2A). The
  Bestiary title is "Hollowhind and Hollowhart".
- The hide is "Hollow Hide"; it is smoked (100 ticks) into Insatiate Vellum. `c:leathers` on 21.1.251 is read by no
  vanilla recipe (the book, item frame and leather armour name `minecraft:leather`), so vellum stands in only where
  another mod asks for the tag.
- A sac fill and a tick draw cost the kept creature 5 Vigor per 100 mL; a tick's bite costs a creature 4 health.
- The tick's stamp is when its load was last settled; it starves a day after it runs dry, and only while carried or
  hung.
- Assimilating is neutral (colour 0x8E3A4A) and has no cure; an Unstained player is refused as below Degree.
- The chair faces its placer; the stand is at the sitter's right; the cannula lies on the arm board; the line closes
  on a hit of 4 or more, or one that kills.
- The recipes: the sac is vellum over vellum over a Sinew Cord; the cannula hematic iron scrap over bone over vellum.
- The look of the chair, the stand, the bags, the two deer and the icons is generated by script (painted art is owed).
- The three sounds were edited from Game Audio Pro without the owner's pick.
- The advancement is "Another's Lean"; the Liber page's subtitle is "Leaning by another's blood".
- The hide, vellum and cannula carry a gray tooltip line (`TransfusionMaterialItem`). The cannula's says it is laid on
  a chair's arm board, as `message.hemomancy.transfusion.no_cannula` does.
- A sac drained part way keeps its fill stamp and loses fresh blood one for one; a fully clotted sac drains nothing. An
  empty sac carries no component and stacks to 16 again; a filled one stacks to 1. Its icon turns flushed above 1% of
  a full sac's fresh blood (two icons).
- A sac or a tick used on a jar or vat claims the click whatever is kept (an empty or dead vessel is told so); the
  Sinew Cord claims it only when a living Lantern Tick is kept. A dead or empty vessel and too little Vigor share the
  menagerie's `cannot_sample` line; the draw floor says `spent`. Taking a tick severs a brood pairing first; a
  preserved vessel refuses. The vat-born mark is set on every brood young.
- A tick's bite refuses a player, a dead creature, a kind with no blood profile, a creature on its draw cooldown, a
  tick holding another kind and a full tick, each with nothing changed. At a vessel it checks the kind before it draws.
  A plain creative-tab tick is empty and never starves until first filled or drained.
- A chair that faces south has its stand to the west; the stand's model rises above its one-block outline, so a block
  right over it cuts through the hook. `hang` takes any donor whose kind is set (a clotted sac too, refused later as
  clotted) and leaves a Creative player's. A tick that starves on the hook becomes a Chitinous Husk that stays hung.
  The chair checks the machine gate before every use. The chair block is a modelled block, strength 2.5/6, pickaxe.
- Unstained players are refused as below Degree; the day's budget below 0.0001 of an allowance counts as spent.
- The drip ends on the pulse that uses the allowance or the last fresh blood, so a full sitting ends at tick 1,000;
  it also ends when the sitter is dead or off the seat, the cannula or donor is gone, or a tick starves mid-drip. A
  pulse that moves fewer points than its share still spends its full share of budget and blood (TI-20).
- When a drip that moved anything ends, the sitter is told so (`message.hemomancy.transfusion.ended`); a hard hit says
  `interrupted`. A sitter who logs out is stood up before they are saved (a crash relog sits in a rebuilt seat until
  they use the chair, which adopts them, or stand). Using the chair while seated reopens the screen. Unloading or
  breaking a chair mid-drip closes the line.
- The first core-loop advancement is checked after every moving pulse (`grantIfNotDone`).
- The seat holds the sitter's body square to the chair and their look within 100 degrees of it, as a boat does, so the
  right arm stays on the arm board.
- The line's colour is plain blood eased halfway toward the average of the donor's Temper colours (a new tinted
  `BloodStreams.stream` overload); it runs from the drip chamber's port to `TransfusionChairPose.forearm` and sags
  0.06 plus 0.12 a block.
- The pose is model-only: the torso leans back 0.36 rad, legs at -1.24 rad, the right arm out on the board, the left on
  its rest, the head eased back; the seat is 0.32 above the floor. No first-person pose in this stage (TI-14).
- The screen is 300 by 232 (it fits a 720p window at GUI scale 3); clotted mL is the sac's held total less its fresh
  blood (a tick shows 0); rows under 0.05 are left out; an unread donor shows a hollow phial and no preview; the gate
  list reads this sitting's preview (TI-19). The compass's after point is a light square joined to the now point.
- The sac's vellum flushes toward red as it fills (`TransfusionChairRenderer.SAC_FLUSH` 0.35); a tick under 1% of full
  hangs as the slack model.
- The sounds play at the stand's cell on the block channel: the open at 0.8, the drip at 0.45 (pitch 0.9 to 1.1) on
  each pulse that moved blood, the close at 0.7 on every way a line ends.
- The Alchemist's lesson follows `constitution`; the Bestiary line is two keys (`bestiary.hemomancy.creature.transfusion`
  and `_none`); the Liber page's icon is the sac and it says a tick starves a day after it runs dry; the page opens on
  first sitting (`TransfusionChairBlockEntity.openScreen`).

The ones only a builder meets:

- The model generator reads the old doe rig kept as `tools/model_export/hollow_deer/source_rig.bbmodel` and repacks
  every face onto a fresh 128 by 64 atlas, so edits go in the generator, not the PNG.
- The Assimilating icon is drawn by `effect_icons.py`; the retired `conductive_mark` icon left that script's table.
- `CoreLoopLessonNumbersTest` also pins "fifty seconds" and "500 mL"; `HarbingerRecipeMapDefinitionsTest` pins 28
  crafting paths.
- `BloodAccountingGuardrailTest` allows the chair's one `drain(` call (it spends a donor bag, not a player).
- The review client's user is `TransfusionRev` (17 characters fail login); it sets out six chairs, and review clients
  were run on a hidden desktop through HutosLoader's `tools/quiet/run_hidden.py`.
- Two GameTests check less than they look: the base-regeneration check needs regeneration on in config (TI-21), and
  one test keeps the doe's name (TI-22).

## Open questions

The open rows are in [OPEN_QUESTIONS.md](OPEN_QUESTIONS.md): TI-19 (which budget the gate list reads) in section 1.2,
TI-5 (the later stages: the vat line, the Exchange Cannula, three lines) in section 3 and the play rows TI-10 to TI-22
in section 4.

## History

| Date | What happened | Where |
| --- | --- | --- |
| 2026-12-10 | Design written and read against the code; TI-1 to TI-4 and TI-6 to TI-9 ruled | [the spec](superpowers/specs/2026-12-10-temperament-transfusion-design.md) |
| 2026-12-10 to 12-11 | Stage 1 built: the rename and remodel, the rules, the budget and Assimilating, hide, vellum, sac and cannula, the Engorged Tick, the chair and stand, the sitting, the client, the teaching, sound and the review client | [the plan](superpowers/plans/2026-12-10-temperament-transfusion-stage1.md), `.superpowers/sdd/2026-12-10-temperament-transfusion/progress.md` |
