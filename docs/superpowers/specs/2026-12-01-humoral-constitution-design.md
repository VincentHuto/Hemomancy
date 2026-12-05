# Humoral constitution: Eukrasia and Dyskrasia (design)

2026-12-01. Status: built 2026-12-01 (uncommitted); plan `superpowers/plans/2026-12-01-humoral-constitution.md`. This is the first of four humoral-doctrine projects (below); it carries the
teaching the mechanic needs on the day it lands.

## Why

The eight Tempers (Animus, Flammeus, Lux, Ferric, Mortem, Congeatio, Tenebris, Ductilis) read as an arbitrary
fire/ice/light/dark wheel next to a mod about living blood. Galenic humoral theory already lives in the mod's own words
(Temper, Temperament) and fits its clinical, pre-modern tone. The owner wants the eight Tempers grounded in that
doctrine, and wants a player's alignment to visibly change what kind of body they are becoming: a balanced body that
is steady, or an unbalanced one that is volatile.

The four projects, in order:

1. **This one:** the constitution mechanic (compass, coction, crisis, paroxysm), its display and its teaching.
2. The doctrine text: Liber, `LORE_REFERENCE`, NPC lines beyond the few this project needs.
3. School reframes: each school's look and description pulled toward its humor.
4. New content: Lux's missing Magister memory, Osseous Bloom to Ferric, the eight adjacent-school reactions.

## Goals

- Read every Harbinger's grown alignment as a point on a humoral compass, and name it.
- Give a balanced body (Eukrasia) a steady, forgiving way to play, and an unbalanced body (Dyskrasia) a volatile,
  bursting way to play. Neither is better; both are mastery.
- Make the doctrine visible: the Scrying Temper tab shows the compass, a paroxysm is felt and seen.
- Teach it at D3, beside the Staff Cradle and scars.

## Non-goals

- No renamed Tempers, enzymes, ids, packages or registry entries. The doctrine is a reading laid over them.
- No change to Temper capacity, alignment gates, the damage multiplier against opposing targets, the Cradle, scars'
  own rules or Molting.
- No new player attachment and no stored constitution.
- Projects 2 to 4 above.

## Anti-goals (it fails if it does these, however well it works)

- **Punishing Dyskrasia.** No vulnerabilities, no hidden penalties, no extra damage taken from the opposite school.
  The owner's ruling: an unbalanced body plays differently, it is not worse.
- **A survival meter.** No humoral upkeep through food, weather, temperature or chores, and no new HUD meter.
- **Pressure to spread evenly.** Balance must never mean "a little of every school", which would fight the alignment
  gates (up to 75), the opposing-target damage curve and the Cradle's single active Temper.
- **Refusal.** Temper never refuses. A vented pool runs dry under the normal dry rule.

## Owner rulings (this conversation)

- Keep the eight names; the humoral classification is doctrine over them.
- The mapping keeps the existing `EnumBloodTemper.opposite()` pairs: Animus is Sanguine (hot and wet), Lux Choleric
  (hot and dry), Mortem Melancholic (cold and dry), Tenebris Phlegmatic (cold and wet), Flammeus Calidum (hot),
  Congeatio Frigidum (cold), Ductilis Humidum (wet), Ferric Siccum (dry).
- Balance is measured on the compass: opposites cancel. Deep Flammeus plus deep Congeatio is balanced; an even spread
  over all eight is balanced too.
- Dyskrasia is a volatile, aggressive playstyle, not a punishment; Eukrasia is safer and steadier.
- The paroxysm fires on its own; the player's control is whether they let the pool fill.
- Saints are read from their Canon Memory at the same 2:1 that casting grows (computed, not authored). That puts one
  Saint in each humor's quadrant; their labels stay as computed (Hemorath runs hot, not wet).
- Built as derived rules over existing data; nothing stored.
- Nothing applies before Degree 3, when the teaching arrives; maturity still ramps it after that.

## Approaches

1. **Derived, never stored (chosen).** A pure rules class computes the compass point from alignment whenever asked;
   the effects plug into the existing Temper, school-state and casting paths; the paroxysm is a status effect plus a
   session map. Alignment and scar alignment already sync to the owner's client, so the client computes the same
   reading with the same pure class.
2. **A stored constitution attachment.** Rejected: it duplicates alignment and can drift from it; the project rule is
   that derived state is not saved.
3. **A datapack doctrine** (compass positions, bands and modifiers in JSON). Rejected: the positions are fixed by the
   doctrine, and every other Temper number lives in a rules class.

## The design

Every number below is provisional and lives in one rules class. Calls marked *(builder's call)* were made in writing
this up, not by the owner.

### 1. The compass

Each Temper is a unit vector. X is hot (+) to cold (-); Y is wet (+) to dry (-).

| Temper | Humor or quality | Angle |
|---|---|---|
| Flammeus | Calidum (hot) | 0° |
| Animus | Sanguine (hot, wet) | 45° |
| Ductilis | Humidum (wet) | 90° |
| Tenebris | Phlegmatic (cold, wet) | 135° |
| Congeatio | Frigidum (cold) | 180° |
| Mortem | Melancholic (cold, dry) | -135° |
| Ferric | Siccum (dry) | -90° |
| Lux | Choleric (hot, dry) | -45° |

**Weights.** Each school's weight is its grown alignment (`IBloodTemperament.getBaseAlignment`, negatives as 0),
plus a scar pull: `0.05 x (that school's scar alignment) x (total grown alignment)`. Scar alignment is the borrowed
alignment active scars already lend (`setTransientAlignments`; a cerebral scar lends its tier, a fungal scar 1), so a
tier-3 scar pulls like 15% of the player's total. The borrowed points alone (1 to 3) would barely move the point.

**Point.** `p = sum(weight x vector) / sum(weight)`; zero when no weight. **Imbalance** `r = |p|`, 0 to 1.
**Direction** is the angle of `p`.

**The D3 gate (owner ruling).** No effect below applies before Degree 3 (`ProgressionGates.hasDegree(player, 3)`),
the Degree that brings the Staff Cradle, scars and this page of the Liber. Alignment piles into one school early
(undead kills all feed Mortem), so without the gate a D1 player could be in full crisis before anything explains it.
Before D3 the Scrying tab still draws the compass and the point, marked as not yet settled, with no band effects
listed.

**Maturity.** `m = min(1, total grown alignment / 100)`. Every effect below is multiplied by `m`, so a player just
through the Rite of Sanguine Attunement (which zeroes alignment) feels almost nothing.

### 2. Bands

| Imbalance | Band | Strength |
|---|---|---|
| 0 to 0.35 | Eukrasia | coction `m x clamp((0.35 - r) / 0.20, 0, 1)`: full to 0.15, gone at 0.35 |
| 0.35 to 0.55 | Leaning | nothing; the humor is named only |
| 0.55 to 1 | Dyskrasia | crisis `m x clamp((r - 0.55) / 0.30, 0, 1)`: none at 0.55, full from 0.85 |

Reference readings, at equal alignment unless stated: one school alone 1.0; Flammeus and Lux 0.92; Flammeus and Ferric
0.71; an opposed pair, or all eight even, 0.

### 3. Names

- The quadrant gives the humor: Sanguine (hot, wet), Choleric (hot, dry), Melancholic (cold, dry), Phlegmatic (cold,
  wet).
- A point not within 15° of its quadrant's diagonal adds the quality whose axis it is nearer: "running hot", "running
  wet", "running cold", "running dry".
- A point within 2° of an axis (a pure single-quality build) takes the quality's name alone: Calidum, Humidum,
  Frigidum, Siccum.
- In Dyskrasia the humor is called a crisis.
- Examples: "Eukrasia"; "Leaning: Sanguine, running hot"; "Dyskrasia: Phlegmatic crisis, running cold";
  "Dyskrasia: Calidum crisis".
- Below `r` 0.02 there is no direction and no humor name.

### 4. Coction (Eukrasia)

At coction strength `c` (0 to 1):

- **Self-refill to a floor.** Every school the player has grown alignment in (at least 1) refills on its own toward
  a floor of `0.25 x cap x c`, at 0.15 a second while below it, and never above it *(builder's call: schools with no
  alignment get nothing, so a balanced player is not handed Temper, and HUD vials, in schools they have never fed)*. It runs in the existing once-a-second settle
  (`TemperEvents.settle`) beside the scar floor; where both apply, the higher floor and the faster rate win (they do
  not add). Above the floor, Temper still has to be fed (creatures, catalysts, meals, Wills and the other sources).
- **Cheaper dry casting.** The dry multipliers ease linearly with `c`: a dry cast from 1.25x blood and 0.90x strength
  toward 1.10x and 0.95x; a dry Sculpting from 1.50x and 0.75x toward 1.25x and 0.85x. `TemperRules` takes the
  coction strength; the charge records it when planned.
- **School states on the player fade faster.** A school state laid on the player by a non-player lasts
  `1 - 0.25 x c` of its duration *(builder's call: states the player lays on themselves, such as Veiled, and states
  laid by other players are untouched, so a buff is never shortened and PvP stays as it is)*.

A balanced player also tends to carry opposed schools, which feed the existing opposite-school bursts
(`SchoolReactionRules`). That is their combo game; this project adds nothing to it.

### 5. Crisis (Dyskrasia) and the paroxysm

At crisis strength `k` (0 to 1):

- **Dominant schools** are the three Tempers whose angles are nearest the point's direction. Only they are affected.
- **Fills faster.** Every fill of a dominant school (`TemperCharge.fillFrom*`) adds `1 + 0.5 x k` times the amount,
  still to the cap.
- **Burns faster.** A dominant school's charge costs `1 + 0.25 x k` times, after the scar reduction.
- **No coction.** A crisis body has no self-refill floor; it runs dry under the normal dry rule.
- **Paroxysm.** The first cast or pulse of a dominant-school effect, settled TEMPERED while that school's pool is full
  (at least `cap - 0.5`), sets it off, provided at least 600 ticks (30 s) have passed since the last one began:
  - It lasts 160 ticks (8 s), shown as a `hemomancy:paroxysm` status effect.
  - Dominant-school effects work at `1 + 0.3 x k` strength (through the charge's strength, the same place the dry
    rule applies it).
  - Every school state they lay lasts 50% longer, and a stacking state (Pressure, Rime, Disrupted;
    `SchoolStateRules.stacks`) also takes one more level, still held to its cap *(builder's call: five of the eight
    states do not stack, so "one level deeper" alone would leave a Choleric crisis with nothing; the duration is the
    share every humor gets. Pressure today always adds exactly one level, so it needs to honour the levels asked)*.
  - Dominant-school charges burn no Temper and count as TEMPERED even when that school's own pool is empty: normal
    blood, `1 + 0.3 x k` strength *(builder's call: one full pool opens the paroxysm for all three dominant schools)*.
  - Strength and the longer, deeper states apply only to non-player targets, so PvP is unchanged.
  - When it ends, every dominant school's pool **vents to zero**. The player fights dry until they refill.
  - Death ends it without a vent. Logging out ends it and vents then *(builder's call: so a relog is not a way to
    keep a full pool)*.
  - Its state (dominant schools and `k` taken at the trigger, the end tick, the last start) is a UUID session map
    registered with `TransientServerStateEvents`, since it outlives no session; the status effect is the visible face.
- Because the trigger waits for a cast, filling up while travelling wastes nothing.

### 6. The Saints' readings

Each Saint reads as their Canon Memory: primary Temper at full weight, secondary at half.

| Saint | Canon Memory (primary, secondary) | Imbalance | Reading |
|---|---|---|---|
| Hemorath | Crimson Tithe (Animus, Ferric) | 0.49 | Leaning: Sanguine, running hot |
| Seraphae | Unclosing Eye (Lux, Ductilis) | 0.49 | Leaning: Choleric, running hot |
| Putriciel | Bloom of Rot (Mortem, Flammeus) | 0.49 | Leaning: Melancholic, running dry |
| Velorum | Endless Hour (Congeatio, Tenebris) | 0.93 | Dyskrasia: Phlegmatic crisis, running cold |

One Saint per humor. Velorum, who doubled down on his own cold, is the only one in crisis. These readings are lore
and Liber text; Saints and other entities get no constitution mechanics.

### 7. What the player sees

- **Scrying podium, Temper tab:** a compass with the eight Tempers in their colours, the two band rings, the player's
  point, the name (section 3), the dominant schools in crisis, and one line each for what coction or crisis is doing
  at its current strength. Computed client-side from the synced alignment and scar alignment with the same pure rules
  class; no new packet.
- **Paroxysm:** the status effect icon; the caster's veins surge in the dominant schools' colours, drawn through the
  existing cast-outpouring vein toolkit at the `docs/MANIPULATION_VISUALS.md` bar, not vanilla particles; a cast
  sound event per `docs/SOUND.md`. The vent shows on the blood HUD as the dominant Temper vials empty. Vanilla
  sends a player's status effects to that player only, so onlookers see the surge through a tracker cue: reuse an
  existing visual payload if one fits (as `ThermalStatusVisuals` resends `ManipulationVisualPacket` on start of
  tracking), else a new payload through `PacketHandler.sendTracking`, with the protocol bump and
  `payload-registry.txt` rewrite that needs.
- No new HUD meter.

### 8. Teaching

- **Liber:** a "Humoral Constitution" page, a literal `entry(...)` in `LiberEntryDefinitions`, opening at D3
  (`LiberKnowledgeHelper.unlockForDegree`). It teaches the compass, the four humors and four qualities, the three
  bands, coction, crisis and the paroxysm, and the Saints' readings.
- **The Alchemist:** a few lines on the doctrine and on what Eukrasia and Dyskrasia feel like, in the Alchemist's
  voice sheet (`docs/NPC_VOICES.md`), added in `AlchemistDialogueEvents`. The Alchemist already calls a creature
  kind's unread blood an "unread humor" (`alchemist.craft.humors`, `UNREAD_HUMORS`); that sense is compatible (a
  kind's humor is its blood's character) and stays. New lines use the spelling the surrounding Alchemist lines use
  *(builder's call)*.
- **The Cicatrix anchorite** (the Vein-Mason, `VeinMasonDialogueEvents`): a line that a carved scar tilts the
  constitution toward its school.
- **Core-loop first** *(builder's call)*: "first paroxysm", an `impossible`-trigger advancement in
  `HarbingerAdvancementGranter`'s core-loop block, granted where the paroxysm starts. The core-loop count goes from
  27 to 28.

### 9. How it meets other systems

- **Inactive blood and the Unstained:** no constitution at all (`volume.isActive()` false means nothing applies).
- **Below D3:** the reading exists and shows, but nothing applies (section 1), so the "first paroxysm" advancement
  cannot come early.
- **Molting** and the **Rite of Sanguine Attunement** change grown alignment, so the reading follows on its own.
- **Scars:** the pull above; a scar's own burn cut and floor are unchanged.
- **Weapon forms and the moveset:** the Staff's weapon-grip slots (Sculpting pulses through `tryPerformVerbPulse`)
  and the form flick charge Temper through `TemperCharge`, so fill, burn, paroxysm and dry easing reach them with no
  extra code. Living weapon-form melee and the form's conjure charge no Temper today (`TemperCharge`'s declared
  exemption) and stay outside the constitution *(builder's call: the constitution follows Temper; a form's melee is
  not dry either)*.
- **Catalysts:** a catalyst dissolving into a dominant pool counts as a fill (1 + 0.5k).
- **Untouched:** Temper cap, alignment gates, the opposing-target damage multiplier, Wills, Vesper, Saints, PvP.

### 10. Where it plugs in

| Concern | Place |
|---|---|
| Compass, bands, names, all numbers | a new pure rules class in `common/capability/player/harbinger/temperament/` |
| Reading for a player | a small helper there over `IBloodTemperament` (grown and scar alignment) and blood activity |
| Self-refill floor | `TemperEvents.settle` / `TemperRules.refillTowardFloor` |
| Dry easing | `TemperRules.Kind` values become lerp ends; `TemperCharge.Charge` carries coction strength |
| Fill and burn | `TemperCharge.fillFrom*` and `TemperCharge.plan` |
| Paroxysm trigger, strength, free burn | `TemperCharge.commit` and `Charge.strength()` |
| Deeper states, shorter states on the player | `SchoolStates.apply` |
| Status effect | `EffectInit` |
| Session state | a UUID map with `TransientServerStateEvents` |
| Display | `ScryingDiagnosticsScreen.drawTemperTab` |
| Onlooker surge | an existing visual payload, or a new tracker payload (section 7) |
| Teaching | `LiberEntryDefinitions`, Liber book JSON, Alchemist and Vein-Mason dialogue, `HarbingerAdvancementGranter` |

### 11. Tests

- **Unit, pure rules:** an opposed pair and an even spread read 0; one school reads 1; the four Saint pairs at 2:1
  land in four quadrants with the names in section 6; band strengths at their edges; maturity; scar pull; dry easing
  at `c` 0 and 1; dominant schools for a given direction; the name rule's 2° and 15° edges.
- **GameTests** (a `humoral_validation` batch, with a real player, deterministic per `docs/TESTING.md`): the coction
  floor refills and stops; crisis fills and burns faster in dominant schools only; a full dominant pool triggers a
  paroxysm on the first cast, burns nothing during it (an empty dominant school included), lays longer states and one
  more level of a stacking state, leaves a player target unchanged, vents at the end and respects the 30 s gap; a
  self-laid Veiled is not shortened by coction; a D2 player with the same alignment gets none of it; death ends it without a vent; inactive blood gets nothing.

### 12. Docs to update with the build

`docs/CORE_LOOP.md` (Temper section), `docs/HEMOMANCY_REFERENCE.md` (section 9 and a dated section),
`docs/CORE_LOOP_TEACHING_LEDGER.md`, `docs/LORE_REFERENCE.md` (the compass, the Saints' readings, coction and
crisis), `docs/MANIPULATIONS_AND_CASTING.md` (the dry rule's easing), and play-and-tune rows in
`docs/OPEN_QUESTIONS.md` for every number in this document.

## Left to the builder

Class and lang-key names; the Scrying tab's layout; the paroxysm's look and sound within the standards cited; the
exact dialogue and Liber wording (in voice); how the vent is shown beyond the HUD vials emptying.
