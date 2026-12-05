# The Crasis Gauge (design)

2026-12-03. Status: built 2026-12-03 (uncommitted); plan `superpowers/plans/2026-12-03-crasis-gauge.md`. Replaces the Titration Bandolier. Builds on the humoral constitution
(`2026-12-01-humoral-constitution-design.md`, built).

## Why

The Titration Bandolier shows Temper as eight bottles on the HUD. Next to the humoral doctrine that reads as a store
of power, close to the blood battery the core loop rules out, and it says nothing about the constitution. The owner
wants a clinical instrument instead: a wrist gauge whose lancet keeps sampling the wearer's blood and shows it on the
humoral compass, looked at by raising the wrist rather than kept on the HUD.

The gauge is the rough view: where the body is trending, at a glance. The Scrying podium's Constitution tab stays the
detailed view (owner, 2026-12-03); precise numbers belong there, not on the wrist.

## Goals

- Replace the Titration Bandolier with the Crasis Gauge, worn on the left forearm, in the same equipment slot and from
  the same giver.
- A held key raises the left wrist into view (first and third person) so the gauge face can be read.
- The face shows the constitution as an eight-spoke profile and the Temper pools as dots at its corners.
- A paroxysm shows on the gauge without the key.
- A client setting chooses where the reading shows: the wrist, a small dial seated in the Living HUD, or both.

## Non-goals

- Precise numbers on the wrist or the HUD dial (the Scrying tab has them).
- Any change to Temper, the constitution, or their numbers.
- A new equipment slot, or wearing the gauge anywhere but its slot.
- The Vascularium Charm's part of the HUD (vessel, reserve, jar), which stays as it is.

## Anti-goals

- **A glance that costs a fight.** Looking must never be forced mid-swing; any action cancels it at once.
- **A second detailed screen.** If the face starts carrying text or exact values, it has become the Scrying tab.
- **Copper, brass or bronze** on the gauge: Harbinger blood tech uses hematic iron, bone, lacquer and vivianite glass.

## Owner rulings (2026-12-03)

- The device is a wrist-mounted gauge with a lancet under the face that keeps testing the blood and shows it on the
  compass design.
- It is looked at with a key that plays a short animation raising the left wrist.
- A HUD view in the compass design is the fallback, for players who do not want the animation or find it clunky.
- Readability at first-person scale is not a concern: the gauge is a rough trend, the Scrying station the detail.
- *(2026-12-04)* The face is a **Crasis Lens** whose eight cuts are each seeded with the enzyme across from their
  Temper; the blood hunts its contrary, so it runs into the cut at the point of its own lean. A lost gauge is built
  round a Lens (see §1). The display is unchanged.

## Approaches

1. **The wrist gauge with a raise key, the HUD dial as a setting (chosen, owner's design).** The reading lives on the
   body; the HUD stays clear by default.
2. **Keep the Bandolier's eight vials and add a compass beside them.** Rejected by the owner: it keeps the bottles and
   puts more on the HUD.
3. **A portable kit or scrying bowl opened as a screen.** Rejected: a screen stops play, and the Scrying podium already
   is that view.

## The design

Calls marked *(builder's call)* were made in writing this up, not by the owner.

### 1. The item

- **The Crasis Gauge** (`hemomancy:crasis_gauge`) *(builder's call: the name; krasis is the Greek for the mixing of the
  humors, the root of eukrasia and dyskrasia)*. It replaces `titration_bandolier` outright: the mod is not released,
  so no alias or migration. The removed item's model, textures and code go to `removed_assets/2026-12-03-crasis-gauge/`.
- Worn on the off-hand forearm: the left for a right-handed player, the right for a left-handed one, so the gauge
  never sits on the weapon arm *(builder's call)*. "Left" elsewhere in this document means the off-hand side.
- Worn in the slot the Bandolier used (`HarbingerEquipmentMenu.BANDOLIER_SLOT_INDEX`, renamed for the gauge), fitted
  at the Scarlet Vanity as before.
- Given by the Alchemist at D2 the way the Bandolier is (`TitrationBandolierGift`, the `bandolier_given` flag on the
  `blood_temper` attachment, owed through `OwedRewards`): renamed, same rules. A lost one is crafted from hematic iron, bone, a Sinew Cord
  and a **Crasis Lens** (owner's ruling 2026-12-04, replacing plain vivianite glass): `hemomancy:crasis_lens`, a shaped
  3x3 with vivianite glass in the middle and the eight enzymes round it, each in the slot where it sits on the face,
  across from its own Temper (`IFR`/`EVC`/`ANU`; the grid reads as the face, wet up and hot to the right). No leather
  straps.
- **Look:** split-bone plates held by iron bands and sinew lashings, with a stepped vivianite face. A lancet
  at the underside of the wrist feeds a painted seep channel toward the bezel. The worn model uses cuboids
  and a generated atlas at 16 px per block.
- While worn, the bracer is drawn on the left forearm in third person and in first person whenever the left arm shows
  (a render layer replacing `TitrationBandolierLayer`).

### 2. The face

The wrist and HUD share a radar graph on dark vivianite, with hot at the right and wet at the top. Eight
spokes follow `HumoralRules.angle`, and faint teal octagons mark the grid.

- **Profile.** Each Temper's grown alignment share is divided by the largest share and floored at 0.2. Equal
  shares give an even octagon. The outline and its 30% fill are pale in Eukrasia, tinted by the leading humor
  while Leaning, and blood red in Dyskrasia. The shape eases to a new reading over four ticks.
- **Pools.** A dot at each corner carries the school colour. Its size and brightness step from empty (0) to
  full (4) against the pool's cap.
- **Before the third Degree.** A dim grey outline sits at the floor radius and the pool dots still read.
  Inactive blood shows dark glass alone. An onlooker sees the grid and floor outline without pool dots.
- The face uses the local player's grown alignment, `HumoralConstitution.of` and synced pools. The Scrying
  podium keeps the exact constitution and pool values.

### 3. The glance

- **A key, held:** *(builder's call: default V; V is free among the mod's keys)*. Holding it raises the left wrist over
  about 6 to 8 ticks, eased through `HemoEasing`, the forearm turned so the face looks at the eye. Releasing it lowers
  the wrist. A key press goes through `ServerboundRateLimiter` if it sends anything.
- **First person:** the raised forearm is drawn by a first-person hand renderer registered with its own pinned
  `RenderHandEvent` priority (`PlayerAnimationGuardrailTest`). The face takes roughly the lower left quarter of the
  view; exact framing is the builder's to tune by eye.
- **Third person and onlookers:** a pose in `PlayerAnimationRegistry.THIRD_PERSON` raises the left arm toward the face.
  Other players see it through a small tracker cue sent from the server on raise and lower (a new payload with the
  protocol bump, or carried by an existing presence payload if one fits; the Staff grip's `StaffGripPresence` is the
  pattern). Onlookers see the raised arm, not the reading.
- **What the off hand does:** while the wrist is raised, the off-hand item is not drawn; nothing is moved or dropped.
  Using the off hand is an action like any other: it ends the glance and goes ahead *(builder's call)*. The glance is
  therefore the client's own state; the server only relays the raise and lower cue to onlookers. A two-handed weapon
  form keeps its main-hand grip and lowers the off-hand side.
- **What cancels it:** any cast, strike, guard, use, movement-key move or G flick ends the glance at once, and so does
  taking damage *(builder's call)*. The glance never blocks or delays an action; the action wins.
- **Sound:** a soft click of the lancet as the wrist comes up *(builder's call)*, per
  `docs/SOUND.md`.

### 4. The paroxysm tell

A paroxysm turns the profile red and spikes the three affected corners to the rim for the surge's duration.
The wearer's dots show empty during the flare. Onlookers see the same three spikes on the idle outline
through the existing `PAROXYSM_SURGE` cue, whose school mask is already public.

### 5. The HUD dial (the fallback)

- A client config option, **Crasis Gauge display**: `wrist` (default), `hud`, or `both` *(builder's call: the default)*.
- **A seated part, like the gourd and the Morphling jar (owner, 2026-12-03).** In `hud` and `both` the Living HUD gains
  a small dial in place of the eight vials: its own part with its own seat in `BloodHudLayout`, drawn from its own art
  (a back, the vivianite face and a front ring, as the jar has `morphling_jar_back` and `morphling_jar_front`), and the
  binding grows to it the way it grows to the jar (`HudAssembly`, `HudBinding`). The radar graph is drawn
  live from the same geometry as the wrist face.
- **The vials go.** Every layout state that carries the `vials` part (the `*_vials*` textures under
  `textures/gui/blood_hud/layouts/`, with their `_glass`, `_liquid` and `_mouth` passes) is replaced by a `dial` state,
  and the vial seats, `TemperVialArt`, `BakedVials`, the vial masks in `HudMasks` and the vessel's trickle into the
  vials are removed (moved to `removed_assets/`). The vessel does not feed the dial: the dial is an instrument reading
  the blood, not a vessel holding it *(builder's call)*.
- In `wrist` mode the HUD uses the layout states without the part, as it does today when no Bandolier is worn. Running
  a school dry is still said on the action bar.
- With no Vascularium Charm worn, the dial shows alone in the HUD's place, as the vials do today.
- The vial hover tooltips (UN-46, `TemperMarksOverlay`) go with the vials; the dial has no tooltip *(builder's call)*.
- `HudVisibilityRules` gains the display mode in place of its vial rules.
- `tools/gui/living_hud_art.py` generates the dark glass and bezel. The grid draws live on both faces so
  the glass stays plain when blood is inactive.
- `CrasisDial` computes the display state. `CrasisFaceRenderer` shares the grid and profile geometry between
  the wrist and HUD. The Scrying tab keeps its point and rings and uses the same `HumoralRules` compass.

### 6. Teaching

- The Alchemist's Temper lesson and the Bandolier gift lines are rewritten for the gauge in the Alchemist's voice
  (`docs/NPC_VOICES.md`): what it is, that it samples the blood, and the key.
- The Liber pages that name the Bandolier (`temperament/pages/temper`, the HUD and Vanity pages) are rewritten; the
  `humoral_constitution` page gains a line on reading the gauge.
- The control is named once in the gift line and on the Temper page.

### 7. How it meets other systems

- **The Living HUD:** the vessel, reserve, Morphling jar and heartbeat are untouched; only the Temper part changes.
- **The Scarlet Vanity:** the slot stays; its icon and tooltip change.
- **Weapon arts and two-handed forms:** the glance lowers only the off-hand side and is cancelled by any swing
  (`TwoHandLockEvents` is not involved: nothing is moved).
- **Camera takeovers and boss scenes:** no glance while a camera is taken *(builder's call)*.

### 8. Where it plugs in

| Concern | Place |
| --- | --- |
| Item, gift, recipe, slot | `common/item/harbinger/tool/`, `common/mission/alchemist/`, `HarbingerEquipmentMenu`, `recipe/` |
| Worn model | `CrasisGaugeLayer` and `CrasisGaugeModel` |
| Face drawing | `CrasisFaceRenderer` shares graph geometry between the wrist and HUD |
| Key | `client/registry/KeyMappings` |
| First-person raise | a hand renderer at its own pinned `RenderHandEvent` priority |
| Third-person pose | `PlayerAnimationRegistry.THIRD_PERSON`, placed in its listed order |
| Onlooker cue | a tracker payload through `PacketHandler.sendTracking`, or an existing presence payload |
| HUD dial | a seated part in `BloodHudLayout` / `HudAssembly` like the Morphling jar, replacing the vial part and its layout states |
| Setting | the mod's client config |
| Time | `AnimationTime` for every animation (freezes under `/tick freeze`) |

### 9. Tests

- Unit: spoke normalization, pool fill steps, idle and surge states, and easing; the HUD mode rules (which parts and layout
  states show in `wrist`, `hud`, `both`, with and without the Charm and the jar).
- Guardrails kept green: `PlayerAnimationGuardrailTest` (the new pose and hand renderer in their places),
  `HudAndWorldDrawingGuardrailTest`, `AnimationTimeGuardrailTest`, and the payload registry and protocol version if a
  payload is added. The gift keeps the `OwedRewards` `PendingDelivery` rules (owed before the flag, delivered by
  actual insertion to a living player).
- GameTests: the gift is owed and delivered at D2 like the Bandolier's; the onlooker cue is sent on raise and lower.
- A review client still of the raised wrist in first person and from an onlooker, and of the HUD dial in each layout, before
  the owner plays it.

### 10. Docs to update with the build

`docs/HEMOMANCY_REFERENCE.md` (the Temper HUD sections and a dated section), `docs/CORE_LOOP.md` (the HUD line),
`docs/CORE_LOOP_TEACHING_LEDGER.md`, `docs/LORE_REFERENCE.md` (the gauge as the Order's instrument),
`docs/OPEN_QUESTIONS.md` (rows for the look, the framing and the default display), and the wiki pages that name the
Bandolier.

## Left to the builder

The model and textures within the materials above; the exact raise curve, framing and pose angles; the radar's
colours; the onlooker cue's payload shape; the crafting recipe's exact layout; the lang wording in each speaker's voice.
