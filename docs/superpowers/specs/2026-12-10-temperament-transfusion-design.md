# Temperament transfusion: the transfusion chair, cannulas and the vat line (design)

2026-12-10. Status: not built. The owner answered its questions (TI-1 to TI-4, then TI-6 to TI-8 on 2026-12-10; see
"Rulings that bind" below); the build is the remaining-work row TI-5 in [OPEN_QUESTIONS.md](../../OPEN_QUESTIONS.md).
The ruled numbers are the budget, the loss and the Exchange Cannula's degree and loss; every other number is a
starting value for the builder.

The design was called "Temperament infusion" until TI-7 renamed it on 2026-12-10: "infusion" already names the block
craft by Projection (the JEI category "Blood Infusion") and an Unstained drink.

Checked against the code on 2026-12-10 (see "Code check" below): two statements about the vats were corrected in
place and are marked; the rest are builder's notes.

## Why

A Harbinger's Temperament (the permanent alignment across the eight Tempers) only ever grows: casting shifts it toward
the cast's Tempers (`temperShiftOnManipUse`, 0.5) and a kill toward the creature's blood profile
(`BloodTemperamentEvents.determineTemperFromKill`, 1.0 times the class amount). The one way to reshape it is Molting
(`MoltingRules`), which needs an Apotheos at their own heart-node in the Gardens: Degree 8.

Since the humoral constitution (2026-12-01) the shape matters from Degree 3. It decides Eukrasia or Dyskrasia, which
three schools are dominant, and whether a paroxysm can start. So from D3 to D7 a player lives with a shape they cannot
steer, except by casting and killing more of what they want.

Temperament transfusion fills that gap. It is the slow, deliberate, lossy cousin of Molting: a Harbinger reclines in a
transfusion chair and takes a creature's blood into their veins, and their Temperament drifts toward that creature's
Tempers. It also gives the menagerie (jars, vats, `BloodResearch`) a reason to matter for character building: to lean
Flammeus you find, study and keep Flammeus creatures.

The idea came from the owner on 2026-12-10 (cannulas, infusions before Molting, the chair, ticks and Crimson Doe vellum
as blood bags, plumbing the vats into the chair); this design merges that with two reviews of it.

## Goals

- From Degree 3, let a Harbinger nudge their Temperament toward the Tempers of a creature they have studied.
- Keep Molting the only full reshape. A transfusion moves a small share a day and loses part of it.
- Make the donor a real creature: a kept specimen (through a vat line), or its blood carried in a sac or a tick.
- Make the time cost a real-time drip and a settling window afterwards, not a skipped night.
- Give the Hollowhind and Hollowhart (the Crimson Doe until TI-9) a material with its own identity: Insatiate Vellum.

## Non-goals

- No change to Molting, the humoral constitution's rules, Temper (the spendable pools) or scars.
- No new source of blood volume. Transfused blood is spent being taken in; it does not refill the player. Worn gourds
  already do that.
- No Temper fill. Drawing from creatures already fills Temper; a transfusion only moves Temperament.
- No Unstained use. Transfusion is Harbinger bloodcraft and needs active blood (`volume.isActive()`).
- No cannula fittings on Blood Gourds. Gourds already differ by rate and capacity; a fitting would be another number on
  the same item.
- No change to vial injection or its Transfusion Saturation lockout. The chair neither lays nor is blocked by that
  effect *(builder's call)*.

## Anti-goals (it fails if it does these, however well it works)

- **A stat farm.** A transfusion never adds alignment. It moves points the player already grew, and loses some.
- **A second Molting.** No dial per Temper, no way to reach any shape in a few days. Big reshapes stay Molting's.
- **A blood battery.** Blood carried to the chair either clots like any dead container or is held by something alive
  that eats from it.
- **A second Somnolent Seat.** The transfusion chair is not slept in and opens no Chamber visit.
- **A cure.** Dyskrasia is not a fault (the ruling of 2026-12-01). The chair serves a player deepening a crisis as
  well as one levelling out, and no text calls an unbalanced body sick.

## The design

### The shift

A transfusion moves points of grown alignment from the player's other Tempers to the donor's Tempers.

- **The donor's Tempers** are its kind's blood profile (`BloodProfileData.profile(type, false).tempers()`), an even
  share each, exactly as a kill reads it. A kind with no profiled Tempers cannot be transfused from.
- **The source.** The points come out of every grown Temper not in the donor's profile, in proportion to how much each
  holds (negative alignment counts as 0). If nothing outside the donor's Tempers is grown, nothing moves and the chair
  says so. Choosing the source Temper is the Exchange Cannula's work (D5, TI-1).
- **Gates (TI-8).** A transfusion may take a school below the alignment a known memory needs; that memory then
  refuses until the school is grown back. Before the drip starts, the chair lists every known memory the full budget
  would put out of reach.
- **The loss.** Of the points taken, 70% land on the donor's Tempers; 30% are lost (TI-3). Molting loses 10%, so a
  large reshape is always cheaper by Molting, and a transfusion is for corrections.
- **The budget (TI-2, TI-6).** A day's allowance (24,000 ticks of game time) is 5 points or 5% of total grown
  alignment, whichever is more: 5 up to 100 points, 10 at 200, 20 at 400. It refills continuously up to the
  allowance. The budget is durable player state on the temperament attachment.
- **The pace.** A full day's allowance is always a 50-second drip (1,000 ticks), whatever its size; the points move
  evenly through it (one every 200 ticks at an allowance of 5). Each point moves as it drips: an interrupted
  transfusion keeps what has already moved.
- **The blood.** A full day's allowance is always 500 mL of the donor's blood, so a point costs 100 mL at an
  allowance of 5 and less on a larger body *(builder's call, from TI-6: a full sac stays a full day)*. Only fresh
  blood drips; clot does not.
- **Reading the blood.** The player must have examined the kind (`BloodResearch.knows`). You cannot steer by a humor
  you cannot read. This follows CL-12 (an unread draw gives half its Temper) but is stricter, because Temperament is
  permanent.
- **Scars** are borrowed, not grown: their alignment is neither taken nor added, as with Molting.

### Settling

When the drip ends (finished or interrupted after at least one point), the player is **Assimilating** for 6,000
ticks (5 minutes), a mob effect: their blood does not regenerate naturally and the constitution's coction is off (no
refill to the Eukrasia floor). They can do anything else. Another transfusion can start only once Assimilating ends.
Death ends it. This is the time cost; the drip itself stays short.

Sleep plays no part (TI-4).

### The transfusion chair and stand

- **Transfusion Chair**: a reclined bloodwood and hematic-iron chair (a Working craft, `purpose: making`, Lesser
  Working floor, D3). The player sits with use and stays seated, awake, while the drip runs. Getting up, taking
  damage over a threshold, or the donor running dry ends the drip.
- **Drip Stand**: placed beside the chair (part of the same multiblock or a neighbour the chair finds). It holds one
  donor: a filled Vellum Transfusion Sac or an Engorged Tick hung from its hook, or the end of an Anastomotic line.
- **The pose**: the arm on the chair's rest with the line taped in, in the third-person and first-person pose
  registries (a new `ArmPose` entry; a world-effect line from the stand to the arm drawn from `WorldEffectDispatcher`).
- **The screen**: seated, the player sees the donor, the compass now and after the full budget, what each school
  gains and loses, and the list of known memories the full budget would put out of reach (TI-8), then starts the
  drip. With the Exchange Cannula fitted it is also where the source Temper is chosen.
- A Titration Cannula must be fitted to the stand for any transfusion.

### Cannulas

Three, each a different job, fitted to the stand:

| Cannula | Degree | What it does |
| --- | --- | --- |
| **Titration Cannula** | D3 | The ordinary transfusion described above. Needed for any transfusion. |
| **Anastomotic Cannula** | D4 | Runs a line from the stand to a Specimen Vat (below). |
| **Exchange Cannula** | D5 (TI-1) | The player chooses the one Temper the points come out of; 50% lost instead of 30%. |

The name "Titration" was last used by the retired Titration Bandolier; nothing current uses it.

### Donors

- **Vellum Transfusion Sac** (D3): a stitched Insatiate Vellum bladder holding 500 mL of one kind's blood. It is
  dead: its blood clots by `CoagulationRules` like any tank (fresh for five minutes after filling, then clotting), so it
  carries blood from a vessel to the chair and keeps nothing. It is filled from the creature kept in a placed Specimen
  Jar or Vat, its kind recorded on the sac, and the filling costs that creature Vigor *(code check: the text said "from
  the vessel's buffer"; the buffer is the keeper's own blood, see below)*. One kind a sac: a sac holding one kind
  refuses another.
- **Engorged Tick** (D3): a Lantern Tick bred in a vat (`SpecimenBrood`), never a wild one: the reference keeps the wild
  tick's value as an encounter, not a material. Used on a creature (wild or kept), it latches and drinks up to 250 mL,
  then carries that kind's blood alive: it never clots. The tick is its own keeper: it eats 25 mL a day of what it
  carries (its bite figure, `LanternTickRules`) and dies when empty. It is the field version of the vat line.
- **The vat line** (D4): an Anastomotic Cannula sutures the stand to one Specimen Vat (a joined vat counts as one
  vessel). The drip draws on the kept creature and costs it Vigor, so a transfusion costs the menagerie *(code check:
  the text said the drip "draws from the vat's buffer, which is the creature's Vigor"; they are two things, see
  below)*. The vat is a living vessel, so nothing clots on the way.
- **More than one vat** (a later stage, with the vat line): up to three lines on one stand, each vat's donor dripping in
  turn, one point each. There is no proportion dial; the mix is whatever creatures the player keeps.

### The Hollowhind, the Hollowhart and Insatiate Vellum

- **The rename (TI-9).** The Crimson Doe becomes two animals of one kind: the **Hollowhind** (the female) and the
  **Hollowhart** (the male), each with its own model, both a little more gaunt than the doe is today. It stays one
  entity kind with a sex, so one blood profile, one Bestiary entry and one vat brood serve both *(builder's call)*.
- It also drops 0 to 1 **Hollow Hide** (looting adds one; the name is a builder's call), cured into **Insatiate
  Vellum** (the builder's default route: the smoker).
- Insatiate Vellum joins `c:leathers`, so it stands in for leather in vanilla and other mods' recipes.
- Its own uses: the Vellum Transfusion Sac, the cannulas' sheaths, and the Scriptorium (its vellum surface and the
  Palimpsest rite already use the word). Further uses (Living weapon grips, armour joints, membrane blocks) are left
  to a later pass.

### Lore and look (the owner's notes, 2026-12-10)

- **The hide wants its blood back.** The Hollowhind and Hollowhart rise from deer that were killed and drained of
  their blood, then reanimated by the fungal infection. The hollowness is the blood that is missing. Cured into
  vellum, the hide still yearns to be perfused with the blood it was drained of, which is why the vellum is called
  insatiate. That is why it takes blood and holds it as no other hide does, and why the sac is made of it.
  - The word "pale" is not used for the animal, its hide or its vellum, anywhere (the owner's ruling; it is also the
    Unstained's word). Say hollow, drained or bloodless.
  - Look *(builder's call)*: both animals are gaunt, not skeletal: a narrow barrel and neck, the belly tucked up,
    the flank sunk, hip and shoulder points and more rib showing, the hide drawn and bloodless. The Hollowhind is
    slighter and bears no antlers; the Hollowhart stands taller at the shoulder with a heavier neck and a rack of
    blood-crystal antlers.
  - Look *(builder's call)*: the hide, the vellum and an empty sac are drained and bloodless; a filled sac flushes
    through, deepest where the blood sits, and loses its colour again as it empties or clots.
- **An engorged tick is a blood bag.** As a tick fills, its skin stretches until it is almost transparent, like clear
  plastic, with the blood showing through. It is meant to read as an IV blood bag, in a gross way.
  - Look *(builder's call)*: an empty tick is small, slack and opaque; a full one is taut and translucent, the legs
    and head small against the bag of its body. On the Drip Stand it hangs from the hook by its mouthparts with the
    abdomen down, the line leaving from the bag, and the blood level in it falls as the drip runs.

Both notes are carried by the item looks, the hung bags on the stand, the tooltips, the Liber page, the Alchemist's
lesson and the two Bestiary entries.

### Teaching

- A Liber page "Transfusion" with a Degree 3 floor in `LiberEntryDefinitions`, opened earlier by sitting in the chair
  (`LiberDiscoveryEvents`), and the Bestiary readout naming a studied kind's transfusion Tempers.
- The Alchemist teaches it as a `CoreLoopLessons` row on their D3 constitution lesson: their clinical voice, and the
  transfusion is how the constitution they just taught is steered, either way.
- A core-loop first, "first transfusion", in `HarbingerAdvancementGranter`'s "Core loop firsts" block (the count goes
  from 28 to 29), granted when the first point moves.

## Rules it keeps

- **Two verbs.** A transfusion is a block use, not a verb; nothing claims Projection or Absorption.
- **Living blood.** The sac clots; the tick and the vat are alive and keep their blood by eating from it.
- **Temper never refuses.** The Temper pools are untouched.
- **Molting stays the reshape.** At most a twentieth of the body a day with 30% lost, against Molting's full reshape
  at 10%.
- **Payment.** No player blood is paid; the donor's blood is spent from its container.

## Where it would live

- Rules and service: `TransfusionRules` (every number above) and `TransfusionService` in
  `common/capability/player/harbinger/temperament/`, beside `MoltingRules` and `MoltingService`.
- The budget: on the temperament attachment, through `HemoCapabilityAccess`. The running drip is a session map cleared
  through `TransientServerStateEvents`.
- The chair, stand and cannulas: blocks in `common/block/`, the stand's block entity in `common/tile/harbinger/`, the
  Working craft in `recipe/cardinal_rite/working/`.
- The vat line: a link kept beside the sutures in `BloodRoutingSavedData` (see the code check), its state a
  `ReservoirReadout.Link`.
- The sac: an item whose clot is stamped as a flask's is (see the code check); the tick: a kept creature item like a
  filled jar.
- Tests: `TransfusionRulesTest` (the shift, the loss, the budget at 100, 200 and 400 points, the source, the gate
  list, scars untouched), and a `transfusion_validation` GameTest suite with a real player in the chair.

## Code check (2026-12-10)

The design was read against the code before any plan. Nothing here changes a ruling.

### Corrected in the text above

1. **A vessel's buffer is not the creature's blood.** A jar's or vat's buffer (200 mL, or 800 mL a vat) is the
   keeper's own anonymous blood, projected or sutured in; the creature eats it for Vigor (`VatVigorRules`,
   `mlPerVigor`). The creature's kind lives only in `KeptSpecimen`, and what a draw or a sample spends is Vigor
   (a vial 5, a syringe 3, a held draw 2 a pull, none at or under 10). So filling a sac and running the vat line both
   draw on the creature and cost Vigor. Starting value: 5 Vigor per 100 mL, so 25 for a full sac or a full day's
   drip, and none at or under the draw floor.
2. **The vat line is a new kind of link.** A suture today binds a block to a player, who feeds it
   (`DirectBloodLinkData` in `BloodRoutingSavedData`, owner, NEARBY or FANE). Nothing links one block to another's
   kept creature. The stand-to-vat line needs its own link record beside it; it can still report a
   `ReservoirReadout.Link` and ask `BloodDrawRights.mayDraw` on the vessel.

### Builder's notes

- **The budget's storage.** The allowance changes as the body grows and as a transfusion loses points. Keep what is
  left as a share of the day's allowance (0 to 1), not as points, so a changed total never strands or mints points.
- **The gate list.** A memory's gate is checked against effective alignment (grown plus scar,
  `BloodManipulation`'s `alignLevel` checks). The list is every known memory whose gate the school would fall under
  after the full remaining budget, worked out by the pure rules class so the screen and the tests agree.
- **The sac is an item.** `ReservoirBlood.settled` reads block entities. An item's clot is stamped with the existing
  `BOTTLED_AT` component and aged by `CoagulationRules`, as the Bloody Flask is; the kind is a new data component
  (`registerComponentType`). A vial stores its kind in custom data and has no volume, so it is not the model.
- **The seat.** The Somnolent Seat seats the player by vanilla sleep (`isBed`); do not copy it. The Covenant Throne
  rides a seat entity (`CovenantThroneSeatEntity`), which is the awake pattern. The seated third-person pose joins
  `PlayerAnimationRegistry.THIRD_PERSON` beside the warp chair (`ArmPose` is the weapon arts' pose type).
- **The screen** is a slotless menu in the Specimen Vessel's pattern. Operations stay in the block entity
  (`StationMenuGuardrailTest`); menu buttons carry the choices, so no new payload.
- **Assimilating.** Natural regeneration is the multiplier `BloodRegenRules.multiplier` read in `BloodVolumeEvents`;
  coction is applied in `TemperEvents.settle` from `HumoralConstitution`. Both gain one check of the effect.
- **The tick.** The Lantern Tick is jar-capturable and breeds in vats (`SpecimenBrood.breeds` refuses only the undead
  and the polyp). Its wild bite is 25 mL every 160 ticks; "25 mL a day" borrows the figure, not the pace. It holds
  250 mL, half a day's allowance.
- **The Hollowhind** (the Crimson Doe in the code until the rename) is a `PathfinderMob`, not an `Animal`: it does not breed in the wild and has no young form. It breeds in
  vats (300 mL a birth). Hide comes from hunting or from a released brood.
- **`c:leathers`.** Confirm which vanilla recipes read the tag on 21.1.251; where one names the leather item, vellum
  will not stand in.
- **The Working craft** is one more entry in `WorkingCraftRosterDataTest` (18 today; `docs/CARDINAL_RITES.md` says
  nineteen, so check which is right first). The chair is not in `StationUpgradeCatalog`.
- **The lesson.** The Alchemist has six `CoreLoopLessons` rows today, `constitution` among them; transfusion is a
  seventh.
- **The word.** "Transfusion" already appears in the Transfusion Saturation and Ferric Transfusion effects and
  Seraphae's Transfusion Thread. None is a station or a Liber page, and the vial's lockout is a smaller act of the
  same kind.
- **"Only ever grows"** has two small exceptions today: banishing a Will takes 3 points from its school, and the Rite
  of Sanguine Attunement zeroes all eight at Degree 2.
- **Donors.** 131 of the 205 blood profiles name one to three Tempers; 74 name none and cannot be transfused from.

## Rulings that bind

TI-1 to TI-4 were answered by the owner in the design's first session (recorded there as 2026-12-11); each took the
recommended option. TI-6 to TI-8 were answered on 2026-12-10 after the code check.

- **TI-1 (B):** a transfusion may take its points from one Temper the player chooses, through the Exchange Cannula,
  from Degree 5, losing 50% of them instead of 30%. Without it the points come from every non-donor Temper in
  proportion.
- **TI-2 (B), widened by TI-6:** transfusions take at most 5 points of grown alignment a day (24,000 ticks), or 5% of
  total grown alignment where that is more.
- **TI-3 (B):** 30% of the points a transfusion takes are lost; 70% land on the donor's Tempers.
- **TI-4 (A):** sleep plays no part. The drip runs awake, then the player is Assimilating for 5 minutes (no natural
  blood regeneration, no coction).
- **TI-6 (B, the builder's pick at the owner's word):** the budget grows with the body, as under TI-2 above; a full
  day's allowance stays a 50-second drip. The reason: alignment is uncapped, a cast adds 0.5 and a kill 1, so a flat
  5 is ten casts' worth on a mature body.
- **TI-7 (B):** the name is transfusion: Temperament transfusion, the Transfusion Chair, the Vellum Transfusion Sac.
  "Infusion" stays the block craft's word.
- **TI-8 (A):** a transfusion may take a school below a known memory's gate, and the chair lists every known memory
  the full budget would put out of reach before the drip starts.
- **TI-9 (the owner's own answer, 2026-12-10):** the Crimson Doe is renamed the Hollowhind (the female) and the
  Hollowhart (the male), with two separate models and a slightly more gaunt look. The word "pale" is avoided for
  them. Crimson Vellum is Insatiate Vellum.
- **The owner's lore notes (2026-12-10):** the animal was a deer killed and drained of its blood and raised by the
  fungal infection, and its vellum yearns to be perfused with the blood it lost; a tick engorged enough has skin so
  stretched it is almost a transparent plastic, meant to resemble an IV blood bag in a gross way.

## Open questions

None open. Remaining work is TI-5 in [OPEN_QUESTIONS.md](../../OPEN_QUESTIONS.md),
section 3.
