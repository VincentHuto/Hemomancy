# Temperament infusion: the infusion chair, cannulas and the vat line (design)

2026-12-10. Status: not built. The owner answered its four questions on 2026-12-11 (see "Rulings that bind" below);
the build is the remaining-work row TI-5 in [OPEN_QUESTIONS.md](../../OPEN_QUESTIONS.md). The ruled numbers are the
budget, the loss and the Exchange Cannula's degree and loss; every other number is a starting value for the builder.

## Why

A Harbinger's Temperament (the permanent alignment across the eight Tempers) only ever grows: casting shifts it toward
the cast's Tempers (`temperShiftOnManipUse`, 0.5) and a kill toward the creature's blood profile
(`BloodTemperamentEvents.determineTemperFromKill`, 1.0 times the class amount). The one way to reshape it is Molting
(`MoltingRules`), which needs an Apotheos at their own heart-node in the Gardens: Degree 8.

Since the humoral constitution (2026-12-01) the shape matters from Degree 3. It decides Eukrasia or Dyskrasia, which
three schools are dominant, and whether a paroxysm can start. So from D3 to D7 a player lives with a shape they cannot
steer, except by casting and killing more of what they want.

Temperament infusion fills that gap. It is the slow, deliberate, lossy cousin of Molting: a Harbinger reclines in an
infusion chair and takes a creature's blood into their veins, and their Temperament drifts toward that creature's
Tempers. It also gives the menagerie (jars, vats, `BloodResearch`) a reason to matter for character building: to lean
Flammeus you find, study and keep Flammeus creatures.

The idea came from the owner on 2026-12-10 (cannulas, infusions before Molting, the chair, ticks and Crimson Doe vellum
as blood bags, plumbing the vats into the chair); this design merges that with two reviews of it.

## Goals

- From Degree 3, let a Harbinger nudge their Temperament toward the Tempers of a creature they have studied.
- Keep Molting the only full reshape. An infusion moves a few points a day and loses a share of them.
- Make the donor a real creature: a kept specimen (through a vat line), or its blood carried in a sac or a tick.
- Make the time cost a real-time drip and a settling window afterwards, not a skipped night.
- Give the Crimson Doe a material with its own identity: vellum.

## Non-goals

- No change to Molting, the humoral constitution's rules, Temper (the spendable pools) or scars.
- No new source of blood volume. Infused blood is spent being taken in; it does not refill the player. Worn gourds
  already do that.
- No Temper fill. Drawing from creatures already fills Temper; an infusion only moves Temperament.
- No Unstained use. Infusion is Harbinger bloodcraft and needs active blood (`volume.isActive()`).
- No cannula fittings on Blood Gourds. Gourds already differ by rate and capacity; a fitting would be another number on
  the same item.

## Anti-goals (it fails if it does these, however well it works)

- **A stat farm.** An infusion never adds alignment. It moves points the player already grew, and loses some.
- **A second Molting.** No dial per Temper, no way to reach any shape in a few days. Big reshapes stay Molting's.
- **A blood battery.** Blood carried to the chair either clots like any dead container or is held by something alive
  that eats from it.
- **A second Somnolent Seat.** The infusion chair is not slept in and opens no Chamber visit.

## The design

### The shift

An infusion moves points of grown alignment from the player's other Tempers to the donor's Tempers.

- **The donor's Tempers** are its kind's blood profile (`BloodProfileData.profile(type, false).tempers()`), an even
  share each, exactly as a kill reads it. A kind with no profiled Tempers cannot be infused from.
- **The source.** The points come out of every grown Temper not in the donor's profile, in proportion to how much each
  holds (negative alignment counts as 0). If nothing outside the donor's Tempers is grown, nothing moves and the chair
  says so. Choosing the source Temper is the Exchange Cannula's work (D5, TI-1).
- **The loss.** Of the points taken, 70% land on the donor's Tempers; 30% are lost (TI-3). Molting loses 10%, so a
  large reshape is always cheaper by Molting, and an infusion is for small corrections.
- **The budget.** At most 5 points can be taken a day (24,000 ticks of game time), refilling continuously up to 5
  (TI-2). The budget is durable player state on the temperament attachment.
- **The pace.** While the drip runs, one point is taken every 200 ticks (10 seconds), so a full day's budget is a
  50-second drip. Each point moves as it drips: an interrupted infusion keeps what has already moved.
- **The blood.** Each point drips 100 mL of the donor's blood (500 mL for a full budget). Only fresh blood drips;
  clot does not.
- **Reading the blood.** The player must have examined the kind (`BloodResearch.knows`). You cannot steer by a humor
  you cannot read. This follows CL-12 (an unread draw gives half its Temper) but is stricter, because Temperament is
  permanent.
- **Scars** are borrowed, not grown: their alignment is neither taken nor added, as with Molting.

### Settling

When the drip ends (finished or interrupted after at least one point), the player is **Assimilating** for 6,000
ticks (5 minutes), a mob effect: their blood does not regenerate naturally and the constitution's coction is off (no
refill to the Eukrasia floor). They can do anything else. Another infusion can start only once Assimilating ends.
Death ends it. This is the time cost; the drip itself stays short.

Sleep plays no part (TI-4).

### The infusion chair and stand

- **Infusion Chair**: a reclined bloodwood and hematic-iron chair (a Working craft, `purpose: making`, Lesser
  Working floor, D3). The player sits with use and stays seated, awake, while the drip runs. Getting up, taking
  damage over a threshold, or the donor running dry ends the drip.
- **Drip Stand**: placed beside the chair (part of the same multiblock or a neighbour the chair finds). It holds one
  donor: a filled Vellum Infusion Sac or an Engorged Tick hung from its hook, or the end of an Anastomotic line.
- **The pose**: the arm on the chair's rest with the line taped in, in the third-person and first-person pose
  registries (a new `ArmPose` entry; a world-effect line from the stand to the arm drawn from `WorldEffectDispatcher`).
- A Titration Cannula must be fitted to the stand for any infusion.

### Cannulas

Three, each a different job, fitted to the stand:

| Cannula | Degree | What it does |
| --- | --- | --- |
| **Titration Cannula** | D3 | The ordinary infusion described above. Needed for any infusion. |
| **Anastomotic Cannula** | D4 | Runs a line from the stand to a Specimen Vat (below). |
| **Exchange Cannula** | D5 (TI-1) | The player chooses the one Temper the points come out of; 50% lost instead of 30%. |

The name "Titration" was last used by the retired Titration Bandolier; nothing current uses it.

### Donors

- **Vellum Infusion Sac** (D3): a stitched Crimson Doe vellum bladder holding 500 mL of one kind's blood. It is
  dead: its blood clots by `CoagulationRules` like any tank (fresh for five minutes after filling, then clotting), so it
  carries blood from a vessel to the chair and keeps nothing. It is filled from a placed Specimen Jar's or Vat's buffer
  (the kept creature's blood, its kind recorded on the sac). One kind a sac: a sac holding one kind refuses another.
- **Engorged Tick** (D3): a Lantern Tick bred in a vat (`SpecimenBrood`), never a wild one: the reference keeps the wild
  tick's value as an encounter, not a material. Used on a creature (wild or kept), it latches and drinks up to 250 mL,
  then carries that kind's blood alive: it never clots. The tick is its own keeper: it eats 25 mL a day of what it
  carries (its bite figure, `LanternTickRules`) and dies when empty. It is the field version of the vat line.
- **The vat line** (D4): an Anastomotic Cannula sutures the stand to one Specimen Vat (a joined vat counts as one
  vessel). The drip draws from the vat's buffer, which is the creature's Vigor, so an infusion costs the menagerie.
  The vat is a living vessel, so nothing clots on the way.
- **More than one vat** (a later stage, with the vat line): up to three lines on one stand, each vat's donor dripping in
  turn, one point each. There is no proportion dial; the mix is whatever creatures the player keeps.

### Crimson Doe vellum

- The Crimson Doe also drops 0 to 1 **Crimson Doe Hide** (looting adds one), cured into **Crimson Vellum** (the
  builder's default route: the smoker).
- Crimson Vellum joins `c:leathers`, so it stands in for leather in vanilla and other mods' recipes.
- Its own uses: the Vellum Infusion Sac, the cannulas' sheaths, and the Scriptorium (its vellum surface and the
  Palimpsest rite already use the word). Further uses (Living weapon grips, armour joints, membrane blocks) are left
  to a later pass.

### Teaching

- A Liber page "Infusion" with a Degree 3 floor in `LiberEntryDefinitions`, opened earlier by sitting in the chair
  (`LiberDiscoveryEvents`), and the Bestiary readout naming a studied kind's infusion Tempers.
- The Alchemist teaches it as a `CoreLoopLessons` row on their D3 constitution lesson: their clinical voice, and the
  infusion is a correction to the constitution they just taught.
- A core-loop first, "first infusion", in `HarbingerAdvancementGranter`'s "Core loop firsts" block (the count goes
  from 28 to 29), granted when the first point moves.

## Rules it keeps

- **Two verbs.** An infusion is a block use, not a verb; nothing claims Projection or Absorption.
- **Living blood.** The sac clots; the tick and the vat are alive and keep their blood by eating from it.
- **Temper never refuses.** The Temper pools are untouched.
- **Molting stays the reshape.** 5 points a day with 30% lost, against Molting's full reshape at 10%.
- **Payment.** No player blood is paid; the donor's blood is spent from its container.

## Where it would live

- Rules and service: `InfusionRules` (every number above) and `InfusionService` in
  `common/capability/player/harbinger/temperament/`, beside `MoltingRules` and `MoltingService`.
- The budget: on the temperament attachment, through `HemoCapabilityAccess`. The running drip is a session map cleared
  through `TransientServerStateEvents`.
- The chair, stand and cannulas: blocks in `common/block/`, the stand's block entity in `common/tile/harbinger/`, the
  Working craft in `recipe/cardinal_rite/working/`.
- The vat line: a suture through `BloodRoutingHelper`, its state a `ReservoirReadout.Link`.
- The sac: a tank read through `ReservoirBlood.settled`; the tick: a kept creature item like a filled jar.
- Tests: `InfusionRulesTest` (the shift, the loss, the budget, the source, scars untouched), and an
  `infusion_validation` GameTest suite with a real player in the chair.

## Rulings that bind

Answered by the owner on 2026-12-11; each took the recommended option.

- **TI-1 (B):** an infusion may take its points from one Temper the player chooses, through the Exchange Cannula, from
  Degree 5, losing 50% of them instead of 30%. Without it the points come from every non-donor Temper in proportion.
- **TI-2 (B):** infusions take at most 5 points of grown alignment a day (24,000 ticks).
- **TI-3 (B):** 30% of the points an infusion takes are lost; 70% land on the donor's Tempers.
- **TI-4 (A):** sleep plays no part. The drip runs awake, then the player is Assimilating for 5 minutes (no natural
  blood regeneration, no coction).

## Open questions

None open. Remaining work is TI-5 in [OPEN_QUESTIONS.md](../../OPEN_QUESTIONS.md), section 3.
