# The blood moveset, stage 2: the target decides

Status: **design approved by the owner, 2026-11-25. Nothing built.**

The same day the owner ruled one stage 1 change, built with this stage: the movement key's tendon ignores floor the
player could run on. It takes walls, ledges above the feet and ceilings (a sprinting player on the shared Left Control
key was thrown a line at the ground ahead).

Stage 2 of [the blood moveset](2026-11-25-blood-moveset-design.md). Stage 1 (the weapon grip, the base kit, families,
pins, the open grip) is built. This stage is the tool side.

Lines marked **(owner)** are the owner's decisions of 2026-11-25. Lines marked **(my call)** are the writer's and are
open to change on review. Every number is a first value.

## Why

In the open grip a tool memory still works only while it is the selected memory. To rot a tree, smelt a drop and fuel
a furnace the player selects three times. The owner wants to aim and pour: the blood knows what it is looking at.

## What the owner decided

- Unambiguous targets answer on their own: wood, ore, crops, dropped items, furnaces, water, creatures.
- A small ring is kept only for the memories that act on any block face.

## The rule

With a verb held outside the weapon grip (the Staff's open grip, or a cell hand), each tick asks in this order:

1. **Rites, Saints and Wills**, as today.
2. **The selected tool memory**, if one is selected on the tool ring. It claims by its full rule, as today. The
   player chose it, so it wins.
3. **Every known memory that answers unasked**, in a fixed order. The first whose narrowed claim takes the aim runs.
4. **The plain verb**, as today.

Two guards on step 3 **(my call)**:

- **A block that receives blood is never taken unasked.** Tanks, sinks, machines, the Iron Brazier, ground marks, a
  Blood Structure's frame waiting to be fed and the Condenser always get the pour. Feeding the craft comes before a
  memory's trick.
- **Sneaking pours plainly.** While the player sneaks with nothing selected, step 3 stands down. This is how a player
  who knows Lignum Mortis still infuses an oak log, one who knows Glacial Grasp still pours chum, and one who knows
  the Tendon Line still doses a cow. With a memory selected, sneak stays that memory's own modifier (Hewing's 3 by 3).

A memory answers unasked once it is **known**. It does not need to be equipped.

## Which memory answers what

"Unasked" is the narrowed claim used in step 3. Selected, each memory keeps its full claim.

| Memory | Verb | Answers unasked on | Order note |
|---|---|---|---|
| Sanguine Mending | P | a dropped damaged tool; an injured friendly construct; a worn anvil | ahead of Pyretic Forge, the Tendon Line and Synaptic Jolt |
| Pyretic Forge | P | dropped items that smelt; its recipe blocks (clay, cobblestone, sand and the rest) | |
| Lode Draw | P | ore the Staff's rings can take | |
| Lignum Mortis, Canopy Mortis | P | logs, mushroom and wart blocks | |
| Worked Lignum | P | planks | |
| Furnace Veins | P | a furnace, smoker or blast furnace | |
| Crimson Flame (kindling) | P | the aimed block itself is an unlit campfire, an unlit candle or TNT | selected: anything within 2, as today |
| Glacial Grasp (freeze) | P | an open water source, or its own ice beside one | ahead of Synaptic Jolt |
| Synaptic Jolt (conductor) | P | a conductor block that receives no blood; water | |
| Vital Effusion | P | crops, saplings and other plants bone meal grows | selected: grass and moss too |
| Tendon Line (lead) | P | a creature the player does not lead | |
| Tendon Line (haul) | A | a creature the player leads | |
| Carrion Communion | A | dropped rotten flesh and bones; bone blocks and skulls | ahead of Sanguine Magnetism |
| Sanguine Magnetism | A | dropped items | |
| Glacial Grasp (thaw) | A | its own ice, ice, frosted ice | |
| Blood Eclipse (snuff) | A | the aimed block itself is a lit campfire or candle | selected: anything within 2, as today |

**Ring only**, because they act on any face and would swallow every pour: Vascular Dowsing (the gouge), Hematic
Beacon (the light trace) and Hematic Hewing.

Where two memories would both answer, the order above decides and the reticle shows which. To get the other one,
select it.

## The tool ring

- The open grip and the cell hands have a selection of their own, separate from the weapon grip's active family
  **(my call)**. The cycle key and the radial act on the ring of the grip in hand.
- **Tool memories leave the loadout** **(my call)**. A memory whose only use is a verb Sculpting takes no slot. Every
  slot is then a family or a pin. A memory with both a kit and a tool half (Glacial Grasp, Crimson Flame, Blood
  Eclipse, Synaptic Jolt) needs a slot only to be a family; its tool half works once known.
- The radial in the open grip shows every known tool memory. The cycle key steps only through the three ring-only
  memories and back to nothing selected.
- The radial's centre selects nothing: the target decides.

## What the player sees

- **An idle preview** **(my call)**. In the open grip, with nothing held, two small marks sit beside the crosshair:
  what Projection would do to the aim, and what Absorption would. A memory's icon when one answers, the plain verb's
  mark when a block receives blood, nothing when the pour would only stain. Sneaking shows the plain marks.
- While held, `VerbChannelOverlay` names the memory that answered, as it names the selected one today.
- Other players are told which memory answered through `VerbPresence`, since they cannot know what the caster knows.

## Prices

Unchanged. Each memory's Sculpting pays its own pulse through `tryPerformVerbPulse`, with its own Temper.

## Constraints

- A Sculpting declares its unasked claim itself (a new default method on `VerbSculpting` that claims nothing). The
  order is registered in `ManipulationInit`. `SculptingDispatcher` still names no manipulation.
- "Receives blood" is one predicate in one place, read by the dispatcher and the preview.
- The claim must be decidable on both sides, as `claims` is today.
- The tool selection is attachment state beside the selection that exists. No migration.
- Every stage 1 rule holds: a kit move never answers a verb; the weapon grip pours nothing.
- Liber pages, lessons and tooltips that say "select it, then hold Projection" for a tool memory are rewritten in the
  same stage. `AGENTS.md`, `CORE_LOOP.md`, `MANIPULATIONS_AND_CASTING.md`, the reference and the teaching ledger are
  updated together.

## My calls, gathered

1. A block that receives blood is never taken unasked.
2. Sneaking pours plainly when nothing is selected.
3. Known is enough; tool memories take no loadout slot.
4. The tool ring is a second selection, per grip.
5. The order where two memories overlap: Mending before Pyretic Forge (a damaged iron tool is mended, not melted),
   Carrion before Magnetism, the freeze before the conductor.
6. Kindling and the snuff answer unasked only on the light itself; Vital Effusion not on grass or moss.
7. The Tendon Line leads any creature unasked, hostile ones included.
8. The idle preview by the crosshair.
9. The radial shows every known tool memory; the cycle key only the three ring-only ones.

## Left to the builder

- Names, and how the unasked claims are ordered and cached per tick.
- How "plants bone meal grows, but not ground cover" is told apart (a tag is fine).
- The preview's art, within the living HUD's rules.
- Which GameTests move from "select, then hold" to "aim and hold".

## Proof

- `./gradlew.bat test` and the GameTest suites green, with a GameTest for each row of the table (answers unasked),
  each guard (a tank is fed, sneaking pours plainly), each order note, and the three ring-only memories staying quiet
  unasked.
- The tuning client staged with a tree, an ore face, a furnace, drops, a pond, a crop row and a cow, with stills of
  the preview on each.
- Feel is the owner's to judge. That sitting is a play row in `docs/OPEN_QUESTIONS.md`.
