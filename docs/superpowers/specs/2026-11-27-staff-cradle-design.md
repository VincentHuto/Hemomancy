# The Staff Cradle: the moveset leaves the Reliquary

Status: **design approved by the owner, 2026-11-27, and built. Superseded in part the same day by
[`2026-11-27-moveset-at-the-cradle-design.md`](2026-11-27-moveset-at-the-cradle-design.md): the ring, the pins and every
radial or key path that changed the moveset are gone; the station, its seating and its fitting stand.**

Lines marked **(owner)** are the owner's. The rest are the writer's calls, which he heard and accepted as a whole on
2026-11-27. Every number is a first value.

## Why

The Mnemonic Reliquary was doing three jobs: showing what the player knows, carrying memories, and explaining each
Temper's moveset. With moveset rows, notched frames, a variant fan and long tooltips it read as crowded **(owner)**.

## What the owner decided

- One station does Thelemic memories and single Noetic memories on their keys: the Reliquary, as it was.
- A new workstation does the moveset. It is a Staff modification station: it also takes the Living Staff's fitting
  (the model-changing fittings the Artificer gives), which moves out of the Scarlet Vanity.
- The player can pick a family's variant there, and no more than that.
- It unlocks around the same time as the Reliquary.
- The ring of families gets its own count, separate from the Reliquary's slots.

## The Staff Cradle

The name is the writer's call and easy to change.

- A Working craft (`recipe/cardinal_rite/working/`), unlocked on the same gate as the Mnemonic Reliquary. No upgrade
  tiers.
- The player seats their Living Staff in it. The screen is the Staff, large, down the middle. While it is seated the
  player has no moveset, as when it is planted in a rite. Closing the screen, breaking the block or logging out hands
  the Staff back; nothing can strand it.
- **Head: the fitting slot.** One Living Staff Fitting. The Staff's model follows the slot at once. The fitting is
  stored on the Staff (a data component), so the look survives weapon forms, rites and the conjured Staff. A fitting
  stays cosmetic.
- **Left: the ring.** Sockets for the families the player carries, filled from a list of the families they know,
  grouped by Temper. Weapon forms are ring entries too.
- **Right: the moveset** of the highlighted family: four slots laid out like the input map (light, heavy, guard,
  movement), each with the memory that answers it and its gestures (from the gesture tables), lit when known, dim
  with the Degree to learn it at when not. A family with real variants offers the choice here.
- It never pins and never handles Thelemic memories.

## The ring's own count

- Ring sockets: 2 at the unlock, 3 at Degree 4, 4 at Degree 6. In a rules class.
- The Reliquary's pool (3, plus half the Degree, plus the slot skill, up to 9) now counts only pinned Noetic memories
  and Thelemic memories.
- A family carried on the ring can still be pinned at the Reliquary for its own R cast; that costs a Reliquary slot.
- The base kit, school moves and tools cost nothing, as before.

## The Reliquary afterwards

- Thelemic memories and Noetic memories carried on a key. Its drawers list only what can be pinned.
- Gone from it: the moveset rows, the family frames and notches, the variant fan, the moveset tooltips, carrying a
  family. The key-only rim and pin tab stay.
- A family or school move shown there (because its R cast can be pinned) has a short tooltip and a line pointing to
  the Staff Cradle.

## The Scarlet Vanity

- The fitting slot is removed. A fitting found in the old slot at login is returned to the player's inventory through
  the pending-delivery pattern (insertion confirmed, never dropped). No other migration: the mod is unreleased.
- The Staff's look is read from the Staff's own component everywhere it was read from the Vanity slot.

## Constraints

- Everything in the moveset specs still holds. The `moveset` package names no manipulation; equip rules live in a
  service, not a payload; payloads are guarded and paced; text is lang keys; chrome from `ScreenDrawUtils`.
- A station's operations live in its block entity; its menu offers and dispatches them (`StationMenuGuardrailTest`).
- Working-craft rules: `docs/STATION_UPGRADES.md`, `WorkingCraftRosterDataTest`, the Rites and Crafts map.
- The block's model: hematic iron, bone and lacquer, no copper, at block texel density, generated under
  `tools/model_export/`.
- The Artificer's fitting lines, the Liber pages for the Reliquary, the fittings and the moveset, and the lessons that
  mention them are made true in the same build.

## Proof

- `./gradlew.bat test`, `runStrandGameTestServer` and `runGameTestServer` green.
- GameTests: the Staff is always handed back; the ring's count by Degree; a variant chosen at the Cradle is what
  plays; a fitting on the Staff survives a weapon form and a rite; the old Vanity slot's fitting comes back; the
  Reliquary refuses a family on the ring and still pins one.
- Client stills of the Cradle's screen, the block with a Staff seated, and the cut-back Reliquary.
